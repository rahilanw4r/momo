package io.github.rahilanw4r.momo.data

import io.github.rahilanw4r.momo.agent.core.TaskRepository
import io.github.rahilanw4r.momo.core.database.AgentTaskDao
import io.github.rahilanw4r.momo.core.database.AgentTaskEntity
import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.PauseReason
import io.github.rahilanw4r.momo.core.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room-backed [TaskRepository] using the existing `agent_tasks` table (no schema migration required).
 */
@Singleton
class RoomTaskRepository @Inject constructor(
    private val dao: AgentTaskDao,
) : TaskRepository {

    override fun observeAll(): Flow<List<AgentTask>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): AgentTask? =
        dao.observeAll().first().firstOrNull { it.id == id }?.toDomain()

    override suspend fun upsert(task: AgentTask) {
        dao.upsert(task.toEntity())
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
        dao.upsert(
            existing.copy(
                status = status,
                pauseReason = pauseReason,
                verified = verified,
                updatedAt = System.currentTimeMillis(),
            ).toEntity(),
        )
    }

    override suspend fun deleteById(id: String) {
        val remaining = dao.observeAll().first().filterNot { it.id == id }
        dao.deleteAll()
        remaining.forEach { dao.upsert(it) }
    }

    override suspend fun clearTerminal() {
        val remaining = dao.observeAll().first().filterNot {
            val s = TaskStatus.entries.firstOrNull { st -> st.name == it.status } ?: TaskStatus.FAILED
            s.isTerminal
        }
        dao.deleteAll()
        remaining.forEach { dao.upsert(it) }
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

    private fun AgentTask.toEntity() = AgentTaskEntity(
        id = id,
        instruction = instruction,
        status = status.name,
        pauseReason = pauseReason?.name,
        destinationLabel = destinationLabel,
        verified = verified,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
