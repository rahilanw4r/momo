package io.github.rahilanw4r.momo.ai.openai

import io.github.rahilanw4r.momo.ai.api.AIError
import io.github.rahilanw4r.momo.ai.api.AIProvider
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
import io.github.rahilanw4r.momo.ai.api.ProviderCapabilities
import io.github.rahilanw4r.momo.ai.api.TokenUsage
import io.github.rahilanw4r.momo.core.model.MessageRole
import io.github.rahilanw4r.momo.core.model.ModelCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class OpenAiProvider(
    override val providerId: String,
    private val baseUrl: String,
    private val apiKey: String,
    private val client: OkHttpClient,
) : AIProvider {

    constructor(
        providerId: String,
        baseUrl: String,
        apiKey: String,
    ) : this(providerId, baseUrl, apiKey, defaultClient())

    private val json = Json { ignoreUnknownKeys = true }
    private val activeCalls = ConcurrentHashMap<String, Call>()

    override suspend fun getCapabilities(): ProviderCapabilities = ProviderCapabilities(
        providerId = providerId,
        modelCapabilities = ModelCapabilities(
            supportsStreaming = true,
            supportsToolCalling = true,
            supportsVision = true,
            supportsStructuredOutput = true,
        ),
    )

    override suspend fun testConnection(modelId: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val normalizedBase = baseUrl.trimEnd('/')
            val request = Request.Builder()
                .url("$normalizedBase/models")
                .header("Authorization", "Bearer $apiKey")
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        ConnectionTestResult.Success("Connected to OpenAI-compatible endpoint.")
                    } else {
                        ConnectionTestResult.Failure(mapHttpError(response.code, response.body?.string()))
                    }
                }
            } catch (e: SocketTimeoutException) {
                ConnectionTestResult.Failure(AIError.Timeout(technicalDetails = e.message))
            } catch (e: IOException) {
                ConnectionTestResult.Failure(AIError.Network(technicalDetails = e.message))
            }
        }

    override fun stream(request: AIRequest): Flow<AIStreamEvent> = flow {
        emit(AIStreamEvent.Started)

        if (request.modelId.isBlank()) {
            emit(
                AIStreamEvent.Failed(
                    AIError.InvalidResponse(
                        userMessage = "No model is configured.",
                        technicalDetails = "modelId was blank",
                    ),
                ),
            )
            return@flow
        }

        val validMessages = request.messages.filter { it.content.isNotBlank() }
        if (validMessages.isEmpty()) {
            emit(
                AIStreamEvent.Failed(
                    AIError.InvalidResponse(
                        userMessage = "Cannot send an empty message.",
                        technicalDetails = "messages list was empty after filtering blank entries",
                    ),
                ),
            )
            return@flow
        }

        val payload = buildRequestBody(request.copy(messages = validMessages))
        val normalizedBase = baseUrl.trimEnd('/')
        val httpRequest = Request.Builder()
            .url("$normalizedBase/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call = client.newCall(httpRequest)
        activeCalls[request.requestId] = call

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    emit(AIStreamEvent.Failed(mapHttpError(response.code, response.body?.string())))
                    return@flow
                }

                val body = response.body ?: run {
                    emit(AIStreamEvent.Failed(AIError.InvalidResponse(technicalDetails = "Empty response body")))
                    return@flow
                }

                var usage: TokenUsage? = null
                body.charStream().buffered().use { reader ->
                    while (currentCoroutineContext().isActive) {
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data.isEmpty()) continue
                        if (data == "[DONE]") break

                        val parsed = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull()
                            ?: continue
                        extractUsage(parsed)?.let { usage = it }
                        val choices = parsed["choices"] as? JsonArray ?: continue
                        val deltaText = choices.firstOrNull()
                            ?.jsonObject
                            ?.get("delta")
                            ?.jsonObject
                            ?.get("content")
                            ?.jsonPrimitive
                            ?.contentOrNull
                        if (!deltaText.isNullOrEmpty()) {
                            emit(AIStreamEvent.TextDelta(deltaText))
                        }
                    }
                }
                emit(AIStreamEvent.Completed(usage))
            }
        } catch (_: CancellationException) {
            call.cancel()
            emit(AIStreamEvent.Cancelled(request.requestId))
        } catch (e: SocketTimeoutException) {
            emit(AIStreamEvent.Failed(AIError.Timeout(technicalDetails = e.message)))
        } catch (e: IOException) {
            if (call.isCanceled()) {
                emit(AIStreamEvent.Cancelled(request.requestId))
            } else {
                emit(AIStreamEvent.Failed(AIError.Network(technicalDetails = e.message)))
            }
        } finally {
            activeCalls.remove(request.requestId)
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun cancel(requestId: String) {
        activeCalls.remove(requestId)?.cancel()
    }

    private fun buildRequestBody(request: AIRequest): String {
        val obj = buildJsonObject {
            put("model", request.modelId)
            put("stream", true)
            request.maxTokens?.let { put("max_tokens", it) }
            request.temperature?.let { put("temperature", it) }
            put("messages", buildJsonArray {
                request.systemPrompt?.takeIf { it.isNotBlank() }?.let { sys ->
                    add(buildJsonObject {
                        put("role", "system")
                        put("content", sys)
                    })
                }
                request.messages.forEach { msg ->
                    add(buildJsonObject {
                        put(
                            "role",
                            when (msg.role) {
                                MessageRole.USER -> "user"
                                MessageRole.ASSISTANT -> "assistant"
                                MessageRole.SYSTEM -> "system"
                            },
                        )
                        put("content", msg.content)
                    })
                }
            })
        }
        return obj.toString()
    }

    private fun extractUsage(parsed: JsonObject): TokenUsage? {
        val usageObj = parsed["usage"] as? JsonObject ?: return null
        return TokenUsage(
            promptTokens = usageObj["prompt_tokens"]?.jsonPrimitive?.intOrNull,
            completionTokens = usageObj["completion_tokens"]?.jsonPrimitive?.intOrNull,
            totalTokens = usageObj["total_tokens"]?.jsonPrimitive?.intOrNull,
        )
    }

    private fun mapHttpError(code: Int, rawBody: String?): AIError {
        val message = runCatching {
            rawBody?.let {
                json.parseToJsonElement(it).jsonObject["error"]
                    ?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
            }
        }.getOrNull()
        val detail = message ?: "HTTP $code"
        return when (code) {
            401, 403 -> AIError.Authentication(technicalDetails = detail)
            404 -> AIError.ModelNotFound(technicalDetails = detail)
            429 -> AIError.RateLimited(technicalDetails = detail)
            else -> AIError.ProviderFailure(statusCode = code, technicalDetails = detail)
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
