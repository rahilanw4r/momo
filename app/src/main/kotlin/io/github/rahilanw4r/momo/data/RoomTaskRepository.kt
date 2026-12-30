package io.github.rahilanw4r.momo.data

import io.github.rahilanw4r.momo.agent.core.PlanStep
import io.github.rahilanw4r.momo.agent.core.TaskRepository
import io.github.rahilanw4r.momo.core.database.AgentTaskDao
import io.github.rahilanw4r.momo.core.database.AgentTaskEntity
import io.github.rahilanw4r.momo.core.database.TaskAuditEventDao
import io.github.rahilanw4r.momo.core.database.TaskAuditEventEntity
import io.github.rahilanw4r.momo.core.database.TaskStepDao
import io.github.rahilanw4r.momo.core.database.TaskStepEntity
import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.PauseReason
import io.github.rahilanw4r.momo.core.model.TaskStatus
import io.github.rahilanw4r.momo.core.security.SecretRedactor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room-backed [TaskRepository] using schema v2 (`agent_tasks`, `task_steps`, `task_audit_events`).
 *
 * Uses `INSERT OR IGNORE` + explicit `UPDATE` on `agent_tasks` to preserve child rows linked via
 * `ForeignKey(onDelete = CASCADE)`.
 */
@Singleton
class RoomTaskRepository @Inject constructor(
    private val dao: AgentTaskDao,
    private val stepDao: TaskStepDao,
    private val auditEventDao: TaskAuditEventDao,
) : TaskRepository {

    override fun observeAll(): Flow<List<AgentTask>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): AgentTask? =
        dao.getById(id)?.toDomain()

    suspend fun getEntity(id: String): AgentTaskEntity? =
        dao.getById(id)

    suspend fun getNonTerminalEntities(): List<AgentTaskEntity> =
        dao.getNonTerminal()

    fun observeById(id: String): Flow<AgentTask?> =
        dao.observeAll().map { list -> list.firstOrNull { it.id == id }?.toDomain() }

    fun observeEntity(id: String): Flow<AgentTaskEntity?> =
        dao.observeAll().map { list -> list.firstOrNull { it.id == id } }

    suspend fun insertNew(task: AgentTask, providerId: String?) {
        dao.insert(task.toEntity(providerId = providerId))
    }

    suspend fun claimLease(id: String, ownerId: String, leaseExpiresAt: Long, now: Long = System.currentTimeMillis()): Boolean =
        dao.claimLease(id, ownerId, leaseExpiresAt, now) > 0

    suspend fun releaseLease(id: String, ownerId: String, now: Long = System.currentTimeMillis()) {
        dao.releaseLease(id, ownerId, now)
    }

    suspend fun clearLease(id: String, now: Long = System.currentTimeMillis()) {
        dao.clearLease(id, now)
    }

    override suspend fun upsert(task: AgentTask) {
        val existing = dao.getById(task.id)
        if (existing == null) {
            dao.insert(task.toEntity(providerId = null))
        } else {
            dao.updateState(
                id = task.id,
                status = task.status.name,
                pauseReason = task.pauseReason?.name,
                verified = task.verified,
                updatedAt = task.updatedAt,
            )
        }
    }

    override suspend fun updateStatus(
        id: String,
        status: TaskStatus,
        pauseReason: PauseReason?,
        verified: Boolean,
    ) {
        val existing = getById(id) ?: return
        if (existing.status != status && !existing.status.canTransitionTo(status)) {
            throw IllegalStateException("Invalid task transition: ${existing.status} -> $status")
        }
        dao.updateState(
            id = id,
            status = status.name,
            pauseReason = pauseReason?.name,
            verified = verified,
            updatedAt = System.currentTimeMillis(),
        )
    }

    override suspend fun deleteById(id: String) {
        dao.deleteById(id)
    }

    override suspend fun clearTerminal() {
        dao.deleteTerminal()
    }

    fun observeSteps(taskId: String): Flow<List<TaskStepEntity>> =
        stepDao.observeByTask(taskId)

    suspend fun getSteps(taskId: String): List<TaskStepEntity> =
        stepDao.getByTask(taskId)

    suspend fun savePlanSteps(taskId: String, steps: List<PlanStep>) {
        val now = System.currentTimeMillis()
        val entities = steps.mapIndexed { index, step ->
            val argsJson = buildJsonObject {
                step.arguments.toSortedMap().forEach { (k, v) -> put(k, SecretRedactor.redact(v)) }
            }.toString()
            TaskStepEntity(
                id = step.id,
                taskId = taskId,
                stepIndex = index,
                toolId = step.toolId,
                description = step.description,
                argumentsJson = argsJson,
                status = TaskStatus.QUEUED.name,
                outputSummary = null,
                errorReason = null,
                verified = false,
                updatedAt = now,
            )
        }
        stepDao.upsertAll(entities)
    }

    suspend fun updateStep(
        stepId: String,
        status: String,
        outputSummary: String? = null,
        errorReason: String? = null,
        verified: Boolean = false,
    ) {
        stepDao.updateStep(
            id = stepId,
            status = status,
            outputSummary = outputSummary?.let { SecretRedactor.redact(it) },
            errorReason = errorReason?.let { SecretRedactor.redact(it) },
            verified = verified,
            updatedAt = System.currentTimeMillis(),
        )
    }

    fun observeAuditEvents(taskId: String): Flow<List<TaskAuditEventEntity>> =
        auditEventDao.observeByTask(taskId)

    suspend fun recordAuditEvent(
        taskId: String,
        status: TaskStatus,
        message: String,
        stepId: String? = null,
        timestamp: Long = System.currentTimeMillis(),
    ) {
        auditEventDao.insert(
            TaskAuditEventEntity(
                id = UUID.randomUUID().toString(),
                taskId = taskId,
                stepId = stepId,
                status = status.name,
                message = SecretRedactor.redact(message),
                timestamp = timestamp,
            ),
        )
    }

    private fun AgentTaskEntity.toDomain() = AgentTask(
        id = id,
        instruction = instruction,
        status = TaskStatus.entries.firstOrNull { it.name == status } ?: TaskStatus.FAILED,
        pauseReason = pauseReason?.let { pr -> PauseReason.entries.firstOrNull { it.name == pr } },
        destinationLabel = destinationLabel,
        verified = verified,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun AgentTask.toEntity(providerId: String? = null) = AgentTaskEntity(
        id = id,
        instruction = instruction,
        status = status.name,
        pauseReason = pauseReason?.name,
        destinationLabel = destinationLabel,
        verified = verified,
        createdAt = createdAt,
        updatedAt = updatedAt,
        providerId = providerId,
    )
}
