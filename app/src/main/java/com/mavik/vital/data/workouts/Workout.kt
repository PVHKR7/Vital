package com.mavik.vital.data.workouts

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.mavik.vital.data.sleep.toInstantCompat
import java.time.Instant

data class Workout(
    val id: String,
    val date: String,
    val type: String,
    val minutes: Int,
    val effort: Int,
    val note: String,
    val at: Instant?,
)

val WorkoutTypes = listOf("Gym", "Run", "Walk", "Cycling", "Yoga", "Sport", "Other")

fun DocumentSnapshot.toWorkout(): Workout? {
    if (!exists()) return null
    return Workout(
        id = id,
        date = getString("date") ?: return null,
        type = getString("type") ?: "Other",
        minutes = (get("minutes") as? Number)?.toInt() ?: 0,
        effort = (get("effort") as? Number)?.toInt() ?: 5,
        note = getString("note").orEmpty(),
        at = (get("at") as? Timestamp)?.toInstantCompat(),
    )
}
