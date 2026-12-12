package com.moonlit.dreams.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.R
import com.moonlit.dreams.alarm.Actions
import com.moonlit.dreams.alarm.AlarmScheduler
import com.moonlit.dreams.alarm.Channels
import com.moonlit.dreams.alarm.Extras
import com.moonlit.dreams.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The morning check-in: one quiet question with YES / NO.
 *
 * NO  -> the notification is dismissed and nothing is created.
 * YES -> opens the dream recording screen directly.
 */
class MorningCheckInReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val container = AppContainer.from(context)
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = container.settings.current()
                if (!settings.morningEnabled) return@launch
                show(context, pendingAction = true)
                AlarmScheduler(context).scheduleMorning(settings)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ID = 5101

        fun show(context: Context, pendingAction: Boolean) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            NotificationChannels.ensure(context)
            val yes = PendingIntent.getActivity(
                context,
                11,
                Intent(context, MainActivity::class.java)
                    .putExtra(Extras.DEEP_LINK_TARGET, "record")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val no = PendingIntent.getBroadcast(
                context,
                12,
                Intent(context, MorningResponseReceiver::class.java).setAction(Actions.MORNING_NO),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, Channels.CHECK_IN)
                .setSmallIcon(R.drawable.ic_stat_moon)
                .setContentTitle("Good morning")
                .setContentText("Did you have a dream?")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("Good morning. Did you have a dream? If you did, it takes under twenty seconds to keep it."),
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setSilent(true)
                .setContentIntent(yes)
                .addAction(0, "YES", yes)
                .addAction(0, "NO", no)
                .build()
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(ID, notification)
        }
    }
}

/** Handles the NO tap: dismiss quietly, create nothing. */
class MorningResponseReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Actions.MORNING_NO) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(MorningCheckInReceiver.ID)
        }
    }
}
