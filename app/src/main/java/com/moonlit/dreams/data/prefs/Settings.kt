package com.moonlit.dreams.data.prefs

/** Everything the user can configure, in one immutable snapshot. */
data class MoonlitSettings(
    val termsVersion: Int = 0,
    val termsAcceptedAt: Long = 0L,
    val aiConsent: Boolean = false,
    val displayName: String = "",
    val contactEmail: String = "",

    // Morning dream check-in
    val morningEnabled: Boolean = true,
    val morningHour: Int = 7,
    val morningMinute: Int = 20,
    val morningDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val separateSchoolSchedule: Boolean = false,
    val schoolDays: List<Int> = listOf(1, 2, 3, 4, 5),
    val schoolHour: Int = 7,
    val schoolMinute: Int = 0,

    // Bedtime / nightly recall
    val bedtimeEnabled: Boolean = true,
    val bedtimeHour: Int = 22,
    val bedtimeMinute: Int = 30,
    val bedtimeDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),

    // Peaceful alarm
    val alarmEnabled: Boolean = false,
    val alarmHour: Int = 7,
    val alarmMinute: Int = 20,
    val alarmDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val alarmSeparateSchoolSchedule: Boolean = false,
    val alarmSchoolDays: List<Int> = listOf(1, 2, 3, 4, 5),
    val alarmSchoolHour: Int = 6,
    val alarmSchoolMinute: Int = 45,
    val alarmSoundId: String = "gentle_bells",
    val alarmVolume: Float = 0.65f,
    val alarmVibrate: Boolean = true,
    val alarmGradualVolume: Boolean = true,

    // AI
    val activeProviderId: String = "openrouter",
    val activeModelId: String = "",
) {
    val acceptedTerms: Boolean get() = termsVersion >= Terms.CURRENT_VERSION
}

object Terms {
    /** Bump this when the terms change materially so acceptance is requested again. */
    const val CURRENT_VERSION = 1
    const val VERSION_LABEL = "1.0"
    const val LAST_UPDATED = "December 2026"
}

object ReminderKind {
    const val MORNING_CHECK_IN = "morning_check_in"
    const val BEDTIME_RECALL = "bedtime_recall"
    const val ALARM = "alarm"
}

object AlarmSounds {
    data class Sound(val id: String, val label: String, val description: String, val resName: String)

    val all = listOf(
        Sound(
            id = "gentle_bells",
            label = "Gentle Bells",
            description = "Nine soft bells falling slowly over a quiet low drone.",
            resName = "alarm_gentle_bells",
        ),
        Sound(
            id = "midnight_chimes",
            label = "Midnight Chimes",
            description = "Three rising chimes, airy and unhurried.",
            resName = "alarm_midnight_chimes",
        ),
        Sound(
            id = "still_water",
            label = "Still Water",
            description = "A soft breathing swell with a distant singing bowl.",
            resName = "alarm_still_water",
        ),
        Sound(
            id = "lunar_dawn",
            label = "Lunar Dawn",
            description = "A major-seventh arpeggio, warm and gradual.",
            resName = "alarm_lunar_dawn",
        ),
        Sound(
            id = "night_rain",
            label = "Night Rain",
            description = "Spectral rain with occasional low bells.",
            resName = "alarm_night_rain",
        ),
    )

    fun byId(id: String?): Sound = all.firstOrNull { it.id == id } ?: all.first()
}
