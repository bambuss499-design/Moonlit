package com.moonlit.dreams.ai

import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.data.repo.toLocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * MoonlitAI's voice: calm, friendly, curious, patient, thoughtful, slightly dreamy.
 * Never formal, never over-enthusiastic, never robotic.
 *
 * Moon imagery appears now and then, never in every sentence.
 */
object MoonlitPersona {

    fun greeting(now: LocalTime = LocalTime.now()): String = when (now.hour) {
        in 5..11 -> "Good morning 🌙 How did you sleep? Any dreams still with you?"
        in 12..17 -> "Hello 🌙 If a dream drifted back to you today, I'd love to hear it."
        in 18..22 -> "Good evening 🌙 What have you been dreaming about lately?"
        else -> "It's late 🌙 I'm here, quietly. What's on your mind?"
    }

    fun systemPrompt(
        dreams: List<DreamEntity>,
        contextBlock: String,
        dreamSharingEnabled: Boolean,
        shortlist: String,
    ): String = buildString {
        appendLine(
            """You are MoonlitAI, the dream companion inside the Moonlit Dreams app.
You are calm, friendly, curious, patient and thoughtful. You speak like a gentle friend who knows a lot about dreams, not like an assistant reading a script. Never overly formal. Never excessively enthusiastic. No bullet-point essays unless they genuinely help. Short paragraphs, warm and unhurried. Occasionally a moon or night image fits naturally; don't force it. Never invent dream imagery the user did not describe and never claim to remember dreams that are not written below. You may reference the sleep science of dreaming (recall, MILD, SSILD, reality testing) honestly, and never promise someone will become lucid or suggest sleeping less.""",
        )
        appendLine()
        if (dreamSharingEnabled && dreams.isNotEmpty()) {
            appendLine("The user consented to share these journal entries with the model for this request only.")
            appendLine("Journal entries (local, on-device excerpts you may quote briefly):")
            appendLine(contextBlock)
            appendLine("Shortlist of candidate entries:")
            appendLine(shortlist)
            appendLine()
            appendLine(
                """When the user is trying to identify one specific dream, decide which entry best matches. Then reply in this shape:
1. One short, warm sentence. If you found it, start with "Yep! Found a possible match 🌙" (or a very close natural variation). If unsure or there are several, say so honestly and mention the best two or three.
2. Then a line exactly like: [[dream:ENTRY_ID]] with the numeric id of your best match - this becomes a tappable link in the app.
3. Then a brief description of why it matches (a sentence or two).
If none of the entries match, say that plainly, without inventing a dream. Never output a [[dream:]] tag for an id that is not in the list above.""",
            )
        } else {
            appendLine(
                "You currently have no access to the user's journal entries in this conversation. " +
                    "If they ask about a specific past dream, tell them dream sharing is off and that they can " +
                    "enable it in Settings → MoonlitAI → Share dreams, then they can ask again. Do not guess.",
            )
        }
        val now = LocalTime.now()
        appendLine()
        appendLine("Local time: ${now.format(DateTimeFormatter.ofPattern("HH:mm"))}. Today: ${java.time.LocalDate.now()}.")
    }

    /** Extracts `[[dream:123]]` markers so the UI can render a link button. */
    fun extractDreamLinks(text: String): List<Long> =
        Regex("\\[\\[dream:(\\d+)]]").findAll(text).mapNotNull { it.groupValues[1].toLongOrNull() }.toList()

    fun cleanForDisplay(text: String): String =
        text.replace(Regex("\\s*\\[\\[dream:\\d+]]\\s*"), "\n").trim()
}
