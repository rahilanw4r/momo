package io.github.rahilanw4r.momo.data

import io.github.rahilanw4r.momo.agent.core.ApprovalManager
import io.github.rahilanw4r.momo.agent.core.ApprovalRequest
import io.github.rahilanw4r.momo.agent.core.ApprovalStatus
import io.github.rahilanw4r.momo.agent.core.PlanStep
import io.github.rahilanw4r.momo.core.database.ApprovalRequestDao
import io.github.rahilanw4r.momo.core.database.ApprovalRequestEntity
import io.github.rahilanw4r.momo.core.model.RiskLevel
import io.github.rahilanw4r.momo.core.security.SecretRedactor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room-backed [ApprovalManager] enforcing:
 * - SHA-256 argument binding (`actionFingerprint`)
 * - Expiry TTL check (`expiresAt`)
 * - One-shot decision (no replay after APPROVED/REJECTED/EXPIRED)
 * - `CRITICAL` risk actions are never accepted as approved.
 */
@Singleton
class RoomApprovalManager @Inject constructor(
    private val dao: ApprovalRequestDao,
) : ApprovalManager {

    override suspend fun requestApproval(request: ApprovalRequest): ApprovalRequest {
        val sanitized = request.copy(
            argumentsJson = SecretRedactor.redact(request.argumentsJson),
            reason = SecretRedactor.redact(request.reason),
        )
        dao.upsert(sanitized.toEntity())
        return sanitized
    }

    override suspend fun decide(requestId: String, approved: Boolean): ApprovalRequest? {
        val current = dao.getById(requestId) ?: return null
        val now = System.currentTimeMillis()
        if (current.status != ApprovalStatus.PENDING.name) {
            return current.toDomain()
        }
        val nextStatus = when {
            now > current.expiresAt -> ApprovalStatus.EXPIRED
            current.riskLevel == RiskLevel.CRITICAL.name -> ApprovalStatus.REJECTED
            approved -> ApprovalStatus.APPROVED
            else -> ApprovalStatus.REJECTED
        }
        dao.updateStatus(requestId, nextStatus.name, now)
        return current.copy(status = nextStatus.name, decidedAt = now).toDomain()
    }

    override suspend fun isApproved(taskId: String, step: PlanStep): Boolean {
        val fingerprint = step.actionFingerprint()
        val entity = dao.findApproved(taskId, step.id, fingerprint) ?: return false
        if (entity.riskLevel == RiskLevel.CRITICAL.name) return false
        val now = System.currentTimeMillis()
        if (now > entity.expiresAt) {
            dao.updateStatus(entity.id, ApprovalStatus.EXPIRED.name, now)
            return false
        }
        return true
    }

    override fun observePending(): Flow<List<ApprovalRequest>> =
        dao.observePending().map { list ->
            val now = System.currentTimeMillis()
            list.filter { now <= it.expiresAt }.map { it.toDomain() }
        }

    fun observeByTask(taskId: String): Flow<List<ApprovalRequest>> =
        dao.observeByTask(taskId).map { list -> list.map { it.toDomain() } }

    suspend fun getById(requestId: String): ApprovalRequest? =
        dao.getById(requestId)?.toDomain()

    private fun ApprovalRequestEntity.toDomain() = ApprovalRequest(
        id = id,
        taskId = taskId,
        stepId = stepId,
        toolId = toolId,
        description = description,
        riskLevel = RiskLevel.entries.firstOrNull { it.name == riskLevel } ?: RiskLevel.HIGH,
        actionFingerprint = actionFingerprint,
        status = ApprovalStatus.entries.firstOrNull { it.name == status } ?: ApprovalStatus.EXPIRED,
        createdAt = createdAt,
        argumentsJson = argumentsJson,
        reason = reason,
        expiresAt = expiresAt,
        decidedAt = decidedAt,
    )

    private fun ApprovalRequest.toEntity() = ApprovalRequestEntity(
        id = id,
        taskId = taskId,
        stepId = stepId,
        toolId = toolId,
        description = description,
        argumentsJson = argumentsJson,
        riskLevel = riskLevel.name,
        actionFingerprint = actionFingerprint,
        status = status.name,
        reason = reason,
        expiresAt = expiresAt,
        createdAt = createdAt,
        decidedAt = decidedAt,
    )
}
