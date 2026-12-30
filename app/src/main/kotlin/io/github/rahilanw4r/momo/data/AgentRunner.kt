package io.github.rahilanw4r.momo.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.rahilanw4r.momo.agent.core.ApprovalStatus
import io.github.rahilanw4r.momo.agent.core.DefaultTaskExecutor
import io.github.rahilanw4r.momo.agent.core.ExecutionAuditEvent
import io.github.rahilanw4r.momo.agent.core.ExecutionObserver
import io.github.rahilanw4r.momo.agent.core.ExecutionPlan
import io.github.rahilanw4r.momo.agent.core.ExecutionPolicy
import io.github.rahilanw4r.momo.agent.core.LlmPlanner
import io.github.rahilanw4r.momo.agent.core.PersistedStepSnapshot
import io.github.rahilanw4r.momo.agent.core.PlanResult
import io.github.rahilanw4r.momo.agent.core.PlanStep
import io.github.rahilanw4r.momo.agent.core.RecoveryAction
import io.github.rahilanw4r.momo.agent.core.TaskRecoveryPolicy
import io.github.rahilanw4r.momo.agent.core.ToolRegistry
import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.PauseReason
import io.github.rahilanw4r.momo.core.model.ProviderConfig
import io.github.rahilanw4r.momo.core.model.TaskStatus
import io.github.rahilanw4r.momo.notifications.TaskNotificationManager
import io.github.rahilanw4r.momo.worker.AgentTaskWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates end-to-end agent execution across WorkManager, Room v3 execution leases,
 * process-death recovery, approvals, and privacy-safe notifications.
 *
 * Room is the single source of truth for task state. Workers always re-read the task and
 * claim an atomic execution lease before planning or executing any step.
 */
