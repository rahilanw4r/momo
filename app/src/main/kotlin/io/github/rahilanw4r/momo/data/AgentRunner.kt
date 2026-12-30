package io.github.rahilanw4r.momo.data

import io.github.rahilanw4r.momo.agent.core.ApprovalStatus
import io.github.rahilanw4r.momo.agent.core.DefaultTaskExecutor
import io.github.rahilanw4r.momo.agent.core.ExecutionAuditEvent
import io.github.rahilanw4r.momo.agent.core.ExecutionObserver
import io.github.rahilanw4r.momo.agent.core.ExecutionPlan
import io.github.rahilanw4r.momo.agent.core.ExecutionPolicy
import io.github.rahilanw4r.momo.agent.core.LlmPlanner
import io.github.rahilanw4r.momo.agent.core.PlanResult
import io.github.rahilanw4r.momo.agent.core.PlanStep
import io.github.rahilanw4r.momo.agent.core.ToolRegistry
import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.ProviderConfig
import io.github.rahilanw4r.momo.core.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates end-to-end agent execution:
 * 1. Creates and persists a task (`CREATED`).
 * 2. Plans steps via the provider-independent [LlmPlanner].
 * 3. Persists validated plan steps in Room.
 * 4. Executes permitted steps via [DefaultTaskExecutor], persisting step status and redacted audit events.
 * 5. Handles approval decisions, safe resumption (skipping completed steps), and cancellation.
 */
