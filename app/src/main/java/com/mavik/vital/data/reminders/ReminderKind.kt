package com.mavik.vital.data.reminders

import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.profile.Reminders

enum class ReminderKind(
    val workName: String,
    val title: String,
    val body: String,
) {
    MORNING_WEIGHT("reminder_morning_weight", "Morning weight", "Log today's morning weight."),
    MORNING_BP("reminder_morning_bp", "Morning blood pressure", "Take your morning BP reading."),
    EVENING_BP("reminder_evening_bp", "Evening blood pressure", "Take your evening BP reading."),
    NIGHT_WEIGHT("reminder_night_weight", "Night weight", "Log today's night weight."),
    JOURNAL("reminder_journal", "Journal", "Write a short note for today."),
    ;

    fun timeOfDay(reminders: Reminders): String = when (this) {
        MORNING_WEIGHT -> reminders.morningWeight
        MORNING_BP -> reminders.morningBp
        EVENING_BP -> reminders.eveningBp
        NIGHT_WEIGHT -> reminders.nightWeight
        JOURNAL -> reminders.journal
    }

    fun alreadyLogged(day: DayData?): Boolean = when (this) {
        MORNING_WEIGHT -> day?.morningWeight != null
        MORNING_BP -> !day?.morningBp.isNullOrEmpty()
        EVENING_BP -> !day?.eveningBp.isNullOrEmpty()
        NIGHT_WEIGHT -> day?.nightWeight != null
        JOURNAL -> !day?.journal.isNullOrBlank()
    }
}
