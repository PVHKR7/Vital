package com.mavik.vital.domain.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class OpenAiChatResponse(
    val choices: List<OpenAiChoice> = emptyList(),
)

@Serializable
data class OpenAiChoice(
    val message: OpenAiMessage = OpenAiMessage(),
    @SerialName("finish_reason") val finishReason: String? = null,
)

@Serializable
data class OpenAiMessage(
    val role: String = "assistant",
    val content: String? = null,
    val refusal: String? = null,
)

data class OpenAiRequestOptions(
    val model: String,
    val systemPrompt: String,
    val userText: String,
    val imagesBase64: List<String> = emptyList(),
    val maxTokens: Int = 8000,
    val useMaxCompletionTokens: Boolean = false,
    val includeResponseFormat: Boolean = true,
    /** Prior turns for JSON repair. */
    val priorAssistant: String? = null,
    val repairUser: String? = null,
)

fun buildOpenAiRequestBody(opts: OpenAiRequestOptions): String {
    val userContent = buildJsonArray {
        add(buildJsonObject {
            put("type", "text")
            put("text", opts.userText)
        })
        opts.imagesBase64.forEach { b64 ->
            add(buildJsonObject {
                put("type", "image_url")
                put(
                    "image_url",
                    buildJsonObject {
                        put("url", "data:image/jpeg;base64,$b64")
                    },
                )
            })
        }
    }

    val messages = buildJsonArray {
        add(buildJsonObject {
            put("role", "system")
            put("content", opts.systemPrompt)
        })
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
                put("content", opts.repairUser)
            })
        }
    }

    val root = buildJsonObject {
        put("model", opts.model)
        if (opts.useMaxCompletionTokens) {
            put("max_completion_tokens", opts.maxTokens)
        } else {
            put("max_tokens", opts.maxTokens)
        }
        if (opts.includeResponseFormat) {
            put(
                "response_format",
                buildJsonObject { put("type", "json_object") },
            )
        }
        put("messages", messages)
    }
    return root.toString()
}

fun parseOpenAiContent(body: String): AiResult<String> {
    val parsed = try {
        analysisJson.decodeFromString(OpenAiChatResponse.serializer(), body)
    } catch (_: Exception) {
        return AiResult.Err("Couldn't read the reply — try again or try another model")
    }
    val choice = parsed.choices.firstOrNull()
        ?: return AiResult.Err("Couldn't read the reply — try again or try another model")
    when (choice.finishReason) {
        "length" -> return AiResult.Err("Reply was cut off")
        "content_filter" -> return AiResult.Err("The model declined")
    }
    if (!choice.message.refusal.isNullOrBlank()) {
        return AiResult.Err("The model declined")
    }
    val content = choice.message.content?.trim().orEmpty()
    if (content.isEmpty()) {
        return AiResult.Err("Couldn't read the reply — try again or try another model")
    }
    return AiResult.Ok(content)
}

/** Tiny text-only request for Settings → Test. */
fun buildOpenAiTextTestBody(model: String, prompt: String, maxTokens: Int = 16): String =
    buildOpenAiRequestBody(
        OpenAiRequestOptions(
            model = model,
            systemPrompt = "You are a test harness.",
            userText = prompt,
            maxTokens = maxTokens,
            includeResponseFormat = false,
        ),
    )

fun buildOpenAiImageTestBody(model: String, imageBase64: String): String =
    buildOpenAiRequestBody(
        OpenAiRequestOptions(
            model = model,
            systemPrompt = "You are a test harness.",
            userText = AiPrompt.IMAGE_TEST,
            imagesBase64 = listOf(imageBase64),
            maxTokens = 16,
            includeResponseFormat = false,
        ),
    )
