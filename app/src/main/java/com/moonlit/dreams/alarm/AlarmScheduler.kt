package com.moonlit.dreams.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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
        cancel(PendingIntents.morning(context))
        if (!settings.morningEnabled) return
        val next = nextOccurrence(
            hour = settings.morningHour,
            minute = settings.morningMinute,
            days = settings.morningDays,
        ) ?: return
        setAlarm(PendingIntents.morning(context), next.toInstant().toEpochMilli())
    }

    // --------------------------------------------------------------- bedtime

    fun scheduleBedtime(settings: MoonlitSettings) {
        cancel(PendingIntents.bedtime(context))
        if (!settings.bedtimeEnabled) return
        val next = nextOccurrence(
            hour = settings.bedtimeHour,
            minute = settings.bedtimeMinute,
            days = settings.bedtimeDays,
        ) ?: return
        setAlarm(PendingIntents.bedtime(context), next.toInstant().toEpochMilli())
    }

    // ----------------------------------------------------------------- alarm

    fun scheduleAlarm(settings: MoonlitSettings) {
        cancel(PendingIntents.alarm(context))
        if (!settings.alarmEnabled) return
        val (hour, minute, days) = effectiveAlarmTime(settings)
        val next = nextOccurrence(hour, minute, days) ?: return
        val sound = AlarmSounds.byId(settings.alarmSoundId)
        setAlarm(PendingIntents.alarm(context, sound.id), next.toInstant().toEpochMilli())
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

    private fun setAlarm(intent: PendingIntent, triggerAtMillis: Long) {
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

    private fun cancel(intent: PendingIntent) {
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

/** Central place for the PendingIntents so cancel/schedule always agree. */
object PendingIntents {
    const val REQ_MORNING = 1001
    const val REQ_BEDTIME = 1002
    const val REQ_ALARM = 1003

    fun morning(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQ_MORNING,
            Intent(context, MorningCheckInReceiver::class.java).setAction(Actions.MORNING),
            flags(),
        ) ?: error("pending intent unavailable")

    fun bedtime(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQ_BEDTIME,
            Intent(context, NightlyReminderReceiver::class.java).setAction(Actions.BEDTIME),
            flags(),
        ) ?: error("pending intent unavailable")

    fun alarm(context: Context, soundId: String?): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQ_ALARM,
            Intent(context, AlarmReceiver::class.java)
                .setAction(Actions.ALARM)
                .putExtra(Extras.SOUND_ID, soundId),
            flags(),
        ) ?: error("pending intent unavailable")

    private fun flags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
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
