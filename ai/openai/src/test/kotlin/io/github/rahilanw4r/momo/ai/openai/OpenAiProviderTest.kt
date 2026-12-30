package io.github.rahilanw4r.momo.ai.openai

import io.github.rahilanw4r.momo.ai.api.AIError
import io.github.rahilanw4r.momo.ai.api.AIMessage
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.core.model.MessageRole
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenAiProviderTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun stream_emitsDeltasAndCompleted() = runTest {
        val sseBody = """
            data: {"choices":[{"delta":{"content":"Hi, "}}]}

            data: {"choices":[{"delta":{"content":"I'm Momo."}}]}

            data: [DONE]
        """.trimIndent()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sseBody),
        )

        val provider = OpenAiProvider(
            providerId = "openai-test",
            baseUrl = server.url("/v1").toString(),
            apiKey = "test-key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "gpt-4o-mini",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        assertTrue(events.first() is AIStreamEvent.Started)
        val deltas = events.filterIsInstance<AIStreamEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Hi, I'm Momo.", deltas)
        assertTrue(events.last() is AIStreamEvent.Completed)
    }

    @Test
    fun stream_maps401ToAuthenticationError() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"error":{"message":"Incorrect API key provided"}}"""),
        )
        val provider = OpenAiProvider(
            providerId = "openai-test",
            baseUrl = server.url("/v1").toString(),
            apiKey = "bad-key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "gpt-4o-mini",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        val failed = events.last() as AIStreamEvent.Failed
        assertTrue(failed.error is AIError.Authentication)
    }

    @Test
    fun stream_maps429ToRateLimitedError() = runTest {
        server.enqueue(MockResponse().setResponseCode(429).setBody("""{"error":{"message":"Rate limit"}}"""))
        val provider = OpenAiProvider(
            providerId = "openai-test",
            baseUrl = server.url("/v1").toString(),
            apiKey = "key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "gpt-4o-mini",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        val failed = events.last() as AIStreamEvent.Failed
        assertTrue(failed.error is AIError.RateLimited)
    }
}
