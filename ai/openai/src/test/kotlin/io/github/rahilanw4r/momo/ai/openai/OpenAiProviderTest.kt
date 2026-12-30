package io.github.rahilanw4r.momo.ai.openai

import io.github.rahilanw4r.momo.ai.api.AIError
import io.github.rahilanw4r.momo.ai.api.AIMessage
import io.github.rahilanw4r.momo.ai.api.AIRequest
import io.github.rahilanw4r.momo.ai.api.AIStreamEvent
import io.github.rahilanw4r.momo.ai.api.ConnectionTestResult
import io.github.rahilanw4r.momo.core.model.MessageRole
import kotlinx.coroutines.flow.take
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
    fun stream_emitsDeltasAndCompleted_andSendsSystemPrompt() = runTest {
        val sseBody = """
            data: {"choices":[{"delta":{"content":"Hi, "}}]}

            data: not-valid-json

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
                systemPrompt = "You are Momo.",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        assertTrue(events.first() is AIStreamEvent.Started)
        val deltas = events.filterIsInstance<AIStreamEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Hi, I'm Momo.", deltas)
        assertTrue(events.last() is AIStreamEvent.Completed)

        val recorded = server.takeRequest()
        assertEquals("/v1/chat/completions", recorded.path)
        assertEquals("Bearer test-key", recorded.getHeader("Authorization"))
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"role\":\"system\""))
        assertTrue(body.contains("You are Momo."))
    }

    @Test
    fun stream_stopsEarlyWhenCollectorCancels() = runTest {
        val sseBody = """
            data: {"choices":[{"delta":{"content":"One "}}]}

            data: {"choices":[{"delta":{"content":"Two "}}]}

            data: {"choices":[{"delta":{"content":"Three"}}]}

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
        val firstTwo = provider.stream(
            AIRequest(
                modelId = "gpt-4o-mini",
                messages = listOf(AIMessage(MessageRole.USER, "Count")),
            ),
        ).take(2).toList()

        assertEquals(2, firstTwo.size)
        assertTrue(firstTwo[0] is AIStreamEvent.Started)
        assertEquals("One ", (firstTwo[1] as AIStreamEvent.TextDelta).text)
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
    fun stream_maps404ToModelNotFoundError() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setBody("""{"error":{"message":"Model not found"}}"""),
        )
        val provider = OpenAiProvider(
            providerId = "openai-test",
            baseUrl = server.url("/v1").toString(),
            apiKey = "key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "missing-model",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        val failed = events.last() as AIStreamEvent.Failed
        assertTrue(failed.error is AIError.ModelNotFound)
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

    @Test
    fun testConnection_reportsSuccessAndFailure() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":[]}"""))
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":{"message":"Unauthorized"}}"""))

        val provider = OpenAiProvider(
            providerId = "openai-test",
            baseUrl = server.url("/v1").toString(),
            apiKey = "test-key",
        )

        val ok = provider.testConnection("gpt-4o-mini")
        assertTrue(ok is ConnectionTestResult.Success)
        val fail = provider.testConnection("gpt-4o-mini")
        assertTrue(fail is ConnectionTestResult.Failure && fail.error is AIError.Authentication)
    }

    @Test
    fun stream_rejectsEmptyMessagesAndBlankModelWithoutHttpCall() = runTest {
        val provider = OpenAiProvider("openai-test", server.url("/v1").toString(), "key")
        val emptyMsgEvents = provider.stream(
            AIRequest(modelId = "gpt-4o-mini", messages = listOf(AIMessage(MessageRole.USER, "   "))),
        ).toList()
        val blankModelEvents = provider.stream(
            AIRequest(modelId = "", messages = listOf(AIMessage(MessageRole.USER, "Hello"))),
        ).toList()

        assertTrue((emptyMsgEvents.last() as AIStreamEvent.Failed).error is AIError.InvalidResponse)
        assertTrue((blankModelEvents.last() as AIStreamEvent.Failed).error is AIError.InvalidResponse)
        assertEquals(0, server.requestCount)
    }
}
