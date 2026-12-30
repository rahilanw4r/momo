package io.github.rahilanw4r.momo.agent.core

import io.github.rahilanw4r.momo.core.model.AgentTask
import io.github.rahilanw4r.momo.core.model.PauseReason
import io.github.rahilanw4r.momo.core.model.RiskLevel
import io.github.rahilanw4r.momo.core.model.TaskStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentCoreTest {

    @Test
    fun calculatorTool_evaluatesArithmeticAndRejectsDivisionByZero() = runTest {
        val calc = CalculatorTool()
        val ok = calc.execute(mapOf("expression" to "(2 + 3) * 4 - 1"))
        assertTrue(ok is ToolResult.Success)
        assertEquals("19", (ok as ToolResult.Success).output)

        val divZero = calc.execute(mapOf("expression" to "10 / 0"))
        assertTrue(divZero is ToolResult.Failure)

        val missing = calc.execute(emptyMap())
        assertTrue(missing is ToolResult.Failure)
    }

    @Test
    fun textTransformTool_handlesSupportedOperations() = runTest {
        val tool = TextTransformTool()
        assertEquals("MOMO", (tool.execute(mapOf("text" to "momo", "operation" to "uppercase")) as ToolResult.Success).output)
        assertEquals("3", (tool.execute(mapOf("text" to "one  two three", "operation" to "word_count")) as ToolResult.Success).output)
        assertTrue(tool.execute(mapOf("text" to "hi", "operation" to "eval")) is ToolResult.Failure)
    }

    @Test
    fun policy_enforcesRiskLevelsAndPermissionsOutsideModel() {
        val policy = DefaultExecutionPolicy()
        val step = PlanStep(toolId = "t", description = "d", arguments = mapOf("k" to "v"))

        assertTrue(policy.evaluate(ToolDefinition("t", "d", RiskLevel.LOW), step, emptySet()) is PolicyDecision.Allow)
        assertTrue(policy.evaluate(ToolDefinition("t", "d", RiskLevel.LOW, setOf("perm.a")), step, emptySet()) is PolicyDecision.Deny)
        assertTrue(policy.evaluate(ToolDefinition("t", "d", RiskLevel.LOW, setOf("perm.a")), step, setOf("perm.a")) is PolicyDecision.Allow)
        assertTrue(policy.evaluate(ToolDefinition("t", "d", RiskLevel.MEDIUM), step, emptySet()) is PolicyDecision.RequireApproval)
        assertTrue(policy.evaluate(ToolDefinition("t", "d", RiskLevel.HIGH), step, emptySet()) is PolicyDecision.RequireApproval)
        assertTrue(policy.evaluate(ToolDefinition("t", "d", RiskLevel.CRITICAL), step, emptySet()) is PolicyDecision.Deny)
    }

    @Test
    fun approvalManager_invalidatesApprovalIfArgumentsChange() = runTest {
        val approvals = InMemoryApprovalManager()
        val originalStep = PlanStep(id = "s1", toolId = "send_msg", description = "Send", arguments = mapOf("to" to "Alice"))
        val tamperedStep = originalStep.copy(arguments = mapOf("to" to "Eve"))

        val req = approvals.requestApproval(
            ApprovalRequest(
                taskId = "t1",
                stepId = originalStep.id,
                toolId = originalStep.toolId,
                description = originalStep.description,
                riskLevel = RiskLevel.HIGH,
                actionFingerprint = originalStep.actionFingerprint(),
            ),
        )
        approvals.decide(req.id, approved = true)

        assertTrue(approvals.isApproved("t1", originalStep))
        assertFalse(approvals.isApproved("t1", tamperedStep))
    }

    @Test
    fun executor_runsLowRiskToolAndRecordsAuditTrail() = runTest {
        val registry = DefaultToolRegistry().apply { register(CalculatorTool()) }
        val repo = InMemoryTaskRepository()
        val observer = RecordingExecutionObserver()
        val executor = DefaultTaskExecutor(registry, DefaultExecutionPolicy(), InMemoryApprovalManager(), repo, observer)

        val now = System.currentTimeMillis()
        val task = AgentTask(id = "t1", instruction = "Compute 6*7", status = TaskStatus.CREATED, createdAt = now, updatedAt = now)
        val plan = ExecutionPlan("t1", listOf(PlanStep(toolId = "local.calculator", description = "6*7", arguments = mapOf("expression" to "6*7"))))

        val result = executor.execute(task, plan)
        assertEquals(TaskStatus.COMPLETED, result.status)
        assertTrue(result.verified)
        assertTrue(observer.events.any { it.message.contains("42") })
    }

    @Test
    fun executor_pausesNonIdempotentToolOnFailureWithoutRetrying() = runTest {
        val riskyTool = object : Tool {
            override val definition = ToolDefinition(
                id = "msg.send",
                description = "Send message",
                riskLevel = RiskLevel.HIGH,
                idempotent = false,
            )
            override suspend fun execute(arguments: Map<String, String>): ToolResult =
                ToolResult.Failure("Network dropped after request sent", mayHaveSideEffects = true)
        }
        val registry = DefaultToolRegistry().apply { register(riskyTool) }
        val approvals = InMemoryApprovalManager()
        val repo = InMemoryTaskRepository()
        val executor = DefaultTaskExecutor(registry, DefaultExecutionPolicy(), approvals, repo)

        val now = System.currentTimeMillis()
        val task = AgentTask(id = "t2", instruction = "Send hi", status = TaskStatus.CREATED, createdAt = now, updatedAt = now)
        val step = PlanStep(id = "s1", toolId = "msg.send", description = "Send hi", arguments = mapOf("text" to "hi"))
        val plan = ExecutionPlan("t2", listOf(step))

        // First run pauses for approval
        val awaiting = executor.execute(task, plan)
        assertEquals(TaskStatus.WAITING_FOR_APPROVAL, awaiting.status)

        // Approve exact action
        val req = approvals.requestApproval(
            ApprovalRequest(
                taskId = "t2",
                stepId = step.id,
                toolId = step.toolId,
                description = step.description,
                riskLevel = RiskLevel.HIGH,
                actionFingerprint = step.actionFingerprint(),
            ),
        )
        approvals.decide(req.id, approved = true)

        // Re-run executes and marks PAUSED with UNCERTAIN_SIDE_EFFECT
        val paused = executor.execute(awaiting, plan)
        assertEquals(TaskStatus.PAUSED, paused.status)
        assertEquals(PauseReason.UNCERTAIN_SIDE_EFFECT, paused.pauseReason)
    }

    @Test
    fun executor_deniesCriticalToolAutonomously() = runTest {
        val payTool = object : Tool {
            override val definition = ToolDefinition("bank.pay", "Pay", RiskLevel.CRITICAL, idempotent = false)
            override suspend fun execute(arguments: Map<String, String>): ToolResult = ToolResult.Success("nope")
        }
        val registry = DefaultToolRegistry().apply { register(payTool) }
        val repo = InMemoryTaskRepository()
        val executor = DefaultTaskExecutor(registry, DefaultExecutionPolicy(), InMemoryApprovalManager(), repo)
        val now = System.currentTimeMillis()
        val task = AgentTask("t3", "Pay $100", TaskStatus.CREATED, createdAt = now, updatedAt = now)
        val result = executor.execute(task, ExecutionPlan("t3", listOf(PlanStep(toolId = "bank.pay", description = "pay"))))
        assertEquals(TaskStatus.FAILED, result.status)
    }

    @Test
    fun approvalManager_rejectsExpiredApprovalAndCannotReplay() = runTest {
        val approvals = InMemoryApprovalManager()
        val step = PlanStep(id = "s-exp", toolId = "msg.send", description = "Send", arguments = mapOf("to" to "Bob"))
        val expired = approvals.requestApproval(
            ApprovalRequest(
                taskId = "t-exp",
                stepId = step.id,
                toolId = step.toolId,
                description = step.description,
                riskLevel = RiskLevel.HIGH,
                actionFingerprint = step.actionFingerprint(),
                createdAt = System.currentTimeMillis() - 60_000L,
                expiresAt = System.currentTimeMillis() - 1_000L,
            ),
        )
        val decided = approvals.decide(expired.id, approved = true)
        assertEquals(ApprovalStatus.EXPIRED, decided?.status)
        assertFalse(approvals.isApproved("t-exp", step))

        // Replay attempt on already-expired request stays EXPIRED
        val replayed = approvals.decide(expired.id, approved = true)
        assertEquals(ApprovalStatus.EXPIRED, replayed?.status)
    }

    @Test
    fun approvalManager_invalidatesApprovalIfToolIdChanges() = runTest {
        val approvals = InMemoryApprovalManager()
        val original = PlanStep(id = "s-tool", toolId = "notes.write", description = "Write", arguments = mapOf("body" to "hi"))
        val swappedTool = original.copy(toolId = "files.delete")
        val req = approvals.requestApproval(
            ApprovalRequest(
                taskId = "t-tool",
                stepId = original.id,
                toolId = original.toolId,
                description = original.description,
                riskLevel = RiskLevel.MEDIUM,
                actionFingerprint = original.actionFingerprint(),
            ),
        )
        approvals.decide(req.id, approved = true)
        assertTrue(approvals.isApproved("t-tool", original))
        assertFalse(approvals.isApproved("t-tool", swappedTool))
    }

    @Test
    fun executor_populatesArgumentsJsonAndReasonOnApprovalRequest() = runTest {
        val tool = object : Tool {
            override val definition = ToolDefinition("notes.save", "Save note", RiskLevel.MEDIUM, idempotent = true)
            override suspend fun execute(arguments: Map<String, String>): ToolResult = ToolResult.Success("saved")
        }
        val registry = DefaultToolRegistry().apply { register(tool) }
        val approvals = InMemoryApprovalManager()
        val repo = InMemoryTaskRepository()
        val executor = DefaultTaskExecutor(registry, DefaultExecutionPolicy(), approvals, repo)
        val now = System.currentTimeMillis()
        val task = AgentTask("t-args", "Save note", TaskStatus.CREATED, createdAt = now, updatedAt = now)
        val step = PlanStep(id = "s-args", toolId = "notes.save", description = "Save hello", arguments = mapOf("b" to "2", "a" to "1"))
        val result = executor.execute(task, ExecutionPlan("t-args", listOf(step)))
        assertEquals(TaskStatus.WAITING_FOR_APPROVAL, result.status)

        val pending = approvals.observePending().first().first()
        assertEquals("{\"a\":\"1\",\"b\":\"2\"}", pending.argumentsJson)
        assertTrue(pending.reason.isNotBlank())
    }
}
