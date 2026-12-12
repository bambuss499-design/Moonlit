package com.moonlit.dreams.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import androidx.core.content.getSystemService
import com.moonlit.dreams.alarm.Channels as AlarmChannels
import com.moonlit.dreams.R

object NotificationChannels {

    fun ensure(context: Context) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val silent = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .build()

        manager.createNotificationChannel(
            NotificationChannel(
                AlarmChannels.ALARM,
                "Peaceful alarm",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Moonlit Dreams' gentle alarm. Sound is played by the app itself."
                setSound(null, null)
                enableVibration(false)
                setBypassDnd(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
            },
        )

        manager.createNotificationChannel(
            NotificationChannel(
                AlarmChannels.CHECK_IN,
                "Morning dream check-in",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "A single quiet question each morning: did you have a dream?"
                setSound(null, silent)
                enableVibration(false)
            },
        )

        manager.createNotificationChannel(
            NotificationChannel(
                AlarmChannels.NIGHTLY,
                "Nightly dream recall",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "A bedtime nudge with one of your older dreams to revisit."
                setSound(null, silent)
                enableVibration(false)
            },
        )
    }

    fun icon(): Int = R.drawable.ic_stat_moon
}
