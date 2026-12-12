package com.moonlit.dreams.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.ai.AiException
import com.moonlit.dreams.ai.AiModel
import com.moonlit.dreams.ai.AiProvider
import com.moonlit.dreams.ai.ChatTurn
import com.moonlit.dreams.ai.MoonlitPersona
import com.moonlit.dreams.data.model.ChatMessageEntity
import com.moonlit.dreams.data.model.ConversationEntity
import com.moonlit.dreams.data.prefs.MoonlitSettings
import com.moonlit.dreams.ui.components.CrescentMoon
import com.moonlit.dreams.ui.components.EmptyState
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitDialog
import com.moonlit.dreams.ui.components.MoonlitTextField
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.PrimaryButton
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ChatScreen(
    container: AppContainer,
    onOpenDream: (Long) -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val settingsFlow = remember { container.settings.settings }
    val settings by settingsFlow.collectAsState(initial = container.settings.currentOrInitial)
    val conversations by container.chat.conversations.collectAsState(initial = emptyList())

    var activeConversationId by remember { mutableStateOf<Long?>(null) }
    var showConversationList by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var streamingJob by remember { mutableStateOf<Job?>(null) }
    var streaming by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    /** True when the error is something the MoonlitAI settings screen can fix. */
    var errorNeedsSettings by remember { mutableStateOf(false) }
    var pendingRetry by remember { mutableStateOf<String?>(null) }
    var models by remember { mutableStateOf<List<AiModel>>(emptyList()) }
    var modelsLoading by remember { mutableStateOf(false) }
    var modelsError by remember { mutableStateOf<String?>(null) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showProviderPicker by remember { mutableStateOf(false) }

    val current = settings
    val provider = AiProvider.fromId(current.activeProviderId)
    val providerId = provider.id
    val modelId = current.activeModelId
    val conversationId = activeConversationId

    val messagesFlow = remember(conversationId) {
        if (conversationId != null) container.chat.messages(conversationId)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }
    val messages by messagesFlow.collectAsState(initial = emptyList())

    // Load the live model catalogue for the selected provider.
    suspend fun loadModels() {
        modelsLoading = true
        modelsError = null
        runCatching {
            val key = container.keys.load(providerId)
            container.aiClient.fetchModels(provider, key)
        }.onSuccess {
            models = it
            // Keep the remembered model only if the provider still offers it.
            if (it.none { m -> m.id == modelId }) {
                if (conversationId != null) {
                    container.chat.setModel(conversationId, providerId, it.first().id)
                } else {
                    container.settings.setActiveModel(providerId, it.first().id)
                }
            }
        }.onFailure {
            modelsError = it.message ?: "Could not load models."
        }
        modelsLoading = false
    }

    LaunchedEffect(providerId) { loadModels() }

    LaunchedEffect(conversations, activeConversationId) {
        if (activeConversationId == null && conversations.isNotEmpty()) {
            activeConversationId = conversations.first().id
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.content) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    suspend fun createConversationAndSelect(title: String): Long {
        val newId = container.chat.createConversation(
            title = title,
            providerId = providerId,
            modelId = modelId.ifBlank { "" },
        )
        activeConversationId = newId
        return newId
    }

    fun send(text: String) {
        if (text.isBlank()) return
        val activeProvider = provider
        val apiKey = container.keys.load(activeProvider.id)
        if (apiKey.isNullOrBlank()) {
            errorMessage = "Add an ${activeProvider.displayName} API key in Settings → MoonlitAI to talk."
            errorNeedsSettings = true
            return
        }
        errorMessage = null
        errorNeedsSettings = false
        pendingRetry = null
        val chosenModel = (if (current.activeModelId.isNotBlank()) current.activeModelId
        else models.firstOrNull()?.id)
        if (chosenModel.isNullOrBlank()) {
            errorMessage = "Choose a model first — tap the model chip above the composer."
            errorNeedsSettings = true
            return
        }
        draft = ""
        streaming = true
        streamingJob = scope.launch {
            val convoId = conversationId ?: createConversationAndSelect(
                container.chat.titleFromFirstMessage(text),
            )
            container.chat.addMessage(
                ChatMessageEntity(
                    conversationId = convoId,
                    role = "user",
                    content = text,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            val history = container.chat.withMessages(convoId)
            val dreamSharing = current.aiConsent
            val retrieval = if (dreamSharing) container.retriever.retrieve(text) else
                com.moonlit.dreams.ai.DreamRetriever.Retrieval(emptyList(), "", false)
            val shortlist = container.retriever.describeShortlist(retrieval.candidates)
            val systemPrompt = MoonlitPersona.systemPrompt(
                dreams = retrieval.candidates,
                contextBlock = retrieval.contextBlock,
                dreamSharingEnabled = dreamSharing,
                shortlist = shortlist,
            )
            val turns = buildList {
                add(ChatTurn("system", systemPrompt))
                history.takeLast(20).forEach { message ->
                    if (!message.isError) add(ChatTurn(message.role, message.content))
                }
            }
            val assistantId = container.chat.addMessage(
                ChatMessageEntity(
                    conversationId = convoId,
                    role = "assistant",
                    content = "",
                    createdAt = System.currentTimeMillis(),
                    isStreaming = true,
                    modelId = chosenModel,
                ),
            )
            val builder = StringBuilder()
            try {
                container.aiClient.streamChat(activeProvider, apiKey, chosenModel, turns)
                    .collect { delta ->
                        builder.append(delta)
                        container.chat.updateMessage(
                            ChatMessageEntity(
                                id = assistantId,
                                conversationId = convoId,
                                role = "assistant",
                                content = builder.toString(),
                                createdAt = System.currentTimeMillis(),
                                isStreaming = true,
                                modelId = chosenModel,
                            ),
                        )
                    }
                val finalText = builder.toString().ifBlank { "(no response)" }
                val linked = MoonlitPersona.extractDreamLinks(finalText).firstOrNull()
                val linkedDream = linked?.let { container.dreams.byId(it) }
                container.chat.updateMessage(
                    ChatMessageEntity(
                        id = assistantId,
                        conversationId = convoId,
                        role = "assistant",
                        content = finalText,
                        createdAt = System.currentTimeMillis(),
                        isStreaming = false,
                        modelId = chosenModel,
                        linkedDreamId = linkedDream?.id,
                        linkedDreamTitle = linkedDream?.title,
                    ),
                )
                container.chat.touch(convoId)
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                // The user pressed Stop: keep whatever streamed in, mark it complete.
                val partial = builder.toString()
                if (partial.isBlank()) {
                    container.chat.deleteMessage(assistantId)
                } else {
                    container.chat.finishStreaming(assistantId, partial)
                }
                throw cancel
            } catch (e: AiException) {
                val partial = builder.toString()
                if (partial.isBlank()) {
                    container.chat.deleteMessage(assistantId)
                    container.chat.addMessage(
                        ChatMessageEntity(
                            conversationId = convoId,
                            role = "assistant",
                            content = e.message ?: "Something went wrong.",
                            createdAt = System.currentTimeMillis(),
                            isError = true,
                            modelId = chosenModel,
                        ),
                    )
                    pendingRetry = text
                } else {
                    container.chat.finishStreaming(assistantId, partial)
                }
                errorMessage = e.message
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                container.chat.deleteMessage(assistantId)
                container.chat.addMessage(
                    ChatMessageEntity(
                        conversationId = convoId,
                        role = "assistant",
                        content = e.message ?: "Something went wrong.",
                        createdAt = System.currentTimeMillis(),
                        isError = true,
                        modelId = chosenModel,
                    ),
                )
                pendingRetry = text
            } finally {
                streaming = false
                streamingJob = null
            }
        }
    }

    NightSky(Modifier.fillMaxSize(), starCount = 26, showGlow = false) {
        Column(Modifier.fillMaxSize()) {
            // ---------------------------------------------------------- header
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MoonlitColors.Midnight.copy(alpha = 0.92f))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CrescentMoon(Modifier.size(34.dp), glow = 0.4f)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("MoonlitAI", style = MoonlitTypography.titleLarge, color = MoonlitColors.Moonlight)
                    Text(
                        conversations.firstOrNull { it.id == activeConversationId }?.title ?: "New conversation",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.SilverFaint,
                        maxLines = 1,
                    )
                }
                HeaderAction("Chats") { showConversationList = true }
                Spacer(Modifier.width(6.dp))
                HeaderAction("+") {
                    scope.launch {
                        val newId = container.chat.createConversation(
                            title = "New conversation",
                            providerId = providerId,
                            modelId = current.activeModelId,
                        )
                        activeConversationId = newId
                        errorMessage = null
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(MoonlitColors.OutlineSoft))

            // ---------------------------------------------------------- messages
            Box(Modifier.weight(1f)) {
                when {
                    messages.isEmpty() -> WelcomePanel(
                        settings = current,
                        onPickStarter = { starter -> draft = starter },
                        onOpenSettings = onOpenAiSettings,
                    )
                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item { Spacer(Modifier.height(12.dp)) }
                        items(messages, key = { it.id }) { message ->
                            MessageBubble(
                                message = message,
                                onOpenDream = onOpenDream,
                                onCopy = { },
                                onRetry = { pendingRetry?.let { send(it) } },
                            )
                        }
                        if (streaming && messages.lastOrNull()?.content.isNullOrBlank()) {
                            item { ThinkingBubble() }
                        }
                        item { Spacer(Modifier.height(12.dp)) }
                    }
                }
            }

            AnimatedVisibility(visible = errorMessage != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MoonlitColors.Danger.copy(alpha = 0.12f))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        errorMessage ?: "",
                        style = MoonlitTypography.bodySmall,
                        color = MoonlitColors.Rose,
                        modifier = Modifier.weight(1f),
                    )
                    if (errorNeedsSettings) {
                        Text(
                            "Open settings",
                            style = MoonlitTypography.labelMedium,
                            color = MoonlitColors.PaleCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    errorMessage = null
                                    errorNeedsSettings = false
                                    onOpenAiSettings()
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    if (pendingRetry != null) {
                        Text(
                            "Retry",
                            style = MoonlitTypography.labelMedium,
                            color = MoonlitColors.PaleCyan,
                            modifier = Modifier.clickable { pendingRetry?.let { send(it) } },
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        "×",
                        style = MoonlitTypography.titleMedium,
                        color = MoonlitColors.SilverFaint,
                        modifier = Modifier.clickable {
                            errorMessage = null
                            errorNeedsSettings = false
                            pendingRetry = null
                        },
                    )
                }
            }

            // -------------------------------------------------------- composer
            Column(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .background(MoonlitColors.SurfaceSoft)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Provider chip
                    ComposerChip(text = provider.displayName) { showProviderPicker = true }
                    // Model chip (always populated from the live catalogue)
                    ComposerChip(
                        text = when {
                            modelsLoading -> "Loading models…"
                            modelsError != null -> "Models unavailable"
                            current.activeModelId.isNotBlank() -> shortModelName(current.activeModelId)
                            models.isNotEmpty() -> "Select model"
                            else -> "No models"
                        },
                        accent = modelsError == null && models.isNotEmpty(),
                    ) { if (models.isNotEmpty()) showModelPicker = true else scope.launch { loadModels() } }
                    Spacer(Modifier.weight(1f))
                    if (streaming) {
                        Text(
                            "Stop",
                            style = MoonlitTypography.labelLarge,
                            color = MoonlitColors.Rose,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, MoonlitColors.Danger.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .clickable {
                                    streamingJob?.cancel()
                                    streaming = false
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.weight(1f)) {
                        MoonlitTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = "Type a message…",
                            minHeight = 46,
                            singleLine = false,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Default,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (draft.isBlank() || streaming) MoonlitColors.SurfaceRaised
                                else MoonlitColors.Moonlight,
                            )
                            .clickable(enabled = draft.isNotBlank() && !streaming) { send(draft) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "↑",
                            style = MoonlitTypography.titleLarge,
                            color = if (draft.isBlank() || streaming) MoonlitColors.SilverFaint
                            else MoonlitColors.Midnight,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (!current.aiConsent) {
                        "Dream sharing is off — MoonlitAI cannot see your journal. Enable it in Settings → MoonlitAI."
                    } else {
                        "Dream excerpts relevant to your question are sent to ${provider.displayName}. " +
                            "That provider may charge for usage."
                    },
                    style = MoonlitTypography.labelSmall,
                    color = if (current.aiConsent) MoonlitColors.SilverFaint else MoonlitColors.Amber,
                )
            }
        }
    }

    // --------------------------------------------------------------- dialogs
    if (showProviderPicker) {
        ProviderPickerDialog(
            current = provider,
            onDismiss = { showProviderPicker = false },
            onSelect = { chosen ->
                scope.launch {
                    container.settings.setActiveModel(chosen.id, "")
                    conversationId?.let { container.chat.setModel(it, chosen.id, "") }
                    showProviderPicker = false
                    models = emptyList()
                    modelsError = null
                    loadModels()
                }
            },
        )
    }

    if (showModelPicker) {
        ModelPickerDialog(
            models = models,
            loading = modelsLoading,
            error = modelsError,
            selected = current.activeModelId,
            providerName = provider.displayName,
            onRefresh = { scope.launch { loadModels() } },
            onDismiss = { showModelPicker = false },
            onSelect = { model ->
                scope.launch {
                    container.settings.setActiveModel(providerId, model.id)
                    conversationId?.let { container.chat.setModel(it, providerId, model.id) }
                    showModelPicker = false
                }
            },
        )
    }

    if (showConversationList) {
        ConversationListDialog(
            conversations = conversations,
            onDismiss = { showConversationList = false },
            onOpen = {
                activeConversationId = it.id
                scope.launch {
                    container.settings.setActiveModel(it.providerId, it.modelId)
                }
                showConversationList = false
            },
            onRename = { conversation, title ->
                scope.launch { container.chat.rename(conversation.id, title) }
            },
            onDelete = { conversation ->
                scope.launch {
                    container.chat.delete(conversation.id)
                    if (activeConversationId == conversation.id) activeConversationId = null
                }
            },
            onNew = {
                scope.launch {
                    activeConversationId = container.chat.createConversation(
                        "New conversation",
                        providerId,
                        current.activeModelId,
                    )
                    showConversationList = false
                }
            },
        )
    }
}

@Composable
private fun HeaderAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MoonlitTypography.labelLarge,
        color = MoonlitColors.SilverDim,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MoonlitColors.Surface)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

@Composable
private fun ComposerChip(text: String, accent: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, MoonlitColors.OutlineSoft, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MoonlitTypography.labelSmall,
            color = if (accent) MoonlitColors.PaleCyan else MoonlitColors.SilverDim,
            maxLines = 1,
        )
        Spacer(Modifier.width(5.dp))
        Text("▾", style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
    }
}

private fun shortModelName(id: String): String =
    if (id.length <= 26) id else id.take(24) + "…"

@Composable
private fun WelcomePanel(
    settings: MoonlitSettings,
    onPickStarter: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val provider = AiProvider.fromId(settings.activeProviderId)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(36.dp))
        CrescentMoon(Modifier.size(120.dp), glow = 0.7f)
        Spacer(Modifier.height(20.dp))
        Text(
            MoonlitPersona.greeting(),
            style = MoonlitTypography.headlineSmall,
            color = MoonlitColors.Moonlight,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "I can search your journal locally to find a dream you half-remember, notice patterns, " +
                "or simply talk about the night.",
            style = MoonlitTypography.bodyMedium,
            color = MoonlitColors.SilverFaint,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        SectionLabel("Try asking")
        Spacer(Modifier.height(10.dp))
        listOf(
            "I saw a dream with a fox running — can you find it?",
            "What keeps showing up in my dreams lately?",
            "Compare my last two water dreams.",
            "Help me set an intention for tonight.",
        ).forEach { starter ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MoonlitColors.Surface)
                    .clickable { onPickStarter(starter) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    starter,
                    style = MoonlitTypography.bodyMedium,
                    color = MoonlitColors.Silver,
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        if (!settings.aiConsent) {
            Text(
                "Dream sharing is off. MoonlitAI will not see your journal until you enable it.",
                style = MoonlitTypography.bodySmall,
                color = MoonlitColors.Amber,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
        }
        GhostButton("MoonlitAI settings · ${provider.displayName}") { onOpenSettings() }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessageEntity,
    onOpenDream: (Long) -> Unit,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val isUser = message.role == "user"
    Column(Modifier.fillMaxWidth()) {
        if (!isUser) {
            Text(
                "MOONLITAI",
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
                modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        ) {
            Column(
                Modifier
                    .fillMaxWidth(if (isUser) 0.86f else 0.94f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        when {
                            message.isError -> MoonlitColors.Danger.copy(alpha = 0.12f)
                            isUser -> MoonlitColors.SurfaceRaised
                            else -> MoonlitColors.Surface
                        },
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                val display = if (isUser) message.content
                else MoonlitPersona.cleanForDisplay(message.content)
                if (display.isNotBlank()) {
                    Text(
                        display,
                        style = MoonlitTypography.bodyLarge,
                        color = if (message.isError) MoonlitColors.Rose else
                            if (isUser) MoonlitColors.Moonlight else MoonlitColors.Silver,
                    )
                }
                if (message.isStreaming) {
                    Spacer(Modifier.height(6.dp))
                    Text("…", style = MoonlitTypography.bodyMedium, color = MoonlitColors.PaleCyanDim)
                }
                if (message.linkedDreamId != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MoonlitColors.PaleCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable { onOpenDream(message.linkedDreamId) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("🌙", style = MoonlitTypography.bodyMedium)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "View dream" + (message.linkedDreamTitle?.takeIf { it.isNotBlank() }
                                ?.let { " · ${it.take(28)}" } ?: "") + " →",
                            style = MoonlitTypography.labelMedium,
                            color = MoonlitColors.PaleCyan,
                        )
                    }
                }
                if (!isUser && !message.isStreaming && message.content.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Text(
                            "Copy",
                            style = MoonlitTypography.labelSmall,
                            color = MoonlitColors.SilverFaint,
                            modifier = Modifier
                                .clickable {
                                    clipboard.setText(AnnotatedString(MoonlitPersona.cleanForDisplay(message.content)))
                                    onCopy()
                                }
                                .padding(end = 14.dp),
                        )
                        message.modelId?.let {
                            Text(
                                shortModelName(it),
                                style = MoonlitTypography.labelSmall,
                                color = MoonlitColors.SilverFaint.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
                if (message.isError) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tap Retry above to try again.",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.SilverFaint,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThinkingBubble() {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp)) {
        Text("🌙", style = MoonlitTypography.bodyMedium)
        Spacer(Modifier.width(8.dp))
        Text("MoonlitAI is thinking…", style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverFaint)
    }
}

@Composable
private fun ProviderPickerDialog(
    current: AiProvider,
    onDismiss: () -> Unit,
    onSelect: (AiProvider) -> Unit,
) {
    MoonlitDialog(
        title = "AI provider",
        body = "Each provider needs your own API key. Models are read live from the provider.",
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        confirmLabel = "Close",
        showConfirm = false,
        content = {
            Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 380.dp)) {
                AiProvider.entries.forEach { provider ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (provider == current) MoonlitColors.SurfaceRaised else MoonlitColors.SurfaceSoft,
                            )
                            .clickable { onSelect(provider) }
                            .padding(12.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(provider.displayName, style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
                            Text(
                                if (provider.modelsPath != null) "Live model catalogue" else "No model catalogue",
                                style = MoonlitTypography.labelSmall,
                                color = MoonlitColors.SilverFaint,
                            )
                        }
                        if (provider == current) {
                            Text("✓", style = MoonlitTypography.titleMedium, color = MoonlitColors.PaleCyan)
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun ModelPickerDialog(
    models: List<AiModel>,
    loading: Boolean,
    error: String?,
    selected: String,
    providerName: String,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (AiModel) -> Unit,
) {
    MoonlitDialog(
        title = "Model",
        body = "Live from $providerName · ${models.size} available",
        confirmLabel = "Close",
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        showConfirm = false,
        content = {
            Column {
                if (loading) {
                    Text("Loading catalogue…", style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverDim)
                }
                if (error != null) {
                    Text(error, style = MoonlitTypography.bodySmall, color = MoonlitColors.Rose)
                }
                Column(
                    Modifier
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    models.forEach { model ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (model.id == selected) MoonlitColors.SurfaceRaised else MoonlitColors.SurfaceSoft,
                                )
                                .clickable { onSelect(model) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    model.displayName,
                                    style = MoonlitTypography.titleMedium,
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
                            if (model.id == selected) {
                                Text("✓", style = MoonlitTypography.titleMedium, color = MoonlitColors.PaleCyan)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GhostButton("Refresh models", modifier = Modifier.fillMaxWidth(), onClick = onRefresh)
            }
        },
    )
}

@Composable
private fun ConversationListDialog(
    conversations: List<ConversationEntity>,
    onDismiss: () -> Unit,
    onOpen: (ConversationEntity) -> Unit,
    onRename: (ConversationEntity, String) -> Unit,
    onDelete: (ConversationEntity) -> Unit,
    onNew: () -> Unit,
) {
    var renaming by remember { mutableStateOf<ConversationEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<ConversationEntity?>(null) }

    MoonlitDialog(
        title = "Conversations",
        body = "Stored on this device only.",
        confirmLabel = "Close",
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        showConfirm = false,
        content = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                conversations.forEach { convo ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoonlitColors.SurfaceSoft)
                            .clickable { onOpen(convo) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                convo.title,
                                style = MoonlitTypography.titleMedium,
                                color = MoonlitColors.Moonlight,
                                maxLines = 1,
                            )
                            Text(
                                convo.updatedAt.let {
                                    Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                                        .format(DateTimeFormatter.ofPattern("d MMM · HH:mm"))
                                } + " · " + AiProvider.fromId(convo.providerId).displayName,
                                style = MoonlitTypography.labelSmall,
                                color = MoonlitColors.SilverFaint,
                            )
                        }
                        Text(
                            "Rename",
                            style = MoonlitTypography.labelSmall,
                            color = MoonlitColors.PaleCyan,
                            modifier = Modifier
                                .clickable { renaming = convo; renameText = convo.title }
                                .padding(horizontal = 6.dp),
                        )
                        Text(
                            "Delete",
                            style = MoonlitTypography.labelSmall,
                            color = MoonlitColors.Rose,
                            modifier = Modifier
                                .clickable { deleting = convo }
                                .padding(horizontal = 6.dp),
                        )
                    }
                }
                if (conversations.isEmpty()) {
                    Text("No conversations yet.", style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverFaint)
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton("New conversation", modifier = Modifier.fillMaxWidth(), onClick = onNew)
            }
        },
    )

    if (renaming != null) {
        var text by remember { mutableStateOf(renameText) }
        MoonlitDialog(
            title = "Rename conversation",
            confirmLabel = "Save",
            dismissLabel = "Cancel",
            onConfirm = { onRename(renaming!!, text.ifBlank { "Untitled" }); renaming = null },
            onDismiss = { renaming = null },
            content = {
                MoonlitTextField(value = text, onValueChange = { text = it }, placeholder = "Title")
            },
        )
    }
    if (deleting != null) {
        MoonlitDialog(
            title = "Delete conversation?",
            body = "The messages in this conversation will be removed from this device.",
            confirmLabel = "Delete",
            dismissLabel = "Keep",
            onConfirm = { onDelete(deleting!!); deleting = null },
            onDismiss = { deleting = null },
        )
    }
}
