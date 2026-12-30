package io.github.rahilanw4r.momo.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val activeProviderId: String?,
    val activeModelId: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("conversationId"), Index("createdAt")],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val status: String,
    val providerId: String?,
    val modelId: String?,
    val errorSummary: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "provider_configs")
data class ProviderConfigEntity(
    @PrimaryKey val id: String,
    val type: String,
    val displayName: String,
    val baseUrl: String,
    val modelId: String,
    val isEnabled: Boolean,
    val isDefault: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "agent_tasks",
    indices = [Index("status"), Index("updatedAt")],
)
data class AgentTaskEntity(
    @PrimaryKey val id: String,
    val instruction: String,
    val status: String,
    val pauseReason: String?,
    val destinationLabel: String?,
    val verified: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)
