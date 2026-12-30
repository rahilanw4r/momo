package io.github.rahilanw4r.momo.ai.ollama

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

class OllamaProviderTest {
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
    fun testConnection_andListModels_parseOllamaTags() = runTest {
        val tagsJson = """{"models":[{"name":"llama3.2:latest"},{"name":"qwen2.5:7b"}]}"""
        server.enqueue(MockResponse().setResponseCode(200).setBody(tagsJson))
        server.enqueue(MockResponse().setResponseCode(200).setBody(tagsJson))

        val provider = OllamaProvider(
            providerId = "ollama-local",
            baseUrl = server.url("").toString(),
        )
        val result = provider.testConnection("llama3.2")
        assertTrue(result is ConnectionTestResult.Success)
        assertEquals(listOf("llama3.2:latest", "qwen2.5:7b"), provider.listModels())
    }

    @Test
    fun stream_worksWithoutApiKey() = runTest {
        val sse = """
            data: {"choices":[{"delta":{"content":"Local "}}]}

            data: {"choices":[{"delta":{"content":"reply."}}]}

            data: [DONE]
        """.trimIndent()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sse),
        )
        val provider = OllamaProvider(
            providerId = "ollama-local",
            baseUrl = server.url("/v1").toString(),
        )
        val events = provider.stream(
            AIRequest(
                modelId = "llama3.2",
                messages = listOf(AIMessage(MessageRole.USER, "Hello")),
            ),
        ).toList()

        val text = events.filterIsInstance<AIStreamEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Local reply.", text)
        assertTrue(events.last() is AIStreamEvent.Completed)
    }
}
