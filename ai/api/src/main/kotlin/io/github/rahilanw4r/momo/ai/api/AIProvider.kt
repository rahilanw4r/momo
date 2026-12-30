package io.github.rahilanw4r.momo.ai.api

import io.github.rahilanw4r.momo.core.model.MessageRole
import io.github.rahilanw4r.momo.core.model.ModelCapabilities
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class AIMessage(
    val role: MessageRole,
    val content: String,
)

data class AIRequest(
    val requestId: String = UUID.randomUUID().toString(),
    val modelId: String,
    val messages: List<AIMessage>,
    val systemPrompt: String? = null,
    val maxTokens: Int? = null,
    val temperature: Double? = null,
)

data class TokenUsage(
    val promptTokens: Int? = null,
    val completionTokens: Int? = null,
    val totalTokens: Int? = null,
)

sealed interface AIError {
    val userMessage: String
    val technicalDetails: String?

    data class Authentication(
        override val userMessage: String = "Invalid or rejected API key.",
        override val technicalDetails: String? = null,
    ) : AIError

    data class RateLimited(
        override val userMessage: String = "Rate limit reached. Please wait a moment and try again.",
        override val technicalDetails: String? = null,
    ) : AIError

    data class ModelNotFound(
        override val userMessage: String = "The selected model was not found on this provider.",
        override val technicalDetails: String? = null,
    ) : AIError

    data class Network(
        override val userMessage: String = "Could not reach the provider. Check your connection.",
        override val technicalDetails: String? = null,
    ) : AIError

    data class Timeout(
        override val userMessage: String = "The provider took too long to respond.",
        override val technicalDetails: String? = null,
    ) : AIError

    data class ProviderFailure(
        val statusCode: Int? = null,
        override val userMessage: String = "The provider returned an error.",
        override val technicalDetails: String? = null,
    ) : AIError

    data class InvalidResponse(
        override val userMessage: String = "Received an unexpected response from the provider.",
        override val technicalDetails: String? = null,
    ) : AIError
}

sealed interface AIStreamEvent {
    data object Started : AIStreamEvent
    data class TextDelta(val text: String) : AIStreamEvent
    data class Completed(val usage: TokenUsage? = null) : AIStreamEvent
    data class Cancelled(val requestId: String) : AIStreamEvent
    data class Failed(val error: AIError) : AIStreamEvent
}

data class ProviderCapabilities(
    val providerId: String,
    val modelCapabilities: ModelCapabilities,
)

sealed interface ConnectionTestResult {
    data class Success(val message: String) : ConnectionTestResult
    data class Failure(val error: AIError) : ConnectionTestResult
}

/**
 * Provider-independent AI contract (ADR-002).
 * Implementations must support streaming, explicit cancellation, and normalized errors.
 */
interface AIProvider {
    val providerId: String
    suspend fun getCapabilities(): ProviderCapabilities
    suspend fun testConnection(modelId: String): ConnectionTestResult
    fun stream(request: AIRequest): Flow<AIStreamEvent>
    suspend fun cancel(requestId: String)
}
