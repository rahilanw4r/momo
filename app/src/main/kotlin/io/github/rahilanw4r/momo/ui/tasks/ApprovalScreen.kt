package io.github.rahilanw4r.momo.ui.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FrontHand
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.rahilanw4r.momo.agent.core.ApprovalRequest
import io.github.rahilanw4r.momo.agent.core.ApprovalStatus
import io.github.rahilanw4r.momo.core.designsystem.components.MomoCard
import io.github.rahilanw4r.momo.core.designsystem.components.MomoMascot
import io.github.rahilanw4r.momo.core.designsystem.components.StatusPill
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoSpacing
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoTheme
import io.github.rahilanw4r.momo.core.model.MascotState
import io.github.rahilanw4r.momo.core.model.RiskLevel
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApprovalScreen(
    approvalId: String,
    onBack: () -> Unit,
    onDecisionComplete: () -> Unit,
    viewModel: TasksViewModel = hiltViewModel(),
) {
    var request by remember(approvalId) { mutableStateOf<ApprovalRequest?>(null) }
    var loaded by remember(approvalId) { mutableStateOf(false) }

    LaunchedEffect(approvalId) {
        request = viewModel.getApproval(approvalId)
        loaded = true
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Action approval") },
            windowInsets = WindowInsets(0, 0, 0, 0),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        val item = request
        if (!loaded) {
            return
        }
        if (item == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(MomoSpacing.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Approval request not found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return
        }

        val isExpired = System.currentTimeMillis() > item.expiresAt
        val isCritical = item.riskLevel == RiskLevel.CRITICAL
        val canApprove = item.status == ApprovalStatus.PENDING && !isExpired && !isCritical
        val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MomoSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MomoSpacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MomoSpacing.md),
            ) {
                MomoMascot(state = MascotState.WAITING_FOR_APPROVAL, size = 56.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (canApprove) "Momo needs your approval" else "Approval status",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    StatusPill(
                        label = "${item.riskLevel.name} risk",
                        icon = if (isCritical) Icons.Outlined.Shield else Icons.Outlined.FrontHand,
                        containerColor = if (isCritical || item.riskLevel == RiskLevel.HIGH) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MomoTheme.extended.attentionContainer
                        },
                        contentColor = if (isCritical || item.riskLevel == RiskLevel.HIGH) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MomoTheme.extended.onAttentionContainer
                        },
                    )
                }
            }

            MomoCard(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Proposed action", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(text = item.description, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(MomoSpacing.sm))
                Text(text = "Tool", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = item.toolId,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(MomoSpacing.sm))
                Text(text = "Exact arguments (bound to SHA-256 fingerprint)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.argumentsJson,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(MomoSpacing.sm),
                    )
                }
                if (item.reason.isNotBlank()) {
                    Spacer(Modifier.height(MomoSpacing.sm))
                    Text(text = "Why approval is required", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = item.reason, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(MomoSpacing.sm))
                Text(
                    text = "Expires: ${formatter.format(Date(item.expiresAt))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isCritical) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Critical actions cannot be executed autonomously and remain denied by Momo's safety policy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(MomoSpacing.md),
                    )
                }
            } else if (isExpired || item.status != ApprovalStatus.PENDING) {
                Text(
                    text = "Current state: ${if (isExpired && item.status == ApprovalStatus.PENDING) "EXPIRED" else item.status.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
            ) {
                if (canApprove) {
                    Button(
                        onClick = {
                            viewModel.decideApproval(item.id, approved = true)
                            onDecisionComplete()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Approve")
                    }
                }
                if (item.status == ApprovalStatus.PENDING) {
                    OutlinedButton(
                        onClick = {
                            viewModel.decideApproval(item.id, approved = false)
                            onDecisionComplete()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Reject")
                    }
                }
            }

            TextButton(
                onClick = {
                    viewModel.cancelTask(item.taskId)
                    onDecisionComplete()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Cancel entire task", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
