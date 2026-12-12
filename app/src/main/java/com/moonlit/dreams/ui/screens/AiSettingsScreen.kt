package com.moonlit.dreams.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.ai.AiModel
import com.moonlit.dreams.ai.AiProvider
import com.moonlit.dreams.ai.ChatTurn
import com.moonlit.dreams.data.prefs.MoonlitSettings
import com.moonlit.dreams.ui.components.FieldLabel
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitCard
import com.moonlit.dreams.ui.components.MoonlitDialog
import com.moonlit.dreams.ui.components.MoonlitTextField
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.PrimaryButton
import com.moonlit.dreams.ui.components.ScreenHeader
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.components.ToggleRow
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * MoonlitAI settings: provider, API key and the live model catalogue.
 *
 * Order matters here. The key is the first thing a new user needs, so it sits
 * directly under the provider choice, followed by the catalogue it unlocks.
 */
@Composable
fun AiSettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settingsFlow = remember { container.settings.settings }
    val settingsState = settingsFlow.collectAsState(initial = container.settings.currentOrInitial)
    val settings: MoonlitSettings = settingsState.value

    var selectedProvider by remember {
        mutableStateOf(AiProvider.fromId(container.settings.currentOrInitial.activeProviderId))
    }
    var keyInput by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    var masked by remember { mutableStateOf<String?>(null) }
    var models by remember { mutableStateOf<List<AiModel>>(emptyList()) }
    var loadingModels by remember { mutableStateOf(false) }
    var modelError by remember { mutableStateOf<String?>(null) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testOk by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var showAllModels by remember { mutableStateOf(false) }

    fun refreshMasked() {
        masked = container.keys.masked(selectedProvider.id)
    }

    suspend fun loadModels() {
        loadingModels = true
        modelError = null
        runCatching {
            withContext(Dispatchers.IO) {
                container.aiClient.fetchModels(selectedProvider, container.keys.load(selectedProvider.id))
            }
        }.onSuccess { list ->
            models = list
            // Never leave the app pointing at a model that just vanished, and
            // never invent one: only ever default to something the provider listed.
            val current = container.settings.currentOrInitial
            val stillValid = current.activeProviderId == selectedProvider.id &&
                list.any { it.id == current.activeModelId }
            if (!stillValid) {
                container.settings.setActiveModel(
                    selectedProvider.id,
                    list.firstOrNull()?.id.orEmpty(),
                )
            }
        }.onFailure { modelError = it.message ?: "Could not load the catalogue." }
        loadingModels = false
    }

    LaunchedEffect(selectedProvider.id) {
        refreshMasked()
        testResult = null
        models = emptyList()
        modelError = null
        showAllModels = false
        loadModels()
    }

    NightSky(Modifier.fillMaxSize(), starCount = 16, showGlow = false) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(20.dp))
            ScreenHeader(
                title = "MoonlitAI",
                subtitle = "Bring your own key · models are discovered live",
                onBack = onBack,
            )

            // ------------------------------------------------------------ step 1
            SectionLabel("1 · Choose a provider")
            Spacer(Modifier.height(8.dp))
            Column {
                AiProvider.entries.chunked(2).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { provider ->
                            ProviderCard(
                                provider = provider,
                                selected = provider == selectedProvider,
                                hasKey = container.keys.has(provider.id),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    selectedProvider = provider
                                    keyInput = ""
                                    scope.launch { container.settings.setActiveModel(provider.id, "") }
                                },
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                selectedProvider.notes,
                style = MoonlitTypography.bodySmall,
                color = MoonlitColors.SilverFaint,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(selectedProvider.docsUrl)),
                            )
                        }
                    }
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    "Get a key from ${selectedProvider.displayName} →",
                    style = MoonlitTypography.labelMedium,
                    color = MoonlitColors.PaleCyan,
                )
            }

            // ------------------------------------------------------------ step 2
            Spacer(Modifier.height(22.dp))
            SectionLabel("2 · Paste your API key")
            Spacer(Modifier.height(8.dp))
            MoonlitCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (masked != null) "Key saved on this device" else "No key yet",
                            style = MoonlitTypography.titleMedium,
                            color = MoonlitColors.Moonlight,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            masked ?: selectedProvider.keyHint,
                            style = MoonlitTypography.labelSmall,
                            color = if (masked != null) MoonlitColors.PaleCyan else MoonlitColors.SilverFaint,
                        )
                    }
                    if (masked != null) {
                        GhostButton("Remove", danger = true) { confirmRemove = true }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FieldLabel(if (masked != null) "Replace key" else "Your key")
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (keyVisible) "Hide" else "Show",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.SilverDim,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { keyVisible = !keyVisible }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                MoonlitTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it.trim() },
                    placeholder = selectedProvider.keyHint,
                    keyboardType = KeyboardType.Password,
                    visualTransformation = if (keyVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(
                        "Save key",
                        enabled = keyInput.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        container.keys.save(selectedProvider.id, keyInput)
                        keyInput = ""
                        keyVisible = false
                        refreshMasked()
                        testOk = true
                        testResult = "Saved. Encrypted with the Android Keystore."
                        scope.launch { loadModels() }
                    }
                    GhostButton(
                        "Test connection",
                        modifier = Modifier.weight(1f),
                        enabled = !testing,
                    ) {
                        val key = container.keys.load(selectedProvider.id)
                        if (key.isNullOrBlank()) {
                            testOk = false
                            testResult = "Save a key first, then test it."
                        } else {
                            testing = true
                            testOk = false
                            testResult = null
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val list = container.aiClient.fetchModels(selectedProvider, key)
                                        val model = list.firstOrNull()
                                            ?: throw IllegalStateException("The provider returned no models.")
                                        container.aiClient.chat(
                                            selectedProvider,
                                            key,
                                            model.id,
                                            listOf(
                                                ChatTurn(
                                                    "user",
                                                    "Reply with exactly: Moonlit Dreams is connected.",
                                                ),
                                            ),
                                        )
                                        "Connected · ${list.size} models · replied using ${model.id}"
                                    }
                                }
                                result.onSuccess {
                                    testOk = true
                                    testResult = it
                                }.onFailure {
                                    testOk = false
                                    testResult = it.message ?: "Connection failed."
                                }
                                testing = false
                            }
                        }
                    }
                }
                if (testing) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            Modifier.size(14.dp),
                            strokeWidth = 1.5.dp,
                            color = MoonlitColors.PaleCyanDim,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Testing…", style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
                    }
                }
                if (testResult != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        testResult ?: "",
                        style = MoonlitTypography.bodySmall,
                        color = if (testOk) MoonlitColors.PaleCyan else MoonlitColors.Rose,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Providers may charge for usage on your key, and their own privacy policies and " +
                        "minimum ages apply. Your key is stored encrypted on this device and is only ever " +
                        "sent to ${selectedProvider.displayName}.",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
            }

            // ------------------------------------------------------------ step 3
            Spacer(Modifier.height(22.dp))
            SectionLabel("3 · Pick a model")
            Spacer(Modifier.height(8.dp))
            MoonlitCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                loadingModels -> "Fetching from ${selectedProvider.displayName}…"
                                modelError != null -> "Catalogue unavailable"
                                models.isEmpty() -> "No chat models"
                                else -> "${models.size} chat models available"
                            },
                            style = MoonlitTypography.titleMedium,
                            color = MoonlitColors.Moonlight,
                        )
                        Text(
                            selectedProvider.apiBaseUrl.removePrefix("https://") +
                                (selectedProvider.modelsPath ?: ""),
                            style = MoonlitTypography.labelSmall,
                            color = MoonlitColors.SilverFaint,
                        )
                    }
                    GhostButton("Refresh") { scope.launch { loadModels() } }
                }

                if (modelError != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(modelError ?: "", style = MoonlitTypography.bodySmall, color = MoonlitColors.Rose)
                }

                if (models.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    val visible = if (showAllModels) models else models.take(6)
                    // The list is rendered inline: one scroll container per screen.
                    visible.forEach { model ->
                        val selected = settings.activeModelId == model.id &&
                            settings.activeProviderId == selectedProvider.id
                        ModelRow(model = model, selected = selected) {
                            scope.launch {
                                container.settings.setActiveModel(selectedProvider.id, model.id)
                            }
                        }
                    }
                    if (models.size > 6) {
                        Spacer(Modifier.height(6.dp))
                        GhostButton(
                            if (showAllModels) "Show fewer" else "Show all ${models.size} models",
                            modifier = Modifier.fillMaxWidth(),
                        ) { showAllModels = !showAllModels }
                    }
                } else if (!loadingModels && modelError == null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No models were returned. That is usually a key problem — add or test your key above.",
                        style = MoonlitTypography.bodySmall,
                        color = MoonlitColors.SilverDim,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Model lists are never hardcoded: they come from the provider's own catalogue " +
                        "endpoint and are cached briefly. A model that disappears upstream stops " +
                        "appearing here.",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
            }

            // -------------------------------------------------------------- sharing
            Spacer(Modifier.height(22.dp))
            SectionLabel("Dream sharing")
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Let MoonlitAI read matching dreams",
                description = "Off by default. When on, MoonlitAI searches your journal on this device " +
                    "and sends only the few entries that match your question to the provider — never " +
                    "the whole journal.",
                checked = settings.aiConsent,
                onCheckedChange = { scope.launch { container.settings.setAiConsent(it) } },
            )
            if (!settings.aiConsent) {
                Text(
                    "While this is off, MoonlitAI answers from your messages only and will say that it " +
                        "cannot see your journal.",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.Amber,
                )
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    if (confirmRemove) {
        MoonlitDialog(
            title = "Remove this API key?",
            body = "The encrypted key and its Keystore entry will be deleted from this device. " +
                "You can also revoke it at ${selectedProvider.displayName}.",
            confirmLabel = "Remove",
            dismissLabel = "Keep",
            onConfirm = {
                container.keys.remove(selectedProvider.id)
                masked = null
                testResult = null
                confirmRemove = false
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

@Composable
private fun ModelRow(model: AiModel, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MoonlitColors.SurfaceRaised else MoonlitColors.SurfaceSoft)
            .border(
                1.dp,
                if (selected) MoonlitColors.PaleCyan.copy(alpha = 0.35f) else MoonlitColors.OutlineSoft,
                RoundedCornerShape(10.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                model.displayName,
                style = MoonlitTypography.bodyMedium,
                color = MoonlitColors.Moonlight,
                maxLines = 1,
            )
            Text(
                model.id + (model.contextLength?.let { " · ${it / 1000}k ctx" } ?: ""),
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
                maxLines = 1,
            )
        }
        if (selected) {
            Text("✓", style = MoonlitTypography.labelLarge, color = MoonlitColors.PaleCyan)
        }
    }
}

@Composable
private fun ProviderCard(
    provider: AiProvider,
    selected: Boolean,
    hasKey: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MoonlitColors.SurfaceRaised else MoonlitColors.Surface)
            .border(
                1.dp,
                if (selected) MoonlitColors.PaleCyan.copy(alpha = 0.45f) else MoonlitColors.OutlineSoft,
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(12.dp),
    ) {
        Text(provider.displayName, style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
        Spacer(Modifier.height(3.dp))
        Text(
            when {
                hasKey && selected -> "Key saved · selected"
                hasKey -> "Key saved"
                selected -> "Selected · no key"
                else -> "No key"
            },
            style = MoonlitTypography.labelSmall,
            color = if (hasKey) MoonlitColors.PaleCyan else MoonlitColors.SilverFaint,
        )
    }
}