@Singleton
class AgentRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val toolRegistry: ToolRegistry,
    private val policy: ExecutionPolicy,
    private val approvalManager: RoomApprovalManager,
    private val taskRepository: RoomTaskRepository,
    private val providerRepository: ProviderRepository,
    private val notifications: TaskNotificationManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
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
     * Persists a new task (`CREATED`) with its configured `providerId` and schedules unique
     * WorkManager execution (`NetworkType.CONNECTED` for LLM planning).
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
        taskRepository.insertNew(task, providerId = providerConfig.id)
        taskRepository.recordAuditEvent(
            taskId = taskId,
            status = TaskStatus.CREATED,
            message = "Task queued for background execution",
        )
        notifications.notifyStatus(
            taskId = taskId,
            status = TaskStatus.QUEUED,
            instruction = task.instruction,
        )
        AgentTaskWorker.enqueue(
            context = context,
            taskId = taskId,
            requiresNetwork = true,
        )
        return taskId
    }

    /**
     * Called by [AgentTaskWorker.doWork]. Returns `true` if WorkManager should retry with backoff,
     * `false` if work succeeded, was skipped cleanly, or reached a terminal/paused state.
     */
    suspend fun executeFromWorker(
        taskId: String,
        workerOwnerId: String,
        grantedPermissions: Set<String> = emptySet(),
    ): Boolean {
        val entity = taskRepository.getEntity(taskId) ?: return false
        val status = TaskStatus.entries.firstOrNull { it.name == entity.status } ?: TaskStatus.FAILED
        val steps = taskRepository.getSteps(taskId)
        val approvals = approvalManager.observeByTask(taskId).first()
        val now = System.currentTimeMillis()

        val hasPendingApproval = approvals.any { it.status == ApprovalStatus.PENDING && now <= it.expiresAt }
        val hasExpiredPendingApproval = approvals.any { it.status == ApprovalStatus.PENDING && now > it.expiresAt }

        val snapshots = steps.map { s ->
            val tool = toolRegistry.find(s.toolId)
            PersistedStepSnapshot(
                id = s.id,
                toolId = s.toolId,
                status = s.status,
                idempotent = tool?.definition?.idempotent ?: false,
            )
        }

        val action = TaskRecoveryPolicy.evaluate(
            status = status,
            ownerId = entity.ownerId,
            leaseExpiresAt = entity.leaseExpiresAt,
            requesterOwnerId = workerOwnerId,
            nowMs = now,
            steps = snapshots,
            hasPendingApproval = hasPendingApproval,
            hasExpiredPendingApproval = hasExpiredPendingApproval,
        )

        when (action) {
            RecoveryAction.SKIP_ALREADY_TERMINAL,
            RecoveryAction.SKIP_OWNED_BY_OTHER,
            -> return false

            RecoveryAction.WAIT_FOR_APPROVAL -> {
                notifications.notifyStatus(
                    taskId = taskId,
                    status = TaskStatus.WAITING_FOR_APPROVAL,
                    instruction = entity.instruction,
                )
                return false
            }

            RecoveryAction.EXPIRE_STALE_APPROVAL -> {
                approvals
                    .filter { it.status == ApprovalStatus.PENDING && now > it.expiresAt }
                    .forEach { approvalManager.decide(it.id, approved = false) }
                if (!status.isTerminal && status.canTransitionTo(TaskStatus.FAILED)) {
                    taskRepository.updateStatus(taskId, TaskStatus.FAILED)
                }
                taskRepository.recordAuditEvent(
                    taskId = taskId,
                    status = TaskStatus.FAILED,
                    message = "Pending approval expired before execution resumed.",
                )
                notifications.notifyStatus(
                    taskId = taskId,
                    status = TaskStatus.FAILED,
                    instruction = entity.instruction,
                )
                return false
            }

            RecoveryAction.PAUSE_UNCERTAIN_SIDE_EFFECT -> {
                if (!status.isTerminal && status != TaskStatus.PAUSED && status.canTransitionTo(TaskStatus.PAUSED)) {
                    taskRepository.updateStatus(taskId, TaskStatus.PAUSED, pauseReason = PauseReason.UNCERTAIN_SIDE_EFFECT)
                }
                taskRepository.clearLease(taskId)
                taskRepository.recordAuditEvent(
                    taskId = taskId,
                    status = TaskStatus.PAUSED,
                    message = "Paused after interruption: an in-flight non-idempotent step cannot be retried safely.",
                )
                notifications.notifyStatus(
                    taskId = taskId,
                    status = TaskStatus.PAUSED,
                    instruction = entity.instruction,
                    pauseReasonLabel = "Interrupted step requires review",
                )
                return false
            }

            RecoveryAction.RESUME_PLANNING,
            RecoveryAction.RESUME_SAFE_STEP,
            -> Unit
        }

        val leaseExpiresAt = now + TaskRecoveryPolicy.DEFAULT_LEASE_TTL_MS
        val claimed = taskRepository.claimLease(
            id = taskId,
            ownerId = workerOwnerId,
            leaseExpiresAt = leaseExpiresAt,
            now = now,
        )
        if (!claimed) {
            return false
        }

        return try {
            if (action == RecoveryAction.RESUME_PLANNING) {
                val providerId = entity.providerId
                val providerConfig = providerId?.let { providerRepository.getProvider(it) }
                if (providerConfig == null) {
                    taskRepository.updateStatus(taskId, TaskStatus.FAILED)
                    taskRepository.recordAuditEvent(
                        taskId = taskId,
                        status = TaskStatus.FAILED,
                        message = "Configured AI provider is no longer available.",
                    )
                    notifications.notifyStatus(taskId, TaskStatus.FAILED, entity.instruction)
                    return false
                }
                runPlanAndExecute(taskId, entity.instruction, providerConfig, grantedPermissions)
            } else {
                val latest = taskRepository.getById(taskId) ?: return false
                if (latest.status.isTerminal) return false
                val remaining = steps
                    .filter { it.status != TaskStatus.COMPLETED.name }
                    .map { stepEntity ->
                        PlanStep(
                            id = stepEntity.id,
                            toolId = stepEntity.toolId,
                            description = stepEntity.description,
                            arguments = parseArgs(stepEntity.argumentsJson),
                        )
                    }
                if (remaining.isEmpty()) return false
                notifications.notifyStatus(
                    taskId = taskId,
                    status = TaskStatus.EXECUTING,
                    instruction = entity.instruction,
                    currentStepDescription = remaining.first().description,
                )
                val finalTask = executor().execute(latest, ExecutionPlan(taskId, remaining), grantedPermissions)
                notifications.notifyStatus(
                    taskId = taskId,
                    status = finalTask.status,
                    instruction = finalTask.instruction,
                )
            }
            false
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            taskRepository.releaseLease(taskId, workerOwnerId)
        }
    }

    private suspend fun runPlanAndExecute(
        taskId: String,
        instruction: String,
        providerConfig: ProviderConfig,
        grantedPermissions: Set<String>,
    ) {
        val client = providerRepository.buildClient(providerConfig)
        if (client == null) {
            taskRepository.updateStatus(taskId, TaskStatus.FAILED)
            taskRepository.recordAuditEvent(
                taskId = taskId,
                status = TaskStatus.FAILED,
                message = "Provider '${providerConfig.displayName}' is missing an API key or could not be initialized.",
            )
            notifications.notifyStatus(taskId, TaskStatus.FAILED, instruction)
            return
        }

        val current = taskRepository.getById(taskId) ?: return
        if (current.status.isTerminal) return
        if (current.status != TaskStatus.PLANNING && current.status.canTransitionTo(TaskStatus.PLANNING)) {
            taskRepository.updateStatus(taskId, TaskStatus.PLANNING)
        }
        taskRepository.recordAuditEvent(
            taskId = taskId,
            status = TaskStatus.PLANNING,
            message = "Generating plan with ${providerConfig.displayName} (${providerConfig.modelId})",
        )
        notifications.notifyStatus(taskId, TaskStatus.PLANNING, instruction)

        val availableTools = toolRegistry.list(grantedPermissions)
        val planner = LlmPlanner(provider = client, modelId = providerConfig.modelId)
        when (val planResult = planner.generatePlan(taskId, instruction, availableTools)) {
            is PlanResult.Invalid -> {
                taskRepository.updateStatus(taskId, TaskStatus.FAILED)
                taskRepository.recordAuditEvent(
                    taskId = taskId,
                    status = TaskStatus.FAILED,
                    message = "Plan rejected: ${planResult.userMessage}",
                )
                notifications.notifyStatus(taskId, TaskStatus.FAILED, instruction)
            }
            is PlanResult.Valid -> {
                taskRepository.savePlanSteps(taskId, planResult.plan.steps)
                taskRepository.recordAuditEvent(
                    taskId = taskId,
                    status = TaskStatus.PLANNING,
                    message = "Validated ${planResult.plan.steps.size} plan step(s)",
                )
                val latest = taskRepository.getById(taskId) ?: return
                if (latest.status.isTerminal) return
                notifications.notifyStatus(
                    taskId = taskId,
                    status = TaskStatus.EXECUTING,
                    instruction = instruction,
                    currentStepDescription = planResult.plan.steps.firstOrNull()?.description,
                )
                val finalTask = executor().execute(latest, planResult.plan, grantedPermissions)
                notifications.notifyStatus(
                    taskId = taskId,
                    status = finalTask.status,
                    instruction = finalTask.instruction,
                )
            }
        }
    }

    /**
     * Records an approval decision. If approved, schedules safe WorkManager resumption
     * (never bypassing the Room approval check).
     */
    suspend fun decideApproval(
        approvalId: String,
        approved: Boolean,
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
                resumeTask(updated.taskId)
            }
            ApprovalStatus.REJECTED -> {
                AgentTaskWorker.cancel(context, updated.taskId)
                taskRepository.clearLease(updated.taskId)
                taskRepository.recordAuditEvent(
                    taskId = updated.taskId,
                    stepId = updated.stepId,
                    status = TaskStatus.CANCELLED,
                    message = "Approval rejected for ${updated.toolId}",
                )
                val task = taskRepository.getById(updated.taskId)
                if (task != null && !task.status.isTerminal && task.status.canTransitionTo(TaskStatus.CANCELLED)) {
                    taskRepository.updateStatus(task.id, TaskStatus.CANCELLED)
                    notifications.notifyStatus(task.id, TaskStatus.CANCELLED, task.instruction)
                }
            }
            ApprovalStatus.EXPIRED -> {
                AgentTaskWorker.cancel(context, updated.taskId)
                taskRepository.clearLease(updated.taskId)
                taskRepository.recordAuditEvent(
                    taskId = updated.taskId,
                    stepId = updated.stepId,
                    status = TaskStatus.FAILED,
                    message = "Approval expired for ${updated.toolId}. Task cannot proceed with a stale approval.",
                )
                val task = taskRepository.getById(updated.taskId)
                if (task != null && !task.status.isTerminal && task.status.canTransitionTo(TaskStatus.FAILED)) {
                    taskRepository.updateStatus(task.id, TaskStatus.FAILED)
                    notifications.notifyStatus(task.id, TaskStatus.FAILED, task.instruction)
                }
            }
            ApprovalStatus.PENDING -> Unit
        }
    }

    /**
     * Schedules WorkManager to safely resume unfinished steps for a non-terminal task.
     */
    fun resumeTask(taskId: String) {
        AgentTaskWorker.enqueue(
            context = context,
            taskId = taskId,
            requiresNetwork = false,
        )
    }

    /**
     * Cancels WorkManager unique work, clears the lease, records an audit event,
     * and updates the notification.
     */
    suspend fun cancelTask(taskId: String) {
        AgentTaskWorker.cancel(context, taskId)
        taskRepository.clearLease(taskId)
        val task = taskRepository.getById(taskId) ?: return
        if (!task.status.isTerminal && task.status.canTransitionTo(TaskStatus.CANCELLED)) {
            taskRepository.updateStatus(taskId, TaskStatus.CANCELLED)
            taskRepository.recordAuditEvent(
                taskId = taskId,
                status = TaskStatus.CANCELLED,
                message = "Cancelled by user",
            )
            notifications.notifyStatus(taskId, TaskStatus.CANCELLED, task.instruction)
        } else {
            notifications.cancel(taskId)
        }
    }

    /**
     * Lightweight startup recovery pass invoked from [io.github.rahilanw4r.momo.MomoApplication].
     * Re-evaluates non-terminal tasks whose execution lease expired across process death.
     */
    fun recoverOnStartup() {
        scope.launch {
            val nonTerminal = taskRepository.getNonTerminalEntities()
            val now = System.currentTimeMillis()
            for (entity in nonTerminal) {
                val expiry = entity.leaseExpiresAt
                val leaseLive = entity.ownerId != null && expiry != null && expiry > now
                if (leaseLive) continue
                val status = TaskStatus.entries.firstOrNull { it.name == entity.status } ?: continue
                if (status == TaskStatus.PAUSED) continue
                AgentTaskWorker.enqueue(
                    context = context,
                    taskId = entity.id,
                    requiresNetwork = status == TaskStatus.CREATED ||
                        status == TaskStatus.QUEUED ||
                        status == TaskStatus.PLANNING,
                )
            }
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
