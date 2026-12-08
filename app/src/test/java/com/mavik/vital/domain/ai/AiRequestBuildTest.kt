package com.mavik.vital.domain.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRequestBuildTest {

    @Test
    fun openAi_textOnly_hasJsonFormatAndNoImages() {
        val body = buildOpenAiRequestBody(
            OpenAiRequestOptions(
                model = "gpt-test",
                systemPrompt = "sys",
                userText = "hello",
            ),
        )
        assertTrue(body.contains("\"model\":\"gpt-test\""))
        assertTrue(body.contains("max_tokens"))
        assertTrue(body.contains("response_format"))
        assertTrue(body.contains("json_object"))
        assertFalse(body.contains("image_url"))
        assertTrue(body.contains("hello"))
    }

    @Test
    fun openAi_withImages_andMaxCompletionTokens() {
        val body = buildOpenAiRequestBody(
            OpenAiRequestOptions(
                model = "m",
                systemPrompt = "s",
                userText = "u",
                imagesBase64 = listOf("abc123"),
                useMaxCompletionTokens = true,
                includeResponseFormat = false,
            ),
        )
        assertTrue(body.contains("max_completion_tokens"))
        assertFalse(body.contains("\"max_tokens\""))
        assertFalse(body.contains("response_format"))
        assertTrue(body.contains("image_url"))
        assertTrue(body.contains("data:image/jpeg;base64,abc123"))
    }

    @Test
    fun anthropic_textOnly_systemAndMessages() {
        val body = buildAnthropicRequestBody(
            AnthropicRequestOptions(
                model = "claude-test",
                systemPrompt = "sys",
                userText = "hello",
            ),
        )
        assertTrue(body.contains("\"model\":\"claude-test\""))
        assertTrue(body.contains("\"system\":\"sys\""))
        assertTrue(body.contains("\"max_tokens\":8000"))
        assertTrue(body.contains("hello"))
        assertFalse(body.contains("\"type\":\"image\""))
    }

    @Test
    fun anthropic_withImages_imageBlocksBeforeText() {
        val body = buildAnthropicRequestBody(
            AnthropicRequestOptions(
                model = "m",
                systemPrompt = "s",
                userText = "describe",
                imagesBase64 = listOf("xyz"),
            ),
        )
        assertTrue(body.contains("\"type\":\"image\""))
        assertTrue(body.contains("\"media_type\":\"image/jpeg\""))
        assertTrue(body.contains("\"data\":\"xyz\""))
        val imageIdx = body.indexOf("\"type\":\"image\"")
        val textIdx = body.lastIndexOf("\"type\":\"text\"")
        assertTrue(imageIdx < textIdx)
    }

    @Test
    fun urls_normalize() {
        assertTrue(urlChatCompletions("https://api.openai.com/v1").endsWith("/chat/completions"))
        assertTrue(urlAnthropicMessages("https://api.anthropic.com").endsWith("/v1/messages"))
        assertTrue(urlAnthropicMessages("https://api.anthropic.com/v1").endsWith("/messages"))
    }
}
