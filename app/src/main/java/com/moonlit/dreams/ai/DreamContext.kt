package com.moonlit.dreams.ai

import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.data.repo.DreamRepository
import com.moonlit.dreams.data.repo.toLocalDate
import java.time.format.DateTimeFormatter

/**
 * Local, on-device dream retrieval.
 *
 * The whole journal never leaves the device: this module narrows thousands of
 * entries down to a handful of candidates, and only those candidates (plus the
 * user's message) may be sent to the selected AI provider - and only when the
 * user has switched dream sharing on.
 */
class DreamRetriever(private val repository: DreamRepository) {

    data class Retrieval(
        val candidates: List<DreamEntity>,
        val contextBlock: String,
        val echoedTitleOrId: Boolean,
    )

    private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy")

    suspend fun retrieve(query: String, limit: Int = 6): Retrieval {
        val terms = DreamRepository.tokenize(query)
        val all = repository.all()
        if (all.isEmpty()) return Retrieval(emptyList(), "", false)

        val scored = all.map { dream -> dream to relevance(dream, terms) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }

        // If nothing matched locally (e.g. the user only describes a feeling), fall back
        // to the most recent entries so the model still has something concrete to compare.
        val candidates = if (scored.isEmpty()) all.take(limit) else scored
        val block = buildContext(candidates)
        return Retrieval(candidates, block, candidates.isNotEmpty())
    }

    private fun relevance(dream: DreamEntity, terms: List<String>): Int {
        val title = dream.title.lowercase()
        val body = dream.body.lowercase()
        val tags = dream.tags.joinToString(" ").lowercase()
        var score = 0
        terms.forEach { term ->
            if (title.contains(term)) score += 5
            if (tags.contains(term)) score += 4
            if (body.contains(term)) score += 2
            // partial stem match (fox -> foxes, run -> running)
            if (term.length >= 4 && body.contains(term.dropLast(1))) score += 1
        }
        return score
    }

    fun buildContext(dreams: List<DreamEntity>): String = buildString {
        dreams.forEach { dream ->
            appendLine("ENTRY ${dream.id}")
            if (dream.title.isNotBlank()) appendLine("TITLE: ${dream.title}")
            appendLine("DATE: ${dream.dreamedAt.toLocalDate().format(dateFormat)}")
            if (dream.tags.isNotEmpty()) appendLine("TAGS: ${dream.tags.joinToString(", ")}")
            if (dream.isLucid) appendLine("LUCID: yes")
            appendLine("TEXT: ${dream.body.replace("\n", " ").take(1200)}")
            appendLine("---")
        }
    }

    /** Rank candidates for "which of these is the one I mean" style questions. */
    fun describeShortlist(candidates: List<DreamEntity>): String =
        candidates.joinToString("\n") { dream ->
            val title = dream.title.ifBlank {
                dream.body.take(48).trim().let { if (it.length >= 48) "$it…" else it }
            }
            "#${dream.id} ${dream.dreamedAt.toLocalDate().format(dateFormat)} - $title"
        }
}
