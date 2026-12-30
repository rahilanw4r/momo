package io.github.rahilanw4r.momo.notifications

import io.github.rahilanw4r.momo.core.model.TaskStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskNotificationFormatterTest {

    @Test
    fun redactsSecretsFromInstructionAndStepBody() {
        val content = TaskNotificationFormatter.format(
            status = TaskStatus.EXECUTING,
            instruction = "Use sk-1234567890abcdefghijklmnop to test",
            currentStepDescription = "Calling with Bearer secret_token_value_12345",
        )
        assertTrue(content.ongoing)
        assertTrue(content.showCancelAction)
        assertFalse(content.body.contains("sk-1234567890"))
        assertFalse(content.body.contains("secret_token_value_12345"))
    }

    @Test
    fun terminalStatesAreNotOngoingAndHideCancelAction() {
        for (status in listOf(TaskStatus.COMPLETED, TaskStatus.FAILED, TaskStatus.CANCELLED)) {
            val content = TaskNotificationFormatter.format(status, "Calculate 2 + 2")
            assertFalse(content.ongoing)
            assertFalse(content.showCancelAction)
        }
    }

    @Test
    fun approvalNotificationDirectsUserIntoAppAndAllowsCancel() {
        val content = TaskNotificationFormatter.format(
            status = TaskStatus.WAITING_FOR_APPROVAL,
            instruction = "Send draft",
            currentStepDescription = "Send email",
        )
        assertTrue(content.title.contains("Approval", ignoreCase = true))
        assertTrue(content.body.contains("Open Momo", ignoreCase = true))
        assertFalse(content.ongoing)
        assertTrue(content.showCancelAction)
    }
}
