package io.github.rahilanw4r.momo.ai.anthropic

import io.github.rahilanw4r.momo.ai.api.AIError
import io.github.rahilanw4r.momo.ai.api.AIProvider
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
import io.github.rahilanw4r.momo.ai.api.ProviderCapabilities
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
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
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

class AnthropicProvider(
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
            supportsStructuredOutput = false,
        ),
    )

    override suspend fun testConnection(modelId: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val normalizedBase = baseUrl.trimEnd('/')
            val request = Request.Builder()
                .url("$normalizedBase/models")
                .header("Authorization", "Bearer $apiKey")
                .header("anthropic-version", ANTHROPIC_VERSION)
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        ConnectionTestResult.Success("Connected to Anthropic API.")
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
                        userMessage = "No Anthropic model is configured.",
                        technicalDetails = "modelId was blank",
                    ),
                ),
            )
            return@flow
        }

        val normalizedMessages = normalizeMessages(request.messages)
        if (normalizedMessages.isEmpty()) {
            emit(
                AIStreamEvent.Failed(
                    AIError.InvalidResponse(
                        userMessage = "Cannot send an empty message to Anthropic.",
                        technicalDetails = "messages list was empty after filtering blank entries",
                    ),
                ),
            )
            return@flow
        }

        val normalizedBase = baseUrl.trimEnd('/')
        val httpRequest = Request.Builder()
            .url("$normalizedBase/messages")
            .header("Authorization", "Bearer $apiKey")
            .header("anthropic-version", ANTHROPIC_VERSION)
            .header("Accept", "text/event-stream")
            .post(buildRequestBody(request, normalizedMessages).toRequestBody(JSON_MEDIA_TYPE))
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

                body.charStream().buffered().use { reader ->
                    while (currentCoroutineContext().isActive) {
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data.isEmpty()) continue

                        val parsed = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull()
                            ?: continue
                        val eventType = parsed["type"]?.jsonPrimitive?.contentOrNull
                        if (eventType == "content_block_delta") {
                            val text = parsed["delta"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                            if (!text.isNullOrEmpty()) {
                                emit(AIStreamEvent.TextDelta(text))
                            }
                        } else if (eventType == "message_stop") {
                            break
                        }
                    }
                }
                emit(AIStreamEvent.Completed())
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

    private fun normalizeMessages(messages: List<io.github.rahilanw4r.momo.ai.api.AIMessage>): List<Pair<String, String>> {
        val merged = mutableListOf<Pair<String, String>>()
        messages
            .filter { it.role != MessageRole.SYSTEM && it.content.isNotBlank() }
            .forEach { msg ->
                val role = if (msg.role == MessageRole.ASSISTANT) "assistant" else "user"
                val text = msg.content.trim()
                if (merged.isEmpty() && role == "assistant") return@forEach
                if (merged.isNotEmpty() && merged.last().first == role) {
                    val prev = merged.removeAt(merged.lastIndex)
                    merged.add(role to "${prev.second}\n\n$text")
                } else {
                    merged.add(role to text)
                }
            }
        return merged
    }

    private fun buildRequestBody(
        request: AIRequest,
        messages: List<Pair<String, String>>,
    ): String {
        val obj = buildJsonObject {
            put("model", request.modelId)
            put("max_tokens", request.maxTokens ?: DEFAULT_MAX_TOKENS)
            put("stream", true)
            // temperature/top_p/top_k return HTTP 400 on anthropic-version 2026-10-21.
            request.systemPrompt?.takeIf { it.isNotBlank() }?.let { put("system", it) }
            put("messages", buildJsonArray {
                messages.forEach { (role, content) ->
                    add(buildJsonObject {
                        put("role", role)
                        put("content", content)
                    })
                }
            })
        }
        return obj.toString()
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
        const val ANTHROPIC_VERSION = "2026-10-21"
        private const val DEFAULT_MAX_TOKENS = 2048
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
