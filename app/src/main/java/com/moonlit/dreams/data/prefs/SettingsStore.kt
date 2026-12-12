package com.moonlit.dreams.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.dataStore by preferencesDataStore(name = "moonlit_settings")

/**
 * All non-secret preferences, exposed as one typed [MoonlitSettings] snapshot.
 * API keys never live here – see [com.moonlit.dreams.ai.ApiKeyVault].
 */
class SettingsStore(private val context: Context) {

    private object K {
        val termsVersion = intPreferencesKey("terms_version")
        val termsAcceptedAt = longPreferencesKey("terms_accepted_at")
        val aiConsent = booleanPreferencesKey("ai_consent")
        val displayName = stringPreferencesKey("display_name")
        val contactEmail = stringPreferencesKey("contact_email")

        val morningEnabled = booleanPreferencesKey("morning_enabled")
        val morningHour = intPreferencesKey("morning_hour")
        val morningMinute = intPreferencesKey("morning_minute")
        val morningDays = stringPreferencesKey("morning_days")
        val separateSchool = booleanPreferencesKey("separate_school")
        val schoolDays = stringPreferencesKey("school_days")
        val schoolHour = intPreferencesKey("school_hour")
        val schoolMinute = intPreferencesKey("school_minute")

        val bedtimeEnabled = booleanPreferencesKey("bedtime_enabled")
        val bedtimeHour = intPreferencesKey("bedtime_hour")
        val bedtimeMinute = intPreferencesKey("bedtime_minute")
        val bedtimeDays = stringPreferencesKey("bedtime_days")

        val alarmEnabled = booleanPreferencesKey("alarm_enabled")
        val alarmHour = intPreferencesKey("alarm_hour")
        val alarmMinute = intPreferencesKey("alarm_minute")
        val alarmDays = stringPreferencesKey("alarm_days")
        val alarmSeparateSchool = booleanPreferencesKey("alarm_separate_school")
        val alarmSchoolDays = stringPreferencesKey("alarm_school_days")
        val alarmSchoolHour = intPreferencesKey("alarm_school_hour")
        val alarmSchoolMinute = intPreferencesKey("alarm_school_minute")
        val alarmSound = stringPreferencesKey("alarm_sound")
        val alarmVolume = intPreferencesKey("alarm_volume")
        val alarmVibrate = booleanPreferencesKey("alarm_vibrate")
        val alarmGradual = booleanPreferencesKey("alarm_gradual")

        val activeProvider = stringPreferencesKey("active_provider")
        val activeModel = stringPreferencesKey("active_model")
    }

