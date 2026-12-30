package io.github.rahilanw4r.momo.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class TaskStatus {
    CREATED,
    QUEUED,
    PLANNING,
    WAITING_FOR_APPROVAL,
    EXECUTING,
    VERIFYING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED;

    val isActive: Boolean
        get() = this == PLANNING || this == EXECUTING || this == VERIFYING

    val isTerminal: Boolean
        get() = this == COMPLETED || this == FAILED || this == CANCELLED

    val canCancel: Boolean
        get() = !isTerminal

    fun canTransitionTo(next: TaskStatus): Boolean = when (this) {
        CREATED -> next in setOf(QUEUED, PLANNING, CANCELLED, FAILED)
        QUEUED -> next in setOf(PLANNING, PAUSED, CANCELLED, FAILED)
        PLANNING -> next in setOf(WAITING_FOR_APPROVAL, EXECUTING, PAUSED, COMPLETED, FAILED, CANCELLED)
        WAITING_FOR_APPROVAL -> next in setOf(EXECUTING, PAUSED, CANCELLED, FAILED)
        EXECUTING -> next in setOf(VERIFYING, WAITING_FOR_APPROVAL, PAUSED, FAILED, CANCELLED)
        VERIFYING -> next in setOf(PLANNING, WAITING_FOR_APPROVAL, EXECUTING, PAUSED, COMPLETED, FAILED, CANCELLED)
        PAUSED -> next in setOf(QUEUED, PLANNING, EXECUTING, VERIFYING, CANCELLED, FAILED)
        COMPLETED, FAILED, CANCELLED -> false
    }
}

@Serializable
enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL,
}

@Serializable
enum class PauseReason {
    USER_REQUESTED,
    NEEDS_INPUT,
    USER_HANDOFF,
    UNCERTAIN_SIDE_EFFECT,
    PERMISSION_REQUIRED,
}

@Serializable
data class AgentTask(
    val id: String,
    val instruction: String,
    val status: TaskStatus,
    val pauseReason: PauseReason? = null,
    val destinationLabel: String? = null,
    val verified: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)
