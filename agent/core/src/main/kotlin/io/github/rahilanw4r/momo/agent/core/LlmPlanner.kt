package io.github.rahilanw4r.momo.agent.core

import io.github.rahilanw4r.momo.ai.api.AIMessage
import io.github.rahilanw4r.momo.ai.api.AIProvider
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.core.model.MessageRole
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.util.UUID

sealed interface PlanResult {
    data class Valid(val plan: ExecutionPlan) : PlanResult
    data class Invalid(val userMessage: String, val technicalDetails: String? = null) : PlanResult
}

/**
 * Provider-independent LLM-driven planner.
 *
 * Security invariants (ADR-004):
 * - Treats all model output as untrusted input.
 * - Rejects malformed JSON, empty plans, unknown tool IDs, and non-string/invalid arguments.
 * - Completely ignores any risk level suggested by the model; risk comes strictly from [ToolRegistry].
 * - Never executes tools directly.
 */
class LlmPlanner(
    private val provider: AIProvider,
    private val modelId: String,
    private val maxSteps: Int = 8,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generatePlan(
        taskId: String,
        instruction: String,
        availableTools: List<ToolDefinition>,
    ): PlanResult {
        if (instruction.isBlank()) {
            return PlanResult.Invalid("Task instruction cannot be empty.")
        }
        if (availableTools.isEmpty()) {
            return PlanResult.Invalid("No tools are currently available for planning.")
        }

        val toolMap = availableTools.associateBy { it.id }
        val request = AIRequest(
            requestId = UUID.randomUUID().toString(),
            modelId = modelId,
            systemPrompt = buildSystemPrompt(availableTools),
            messages = listOf(AIMessage(MessageRole.USER, instruction.trim())),
        )

        val buffer = StringBuilder()
        var failureMessage: String? = null
        var failureDetail: String? = null

        provider.stream(request).collect { event ->
            when (event) {
                is AIStreamEvent.Started -> Unit
                is AIStreamEvent.TextDelta -> buffer.append(event.text)
                is AIStreamEvent.Completed -> Unit
                is AIStreamEvent.Cancelled -> {
                    failureMessage = "Planning was cancelled."
                }
                is AIStreamEvent.Failed -> {
                    failureMessage = event.error.userMessage
                    failureDetail = event.error.technicalDetails
                }
            }
        }

        if (failureMessage != null) {
            return PlanResult.Invalid(failureMessage!!, failureDetail)
        }

        val raw = buffer.toString().trim()
        if (raw.isEmpty()) {
            return PlanResult.Invalid("The AI provider returned an empty plan.")
        }

        return parseAndValidate(taskId, raw, toolMap)
    }

    internal fun parseAndValidate(
        taskId: String,
        rawOutput: String,
        availableTools: Map<String, ToolDefinition>,
    ): PlanResult {
        val jsonText = extractJsonObject(rawOutput)
            ?: return PlanResult.Invalid(
                userMessage = "Could not parse a structured plan from the model response.",
                technicalDetails = "No JSON object found in planner output",
            )

        val root = runCatching { json.parseToJsonElement(jsonText).jsonObject }.getOrElse { e ->
            return PlanResult.Invalid(
                userMessage = "The model returned malformed plan JSON.",
                technicalDetails = e.message,
            )
        }

        val stepsArray = root["steps"] as? JsonArray
            ?: return PlanResult.Invalid(
                userMessage = "The generated plan did not include a 'steps' array.",
            )

        if (stepsArray.isEmpty()) {
            return PlanResult.Invalid(
                userMessage = "The generated plan contained no executable steps.",
            )
        }

        if (stepsArray.size > maxSteps) {
            return PlanResult.Invalid(
                userMessage = "The generated plan exceeded the maximum allowed step count ($maxSteps).",
            )
        }

        val validatedSteps = mutableListOf<PlanStep>()
        stepsArray.forEachIndexed { index, element ->
            val obj = element as? JsonObject
                ?: return PlanResult.Invalid("Step ${index + 1} is not a valid JSON object.")

            val toolId = (obj["tool_id"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            if (toolId.isBlank()) {
                return PlanResult.Invalid("Step ${index + 1} is missing a 'tool_id'.")
            }

            // Strictly enforce application-known tools only (ignore any model-supplied risk_level).
            if (toolId !in availableTools) {
                return PlanResult.Invalid(
                    userMessage = "Plan rejected: requested unknown or unavailable tool '$toolId'.",
                )
            }

            val description = (obj["description"] as? JsonPrimitive)?.contentOrNull?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "Run $toolId"

            val argsObj = obj["arguments"] as? JsonObject ?: JsonObject(emptyMap())
            val args = mutableMapOf<String, String>()
            for ((key, value) in argsObj) {
                val primitive = value as? JsonPrimitive
                    ?: return PlanResult.Invalid(
                        userMessage = "Step ${index + 1} argument '$key' must be a simple scalar value.",
                    )
                args[key] = primitive.contentOrNull.orEmpty()
            }

            validatedSteps.add(
                PlanStep(
                    id = "step-${index + 1}",
                    toolId = toolId,
                    description = description,
                    arguments = args,
                ),
            )
        }

        return PlanResult.Valid(ExecutionPlan(taskId = taskId, steps = validatedSteps))
    }

    private fun extractJsonObject(raw: String): String? {
        val fenced = Regex("```(?:json)?\\s*(\\{[\\s\\S]*?\\})\\s*```", RegexOption.IGNORE_CASE)
            .find(raw)?.groupValues?.getOrNull(1)
        if (fenced != null) return fenced
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start == -1 || end <= start) return null
        return raw.substring(start, end + 1)
    }

    private fun buildSystemPrompt(tools: List<ToolDefinition>): String {
        val toolList = tools.joinToString("\n") { tool ->
            "- id: ${tool.id} | description: ${tool.description}"
        }
        return """
            You are Momo's planning engine. Convert the user's request into a JSON execution plan using ONLY the tools listed below.
            Never invent tools. Never execute actions. Never include prose outside the JSON.
            Respond with ONLY valid JSON matching:
            {"steps":[{"tool_id":"<tool id>","description":"<short step description>","arguments":{"<key>":"<value>"}}]}

            Available tools:
            $toolList
        """.trimIndent()
    }
}