@Singleton
class AgentRunner @Inject constructor(
    private val toolRegistry: ToolRegistry,
    private val policy: ExecutionPolicy,
    private val approvalManager: RoomApprovalManager,
    private val taskRepository: RoomTaskRepository,
    private val providerRepository: ProviderRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val json = Json { ignoreUnknownKeys = true }

    private val auditObserver = object : ExecutionObserver {
        override fun onEvent(event: ExecutionAuditEvent) {
            scope.launch {
                taskRepository.recordAuditEvent(
                    taskId = event.taskId,
                    status = event.status,
                    message = event.message,
                    stepId = event.stepId,
                    timestamp = event.timestamp,
                )
            }
        }
    }

    private fun executor(): DefaultTaskExecutor = DefaultTaskExecutor(
        toolRegistry = toolRegistry,
        policy = policy,
        approvalManager = approvalManager,
        taskRepository = taskRepository,
        observer = auditObserver,
        onStepUpdate = { stepId, status, output, error, verified ->
            taskRepository.updateStep(stepId, status, output, error, verified)
        },
    )

    /**
     * Submits a new user instruction to plan and execute as an agent task.
     * Returns the created task ID immediately so the UI can navigate to or observe progress.
     */
    suspend fun submitTask(
        instruction: String,
        providerConfig: ProviderConfig,
        grantedPermissions: Set<String> = emptySet(),
    ): String {
        val taskId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val task = AgentTask(
            id = taskId,
            instruction = instruction.trim(),
            status = TaskStatus.CREATED,
            destinationLabel = providerConfig.displayName,
            createdAt = now,
            updatedAt = now,
        )
        taskRepository.upsert(task)
        taskRepository.recordAuditEvent(
            taskId = taskId,
            status = TaskStatus.CREATED,
            message = "Task created",
        )

        val job = scope.launch {
            runPlanAndExecute(task, providerConfig, grantedPermissions)
        }
        activeJobs[taskId] = job
        job.invokeOnCompletion { activeJobs.remove(taskId) }
        return taskId
    }

    private suspend fun runPlanAndExecute(
        task: AgentTask,
        providerConfig: ProviderConfig,
        grantedPermissions: Set<String>,
    ) {
        val client = providerRepository.buildClient(providerConfig)
        if (client == null) {
            taskRepository.updateStatus(task.id, TaskStatus.FAILED)
            taskRepository.recordAuditEvent(
                taskId = task.id,
                status = TaskStatus.FAILED,
                message = "Provider '${providerConfig.displayName}' is missing an API key or could not be initialized.",
            )
            return
        }

        taskRepository.updateStatus(task.id, TaskStatus.PLANNING)
        taskRepository.recordAuditEvent(
            taskId = task.id,
            status = TaskStatus.PLANNING,
            message = "Generating plan with ${providerConfig.displayName} (${providerConfig.modelId})",
        )

        val availableTools = toolRegistry.list(grantedPermissions)
        val planner = LlmPlanner(provider = client, modelId = providerConfig.modelId)
        when (val planResult = planner.generatePlan(task.id, task.instruction, availableTools)) {
            is PlanResult.Invalid -> {
                taskRepository.updateStatus(task.id, TaskStatus.FAILED)
                taskRepository.recordAuditEvent(
                    taskId = task.id,
                    status = TaskStatus.FAILED,
                    message = "Plan rejected: ${planResult.userMessage}",
                )
            }
            is PlanResult.Valid -> {
                taskRepository.savePlanSteps(task.id, planResult.plan.steps)
                taskRepository.recordAuditEvent(
                    taskId = task.id,
                    status = TaskStatus.PLANNING,
                    message = "Validated ${planResult.plan.steps.size} plan step(s)",
                )
                val latest = taskRepository.getById(task.id) ?: return
                executor().execute(latest, planResult.plan, grantedPermissions)
            }
        }
    }

    /**
     * Records an approval decision. If approved, resumes remaining non-completed steps of the task.
     * If rejected, cancels the task. If expired, records expiration and keeps the task paused/cancelled.
     */
    suspend fun decideApproval(
        approvalId: String,
        approved: Boolean,
        grantedPermissions: Set<String> = emptySet(),
    ) {
        val updated = approvalManager.decide(approvalId, approved) ?: return
        when (updated.status) {
            ApprovalStatus.APPROVED -> {
                taskRepository.recordAuditEvent(
                    taskId = updated.taskId,
                    stepId = updated.stepId,
                    status = TaskStatus.WAITING_FOR_APPROVAL,
                    message = "Approved ${updated.toolId}",
                )
                resumeTask(updated.taskId, grantedPermissions)
            }
            ApprovalStatus.REJECTED -> {
                taskRepository.recordAuditEvent(
                    taskId = updated.taskId,
                    stepId = updated.stepId,
                    status = TaskStatus.CANCELLED,
                    message = "Approval rejected for ${updated.toolId}",
                )
                val task = taskRepository.getById(updated.taskId)
                if (task != null && !task.status.isTerminal && task.status.canTransitionTo(TaskStatus.CANCELLED)) {
                    taskRepository.updateStatus(task.id, TaskStatus.CANCELLED)
                }
            }
            ApprovalStatus.EXPIRED -> {
                taskRepository.recordAuditEvent(
                    taskId = updated.taskId,
                    stepId = updated.stepId,
                    status = TaskStatus.FAILED,
                    message = "Approval expired for ${updated.toolId}. Task cannot proceed with a stale approval.",
                )
                val task = taskRepository.getById(updated.taskId)
                if (task != null && !task.status.isTerminal && task.status.canTransitionTo(TaskStatus.FAILED)) {
                    taskRepository.updateStatus(task.id, TaskStatus.FAILED)
                }
            }
            ApprovalStatus.PENDING -> Unit
        }
    }

    /**
     * Resumes remaining uncompleted steps for a task safely without re-executing already-completed steps.
     */
    fun resumeTask(
        taskId: String,
        grantedPermissions: Set<String> = emptySet(),
    ) {
        if (activeJobs.containsKey(taskId)) return
        val job = scope.launch {
            val task = taskRepository.getById(taskId) ?: return@launch
            if (task.status.isTerminal) return@launch
            val storedSteps = taskRepository.getSteps(taskId)
            val remaining = storedSteps
                .filter { it.status != TaskStatus.COMPLETED.name }
                .map { entity ->
                    PlanStep(
                        id = entity.id,
                        toolId = entity.toolId,
                        description = entity.description,
                        arguments = parseArgs(entity.argumentsJson),
                    )
                }
            if (remaining.isEmpty()) return@launch
            executor().execute(task, ExecutionPlan(taskId = taskId, steps = remaining), grantedPermissions)
        }
        activeJobs[taskId] = job
        job.invokeOnCompletion { activeJobs.remove(taskId) }
    }

    suspend fun cancelTask(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        val task = taskRepository.getById(taskId) ?: return
        if (!task.status.isTerminal && task.status.canTransitionTo(TaskStatus.CANCELLED)) {
            taskRepository.updateStatus(taskId, TaskStatus.CANCELLED)
            taskRepository.recordAuditEvent(
                taskId = taskId,
                status = TaskStatus.CANCELLED,
                message = "Cancelled by user",
            )
        }
    }

    private fun parseArgs(argumentsJson: String): Map<String, String> = runCatching {
        val obj = json.parseToJsonElement(argumentsJson).jsonObject
        obj.entries.mapNotNull { (k, v) ->
            val primitive = v as? JsonPrimitive ?: return@mapNotNull null
            k to (primitive.contentOrNull ?: primitive.toString())
        }.toMap()
    }.getOrDefault(emptyMap())
}
