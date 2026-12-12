package com.moonlit.dreams.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.ai.AiProvider
import com.moonlit.dreams.data.prefs.AlarmSounds
import com.moonlit.dreams.data.prefs.MoonlitSettings
import com.moonlit.dreams.data.prefs.Terms
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitDialog
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.components.ToggleRow
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    container: AppContainer,
    settings: MoonlitSettings,
    onAlarmSettings: () -> Unit,
    onReminderSettings: () -> Unit,
    onAiSettings: () -> Unit,
    onStats: () -> Unit,
    onAbout: () -> Unit,
    onTerms: () -> Unit,
    onPrivacy: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var confirmDeleteAll by remember { mutableStateOf(false) }
    val provider = AiProvider.fromId(settings.activeProviderId)

    NightSky(Modifier.fillMaxSize(), starCount = 16, showGlow = false) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(22.dp))
            Text("Settings", style = MoonlitTypography.headlineMedium, color = MoonlitColors.Moonlight)
            Spacer(Modifier.height(4.dp))
            Text(
                "Quiet controls. Nothing here needs an account.",
                style = MoonlitTypography.bodySmall,
                color = MoonlitColors.SilverFaint,
            )
            Spacer(Modifier.height(22.dp))

            SectionLabel("Rhythm")
            Spacer(Modifier.height(10.dp))
            SettingsRow(
                title = "Peaceful alarm",
                subtitle = if (settings.alarmEnabled) {
                    "${com.moonlit.dreams.alarm.AlarmScheduler.format(settings.alarmHour, settings.alarmMinute)} · " +
                        AlarmSounds.byId(settings.alarmSoundId).label
                } else "Off",
                onClick = onAlarmSettings,
            )
            SettingsRow(
                title = "Reminders",
                subtitle = "Morning check-in ${if (settings.morningEnabled) "on" else "off"} · " +
                    "bedtime ${if (settings.bedtimeEnabled) "on" else "off"}",
                onClick = onReminderSettings,
            )
            SettingsRow(
                title = "Dream statistics",
                subtitle = "Streaks, recall and recurring themes",
                onClick = onStats,
            )

            Spacer(Modifier.height(22.dp))
            SectionLabel("MoonlitAI")
            Spacer(Modifier.height(10.dp))
            SettingsRow(
                title = "Provider & API keys",
                subtitle = "${provider.displayName} · models read live from the provider",
                onClick = onAiSettings,
            )
            ToggleRow(
                title = "Share dreams with the AI provider",
                description = "Off by default. When on, only the few journal entries that match your " +
                    "question are sent — never the whole journal.",
                checked = settings.aiConsent,
                onCheckedChange = { scope.launch { container.settings.setAiConsent(it) } },
            )

            Spacer(Modifier.height(22.dp))
            SectionLabel("Your data")
            Spacer(Modifier.height(10.dp))
            ExportImportBlock(container)
            Spacer(Modifier.height(10.dp))
            GhostButton("Delete all dreams", danger = true, modifier = Modifier.fillMaxWidth()) {
                confirmDeleteAll = true
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel("About")
            Spacer(Modifier.height(10.dp))
            SettingsRow(title = "About Moonlit Dreams", subtitle = "Version, contact, credits", onClick = onAbout)
            SettingsRow(
                title = "Terms of Service",
                subtitle = "Version ${Terms.VERSION_LABEL} · accepted",
                onClick = onTerms,
            )
            SettingsRow(title = "Privacy Notice", subtitle = "What stays on this device", onClick = onPrivacy)

            Spacer(Modifier.height(30.dp))
            Text(
                "Moonlit Dreams contains no ads, no trackers, and no accounts.",
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
            )
            Spacer(Modifier.height(40.dp))
        }
    }

    if (confirmDeleteAll) {
        MoonlitDialog(
            title = "Delete every dream?",
            body = "All journal entries, voice notes and conversations will be removed from this device. " +
                "Export first if you want to keep anything.",
            confirmLabel = "Delete everything",
            dismissLabel = "Cancel",
            onConfirm = {
                scope.launch {
                    container.dreams.deleteAll()
                    confirmDeleteAll = false
                }
            },
            onDismiss = { confirmDeleteAll = false },
        )
    }
}

@Composable
fun SettingsRow(title: String, subtitle: String? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MoonlitColors.Surface)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverFaint)
            }
        }
        Text("›", style = MoonlitTypography.titleLarge, color = MoonlitColors.SilverFaint)
    }
}
