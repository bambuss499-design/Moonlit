package com.moonlit.dreams.ui.screens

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.alarm.AlarmScheduler
import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.data.prefs.AlarmSounds
import com.moonlit.dreams.data.prefs.MoonlitSettings
import com.moonlit.dreams.data.repo.DreamRepository
import com.moonlit.dreams.ui.components.CrescentMoon
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitCard
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun HomeScreen(
    container: AppContainer,
    settings: MoonlitSettings,
    onRecord: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAlarm: () -> Unit,
    onOpenNightly: () -> Unit,
    onOpenDream: (Long) -> Unit,
) {
    val dreams by container.dreams.dreams.collectAsState(initial = emptyList())
    val lucid by container.dreams.lucidCount.collectAsState(initial = 0)
    val now = remember { LocalTime.now() }
    val streak = remember(dreams) { container.dreams.streaks(dreams) }
    val week = remember(dreams) { container.dreams.weeklyActivity(dreams) }
    val recent = dreams.firstOrNull()
    val todayHasEntry = recent != null &&
        java.time.Instant.ofEpochMilli(recent.dreamedAt).atZone(java.time.ZoneId.systemDefault())
            .toLocalDate() == LocalDate.now()

    NightSky(Modifier.fillMaxSize(), starCount = 52) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(18.dp))
            Text(
                greetingFor(now),
                style = MoonlitTypography.labelMedium,
                color = MoonlitColors.SilverFaint,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                style = MoonlitTypography.bodyMedium,
                color = MoonlitColors.SilverDim,
            )

            Spacer(Modifier.height(10.dp))
            HeroMoon()
            Spacer(Modifier.height(6.dp))
            Text(
                if (todayHasEntry) "A dream is safely written down." else "Your dreams are still close.",
                style = MoonlitTypography.headlineSmall,
                color = MoonlitColors.Moonlight,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (todayHasEntry) "You can add another whenever you like."
                else "If one is fading, write the fragments. They are worth keeping.",
                style = MoonlitTypography.bodyMedium,
                color = MoonlitColors.SilverFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )

            Spacer(Modifier.height(22.dp))
            QuickRecordButton(onClick = onRecord)

            Spacer(Modifier.height(26.dp))
            SectionLabel("Recall")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    value = dreams.size.toString(),
                    label = "dreams",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenStats,
                )
                StatTile(
                    value = lucid.toString(),
                    label = "lucid",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenStats,
                )
                StatTile(
                    value = streak.current.toString(),
                    label = "day streak",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenStats,
                )
            }
            Spacer(Modifier.height(12.dp))
            WeekBars(week)

            if (recent != null) {
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionLabel("Most recent dream")
                    Text(
                        "View all",
                        style = MoonlitTypography.labelMedium,
                        color = MoonlitColors.PaleCyan,
                        modifier = Modifier.clickable { onOpenJournal() },
                    )
                }
                Spacer(Modifier.height(10.dp))
                RecentDreamCard(recent) { onOpenDream(recent.id) }
            }

            Spacer(Modifier.height(24.dp))
            SectionLabel("Tonight & tomorrow")
            Spacer(Modifier.height(10.dp))
            ReminderCard(
                icon = "☾",
                title = "Morning check-in",
                subtitle = if (settings.morningEnabled) {
                    "${AlarmScheduler.format(settings.morningHour, settings.morningMinute)} · " +
                        com.moonlit.dreams.alarm.Days.describe(settings.morningDays)
                } else {
                    "Off · tap to set a gentle reminder"
                },
                onClick = onOpenNightly,
            )
            Spacer(Modifier.height(10.dp))
            ReminderCard(
                icon = "◐",
                title = "Peaceful alarm",
                subtitle = if (settings.alarmEnabled) {
                    AlarmScheduler(container.context).describeAlarm(settings)
                } else {
                    "Off · ${AlarmSounds.byId(settings.alarmSoundId).label} ready to preview"
                },
                onClick = onOpenAlarm,
            )
            Spacer(Modifier.height(10.dp))
            ReminderCard(
                icon = "✷",
                title = "Bedtime reflection",
                subtitle = if (settings.bedtimeEnabled) {
                    "${AlarmScheduler.format(settings.bedtimeHour, settings.bedtimeMinute)} · " +
                        com.moonlit.dreams.alarm.Days.describe(settings.bedtimeDays)
                } else {
                    "Off · revisit an old dream before sleep"
                },
                onClick = onOpenNightly,
            )

            Spacer(Modifier.height(24.dp))
            MoonlitCard(onClick = onOpenChat) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MoonlitColors.SurfaceRaised),
                        contentAlignment = Alignment.Center,
                    ) { Text("🌙", style = MoonlitTypography.titleLarge) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Talk with MoonlitAI",
                            style = MoonlitTypography.titleLarge,
                            color = MoonlitColors.Moonlight,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Ask about a half-remembered dream, or what keeps returning.",
                            style = MoonlitTypography.bodySmall,
                            color = MoonlitColors.SilverFaint,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("→", style = MoonlitTypography.titleLarge, color = MoonlitColors.PaleCyan)
                }
            }

            Spacer(Modifier.height(26.dp))
            Text(
                "Everything you write stays on this device.",
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

private fun greetingFor(now: LocalTime): String = when (now.hour) {
    in 5..11 -> "GOOD MORNING"
    in 12..17 -> "GOOD AFTERNOON"
    in 18..22 -> "GOOD EVENING"
    else -> "STILL AWAKE"
}

@Composable
private fun HeroMoon() {
    val transition = rememberInfiniteTransition(label = "moon")
    val glow by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(232.dp),
        contentAlignment = Alignment.Center,
    ) {
        CrescentMoon(Modifier.size(184.dp), glow = glow)
    }
}

