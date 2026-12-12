package com.moonlit.dreams.alarm

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import android.util.Log
import com.moonlit.dreams.data.prefs.AlarmSounds
import com.moonlit.dreams.notifications.MorningCheckInReceiver
import com.moonlit.dreams.notifications.NightlyReminderReceiver
import com.moonlit.dreams.data.prefs.MoonlitSettings
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Schedules the custom peaceful alarm, the morning dream check-in and the
 * bedtime recall reminder.
 *
 * Precision strategy:
 *  - `setExactAndAllowWhileIdle` when the user has granted exact alarm access
 *    (SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM). Alarms are the one place where the
 *    exact time genuinely matters.
 *  - otherwise `setAndAllowWhileIdle`, which still fires while dozing but may be
 *    shifted by the OS. The settings screen tells the user when this applies.
 *
 * Every schedule is re-armed after firing and after boot/time changes, so the app
 * is never dependent on a process staying alive.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    fun rescheduleAll(settings: MoonlitSettings) {
        scheduleMorning(settings)
        scheduleBedtime(settings)
        scheduleAlarm(settings)
    }

    // --------------------------------------------------------------- morning

    fun scheduleMorning(settings: MoonlitSettings) {
        cancel(morningIntent())
        if (!settings.morningEnabled) return
        val next = nextOccurrence(
            hour = settings.morningHour,
            minute = settings.morningMinute,
            days = settings.morningDays,
        ) ?: return
        setAlarm(morningIntent(), next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
    }

    // --------------------------------------------------------------- bedtime

    fun scheduleBedtime(settings: MoonlitSettings) {
        cancel(bedtimeIntent())
        if (!settings.bedtimeEnabled) return
        val next = nextOccurrence(
            hour = settings.bedtimeHour,
            minute = settings.bedtimeMinute,
            days = settings.bedtimeDays,
        ) ?: return
        setAlarm(bedtimeIntent(), next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
    }

    // ----------------------------------------------------------------- alarm

    fun scheduleAlarm(settings: MoonlitSettings) {
        cancel(alarmIntent(null))
        if (!settings.alarmEnabled) return
        val (hour, minute, days) = effectiveAlarmTime(settings)
        val next = nextOccurrence(hour, minute, days) ?: return
        val sound = AlarmSounds.byId(settings.alarmSoundId)
        setAlarm(alarmIntent(sound.id), next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
    }

    /** Applies the optional school-day schedule (different time and days). */
    fun effectiveAlarmTime(settings: MoonlitSettings): Triple<Int, Int, List<Int>> {
        if (!settings.alarmSeparateSchoolSchedule) {
            return Triple(settings.alarmHour, settings.alarmMinute, settings.alarmDays)
        }
        val today = LocalDate.now()
        val isSchoolDay = DayOfWeek.from(today).value in settings.alarmSchoolDays
        return if (isSchoolDay) {
            Triple(settings.alarmSchoolHour, settings.alarmSchoolMinute, settings.alarmSchoolDays)
        } else {
            Triple(settings.alarmHour, settings.alarmMinute, settings.alarmDays)
        }
    }

    fun describeAlarm(settings: MoonlitSettings): String {
        val (hour, minute, days) = effectiveAlarmTime(settings)
        val label = AlarmSounds.byId(settings.alarmSoundId).label
        return "${format(hour, minute)} · ${Days.describe(days)} · $label"
    }

    // ----------------------------------------------------------- intents

    private fun morningIntent(): android.app.PendingIntent {
        val sender = android.content.Intent()
        sender.setClassName(context.packageName, MorningCheckInReceiver::class.java.name)
        sender.action = Actions.MORNING
        return android.app.PendingIntent.getBroadcast(context, AlarmRequestCodes.MORNING, sender, flags())!!
    }

    private fun bedtimeIntent(): android.app.PendingIntent {
        val sender = android.content.Intent()
        sender.setClassName(context.packageName, NightlyReminderReceiver::class.java.name)
        sender.action = Actions.BEDTIME
        return android.app.PendingIntent.getBroadcast(context, AlarmRequestCodes.BEDTIME, sender, flags())!!
    }

    private fun alarmIntent(soundId: String?): android.app.PendingIntent {
        val sender = android.content.Intent()
        sender.setClassName(context.packageName, AlarmReceiver::class.java.name)
        sender.action = Actions.ALARM
        sender.putExtra(Extras.SOUND_ID, soundId)
        return android.app.PendingIntent.getBroadcast(context, AlarmRequestCodes.ALARM, sender, flags())!!
    }

    private fun flags(): Int =
        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE

    // --------------------------------------------------------------- helpers

    internal fun nextOccurrence(
        hour: Int,
        minute: Int,
        days: List<Int>,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): LocalDateTime? {
        if (days.isEmpty()) return null
        val target = LocalTime.of(hour, minute)
        var candidate = LocalDate.now(now.zone)
        for (offset in 0..8L) {
            val date = candidate.plusDays(offset)
            val dayValue = DayOfWeek.from(date).value
            if (dayValue !in days) continue
            val dateTime = LocalDateTime.of(date, target)
            if (dateTime.isAfter(now.toLocalDateTime())) return dateTime
        }
        return null
    }

    private fun setAlarm(intent: android.app.PendingIntent, triggerAtMillis: Long) {
        runCatching {
            if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, intent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, intent)
            }
        }.onFailure { error ->
            Log.w(TAG, "Could not schedule alarm: ${error.javaClass.simpleName}")
        }
    }

    private fun cancel(intent: android.app.PendingIntent) {
        runCatching { alarmManager.cancel(intent); intent.cancel() }
    }

    companion object {
        private const val TAG = "AlarmScheduler"

        fun format(hour: Int, minute: Int): String =
            String.format(java.util.Locale.US, "%02d:%02d", hour, minute)

        fun toInstant(localDateTime: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): Instant =
            localDateTime.atZone(zone).toInstant()
    }
}

