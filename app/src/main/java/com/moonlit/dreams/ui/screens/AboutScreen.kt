package com.moonlit.dreams.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.BuildConfig
import com.moonlit.dreams.data.prefs.Terms
import com.moonlit.dreams.ui.components.CrescentMoon
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitCard
import com.moonlit.dreams.ui.components.MoonlitTextField
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.ScreenHeader
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch

@Composable
fun AboutScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settingsFlow = remember { container.settings.settings }
    val settingsState = settingsFlow.collectAsState(initial = container.settings.currentOrInitial)
    val settings = settingsState.value
    var email by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(settings) {
        if (settings != null && email.isBlank()) email = settings.contactEmail
    }

    NightSky(Modifier.fillMaxSize(), starCount = 20, showGlow = false) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(20.dp))
            ScreenHeader(title = "About", onBack = onBack)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CrescentMoon(Modifier.size(96.dp), glow = 0.55f)
                Spacer(Modifier.height(12.dp))
                Text("Moonlit Dreams", style = MoonlitTypography.headlineMedium, color = MoonlitColors.Moonlight)
                Text(
                    "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "A quiet place for dreams. Built offline-first, with no accounts, no ads and no tracking.",
                    style = MoonlitTypography.bodyMedium,
                    color = MoonlitColors.SilverDim,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionLabel("Contact")
            Spacer(Modifier.height(8.dp))
            MoonlitCard {
                Text(
                    "This placeholder is intentionally blank until the app's publisher configures a real " +
                        "contact address here. No address is invented.",
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverFaint,
                )
                Spacer(Modifier.height(10.dp))
                MoonlitTextField(
                    value = email,
                    onValueChange = { email = it; saved = false },
                    placeholder = "contact@example.com (configurable)",
                )
                Spacer(Modifier.height(10.dp))
                Row {
                    GhostButton("Save contact address") {
                        scope.launch {
                            container.settings.update { it.contactEmail = email.trim() }
                            saved = true
                        }
                    }
                }
                if (saved) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Saved. This address appears on the Terms and Privacy screens.",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.PaleCyan,
                    )
                }
                if (settings?.contactEmail?.isNotBlank() == true) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Configured contact: ${settings.contactEmail}",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.SilverDim,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Legal")
            Spacer(Modifier.height(8.dp))
            MoonlitCard {
                Text(
                    "Terms version ${Terms.VERSION_LABEL} · accepted " +
                        (settings?.termsAcceptedAt?.takeIf { it > 0 }?.let {
                            java.time.Instant.ofEpochMilli(it)
                                .atZone(java.time.ZoneId.systemDefault())
                                .format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm"))
                        } ?: "not yet"),
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverDim,
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Verified AI integrations")
            Spacer(Modifier.height(8.dp))
            MoonlitCard {
                Text(
                    "xKiro · OpenRouter · Arena.ai · CraxGPT\n\n" +
                        "All four use the OpenAI-compatible Chat Completions shape. Model IDs are never " +
                        "hardcoded: they are read from each provider's live catalogue endpoint.",
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverDim,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "CraxGPT limitation: it is a small third-party proxy with no stable published " +
                        "developer documentation page. Its base URL (https://gpt.crax.lol/v1) and OpenAI " +
                        "compatibility are documented in its own terms. Models may change without notice " +
                        "and the service can be unavailable; the app reports this instead of faking it.",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Privacy actions")
            Spacer(Modifier.height(8.dp))
            GhostButton(
                "Clear all stored API keys",
                danger = true,
                modifier = Modifier.fillMaxWidth(),
            ) {
                container.keys.clearAll()
                saved = true
            }
            Spacer(Modifier.height(8.dp))
            GhostButton(
                "Reset all settings (keeps dreams)",
                modifier = Modifier.fillMaxWidth(),
            ) {
                scope.launch { container.settings.resetEverything() }
            }

            Spacer(Modifier.height(30.dp))
            Text(
                "Moonlit Dreams is a personal journalling tool. It is not a medical device and does " +
                    "not diagnose or treat anything.",
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}
