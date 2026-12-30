package io.github.rahilanw4r.momo.agent.core

import io.github.rahilanw4r.momo.core.model.TaskStatus

/**
 * Explicit recovery decision when evaluating a persisted task after process death,
 * worker restart, or duplicate worker invocation.
 */
enum class RecoveryAction {
    /** Task is already COMPLETED, FAILED, or CANCELLED — never execute again. */
    SKIP_ALREADY_TERMINAL,

    /** Another live worker currently holds an unexpired execution lease. */
    SKIP_OWNED_BY_OTHER,

    /** Task has a valid pending approval — wait for explicit user decision. */
    WAIT_FOR_APPROVAL,

    /** Task's pending approval expired while waiting — mark FAILED/expired and do not run. */
    EXPIRE_STALE_APPROVAL,

    /** Task has not yet been planned — safe to retry planning with the configured provider. */
    RESUME_PLANNING,

    /** Next unfinished step is safe/idempotent (or not yet started) — safe to resume. */
    RESUME_SAFE_STEP,

    /** A non-idempotent step was left EXECUTING across process death — pause, never blindly retry. */
    PAUSE_UNCERTAIN_SIDE_EFFECT,
}

data class PersistedStepSnapshot(
    val id: String,
    val toolId: String,
    val status: String,
    val idempotent: Boolean,
)

/**
 * Pure, deterministic recovery policy enforced in application code.
 *
 * Guarantees:
 * - Cancelled, completed, or failed tasks never restart.
 * - Live execution leases prevent concurrent duplicate execution.
 * - Completed steps are never re-executed.
 * - Non-idempotent in-flight steps pause with UNCERTAIN_SIDE_EFFECT rather than retrying blindly.
 */
object TaskRecoveryPolicy {

    const val DEFAULT_LEASE_TTL_MS: Long = 2 * 60 * 1000L

    fun evaluate(
        status: TaskStatus,
        ownerId: String?,
        leaseExpiresAt: Long?,
        requesterOwnerId: String,
        nowMs: Long,
        steps: List<PersistedStepSnapshot>,
        hasPendingApproval: Boolean,
        hasExpiredPendingApproval: Boolean,
    ): RecoveryAction {
        if (status.isTerminal) {
            return RecoveryAction.SKIP_ALREADY_TERMINAL
        }

        val leaseLive = ownerId != null &&
            ownerId != requesterOwnerId &&
            leaseExpiresAt != null &&
            leaseExpiresAt > nowMs
        if (leaseLive) {
            return RecoveryAction.SKIP_OWNED_BY_OTHER
        }

        if (status == TaskStatus.WAITING_FOR_APPROVAL) {
            return when {
                hasPendingApproval -> RecoveryAction.WAIT_FOR_APPROVAL
                hasExpiredPendingApproval -> RecoveryAction.EXPIRE_STALE_APPROVAL
                else -> RecoveryAction.PAUSE_UNCERTAIN_SIDE_EFFECT
            }
        }

        if (steps.isEmpty()) {
            return if (status == TaskStatus.CREATED || status == TaskStatus.QUEUED || status == TaskStatus.PLANNING) {
                RecoveryAction.RESUME_PLANNING
            } else {
                RecoveryAction.PAUSE_UNCERTAIN_SIDE_EFFECT
            }
        }

        // Any non-idempotent step left mid-execution must pause — we cannot prove it didn't cause side effects.
        val uncertainInFlight = steps.firstOrNull {
            it.status == TaskStatus.EXECUTING.name && !it.idempotent
        }
        if (uncertainInFlight != null) {
            return RecoveryAction.PAUSE_UNCERTAIN_SIDE_EFFECT
        }

        val remaining = steps.filter { it.status != TaskStatus.COMPLETED.name }
        if (remaining.isEmpty()) {
            return RecoveryAction.SKIP_ALREADY_TERMINAL
        }

        return RecoveryAction.RESUME_SAFE_STEP
    }
}
