package com.moonlit.dreams.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "moonlit_settings")

/**
 * All non-secret preferences. API keys never live here – see [com.moonlit.dreams.ai.ApiKeyVault].
 */
class SettingsStore(private val context: Context) {

    private object Keys {
        val termsVersion = intPreferencesKey("terms_version")
        val termsAcceptedAt = longPreferencesKey("terms_accepted_at")
        val aiConsent = booleanPreferencesKey("ai_dream_sharing_consent")
        val morningEnabled = booleanPreferencesKey("morning_enabled")
        val morningHour = intPreferencesKey("morning_hour")
        val morningMinute = intPreferencesKey("morning_minute")
        val morningDays = stringPreferencesKey("morning_days")
        val morningSchoolHour = intPreferencesKey("morning_school_hour")
        val morningSchoolMinute = intPreferencesKey("morning_school_minute")
        val morningSeparateSchool = booleanPreferencesKey("morning_separate_school")
        val bedtimeEnabled = booleanPreferencesKey("bedtime_enabled")
        val bedtimeHour = intPreferencesKey("bedtime_hour")
        val bedtimeMinute = intPreferencesKey("bedtime_minute")
        val bedtimeDays = stringPreferencesKey("bedtime_days")
        val alarmEnabled = booleanPreferencesKey("alarm_enabled")
        val alarmHour = intPreferencesKey("alarm_hour")
        val alarmMinute = intPreferencesKey("alarm_minute")
        val alarmDays = stringPreferencesKey("alarm_days")
        val alarmSchoolHour = intPreferencesKey("alarm_school_hour")
        val alarmSchoolMinute = intPreferencesKey("alarm_school_minute")
        val alarmSeparateSchool = booleanPreferencesKey("alarm_separate_school")
        val alarmSound = stringPreferencesKey("alarm_sound")
        val alarmVolume = intPreferencesKey("alarm_volume")
        val alarmVibrate = booleanPreferencesKey("alarm_vibrate")
        val alarmGradual = booleanPreferencesKey("alarm_gradual")
        val activeProvider = stringPreferencesKey("active_provider")
        val activeModel = stringPreferencesKey("active_model")
        val displayName = stringPreferencesKey("display_name")
        val contactEmail = stringPreferencesKey("contact_email")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val selectedTab = intPreferencesKey("selected_tab")
    }

    val termsVersion: Flow<Int> = context.dataStore.data.map { it[Keys.termsVersion] ?: 0 }
    val termsAcceptedAt: Flow<Long> = context.dataStore.data.map { it[Keys.termsAcceptedAt] ?: 0L }
    val aiConsent: Flow<Boolean> = context.dataStore.data.map { it[Keys.aiConsent] ?: false }
    val activeProvider: Flow<String> = context.dataStore.data.map { it[Keys.activeProvider] ?: "openrouter" }
    val activeModel: Flow<String> = context.dataStore.data.map { it[Keys.activeModel] ?: "" }
    val displayName: Flow<String> = context.dataStore.data.map { it[Keys.displayName] ?: "" }
    val contactEmail: Flow<String> = context.dataStore.data.map { it[Keys.contactEmail] ?: "" }

    suspend fun acceptTerms(version: Int) {
        context.dataStore.edit {
            it[Keys.termsVersion] = version
            it[Keys.termsAcceptedAt] = System.currentTimeMillis()
        }
    }

    suspend fun setAiConsent(value: Boolean) {
        context.dataStore.edit { it[Keys.aiConsent] = value }
    }

    suspend fun setActiveModel(provider: String, model: String) {
        context.dataStore.edit {
            it[Keys.activeProvider] = provider
            it[Keys.activeModel] = model
        }
    }

    suspend fun setString(key: String, value: String) {
        context.dataStore.edit {
            when (key) {
                "display_name" -> it[Keys.displayName] = value
                "contact_email" -> it[Keys.contactEmail] = value
            }
        }
    }

    suspend fun snapshot(): Map<String, Any?> {
        val prefs = context.dataStore.data.first()
        return mapOf(
            "termsVersion" to prefs[Keys.termsVersion],
            "termsAcceptedAt" to prefs[Keys.termsAcceptedAt],
            "aiConsent" to prefs[Keys.aiConsent],
            "activeProvider" to prefs[Keys.activeProvider],
            "activeModel" to prefs[Keys.activeModel],
        )
    }
}
