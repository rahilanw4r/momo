package io.github.rahilanw4r.momo.agent.core

import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.PauseReason
import io.github.rahilanw4r.momo.core.model.RiskLevel
import io.github.rahilanw4r.momo.core.model.TaskStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.concurrent.ConcurrentHashMap

class DefaultToolRegistry : ToolRegistry {
    private val tools = ConcurrentHashMap<String, Tool>()

    override fun register(tool: Tool) {
        require(tool.definition.id.isNotBlank()) { "Tool ID cannot be blank" }
        tools[tool.definition.id] = tool
    }

    override fun find(toolId: String): Tool? = tools[toolId]

    override fun list(grantedPermissions: Set<String>): List<ToolDefinition> =
        tools.values
            .map { it.definition }
            .filter { grantedPermissions.containsAll(it.requiredPermissions) }
            .sortedBy { it.id }
}

/**
 * Default risk policy enforced strictly in application code (ADR-004).
 * - Missing permissions -> Deny
 * - LOW -> Allow
 * - MEDIUM -> RequireApproval
 * - HIGH -> RequireApproval
 * - CRITICAL -> Deny (never autonomous)
 */
class DefaultExecutionPolicy : ExecutionPolicy {
    override fun evaluate(
        tool: ToolDefinition,
        step: PlanStep,
        grantedPermissions: Set<String>,
    ): PolicyDecision {
        val missing = tool.requiredPermissions - grantedPermissions
        if (missing.isNotEmpty()) {
            return PolicyDecision.Deny("Missing required permission(s): ${missing.joinToString(", ")}")
        }
        return when (tool.riskLevel) {
            RiskLevel.LOW -> PolicyDecision.Allow
            RiskLevel.MEDIUM -> PolicyDecision.RequireApproval(
                riskLevel = RiskLevel.MEDIUM,
                reason = "This action modifies user-controlled data and needs confirmation.",
            )
            RiskLevel.HIGH -> PolicyDecision.RequireApproval(
                riskLevel = RiskLevel.HIGH,
                reason = "This is a high-impact action and requires explicit approval.",
            )
            RiskLevel.CRITICAL -> PolicyDecision.Deny(
                "Critical actions (payments, security changes) cannot execute autonomously.",
            )
        }
    }
}

class InMemoryApprovalManager : ApprovalManager {
    private val requests = MutableStateFlow<Map<String, ApprovalRequest>>(emptyMap())

    override suspend fun requestApproval(request: ApprovalRequest): ApprovalRequest {
        requests.update { it + (request.id to request) }
        return request
    }

    override suspend fun decide(requestId: String, approved: Boolean): ApprovalRequest? {
        var updated: ApprovalRequest? = null
        val now = System.currentTimeMillis()
        requests.update { map ->
            val current = map[requestId] ?: return@update map
            if (current.status != ApprovalStatus.PENDING) {
                updated = current
                return@update map
            }
            val next = if (now > current.expiresAt) {
                current.copy(status = ApprovalStatus.EXPIRED, decidedAt = now)
            } else {
                current.copy(
                    status = if (approved) ApprovalStatus.APPROVED else ApprovalStatus.REJECTED,
                    decidedAt = now,
                )
            }
            updated = next
            map + (requestId to next)
        }
        return updated
    }

    override suspend fun isApproved(taskId: String, step: PlanStep): Boolean {
        val fingerprint = step.actionFingerprint()
        val now = System.currentTimeMillis()
        return requests.value.values.any { req ->
            req.taskId == taskId &&
                req.stepId == step.id &&
                req.actionFingerprint == fingerprint &&
                req.status == ApprovalStatus.APPROVED &&
                now <= req.expiresAt
        }
    }

    override fun observePending(): Flow<List<ApprovalRequest>> =
        requests.map { map ->
            val now = System.currentTimeMillis()
            map.values
                .filter { it.status == ApprovalStatus.PENDING && now <= it.expiresAt }
                .sortedBy { it.createdAt }
        }
}

class InMemoryTaskRepository : TaskRepository {
    private val tasks = MutableStateFlow<Map<String, AgentTask>>(emptyMap())

    override fun observeAll(): Flow<List<AgentTask>> =
        tasks.map { map -> map.values.sortedByDescending { it.updatedAt } }

    override suspend fun getById(id: String): AgentTask? = tasks.value[id]

    override suspend fun upsert(task: AgentTask) {
        tasks.update { it + (task.id to task) }
    }

