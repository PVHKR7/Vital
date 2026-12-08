package com.mavik.vital.data.ai

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.aiStore by preferencesDataStore(name = "ai_provider")

enum class AiApiFormat(val id: String, val label: String) {
    OPENAI_COMPATIBLE("openai_compatible", "OpenAI-compatible"),
    ANTHROPIC_COMPATIBLE("anthropic_compatible", "Anthropic-compatible"),
    ;

    companion object {
        fun fromId(id: String?): AiApiFormat =
            entries.firstOrNull { it.id == id } ?: OPENAI_COMPATIBLE
    }
}

data class AiProviderSettings(
    val format: AiApiFormat = AiApiFormat.OPENAI_COMPATIBLE,
    val baseUrl: String = "",
    val model: String = "",
    val hasKey: Boolean = false,
    val keyMasked: String = "",
    val supportsImages: Boolean? = null,
    /** Remembered OpenAI fallbacks for this base URL + model. */
    val useMaxCompletionTokens: Boolean = false,
    val omitResponseFormat: Boolean = false,
    val fallbackKey: String = "",
    val trustedHosts: Set<String> = emptySet(),
    val includePhotosPreference: Boolean = false,
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && model.isNotBlank() && hasKey

    val host: String?
        get() = runCatching {
            java.net.URI(normalizeBaseUrl(baseUrl)).host
        }.getOrNull()?.takeIf { it.isNotBlank() }
}

object AiUrlPresets {
    const val OPENAI = "https://api.openai.com/v1"
    const val ANTHROPIC = "https://api.anthropic.com"
    const val OPENROUTER = "https://openrouter.ai/api/v1"
    /** NVIDIA NIM / build.nvidia.com OpenAI-compatible endpoint. */
    const val NVIDIA = "https://integrate.api.nvidia.com/v1"
}

fun normalizeBaseUrl(raw: String): String {
    var u = raw.trim().trimEnd('/')
    return u
}

fun isHttpsUrl(url: String): Boolean =
    runCatching { java.net.URI(normalizeBaseUrl(url)).scheme.equals("https", ignoreCase = true) }
        .getOrDefault(false)

fun maskApiKey(key: String): String {
    val t = key.trim()
    if (t.length < 8) return "••••"
    return "${t.take(3)}…${t.takeLast(4)}"
}

fun fallbackMemoryKey(baseUrl: String, model: String): String =
    "${normalizeBaseUrl(baseUrl)}|$model"

class AiPrefs(
    context: Context,
    private val cipher: ApiKeyCipher = ApiKeyCipher(),
) {
    private val store = context.applicationContext.aiStore

    val settings: Flow<AiProviderSettings> = store.data.map { prefs ->
        val cipherText = prefs[KEY_CIPHER]
        val iv = prefs[KEY_IV]
        val hasKey = !cipherText.isNullOrBlank() && !iv.isNullOrBlank()
        val masked = prefs[KEY_MASK].orEmpty()
        val baseUrl = prefs[BASE_URL].orEmpty()
        val model = prefs[MODEL].orEmpty()
        val fbKey = prefs[FALLBACK_KEY].orEmpty()
        val currentFb = fallbackMemoryKey(baseUrl, model)
        AiProviderSettings(
            format = AiApiFormat.fromId(prefs[FORMAT]),
            baseUrl = baseUrl,
            model = model,
            hasKey = hasKey,
            keyMasked = if (hasKey) masked.ifBlank { "••••" } else "",
            supportsImages = prefs[SUPPORTS_IMAGES],
            useMaxCompletionTokens = fbKey == currentFb && prefs[USE_MAX_COMPLETION] == true,
            omitResponseFormat = fbKey == currentFb && prefs[OMIT_RESPONSE_FORMAT] == true,
            fallbackKey = fbKey,
            trustedHosts = prefs[TRUSTED_HOSTS].orEmpty(),
            includePhotosPreference = prefs[INCLUDE_PHOTOS] == true,
        )
    }

    suspend fun current(): AiProviderSettings = settings.first()

    /** Decrypts the key. Caller must not log or persist the return value. */
    suspend fun decryptApiKey(): String? {
        val prefs = store.data.first()
        val c = prefs[KEY_CIPHER] ?: return null
        val iv = prefs[KEY_IV] ?: return null
        return try {
            cipher.decrypt(ApiKeyCipher.EncryptedBlob(c, iv))
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveProvider(
        format: AiApiFormat,
        baseUrl: String,
        model: String,
        apiKeyPlain: String?,
    ) {
        val normalized = normalizeBaseUrl(baseUrl)
        require(isHttpsUrl(normalized)) { "HTTPS only" }
        store.edit { prefs ->
            prefs[FORMAT] = format.id
            prefs[BASE_URL] = normalized
            prefs[MODEL] = model.trim()
            if (!apiKeyPlain.isNullOrBlank()) {
                val blob = cipher.encrypt(apiKeyPlain.trim())
                prefs[KEY_CIPHER] = blob.ciphertextB64
                prefs[KEY_IV] = blob.ivB64
                prefs[KEY_MASK] = maskApiKey(apiKeyPlain.trim())
            }
        }
    }

    suspend fun clearKey() {
        store.edit { prefs ->
            prefs.remove(KEY_CIPHER)
            prefs.remove(KEY_IV)
            prefs.remove(KEY_MASK)
        }
    }

    suspend fun clearAll() {
        store.edit { it.clear() }
    }

    suspend fun setSupportsImages(value: Boolean) {
        store.edit { it[SUPPORTS_IMAGES] = value }
    }

    suspend fun rememberOpenAiFallbacks(
        baseUrl: String,
        model: String,
        useMaxCompletionTokens: Boolean,
        omitResponseFormat: Boolean,
    ) {
        store.edit {
            it[FALLBACK_KEY] = fallbackMemoryKey(baseUrl, model)
            it[USE_MAX_COMPLETION] = useMaxCompletionTokens
            it[OMIT_RESPONSE_FORMAT] = omitResponseFormat
        }
    }

    suspend fun trustHost(host: String) {
        store.edit { prefs ->
            val next = prefs[TRUSTED_HOSTS].orEmpty().toMutableSet()
            next += host
            prefs[TRUSTED_HOSTS] = next
        }
    }

    suspend fun setIncludePhotosPreference(value: Boolean) {
        store.edit { it[INCLUDE_PHOTOS] = value }
    }

    private companion object {
        val FORMAT = stringPreferencesKey("format")
        val BASE_URL = stringPreferencesKey("base_url")
        val MODEL = stringPreferencesKey("model")
        val KEY_CIPHER = stringPreferencesKey("key_cipher")
        val KEY_IV = stringPreferencesKey("key_iv")
        val KEY_MASK = stringPreferencesKey("key_mask")
        val SUPPORTS_IMAGES = booleanPreferencesKey("supports_images")
        val USE_MAX_COMPLETION = booleanPreferencesKey("use_max_completion")
        val OMIT_RESPONSE_FORMAT = booleanPreferencesKey("omit_response_format")
        val FALLBACK_KEY = stringPreferencesKey("fallback_key")
        val TRUSTED_HOSTS = stringSetPreferencesKey("trusted_hosts")
        val INCLUDE_PHOTOS = booleanPreferencesKey("include_photos")
    }
}
