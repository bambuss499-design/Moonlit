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
import androidx.compose.runtime.collectAsState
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
import com.moonlit.dreams.data.model.IntentionEntity
import com.moonlit.dreams.data.model.TrainingProgressEntity
import com.moonlit.dreams.ui.components.CrescentMoon
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.components.MoonlitCard
import com.moonlit.dreams.ui.components.MoonlitDialog
import com.moonlit.dreams.ui.components.MoonlitTextField
import com.moonlit.dreams.ui.components.NightSky
import com.moonlit.dreams.ui.components.PrimaryButton
import com.moonlit.dreams.ui.components.SectionLabel
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.launch

private data class Technique(
    val id: String,
    val name: String,
    val short: String,
    val evidence: String,
    val steps: List<String>,
)

private val techniques = listOf(
    Technique(
        id = "mild",
        name = "MILD",
        short = "Mnemonically Induced Lucid Dream",
        evidence = "A prospective-memory technique studied in dream research (LaBerge). " +
            "It improves the chance of noticing you are dreaming, but does not guarantee it.",
        steps = listOf(
            "Before sleep, recall one of last night's dreams in full detail.",
            "Set a clear intention: \"Next time I am dreaming, I will remember that I am dreaming.\"",
            "Repeat it a few times slowly, imagining yourself back in that dream and noticing it.",
            "Fall asleep while holding the intention softly — not by forcing yourself to stay awake.",
        ),
    ),
    Technique(
        id = "ssild",
        name = "SSILD",
        short = "Senses Initiated Lucid Dreaming",
        evidence = "A modern attention-cycling routine widely reported in practitioner communities. " +
            "Evidence is anecdotal rather than clinical; it is safe and short.",
        steps = listOf(
            "After 4–5 hours of sleep, wake briefly.",
            "Cycle attention: a few seconds on what you can see behind closed eyes.",
            "A few seconds on what you can hear.",
            "A few seconds on the felt sense of your body and weight.",
            "Repeat the cycles, slower each time, then let yourself fall back asleep.",
        ),
    ),
    Technique(
        id = "reality",
        name = "Reality testing",
        short = "A critical question, practised awake",
        evidence = "Dream research links lucidity with critical reflection during waking life. " +
            "Tests work only when you genuinely doubt, not as a ritual.",
        steps = listOf(
            "10–20 times a day, ask seriously: am I dreaming right now?",
            "Look for dream-likeness: unstable text, impossible architecture, a remembered dream image.",
            "Hold your nose and try to breathe, or push a finger into your palm — and actually expect it to fail.",
            "Pair the test with the same question in a dream and you may notice the answer changing.",
        ),
    ),
    Technique(
        id = "recall",
        name = "Dream recall",
        short = "The foundation of everything else",
        evidence = "Recall improves with consistent practice: waking abruptly is the main cause of memory " +
            "loss, so a quiet wake-up and immediate notes matter more than any technique.",
        steps = listOf(
            "Keep the journal at the edge of your bed.",
            "Wake gently — the app's alarm rises slowly so you are not startled out of the dream.",
            "Before moving, stay still and ask: what was I just doing?",
            "Write fragments in the present tense; add one detail, then another.",
        ),
    ),
    Technique(
        id = "wbtb",
        name = "Gentle wake-back-to-bed",
        short = "Short interruption, then MILD",
        evidence = "Waking briefly after several hours of sleep can deepen REM periods afterwards. " +
            "It must not reduce total sleep: if you are tired, sleep instead.",
        steps = listOf(
            "Set a soft alarm for about five hours after bedtime, only once or twice a week.",
            "Stay up 10–20 minutes, calmly, reading or journalling.",
            "Return to bed and use MILD.",
            "Never trade sleep for lucidity — exhaustion destroys recall.",
        ),
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainingScreen(
    container: AppContainer,
    onOpenNightly: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dao = remember { container.database.trainingDao() }
    val progress by dao.observeAll().collectAsState(initial = emptyList())
    val intentions by dao.observeIntentions().collectAsState(initial = emptyList())
    val dreams by container.dreams.dreams.collectAsState(initial = emptyList())
    var expanded by remember { mutableStateOf<String?>(null) }
    var showIntentionDialog by remember { mutableStateOf(false) }
    var intentionText by remember { mutableStateOf("") }

    val lucidCount = dreams.count { it.isLucid }

    NightSky(Modifier.fillMaxSize(), starCount = 26, showGlow = false) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(22.dp))
            Text("Lucid training", style = MoonlitTypography.headlineMedium, color = MoonlitColors.Moonlight)
            Spacer(Modifier.height(4.dp))
            Text(
                "Grounded techniques, practised gently. No promises, no shortcuts.",
                style = MoonlitTypography.bodySmall,
                color = MoonlitColors.SilverFaint,
            )

            Spacer(Modifier.height(18.dp))
            MoonlitCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CrescentMoon(Modifier.size(56.dp), glow = 0.4f)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "$lucidCount lucid dream${if (lucidCount == 1) "" else "s"} recorded",
                            style = MoonlitTypography.titleLarge,
                            color = MoonlitColors.Moonlight,
                        )
                        Text(
                            "${dreams.size} total entries · ${progress.sumOf { it.sessionsCompleted }} practice sessions",
                            style = MoonlitTypography.bodySmall,
                            color = MoonlitColors.SilverFaint,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Tonight's practice", modifier = Modifier.weight(1f), onClick = onOpenNightly)
                GhostButton("Set intention", modifier = Modifier.weight(1f)) {
                    intentionText = ""
                    showIntentionDialog = true
                }
            }

            if (intentions.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                SectionLabel("Intentions before sleep")
                Spacer(Modifier.height(8.dp))
                intentions.take(3).forEach { intention ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoonlitColors.SurfaceSoft)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            intention.text,
                            style = MoonlitTypography.bodyMedium,
                            color = MoonlitColors.Silver,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "✕",
                            style = MoonlitTypography.labelMedium,
                            color = MoonlitColors.SilverFaint,
                            modifier = Modifier
                                .clickable {
                                    scope.launch {
                                        container.database.trainingDao().deleteIntention(intention.id)
                                    }
                                }
                                .padding(start = 10.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel("Techniques")
            Spacer(Modifier.height(10.dp))
            techniques.forEach { technique ->
                val sessionCount = progress.firstOrNull { it.techniqueId == technique.id }
                val isOpen = expanded == technique.id
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MoonlitColors.Surface)
                        .clickable { expanded = if (isOpen) null else technique.id }
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(technique.name, style = MoonlitTypography.titleLarge, color = MoonlitColors.Moonlight)
                            Text(technique.short, style = MoonlitTypography.labelSmall, color = MoonlitColors.SilverFaint)
                        }
                        Text(
                            "${sessionCount?.sessionsCompleted ?: 0}×",
                            style = MoonlitTypography.labelMedium,
                            color = MoonlitColors.PaleCyanDim,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isOpen) "−" else "+",
                            style = MoonlitTypography.titleLarge,
                            color = MoonlitColors.SilverDim,
                        )
                    }
                    if (isOpen) {
                        Spacer(Modifier.height(12.dp))
                        technique.steps.forEachIndexed { index, step ->
                            Row(Modifier.padding(bottom = 6.dp)) {
                                Text(
                                    "${index + 1}.",
                                    style = MoonlitTypography.bodyMedium,
                                    color = MoonlitColors.PaleCyanDim,
                                    modifier = Modifier.width(20.dp),
                                )
                                Text(step, style = MoonlitTypography.bodyMedium, color = MoonlitColors.Silver)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "What the evidence says",
                            style = MoonlitTypography.labelSmall,
                            color = MoonlitColors.SilverFaint,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(technique.evidence, style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverDim)
                        Spacer(Modifier.height(12.dp))
                        GhostButton("Log a session") {
                            scope.launch {
                                val existing = container.database.trainingDao().byId(technique.id)
                                container.database.trainingDao().upsert(
                                    (existing ?: TrainingProgressEntity(technique.id)).copy(
                                        sessionsCompleted = (existing?.sessionsCompleted ?: 0) + 1,
                                        lastSessionAt = System.currentTimeMillis(),
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            MoonlitCard {
                Text(
                    "A note on honesty",
                    style = MoonlitTypography.titleMedium,
                    color = MoonlitColors.Moonlight,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Lucid dreaming is not guaranteed by any method, including these. Research suggests " +
                        "some people are more prone to it than others. Never sacrifice sleep: chronic " +
                        "short sleep worsens memory, mood and health, and it makes dreams harder to recall, " +
                        "not easier. If dreaming troubles you, talking to a professional is a good idea.",
                    style = MoonlitTypography.bodySmall,
                    color = MoonlitColors.SilverDim,
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }

    if (showIntentionDialog) {
        MoonlitDialog(
            title = "Tonight's intention",
            body = "A single sentence, said to yourself before sleep, is enough.",
            confirmLabel = "Save",
            dismissLabel = "Cancel",
            onConfirm = {
                val text = intentionText.trim()
                if (text.isNotEmpty()) {
                    scope.launch {
                        container.database.trainingDao().insertIntention(
                            IntentionEntity(text = text, createdAt = System.currentTimeMillis()),
                        )
                    }
                }
                showIntentionDialog = false
            },
            onDismiss = { showIntentionDialog = false },
            content = {
                MoonlitTextField(
                    value = intentionText,
                    onValueChange = { intentionText = it },
                    placeholder = "Tonight I will notice when I am dreaming.",
                    singleLine = false,
                    minHeight = 90,
                )
            },
        )
    }
}