    override suspend fun updateStatus(
        id: String,
        status: TaskStatus,
        pauseReason: PauseReason?,
        verified: Boolean,
    ) {
        tasks.update { map ->
            val existing = map[id] ?: return@update map
            if (existing.status != status && !existing.status.canTransitionTo(status)) {
                throw IllegalStateException("Invalid task transition: ${existing.status} -> $status")
            }
            map + (
                id to existing.copy(
                    status = status,
                    pauseReason = pauseReason,
                    verified = verified,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    override suspend fun deleteById(id: String) {
        tasks.update { it - id }
    }

    override suspend fun clearTerminal() {
        tasks.update { map -> map.filterValues { !it.status.isTerminal } }
    }
}

class RecordingExecutionObserver : ExecutionObserver {
    private val _events = mutableListOf<ExecutionAuditEvent>()
    val events: List<ExecutionAuditEvent> get() = synchronized(_events) { _events.toList() }

    override fun onEvent(event: ExecutionAuditEvent) {
        synchronized(_events) { _events.add(event) }
    }
}

class DefaultTaskExecutor(
    private val toolRegistry: ToolRegistry,
    private val policy: ExecutionPolicy,
    private val approvalManager: ApprovalManager,
    private val taskRepository: TaskRepository,
    private val observer: ExecutionObserver? = null,
    private val onStepUpdate: (suspend (stepId: String, status: String, outputSummary: String?, errorReason: String?, verified: Boolean) -> Unit)? = null,
) : TaskExecutor {

    override suspend fun execute(
        task: AgentTask,
        plan: ExecutionPlan,
        grantedPermissions: Set<String>,
    ): AgentTask {
        var current = task
        taskRepository.upsert(current)
        emit(current.id, null, current.status, "Task started")

        try {
            if (current.status == TaskStatus.CREATED || current.status == TaskStatus.QUEUED) {
                taskRepository.updateStatus(current.id, TaskStatus.PLANNING)
                current = taskRepository.getById(current.id)!!
            }

            if (plan.steps.isEmpty()) {
                taskRepository.updateStatus(current.id, TaskStatus.FAILED)
                emit(current.id, null, TaskStatus.FAILED, "Plan contained no executable steps.")
                return taskRepository.getById(current.id)!!
            }

            var allVerified = true

            for (step in plan.steps) {
                val tool = toolRegistry.find(step.toolId)
                if (tool == null) {
                    onStepUpdate?.invoke(step.id, TaskStatus.FAILED.name, null, "Unknown tool: ${step.toolId}", false)
                    taskRepository.updateStatus(current.id, TaskStatus.FAILED)
                    emit(current.id, step.id, TaskStatus.FAILED, "Unknown tool: ${step.toolId}")
                    return taskRepository.getById(current.id)!!
                }

                when (val decision = policy.evaluate(tool.definition, step, grantedPermissions)) {
                    is PolicyDecision.Deny -> {
                        onStepUpdate?.invoke(step.id, TaskStatus.FAILED.name, null, decision.reason, false)
                        taskRepository.updateStatus(current.id, TaskStatus.FAILED)
                        emit(current.id, step.id, TaskStatus.FAILED, "Policy denied: ${decision.reason}")
                        return taskRepository.getById(current.id)!!
                    }
                    is PolicyDecision.RequireApproval -> {
                        if (!approvalManager.isApproved(current.id, step)) {
                            val argsJson = buildJsonObject {
                                step.arguments.toSortedMap().forEach { (k, v) -> put(k, v) }
                            }.toString()
                            approvalManager.requestApproval(
                                ApprovalRequest(
                                    taskId = current.id,
                                    stepId = step.id,
                                    toolId = tool.definition.id,
                                    description = step.description,
                                    riskLevel = decision.riskLevel,
                                    actionFingerprint = step.actionFingerprint(),
                                    argumentsJson = argsJson,
                                    reason = decision.reason,
                                ),
                            )
                            onStepUpdate?.invoke(step.id, TaskStatus.WAITING_FOR_APPROVAL.name, null, decision.reason, false)
                            taskRepository.updateStatus(current.id, TaskStatus.WAITING_FOR_APPROVAL)
                            emit(current.id, step.id, TaskStatus.WAITING_FOR_APPROVAL, decision.reason)
                            return taskRepository.getById(current.id)!!
                        }
                    }
                    is PolicyDecision.Allow -> Unit
                }

                onStepUpdate?.invoke(step.id, TaskStatus.EXECUTING.name, null, null, false)
                taskRepository.updateStatus(current.id, TaskStatus.EXECUTING)
                emit(current.id, step.id, TaskStatus.EXECUTING, "Executing ${tool.definition.id}")

                when (val result = tool.execute(step.arguments)) {
                    is ToolResult.Success -> {
                        onStepUpdate?.invoke(step.id, TaskStatus.COMPLETED.name, result.output, null, result.verified)
                        taskRepository.updateStatus(current.id, TaskStatus.VERIFYING)
                        if (!result.verified) allVerified = false
                        emit(current.id, step.id, TaskStatus.VERIFYING, "Result: ${result.output}")
                    }
                    is ToolResult.Failure -> {
                        if (result.mayHaveSideEffects || !tool.definition.idempotent) {
                            onStepUpdate?.invoke(step.id, TaskStatus.PAUSED.name, null, result.reason, false)
                            taskRepository.updateStatus(
                                id = current.id,
                                status = TaskStatus.PAUSED,
                                pauseReason = PauseReason.UNCERTAIN_SIDE_EFFECT,
                            )
                            emit(current.id, step.id, TaskStatus.PAUSED, "Uncertain side effect: ${result.reason}")
                        } else {
                            onStepUpdate?.invoke(step.id, TaskStatus.FAILED.name, null, result.reason, false)
                            taskRepository.updateStatus(current.id, TaskStatus.FAILED)
                            emit(current.id, step.id, TaskStatus.FAILED, result.reason)
                        }
                        return taskRepository.getById(current.id)!!
                    }
                }
            }

            taskRepository.updateStatus(current.id, TaskStatus.COMPLETED, verified = allVerified)
            emit(current.id, null, TaskStatus.COMPLETED, if (allVerified) "Completed and verified" else "Completed (unverified)")
            return taskRepository.getById(current.id)!!
        } catch (ce: CancellationException) {
            taskRepository.updateStatus(task.id, TaskStatus.CANCELLED)
            emit(task.id, null, TaskStatus.CANCELLED, "Task cancelled")
            throw ce
        }
    }

    private fun emit(taskId: String, stepId: String?, status: TaskStatus, message: String) {
        observer?.onEvent(
            ExecutionAuditEvent(
                taskId = taskId,
                stepId = stepId,
                status = status,
                message = message,
            ),
        )
    }
}
