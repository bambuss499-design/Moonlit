package com.moonlit.dreams.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Alarms do not survive a reboot or a timezone change on their own, so every
 * relevant system broadcast re-arms the whole schedule from stored settings.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> Unit
            else -> return
        }
        val pending = goAsync()
        val container = AppContainer.from(context)
        CoroutineScope(Dispatchers.Default).launch {
            try {
                NotificationChannels.ensure(context)
                val settings = container.settings.current()
                AlarmScheduler(context).rescheduleAll(settings)
            } finally {
                pending.finish()
            }
        }
    }
}
