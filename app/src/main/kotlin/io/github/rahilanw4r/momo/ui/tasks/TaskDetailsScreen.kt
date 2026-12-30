package io.github.rahilanw4r.momo.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FrontHand
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rahilanw4r.momo.agent.core.ApprovalStatus
import io.github.rahilanw4r.momo.core.database.TaskAuditEventEntity
import io.github.rahilanw4r.momo.core.database.TaskStepEntity
import io.github.rahilanw4r.momo.core.designsystem.components.MomoCard
import io.github.rahilanw4r.momo.core.designsystem.components.StatusPill
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoSpacing
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoTheme
import io.github.rahilanw4r.momo.core.model.TaskStatus
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailsScreen(
    taskId: String,
    onBack: () -> Unit,
    onOpenApproval: (String) -> Unit,
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val task by remember(taskId) { viewModel.observeTask(taskId) }.collectAsStateWithLifecycle(initialValue = null)
    val taskEntity by remember(taskId) { viewModel.observeTaskEntity(taskId) }.collectAsStateWithLifecycle(initialValue = null)
    val steps by remember(taskId) { viewModel.observeSteps(taskId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val events by remember(taskId) { viewModel.observeAuditEvents(taskId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val approvals by remember(taskId) { viewModel.observeApprovals(taskId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val pendingApproval = approvals.firstOrNull { it.status == ApprovalStatus.PENDING }
    val timeFormatter = remember { DateFormat.getTimeInstance(DateFormat.MEDIUM) }
    val completedSteps = steps.count { it.status == TaskStatus.COMPLETED.name }
    val hasLiveLease = taskEntity?.let { e ->
        e.ownerId != null && e.leaseExpiresAt != null && e.leaseExpiresAt!! > System.currentTimeMillis()
    } == true

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Task details") },
            windowInsets = WindowInsets(0, 0, 0, 0),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        val currentTask = task
        if (currentTask == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(MomoSpacing.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Task not found or already cleared.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(MomoSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        ) {
            item {
                MomoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = currentTask.instruction,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(MomoSpacing.sm))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val (label, icon, container, content) = taskBadgeColors(currentTask.status, currentTask.verified)
                        StatusPill(
                            label = label,
                            icon = icon,
                            containerColor = container,
                            contentColor = content,
                        )
                        currentTask.destinationLabel?.let { dest ->
                            Text(
                                text = dest,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val attempts = taskEntity?.attemptCount ?: 0
                    val metaParts = buildList {
                        if (steps.isNotEmpty()) add("$completedSteps/${steps.size} steps")
                        if (attempts > 0) add("Attempt $attempts")
                        if (hasLiveLease) add("Active worker")
                    }
                    if (metaParts.isNotEmpty()) {
                        Spacer(Modifier.height(MomoSpacing.xs))
                        Text(
                            text = metaParts.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    currentTask.pauseReason?.let { reason ->
                        Spacer(Modifier.height(MomoSpacing.xs))
                        Text(
                            text = "Paused: ${reason.name.lowercase().replace('_', ' ')}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(MomoSpacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm)) {
                        if (currentTask.status.canCancel) {
                            OutlinedButton(onClick = { viewModel.cancelTask(currentTask.id) }) {
                                Text("Cancel task", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (currentTask.status == TaskStatus.PAUSED && pendingApproval == null) {
                            Button(onClick = { viewModel.resumeTask(currentTask.id) }) {
                                Text("Resume")
                            }
                        }
                    }
                }
            }

            if (pendingApproval != null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MomoTheme.extended.attentionContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(MomoSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(MomoSpacing.xs),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                            ) {
                                Icon(
                                    Icons.Outlined.FrontHand,
                                    contentDescription = null,
                                    tint = MomoTheme.extended.onAttentionContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Approval required",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MomoTheme.extended.onAttentionContainer,
                                )
                            }
                            Text(
                                text = pendingApproval.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MomoTheme.extended.onAttentionContainer,
                            )
                            Button(onClick = { onOpenApproval(pendingApproval.id) }) {
                                Text("Review approval")
                            }
                        }
                    }
                }
            }

            if (steps.isNotEmpty()) {
                item {
                    Text(
                        text = "Execution plan (${steps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(steps, key = { it.id }) { step ->
                    PlanStepCard(step)
                }
            }

            if (events.isNotEmpty()) {
                item {
                    Text(
                        text = "Timeline",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(events, key = { it.id }) { event ->
                    AuditEventRow(event, timeFormatter)
                }
            }
        }
    }
}

@Composable
private fun PlanStepCard(step: TaskStepEntity) {
    MomoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Step ${step.stepIndex + 1} · ${step.toolId}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = step.status.lowercase().replace('_', ' '),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(text = step.description, style = MaterialTheme.typography.bodyMedium)
        step.outputSummary?.let { out ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Output: $out",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MomoTheme.extended.onSuccessContainer,
            )
        }
        step.errorReason?.let { err ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun AuditEventRow(
    event: TaskAuditEventEntity,
    timeFormatter: DateFormat,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = when (event.status) {
                TaskStatus.COMPLETED.name -> Icons.Outlined.CheckCircle
                TaskStatus.FAILED.name -> Icons.Outlined.ErrorOutline
                TaskStatus.WAITING_FOR_APPROVAL.name -> Icons.Outlined.FrontHand
                TaskStatus.PAUSED.name -> Icons.Outlined.PauseCircle
                TaskStatus.EXECUTING.name -> Icons.Outlined.PlayCircle
                else -> Icons.Outlined.Schedule
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = event.message, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${timeFormatter.format(Date(event.timestamp))} · ${event.status.lowercase().replace('_', ' ')}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun taskBadgeColors(status: TaskStatus, verified: Boolean) = when (status) {
    TaskStatus.COMPLETED -> Quad(
        if (verified) "Completed" else "Completed (unverified)",
        Icons.Outlined.CheckCircle,
        MomoTheme.extended.successContainer,
        MomoTheme.extended.onSuccessContainer,
    )
    TaskStatus.WAITING_FOR_APPROVAL -> Quad(
        "Needs approval",
        Icons.Outlined.FrontHand,
        MomoTheme.extended.attentionContainer,
        MomoTheme.extended.onAttentionContainer,
    )
    TaskStatus.FAILED -> Quad(
        "Failed",
        Icons.Outlined.ErrorOutline,
        MaterialTheme.colorScheme.errorContainer,
        MaterialTheme.colorScheme.onErrorContainer,
    )
    TaskStatus.PAUSED -> Quad(
        "Paused",
        Icons.Outlined.PauseCircle,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.onSecondaryContainer,
    )
    TaskStatus.CANCELLED -> Quad(
        "Cancelled",
        Icons.Outlined.ErrorOutline,
        MaterialTheme.colorScheme.surfaceContainerHigh,
        MaterialTheme.colorScheme.onSurfaceVariant,
    )
    else -> Quad(
        status.name.lowercase().replaceFirstChar { it.uppercase() },
        Icons.Outlined.PlayCircle,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.onPrimaryContainer,
    )
}
