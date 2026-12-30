package io.github.rahilanw4r.momo.ai.openrouter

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

class OpenRouterProviderTest {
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
    fun stream_sendsOpenRouterHeadersAndStreamsDeltas() = runTest {
        val sse = """
            data: {"choices":[{"delta":{"content":"Via "}}]}

            data: {"choices":[{"delta":{"content":"OpenRouter."}}]}

            data: [DONE]
        """.trimIndent()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sse),
        )

        val provider = OpenRouterProvider(
            providerId = "or-test",
            baseUrl = server.url("/api/v1").toString(),
            apiKey = "or-key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "openai/gpt-4o-mini",
                messages = listOf(AIMessage(MessageRole.USER, "Hi")),
            ),
        ).toList()

        val text = events.filterIsInstance<AIStreamEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Via OpenRouter.", text)
        assertTrue(events.last() is AIStreamEvent.Completed)

        val req = server.takeRequest()
        assertEquals("Bearer or-key", req.getHeader("Authorization"))
        assertEquals("Momo", req.getHeader("X-Title"))
        assertEquals("https://github.com/rahilanw4r/Momo", req.getHeader("HTTP-Referer"))
    }
}
