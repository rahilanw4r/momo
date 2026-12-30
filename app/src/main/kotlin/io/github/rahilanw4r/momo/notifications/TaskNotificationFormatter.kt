package io.github.rahilanw4r.momo.notifications

import io.github.rahilanw4r.momo.core.model.TaskStatus
import io.github.rahilanw4r.momo.core.security.SecretRedactor

data class TaskNotificationContent(
    val title: String,
    val body: String,
    val ongoing: Boolean,
    val showCancelAction: Boolean,
)

/**
 * Pure, JVM-testable formatter for task notifications.
 *
 * Security invariants:
 * - Always redacts secrets via [SecretRedactor].
 * - Truncates body text so private instructions/arguments never leak excessively.
 * - Never exposes an "Approve" action in notifications; users must open the app's ApprovalScreen.
 */
object TaskNotificationFormatter {

    private const val MAX_BODY_CHARS = 80

    fun format(
        status: TaskStatus,
        instruction: String,
        currentStepDescription: String? = null,
        pauseReasonLabel: String? = null,
    ): TaskNotificationContent {
        val safeInstruction = SecretRedactor.redact(instruction.trim()).take(MAX_BODY_CHARS)
        val safeStep = currentStepDescription?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { SecretRedactor.redact(it).take(MAX_BODY_CHARS) }
        val detail = safeStep ?: safeInstruction

        return when (status) {
            TaskStatus.CREATED, TaskStatus.QUEUED -> TaskNotificationContent(
                title = "Momo task queued",
                body = safeInstruction,
                ongoing = true,
                showCancelAction = true,
            )
            TaskStatus.PLANNING -> TaskNotificationContent(
                title = "Momo is planning…",
                body = safeInstruction,
                ongoing = true,
                showCancelAction = true,
            )
            TaskStatus.EXECUTING, TaskStatus.VERIFYING -> TaskNotificationContent(
                title = "Momo is working…",
                body = detail,
                ongoing = true,
                showCancelAction = true,
            )
            TaskStatus.WAITING_FOR_APPROVAL -> TaskNotificationContent(
                title = "Approval required",
                body = "Open Momo to review: $detail",
                ongoing = false,
                showCancelAction = true,
            )
            TaskStatus.PAUSED -> TaskNotificationContent(
                title = "Task paused",
                body = pauseReasonLabel?.let { SecretRedactor.redact(it) } ?: "Open Momo to review this task.",
                ongoing = false,
                showCancelAction = true,
            )
            TaskStatus.COMPLETED -> TaskNotificationContent(
                title = "Task completed",
                body = safeInstruction,
                ongoing = false,
                showCancelAction = false,
            )
            TaskStatus.FAILED -> TaskNotificationContent(
                title = "Task failed",
                body = "Open Momo to view details.",
                ongoing = false,
                showCancelAction = false,
            )
            TaskStatus.CANCELLED -> TaskNotificationContent(
                title = "Task cancelled",
                body = safeInstruction,
                ongoing = false,
                showCancelAction = false,
            )
        }
    }
}
