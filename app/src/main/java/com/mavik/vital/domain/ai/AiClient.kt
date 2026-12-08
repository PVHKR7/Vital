package com.mavik.vital.domain.ai

import android.util.Log
import com.mavik.vital.data.ai.AiApiFormat
import com.mavik.vital.data.ai.AiPrefs
import com.mavik.vital.data.ai.AiProviderSettings
import com.mavik.vital.data.ai.normalizeBaseUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.util.Base64
import java.util.concurrent.TimeUnit

data class AiChatRequest(
    val systemPrompt: String,
    val userText: String,
    val imagesJpeg: List<ByteArray> = emptyList(),
    val maxTokens: Int = 8000,
    val repairOnBadJson: Boolean = true,
)

data class AiChatSuccess(
    val rawText: String,
    val parsed: AnalysisResultJson,
    val photosSent: Boolean,
)

interface AiClient {
    suspend fun chat(request: AiChatRequest): AiResult<AiChatSuccess>
    suspend fun testText(): AiResult<String>
    suspend fun testImages(greenJpeg: ByteArray): AiResult<Boolean>
}

fun createSharedOkHttpClient(debug: Boolean): OkHttpClient {
    val builder = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
    if (debug) {
        val logging = HttpLoggingInterceptor { message ->
            Log.d("Vital", message)
        }.apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
            redactHeader("x-api-key")
        }
        builder.addInterceptor(logging)
    }
    return builder.build()
}

fun createAiClient(
    format: AiApiFormat,
    settings: AiProviderSettings,
    apiKey: String,
    http: OkHttpClient,
    onFallbacksRemembered: suspend (useMaxCompletion: Boolean, omitResponseFormat: Boolean) -> Unit,
    onSupportsImages: suspend (Boolean) -> Unit,
): AiClient = when (format) {
    AiApiFormat.OPENAI_COMPATIBLE -> OpenAiCompatClient(
        settings, apiKey, http, onFallbacksRemembered, onSupportsImages,
    )
    AiApiFormat.ANTHROPIC_COMPATIBLE -> AnthropicCompatClient(
        settings, apiKey, http, onSupportsImages,
    )
}

private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

private fun b64(bytes: ByteArray): String =
    Base64.getEncoder().encodeToString(bytes)

