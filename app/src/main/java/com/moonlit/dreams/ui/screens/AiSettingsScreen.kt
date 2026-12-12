package com.moonlit.dreams.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import com.moonlit.dreams.ui.components.TagChip
import com.moonlit.dreams.ui.components.ToggleRow
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AiSettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val settingsFlow = remember { container.settings.settings }
    val settingsState = settingsFlow.collectAsState(initial = container.settings.currentOrInitial)
    val settings: MoonlitSettings = settingsState.value
    val current = settings

    var selectedProvider by remember {
        mutableStateOf(AiProvider.fromId(container.settings.currentOrInitial.activeProviderId))
    }
    var keyInput by remember { mutableStateOf("") }
    var masked by remember { mutableStateOf<String?>(null) }
    var models by remember { mutableStateOf<List<AiModel>>(emptyList()) }
    var loadingModels by remember { mutableStateOf(false) }
    var modelError by remember { mutableStateOf<String?>(null) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }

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
        }.onSuccess { models = it }
            .onFailure { modelError = it.message ?: "Could not load the catalogue." }
        loadingModels = false
    }

    LaunchedEffect(selectedProvider.id) {
        refreshMasked()
        testResult = null
        models = emptyList()
        modelError = null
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

            SectionLabel("Dream sharing")
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Let MoonlitAI read matching dreams",
                description = "When enabled, MoonlitAI searches your journal locally and sends only the " +
                    "few entries that match your question to the provider. Off by default.",
                checked = current.aiConsent,
                onCheckedChange = { scope.launch { container.settings.setAiConsent(it) } },
            )
            if (!current.aiConsent) {
                Text(
                    "While this is off, MoonlitAI answers from conversation only and will tell you it " +
                        "cannot see your journal.",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.Amber,
                )
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel("Provider")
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

            Spacer(Modifier.height(18.dp))
            SectionLabel("API key")
            Spacer(Modifier.height(8.dp))
            MoonlitCard {
                if (masked != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Key stored", style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
                            Text(
                                masked ?: "",
                                style = MoonlitTypography.labelSmall,
                                color = MoonlitColors.SilverFaint,
                            )
                        }
                        GhostButton("Remove", danger = true) { confirmRemove = true }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Encrypted with a key held in the Android Keystore. It never leaves this device " +
                            "except as the Authorization header of your own requests to ${selectedProvider.displayName}.",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.SilverFaint,
                    )
                } else {
                    Text(
                        "No key stored for ${selectedProvider.displayName}.",
                        style = MoonlitTypography.bodyMedium,
                        color = MoonlitColors.SilverDim,
                    )
                }
                Spacer(Modifier.height(12.dp))
                FieldLabel(selectedProvider.keyHint)
                MoonlitTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    placeholder = "Paste your key",
                    keyboardType = KeyboardType.Password,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(
                        "Save key",
                        enabled = keyInput.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        container.keys.save(selectedProvider.id, keyInput)
                        keyInput = ""
                        refreshMasked()
                        testResult = "Key saved locally."
                        scope.launch { loadModels() }
                    }
                    GhostButton("Test", modifier = Modifier.weight(1f), enabled = !testing) {
                        val key = container.keys.load(selectedProvider.id)
                        if (key.isNullOrBlank()) {
                            testResult = "Save a key first."
                        } else {
                            testing = true
                            testResult = null
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val list = container.aiClient.fetchModels(selectedProvider, key)
                                        val model = list.firstOrNull()
                                            ?: throw IllegalStateException("No models returned.")
                                        container.aiClient.chat(
                                            selectedProvider,
                                            key,
                                            model.id,
                                            listOf(ChatTurn("user", "Reply with exactly: Moonlit Dreams is connected.")),
                                        )
                                        "Connected · ${list.size} models · replied using ${model.id}"
                                    }
                                }
                                testResult = result.getOrElse { it.message ?: "Connection failed." }
                                testing = false
                            }
                        }
                    }
                }
                if (testing) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            Modifier.width(14.dp).height(14.dp),
                            strokeWidth = 1.5.dp,
                            color = MoonlitColors.PaleCyanDim,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Testing…", style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
                    }
                }
                if (testResult != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        testResult ?: "",
                        style = MoonlitTypography.bodySmall,
                        color = if ((testResult ?: "").startsWith("Connected")) MoonlitColors.PaleCyan
                        else MoonlitColors.Rose,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Providers may charge for usage on your key. Their privacy policies and minimum ages " +
                        "apply. Moonlit Dreams never sees your key or your spend.",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel("Live model catalogue")
            Spacer(Modifier.height(8.dp))
            MoonlitCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                loadingModels -> "Fetching from ${selectedProvider.displayName}…"
                                modelError != null -> "Catalogue unavailable"
                                else -> "${models.size} chat models available"
                            },
                            style = MoonlitTypography.titleMedium,
                            color = MoonlitColors.Moonlight,
                        )
                        Text(
                            selectedProvider.apiBaseUrl + (selectedProvider.modelsPath ?: ""),
                            style = MoonlitTypography.labelSmall,
                            color = MoonlitColors.SilverFaint,
                        )
                    }
                    GhostButton("Refresh") { scope.launch { loadModels() } }
                }
                if (modelError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(modelError ?: "", style = MoonlitTypography.bodySmall, color = MoonlitColors.Rose)
                }
                if (models.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                        models.forEach { model ->
                            val selected = current.activeModelId == model.id &&
                                current.activeProviderId == selectedProvider.id
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MoonlitColors.SurfaceRaised else MoonlitColors.SurfaceSoft,
                                    )
                                    .clickable {
                                        scope.launch {
                                            container.settings.setActiveModel(selectedProvider.id, model.id)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Model lists are never hardcoded. They come from the provider's own catalogue endpoint " +
                        "and are cached briefly. If a model disappears upstream it stops appearing here.",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagChip("Docs", onClick = { })
                Spacer(Modifier.width(8.dp))
                Text(selectedProvider.docsUrl, style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    if (confirmRemove) {
        MoonlitDialog(
            title = "Remove this API key?",
            body = "The encrypted key and its Keystore entry will be deleted from this device. " +
                "You can revoke it at ${selectedProvider.displayName} too.",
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
                !hasKey -> "No key"
                selected -> "Selected"
                else -> "Key saved"
            },
            style = MoonlitTypography.labelSmall,
            color = if (hasKey) MoonlitColors.PaleCyan else MoonlitColors.SilverFaint,
        )
    }
}
