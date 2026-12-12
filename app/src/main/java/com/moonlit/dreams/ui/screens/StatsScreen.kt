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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.ui.components.MoonlitCard
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.ScreenHeader
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenDream: (Long) -> Unit = {},
) {
    val dreams by container.dreams.dreams.collectAsState(initial = emptyList())
    val streak = remember(dreams) { container.dreams.streaks(dreams) }
    val week = remember(dreams) { container.dreams.weeklyActivity(dreams) }
    val month = remember(dreams) { container.dreams.monthlyActivity(dreams) }
    val tags = remember(dreams) { container.dreams.topTags(dreams, 10) }
    val frequency = remember(dreams) { container.dreams.recallFrequency(dreams) }
    val lucid = dreams.count { it.isLucid }
    val lucidDreams = remember(dreams) { dreams.filter { it.isLucid } }

    NightSky(Modifier.fillMaxSize(), starCount = 18, showGlow = false) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(20.dp))
            ScreenHeader(title = "Dream statistics", subtitle = "Patterns you've been living", onBack = onBack)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric("Dreams", dreams.size.toString(), Modifier.weight(1f))
                Metric("Lucid", lucid.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric("Streak", "${streak.current}d", Modifier.weight(1f))
                Metric("Longest", "${streak.longest}d", Modifier.weight(1f))
                Metric(
                    "Recall",
                    String.format(Locale.US, "%.1f", frequency) + "/n",
                    Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel("Last seven nights")
            Spacer(Modifier.height(10.dp))
            MoonlitCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    week.forEachIndexed { index, value ->
                        val heightFactor = if (value == 0) 0.05f else (value / 3f).coerceAtMost(1f) * 0.9f + 0.1f
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .width(22.dp)
                                    .height((78 * heightFactor).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (value == 0) MoonlitColors.OutlineSoft
                                        else MoonlitColors.PaleCyan.copy(alpha = 0.5f),
                                    ),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                LocalDate.now().minusDays((6 - index).toLong())
                                    .format(DateTimeFormatter.ofPattern("EE")).take(1),
                                style = MoonlitTypography.labelSmall,
                                color = MoonlitColors.SilverFaint,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Last thirty nights")
            Spacer(Modifier.height(10.dp))
            MoonlitCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    val peak = month.maxOrNull()?.coerceAtLeast(1) ?: 1
                    month.forEach { value ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height((56 * (if (value == 0) 0.06f else 0.2f + value / peak.toFloat() * 0.8f)).dp)
                                .background(
                                    if (value == 0) MoonlitColors.OutlineSoft
                                    else MoonlitColors.Silver.copy(alpha = 0.32f),
                                    RoundedCornerShape(2.dp),
                                ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Recurring themes (your tags)")
            Spacer(Modifier.height(10.dp))
            if (tags.isEmpty()) {
                Text(
                    "Tag your dreams and the themes you return to will appear here.",
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverFaint,
                )
            } else {
                val max = tags.maxOf { it.second }
                tags.forEach { (tag, count) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("#$tag", style = MoonlitTypography.bodyMedium, color = MoonlitColors.Silver, modifier = Modifier.width(120.dp))
                        Box(
                            Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MoonlitColors.OutlineSoft),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth((count.toFloat() / max).coerceIn(0.08f, 1f))
                                    .height(6.dp)
                                    .background(MoonlitColors.PaleCyan.copy(alpha = 0.55f), RoundedCornerShape(3.dp)),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("$count", style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Lucid ratio")
            Spacer(Modifier.height(10.dp))
            MoonlitCard {
                Text(
                    if (dreams.isEmpty()) "No data yet."
                    else "${(lucid * 100f / dreams.size).roundToInt()}% of your dreams were lucid.",
                    style = MoonlitTypography.bodyMedium,
                    color = MoonlitColors.Silver,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Lucid dreams are usually rare. A few per month is a strong practice for most people.",
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverFaint,
                )
            }
            if (lucidDreams.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionLabel("Your lucid dreams")
                Spacer(Modifier.height(8.dp))
                lucidDreams.take(5).forEach { dream ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MoonlitColors.Surface)
                            .clickable { onOpenDream(dream.id) }
                            .padding(14.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                dream.title.ifBlank { "Untitled dream" },
                                style = MoonlitTypography.titleMedium,
                                color = MoonlitColors.Moonlight,
                            )
                            Text(
                                relativeDay(dream.dreamedAt),
                                style = MoonlitTypography.labelSmall,
                                color = MoonlitColors.SilverFaint,
                            )
                        }
                        Text("✦", style = MoonlitTypography.titleMedium, color = MoonlitColors.PaleCyan)
                    }
                }
            }

            if (dreams.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionLabel("Journal span")
                Spacer(Modifier.height(8.dp))
                MoonlitCard {
                    Text(
                        "First entry " + relativeDay(dreams.last().dreamedAt).lowercase() +
                            " · latest " + relativeDay(dreams.first().dreamedAt).lowercase(),
                        style = MoonlitTypography.bodySmall,
                        color = MoonlitColors.SilverDim,
                    )
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MoonlitColors.Surface)
            .padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MoonlitTypography.headlineMedium, color = MoonlitColors.Moonlight)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
    }
}
