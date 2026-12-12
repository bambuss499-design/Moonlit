package com.moonlit.dreams.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.R
import com.moonlit.dreams.data.prefs.AlarmSounds
import com.moonlit.dreams.notifications.NotificationChannels
import com.moonlit.dreams.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Plays Moonlit Dreams' original gentle alarm audio.
 *
 * Sound is streamed from res/raw (never the platform default alarm tone), loops
 * until dismissed, and - when the user enabled it - rises gradually from near
 * silence to their chosen volume over ~90 seconds.
 */
class AlarmPlaybackService : Service() {

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var fadeJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopEverything()
                return START_NOT_STICKY
            }
            else -> {
                val soundId = intent?.getStringExtra(Extras.SOUND_ID) ?: AlarmSounds.all.first().id
                startForegroundWithNotification(soundId)
                play(soundId)
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithNotification(soundId: String) {
        NotificationChannels.ensure(this)
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismiss = PendingIntent.getBroadcast(
            this,
            1,
            Intent(this, AlarmActionReceiver::class.java).setAction(Actions.ALARM_DISMISS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // A full-screen intent is the sanctioned way to raise the alarm UI from
        // the background on Android 10+ (background activity starts are blocked).
        val ring = PendingIntent.getActivity(
            this,
            2,
            Intent(this, AlarmRingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(Extras.SOUND_ID, soundId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = NotificationCompat.Builder(this, Channels.ALARM)
            .setSmallIcon(NotificationChannels.icon())
            .setContentTitle("Good morning")
            .setContentText("Your quiet alarm is playing. Take your time.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .setFullScreenIntent(ring, true)
            .addAction(0, "Dismiss", dismiss)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun play(soundId: String) {
        if (player != null) return // already playing; ignore duplicate starts
        val container = AppContainer.from(this)
        val sound = AlarmSounds.byId(soundId)
        val resId = resources.getIdentifier(sound.resName, "raw", packageName)
        if (resId == 0) {
            Log.w(TAG, "Alarm sound resource missing: ${sound.resName}")
            stopEverything()
            return
        }
        scope.launch {
            val settings = container.settings.current()
            val target = settings.alarmVolume.coerceIn(0.05f, 1f)
            val gradual = settings.alarmGradualVolume

            val mediaPlayer = MediaPlayer.create(this@AlarmPlaybackService, resId) ?: run {
                stopEverything()
                return@launch
            }
            mediaPlayer.isLooping = true
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            mediaPlayer.setVolume(if (gradual) 0.03f else target, if (gradual) 0.03f else target)
            mediaPlayer.start()
            player = mediaPlayer

            if (settings.alarmVibrate) startVibration()

            if (gradual) {
                fadeJob = scope.launch {
                    val steps = 30
                    val stepDelay = 3_000L // 90 seconds total
                    for (step in 1..steps) {
                        delay(stepDelay)
                        val fraction = step / steps.toFloat()
                        val volume = (0.03f + (target - 0.03f) * fraction).coerceIn(0f, 1f)
                        runCatching { player?.setVolume(volume, volume) }
                    }
                }
            }
        }
    }

    private fun startVibration() {
        val manager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator = manager
        val pattern = longArrayOf(0, 420, 1400, 420, 2200)
        runCatching {
            manager?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun stopEverything() {
        fadeJob?.cancel()
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        fadeJob?.cancel()
        runCatching { player?.release() }
        player = null
        runCatching { vibrator?.cancel() }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmPlayback"
        private const val NOTIFICATION_ID = 4711
        private const val ACTION_STOP = "com.moonlit.dreams.action.STOP_PLAYBACK"

        fun start(context: Context, soundId: String) {
            val intent = Intent(context, AlarmPlaybackService::class.java)
                .putExtra(Extras.SOUND_ID, soundId)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, AlarmPlaybackService::class.java).setAction(ACTION_STOP)
            runCatching { context.startService(intent) }
            context.stopService(Intent(context, AlarmPlaybackService::class.java))
        }
    }
}
