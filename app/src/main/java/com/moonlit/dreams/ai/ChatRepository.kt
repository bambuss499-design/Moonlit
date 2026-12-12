package com.moonlit.dreams.ai

import com.moonlit.dreams.data.db.ChatDao
import com.moonlit.dreams.data.model.ChatMessageEntity
import com.moonlit.dreams.data.model.ConversationEntity
import kotlinx.coroutines.flow.Flow

/**
 * Conversations live entirely on the device. Only the messages of the current
 * conversation (plus locally selected dream excerpts) are ever sent to a provider.
 */
class ChatRepository(private val dao: ChatDao) {

    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()

    fun messages(conversationId: Long): Flow<List<ChatMessageEntity>> = dao.observeMessages(conversationId)

    fun conversation(conversationId: Long): Flow<ConversationEntity?> = dao.observeConversation(conversationId)

    suspend fun conversationOnce(conversationId: Long): ConversationEntity? = dao.conversation(conversationId)

    suspend fun withMessages(conversationId: Long): List<ChatMessageEntity> = dao.messages(conversationId)

    suspend fun createConversation(
        title: String,
        providerId: String,
        modelId: String,
    ): Long = dao.insertConversation(
        ConversationEntity(
            title = title,
            providerId = providerId,
            modelId = modelId,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
        ),
    )

    suspend fun rename(conversationId: Long, title: String) =
        dao.renameConversation(conversationId, title, System.currentTimeMillis())

    suspend fun delete(conversationId: Long) {
        dao.messages(conversationId).forEach { dao.deleteMessage(it.id) }
        dao.deleteConversation(conversationId)
    }

    suspend fun setModel(conversationId: Long, providerId: String, modelId: String) =
        dao.setConversationModel(conversationId, providerId, modelId, System.currentTimeMillis())

    suspend fun addMessage(message: ChatMessageEntity): Long = dao.insertMessage(message)

    suspend fun updateMessage(message: ChatMessageEntity) = dao.updateMessage(message)

    suspend fun deleteMessage(id: Long) = dao.deleteMessage(id)

    suspend fun finishStreaming(id: Long, content: String) = dao.finishStreaming(id, content)

    suspend fun touch(conversationId: Long) {
        dao.conversation(conversationId)?.let {
            dao.updateConversation(it.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun titleFromFirstMessage(text: String): String {
        val clean = text.trim().replace("\n", " ")
        if (clean.isEmpty()) return "New conversation"
        return if (clean.length <= 44) clean else clean.take(42).trimEnd() + "…"
    }
}
