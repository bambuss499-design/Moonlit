package com.moonlit.dreams.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.ui.components.EmptyState
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitDialog
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.components.TagChip
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DreamDetailScreen(
    container: AppContainer,
    dreamId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onAskAi: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var dream by remember { mutableStateOf<DreamEntity?>(null) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var similar by remember { mutableStateOf<List<DreamEntity>>(emptyList()) }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(dreamId) {
        val loaded = withContext(Dispatchers.IO) { container.dreams.byId(dreamId) }
        dream = loaded
        if (loaded != null) {
            similar = withContext(Dispatchers.IO) { container.dreams.similar(loaded) }
        }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { player?.release() } }
    }

    val current = dream
    NightSky(Modifier.fillMaxSize(), starCount = 16, showGlow = false) {
        if (current == null) {
            Column(Modifier.fillMaxSize().padding(24.dp)) {
                Spacer(Modifier.height(40.dp))
                EmptyState("This dream is gone", "It may have been deleted.") {
                    GhostButton("Back to journal", onClick = onBack)
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "‹ Journal",
                        style = MoonlitTypography.labelLarge,
                        color = MoonlitColors.SilverDim,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onBack() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Edit",
                        style = MoonlitTypography.labelLarge,
                        color = MoonlitColors.PaleCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { editing = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    Instant.ofEpochMilli(current.dreamedAt).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy · HH:mm")),
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    current.title.ifBlank { "Untitled dream" },
                    style = MoonlitTypography.displayMedium,
                    color = MoonlitColors.Moonlight,
                )
                if (current.isLucid) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "✦ LUCID DREAM",
                        style = MoonlitTypography.labelMedium,
                        color = MoonlitColors.PaleCyan,
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    current.body,
                    style = MoonlitTypography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 27.sp),
                    color = MoonlitColors.Silver,
                )
                if (current.tags.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        current.tags.forEach { TagChip("#$it") }
                    }
                }
                if (current.voiceNotePath != null) {
                    Spacer(Modifier.height(20.dp))
                    GhostButton(if (playing) "■ Stop note" else "▶ Play voice note") {
                        if (playing) {
                            runCatching { player?.stop(); player?.release() }
                            player = null
                            playing = false
                        } else {
                            val file = container.voiceNotes.fileFor(current.voiceNotePath) ?: return@GhostButton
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
                    }
                }
                Spacer(Modifier.height(26.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("Ask MoonlitAI about this", modifier = Modifier.weight(1f), onClick = onAskAi)
                }
                Spacer(Modifier.height(10.dp))
                GhostButton("Delete dream", danger = true, modifier = Modifier.fillMaxWidth()) {
                    confirmDelete = true
                }

                if (similar.isNotEmpty()) {
                    Spacer(Modifier.height(28.dp))
                    SectionLabel("Dreams that echo this one")
                    Spacer(Modifier.height(10.dp))
                    similar.forEach { other ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MoonlitColors.Surface)
                                .clickable { onEdit(other.id) }
                                .padding(14.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    other.title.ifBlank { "Untitled dream" },
                                    style = MoonlitTypography.titleMedium,
                                    color = MoonlitColors.Moonlight,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    other.body.take(96),
                                    style = MoonlitTypography.bodySmall,
                                    color = MoonlitColors.SilverFaint,
                                )
                            }
                            Text("→", style = MoonlitTypography.titleMedium, color = MoonlitColors.PaleCyan)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }

    if (editing && current != null) {
        DreamEditOverlay(
            container = container,
            dreamId = current.id,
            onClose = { editing = false },
            onSaved = { id ->
                editing = false
                onEdit(id)
                scope.launch {
                    dream = withContext(Dispatchers.IO) { container.dreams.byId(id) }
                }
            },
        )
    }

    if (confirmDelete) {
        MoonlitDialog(
            title = "Delete this dream?",
            body = "It will be removed from this device permanently. This cannot be undone.",
            confirmLabel = "Delete",
            dismissLabel = "Keep",
            onConfirm = {
                scope.launch {
                    container.dreams.deleteById(dreamId)
                    confirmDelete = false
                    onBack()
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun DreamEditOverlay(
    container: AppContainer,
    dreamId: Long,
    onClose: () -> Unit,
    onSaved: (Long) -> Unit,
) {
    DreamEditScreen(
        container = container,
        dreamId = dreamId,
        onClose = onClose,
        onSaved = onSaved,
        asOverlay = true,
    )
}
