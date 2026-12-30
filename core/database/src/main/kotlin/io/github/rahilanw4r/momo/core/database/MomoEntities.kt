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
    val ownerId: String? = null,
    val leaseExpiresAt: Long? = null,
    val attemptCount: Int = 0,
    val providerId: String? = null,
)

@Entity(
    tableName = "task_steps",
    foreignKeys = [
        ForeignKey(
            entity = AgentTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId")],
)
data class TaskStepEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val stepIndex: Int,
    val toolId: String,
    val description: String,
    val argumentsJson: String,
    val status: String,
    val outputSummary: String?,
    val errorReason: String?,
    val verified: Boolean,
    val updatedAt: Long,
)

@Entity(
    tableName = "approval_requests",
    foreignKeys = [
        ForeignKey(
            entity = AgentTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId"), Index("status")],
)
data class ApprovalRequestEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val stepId: String,
    val toolId: String,
    val description: String,
    val argumentsJson: String,
    val riskLevel: String,
    val actionFingerprint: String,
    val status: String,
    val reason: String,
    val expiresAt: Long,
    val createdAt: Long,
    val decidedAt: Long?,
)

@Entity(
    tableName = "task_audit_events",
    foreignKeys = [
        ForeignKey(
            entity = AgentTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId"), Index("timestamp")],
)
data class TaskAuditEventEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val stepId: String?,
    val status: String,
    val message: String,
    val timestamp: Long,
)
