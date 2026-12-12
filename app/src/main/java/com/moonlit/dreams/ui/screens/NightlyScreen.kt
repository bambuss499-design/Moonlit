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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.data.model.IntentionEntity
import com.moonlit.dreams.ui.components.CrescentMoon
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitCard
import com.moonlit.dreams.ui.components.MoonlitTextField
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.PrimaryButton
import com.moonlit.dreams.ui.components.ScreenHeader
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.components.TagChip
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The bedtime page: one randomly chosen older dream, a prompt to recall its
 * details, an optional MILD exercise and an intention for the night.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NightlyScreen(
    container: AppContainer,
    dreamId: Long?,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var dream by remember { mutableStateOf<DreamEntity?>(null) }
    var intentions by remember { mutableStateOf<List<IntentionEntity>>(emptyList()) }
    var showDetails by remember { mutableStateOf(false) }
    var showMild by remember { mutableStateOf(false) }
    var intentionText by remember { mutableStateOf("") }

    suspend fun loadRandom() {
        dream = if (dreamId != null) container.dreams.byId(dreamId) else container.dreams.random()
        intentions = withContext(Dispatchers.IO) {
            container.database.trainingDao().recentIntentions()
        }
        showDetails = false
    }

    LaunchedEffect(dreamId) { loadRandom() }

    NightSky(Modifier.fillMaxSize(), starCount = 34, showGlow = true) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(20.dp))
            ScreenHeader(
                title = "Before you sleep",
                subtitle = "One dream, held gently in mind",
                onBack = onBack,
            )

            val current = dream
            if (current == null) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CrescentMoon(Modifier.size(110.dp), glow = 0.5f)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "No dreams to revisit yet",
                        style = MoonlitTypography.headlineSmall,
                        color = MoonlitColors.Silver,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Once your journal has entries, this page will surface one of them each night.",
                        style = MoonlitTypography.bodySmall,
                        color = MoonlitColors.SilverFaint,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                MoonlitCard {
                    Text(
                        current.title.ifBlank { "A dream from your journal" },
                        style = MoonlitTypography.headlineSmall,
                        color = MoonlitColors.Moonlight,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        relativeDay(current.dreamedAt) + if (current.isLucid) " · lucid" else "",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.SilverFaint,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (showDetails) current.body else current.body.take(220) + if (current.body.length > 220) "…" else "",
                        style = MoonlitTypography.bodyLarge,
                        color = MoonlitColors.Silver,
                    )
                    if (current.tags.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            current.tags.forEach { TagChip("#$it") }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton(
                            if (showDetails) "Show less" else "Show whole dream",
                            modifier = Modifier.weight(1f),
                        ) { showDetails = !showDetails }
                        GhostButton("Another dream", modifier = Modifier.weight(1f)) {
                            scope.launch { loadRandom() }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                SectionLabel("Ask yourself")
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MoonlitColors.SurfaceSoft)
                        .padding(16.dp),
                ) {
                    listOf(
                        "Where exactly were you standing?",
                        "What was the last thing that happened?",
                        "Was there a sound, a smell, a temperature?",
                        "Who else was there — and did you know them?",
                    ).forEach { question ->
                        Row(Modifier.padding(bottom = 8.dp)) {
                            Text("·", style = MoonlitTypography.bodyMedium, color = MoonlitColors.PaleCyanDim)
                            Spacer(Modifier.width(8.dp))
                            Text(question, style = MoonlitTypography.bodyMedium, color = MoonlitColors.Silver)
                        }
                    }
                    Text(
                        "Spend a minute here. Recalling an old dream primes you to notice tonight's.",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.SilverFaint,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel("Optional · MILD exercise")
            Spacer(Modifier.height(8.dp))
            MoonlitCard(onClick = { showMild = !showMild }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("A three-minute intention", style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
                        Text(
                            "Imagine noticing, inside the dream, that you are dreaming.",
                            style = MoonlitTypography.bodySmall,
                            color = MoonlitColors.SilverFaint,
                        )
                    }
                    Text(if (showMild) "−" else "+", style = MoonlitTypography.titleLarge, color = MoonlitColors.SilverDim)
                }
                if (showMild) {
                    Spacer(Modifier.height(12.dp))
                    listOf(
                        "Lying in bed, bring back one image from a dream you had recently.",
                        "Say slowly: \"Next time I am dreaming, I will remember that I am dreaming.\"",
                        "Picture yourself back in that image, and notice: this is a dream.",
                        "Repeat three or four times, softly, then let sleep come without forcing it.",
                    ).forEachIndexed { index, step ->
                        Row(Modifier.padding(bottom = 8.dp)) {
                            Text(
                                "${index + 1}.",
                                style = MoonlitTypography.bodyMedium,
                                color = MoonlitColors.PaleCyanDim,
                                modifier = Modifier.width(20.dp),
                            )
                            Text(step, style = MoonlitTypography.bodyMedium, color = MoonlitColors.Silver)
                        }
                    }
                    Text(
                        "Never stay awake to force this. Sleep is the point.",
                        style = MoonlitTypography.labelSmall,
                        color = MoonlitColors.Amber,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel("Tonight's intention")
            Spacer(Modifier.height(8.dp))
            MoonlitTextField(
                value = intentionText,
                onValueChange = { intentionText = it },
                placeholder = "I want to remember where I go tonight.",
                singleLine = false,
                minHeight = 80,
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                "Set this intention",
                enabled = intentionText.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                scope.launch {
                    container.database.trainingDao().insertIntention(
                        IntentionEntity(
                            text = intentionText.trim(),
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    intentionText = ""
                    loadRandom()
                }
            }

            if (intentions.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                intentions.take(2).forEach { intention ->
                    Text(
                        "“${intention.text}”",
                        style = MoonlitTypography.bodyMedium,
                        color = MoonlitColors.SilverDim,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
            Text(
                "Goodnight. The reminder will stay silent until morning.",
                style = MoonlitTypography.labelSmall,
                color = MoonlitColors.SilverFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}
