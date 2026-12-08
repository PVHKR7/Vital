package com.mavik.vital.data.measurements

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.mavik.vital.domain.body.BodySite
import com.mavik.vital.domain.body.DatedSites
import java.time.LocalDate

/** users/{uid}/measurements/{yyyy-MM-dd} */
data class Measurement(
    val date: String,
    val sites: Map<String, Double>,
    val morningWeightKg: Double?,
    val note: String,
    val at: Timestamp?,
) {
    fun toDatedSites(): DatedSites? {
        val d = runCatching { LocalDate.parse(date) }.getOrNull() ?: return null
        return DatedSites(d, sites)
    }

    fun value(site: BodySite): Double? = sites[site.key]
}

fun DocumentSnapshot.toMeasurement(): Measurement? {
    if (!exists()) return null
    val rawSites = get("sites") as? Map<*, *> ?: emptyMap<Any?, Any?>()
    val sites = rawSites.mapNotNull { (k, v) ->
        val key = k as? String ?: return@mapNotNull null
        if (BodySite.fromKey(key) == null) return@mapNotNull null
        val cm = (v as? Number)?.toDouble() ?: return@mapNotNull null
        key to cm
    }.toMap()
    return Measurement(
        date = getString("date") ?: id,
        sites = sites,
        morningWeightKg = (get("morningWeightKg") as? Number)?.toDouble(),
        note = getString("note").orEmpty(),
        at = getTimestamp("at"),
    )
}