@Composable
private fun QuickRecordButton(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MoonlitColors.Moonlight)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("＋", style = MoonlitTypography.headlineSmall, color = MoonlitColors.Midnight)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Record a dream",
                style = MoonlitTypography.titleLarge,
                color = MoonlitColors.Midnight,
            )
            Text(
                "Voice, text or both — under twenty seconds",
                style = MoonlitTypography.bodySmall,
                color = MoonlitColors.Midnight.copy(alpha = 0.62f),
            )
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MoonlitColors.Surface)
            .clickable { onClick() }
            .padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MoonlitTypography.displayMedium, color = MoonlitColors.Moonlight)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
    }
}

@Composable
private fun WeekBars(values: List<Int>) {
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoonlitColors.SurfaceSoft)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        values.forEachIndexed { index, value ->
            val heightRatio = if (value == 0) 0.06f else 0.18f + (value / max.toFloat()) * 0.82f
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((54 * heightRatio).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (value == 0) MoonlitColors.OutlineSoft
                            else MoonlitColors.PaleCyan.copy(alpha = 0.55f),
                        ),
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    LocalDate.now().minusDays((values.size - 1 - index).toLong())
                        .format(DateTimeFormatter.ofPattern("EE")).take(1),
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
            }
        }
    }
}

@Composable
private fun RecentDreamCard(dream: DreamEntity, onClick: () -> Unit) {
    MoonlitCard(onClick = onClick) {
        Column {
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
                    Spacer(Modifier.width(8.dp))
                    Text("LUCID", style = MoonlitTypography.labelSmall, color = MoonlitColors.PaleCyan)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                relativeDay(dream.dreamedAt),
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                dream.body,
                style = MoonlitTypography.bodyMedium,
                color = MoonlitColors.SilverDim,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (dream.tags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    dream.tags.joinToString("  ·  "),
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ReminderCard(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoonlitColors.Surface)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, style = MoonlitTypography.titleLarge, color = MoonlitColors.PaleCyan.copy(alpha = 0.8f))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverFaint)
        }
        Text("›", style = MoonlitTypography.titleLarge, color = MoonlitColors.SilverFaint)
    }
}

fun relativeDay(epochMillis: Long): String {
    val zone = java.time.ZoneId.systemDefault()
    val date = java.time.Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, LocalDate.now())
    return when {
        days == 0L -> "Last night"
        days == 1L -> "Yesterday"
        days < 7 -> "$days nights ago"
        else -> date.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
    }
}
