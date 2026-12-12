package com.moonlit.dreams.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.moonlit.dreams.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Fired by AlarmManager at the user's chosen time.
 *
 * The receiver stays deliberately small: it wakes the device briefly, starts the
 * foreground playback service and shows the full-screen alarm UI, then re-arms
 * tomorrow's occurrence.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val soundId = intent.getStringExtra(Extras.SOUND_ID)

        @Suppress("DEPRECATION")
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "moonlit:alarm",
        )?.apply { acquire(30_000L) }

        val pending = goAsync()
        val container = AppContainer.from(context)
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = container.settings.current()
                val chosenSound = soundId ?: settings.alarmSoundId
                // Playback runs in a foreground service; its notification carries a
                // full-screen intent, which is how Android expects an alarm UI to be
                // raised (a plain background activity start is blocked on 10+).
                AlarmPlaybackService.start(context, chosenSound)
                // Direct launch is a best-effort extra for older devices / while unlocked.
                runCatching {
                    context.startActivity(
                        Intent(context, AlarmRingActivity::class.java)
                            .addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_NO_USER_ACTION,
                            )
                            .putExtra(Extras.SOUND_ID, chosenSound),
                    )
                }
                // Re-arm for the next scheduled day.
                AlarmScheduler(context).scheduleAlarm(settings)
            } finally {
                runCatching { wakeLock?.release() }
                pending.finish()
            }
        }
    }
}

/** Handles the "Dismiss" / "Snooze" actions from the notification. */
class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Actions.ALARM_DISMISS -> {
                AlarmPlaybackService.stop(context)
            }
            Actions.ALARM_SNOOZE -> {
                AlarmPlaybackService.stop(context)
                val scheduler = AlarmScheduler(context)
                val next = java.time.ZonedDateTime.now().plusMinutes(9)
                val pi = android.app.PendingIntent.getBroadcast(
                    context,
                    SnoozeRequestCode,
                    Intent(context, AlarmReceiver::class.java)
                        .setAction(Actions.ALARM)
                        .putExtra(Extras.SOUND_ID, intent.getStringExtra(Extras.SOUND_ID)),
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
                val manager = context.getSystemService(android.content.Context.ALARM_SERVICE)
                    as android.app.AlarmManager
                if (scheduler.canScheduleExact()) {
                    manager.setExactAndAllowWhileIdle(
                        android.app.AlarmManager.RTC_WAKEUP,
                        next.toInstant().toEpochMilli(),
                        pi,
                    )
                } else {
                    manager.setAndAllowWhileIdle(
                        android.app.AlarmManager.RTC_WAKEUP,
                        next.toInstant().toEpochMilli(),
                        pi,
                    )
                }
            }
        }
    }

    private companion object {
        const val SnoozeRequestCode = 2001
    }
}