class OpenAiCompatClient(
    private val settings: AiProviderSettings,
    private val apiKey: String,
    private val http: OkHttpClient,
    private val onFallbacksRemembered: suspend (Boolean, Boolean) -> Unit,
    private val onSupportsImages: suspend (Boolean) -> Unit,
) : AiClient {

    override suspend fun chat(request: AiChatRequest): AiResult<AiChatSuccess> =
        withContext(Dispatchers.IO) {
            try {
                var useMax = settings.useMaxCompletionTokens
                var omitRf = settings.omitResponseFormat
                var images = request.imagesJpeg
                var photosSent = images.isNotEmpty()

                suspend fun remember() {
                    onFallbacksRemembered(useMax, omitRf)
                    if (request.imagesJpeg.isNotEmpty() && images.isEmpty()) {
                        onSupportsImages(false)
                    }
                }

                suspend fun attempt(prior: String?, repair: String?): Pair<Int, String> {
                    val body = buildOpenAiRequestBody(
                        OpenAiRequestOptions(
                            model = settings.model,
                            systemPrompt = request.systemPrompt,
                            userText = request.userText,
                            imagesBase64 = images.map { b64(it) },
                            maxTokens = request.maxTokens,
                            useMaxCompletionTokens = useMax,
                            includeResponseFormat = !omitRf,
                            priorAssistant = prior,
                            repairUser = repair,
                        ),
                    )
                    return rawPost(urlChatCompletions(settings.baseUrl), body)
                }

                var (code, respBody) = attempt(null, null)
                if (code == 400 && mentionsMaxTokens(respBody) && !useMax) {
                    useMax = true
                    remember()
                    val retry = attempt(null, null)
                    code = retry.first
                    respBody = retry.second
                }
                if (code == 400 && mentionsResponseFormat(respBody) && !omitRf) {
                    omitRf = true
                    remember()
                    val retry = attempt(null, null)
                    code = retry.first
                    respBody = retry.second
                }
                if (code == 400 && images.isNotEmpty() && mentionsImageRejection(respBody)) {
                    images = emptyList()
                    photosSent = false
                    remember()
                    val retry = attempt(null, null)
                    code = retry.first
                    respBody = retry.second
                }
                if (code !in 200..299) return@withContext AiResult.Err(mapHttpError(code))

                when (val content = parseOpenAiContent(respBody)) {
                    is AiResult.Err -> content
                    is AiResult.Ok -> finishParsed(content.value, photosSent, request.repairOnBadJson) { prior, repair ->
                        val (rCode, rBody) = attempt(prior, repair)
                        if (rCode !in 200..299) AiResult.Err(mapHttpError(rCode))
                        else parseOpenAiContent(rBody)
                    }
                }
            } catch (e: Exception) {
                AiResult.Err(mapException(e))
            }
        }

    override suspend fun testText(): AiResult<String> = withContext(Dispatchers.IO) {
        try {
            val body = buildOpenAiTextTestBody(settings.model, AiPrompt.TEXT_TEST)
            val (code, resp) = rawPost(urlChatCompletions(settings.baseUrl), body)
            if (code !in 200..299) return@withContext AiResult.Err(mapHttpError(code))
            parseOpenAiContent(resp)
        } catch (e: Exception) {
            AiResult.Err(mapException(e))
        }
    }

    override suspend fun testImages(greenJpeg: ByteArray): AiResult<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val body = buildOpenAiImageTestBody(settings.model, b64(greenJpeg))
                val (code, resp) = rawPost(urlChatCompletions(settings.baseUrl), body)
                if (code !in 200..299) {
                    if (code == 400 && mentionsImageRejection(resp)) {
                        onSupportsImages(false)
                        return@withContext AiResult.Ok(false)
                    }
                    return@withContext AiResult.Err(mapHttpError(code))
                }
                when (val content = parseOpenAiContent(resp)) {
                    is AiResult.Err -> content
                    is AiResult.Ok -> {
                        val ok = content.value.contains("green", ignoreCase = true)
                        onSupportsImages(ok)
                        AiResult.Ok(ok)
                    }
                }
            } catch (e: Exception) {
                AiResult.Err(mapException(e))
            }
        }

    private fun rawPost(url: String, jsonBody: String): Pair<Int, String> {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .post(jsonBody.toRequestBody(JSON_MEDIA))
            .build()
        http.newCall(req).execute().use { resp ->
            return resp.code to resp.body?.string().orEmpty()
        }
    }
}

