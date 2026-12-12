package com.moonlit.dreams.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.data.voice.DreamRecorder
import com.moonlit.dreams.ui.components.ErrorText
import com.moonlit.dreams.ui.components.FieldLabel
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitTextField
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.PrimaryButton
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.components.TagChip
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val suggestedTags = listOf(
    "flying", "water", "chase", "family", "school", "forest", "animals",
    "falling", "nightmare", "spiritual", "home", "ocean", "stranger",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DreamEditScreen(
    container: AppContainer,
    dreamId: Long?,
    onClose: () -> Unit,
    onSaved: (Long) -> Unit,
    asOverlay: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var existing by remember { mutableStateOf<DreamEntity?>(null) }
    var loading by remember { mutableStateOf(dreamId != null) }

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var isLucid by remember { mutableStateOf(false) }
    var mood by remember { mutableStateOf(3) }
    val tags = remember { mutableStateListOf<String>() }
    var tagInput by remember { mutableStateOf("") }
    var dreamedAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var voiceFile by remember { mutableStateOf<String?>(null) }
    var voiceDuration by remember { mutableStateOf(0L) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    // voice capture
    var recording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<DreamRecorder?>(null) }
    val dictation = com.moonlit.dreams.ui.rememberDictation { spoken ->
        body = if (body.isBlank()) spoken else "$body\n$spoken"
    }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(dreamId) {
        if (dreamId != null) {
            val loaded = withContext(Dispatchers.IO) { container.dreams.byId(dreamId) }
            if (loaded != null) {
                existing = loaded
                title = loaded.title
                body = loaded.body
                isLucid = loaded.isLucid
                mood = loaded.mood
                tags.clear(); tags.addAll(loaded.tags)
                dreamedAt = loaded.dreamedAt
                voiceFile = loaded.voiceNotePath
                voiceDuration = loaded.voiceNoteDurationMs
            }
            loading = false
        }
    }

    LaunchedEffect(recording) {
        if (recording) {
            recordSeconds = 0
            while (recording) {
                delay(1000)
                recordSeconds++
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { player?.release() }
        }
    }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            // Permission granted: dictation runs on-device and a raw note can follow.
            dictation.start()
        } else {
            error = "Microphone permission is needed to record a voice note. You can still type your dream."
        }
    }

    fun startRecording() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            runCatching {
                val r = DreamRecorder(context, container.voiceNotes.newFile())
                r.start()
                recorder = r
                recording = true
            }.onFailure { error = "Could not start recording: ${it.message}" }
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun stopRecording() {
        val r = recorder ?: return
        recording = false
        val result = r.stop()
        recorder = null
        if (result != null && result.second > 400) {
            container.voiceNotes.delete(voiceFile)
            voiceFile = result.first.name
            voiceDuration = result.second
        } else {
            error = "That recording was too short to keep."
        }
    }

    fun togglePlayback() {
        if (playing) {
            runCatching { player?.stop(); player?.release() }
            player = null
            playing = false
            return
        }
        val file = container.voiceNotes.fileFor(voiceFile) ?: return
        val mp = MediaPlayer()
        runCatching {
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener { playing = false }
            mp.prepare()
            mp.start()
            player = mp
            playing = true
        }
    }

    fun save() {
        if (body.isBlank() && voiceFile == null) {
            error = "Write a few words — even fragments help."
            return
        }
        saving = true
        scope.launch {
            val now = System.currentTimeMillis()
            val record = DreamEntity(
                id = existing?.id ?: 0L,
                title = title.trim(),
                body = body.trim(),
                dreamedAt = dreamedAt,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                isLucid = isLucid,
                tags = tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct(),
                mood = mood,
                voiceNotePath = voiceFile,
                voiceNoteDurationMs = voiceDuration,
            )
            val id = container.dreams.save(record)
            saving = false
            onSaved(if (id == 0L) record.id else id)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (asOverlay) MoonlitColors.Midnight else Color.Transparent),
    ) {
        NightSky(Modifier.fillMaxSize(), starCount = 22, showGlow = false) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Close",
                        style = MoonlitTypography.labelLarge,
                        color = MoonlitColors.SilverDim,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onClose() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (existing == null) "New dream" else "Edit dream",
                        style = MoonlitTypography.labelMedium,
                        color = MoonlitColors.SilverFaint,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    if (existing == null) "What do you remember?" else "Refine this dream",
                    style = MoonlitTypography.displayMedium,
                    color = MoonlitColors.Moonlight,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM · HH:mm")),
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverFaint,
                )
                Spacer(Modifier.height(22.dp))

                if (loading) {
                    CircularProgressIndicator(color = MoonlitColors.PaleCyanDim, strokeWidth = 2.dp)
                } else {
                    FieldLabel("Title · optional")
                    MoonlitTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "A fox at the edge of the garden",
                    )
                    Spacer(Modifier.height(18.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FieldLabel("The dream")
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (dictation.isListening) "Listening — tap to stop" else "Dictate",
                            style = MoonlitTypography.labelMedium,
                            color = if (dictation.isListening) MoonlitColors.PaleCyan else MoonlitColors.SilverDim,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (dictation.isListening) {
                                        dictation.stop()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) dictation.start()
                                        else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (dictation.error != null) {
                        Text(
                            dictation.error ?: "",
                            style = MoonlitTypography.labelSmall,
                            color = MoonlitColors.Danger,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    MoonlitTextField(
                        value = body,
                        onValueChange = { body = it },
                        placeholder = "Let it come back in fragments — places, colours, who was there…",
                        singleLine = false,
                        minHeight = 180,
                        textStyle = MoonlitTypography.bodyLarge,
                    )
                    Spacer(Modifier.height(18.dp))

                    SectionLabel("Voice note")
                    Spacer(Modifier.height(8.dp))
                    VoiceRow(
                        recording = recording,
                        recordSeconds = recordSeconds,
                        hasNote = voiceFile != null,
                        durationMs = voiceDuration,
                        playing = playing,
                        onRecord = { if (recording) stopRecording() else startRecording() },
                        onPlay = { togglePlayback() },
                        onDelete = {
                            container.voiceNotes.delete(voiceFile)
                            voiceFile = null
                            voiceDuration = 0L
                        },
                    )
                    Spacer(Modifier.height(18.dp))

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MoonlitColors.Surface)
                            .clickable { isLucid = !isLucid }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = isLucid,
                            onCheckedChange = { isLucid = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MoonlitColors.Moonlight,
                                uncheckedColor = MoonlitColors.Outline,
                                checkmarkColor = MoonlitColors.Midnight,
                            ),
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "This was a lucid dream",
                                style = MoonlitTypography.titleMedium,
                                color = MoonlitColors.Moonlight,
                            )
                            Text(
                                "You knew, while dreaming, that you were dreaming.",
                                style = MoonlitTypography.bodySmall,
                                color = MoonlitColors.SilverFaint,
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    SectionLabel("How did it feel?")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Restless", "Uneasy", "Still", "Calm", "Serene").forEachIndexed { index, label ->
                            val value = index + 1
                            val selected = mood == value
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MoonlitColors.Moonlight else MoonlitColors.Surface)
                                    .clickable { mood = value },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label,
                                    style = MoonlitTypography.labelSmall,
                                    color = if (selected) MoonlitColors.Midnight else MoonlitColors.SilverFaint,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    SectionLabel("Tags · optional")
                    Spacer(Modifier.height(8.dp))
                    if (tags.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            tags.forEach { tag ->
                                TagChip(text = tag, selected = true, onRemove = { tags.remove(tag) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    MoonlitTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        placeholder = "Add a tag and press enter",
                        minHeight = 46,
                        onImeAction = {
                            val clean = tagInput.trim().lowercase()
                            if (clean.isNotEmpty() && !tags.contains(clean)) tags.add(clean)
                            tagInput = ""
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestedTags.filter { !tags.contains(it) }.take(8).forEach { tag ->
                            TagChip(text = tag, onClick = { tags.add(tag) })
                        }
                    }

                    if (error != null) {
                        Spacer(Modifier.height(14.dp))
                        ErrorText(error!!)
                    }

                    Spacer(Modifier.height(26.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (existing != null) {
                            GhostButton(
                                "Delete",
                                danger = true,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    scope.launch {
                                        existing?.let { container.dreams.delete(it) }
                                        onClose()
                                    }
                                },
                            )
                        }
                        PrimaryButton(
                            label = if (existing == null) "Keep this dream" else "Save changes",
                            loading = saving,
                            modifier = Modifier.weight(if (existing == null) 1f else 1.4f),
                            onClick = { save() },
                        )
                    }
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
private fun VoiceRow(
    recording: Boolean,
    recordSeconds: Int,
    hasNote: Boolean,
    durationMs: Long,
    playing: Boolean,
    onRecord: () -> Unit,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "rec")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MoonlitColors.Surface)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (recording) MoonlitColors.Danger.copy(alpha = pulse * 0.8f)
                        else MoonlitColors.SurfaceRaised,
                    )
                    .clickable { onRecord() },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (recording) "■" else "●", style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        recording -> "Listening… tap to stop"
                        hasNote -> "Voice note saved"
                        else -> "Speak your dream"
                    },
                    style = MoonlitTypography.titleMedium,
                    color = MoonlitColors.Moonlight,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        recording -> String.format("%02d:%02d", recordSeconds / 60, recordSeconds % 60)
                        hasNote -> "${durationMs / 1000}s recorded · stays on this device"
                        else -> "Audio is stored privately. Typing remains the fastest option."
                    },
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverFaint,
                )
            }
        }
        if (hasNote) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(if (playing) "Stop" else "Play", modifier = Modifier.weight(1f), onClick = onPlay)
                GhostButton("Remove", modifier = Modifier.weight(1f), danger = true, onClick = onDelete)
            }
        }
    }
}
