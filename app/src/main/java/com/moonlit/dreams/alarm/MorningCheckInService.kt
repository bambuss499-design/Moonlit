package com.moonlit.dreams.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.moonlit.dreams.R
import com.moonlit.dreams.notifications.NotificationChannels
import com.moonlit.dreams.ui.MainActivity
import android.app.PendingIntent

/**
 * Holds a short foreground window while the morning check-in notification is
 * posted. Required on Android 12+ if the reminder fires from a background
 * broadcast that needs to notify immediately.
 */
class MorningCheckInService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.ensure(this)
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).putExtra(Extras.DEEP_LINK_TARGET, "check_in"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, Channels.CHECK_IN)
            .setSmallIcon(NotificationChannels.icon())
            .setContentTitle("Good morning")
            .setContentText("Did you have a dream?")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(CODE, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(CODE, notification)
        }
        stopForeground(STOP_FOREGROUND_DETACH)
        stopSelf()
        return START_NOT_STICKY
    }

    companion object {
        private const val CODE = 4712
        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, MorningCheckInService::class.java),
            )
        }
    }
}
