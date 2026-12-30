package io.github.rahilanw4r.momo.ai.gemini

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

class GeminiProviderTest {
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
            data: {"candidates":[{"content":{"parts":[{"text":"Hello from "}]}}]}

            data: {"candidates":[{"content":{"parts":[{"text":"Gemini."}]}}]}
        """.trimIndent()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sseBody),
        )

        val provider = GeminiProvider(
            providerId = "gemini-test",
            baseUrl = server.url("/v1beta").toString(),
            apiKey = "test-key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "gemini-2.0-flash",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        assertTrue(events.first() is AIStreamEvent.Started)
        val deltas = events.filterIsInstance<AIStreamEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Hello from Gemini.", deltas)
        assertTrue(events.last() is AIStreamEvent.Completed)
    }

    @Test
    fun stream_maps403ToAuthenticationError() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(403)
                .setBody("""{"error":{"message":"API key invalid"}}"""),
        )
        val provider = GeminiProvider(
            providerId = "gemini-test",
            baseUrl = server.url("/v1beta").toString(),
            apiKey = "bad-key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "gemini-2.0-flash",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        val failed = events.last() as AIStreamEvent.Failed
        assertTrue(failed.error is AIError.Authentication)
    }
}
