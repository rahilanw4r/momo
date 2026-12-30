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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FrontHand
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rahilanw4r.momo.core.designsystem.components.MomoCard
import io.github.rahilanw4r.momo.core.designsystem.components.MomoMascot
import io.github.rahilanw4r.momo.core.designsystem.components.StatusPill
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoSpacing
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoTheme
import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.MascotState
import io.github.rahilanw4r.momo.core.model.TaskStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val hasTerminal = tasks.any { it.status.isTerminal }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Tasks") },
            windowInsets = WindowInsets(0, 0, 0, 0),
            actions = {
                if (hasTerminal) {
                    IconButton(onClick = viewModel::clearFinished) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear finished tasks")
                    }
                }
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        if (tasks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MomoSpacing.lg, vertical = MomoSpacing.md),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = MomoSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.md),
                ) {
                    MomoMascot(state = MascotState.IDLE, size = 68.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Nothing on my list yet",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Agent runtime foundation (:agent:core) is built. Real persisted tasks will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(MomoSpacing.md))
                Text(
                    text = "Planned task lifecycle",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = MomoSpacing.xs),
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        TaskCapabilityRow(Icons.Outlined.PlayCircle, "Active & queued", "Multi-step plans with live step progress and Stop controls.")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        TaskCapabilityRow(Icons.Outlined.FrontHand, "Needs approval", "Sensitive actions pause for explicit confirmation first.")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        TaskCapabilityRow(Icons.Outlined.PauseCircle, "Paused & recovery", "Interrupted actions wait instead of blindly retrying.")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        TaskCapabilityRow(Icons.Outlined.CheckCircle, "Verified outcomes", "Reports what was checked, failed, or skipped.")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        TaskCapabilityRow(Icons.Outlined.Schedule, "History & audit trail", "Persisted task records across app restarts.")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(MomoSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
            ) {
                items(tasks, key = { it.id }) { task ->
                    PersistedTaskItem(
                        task = task,
                        onCancel = { viewModel.cancelTask(task.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PersistedTaskItem(
    task: AgentTask,
    onCancel: () -> Unit,
) {
    val (label, icon, container, content) = when (task.status) {
        TaskStatus.COMPLETED -> Quad(
            if (task.verified) "Completed" else "Completed (unverified)",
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
        else -> Quad(
            task.status.name.lowercase().replaceFirstChar { it.uppercase() },
            Icons.Outlined.PlayCircle,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }

    MomoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                label = label,
                icon = icon,
                containerColor = container,
                contentColor = content,
            )
            if (task.status.canCancel) {
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Spacer(Modifier.height(MomoSpacing.sm))
        Text(text = task.instruction, style = MaterialTheme.typography.titleMedium)
        task.pauseReason?.let { reason ->
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Reason: ${reason.name.lowercase().replace('_', ' ')}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        task.destinationLabel?.let { dest ->
            Spacer(Modifier.height(2.dp))
            Text(
                text = dest,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun TaskCapabilityRow(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MomoSpacing.md, vertical = MomoSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
