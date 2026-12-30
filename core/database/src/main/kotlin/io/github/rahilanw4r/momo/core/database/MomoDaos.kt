package io.github.rahilanw4r.momo.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getById(id: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(conversation: ConversationEntity)

    @Query("UPDATE conversations SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: String, updatedAt: Long)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAt: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeByConversation(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getByConversation(conversationId: String): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: MessageEntity)

    @Query("UPDATE messages SET content = :content, status = :status, errorSummary = :errorSummary, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateContentAndStatus(
        id: String,
        content: String,
        status: String,
        errorSummary: String?,
        updatedAt: Long,
    )

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteByConversation(conversationId: String)
}

@Dao
interface ProviderConfigDao {
    @Query("SELECT * FROM provider_configs ORDER BY isDefault DESC, displayName ASC")
    fun observeAll(): Flow<List<ProviderConfigEntity>>

    @Query("SELECT * FROM provider_configs")
    suspend fun getAll(): List<ProviderConfigEntity>

    @Query("SELECT * FROM provider_configs WHERE id = :id")
    suspend fun getById(id: String): ProviderConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProviderConfigEntity)

    @Query("UPDATE provider_configs SET isDefault = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setDefault(id: String)

    @Query("DELETE FROM provider_configs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM provider_configs")
    suspend fun deleteAll()
}

@Dao
interface AgentTaskDao {
    @Query("SELECT * FROM agent_tasks ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<AgentTaskEntity>>

    @Query("SELECT * FROM agent_tasks WHERE id = :id")
    suspend fun getById(id: String): AgentTaskEntity?

    @Query("SELECT * FROM agent_tasks WHERE status NOT IN ('COMPLETED', 'FAILED', 'CANCELLED') ORDER BY updatedAt ASC")
    suspend fun getNonTerminal(): List<AgentTaskEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(task: AgentTaskEntity)

    @Query("UPDATE agent_tasks SET status = :status, pauseReason = :pauseReason, verified = :verified, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateState(
        id: String,
        status: String,
        pauseReason: String?,
        verified: Boolean,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE agent_tasks
        SET ownerId = :ownerId, leaseExpiresAt = :leaseExpiresAt, attemptCount = attemptCount + 1, updatedAt = :now
        WHERE id = :id
          AND status NOT IN ('COMPLETED', 'FAILED', 'CANCELLED')
          AND (ownerId IS NULL OR ownerId = :ownerId OR leaseExpiresAt IS NULL OR leaseExpiresAt < :now)
        """,
    )
    suspend fun claimLease(id: String, ownerId: String, leaseExpiresAt: Long, now: Long): Int

    @Query(
        """
        UPDATE agent_tasks
        SET ownerId = NULL, leaseExpiresAt = NULL, updatedAt = :now
        WHERE id = :id AND ownerId = :ownerId
        """,
    )
    suspend fun releaseLease(id: String, ownerId: String, now: Long): Int

    @Query("UPDATE agent_tasks SET ownerId = NULL, leaseExpiresAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun clearLease(id: String, now: Long)

    @Query("DELETE FROM agent_tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM agent_tasks WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun deleteTerminal()

    @Query("DELETE FROM agent_tasks")
    suspend fun deleteAll()
}

@Dao
interface TaskStepDao {
    @Query("SELECT * FROM task_steps WHERE taskId = :taskId ORDER BY stepIndex ASC")
    fun observeByTask(taskId: String): Flow<List<TaskStepEntity>>

    @Query("SELECT * FROM task_steps WHERE taskId = :taskId ORDER BY stepIndex ASC")
    suspend fun getByTask(taskId: String): List<TaskStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(steps: List<TaskStepEntity>)

    @Query("UPDATE task_steps SET status = :status, outputSummary = :outputSummary, errorReason = :errorReason, verified = :verified, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStep(
        id: String,
        status: String,
        outputSummary: String?,
        errorReason: String?,
        verified: Boolean,
        updatedAt: Long,
    )
}

@Dao
interface ApprovalRequestDao {
    @Query("SELECT * FROM approval_requests WHERE status = 'PENDING' ORDER BY createdAt ASC")
    fun observePending(): Flow<List<ApprovalRequestEntity>>

    @Query("SELECT * FROM approval_requests WHERE taskId = :taskId ORDER BY createdAt ASC")
    fun observeByTask(taskId: String): Flow<List<ApprovalRequestEntity>>

    @Query("SELECT * FROM approval_requests WHERE id = :id")
    suspend fun getById(id: String): ApprovalRequestEntity?

    @Query("SELECT * FROM approval_requests WHERE taskId = :taskId AND stepId = :stepId AND actionFingerprint = :fingerprint AND status = 'APPROVED' LIMIT 1")
    suspend fun findApproved(taskId: String, stepId: String, fingerprint: String): ApprovalRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(request: ApprovalRequestEntity)

    @Query("UPDATE approval_requests SET status = :status, decidedAt = :decidedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, decidedAt: Long?)
}

@Dao
interface TaskAuditEventDao {
    @Query("SELECT * FROM task_audit_events WHERE taskId = :taskId ORDER BY timestamp ASC")
    fun observeByTask(taskId: String): Flow<List<TaskAuditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(event: TaskAuditEventEntity)
}
