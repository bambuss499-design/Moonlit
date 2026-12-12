package com.moonlit.dreams.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.alarm.AlarmScheduler
import com.moonlit.dreams.data.prefs.MoonlitSettings
import com.moonlit.dreams.ui.screens.AboutScreen
import com.moonlit.dreams.ui.screens.AiSettingsScreen
import com.moonlit.dreams.ui.screens.AlarmSettingsScreen
import com.moonlit.dreams.ui.screens.ChatScreen
import com.moonlit.dreams.ui.screens.DreamDetailScreen
import com.moonlit.dreams.ui.screens.DreamEditScreen
import com.moonlit.dreams.ui.screens.HomeScreen
import com.moonlit.dreams.ui.screens.JournalScreen
import com.moonlit.dreams.ui.screens.NightlyScreen
import com.moonlit.dreams.ui.screens.PrivacyScreen
import com.moonlit.dreams.ui.screens.ReminderSettingsScreen
import com.moonlit.dreams.ui.screens.SettingsScreen
import com.moonlit.dreams.ui.screens.StatsScreen
import com.moonlit.dreams.ui.screens.TermsPage
import com.moonlit.dreams.ui.screens.TermsScreen
import com.moonlit.dreams.ui.screens.TrainingScreen
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.launch

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    JOURNAL("Journal", Icons.AutoMirrored.Outlined.MenuBook),
    CHAT("MoonlitAI", Icons.Outlined.AutoAwesome),
    TRAINING("Training", Icons.Outlined.Bedtime),
    SETTINGS("Settings", Icons.Outlined.Settings),
}

sealed interface Route {
    data object Main : Route
    data object DreamEdit : Route
    data class DreamDetail(val id: Long) : Route
    data object Stats : Route
    data object Nightly : Route
    data object Privacy : Route
    data object Terms : Route
    data object About : Route
    data object AiSettings : Route
    data object AlarmSettings : Route
    data object ReminderSettings : Route
}

@Composable
fun MoonlitApp(
    container: AppContainer,
    deepLinkTarget: String? = null,
    deepLinkDreamId: Long? = null,
) {
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf<MoonlitSettings?>(null) }
    var route by remember { mutableStateOf<Route>(Route.Main) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    var openNewDream by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        settings = container.settings.current()
        // Keep the schedule in sync with stored settings on every cold start.
        settings?.let { AlarmScheduler(container.context).rescheduleAll(it) }
    }

    LaunchedEffect(Unit) {
        container.settings.settings.collect { settings = it }
    }

    // Deep links from notifications.
    LaunchedEffect(deepLinkTarget, deepLinkDreamId) {
        when (deepLinkTarget) {
            "record" -> { openNewDream = true; tab = Tab.JOURNAL }
            "nightly" -> { route = Route.Nightly; tab = Tab.TRAINING }
            "check_in" -> { openNewDream = true; tab = Tab.JOURNAL }
            else -> Unit
        }
        if (deepLinkDreamId != null) route = Route.DreamDetail(deepLinkDreamId)
    }

    val current = settings ?: return

    // A notification deep link asks for the recorder; route there once.
    LaunchedEffect(openNewDream, route) {
        if (openNewDream && route == Route.Main) {
            route = Route.DreamEdit
        }
    }

    if (!current.acceptedTerms) {
        if (route == Route.Privacy) {
            PrivacyScreen(onBack = { route = Route.Main })
        } else {
            TermsScreen(
                onAccept = { scope.launch { container.settings.acceptTerms() } },
                onOpenPrivacy = { route = Route.Privacy },
            )
        }
        return
    }

    Box(Modifier.fillMaxSize().background(MoonlitColors.Midnight)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).statusBarsPadding()) {
                AnimatedContent(
                    targetState = route,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "route",
                ) { currentRoute ->
                    when (currentRoute) {
                        is Route.Main -> MainTabs(
                            container = container,
                            settings = current,
                            tab = tab,
                            onTabChange = { tab = it },
                            onNavigate = { route = it },
                        )
                        is Route.DreamEdit -> DreamEditScreen(
                            container = container,
                            dreamId = null,
                            onClose = {
                                openNewDream = false
                                route = Route.Main
                            },
                            onSaved = { id ->
                                openNewDream = false
                                route = Route.DreamDetail(id)
                            },
                        )
                        is Route.DreamDetail -> DreamDetailScreen(
                            container = container,
                            dreamId = currentRoute.id,
                            onBack = { route = Route.Main },
                            onEdit = { id -> route = Route.DreamDetail(id) },
                            onAskAi = {
                                route = Route.Main
                                tab = Tab.CHAT
                            },
                        )
                        is Route.Stats -> StatsScreen(
                            container = container,
                            onBack = { route = Route.Main },
                            onOpenDream = { id -> route = Route.DreamDetail(id) },
                        )
                        is Route.Nightly -> NightlyScreen(
                            container = container,
                            dreamId = deepLinkDreamId,
                            onBack = { route = Route.Main },
                        )
                        is Route.Privacy -> PrivacyScreen(onBack = { route = Route.Main })
                        is Route.Terms -> TermsPage(onBack = { route = Route.Main })
                        is Route.About -> AboutScreen(container = container, onBack = { route = Route.Main })
                        is Route.AiSettings -> AiSettingsScreen(
                            container = container,
                            onBack = { route = Route.Main },
                        )
                        is Route.AlarmSettings -> AlarmSettingsScreen(
                            container = container,
                            onBack = { route = Route.Main },
                        )
                        is Route.ReminderSettings -> ReminderSettingsScreen(
                            container = container,
                            onBack = { route = Route.Main },
                        )
                    }
                }
            }
            if (route == Route.Main) {
                BottomBar(current = tab, onSelect = { tab = it })
            }
        }

    }
}

