package com.moonlit.dreams.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.moonlit.dreams.data.model.ChatMessageEntity
import com.moonlit.dreams.data.model.ConversationEntity
import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.data.model.IntentionEntity
import com.moonlit.dreams.data.model.ReminderEntity
import com.moonlit.dreams.data.model.TrainingProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DreamDao {
    @Query("SELECT * FROM dreams ORDER BY dreamedAt DESC")
    fun observeAll(): Flow<List<DreamEntity>>

    @Query("SELECT * FROM dreams WHERE id = :id")
    suspend fun byId(id: Long): DreamEntity?

    @Query("SELECT * FROM dreams ORDER BY dreamedAt DESC")
    suspend fun all(): List<DreamEntity>

    @Query("SELECT * FROM dreams ORDER BY RANDOM() LIMIT 1")
    suspend fun randomDream(): DreamEntity?

    @Query("SELECT COUNT(*) FROM dreams")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM dreams WHERE isLucid = 1")
    fun observeLucidCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dream: DreamEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(dreams: List<DreamEntity>)

    @Update
    suspend fun update(dream: DreamEntity)

    @Delete
    suspend fun delete(dream: DreamEntity)

    @Query("DELETE FROM dreams WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM dreams")
    suspend fun deleteAll()
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun conversation(id: Long): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observeConversation(id: Long): Flow<ConversationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Update
    suspend fun updateConversation(conversation: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(conversationId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    suspend fun messages(conversationId: Long): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Update
    suspend fun updateMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("UPDATE conversations SET title = :title, updatedAt = :now WHERE id = :id")
    suspend fun renameConversation(id: Long, title: String, now: Long)

    @Query("UPDATE conversations SET providerId = :providerId, modelId = :modelId, updatedAt = :now WHERE id = :id")
    suspend fun setConversationModel(id: Long, providerId: String, modelId: String, now: Long)

    @Query("UPDATE chat_messages SET content = :content, isStreaming = 0 WHERE id = :id")
    suspend fun finishStreaming(id: Long, content: String)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE kind = :kind")
    suspend fun byKind(kind: String): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE kind = :kind")
    fun observeByKind(kind: String): Flow<ReminderEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)
}

@Dao
interface TrainingDao {
    @Query("SELECT * FROM training_progress")
    fun observeAll(): Flow<List<TrainingProgressEntity>>

    @Query("SELECT * FROM training_progress WHERE techniqueId = :id")
    suspend fun byId(id: String): TrainingProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: TrainingProgressEntity)

    @Query("DELETE FROM training_progress")
    suspend fun clear()

    @Query("SELECT * FROM intentions ORDER BY createdAt DESC")
    fun observeIntentions(): Flow<List<IntentionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntention(intention: IntentionEntity): Long

    @Query("DELETE FROM intentions WHERE id = :id")
    suspend fun deleteIntention(id: Long)
}
