package com.moonlit.dreams.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.ui.components.EmptyState
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitTextField
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.components.TagChip
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalScreen(
    container: AppContainer,
    onRecord: () -> Unit,
    onOpenDream: (Long) -> Unit,
) {
    val dreams by container.dreams.dreams.collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(JournalFilter.All) }
    var activeTag by remember { mutableStateOf<String?>(null) }

    val tags = remember(dreams) { container.dreams.topTags(dreams, 10) }

    val filtered = remember(dreams, query, filter, activeTag) {
        dreams.filter { dream ->
            val matchesQuery = query.isBlank() || dream.searchable.contains(query.trim(), ignoreCase = true)
            val matchesFilter = when (filter) {
                JournalFilter.All -> true
                JournalFilter.Lucid -> dream.isLucid
                JournalFilter.LastNight -> dream.dreamedAt.toLocalDateValue() == LocalDate.now()
                JournalFilter.LastWeek -> dream.dreamedAt.toLocalDateValue() >= LocalDate.now().minusDays(7)
                JournalFilter.LastMonth -> dream.dreamedAt.toLocalDateValue() >= LocalDate.now().minusDays(30)
                JournalFilter.WithVoice -> dream.voiceNotePath != null
            }
            val matchesTag = activeTag == null || dream.tags.contains(activeTag)
            matchesQuery && matchesFilter && matchesTag
        }
    }

    NightSky(Modifier.fillMaxSize(), starCount = 20, showGlow = false) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dream Journal", style = MoonlitTypography.headlineMedium, color = MoonlitColors.Moonlight)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "${dreams.size} entries · stored on this device",
                            style = MoonlitTypography.labelSmall,
                            color = MoonlitColors.SilverFaint,
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(MoonlitColors.Moonlight)
                            .clickable { onRecord() }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                    ) {
                        Text("＋ New", style = MoonlitTypography.labelLarge, color = MoonlitColors.Midnight)
                    }
                }
                Spacer(Modifier.height(16.dp))
                MoonlitTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search titles, dreams, tags…",
                    minHeight = 48,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScrollable(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    JournalFilter.entries.forEach { entry ->
                        TagChip(
                            text = entry.label,
                            selected = filter == entry,
                            onClick = { filter = entry },
                        )
                    }
                }
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tags.forEach { (tag, count) ->
                            TagChip(
                                text = "$tag · $count",
                                selected = activeTag == tag,
                                onClick = { activeTag = if (activeTag == tag) null else tag },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (filtered.isNotEmpty()) SectionLabel("${filtered.size} shown")
            }

            if (dreams.isEmpty()) {
                item {
                    EmptyState(
                        title = "The journal is empty",
                        body = "The first entry is the hardest and the most valuable. " +
                            "Even two fragments count.",
                    ) { GhostButton("Record a dream", onClick = onRecord) }
                }
            } else if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        title = "Nothing matches",
                        body = "Try a different word, or clear the filters.",
                    ) {
                        GhostButton("Clear filters") {
                            query = ""
                            filter = JournalFilter.All
                            activeTag = null
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { dream ->
                JournalEntryRow(dream) { onOpenDream(dream.id) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

enum class JournalFilter(val label: String) {
    All("All"),
    Lucid("Lucid"),
    LastNight("Last night"),
    LastWeek("This week"),
    LastMonth("This month"),
    WithVoice("Voice"),
}

@Composable
private fun JournalEntryRow(dream: DreamEntity, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoonlitColors.Surface)
            .clickable { onClick() }
            .padding(16.dp),
    ) {
        Column(
            Modifier.width(54.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                Instant.ofEpochMilli(dream.dreamedAt).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("dd")),
                style = MoonlitTypography.headlineSmall,
                color = MoonlitColors.Moonlight,
            )
            Text(
                Instant.ofEpochMilli(dream.dreamedAt).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("MMM")).uppercase(),
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    dream.title.ifBlank { "Untitled dream" },
                    style = MoonlitTypography.titleLarge,
                    color = MoonlitColors.Moonlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (dream.isLucid) {
                    Text("✦", style = MoonlitTypography.titleMedium, color = MoonlitColors.PaleCyan)
                }
                if (dream.voiceNotePath != null) {
                    Spacer(Modifier.width(6.dp))
                    Text("◍", style = MoonlitTypography.labelLarge, color = MoonlitColors.SilverFaint)
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                dream.body,
                style = MoonlitTypography.bodyMedium,
                color = MoonlitColors.SilverDim,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (dream.tags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dream.tags.take(3).forEach { tag ->
                        Text("#$tag", style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.horizontalScrollable(): Modifier =
    this.then(androidx.compose.foundation.horizontalScroll(androidx.compose.foundation.rememberScrollState()))

internal fun Long.toLocalDateValue(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
