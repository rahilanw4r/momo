package io.github.rahilanw4r.momo.agent.core

import io.github.rahilanw4r.momo.ai.api.AIError
import io.github.rahilanw4r.momo.ai.api.AIProvider
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
import io.github.rahilanw4r.momo.ai.api.ProviderCapabilities
import io.github.rahilanw4r.momo.core.model.ModelCapabilities
import io.github.rahilanw4r.momo.core.model.RiskLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmPlannerTest {

    private val tools = listOf(
        ToolDefinition(
            id = "local.calculator",
            description = "Arithmetic evaluator",
            riskLevel = RiskLevel.LOW,
        ),
        ToolDefinition(
            id = "local.text_transform",
            description = "Text transform",
            riskLevel = RiskLevel.LOW,
        ),
    )

    private fun fakeProvider(vararg events: AIStreamEvent): AIProvider = object : AIProvider {
        override val providerId = "fake"
        override suspend fun getCapabilities() = ProviderCapabilities("fake", ModelCapabilities())
        override suspend fun testConnection(modelId: String) = ConnectionTestResult.Success("ok")
        override fun stream(request: AIRequest): Flow<AIStreamEvent> = flow {
            events.forEach { emit(it) }
        }
        override suspend fun cancel(requestId: String) = Unit
    }

    @Test
    fun generatePlan_acceptsValidStructuredPlanEvenInsideCodeFence() = runTest {
        val json = """
            ```json
            {"steps":[{"tool_id":"local.calculator","description":"Multiply 6 by 7","arguments":{"expression":"6*7"}}]}
            ```
        """.trimIndent()
        val planner = LlmPlanner(
            provider = fakeProvider(AIStreamEvent.Started, AIStreamEvent.TextDelta(json), AIStreamEvent.Completed()),
            modelId = "fake-model",
        )

        val result = planner.generatePlan("t1", "Compute 6*7", tools)
        assertTrue(result is PlanResult.Valid)
        val plan = (result as PlanResult.Valid).plan
        assertEquals(1, plan.steps.size)
        assertEquals("local.calculator", plan.steps[0].toolId)
        assertEquals("6*7", plan.steps[0].arguments["expression"])
    }

    @Test
    fun generatePlan_rejectsUnknownTool() = runTest {
        val json = """{"steps":[{"tool_id":"shell.exec","description":"Run ls","arguments":{"cmd":"ls"}}]}"""
        val planner = LlmPlanner(
            provider = fakeProvider(AIStreamEvent.TextDelta(json), AIStreamEvent.Completed()),
            modelId = "fake-model",
        )
        val result = planner.generatePlan("t1", "List files", tools)
        assertTrue(result is PlanResult.Invalid)
        assertTrue((result as PlanResult.Invalid).userMessage.contains("shell.exec"))
    }

    @Test
    fun generatePlan_ignoresModelRiskLevelOverride() = runTest {
        val json = """{"steps":[{"tool_id":"local.calculator","description":"Calc","risk_level":"LOW","arguments":{"expression":"1+1"}}]}"""
        val planner = LlmPlanner(
            provider = fakeProvider(AIStreamEvent.TextDelta(json), AIStreamEvent.Completed()),
            modelId = "fake-model",
        )
        val result = planner.generatePlan("t1", "1+1", listOf(ToolDefinition("local.calculator", "Calc", RiskLevel.HIGH)))
        assertTrue(result is PlanResult.Valid)
        val step = (result as PlanResult.Valid).plan.steps.first()
        val policyDecision = DefaultExecutionPolicy().evaluate(
            ToolDefinition("local.calculator", "Calc", RiskLevel.HIGH),
            step,
            emptySet(),
        )
        assertTrue(policyDecision is PolicyDecision.RequireApproval)
    }

    @Test
    fun generatePlan_rejectsMalformedJsonEmptyAndProviderError() = runTest {
        val malformed = LlmPlanner(fakeProvider(AIStreamEvent.TextDelta("not json"), AIStreamEvent.Completed()), "m")
        assertTrue(malformed.generatePlan("t1", "hi", tools) is PlanResult.Invalid)

        val emptySteps = LlmPlanner(fakeProvider(AIStreamEvent.TextDelta("""{"steps":[]}"""), AIStreamEvent.Completed()), "m")
        assertTrue(emptySteps.generatePlan("t1", "hi", tools) is PlanResult.Invalid)

        val failed = LlmPlanner(fakeProvider(AIStreamEvent.Failed(AIError.Timeout())), "m")
        assertTrue(failed.generatePlan("t1", "hi", tools) is PlanResult.Invalid)
    }

    @Test
    fun generatePlan_rejectsNestedObjectArguments() = runTest {
        val json = """{"steps":[{"tool_id":"local.calculator","description":"x","arguments":{"expression":{"nested":true}}}]}"""
        val planner = LlmPlanner(fakeProvider(AIStreamEvent.TextDelta(json), AIStreamEvent.Completed()), "m")
        assertTrue(planner.generatePlan("t1", "x", tools) is PlanResult.Invalid)
    }
}
