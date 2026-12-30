package io.github.rahilanw4r.momo.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM,
}

@Serializable
enum class MessageStatus {
    SENDING,
    STREAMING,
    COMPLETED,
    STOPPED,
    FAILED,
}

@Serializable
data class Conversation(
    val id: String,
    val title: String,
    val activeProviderId: String? = null,
    val activeModelId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class ChatMessage(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val status: MessageStatus = MessageStatus.COMPLETED,
    val providerId: String? = null,
    val modelId: String? = null,
    val errorSummary: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)
