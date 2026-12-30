package io.github.rahilanw4r.momo.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FrontHand
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.rahilanw4r.momo.core.designsystem.components.MomoMascot
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoSpacing
import io.github.rahilanw4r.momo.core.model.MascotState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen() {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Tasks") })
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MomoSpacing.lg, vertical = MomoSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MomoMascot(state = MascotState.IDLE, size = 104.dp)
            Spacer(Modifier.height(MomoSpacing.md))
            Text(
                text = "Nothing on my list yet",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(MomoSpacing.xs))
            Text(
                text = "Task execution is not implemented in this build. When agent orchestration lands in Milestone 3, real tasks will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(MomoSpacing.xl))
            Text(
                text = "Planned task lifecycle",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = MomoSpacing.sm),
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    TaskCapabilityRow(Icons.Outlined.PlayCircle, "Active & queued", "Multi-step plans running with live step progress and Stop controls.")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    TaskCapabilityRow(Icons.Outlined.FrontHand, "Needs approval", "Sensitive actions pause for explicit user confirmation before executing.")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    TaskCapabilityRow(Icons.Outlined.PauseCircle, "Paused & recovery", "Interrupted non-idempotent actions wait instead of blindly retrying.")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    TaskCapabilityRow(Icons.Outlined.CheckCircle, "Verified outcomes", "Tasks report what was checked, plus any failed or skipped steps.")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    TaskCapabilityRow(Icons.Outlined.Schedule, "History & audit trail", "Persisted task records stay inspectable across app restarts.")
                }
            }
        }
    }
}

@Composable
private fun TaskCapabilityRow(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(MomoSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
