package io.github.rahilanw4r.momo.agent.core

import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.PauseReason
import io.github.rahilanw4r.momo.core.model.RiskLevel
import io.github.rahilanw4r.momo.core.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonElement
import java.security.MessageDigest
import java.util.UUID

/**
 * Describes a callable tool registered with [ToolRegistry].
 */
data class ToolDefinition(
    val id: String,
    val description: String,
    val riskLevel: RiskLevel,
    val requiredPermissions: Set<String> = emptySet(),
    val idempotent: Boolean = true,
)

sealed interface ToolResult {
    data class Success(val output: String, val structured: JsonElement? = null, val verified: Boolean = true) : ToolResult
    data class Failure(val reason: String, val mayHaveSideEffects: Boolean = false) : ToolResult
}

interface Tool {
    val definition: ToolDefinition
    suspend fun execute(arguments: Map<String, String>): ToolResult
}

interface ToolRegistry {
    fun register(tool: Tool)
    fun find(toolId: String): Tool?
    fun list(grantedPermissions: Set<String> = emptySet()): List<ToolDefinition>
}

/**
 * Immutable execution step within an [ExecutionPlan].
 */
data class PlanStep(
    val id: String = UUID.randomUUID().toString(),
    val toolId: String,
    val description: String,
    val arguments: Map<String, String> = emptyMap(),
) {
    /**
     * Deterministic SHA-256 fingerprint binding approvals to exact tool + arguments.
     * Any modification after approval invalidates the approval.
     */
    fun actionFingerprint(): String {
        val canonical = buildString {
            append(toolId)
            append('|')
            arguments.toSortedMap().forEach { (k, v) ->
                append(k).append('=').append(v).append(';')
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

data class ExecutionPlan(
    val taskId: String,
    val steps: List<PlanStep>,
)

sealed interface PolicyDecision {
    data object Allow : PolicyDecision
    data class RequireApproval(val riskLevel: RiskLevel, val reason: String) : PolicyDecision
    data class Deny(val reason: String) : PolicyDecision
}

/**
 * Enforces safety strictly outside the AI model (ADR-004).
 */
interface ExecutionPolicy {
    fun evaluate(
        tool: ToolDefinition,
        step: PlanStep,
        grantedPermissions: Set<String>,
    ): PolicyDecision
}

enum class ApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED,
    EXPIRED,
}

data class ApprovalRequest(
    val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val stepId: String,
    val toolId: String,
    val description: String,
    val riskLevel: RiskLevel,
    val actionFingerprint: String,
    val status: ApprovalStatus = ApprovalStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val argumentsJson: String = "{}",
    val reason: String = "",
    val expiresAt: Long = createdAt + DEFAULT_APPROVAL_TTL_MS,
    val decidedAt: Long? = null,
) {
    companion object {
        const val DEFAULT_APPROVAL_TTL_MS: Long = 15 * 60 * 1000L
    }
}

interface ApprovalManager {
    suspend fun requestApproval(request: ApprovalRequest): ApprovalRequest
    suspend fun decide(requestId: String, approved: Boolean): ApprovalRequest?
    suspend fun isApproved(taskId: String, step: PlanStep): Boolean
    fun observePending(): Flow<List<ApprovalRequest>>
}

data class ExecutionAuditEvent(
    val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val stepId: String? = null,
    val status: TaskStatus,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
)

interface ExecutionObserver {
    fun onEvent(event: ExecutionAuditEvent)
}

interface TaskRepository {
    fun observeAll(): Flow<List<AgentTask>>
    suspend fun getById(id: String): AgentTask?
    suspend fun upsert(task: AgentTask)
    suspend fun updateStatus(
        id: String,
        status: TaskStatus,
        pauseReason: PauseReason? = null,
        verified: Boolean = false,
    )
    suspend fun deleteById(id: String)
    suspend fun clearTerminal()
}

interface Planner {
    suspend fun plan(instruction: String, availableTools: List<ToolDefinition>): ExecutionPlan
}

interface TaskExecutor {
    suspend fun execute(
        task: AgentTask,
        plan: ExecutionPlan,
        grantedPermissions: Set<String> = emptySet(),
    ): AgentTask
}

interface Agent {
    suspend fun run(
        instruction: String,
        grantedPermissions: Set<String> = emptySet(),
    ): AgentTask
}
