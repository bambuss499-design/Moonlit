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
import com.moonlit.dreams.alarm.AlarmScheduler
import com.moonlit.dreams.alarm.Channels
import com.moonlit.dreams.alarm.Extras
import com.moonlit.dreams.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Bedtime recall reminder.
 *
 * Deliberately gentle: it is a normal-priority notification (never an alarm
 * stream, never a repeating sound) that points at one randomly chosen older
 * dream. If a dream cannot be read in time, a plain nudge is shown instead so the
 * user still gets their bedtime cue.
 */
class NightlyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val container = AppContainer.from(context)
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = container.settings.current()
                if (!settings.bedtimeEnabled) return@launch
                show(context, container)
                AlarmScheduler(context).scheduleBedtime(settings)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun show(context: Context, container: AppContainer) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationChannels.ensure(context)
        val dream = runCatching { container.dreams.random() }.getOrNull()
        val open = if (dream != null) {
            PendingIntent.getActivity(
                context,
                21,
                Intent(context, MainActivity::class.java)
                    .putExtra(Extras.DEEP_LINK_TARGET, "nightly")
                    .putExtra(Extras.DREAM_ID, dream.id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        } else {
            PendingIntent.getActivity(
                context,
                22,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val title = when {
            dream == null -> "Sleep well 🌙"
            dream.title.isNotBlank() -> dream.title
            else -> dream.body.take(60).trim().let { if (it.length >= 60) "$it…" else it }
        }
        val preview = dream?.body?.take(120)?.replace('\n', ' ')
        val builder: NotificationCompat.Builder = NotificationCompat.Builder(context, Channels.NIGHTLY)
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle("Before you sleep · $title")
            .setContentText(
                if (preview.isNullOrBlank()) "Set an intention for tonight's dreams."
                else preview,
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    buildString {
                        append("Here's one of your older dreams to hold in mind tonight.\n\n")
                        append(preview ?: "Set an intention for tonight's dreams.")
                        append("\n\nAsk yourself: what else was there?")
                    },
                ),
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setSilent(true)
            .setContentIntent(open)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(ID, builder.build())
    }

    companion object {
        const val ID = 5202
    }
}
