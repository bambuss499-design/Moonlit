package com.moonlit.dreams.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.data.prefs.Terms
import com.moonlit.dreams.ui.components.PrimaryButton
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.CrescentMoon

private data class TermsSection(val title: String, val body: String)

private val sections = listOf(
    TermsSection(
        "1. Application purpose",
        "Moonlit Dreams is a personal dream journal and reflection tool. It exists to help you record " +
            "dreams quickly, notice patterns in them, and explore them with an optional AI companion " +
            "called MoonlitAI. It is a wellbeing and journalling tool. It is not a medical device, a " +
            "diagnostic tool, or a substitute for professional health care.",
    ),
    TermsSection(
        "2. Dream journal storage",
        "Everything you write in the journal — titles, text, tags, lucid markers, mood and voice notes — " +
            "is created by you and stored on your device. Moonlit Dreams has no account system and no " +
            "server that receives your journal.",
    ),
    TermsSection(
        "3. Local data storage",
        "Entries live in a private database inside the app's sandbox, accessible only to this app. " +
            "Voice notes are stored as audio files in the same private storage. Android cloud backup is " +
            "disabled for this app, so your journal is not copied to Google's servers by the operating " +
            "system. Uninstalling the app deletes the local data. Export your journal first if you want " +
            "to keep it.",
    ),
    TermsSection(
        "4. Optional external AI integrations",
        "MoonlitAI is optional and off by default. It only works if you add your own API key for a " +
            "provider you choose (xKiro, OpenRouter, Arena.ai, or CraxGPT). If you use it, the messages " +
            "you type are sent directly from your device to that provider. Journal entries are only " +
            "included when you explicitly enable dream sharing; even then, Moonlit Dreams narrows your " +
            "journal locally and sends only a small number of candidate entries, not the whole journal.",
    ),
    TermsSection(
        "5. Third-party API providers",
        "xKiro, OpenRouter, Arena.ai and CraxGPT are independent services. They are not affiliated with " +
            "Moonlit Dreams. Their own terms of service, privacy policies, age requirements, rate limits " +
            "and acceptable-use rules apply to your use of them. AI output can be wrong, incomplete or " +
            "unexpected; treat it as a thoughtful conversation partner, not as fact.",
    ),
    TermsSection(
        "6. API usage costs",
        "Some providers charge for API usage. You are billed by the provider, at their prices, for usage " +
            "on your own key. Moonlit Dreams never charges you for AI features and never receives your " +
            "API key. Check your provider's pricing before use.",
    ),
    TermsSection(
        "7. User responsibility for API keys",
        "You are responsible for the API keys you enter, for keeping them secret, and for any activity " +
            "billed to them. Keys are encrypted with a key held in the Android Keystore and never leave " +
            "your device, are never logged, and are never included in crash reports. You can remove a key " +
            "at any time in Settings, or revoke it at the provider.",
    ),
    TermsSection(
        "8. Data privacy",
        "Moonlit Dreams contains no advertising, no analytics trackers, and no mandatory cloud " +
            "synchronisation. The only network traffic the app generates is what you explicitly request " +
            "from an AI provider: listing available models and sending chat messages.",
    ),
    TermsSection(
        "9. Data export and deletion",
        "You can export your journal as a JSON file and import it again at any time. You can delete " +
            "individual entries, delete everything, and clear all stored API keys from the settings screen.",
    ),
    TermsSection(
        "10. Application limitations",
        "Alarms and reminders depend on Android's scheduling and battery optimisations. Some devices " +
            "delay background work aggressively; exact alarm delivery may require granting the alarm " +
            "permission and excluding the app from battery restrictions. AI features require a network " +
            "connection and a valid key from a provider that is reachable from your network.",
    ),
    TermsSection(
        "11. No guarantee of lucid dreaming",
        "The training section explains techniques such as MILD, SSILD and reality testing that are " +
            "described in published dream research. No technique reliably produces lucid dreams, and " +
            "Moonlit Dreams does not promise that you will have one. Never reduce sleep to chase lucidity: " +
            "sleep loss harms health, memory and dream recall.",
    ),
    TermsSection(
        "12. Changes to the terms",
        "If these terms change materially, the version number changes and the app asks you to accept " +
            "them again before you continue using it.",
    ),
)

/**
 * Mandatory first-run consent screen.
 * The continue button stays disabled until the box is ticked.
 */
