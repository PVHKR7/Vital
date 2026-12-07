package com.mavik.vital.data.days

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import kotlin.math.roundToInt

data class WeightValue(val kg: Double, val at: Timestamp?)
data class BpReading(val sys: Int, val dia: Int, val pulse: Int, val at: Timestamp?)
data class WaterEntry(val ml: Int, val at: Timestamp?)
data class CountValue(val count: Int, val source: String, val updatedAt: Timestamp?)
data class MinutesValue(val minutes: Int, val source: String, val updatedAt: Timestamp?)

/** A single day document (users/{uid}/days/{yyyy-MM-dd}). */
data class DayData(
    val date: String,
    val morningWeight: WeightValue? = null,
    val nightWeight: WeightValue? = null,
    val morningBp: List<BpReading> = emptyList(),
    val eveningBp: List<BpReading> = emptyList(),
    val steps: CountValue? = null,
    val waterTotalMl: Int = 0,
    val waterLog: List<WaterEntry> = emptyList(),
    val screenTime: MinutesValue? = null,
)

/** Average of a session's readings, or null when empty. */
fun List<BpReading>.average(): BpReading? {
    if (isEmpty()) return null
    return BpReading(
        sys = (sumOf { it.sys }.toDouble() / size).roundToInt(),
        dia = (sumOf { it.dia }.toDouble() / size).roundToInt(),
        pulse = (sumOf { it.pulse }.toDouble() / size).roundToInt(),
        at = lastOrNull()?.at,
    )
}

/** Maps a Firestore day document snapshot to [DayData]. */
fun DocumentSnapshot.toDayData(): DayData {
    val weight = get("weight") as? Map<*, *>
    val bp = get("bp") as? Map<*, *>
    val water = get("water") as? Map<*, *>
    val steps = get("steps") as? Map<*, *>
    val screenTime = get("screenTime") as? Map<*, *>

    return DayData(
        date = get("date") as? String ?: "",
        morningWeight = (weight?.get("morning") as? Map<*, *>)?.toWeightValue(),
        nightWeight = (weight?.get("night") as? Map<*, *>)?.toWeightValue(),
        morningBp = (bp?.get("morning") as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toBpReading() } ?: emptyList(),
        eveningBp = (bp?.get("evening") as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toBpReading() } ?: emptyList(),
        steps = steps?.toCountValue(),
        waterTotalMl = (water?.get("totalMl") as? Number)?.toInt() ?: 0,
        waterLog = (water?.get("log") as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toWaterEntry() } ?: emptyList(),
        screenTime = screenTime?.toMinutesValue(),
    )
}

private fun Map<*, *>.toWeightValue() = WeightValue(
    kg = (get("kg") as? Number)?.toDouble() ?: 0.0,
    at = get("at") as? Timestamp,
)

private fun Map<*, *>.toBpReading() = BpReading(
    sys = (get("sys") as? Number)?.toInt() ?: 0,
    dia = (get("dia") as? Number)?.toInt() ?: 0,
    pulse = (get("pulse") as? Number)?.toInt() ?: 0,
    at = get("at") as? Timestamp,
)

private fun Map<*, *>.toWaterEntry() = WaterEntry(
    ml = (get("ml") as? Number)?.toInt() ?: 0,
    at = get("at") as? Timestamp,
)

private fun Map<*, *>.toCountValue() = CountValue(
    count = (get("count") as? Number)?.toInt() ?: 0,
    source = get("source") as? String ?: "manual",
    updatedAt = get("updatedAt") as? Timestamp,
)

private fun Map<*, *>.toMinutesValue() = MinutesValue(
    minutes = (get("minutes") as? Number)?.toInt() ?: 0,
    source = get("source") as? String ?: "manual",
    updatedAt = get("updatedAt") as? Timestamp,
)
