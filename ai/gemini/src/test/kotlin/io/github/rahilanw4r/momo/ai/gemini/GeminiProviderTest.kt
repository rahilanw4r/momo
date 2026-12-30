package io.github.rahilanw4r.momo.ai.gemini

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
    fun stream_emitsDeltasAndMapsAssistantRoleToModel() = runTest {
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
                modelId = "models/gemini-2.0-flash",
                systemPrompt = "Be concise.",
                messages = listOf(
                    AIMessage(MessageRole.USER, "Hi"),
                    AIMessage(MessageRole.USER, "Are you there?"),
                    AIMessage(MessageRole.ASSISTANT, "Hello!"),
                    AIMessage(MessageRole.USER, "Who are you?"),
                ),
            ),
        ).toList()

        assertTrue(events.first() is AIStreamEvent.Started)
        val deltas = events.filterIsInstance<AIStreamEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Hello from Gemini.", deltas)
        assertTrue(events.last() is AIStreamEvent.Completed)

        val recorded = server.takeRequest()
        assertEquals("/v1beta/models/gemini-2.0-flash:streamGenerateContent?alt=sse", recorded.path)
        assertEquals("test-key", recorded.getHeader("x-goog-api-key"))
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"role\":\"model\""))
        assertTrue(body.contains("Hi\\n\\nAre you there?"))
        assertTrue(body.contains("Be concise."))
    }

    @Test
    fun stream_rejectsEmptyMessagesWithoutSendingHttpRequest() = runTest {
        val provider = GeminiProvider(
            providerId = "gemini-test",
            baseUrl = server.url("/v1beta").toString(),
            apiKey = "test-key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "gemini-2.0-flash",
                messages = listOf(AIMessage(MessageRole.USER, "   ")),
            ),
        ).toList()

        val failed = events.last() as AIStreamEvent.Failed
        assertTrue(failed.error is AIError.InvalidResponse)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun stream_rejectsBlankModelIdWithoutSendingHttpRequest() = runTest {
        val provider = GeminiProvider(
            providerId = "gemini-test",
            baseUrl = server.url("/v1beta").toString(),
            apiKey = "test-key",
        )
        val events = provider.stream(
            AIRequest(
                modelId = "  ",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        assertTrue((events.last() as AIStreamEvent.Failed).error is AIError.InvalidResponse)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun stream_surfacesInlineSseErrorAndRejectsEmptyStream() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody("""data: {"error":{"message":"Safety block"}}"""),
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody("data: {}\n\n"),
        )
        val provider = GeminiProvider("gemini-test", server.url("/v1beta").toString(), "key")
        val req = AIRequest(modelId = "gemini-2.0-flash", messages = listOf(AIMessage(MessageRole.USER, "Hi")))

        val inlineFail = provider.stream(req).toList().last() as AIStreamEvent.Failed
        assertTrue(inlineFail.error is AIError.ProviderFailure)
        assertTrue(inlineFail.error.technicalDetails?.contains("Safety block") == true)

        val emptyFail = provider.stream(req).toList().last() as AIStreamEvent.Failed
        assertTrue(emptyFail.error is AIError.InvalidResponse)
    }

    @Test
    fun stream_maps400ApiKeyErrorToAuthentication() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setBody("""{"error":{"message":"API key not valid. Please pass a valid API key."}}"""),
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

    @Test
    fun stream_maps404And429Errors() = runTest {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":{"message":"Model missing"}}"""))
        server.enqueue(MockResponse().setResponseCode(429).setBody("""{"error":{"message":"Quota exceeded"}}"""))
        val provider = GeminiProvider(
            providerId = "gemini-test",
            baseUrl = server.url("/v1beta").toString(),
            apiKey = "key",
        )
        val req = AIRequest(modelId = "gemini-2.0-flash", messages = listOf(AIMessage(MessageRole.USER, "Hi")))
        assertTrue((provider.stream(req).toList().last() as AIStreamEvent.Failed).error is AIError.ModelNotFound)
        assertTrue((provider.stream(req).toList().last() as AIStreamEvent.Failed).error is AIError.RateLimited)
    }

    @Test
    fun testConnection_reportsSuccessAndFailure() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"models":[]}"""))
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"message":"Forbidden"}}"""))

        val provider = GeminiProvider(
            providerId = "gemini-test",
            baseUrl = server.url("/v1beta").toString(),
            apiKey = "test-key",
        )

        assertTrue(provider.testConnection("gemini-2.0-flash") is ConnectionTestResult.Success)
        val fail = provider.testConnection("gemini-2.0-flash")
        assertTrue(fail is ConnectionTestResult.Failure && fail.error is AIError.Authentication)
    }
}
