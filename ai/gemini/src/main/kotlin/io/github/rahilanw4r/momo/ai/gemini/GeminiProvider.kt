package io.github.rahilanw4r.momo.ai.gemini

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
import kotlinx.serialization.json.JsonArray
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

class GeminiProvider(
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
                .header("x-goog-api-key", apiKey)
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        ConnectionTestResult.Success("Connected to Gemini API.")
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

        val modelId = request.modelId.trim().removePrefix("models/")
        if (modelId.isBlank()) {
            emit(
                AIStreamEvent.Failed(
                    AIError.InvalidResponse(
                        userMessage = "No Gemini model is configured.",
                        technicalDetails = "modelId was blank",
                    ),
                ),
            )
            return@flow
        }

        val normalizedContents = normalizeMessages(request.messages)
        if (normalizedContents.isEmpty()) {
            emit(
                AIStreamEvent.Failed(
                    AIError.InvalidResponse(
                        userMessage = "Cannot send an empty message to Gemini.",
                        technicalDetails = "No non-blank user/assistant messages remained after validation",
                    ),
                ),
            )
            return@flow
        }

        val normalizedBase = baseUrl.trimEnd('/')
        val url = "$normalizedBase/models/$modelId:streamGenerateContent?alt=sse"
        val httpRequest = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .header("Accept", "text/event-stream")
            .post(buildRequestBody(request.systemPrompt, normalizedContents).toRequestBody(JSON_MEDIA_TYPE))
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

                var emittedAnyText = false
                body.charStream().buffered().use { reader ->
                    while (currentCoroutineContext().isActive) {
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data.isEmpty()) continue

                        val parsed = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull()
                            ?: continue
                        val errorObj = parsed["error"]?.jsonObject
                        if (errorObj != null) {
                            val errMsg = errorObj["message"]?.jsonPrimitive?.contentOrNull
                            emit(AIStreamEvent.Failed(AIError.ProviderFailure(technicalDetails = errMsg)))
                            return@flow
                        }
                        val candidates = parsed["candidates"] as? JsonArray ?: continue
                        val parts = candidates.firstOrNull()
                            ?.jsonObject
                            ?.get("content")
                            ?.jsonObject
                            ?.get("parts") as? JsonArray
                            ?: continue
                        val text = parts.mapNotNull {
                            it.jsonObject["text"]?.jsonPrimitive?.contentOrNull
                        }.joinToString("")
                        if (text.isNotEmpty()) {
                            emittedAnyText = true
                            emit(AIStreamEvent.TextDelta(text))
                        }
                    }
                }
                if (!emittedAnyText) {
                    emit(
                        AIStreamEvent.Failed(
                            AIError.InvalidResponse(
                                userMessage = "Gemini returned an empty response.",
                                technicalDetails = "Stream completed with zero text parts",
                            ),
                        ),
                    )
                } else {
                    emit(AIStreamEvent.Completed())
                }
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
                val geminiRole = if (msg.role == MessageRole.ASSISTANT) "model" else "user"
                val text = msg.content.trim()
                if (merged.isNotEmpty() && merged.last().first == geminiRole) {
                    val prev = merged.removeAt(merged.lastIndex)
                    merged.add(geminiRole to "${prev.second}\n\n$text")
                } else {
                    merged.add(geminiRole to text)
                }
            }
        return merged
    }

    private fun buildRequestBody(
        systemPrompt: String?,
        contents: List<Pair<String, String>>,
    ): String {
        val obj = buildJsonObject {
            systemPrompt?.takeIf { it.isNotBlank() }?.let { sys ->
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", sys) })
                    })
                })
            }
            put("contents", buildJsonArray {
                contents.forEach { (role, text) ->
                    add(buildJsonObject {
                        put("role", role)
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", text) })
                        })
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
            400 -> if (detail.contains("API key", ignoreCase = true)) {
                AIError.Authentication(technicalDetails = detail)
            } else {
                AIError.ProviderFailure(statusCode = code, technicalDetails = detail)
            }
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