object Days {
    private val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun label(day: Int): String = names.getOrElse(day - 1) { "?" }

    fun describe(days: List<Int>): String {
        val sorted = days.sorted()
        return when (sorted) {
            (1..7).toList() -> "Every day"
            listOf(1, 2, 3, 4, 5) -> "Weekdays"
            listOf(6, 7) -> "Weekends"
            emptyList<Int>() -> "Never"
            else -> sorted.joinToString(" ") { label(it) }
        }
    }
}

/** Intent actions shared by the alarm, reminder and notification components. */
/**
 * Exposed as request codes rather than prebuilt PendingIntents so the receiver
 * classes are referenced directly in the scheduling code (clearly and safely).
 */
object AlarmRequestCodes {
    const val MORNING = 1001
    const val BEDTIME = 1002
    const val ALARM = 1003
}

object Actions {
    const val MORNING = "com.moonlit.dreams.action.MORNING_CHECK_IN"
    const val BEDTIME = "com.moonlit.dreams.action.BEDTIME_RECALL"
    const val ALARM = "com.moonlit.dreams.action.PEACEFUL_ALARM"
    const val ALARM_DISMISS = "com.moonlit.dreams.action.ALARM_DISMISS"
    const val ALARM_SNOOZE = "com.moonlit.dreams.action.ALARM_SNOOZE"
    const val MORNING_YES = "com.moonlit.dreams.action.MORNING_YES"
    const val MORNING_NO = "com.moonlit.dreams.action.MORNING_NO"
}

object Extras {
    const val SOUND_ID = "sound_id"
    const val DREAM_ID = "dream_id"
    const val DEEP_LINK_TARGET = "deep_link_target"
}

object Channels {
    const val ALARM = "moonlit_alarm"
    const val CHECK_IN = "moonlit_check_in"
    const val NIGHTLY = "moonlit_nightly"
}
