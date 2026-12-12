package com.moonlit.dreams.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single dream journal entry. Everything here is stored locally on the device.
 */
@Entity(
    tableName = "dreams",
    indices = [Index("dreamedAt"), Index("isLucid")],
)
data class DreamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val body: String,
    /** Epoch millis of the moment the dream was recorded / dreamt. */
    val dreamedAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val isLucid: Boolean = false,
    val tags: List<String> = emptyList(),
    /** Nighttime mood, 1 (restless) … 5 (serene). */
    val mood: Int = 3,
    /** Relative file name inside the app's private voice-note folder, if any. */
    val voiceNotePath: String? = null,
    val voiceNoteDurationMs: Long = 0L,
) {
    /** Text used for local search and for AI retrieval. */
    val searchable: String
        get() = buildString {
            append(title)
            append(' ')
            append(body)
            if (tags.isNotEmpty()) {
                append(' ')
                append(tags.joinToString(" "))
            }
        }
}

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val providerId: String,
    val modelId: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "chat_messages",
    indices = [Index("conversationId")],
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    /** "user" | "assistant" | "system" */
    val role: String,
    val content: String,
    val createdAt: Long,
    /** Set when the assistant message links to a journal entry. */
    val linkedDreamId: Long? = null,
    val linkedDreamTitle: String? = null,
    val isError: Boolean = false,
    val isStreaming: Boolean = false,
    val modelId: String? = null,
)

/** Scheduled reminders: morning check-in, bedtime recall, alarms. */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val kind: String,
    val enabled: Boolean,
    /** Minutes after midnight, local time. */
    val hour: Int,
    val minute: Int,
    val daysOfWeek: List<Int>,          // 1 = Monday … 7 = Sunday
    val schoolHour: Int? = null,
    val schoolMinute: Int? = null,
    val schoolDays: List<Int> = emptyList(),
    val alarmSoundId: String? = null,
    val gradualVolume: Boolean = true,
    val vibrate: Boolean = true,
    val volume: Float = 0.7f,
)

@Entity(tableName = "training_progress")
data class TrainingProgressEntity(
    @PrimaryKey val techniqueId: String,
    val sessionsCompleted: Int = 0,
    val lastSessionAt: Long? = null,
    val totalMinutes: Int = 0,
    val realityChecksLogged: Int = 0,
)

@Entity(tableName = "intentions")
data class IntentionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAt: Long,
)
