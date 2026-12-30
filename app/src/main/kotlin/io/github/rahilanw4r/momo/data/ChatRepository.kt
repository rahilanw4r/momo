package io.github.rahilanw4r.momo.data

import io.github.rahilanw4r.momo.core.database.ConversationDao
import io.github.rahilanw4r.momo.core.database.ConversationEntity
import io.github.rahilanw4r.momo.core.database.MessageDao
import io.github.rahilanw4r.momo.core.database.MessageEntity
import io.github.rahilanw4r.momo.core.model.ChatMessage
import io.github.rahilanw4r.momo.core.model.Conversation
import io.github.rahilanw4r.momo.core.model.MessageRole
import io.github.rahilanw4r.momo.core.model.MessageStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
) {
    fun observeConversations(): Flow<List<Conversation>> =
        conversationDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.observeByConversation(conversationId).map { list -> list.map { it.toDomain() } }

    suspend fun getMessages(conversationId: String): List<ChatMessage> =
        messageDao.getByConversation(conversationId).map { it.toDomain() }

    suspend fun createConversation(
        title: String,
        providerId: String?,
        modelId: String?,
    ): Conversation {
        val now = System.currentTimeMillis()
        val entity = ConversationEntity(
            id = UUID.randomUUID().toString(),
            title = title.take(60).ifBlank { "New conversation" },
            activeProviderId = providerId,
            activeModelId = modelId,
            createdAt = now,
            updatedAt = now,
        )
        conversationDao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun upsertMessage(message: ChatMessage) {
        messageDao.upsert(message.toEntity())
        val existing = conversationDao.getById(message.conversationId)
        if (existing != null) {
            conversationDao.upsert(existing.copy(updatedAt = message.updatedAt))
        }
    }

    suspend fun updateMessageContent(
        id: String,
        content: String,
        status: MessageStatus,
        errorSummary: String? = null,
    ) {
        messageDao.updateContentAndStatus(
            id = id,
            content = content,
            status = status.name,
            errorSummary = errorSummary,
            updatedAt = System.currentTimeMillis(),
        )
    }

    suspend fun renameConversation(id: String, newTitle: String) {
        conversationDao.rename(id, newTitle.trim().take(80), System.currentTimeMillis())
    }

    suspend fun deleteConversation(id: String) {
        conversationDao.deleteById(id)
    }

    suspend fun clearAll() {
        conversationDao.deleteAll()
    }

    private fun ConversationEntity.toDomain() = Conversation(
        id = id,
        title = title,
        activeProviderId = activeProviderId,
        activeModelId = activeModelId,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun MessageEntity.toDomain() = ChatMessage(
        id = id,
        conversationId = conversationId,
        role = MessageRole.entries.firstOrNull { it.name == role } ?: MessageRole.USER,
        content = content,
        status = MessageStatus.entries.firstOrNull { it.name == status } ?: MessageStatus.COMPLETED,
        providerId = providerId,
        modelId = modelId,
        errorSummary = errorSummary,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun ChatMessage.toEntity() = MessageEntity(
        id = id,
        conversationId = conversationId,
        role = role.name,
        content = content,
        status = status.name,
        providerId = providerId,
        modelId = modelId,
        errorSummary = errorSummary,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