@Composable
fun TermsScreen(
    onAccept: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    var accepted by remember { mutableStateOf(false) }
    NightSky(Modifier.fillMaxSize(), starCount = 30) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CrescentMoon(Modifier.size(52.dp), glow = 0.4f)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "Moonlit Dreams",
                        style = MoonlitTypography.headlineMedium,
                        color = MoonlitColors.Moonlight,
                    )
                    Text(
                        "Terms of Service & Privacy Notice · v${Terms.VERSION_LABEL}",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.SilverFaint,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "Last updated ${Terms.LAST_UPDATED}. Please read this before you begin. " +
                        "It explains exactly what stays on your device and what does not.",
                    style = MoonlitTypography.bodyMedium,
                    color = MoonlitColors.SilverDim,
                )
                Spacer(Modifier.height(18.dp))
                sections.forEach { section ->
                    SectionLabel(section.title)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        section.body,
                        style = MoonlitTypography.bodyMedium,
                        color = MoonlitColors.Silver.copy(alpha = 0.86f),
                    )
                    Spacer(Modifier.height(18.dp))
                }
                Text(
                    "Read the full Privacy Notice →",
                    style = MoonlitTypography.bodyMedium,
                    color = MoonlitColors.PaleCyan,
                    modifier = Modifier
                        .clickable { onOpenPrivacy() }
                        .padding(vertical = 6.dp),
                )
                Spacer(Modifier.height(10.dp))
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MoonlitColors.Surface)
                    .border(1.dp, MoonlitColors.OutlineSoft, RoundedCornerShape(14.dp))
                    .clickable { accepted = !accepted }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = { accepted = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MoonlitColors.Moonlight,
                        uncheckedColor = MoonlitColors.Outline,
                        checkmarkColor = MoonlitColors.Midnight,
                    ),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "I have read and agree to the Terms of Service and Privacy Notice.",
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.Silver,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                label = if (accepted) "Enter Moonlit Dreams" else "Accept to continue",
                enabled = accepted,
                modifier = Modifier.fillMaxWidth(),
                onClick = onAccept,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Moonlit Dreams does not and cannot guarantee legal compliance in every jurisdiction. " +
                    "This notice describes the app's actual behaviour.",
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    NightSky(Modifier.fillMaxSize(), starCount = 18, showGlow = false) {
        LegalPage(
            title = "Privacy Notice",
            subtitle = "Version ${Terms.VERSION_LABEL} · ${Terms.LAST_UPDATED}",
            onBack = onBack,
            blocks = listOf(
                "What we collect" to
                    "Nothing. Moonlit Dreams has no servers, no accounts, no analytics and no advertising. " +
                    "There is no company receiving your data because there is no backend.",
                "What stays on your device" to
                    "Your dream entries, tags, lucid markers, mood, voice notes, chat conversations, model " +
                    "selection, reminder settings and your (encrypted) API keys. All of it lives in the app's " +
                    "private storage on this device.",
                "API keys" to
                    "Keys are encrypted with AES-GCM using a key that is generated inside the Android Keystore " +
                    "and never leaves it. Keys are never logged, never included in crash reports and never sent " +
                    "anywhere except to the provider they belong to, as the Authorization header of your own " +
                    "requests.",
                "What leaves the device" to
                    "Only when you use MoonlitAI: your typed message, a short system prompt describing " +
                    "MoonlitAI's personality, and - only if you enabled dream sharing - a handful of journal " +
                    "entries that matched your question locally. Model catalogue requests send only your key " +
                    "and no personal data.",
                "Your controls" to
                    "Export your journal to a file, import it back, delete single entries, delete everything, " +
                    "switch off dream sharing, and remove API keys. Deleting a key from the app removes the " +
                    "ciphertext and the Keystore entry.",
                "Children" to
                    "AI providers set their own minimum ages, usually 13 or the digital-consent age in your " +
                    "country. Moonlit Dreams has no age verification and asks you to respect those limits.",
                "Contact" to
                    "A contact address is configurable in Settings → About. The app ships without an invented " +
                    "contact address: if none is configured, the About screen says so.",
            ),
        )
    }
}

@Composable
fun TermsPage(onBack: () -> Unit) {
    NightSky(Modifier.fillMaxSize(), starCount = 18, showGlow = false) {
        LegalPage(
            title = "Terms of Service",
            subtitle = "Version ${Terms.VERSION_LABEL} · ${Terms.LAST_UPDATED}",
            onBack = onBack,
            blocks = sections.map { it.title to it.body },
        )
    }
}

@Composable
fun LegalPage(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    blocks: List<Pair<String, String>>,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(40.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) { Text("←", style = MoonlitTypography.titleLarge, color = MoonlitColors.Silver) }
            Spacer(Modifier.width(8.dp))
            Text(title, style = MoonlitTypography.headlineMedium, color = MoonlitColors.Moonlight)
        }
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
        Spacer(Modifier.height(16.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            blocks.forEach { (heading, body) ->
                SectionLabel(heading)
                Spacer(Modifier.height(6.dp))
                Text(body, style = MoonlitTypography.bodyMedium, color = MoonlitColors.Silver.copy(alpha = 0.86f))
                Spacer(Modifier.height(18.dp))
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}
