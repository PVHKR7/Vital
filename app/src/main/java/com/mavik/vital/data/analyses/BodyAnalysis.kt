package com.mavik.vital.data.analyses

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.mavik.vital.domain.ai.AnalysisResultJson
import com.mavik.vital.domain.ai.AnalysisSiteNote

data class BodyAnalysis(
    val checkInDate: String,
    val comparedTo: String,
    val provider: String,
    val model: String,
    val photosSent: Boolean,
    val createdAt: Timestamp?,
    val result: AnalysisResultJson,
)

@Suppress("UNCHECKED_CAST")
fun DocumentSnapshot.toBodyAnalysis(): BodyAnalysis? {
    if (!exists()) return null
    val resultMap = get("result") as? Map<*, *> ?: emptyMap<Any?, Any?>()
    fun notes(key: String): List<AnalysisSiteNote> {
        val list = resultMap[key] as? List<*> ?: return emptyList()
        return list.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            AnalysisSiteNote(
                site = m["site"] as? String ?: return@mapNotNull null,
                changeCm = (m["changeCm"] as? Number)?.toDouble() ?: 0.0,
                comment = m["comment"] as? String ?: "",
            )
        }
    }
    fun strings(key: String): List<String> =
        (resultMap[key] as? List<*>)?.mapNotNull { it as? String }.orEmpty()

    return BodyAnalysis(
        checkInDate = getString("checkInDate") ?: id,
        comparedTo = getString("comparedTo").orEmpty(),
        provider = getString("provider").orEmpty(),
        model = getString("model").orEmpty(),
        photosSent = getBoolean("photosSent") ?: false,
        createdAt = getTimestamp("createdAt"),
        result = AnalysisResultJson(
            headline = resultMap["headline"] as? String ?: "",
            losing = notes("losing"),
            gaining = notes("gaining"),
            stable = notes("stable"),
            balance = notes("balance"),
            weightContext = resultMap["weightContext"] as? String ?: "",
            photoNotes = resultMap["photoNotes"] as? String ?: "",
            whatsWorking = strings("whatsWorking"),
            focusNext = strings("focusNext"),
            encouragement = resultMap["encouragement"] as? String ?: "",
        ),
    )
}
