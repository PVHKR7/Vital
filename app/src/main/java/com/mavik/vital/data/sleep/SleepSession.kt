package com.mavik.vital.data.sleep

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.mavik.vital.domain.sleep.SleepSpan
import java.time.Instant
import java.util.Date

/** One document in users/{uid}/sleep. `end == null` means the session is in progress. */
data class SleepSession(
    val id: String,
    val start: Instant,
    val end: Instant?,
    val wakeDate: String?,
    val quality: Int?,
    val edited: Boolean,
) {
    val isOpen: Boolean get() = end == null
    fun toSpan() = SleepSpan(start, end, quality)
}

fun Instant.toTimestamp() = Timestamp(Date.from(this))
fun Timestamp.toInstantCompat(): Instant = toDate().toInstant()

fun DocumentSnapshot.toSleepSession(): SleepSession? {
    val start = getTimestamp("start") ?: return null
    return SleepSession(
        id = id,
        start = start.toInstantCompat(),
        end = getTimestamp("end")?.toInstantCompat(),
        wakeDate = getString("wakeDate"),
        quality = getLong("quality")?.toInt(),
        edited = getBoolean("edited") ?: false,
    )
}
