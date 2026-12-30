package io.github.rahilanw4r.momo.ai.anthropic

import io.github.rahilanw4r.momo.ai.api.AIError
import io.github.rahilanw4r.momo.ai.api.AIMessage
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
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

class AnthropicProviderTest {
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
    fun stream_emitsDeltasAndSendsRequiredHeaders() = runTest {
        val sse = """
            event: message_start
            data: {"type":"message_start"}

            event: content_block_delta
            data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Hello from "}}

            event: content_block_delta
            data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Claude."}}

            event: message_stop
            data: {"type":"message_stop"}
        """.trimIndent()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sse),
        )

        val provider = AnthropicProvider(
            providerId = "anthropic-test",
            baseUrl = server.url("/v1").toString(),
            apiKey = "sk-ant-test",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "claude-3-5-sonnet-latest",
                systemPrompt = "You are Momo.",
                messages = listOf(AIMessage(MessageRole.USER, "Hi")),
            ),
        ).toList()

        assertTrue(events.first() is AIStreamEvent.Started)
        val text = events.filterIsInstance<AIStreamEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Hello from Claude.", text)
        assertTrue(events.last() is AIStreamEvent.Completed)

        val recorded = server.takeRequest()
        assertEquals("/v1/messages", recorded.path)
        assertEquals("Bearer sk-ant-test", recorded.getHeader("Authorization"))
        assertEquals(AnthropicProvider.ANTHROPIC_VERSION, recorded.getHeader("anthropic-version"))
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("You are Momo."))
        assertTrue(!body.contains("\"temperature\""))
    }

    @Test
    fun stream_maps401And429Errors() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":{"message":"invalid x-api-key"}}"""))
        server.enqueue(MockResponse().setResponseCode(429).setBody("""{"error":{"message":"Rate limit"}}"""))
        val provider = AnthropicProvider("id", server.url("/v1").toString(), "bad")
        val req = AIRequest(modelId = "claude", messages = listOf(AIMessage(MessageRole.USER, "Hi")))
        assertTrue((provider.stream(req).toList().last() as AIStreamEvent.Failed).error is AIError.Authentication)
        assertTrue((provider.stream(req).toList().last() as AIStreamEvent.Failed).error is AIError.RateLimited)
    }

    @Test
    fun testConnection_reportsSuccessAndFailure() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":[]}"""))
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"message":"Forbidden"}}"""))
        val provider = AnthropicProvider("id", server.url("/v1").toString(), "key")
        assertTrue(provider.testConnection("claude") is ConnectionTestResult.Success)
        assertTrue(provider.testConnection("claude") is ConnectionTestResult.Failure)
    }

    @Test
    fun stream_rejectsEmptyMessagesAndStripsLeadingAssistant() = runTest {
        val provider = AnthropicProvider("id", server.url("/v1").toString(), "key")
        val empty = provider.stream(
            AIRequest(modelId = "claude", messages = listOf(AIMessage(MessageRole.ASSISTANT, "Hi"))),
        ).toList()
        assertTrue((empty.last() as AIStreamEvent.Failed).error is AIError.InvalidResponse)
        assertEquals(0, server.requestCount)
    }
}
