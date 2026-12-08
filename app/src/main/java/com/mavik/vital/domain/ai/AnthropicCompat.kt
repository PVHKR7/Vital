package com.mavik.vital.domain.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class AnthropicMessageResponse(
    val content: List<AnthropicContentBlock> = emptyList(),
    @SerialName("stop_reason") val stopReason: String? = null,
)

@Serializable
data class AnthropicContentBlock(
    val type: String = "text",
    val text: String? = null,
)

data class AnthropicRequestOptions(
    val model: String,
    val systemPrompt: String,
    val userText: String,
    val imagesBase64: List<String> = emptyList(),
    val maxTokens: Int = 8000,
    val priorAssistant: String? = null,
    val repairUser: String? = null,
)

fun buildAnthropicRequestBody(opts: AnthropicRequestOptions): String {
    val userContent = buildJsonArray {
        opts.imagesBase64.forEach { b64 ->
            add(buildJsonObject {
                put("type", "image")
                put(
                    "source",
                    buildJsonObject {
                        put("type", "base64")
                        put("media_type", "image/jpeg")
                        put("data", b64)
                    },
                )
            })
        }
        add(buildJsonObject {
            put("type", "text")
            put("text", opts.userText)
        })
    }

    val messages = buildJsonArray {
        add(buildJsonObject {
            put("role", "user")
            put("content", userContent)
        })
        if (opts.priorAssistant != null && opts.repairUser != null) {
            add(buildJsonObject {
                put("role", "assistant")
                put("content", opts.priorAssistant)
            })
            add(buildJsonObject {
                put("role", "user")
                put(
                    "content",
                    buildJsonArray {
                        add(buildJsonObject {
                            put("type", "text")
                            put("text", opts.repairUser)
                        })
                    },
                )
            })
        }
    }

    val root = buildJsonObject {
        put("model", opts.model)
        put("max_tokens", opts.maxTokens)
        put("system", opts.systemPrompt)
        put("messages", messages)
    }
    return root.toString()
}

fun parseAnthropicContent(body: String): AiResult<String> {
    val parsed = try {
        analysisJson.decodeFromString(AnthropicMessageResponse.serializer(), body)
    } catch (_: Exception) {
        return AiResult.Err("Couldn't read the reply — try again or try another model")
    }
    when (parsed.stopReason) {
        "refusal" -> return AiResult.Err("The model declined")
        "max_tokens" -> return AiResult.Err("Reply was cut off")
    }
    val text = parsed.content
        .filter { it.type == "text" }
        .mapNotNull { it.text }
        .joinToString("")
        .trim()
    if (text.isEmpty()) {
        return AiResult.Err("Couldn't read the reply — try again or try another model")
    }
    return AiResult.Ok(text)
}

fun buildAnthropicTextTestBody(model: String, prompt: String, maxTokens: Int = 16): String =
    buildAnthropicRequestBody(
        AnthropicRequestOptions(
            model = model,
            systemPrompt = "You are a test harness.",
            userText = prompt,
            maxTokens = maxTokens,
        ),
    )

fun buildAnthropicImageTestBody(model: String, imageBase64: String): String =
    buildAnthropicRequestBody(
        AnthropicRequestOptions(
            model = model,
            systemPrompt = "You are a test harness.",
            userText = AiPrompt.IMAGE_TEST,
            imagesBase64 = listOf(imageBase64),
            maxTokens = 16,
        ),
    )
