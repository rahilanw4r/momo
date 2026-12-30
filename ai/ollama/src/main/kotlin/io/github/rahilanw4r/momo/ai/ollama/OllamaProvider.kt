package io.github.rahilanw4r.momo.ai.ollama

import io.github.rahilanw4r.momo.ai.api.AIError
import io.github.rahilanw4r.momo.ai.api.AIProvider
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
import io.github.rahilanw4r.momo.ai.api.ProviderCapabilities
import io.github.rahilanw4r.momo.ai.openai.OpenAiProvider
import io.github.rahilanw4r.momo.core.model.ModelCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Local-network Ollama adapter.
 * Uses Ollama's OpenAI-compatible /v1/chat/completions endpoint for streaming and /api/tags for health checks
 * and model discovery. No API key is required for typical private-network Ollama servers.
 */
class OllamaProvider(
    override val providerId: String,
    private val baseUrl: String,
    apiKey: String = "",
    private val client: OkHttpClient,
) : AIProvider {

    constructor(
        providerId: String,
        baseUrl: String,
        apiKey: String = "",
    ) : this(providerId, baseUrl, apiKey, defaultClient())

    private val json = Json { ignoreUnknownKeys = true }
    private val openAiBaseUrl = normalizeOpenAiBase(baseUrl)
    private val rootUrl = openAiBaseUrl.removeSuffix("/v1")
    private val delegate = OpenAiProvider(
        providerId = providerId,
        baseUrl = openAiBaseUrl,
        apiKey = apiKey.ifBlank { "ollama" },
        client = client,
    )

    override suspend fun getCapabilities(): ProviderCapabilities = ProviderCapabilities(
        providerId = providerId,
        modelCapabilities = ModelCapabilities(
            supportsStreaming = true,
            supportsToolCalling = false,
            supportsVision = false,
            supportsStructuredOutput = false,
        ),
    )

    override suspend fun testConnection(modelId: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$rootUrl/api/tags")
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext ConnectionTestResult.Failure(
                            AIError.ProviderFailure(
                                statusCode = response.code,
                                userMessage = "Ollama endpoint returned HTTP ${response.code}.",
                            ),
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    val models = parseModelNames(body)
                    if (models.isEmpty()) {
                        ConnectionTestResult.Success("Connected to Ollama (no models listed yet).")
                    } else if (modelId.isNotBlank() && models.none { it == modelId || it.startsWith("$modelId:") }) {
                        ConnectionTestResult.Success("Connected to Ollama. Available: ${models.take(5).joinToString(", ")}")
                    } else {
                        ConnectionTestResult.Success("Connected to Ollama (${models.size} model(s) available).")
                    }
                }
            } catch (e: SocketTimeoutException) {
                ConnectionTestResult.Failure(AIError.Timeout(technicalDetails = e.message))
            } catch (e: IOException) {
                ConnectionTestResult.Failure(
                    AIError.Network(
                        userMessage = "Could not reach Ollama endpoint. Check URL and local network access.",
                        technicalDetails = e.message,
                    ),
                )
            }
        }

    suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("$rootUrl/api/tags").get().build()
        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                parseModelNames(response.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    override fun stream(request: AIRequest): Flow<AIStreamEvent> = delegate.stream(request)

    override suspend fun cancel(requestId: String) = delegate.cancel(requestId)

    private fun parseModelNames(rawJson: String): List<String> {
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return emptyList()
        val arr = root["models"] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull }
    }

    companion object {
        private fun normalizeOpenAiBase(url: String): String {
            val trimmed = url.trim().trimEnd('/')
            return if (trimmed.endsWith("/v1")) trimmed else "$trimmed/v1"
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