    fun days(value: String?): List<Int> =
        if (value.isNullOrBlank()) (1..7).toList()
        else value.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 1..7 }

    val settings: Flow<MoonlitSettings> = context.dataStore.data.map { p ->
        MoonlitSettings(
            termsVersion = p[K.termsVersion] ?: 0,
            termsAcceptedAt = p[K.termsAcceptedAt] ?: 0L,
            aiConsent = p[K.aiConsent] ?: false,
            displayName = p[K.displayName] ?: "",
            contactEmail = p[K.contactEmail] ?: "",
            morningEnabled = p[K.morningEnabled] ?: true,
            morningHour = p[K.morningHour] ?: 7,
            morningMinute = p[K.morningMinute] ?: 20,
            morningDays = days(p[K.morningDays]),
            separateSchoolSchedule = p[K.separateSchool] ?: false,
            schoolDays = days(p[K.schoolDays]).let { if (p[K.schoolDays] == null) listOf(1, 2, 3, 4, 5) else it },
            schoolHour = p[K.schoolHour] ?: 7,
            schoolMinute = p[K.schoolMinute] ?: 0,
            bedtimeEnabled = p[K.bedtimeEnabled] ?: true,
            bedtimeHour = p[K.bedtimeHour] ?: 22,
            bedtimeMinute = p[K.bedtimeMinute] ?: 30,
            bedtimeDays = days(p[K.bedtimeDays]),
            alarmEnabled = p[K.alarmEnabled] ?: false,
            alarmHour = p[K.alarmHour] ?: 7,
            alarmMinute = p[K.alarmMinute] ?: 20,
            alarmDays = days(p[K.alarmDays]),
            alarmSeparateSchoolSchedule = p[K.alarmSeparateSchool] ?: false,
            alarmSchoolDays = days(p[K.alarmSchoolDays]).let {
                if (p[K.alarmSchoolDays] == null) listOf(1, 2, 3, 4, 5) else it
            },
            alarmSchoolHour = p[K.alarmSchoolHour] ?: 6,
            alarmSchoolMinute = p[K.alarmSchoolMinute] ?: 45,
            alarmSoundId = p[K.alarmSound] ?: "gentle_bells",
            alarmVolume = (p[K.alarmVolume] ?: 65) / 100f,
            alarmVibrate = p[K.alarmVibrate] ?: true,
            alarmGradualVolume = p[K.alarmGradual] ?: true,
            activeProviderId = p[K.activeProvider] ?: "openrouter",
            activeModelId = p[K.activeModel] ?: "",
        )
    }

    private val cached = MutableStateFlow(MoonlitSettings())

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            settings.collect { cached.value = it }
        }
    }

    /** Last known settings snapshot – never blocks the UI. */
    val currentOrInitial: MoonlitSettings get() = cached.value

    suspend fun current(): MoonlitSettings = settings.first()

    suspend fun acceptTerms() {
        context.dataStore.edit {
            it[K.termsVersion] = Terms.CURRENT_VERSION
            it[K.termsAcceptedAt] = System.currentTimeMillis()
        }
    }

    suspend fun update(block: (MutableSettings) -> Unit) {
        context.dataStore.edit { prefs ->
            val draft = MutableSettings(prefs)
            block(draft)
            draft.writeBack(prefs)
        }
    }

    suspend fun setAiConsent(value: Boolean) = update { it.aiConsent = value }

    suspend fun setActiveModel(providerId: String, modelId: String) = update {
        it.activeProviderId = providerId
        it.activeModelId = modelId
    }

    suspend fun setAlarmSound(soundId: String) = update { it.alarmSoundId = soundId }

    suspend fun setAlarm(enabled: Boolean, hour: Int, minute: Int) = update {
        it.alarmEnabled = enabled
        it.alarmHour = hour
        it.alarmMinute = minute
    }

    suspend fun setMorning(enabled: Boolean, hour: Int, minute: Int, days: List<Int>) = update {
        it.morningEnabled = enabled
        it.morningHour = hour
        it.morningMinute = minute
        it.morningDays = days
    }

    suspend fun setBedtime(enabled: Boolean, hour: Int, minute: Int, days: List<Int>) = update {
        it.bedtimeEnabled = enabled
        it.bedtimeHour = hour
        it.bedtimeMinute = minute
        it.bedtimeDays = days
    }

    suspend fun resetEverything() {
        context.dataStore.edit { it.clear() }
    }

    /** Mutable scratch pad used by [update] so call sites stay readable. */
    class MutableSettings(private val p: Preferences) {
        var termsVersion: Int = p[K.termsVersion] ?: 0
        var aiConsent: Boolean = p[K.aiConsent] ?: false
        var displayName: String = p[K.displayName] ?: ""
        var contactEmail: String = p[K.contactEmail] ?: ""

        var morningEnabled: Boolean = p[K.morningEnabled] ?: true
        var morningHour: Int = p[K.morningHour] ?: 7
        var morningMinute: Int = p[K.morningMinute] ?: 20
        var morningDays: List<Int> = parseDays(p[K.morningDays])
        var separateSchoolSchedule: Boolean = p[K.separateSchool] ?: false
        var schoolDays: List<Int> = parseDays(p[K.schoolDays], listOf(1, 2, 3, 4, 5))
        var schoolHour: Int = p[K.schoolHour] ?: 7
        var schoolMinute: Int = p[K.schoolMinute] ?: 0

        var bedtimeEnabled: Boolean = p[K.bedtimeEnabled] ?: true
        var bedtimeHour: Int = p[K.bedtimeHour] ?: 22
        var bedtimeMinute: Int = p[K.bedtimeMinute] ?: 30
        var bedtimeDays: List<Int> = parseDays(p[K.bedtimeDays])

        var alarmEnabled: Boolean = p[K.alarmEnabled] ?: false
        var alarmHour: Int = p[K.alarmHour] ?: 7
        var alarmMinute: Int = p[K.alarmMinute] ?: 20
        var alarmDays: List<Int> = parseDays(p[K.alarmDays])
        var alarmSeparateSchoolSchedule: Boolean = p[K.alarmSeparateSchool] ?: false
        var alarmSchoolDays: List<Int> = parseDays(p[K.alarmSchoolDays], listOf(1, 2, 3, 4, 5))
        var alarmSchoolHour: Int = p[K.alarmSchoolHour] ?: 6
        var alarmSchoolMinute: Int = p[K.alarmSchoolMinute] ?: 45
        var alarmSoundId: String = p[K.alarmSound] ?: "gentle_bells"
        var alarmVolume: Float = (p[K.alarmVolume] ?: 65) / 100f
        var alarmVibrate: Boolean = p[K.alarmVibrate] ?: true
        var alarmGradualVolume: Boolean = p[K.alarmGradual] ?: true

        var activeProviderId: String = p[K.activeProvider] ?: "openrouter"
        var activeModelId: String = p[K.activeModel] ?: ""

        fun writeBack(target: androidx.datastore.preferences.core.MutablePreferences) {
            target[K.termsVersion] = termsVersion
            target[K.aiConsent] = aiConsent
            target[K.displayName] = displayName
            target[K.contactEmail] = contactEmail

            target[K.morningEnabled] = morningEnabled
            target[K.morningHour] = morningHour
            target[K.morningMinute] = morningMinute
            target[K.morningDays] = morningDays.joinToString(",")
            target[K.separateSchool] = separateSchoolSchedule
            target[K.schoolDays] = schoolDays.joinToString(",")
            target[K.schoolHour] = schoolHour
            target[K.schoolMinute] = schoolMinute

            target[K.bedtimeEnabled] = bedtimeEnabled
            target[K.bedtimeHour] = bedtimeHour
            target[K.bedtimeMinute] = bedtimeMinute
            target[K.bedtimeDays] = bedtimeDays.joinToString(",")

            target[K.alarmEnabled] = alarmEnabled
            target[K.alarmHour] = alarmHour
            target[K.alarmMinute] = alarmMinute
            target[K.alarmDays] = alarmDays.joinToString(",")
            target[K.alarmSeparateSchool] = alarmSeparateSchoolSchedule
            target[K.alarmSchoolDays] = alarmSchoolDays.joinToString(",")
            target[K.alarmSchoolHour] = alarmSchoolHour
            target[K.alarmSchoolMinute] = alarmSchoolMinute
            target[K.alarmSound] = alarmSoundId
            target[K.alarmVolume] = (alarmVolume * 100).toInt()
            target[K.alarmVibrate] = alarmVibrate
            target[K.alarmGradual] = alarmGradualVolume

            target[K.activeProvider] = activeProviderId
            target[K.activeModel] = activeModelId
        }

        companion object {
            fun parseDays(value: String?, fallback: List<Int> = (1..7).toList()): List<Int> =
                if (value.isNullOrBlank()) fallback
                else value.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 1..7 }
        }
    }
}
