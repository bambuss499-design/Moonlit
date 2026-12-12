package com.moonlit.dreams.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.alarm.AlarmScheduler
import com.moonlit.dreams.alarm.Days
import com.moonlit.dreams.data.prefs.MoonlitSettings
import com.moonlit.dreams.notifications.MorningCheckInReceiver
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitCard
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.ScreenHeader
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.components.ToggleRow
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import com.moonlit.dreams.ui.Permissions
import com.moonlit.dreams.ui.rememberNotificationPermissionRequester
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue

@Composable
fun ReminderSettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settingsFlow = remember { container.settings.settings }
    val settingsState = settingsFlow.collectAsState(initial = container.settings.currentOrInitial)
    val settings: MoonlitSettings = settingsState.value

    NightSky(Modifier.fillMaxSize(), starCount = 16, showGlow = false) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(20.dp))
            ScreenHeader(
                title = "Reminders",
                subtitle = "A question in the morning, a dream at bedtime",
                onBack = onBack,
            )

            SectionLabel("Morning dream check-in")
            Spacer(Modifier.height(8.dp))
            MoonlitCard {
                Text(
                    "\u201CGood morning. Did you have a dream?\u201D",
                    style = MoonlitTypography.headlineSmall,
                    color = MoonlitColors.Moonlight,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "YES opens the recording screen instantly. NO simply dismisses the notification " +
                        "and writes nothing.",
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverFaint,
                )
            }
            Spacer(Modifier.height(10.dp))
            ToggleRow(
                title = "Morning check-in",
                description = if (settings.morningEnabled) {
                    "${AlarmScheduler.format(settings.morningHour, settings.morningMinute)} · " +
                        Days.describe(settings.morningDays)
                } else "Off",
                checked = settings.morningEnabled,
                onCheckedChange = { on ->
                    scope.launch {
                        container.settings.setMorning(
                            on, settings.morningHour, settings.morningMinute, settings.morningDays,
                        )
                        AlarmScheduler(context).rescheduleAll(container.settings.current())
                    }
                },
            )
            TimePickerRow(
                hour = settings.morningHour,
                minute = settings.morningMinute,
                onChange = { h, m ->
                    scope.launch {
                        container.settings.setMorning(
                            settings.morningEnabled, h, m, settings.morningDays,
                        )
                        AlarmScheduler(context).rescheduleAll(container.settings.current())
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            DayPicker(
                selected = settings.morningDays,
                onToggle = { day ->
                    val next = if (settings.morningDays.contains(day)) settings.morningDays - day
                    else settings.morningDays + day
                    scope.launch {
                        container.settings.setMorning(
                            settings.morningEnabled, settings.morningHour, settings.morningMinute, next.sorted(),
                        )
                        AlarmScheduler(context).rescheduleAll(container.settings.current())
                    }
                },
            )

            Spacer(Modifier.height(18.dp))
            ToggleRow(
                title = "Different time on school days",
                description = if (settings.separateSchoolSchedule) {
                    "${AlarmScheduler.format(settings.schoolHour, settings.schoolMinute)} · " +
                        Days.describe(settings.schoolDays)
                } else "Off",
                checked = settings.separateSchoolSchedule,
                onCheckedChange = { on ->
                    scope.launch {
                        container.settings.update { it.separateSchoolSchedule = on }
                        AlarmScheduler(context).rescheduleAll(container.settings.current())
                    }
                },
            )
            if (settings.separateSchoolSchedule) {
                TimePickerRow(
                    hour = settings.schoolHour,
                    minute = settings.schoolMinute,
                    onChange = { h, m ->
                        scope.launch {
                            container.settings.update {
                                it.schoolHour = h
                                it.schoolMinute = m
                            }
                            AlarmScheduler(context).rescheduleAll(container.settings.current())
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
                DayPicker(
                    selected = settings.schoolDays,
                    onToggle = { day ->
                        val next = if (settings.schoolDays.contains(day)) settings.schoolDays - day
                        else settings.schoolDays + day
                        scope.launch {
                            container.settings.update { it.schoolDays = next.sorted() }
                            AlarmScheduler(context).rescheduleAll(container.settings.current())
                        }
                    },
                )
                Text(
                    "When a different school-day time is set, the school schedule is used on school " +
                        "days and the regular time is used on the other days. The alarm handles the same " +
                        "split in its own settings.",
                    style = MoonlitTypography.labelSmall,
                    color = MoonlitColors.SilverFaint,
                )
            }

            Spacer(Modifier.height(10.dp))
            NotificationPermissionNote()
            Spacer(Modifier.height(10.dp))
            GhostButton("Preview the check-in notification", modifier = Modifier.fillMaxWidth()) {
                MorningCheckInReceiver.show(context, pendingAction = true)
            }

            Spacer(Modifier.height(26.dp))
            SectionLabel("Nightly dream recall")
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                title = "Bedtime reflection",
                description = if (settings.bedtimeEnabled) {
                    "${AlarmScheduler.format(settings.bedtimeHour, settings.bedtimeMinute)} · " +
                        Days.describe(settings.bedtimeDays)
                } else "Off",
                checked = settings.bedtimeEnabled,
                onCheckedChange = { on ->
                    scope.launch {
                        container.settings.setBedtime(
                            on, settings.bedtimeHour, settings.bedtimeMinute, settings.bedtimeDays,
                        )
                        AlarmScheduler(context).rescheduleAll(container.settings.current())
                    }
                },
            )
            TimePickerRow(
                hour = settings.bedtimeHour,
                minute = settings.bedtimeMinute,
                onChange = { h, m ->
                    scope.launch {
                        container.settings.setBedtime(
                            settings.bedtimeEnabled, h, m, settings.bedtimeDays,
                        )
                        AlarmScheduler(context).rescheduleAll(container.settings.current())
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            DayPicker(
                selected = settings.bedtimeDays,
                onToggle = { day ->
                    val next = if (settings.bedtimeDays.contains(day)) settings.bedtimeDays - day
                    else settings.bedtimeDays + day
                    scope.launch {
                        container.settings.setBedtime(
                            settings.bedtimeEnabled, settings.bedtimeHour, settings.bedtimeMinute, next.sorted(),
                        )
                        AlarmScheduler(context).rescheduleAll(container.settings.current())
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "The bedtime reminder is a normal, silent notification — it will never wake you and " +
                    "never interrupts sleep. It surfaces one of your older dreams and invites you to " +
                    "remember its details.",
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun NotificationPermissionNote() {
    val context = LocalContext.current
    val state = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(Permissions.hasNotificationPermission(context))
    }
    val request = rememberNotificationPermissionRequester { state.value = Permissions.hasNotificationPermission(context) }
    androidx.compose.runtime.LaunchedEffect(Unit) { state.value = Permissions.hasNotificationPermission(context) }
    if (!state.value) {
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(
                "Notifications are off for Moonlit Dreams, so reminders cannot appear.",
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.Amber,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            GhostButton("Allow") {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    request()
                } else {
                    Permissions.openNotificationSettings(context)
                }
            }
        }
    }
}
