package com.mavik.vital.domain.ai

import com.mavik.vital.data.days.DayData
import com.mavik.vital.data.measurements.Measurement
import com.mavik.vital.data.profile.Profile
import com.mavik.vital.data.sleep.SleepSession
import com.mavik.vital.data.workouts.Workout
import com.mavik.vital.domain.body.BodySite
import com.mavik.vital.domain.body.formatOneDecimal
import com.mavik.vital.domain.body.leftRightDiffCm
import com.mavik.vital.domain.body.morningWeight7DayAverage
import com.mavik.vital.domain.body.nearestCheckInDaysAgo
import com.mavik.vital.domain.body.siteChangeCm
import com.mavik.vital.domain.body.totalSitesCm
import com.mavik.vital.domain.body.tummyToHeightRatio
import com.mavik.vital.domain.sleep.SleepSpan
import com.mavik.vital.domain.sleep.durationMinutes
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class LabeledPhoto(
    val label: String,
    val jpeg: ByteArray,
)

data class AnalysisPayload(
    val userText: String,
    val photos: List<LabeledPhoto>,
)

/**
 * Builds the compact privacy-safe summary sent to the model (§5.6).
 * No name, email, uid, or DOB.
 */
fun buildAnalysisPayload(
    profile: Profile,
    measurements: List<Measurement>,
    days: List<DayData>,
    workouts: List<Workout>,
    sleep: List<SleepSession>,
    photoBytes: List<LabeledPhoto>,
): AnalysisPayload? {
    if (measurements.size < 2) return null
    val sorted = measurements.sortedBy { it.date }
    val latest = sorted.last()
    val previous = sorted[sorted.lastIndex - 1]
    val first = sorted.first()
    val last6PlusFirst = buildList {
        add(first)
        sorted.takeLast(6).forEach { if (it.date != first.date) add(it) }
    }.distinctBy { it.date }

    val latestDate = LocalDate.parse(latest.date)
    val prevDate = LocalDate.parse(previous.date)
    val dated = sorted.mapNotNull { m ->
        runCatching { LocalDate.parse(m.date) }.getOrNull()?.let { d ->
            com.mavik.vital.domain.body.DatedSites(d, m.sites)
        }
    }
    val near90 = nearestCheckInDaysAgo(dated.dropLast(1), latestDate)

    val weights = days.mapNotNull { day ->
        val d = runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return@mapNotNull null
        val kg = day.morningWeight?.kg ?: return@mapNotNull null
        d to kg
    }.toMap()

    val sb = StringBuilder()
    sb.appendLine("bodyGoal: ${profile.bodyGoal.id}")
    sb.appendLine("heightCm: ${profile.heightCm ?: "unknown"}")
    sb.appendLine("checkIns (last 6 + first):")
    last6PlusFirst.forEach { m ->
        sb.appendLine("  ${m.date}: ${m.sites.entries.joinToString { "${it.key}=${formatOneDecimal(it.value)}" }}")
        m.morningWeightKg?.let { sb.appendLine("    morningWeightKg=$it") }
    }

    sb.appendLine("changes vs previous (${previous.date}):")
    BodySite.ALL.forEach { site ->
        val delta = siteChangeCm(latest.value(site), previous.value(site))
        if (delta != null) sb.appendLine("  ${site.key}: ${formatOneDecimal(delta)} cm")
    }
    near90?.let { n ->
        sb.appendLine("changes vs ~90d (${n.date}):")
        BodySite.ALL.forEach { site ->
            val delta = siteChangeCm(latest.sites[site.key], n.sites[site.key])
            if (delta != null) sb.appendLine("  ${site.key}: ${formatOneDecimal(delta)} cm")
        }
    }
    sb.appendLine("changes vs first (${first.date}):")
    BodySite.ALL.forEach { site ->
        val delta = siteChangeCm(latest.value(site), first.value(site))
        if (delta != null) sb.appendLine("  ${site.key}: ${formatOneDecimal(delta)} cm")
    }

    sb.appendLine("leftRight (right−left cm):")
    listOf(
        BodySite.BICEP_L to BodySite.BICEP_R,
        BodySite.UPPER_THIGH_L to BodySite.UPPER_THIGH_R,
        BodySite.THIGH_L to BodySite.THIGH_R,
        BodySite.CALF_L to BodySite.CALF_R,
    ).forEach { (l, r) ->
        leftRightDiffCm(latest.value(l), latest.value(r))?.let {
            sb.appendLine("  ${l.key}/${r.key}: ${formatOneDecimal(it)}")
        }
    }

    sb.appendLine("totalSitesCm: ${formatOneDecimal(totalSitesCm(latest.sites))}")
    tummyToHeightRatio(latest.value(BodySite.TUMMY), profile.heightCm)?.let {
        sb.appendLine("tummyToHeightRatio: ${"%.3f".format(it)}")
    }
    morningWeight7DayAverage(latestDate, weights)?.let {
        sb.appendLine("morningWeight7dAvgAroundLatest: ${formatOneDecimal(it)}")
    }
    morningWeight7DayAverage(prevDate, weights)?.let {
        sb.appendLine("morningWeight7dAvgAroundPrevious: ${formatOneDecimal(it)}")
    }

    // Averages between the last two check-ins (exclusive of ends? inclusive of days after prev through latest)
    val betweenDays = days.filter {
        val d = runCatching { LocalDate.parse(it.date) }.getOrNull() ?: return@filter false
        !d.isBefore(prevDate) && !d.isAfter(latestDate)
    }
    val dayCount = ChronoUnit.DAYS.between(prevDate, latestDate).toInt().coerceAtLeast(1) + 1
    val stepsAvg = betweenDays.mapNotNull { it.steps?.count }.takeIf { it.isNotEmpty() }?.average()
    val waterAvg = betweenDays.map { it.waterTotalMl }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()
    val foodCleanAvg = betweenDays.mapNotNull { it.food?.cleanScore }.takeIf { it.isNotEmpty() }?.average()
    val proteinAvg = betweenDays.mapNotNull { it.food?.proteinG }.takeIf { it.isNotEmpty() }?.average()

    val workoutsBetween = workouts.filter {
        val d = runCatching { LocalDate.parse(it.date) }.getOrNull() ?: return@filter false
        !d.isBefore(prevDate) && !d.isAfter(latestDate)
    }
    val sleepBetween = sleep.filter { s ->
        val wd = s.wakeDate ?: return@filter false
        val d = runCatching { LocalDate.parse(wd) }.getOrNull() ?: return@filter false
        !d.isBefore(prevDate) && !d.isAfter(latestDate)
    }
    val sleepHoursAvg = sleepBetween
        .mapNotNull { s ->
            val end = s.end ?: return@mapNotNull null
            SleepSpan(s.start, end).durationMinutes() / 60.0
        }
        .takeIf { it.isNotEmpty() }
        ?.average()

    sb.appendLine("averagesBetweenCheckIns (${previous.date} → ${latest.date}, ~$dayCount days):")
    stepsAvg?.let { sb.appendLine("  stepsAvg: ${it.toInt()}") }
    sb.appendLine("  workoutsCount: ${workoutsBetween.size}")
    sb.appendLine("  workoutsMinutes: ${workoutsBetween.sumOf { it.minutes }}")
    sleepHoursAvg?.let { sb.appendLine("  sleepHoursAvg: ${"%.1f".format(it)}") }
    foodCleanAvg?.let { sb.appendLine("  foodCleanScoreAvg: ${"%.1f".format(it)}") }
    proteinAvg?.let { sb.appendLine("  proteinGAvg: ${it.toInt()}") }
    waterAvg?.let { sb.appendLine("  waterMlAvg: ${it.toInt()}") }

    if (photoBytes.isNotEmpty()) {
        sb.appendLine("photos:")
        photoBytes.forEachIndexed { i, p ->
            sb.appendLine("  Image ${i + 1}: ${p.label}")
        }
    }

    return AnalysisPayload(sb.toString().trim(), photoBytes)
}
