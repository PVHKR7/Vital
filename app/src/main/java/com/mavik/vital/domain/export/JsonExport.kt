package com.mavik.vital.domain.export

import com.mavik.vital.data.checklist.TrackedItem
import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.data.workouts.Workout
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Builds a full JSON dump of the user's collections for Settings → Export.
 * Progress photos and API keys are never included (they are not in these models).
 */
fun buildExportJson(
    exportedAt: Instant,
    profile: Profile,
    days: List<DayData>,
    sleep: List<SleepSession>,
    workouts: List<Workout>,
    habits: List<TrackedItem>,
    medicines: List<TrackedItem>,
): String {
    val root = JSONObject()
    root.put("exportedAt", exportedAt.toString())
    root.put("profile", profileToJson(profile))
    root.put("days", JSONArray().also { arr -> days.forEach { arr.put(dayToJson(it)) } })
    root.put("sleep", JSONArray().also { arr -> sleep.forEach { arr.put(sleepToJson(it)) } })
    root.put("workouts", JSONArray().also { arr -> workouts.forEach { arr.put(workoutToJson(it)) } })
    root.put("habits", JSONArray().also { arr -> habits.forEach { arr.put(itemToJson(it)) } })
    root.put("medicines", JSONArray().also { arr -> medicines.forEach { arr.put(itemToJson(it)) } })
    return root.toString(2)
}

private fun profileToJson(p: Profile) = JSONObject()
    .put("heightCm", p.heightCm)
    .put("bodyGoal", p.bodyGoal.id)
    .put("checkInIntervalDays", p.checkInIntervalDays)
    .put(
        "goals",
        JSONObject()
            .put("steps", p.goals.steps)
            .put("waterMl", p.goals.waterMl)
            .put("sleepMinutes", p.goals.sleepMinutes)
            .put("screenTimeMaxMinutes", p.goals.screenTimeMaxMinutes)
            .put("targetWeightKg", p.goals.targetWeightKg),
    )
    .put(
        "reminders",
        JSONObject()
            .put("enabled", p.reminders.enabled)
            .put("morningWeight", p.reminders.morningWeight)
            .put("morningBp", p.reminders.morningBp)
            .put("eveningBp", p.reminders.eveningBp)
            .put("nightWeight", p.reminders.nightWeight)
            .put("journal", p.reminders.journal),
    )

private fun dayToJson(d: DayData): JSONObject {
    val o = JSONObject().put("date", d.date)
    d.morningWeight?.let {
        o.put(
            "weightMorning",
            JSONObject().put("kg", it.kg).put("at", it.at?.toDate()?.toInstant()?.toString()),
        )
    }
    d.nightWeight?.let {
        o.put(
            "weightNight",
            JSONObject().put("kg", it.kg).put("at", it.at?.toDate()?.toInstant()?.toString()),
        )
    }
    if (d.morningBp.isNotEmpty()) {
        o.put("bpMorning", JSONArray().also { arr -> d.morningBp.forEach { arr.put(bpToJson(it)) } })
    }
    if (d.eveningBp.isNotEmpty()) {
        o.put("bpEvening", JSONArray().also { arr -> d.eveningBp.forEach { arr.put(bpToJson(it)) } })
    }
    d.steps?.let {
        o.put(
            "steps",
            JSONObject()
                .put("count", it.count)
                .put("source", it.source)
                .put("updatedAt", it.updatedAt?.toDate()?.toInstant()?.toString()),
        )
    }
    if (d.waterTotalMl > 0 || d.waterLog.isNotEmpty()) {
        o.put(
            "water",
            JSONObject()
                .put("totalMl", d.waterTotalMl)
                .put(
                    "log",
                    JSONArray().also { arr ->
                        d.waterLog.forEach { e ->
                            arr.put(
                                JSONObject()
                                    .put("ml", e.ml)
                                    .put("at", e.at?.toDate()?.toInstant()?.toString()),
                            )
                        }
                    },
                ),
        )
    }
    d.screenTime?.let {
        o.put(
            "screenTime",
            JSONObject()
                .put("minutes", it.minutes)
                .put("source", it.source)
                .put("updatedAt", it.updatedAt?.toDate()?.toInstant()?.toString()),
        )
    }
    d.mood?.let { o.put("mood", it) }
    d.energy?.let { o.put("energy", it) }
    d.stress?.let { o.put("stress", it) }
    d.food?.let {
        o.put(
            "food",
            JSONObject().put("cleanScore", it.cleanScore).put("proteinG", it.proteinG),
        )
    }
    d.outdoorMinutes?.let { o.put("outdoorMinutes", it) }
    if (d.habits.isNotEmpty()) o.put("habits", JSONObject(d.habits))
    if (d.medicines.isNotEmpty()) o.put("medicines", JSONObject(d.medicines))
    d.journal?.let { o.put("journal", it) }
    return o
}

private fun bpToJson(r: com.mavik.vital.data.days.BpReading) = JSONObject()
    .put("sys", r.sys)
    .put("dia", r.dia)
    .put("pulse", r.pulse)
    .put("at", r.at?.toDate()?.toInstant()?.toString())

private fun sleepToJson(s: SleepSession) = JSONObject()
    .put("id", s.id)
    .put("start", s.start.toString())
    .put("end", s.end?.toString())
    .put("wakeDate", s.wakeDate)
    .put("quality", s.quality)
    .put("edited", s.edited)

private fun workoutToJson(w: Workout) = JSONObject()
    .put("id", w.id)
    .put("date", w.date)
    .put("type", w.type)
    .put("minutes", w.minutes)
    .put("effort", w.effort)
    .put("note", w.note)
    .put("at", w.at?.toString())

private fun itemToJson(i: TrackedItem) = JSONObject()
    .put("id", i.id)
    .put("name", i.name)
    .put("order", i.order)
    .put("archived", i.archived)
    .put("createdAt", i.createdAt?.toDate()?.toInstant()?.toString())
