package com.mavik.vital.domain.ai

import com.mavik.vital.domain.body.BodySite
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AnalysisSiteNote(
    val site: String = "",
    val changeCm: Double = 0.0,
    val comment: String = "",
)

@Serializable
data class AnalysisResultJson(
    val headline: String = "",
    val losing: List<AnalysisSiteNote> = emptyList(),
    val gaining: List<AnalysisSiteNote> = emptyList(),
    val stable: List<AnalysisSiteNote> = emptyList(),
    val balance: List<AnalysisSiteNote> = emptyList(),
    val weightContext: String = "",
    val photoNotes: String = "",
    val whatsWorking: List<String> = emptyList(),
    val focusNext: List<String> = emptyList(),
    val encouragement: String = "",
)

val analysisJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}

private val knownSites = BodySite.ALL.map { it.key }.toSet()

fun extractJsonObject(raw: String): String? {
    var text = raw.trim()
    if (text.startsWith("```")) {
        text = text.removePrefix("```")
        if (text.startsWith("json", ignoreCase = true)) {
            text = text.drop(4)
        }
        val end = text.lastIndexOf("```")
        if (end >= 0) text = text.take(end)
        text = text.trim()
    }
    val start = text.indexOf('{')
    val end = text.lastIndexOf('}')
    if (start < 0 || end <= start) return null
    return text.substring(start, end + 1)
}

fun parseAnalysisResult(raw: String): AnalysisResultJson? {
    val jsonText = extractJsonObject(raw) ?: return null
    return try {
        validateAnalysisResult(analysisJson.decodeFromString(AnalysisResultJson.serializer(), jsonText))
    } catch (_: Exception) {
        null
    }
}

fun validateAnalysisResult(raw: AnalysisResultJson): AnalysisResultJson {
    fun cleanNotes(list: List<AnalysisSiteNote>) = list
        .map { it.copy(site = it.site.trim()) }
        .filter { it.site in knownSites }

    return raw.copy(
        headline = raw.headline.trim(),
        losing = cleanNotes(raw.losing),
        gaining = cleanNotes(raw.gaining),
        stable = cleanNotes(raw.stable),
        balance = cleanNotes(raw.balance),
        weightContext = raw.weightContext.trim(),
        photoNotes = raw.photoNotes.trim(),
        whatsWorking = raw.whatsWorking.map { it.trim() }.filter { it.isNotEmpty() },
        focusNext = raw.focusNext.map { it.trim() }.filter { it.isNotEmpty() }.take(3),
        encouragement = raw.encouragement.trim(),
    )
}

fun analysisResultSchemaPrompt(): String = """
Reply with only the JSON object (no markdown) matching this shape:
{
  "headline": "string",
  "losing": [{"site":"tummy","changeCm":-1.5,"comment":"..."}],
  "gaining": [],
  "stable": [],
  "balance": [],
  "weightContext": "string",
  "photoNotes": "string",
  "whatsWorking": ["..."],
  "focusNext": ["up to 3 items"],
  "encouragement": "string"
}
Site keys must be one of: ${BodySite.ALL.joinToString { it.key }}.
""".trimIndent()
