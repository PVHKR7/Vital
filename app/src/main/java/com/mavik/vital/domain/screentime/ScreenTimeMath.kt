package com.mavik.vital.domain.screentime

/**
 * One UsageStatsManager event reduced to what the day maths needs.
 * [type] mirrors UsageEvents.Event: ACTIVITY_RESUMED / PAUSED / STOPPED.
 */
data class UsageForegroundEvent(
    val packageName: String,
    val type: Int,
    val timeStampMs: Long,
) {
    companion object {
        const val ACTIVITY_RESUMED = 1
        const val ACTIVITY_PAUSED = 2
        const val ACTIVITY_STOPPED = 23
    }
}

/**
 * Sums foreground time from RESUMED → PAUSED/STOPPED pairs, clipped to
 * [[rangeStartMs], [rangeEndMs]). Excludes [excludePackages] (system launcher(s)).
 * Open sessions at the end of the range are closed at [rangeEndMs].
 *
 * Pure — unit-tested. Do not use INTERVAL_DAILY buckets; they ignore local midnights.
 */
fun sumForegroundMs(
    events: List<UsageForegroundEvent>,
    rangeStartMs: Long,
    rangeEndMs: Long,
    excludePackages: Set<String> = emptySet(),
): Long {
    if (rangeEndMs <= rangeStartMs) return 0L

    val openStarts = mutableMapOf<String, Long>()
    var total = 0L

    fun close(pkg: String, endMs: Long) {
        val startMs = openStarts.remove(pkg) ?: return
        val clippedStart = maxOf(startMs, rangeStartMs)
        val clippedEnd = minOf(endMs, rangeEndMs)
        if (clippedEnd > clippedStart) total += clippedEnd - clippedStart
    }

    for (event in events.sortedBy { it.timeStampMs }) {
        if (event.packageName in excludePackages) continue
        when (event.type) {
            UsageForegroundEvent.ACTIVITY_RESUMED -> {
                // Defensive: close a previous open for the same package before reopening.
                close(event.packageName, event.timeStampMs)
                openStarts[event.packageName] = event.timeStampMs
            }
            UsageForegroundEvent.ACTIVITY_PAUSED,
            UsageForegroundEvent.ACTIVITY_STOPPED,
            -> close(event.packageName, event.timeStampMs)
        }
    }
    for (pkg in openStarts.keys.toList()) {
        close(pkg, rangeEndMs)
    }
    return total
}

fun msToMinutes(ms: Long): Int = (ms / 60_000L).toInt().coerceAtLeast(0)
