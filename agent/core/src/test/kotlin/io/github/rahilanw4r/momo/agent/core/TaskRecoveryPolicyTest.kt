package io.github.rahilanw4r.momo.agent.core

import io.github.rahilanw4r.momo.core.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskRecoveryPolicyTest {

    private val now = 1_000_000L

    @Test
    fun terminalTasksNeverRestart() {
        for (status in listOf(TaskStatus.COMPLETED, TaskStatus.FAILED, TaskStatus.CANCELLED)) {
            val action = TaskRecoveryPolicy.evaluate(
                status = status,
                ownerId = null,
                leaseExpiresAt = null,
                requesterOwnerId = "worker-a",
                nowMs = now,
                steps = emptyList(),
                hasPendingApproval = false,
                hasExpiredPendingApproval = false,
            )
            assertEquals(RecoveryAction.SKIP_ALREADY_TERMINAL, action)
        }
    }

    @Test
    fun liveLeaseOwnedByAnotherWorkerSkipsExecution() {
        val action = TaskRecoveryPolicy.evaluate(
            status = TaskStatus.EXECUTING,
            ownerId = "worker-other",
            leaseExpiresAt = now + 60_000L,
            requesterOwnerId = "worker-a",
            nowMs = now,
            steps = listOf(PersistedStepSnapshot("s1", "local.calculator", TaskStatus.EXECUTING.name, idempotent = true)),
            hasPendingApproval = false,
            hasExpiredPendingApproval = false,
        )
        assertEquals(RecoveryAction.SKIP_OWNED_BY_OTHER, action)
    }

    @Test
    fun expiredLeaseAllowsSafeIdempotentStepToResume() {
        val action = TaskRecoveryPolicy.evaluate(
            status = TaskStatus.EXECUTING,
            ownerId = "worker-dead",
            leaseExpiresAt = now - 1_000L,
            requesterOwnerId = "worker-new",
            nowMs = now,
            steps = listOf(
                PersistedStepSnapshot("s1", "local.calculator", TaskStatus.COMPLETED.name, idempotent = true),
                PersistedStepSnapshot("s2", "local.text_transform", TaskStatus.EXECUTING.name, idempotent = true),
            ),
            hasPendingApproval = false,
            hasExpiredPendingApproval = false,
        )
        assertEquals(RecoveryAction.RESUME_SAFE_STEP, action)
    }

    @Test
    fun interruptedNonIdempotentStepPausesInsteadOfRetrying() {
        val action = TaskRecoveryPolicy.evaluate(
            status = TaskStatus.EXECUTING,
            ownerId = "worker-dead",
            leaseExpiresAt = now - 1_000L,
            requesterOwnerId = "worker-new",
            nowMs = now,
            steps = listOf(
                PersistedStepSnapshot("s1", "msg.send", TaskStatus.EXECUTING.name, idempotent = false),
            ),
            hasPendingApproval = false,
            hasExpiredPendingApproval = false,
        )
        assertEquals(RecoveryAction.PAUSE_UNCERTAIN_SIDE_EFFECT, action)
    }

    @Test
    fun interruptedPlanningResumesPlanning() {
        val action = TaskRecoveryPolicy.evaluate(
            status = TaskStatus.PLANNING,
            ownerId = null,
            leaseExpiresAt = null,
            requesterOwnerId = "worker-new",
            nowMs = now,
            steps = emptyList(),
            hasPendingApproval = false,
            hasExpiredPendingApproval = false,
        )
        assertEquals(RecoveryAction.RESUME_PLANNING, action)
    }

    @Test
    fun waitingForApprovalRespectsPendingAndExpiredApprovals() {
        val waiting = TaskRecoveryPolicy.evaluate(
            status = TaskStatus.WAITING_FOR_APPROVAL,
            ownerId = null,
            leaseExpiresAt = null,
            requesterOwnerId = "worker-new",
            nowMs = now,
            steps = emptyList(),
            hasPendingApproval = true,
            hasExpiredPendingApproval = false,
        )
        assertEquals(RecoveryAction.WAIT_FOR_APPROVAL, waiting)

        val expired = TaskRecoveryPolicy.evaluate(
            status = TaskStatus.WAITING_FOR_APPROVAL,
            ownerId = null,
            leaseExpiresAt = null,
            requesterOwnerId = "worker-new",
            nowMs = now,
            steps = emptyList(),
            hasPendingApproval = false,
            hasExpiredPendingApproval = true,
        )
        assertEquals(RecoveryAction.EXPIRE_STALE_APPROVAL, expired)
    }

    @Test
    fun allStepsCompletedSkipsExecution() {
        val action = TaskRecoveryPolicy.evaluate(
            status = TaskStatus.VERIFYING,
            ownerId = null,
            leaseExpiresAt = null,
            requesterOwnerId = "worker-new",
            nowMs = now,
            steps = listOf(PersistedStepSnapshot("s1", "local.calculator", TaskStatus.COMPLETED.name, idempotent = true)),
            hasPendingApproval = false,
            hasExpiredPendingApproval = false,
        )
        assertEquals(RecoveryAction.SKIP_ALREADY_TERMINAL, action)
    }
}
