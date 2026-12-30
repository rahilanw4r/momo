package io.github.rahilanw4r.momo.ai.openrouter

import io.github.rahilanw4r.momo.ai.api.AIProvider
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
import io.github.rahilanw4r.momo.ai.api.ProviderCapabilities
import io.github.rahilanw4r.momo.ai.openai.OpenAiProvider
import kotlinx.coroutines.flow.Flow
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * OpenRouter adapter reusing OpenAI-compatible SSE streaming with OpenRouter identification headers.
 */
class OpenRouterProvider(
    override val providerId: String,
    baseUrl: String,
    apiKey: String,
    client: OkHttpClient,
) : AIProvider {

    constructor(
        providerId: String,
        baseUrl: String,
        apiKey: String,
    ) : this(providerId, baseUrl, apiKey, defaultClient())

    private val delegate = OpenAiProvider(
        providerId = providerId,
        baseUrl = baseUrl,
        apiKey = apiKey,
        client = client.newBuilder()
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("HTTP-Referer", "https://github.com/rahilanw4r/Momo")
                    .header("X-Title", "Momo")
                    .build()
                chain.proceed(req)
            }
            .build(),
    )

    override suspend fun getCapabilities(): ProviderCapabilities = delegate.getCapabilities()

    override suspend fun testConnection(modelId: String): ConnectionTestResult =
        delegate.testConnection(modelId)

    override fun stream(request: AIRequest): Flow<AIStreamEvent> = delegate.stream(request)

    override suspend fun cancel(requestId: String) = delegate.cancel(requestId)

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