class AnthropicCompatClient(
    private val settings: AiProviderSettings,
    private val apiKey: String,
    private val http: OkHttpClient,
    private val onSupportsImages: suspend (Boolean) -> Unit,
) : AiClient {

    override suspend fun chat(request: AiChatRequest): AiResult<AiChatSuccess> =
        withContext(Dispatchers.IO) {
            try {
                var images = request.imagesJpeg
                var photosSent = images.isNotEmpty()

                suspend fun attempt(prior: String?, repair: String?): Pair<Int, String> {
                    val body = buildAnthropicRequestBody(
                        AnthropicRequestOptions(
                            model = settings.model,
                            systemPrompt = request.systemPrompt,
                            userText = request.userText,
                            imagesBase64 = images.map { b64(it) },
                            maxTokens = request.maxTokens,
                            priorAssistant = prior,
                            repairUser = repair,
                        ),
                    )
                    return rawPost(body)
                }

                var (code, respBody) = attempt(null, null)
                if (code == 400 && images.isNotEmpty() && mentionsImageRejection(respBody)) {
                    images = emptyList()
                    photosSent = false
                    onSupportsImages(false)
                    val retry = attempt(null, null)
                    code = retry.first
                    respBody = retry.second
                }
                if (code !in 200..299) return@withContext AiResult.Err(mapHttpError(code))

                when (val content = parseAnthropicContent(respBody)) {
                    is AiResult.Err -> content
                    is AiResult.Ok -> finishParsed(content.value, photosSent, request.repairOnBadJson) { prior, repair ->
                        val (rCode, rBody) = attempt(prior, repair)
                        if (rCode !in 200..299) AiResult.Err(mapHttpError(rCode))
                        else parseAnthropicContent(rBody)
                    }
                }
            } catch (e: Exception) {
                AiResult.Err(mapException(e))
            }
        }

    override suspend fun testText(): AiResult<String> = withContext(Dispatchers.IO) {
        try {
            val body = buildAnthropicTextTestBody(settings.model, AiPrompt.TEXT_TEST)
            val (code, resp) = rawPost(body)
            if (code !in 200..299) return@withContext AiResult.Err(mapHttpError(code))
            parseAnthropicContent(resp)
        } catch (e: Exception) {
            AiResult.Err(mapException(e))
        }
    }

    override suspend fun testImages(greenJpeg: ByteArray): AiResult<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val body = buildAnthropicImageTestBody(settings.model, b64(greenJpeg))
                val (code, resp) = rawPost(body)
                if (code !in 200..299) {
                    if (code == 400 && mentionsImageRejection(resp)) {
                        onSupportsImages(false)
                        return@withContext AiResult.Ok(false)
                    }
                    return@withContext AiResult.Err(mapHttpError(code))
                }
                when (val content = parseAnthropicContent(resp)) {
                    is AiResult.Err -> content
                    is AiResult.Ok -> {
                        val ok = content.value.contains("green", ignoreCase = true)
                        onSupportsImages(ok)
                        AiResult.Ok(ok)
                    }
                }
            } catch (e: Exception) {
                AiResult.Err(mapException(e))
            }
        }

    private fun rawPost(jsonBody: String): Pair<Int, String> {
        val req = Request.Builder()
            .url(urlAnthropicMessages(settings.baseUrl))
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(jsonBody.toRequestBody(JSON_MEDIA))
            .build()
        http.newCall(req).execute().use { resp ->
            return resp.code to resp.body?.string().orEmpty()
        }
    }
}

private suspend fun finishParsed(
    text: String,
    photosSent: Boolean,
    repair: Boolean,
    repairCall: suspend (prior: String, repairUser: String) -> AiResult<String>,
): AiResult<AiChatSuccess> {
    var working = text
    var parsed = parseAnalysisResult(working)
    if (parsed == null && repair) {
        when (val r = repairCall(working, AiPrompt.JSON_REPAIR)) {
            is AiResult.Err -> return r
            is AiResult.Ok -> {
                working = r.value
                parsed = parseAnalysisResult(working)
            }
        }
    }
    return if (parsed == null) {
        AiResult.Err("Couldn't read the reply — try again or try another model")
    } else {
        AiResult.Ok(AiChatSuccess(working, parsed, photosSent))
    }
}

fun urlChatCompletions(baseUrl: String): String {
    val base = normalizeBaseUrl(baseUrl)
    return if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
}

fun urlAnthropicMessages(baseUrl: String): String {
    val base = normalizeBaseUrl(baseUrl)
    return when {
        base.endsWith("/v1/messages") -> base
        base.endsWith("/v1") -> "$base/messages"
        else -> "$base/v1/messages"
    }
}

class AiClientFactory(
    private val aiPrefs: AiPrefs,
    private val http: OkHttpClient,
) {
    suspend fun createOrNull(): AiClient? {
        val settings = aiPrefs.current()
        if (!settings.isConfigured) return null
        val key = aiPrefs.decryptApiKey() ?: return null
        return createAiClient(
            format = settings.format,
            settings = settings,
            apiKey = key,
            http = http,
            onFallbacksRemembered = { useMax, omitRf ->
                aiPrefs.rememberOpenAiFallbacks(settings.baseUrl, settings.model, useMax, omitRf)
            },
            onSupportsImages = { aiPrefs.setSupportsImages(it) },
        )
    }
}
