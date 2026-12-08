package com.mavik.vital.data.profile

import com.google.firebase.firestore.DocumentSnapshot
import com.mavik.vital.data.DefaultGoals

enum class BodyGoal(val id: String, val label: String) {
    LOSE_FAT("lose_fat", "Lose fat"),
    BUILD_MUSCLE("build_muscle", "Build muscle"),
    RECOMPOSITION("recomposition", "Recomposition"),
    MAINTAIN("maintain", "Maintain"),
    ;

    companion object {
        fun fromId(id: String?): BodyGoal =
            entries.firstOrNull { it.id == id } ?: LOSE_FAT
    }
}

data class Goals(
    val steps: Int = DefaultGoals.STEPS,
    val waterMl: Int = DefaultGoals.WATER_ML,
    val sleepMinutes: Int = DefaultGoals.SLEEP_MINUTES,
    val screenTimeMaxMinutes: Int = DefaultGoals.SCREEN_TIME_MINUTES,
    val targetWeightKg: Double? = null,
)

data class Reminders(
    val enabled: Boolean = true,
    val morningWeight: String = "07:00",
    val morningBp: String = "07:15",
    val eveningBp: String = "21:00",
    val nightWeight: String = "22:30",
    val journal: String = "22:45",
)

/** users/{uid}/profile/main */
data class Profile(
    val heightCm: Int? = null,
    val bodyGoal: BodyGoal = BodyGoal.LOSE_FAT,
    val checkInIntervalDays: Int = 15,
    val goals: Goals = Goals(),
    val reminders: Reminders = Reminders(),
)

fun DocumentSnapshot.toProfile(): Profile {
    if (!exists()) return Profile()
    val goalsMap = get("goals") as? Map<*, *>
    val remindersMap = get("reminders") as? Map<*, *>
    val interval = (get("checkInIntervalDays") as? Number)?.toInt()
    return Profile(
        heightCm = (get("heightCm") as? Number)?.toInt(),
        bodyGoal = BodyGoal.fromId(getString("bodyGoal")),
        checkInIntervalDays = if (interval == 30) 30 else 15,
        goals = Goals(
            steps = (goalsMap?.get("steps") as? Number)?.toInt() ?: DefaultGoals.STEPS,
            waterMl = (goalsMap?.get("waterMl") as? Number)?.toInt() ?: DefaultGoals.WATER_ML,
            sleepMinutes = (goalsMap?.get("sleepMinutes") as? Number)?.toInt()
                ?: DefaultGoals.SLEEP_MINUTES,
            screenTimeMaxMinutes = (goalsMap?.get("screenTimeMaxMinutes") as? Number)?.toInt()
                ?: DefaultGoals.SCREEN_TIME_MINUTES,
            targetWeightKg = (goalsMap?.get("targetWeightKg") as? Number)?.toDouble(),
        ),
        reminders = Reminders(
            enabled = remindersMap?.get("enabled") as? Boolean ?: true,
            morningWeight = remindersMap?.get("morningWeight") as? String ?: "07:00",
            morningBp = remindersMap?.get("morningBp") as? String ?: "07:15",
            eveningBp = remindersMap?.get("eveningBp") as? String ?: "21:00",
            nightWeight = remindersMap?.get("nightWeight") as? String ?: "22:30",
            journal = remindersMap?.get("journal") as? String ?: "22:45",
        ),
    )
}

fun Profile.toFirestoreMap(): Map<String, Any?> = mapOf(
    "heightCm" to heightCm,
    "bodyGoal" to bodyGoal.id,
    "checkInIntervalDays" to checkInIntervalDays,
    "goals" to mapOf(
        "steps" to goals.steps,
        "waterMl" to goals.waterMl,
        "sleepMinutes" to goals.sleepMinutes,
        "screenTimeMaxMinutes" to goals.screenTimeMaxMinutes,
        "targetWeightKg" to goals.targetWeightKg,
    ),
    "reminders" to mapOf(
        "enabled" to reminders.enabled,
        "morningWeight" to reminders.morningWeight,
        "morningBp" to reminders.morningBp,
        "eveningBp" to reminders.eveningBp,
        "nightWeight" to reminders.nightWeight,
        "journal" to reminders.journal,
    ),
)
