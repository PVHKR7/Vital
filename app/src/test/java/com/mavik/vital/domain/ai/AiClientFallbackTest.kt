package com.mavik.vital.domain.ai

import com.mavik.vital.data.ai.AiProviderSettings
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class AiClientFallbackTest {

    private lateinit var server: MockWebServer
    private lateinit var http: OkHttpClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        http = OkHttpClient.Builder()
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun baseUrl(): String = server.url("/v1").toString().trimEnd('/')

    @Test
    fun openAi_retriesMaxCompletionTokensThenSucceeds() = runBlocking {
        var rememberedMax = false
        server.enqueue(
            MockResponse().setResponseCode(400).setBody("""{"error":"max_tokens not supported"}"""),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"message":{"content":"{\"headline\":\"H\"}"},"finish_reason":"stop"}]}""",
            ),
        )
        val client = OpenAiCompatClient(
            settings = AiProviderSettings(baseUrl = baseUrl(), model = "m", hasKey = true),
            apiKey = "test-key",
            http = http,
            onFallbacksRemembered = { useMax, _ -> rememberedMax = useMax },
            onSupportsImages = {},
        )
        val result = client.chat(AiChatRequest("s", "u", repairOnBadJson = false))
        assertTrue(result is AiResult.Ok)
        assertTrue(rememberedMax)
        assertEquals(2, server.requestCount)
        val first = server.takeRequest().body!!.readUtf8()
        val second = server.takeRequest().body!!.readUtf8()
        assertTrue(first.contains("max_tokens"))
        assertTrue(second.contains("max_completion_tokens"))
    }

    @Test
    fun openAi_retriesWithoutResponseFormat() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(400).setBody("""{"error":"response_format unsupported"}"""),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"message":{"content":"{\"headline\":\"H\"}"},"finish_reason":"stop"}]}""",
            ),
        )
        var omitRf = false
        val client = OpenAiCompatClient(
            settings = AiProviderSettings(baseUrl = baseUrl(), model = "m", hasKey = true),
            apiKey = "k",
            http = http,
            onFallbacksRemembered = { _, omit -> omitRf = omit },
            onSupportsImages = {},
        )
        assertTrue(client.chat(AiChatRequest("s", "u", repairOnBadJson = false)) is AiResult.Ok)
        assertTrue(omitRf)
        server.takeRequest()
        val second = server.takeRequest().body!!.readUtf8()
        assertFalse(second.contains("response_format"))
    }

    @Test
    fun openAi_dropsImagesOnVisionRejection() = runBlocking {
        var supports: Boolean? = null
        server.enqueue(
            MockResponse().setResponseCode(400).setBody("""{"error":"vision / image content not supported"}"""),
        )
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"message":{"content":"{\"headline\":\"Text only\"}"},"finish_reason":"stop"}]}""",
            ),
        )
        val client = OpenAiCompatClient(
            settings = AiProviderSettings(baseUrl = baseUrl(), model = "m", hasKey = true),
            apiKey = "k",
            http = http,
            onFallbacksRemembered = { _, _ -> },
            onSupportsImages = { supports = it },
        )
        val result = client.chat(
            AiChatRequest("s", "u", imagesJpeg = listOf(byteArrayOf(1, 2, 3)), repairOnBadJson = false),
        )
        assertTrue(result is AiResult.Ok)
        assertFalse((result as AiResult.Ok).value.photosSent)
        assertEquals(false, supports)
    }

    @Test
    fun maps401() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("nope"))
        val client = OpenAiCompatClient(
            settings = AiProviderSettings(baseUrl = baseUrl(), model = "m", hasKey = true),
            apiKey = "bad",
            http = http,
            onFallbacksRemembered = { _, _ -> },
            onSupportsImages = {},
        )
        assertEquals("Key invalid or no access", (client.testText() as AiResult.Err).message)
    }
}
