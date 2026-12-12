package com.moonlit.dreams.data.repo

import com.moonlit.dreams.data.db.DreamDao
import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.data.voice.VoiceNoteStore
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Offline-first dream journal. Every write goes straight to Room;
 * no network calls exist in this class.
 */
class DreamRepository(
    private val dao: DreamDao,
    private val voiceNotes: VoiceNoteStore,
) {

    val dreams: Flow<List<DreamEntity>> = dao.observeAll()
    val count: Flow<Int> = dao.observeCount()
    val lucidCount: Flow<Int> = dao.observeLucidCount()

    suspend fun byId(id: Long): DreamEntity? = dao.byId(id)

    suspend fun all(): List<DreamEntity> = dao.all()

    suspend fun random(): DreamEntity? = dao.randomDream()

    suspend fun save(dream: DreamEntity): Long =
        if (dream.id == 0L) {
            dao.insert(dream.copy(createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
        } else {
            dao.update(dream.copy(updatedAt = System.currentTimeMillis()))
            dream.id
        }

    suspend fun delete(dream: DreamEntity) {
        voiceNotes.delete(dream.voiceNotePath)
        dao.delete(dream)
    }

    suspend fun deleteById(id: Long) {
        dao.byId(id)?.let { delete(it) }
    }

    suspend fun deleteAll() {
        voiceNotes.deleteAll()
        dao.deleteAll()
    }

    // ---------------------------------------------------------------- search

    /** Local full-text-ish search across title, body and tags. */
    suspend fun search(query: String): List<DreamEntity> {
        val terms = tokenize(query)
        if (terms.isEmpty()) return emptyList()
        return dao.all()
            .map { dream -> dream to score(dream, terms) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    /** Dream entries that share meaningful words with [dream]. */
    suspend fun similar(dream: DreamEntity, limit: Int = 5): List<DreamEntity> {
        val terms = tokenize(dream.searchable)
        return dao.all()
            .filter { it.id != dream.id }
            .map { candidate -> candidate to score(candidate, terms) }
            .filter { it.second >= 3 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    private fun score(dream: DreamEntity, terms: List<String>): Int {
        val text = dream.searchable.lowercase()
        var score = 0
        terms.forEach { term ->
            var index = text.indexOf(term)
            while (index >= 0) {
                score += if (dream.title.lowercase().contains(term)) 3 else 1
                index = text.indexOf(term, index + term.length)
            }
        }
        return score
    }

    // ------------------------------------------------------------ statistics

    fun streaks(dreams: List<DreamEntity>, zone: ZoneId = ZoneId.systemDefault()): StreakInfo {
        val days = dreams.map { instant -> instant.dreamedAt.toLocalDate(zone) }.toSortedSet()
        if (days.isEmpty()) return StreakInfo(0, 0)
        var current = 0
        var cursor = LocalDate.now(zone)
        while (days.contains(cursor)) {
            current++
            cursor = cursor.minusDays(1)
        }
        var longest = 0
        var run = 0
        var previous: LocalDate? = null
        days.forEach { day ->
            run = if (previous != null && previous!!.plusDays(1) == day) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }
        return StreakInfo(current = current, longest = longest)
    }

    fun weeklyActivity(dreams: List<DreamEntity>, zone: ZoneId = ZoneId.systemDefault()): List<Int> {
        val today = LocalDate.now(zone)
        return (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            dreams.count { it.dreamedAt.toLocalDate(zone) == day }
        }
    }

    fun monthlyActivity(dreams: List<DreamEntity>, zone: ZoneId = ZoneId.systemDefault()): List<Int> {
        val today = LocalDate.now(zone)
        return (29 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            dreams.count { it.dreamedAt.toLocalDate(zone) == day }
        }
    }

    fun recallFrequency(dreams: List<DreamEntity>, zone: ZoneId = ZoneId.systemDefault()): Float {
        if (dreams.isEmpty()) return 0f
        val days = dreams.map { it.dreamedAt.toLocalDate(zone) }.toSortedSet()
        val span = (days.first().toEpochDay()..days.last().toEpochDay()).count().coerceAtLeast(1)
        return dreams.size.toFloat() / span
    }

    fun topTags(dreams: List<DreamEntity>, limit: Int = 8): List<Pair<String, Int>> =
        dreams.flatMap { it.tags }
            .groupingBy { it.trim().lowercase() }
            .eachCount()
            .filterKeys { it.isNotEmpty() }
            .entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key to it.value }

    // -------------------------------------------------------- export / import

    @Serializable
    data class ExportEntry(
        val title: String = "",
        val body: String,
        val dreamedAt: Long,
        val isLucid: Boolean = false,
        val tags: List<String> = emptyList(),
        val mood: Int = 3,
    )

    @Serializable
    data class ExportBundle(
        val app: String = "Moonlit Dreams",
        val version: Int = 1,
        val exportedAt: Long,
        val entries: List<ExportEntry>,
    )

    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    suspend fun exportJson(): String {
        val bundle = ExportBundle(
            exportedAt = System.currentTimeMillis(),
            entries = dao.all().map {
                ExportEntry(it.title, it.body, it.dreamedAt, it.isLucid, it.tags, it.mood)
            },
        )
        return json.encodeToString(ExportBundle.serializer(), bundle)
    }

    /** Imports entries, skipping bodies already present at the same timestamp. */
    suspend fun importJson(text: String): Int {
        val bundle = runCatching { json.decodeFromString(ExportBundle.serializer(), text) }.getOrNull()
            ?: return 0
        val existing = dao.all().map { it.dreamedAt to it.body.trim() }.toSet()
        val toInsert = bundle.entries
            .filter { it.body.isNotBlank() }
            .filter { (it.dreamedAt to it.body.trim()) !in existing }
            .map {
                DreamEntity(
                    title = it.title,
                    body = it.body,
                    dreamedAt = it.dreamedAt,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    isLucid = it.isLucid,
                    tags = it.tags,
                    mood = it.mood,
                )
            }
        if (toInsert.isNotEmpty()) dao.insertAll(toInsert)
        return toInsert.size
    }

    companion object {
        private val stopWords = setOf(
            "the", "and", "that", "with", "from", "have", "this", "there", "then", "them",
            "they", "were", "was", "been", "into", "over", "about", "after", "before",
            "some", "just", "like", "very", "when", "what", "which", "would", "could",
            "dream", "dreams", "dreamt", "dreamed", "really", "remember", "other", "parts",
            "ton", "lot", "find", "saw", "see", "was", "but", "for", "you", "your", "his",
            "her", "its", "our", "their", "i", "a", "an", "of", "in", "on", "at", "to", "is",
        )

        fun tokenize(text: String): List<String> =
            text.lowercase()
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.length >= 3 && it !in stopWords }
                .distinct()
    }

    data class StreakInfo(val current: Int, val longest: Int)
}

fun Long.toLocalDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
