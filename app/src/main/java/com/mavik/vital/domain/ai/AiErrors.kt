package com.mavik.vital.domain.ai

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class AiResult<out T> {
    data class Ok<T>(val value: T) : AiResult<T>()
    data class Err(val message: String) : AiResult<Nothing>()
}

fun mapHttpError(code: Int): String = when (code) {
    401, 403 -> "Key invalid or no access"
    404 -> "Model or URL not found — check Settings"
    429 -> "Rate limited or out of credit — try again later"
    in 500..599 -> "The provider had a problem — try again"
    else -> "Request failed ($code)"
}

fun mapException(e: Throwable): String = when (e) {
    is UnknownHostException, is ConnectException ->
        "You're offline or the server can't be reached"
    is SocketTimeoutException ->
        "The model took too long — try again"
    else -> e.message?.takeIf { it.isNotBlank() } ?: "Something went wrong — try again"
}

fun mentionsMaxTokens(body: String): Boolean =
    body.contains("max_tokens", ignoreCase = true)

fun mentionsResponseFormat(body: String): Boolean =
    body.contains("response_format", ignoreCase = true)

fun mentionsImageRejection(body: String): Boolean {
    val lower = body.lowercase()
    return listOf("image", "vision", "content type", "multimodal", "does not support").any { lower.contains(it) } &&
        (lower.contains("image") || lower.contains("vision") || lower.contains("content"))
}