@Composable
private fun MainTabs(
    container: AppContainer,
    settings: MoonlitSettings,
    tab: Tab,
    onTabChange: (Tab) -> Unit,
    onNavigate: (Route) -> Unit,
) {
    when (tab) {
        Tab.HOME -> HomeScreen(
            container = container,
            settings = settings,
            onRecord = { onNavigate(Route.DreamEdit) },
            onOpenJournal = { onTabChange(Tab.JOURNAL) },
            onOpenChat = { onTabChange(Tab.CHAT) },
            onOpenStats = { onNavigate(Route.Stats) },
            onOpenAlarm = { onNavigate(Route.AlarmSettings) },
            onOpenNightly = { onNavigate(Route.Nightly) },
            onOpenDream = { id -> onNavigate(Route.DreamDetail(id)) },
        )
        Tab.JOURNAL -> JournalScreen(
            container = container,
            onRecord = { onNavigate(Route.DreamEdit) },
            onOpenDream = { id -> onNavigate(Route.DreamDetail(id)) },
        )
        Tab.CHAT -> ChatScreen(
            container = container,
            onOpenDream = { id -> onNavigate(Route.DreamDetail(id)) },
            onOpenAiSettings = { onNavigate(Route.AiSettings) },
        )
        Tab.TRAINING -> TrainingScreen(
            container = container,
            onOpenNightly = { onNavigate(Route.Nightly) },
        )
        Tab.SETTINGS -> SettingsScreen(
            container = container,
            settings = settings,
            onAlarmSettings = { onNavigate(Route.AlarmSettings) },
            onReminderSettings = { onNavigate(Route.ReminderSettings) },
            onAiSettings = { onNavigate(Route.AiSettings) },
            onStats = { onNavigate(Route.Stats) },
            onAbout = { onNavigate(Route.About) },
            onTerms = { onNavigate(Route.Terms) },
            onPrivacy = { onNavigate(Route.Privacy) },
        )
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(MoonlitColors.OutlineSoft))
        Row(
            Modifier
                .fillMaxWidth()
                .background(MoonlitColors.Midnight)
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                val selected = tab == current
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) MoonlitColors.Moonlight else MoonlitColors.SilverFaint,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        tab.label,
                        style = MoonlitTypography.labelSmall,
                        color = if (selected) MoonlitColors.Moonlight else MoonlitColors.SilverFaint,
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .size(width = 16.dp, height = 2.dp)
                            .background(if (selected) MoonlitColors.PaleCyan else MoonlitColors.Midnight),
                    )
                }
            }
        }
    }
}
