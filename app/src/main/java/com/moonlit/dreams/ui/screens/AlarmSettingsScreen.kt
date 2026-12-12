package com.moonlit.dreams.ui.screens

import android.media.MediaPlayer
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.alarm.AlarmScheduler
import com.moonlit.dreams.alarm.Days
import com.moonlit.dreams.data.prefs.AlarmSounds
import com.moonlit.dreams.data.prefs.MoonlitSettings
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitCard
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.ScreenHeader
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.components.TagChip
import com.moonlit.dreams.ui.components.ToggleRow
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.launch

@Composable
fun AlarmSettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settingsFlow = remember { container.settings.settings }
    val settingsState = settingsFlow.collectAsState(initial = container.settings.currentOrInitial)
    val settings: MoonlitSettings = settingsState.value
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var previewing by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { runCatching { previewPlayer?.release() } }
    }

    val current = settings
    val scheduler = remember { AlarmScheduler(context) }
    val exact = remember { scheduler.canScheduleExact() }

    NightSky(Modifier.fillMaxSize(), starCount = 16, showGlow = false) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(20.dp))
            ScreenHeader(
                title = "Peaceful alarm",
                subtitle = "Five original sounds, never a harsh default tone",
                onBack = onBack,
            )

            ToggleRow(
                title = "Alarm enabled",
                description = if (current.alarmEnabled) scheduler.describeAlarm(current) else "Off",
                checked = current.alarmEnabled,
                onCheckedChange = { enabled ->
                    scope.launch {
                        container.settings.setAlarm(
                            enabled,
                            current.alarmHour,
                            current.alarmMinute,
                        )
                        AlarmScheduler(context).scheduleAlarm(
                            container.settings.current(),
                        )
                    }
                },
            )

            Spacer(Modifier.height(8.dp))
            SectionLabel("Time")
            Spacer(Modifier.height(8.dp))
            TimePickerRow(
                hour = current.alarmHour,
                minute = current.alarmMinute,
                onChange = { h, m ->
                    scope.launch {
                        container.settings.setAlarm(current.alarmEnabled, h, m)
                        AlarmScheduler(context).scheduleAlarm(container.settings.current())
                    }
                },
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel("Days")
            Spacer(Modifier.height(8.dp))
            DayPicker(
                selected = current.alarmDays,
                onToggle = { day ->
                    val next = if (current.alarmDays.contains(day)) current.alarmDays - day
                    else current.alarmDays + day
                    scope.launch {
                        container.settings.update { it.alarmDays = next.sorted() }
                        AlarmScheduler(context).scheduleAlarm(container.settings.current())
                    }
                },
            )

            Spacer(Modifier.height(18.dp))
            SectionLabel("School-day schedule")
            Spacer(Modifier.height(6.dp))
            ToggleRow(
                title = "Use a different time on school days",
                description = if (current.alarmSeparateSchoolSchedule) {
                    "${AlarmScheduler.format(current.alarmSchoolHour, current.alarmSchoolMinute)} · " +
                        Days.describe(current.alarmSchoolDays)
                } else {
                    "Off — one schedule every day"
                },
                checked = current.alarmSeparateSchoolSchedule,
                onCheckedChange = { on ->
                    scope.launch {
                        container.settings.update { it.alarmSeparateSchoolSchedule = on }
                        AlarmScheduler(context).scheduleAlarm(container.settings.current())
                    }
                },
            )
            if (current.alarmSeparateSchoolSchedule) {
                TimePickerRow(
                    hour = current.alarmSchoolHour,
                    minute = current.alarmSchoolMinute,
                    onChange = { h, m ->
                        scope.launch {
                            container.settings.update {
                                it.alarmSchoolHour = h
                                it.alarmSchoolMinute = m
                            }
                            AlarmScheduler(context).scheduleAlarm(container.settings.current())
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
                DayPicker(
                    selected = current.alarmSchoolDays,
                    onToggle = { day ->
                        val next = if (current.alarmSchoolDays.contains(day)) current.alarmSchoolDays - day
                        else current.alarmSchoolDays + day
                        scope.launch {
                            container.settings.update { it.alarmSchoolDays = next.sorted() }
                            AlarmScheduler(context).scheduleAlarm(container.settings.current())
                        }
                    },
                )
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel("Sound")
            Spacer(Modifier.height(8.dp))
            AlarmSounds.all.forEach { sound ->
                val selected = current.alarmSoundId == sound.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) MoonlitColors.SurfaceRaised else MoonlitColors.Surface)
                        .border(
                            1.dp,
                            if (selected) MoonlitColors.PaleCyan.copy(alpha = 0.4f) else MoonlitColors.OutlineSoft,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            scope.launch { container.settings.setAlarmSound(sound.id) }
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(sound.label, style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            sound.description,
                            style = MoonlitTypography.bodySmall,
                            color = MoonlitColors.SilverFaint,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (previewing == sound.id) "■" else "▶",
                        style = MoonlitTypography.titleLarge,
                        color = MoonlitColors.PaleCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching { previewPlayer?.release() }
                                previewPlayer = null
                                if (previewing == sound.id) {
                                    previewing = null
                                } else {
                                    val res = context.resources.getIdentifier(
                                        sound.resName, "raw", context.packageName,
                                    )
                                    if (res != 0) {
                                        val mp = MediaPlayer.create(context, res)
                                        mp?.setVolume(current.alarmVolume, current.alarmVolume)
                                        mp?.setOnCompletionListener { previewing = null }
                                        mp?.start()
                                        previewPlayer = mp
                                        previewing = sound.id
                                    }
                                }
                            }
                            .padding(8.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionLabel("Volume")
            Spacer(Modifier.height(4.dp))
            Text(
                "${(current.alarmVolume * 100).toInt()}%",
                style = MoonlitTypography.bodySmall,
                color = MoonlitColors.SilverFaint,
            )
            Slider(
                value = current.alarmVolume,
                onValueChange = { value ->
                    scope.launch { container.settings.update { it.alarmVolume = value } }
                },
                colors = SliderDefaults.colors(
                    thumbColor = MoonlitColors.Moonlight,
                    activeTrackColor = MoonlitColors.PaleCyan.copy(alpha = 0.6f),
                    inactiveTrackColor = MoonlitColors.OutlineSoft,
                ),
            )

            ToggleRow(
                title = "Rise gradually",
                description = "Starts almost silent and grows over about ninety seconds.",
                checked = current.alarmGradualVolume,
                onCheckedChange = { on ->
                    scope.launch { container.settings.update { it.alarmGradualVolume = on } }
                },
            )
            ToggleRow(
                title = "Gentle vibration",
                description = "A slow, quiet pattern rather than a buzz.",
                checked = current.alarmVibrate,
                onCheckedChange = { on ->
                    scope.launch { container.settings.update { it.alarmVibrate = on } }
                },
            )

            Spacer(Modifier.height(14.dp))
            MoonlitCard {
                Text(
                    if (exact) {
                        "Exact alarm access granted. Your alarm will ring at the exact minute."
                    } else {
                        "Exact alarm access is not granted, so Android may delay the alarm by a few " +
                            "minutes to save battery. You can allow it in system settings → Alarms & reminders."
                    },
                    style = MoonlitTypography.bodySmall,
                    color = if (exact) MoonlitColors.SilverDim else MoonlitColors.Amber,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!exact) {
                        GhostButton("Allow exact alarms", modifier = Modifier.weight(1f)) {
                            com.moonlit.dreams.ui.Permissions.openExactAlarmSettings(context)
                        }
                    }
                }
                if (!exact) Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("Test alarm now", modifier = Modifier.weight(1f)) {
                        com.moonlit.dreams.alarm.AlarmPlaybackService.start(context, current.alarmSoundId)
                    }
                    GhostButton("Stop", modifier = Modifier.weight(1f)) {
                        com.moonlit.dreams.alarm.AlarmPlaybackService.stop(context)
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
internal fun TimePickerRow(hour: Int, minute: Int, onChange: (Int, Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Hour", style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
            Stepper(
                value = hour.toString().padStart(2, '0'),
                onDecrease = { onChange((hour + 23) % 24, minute) },
                onIncrease = { onChange((hour + 1) % 24, minute) },
            )
        }
        Column(Modifier.weight(1f)) {
            Text("Minute", style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
            Stepper(
                value = minute.toString().padStart(2, '0'),
                onDecrease = { onChange(hour, (minute + 55) % 60) },
                onIncrease = { onChange(hour, (minute + 5) % 60) },
            )
        }
    }
}

@Composable
private fun Stepper(value: String, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MoonlitColors.Surface)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        StepperButton("−", onDecrease)
        Text(value, style = MoonlitTypography.headlineSmall, color = MoonlitColors.Moonlight)
        StepperButton("+", onIncrease)
    }
}

@Composable
private fun StepperButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .width(40.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MoonlitColors.SurfaceRaised)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text(label, style = MoonlitTypography.titleLarge, color = MoonlitColors.Silver) }
}

@Composable
internal fun DayPicker(selected: List<Int>, onToggle: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        (1..7).forEach { day ->
            Box(Modifier.weight(1f)) {
                TagChip(
                    text = Days.label(day),
                    selected = selected.contains(day),
                    onClick = { onToggle(day) },
                )
            }
        }
    }
}


