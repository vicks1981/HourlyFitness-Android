package com.hourlyfitness.app.domain

import com.hourlyfitness.app.model.DailyTrendPoint
import com.hourlyfitness.app.model.TimeframeTab
import com.hourlyfitness.app.model.WorkoutLog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object StreakCalculator {

    private val shortDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("E", Locale.US)
    private val monthDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d", Locale.US)

    fun activeDayStreak(
        timestampsMillis: List<Long>,
        referenceMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (timestampsMillis.isEmpty()) return 0

        val activeDates: Set<LocalDate> = timestampsMillis
            .map { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
            .toSet()

        val today = Instant.ofEpochMilli(referenceMillis).atZone(zoneId).toLocalDate()
        val yesterday = today.minusDays(1)

        var cursor = when {
            activeDates.contains(today) -> today
            activeDates.contains(yesterday) -> yesterday
            else -> return 0
        }

        var streak = 0
        while (activeDates.contains(cursor)) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun filterLogs(
        logs: List<WorkoutLog>,
        timeframe: TimeframeTab,
        referenceMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<WorkoutLog> {
        val today = Instant.ofEpochMilli(referenceMillis).atZone(zoneId).toLocalDate()
        val cutoffDate: LocalDate = when (timeframe) {
            TimeframeTab.TODAY -> today
            TimeframeTab.WEEK -> today.minusDays(6)
            TimeframeTab.MONTH -> today.minusDays(29)
        }
        val cutoffMillis = cutoffDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return logs.filter { it.timestampMillis >= cutoffMillis }
    }

    fun dailyTrendPoints(
        logs: List<WorkoutLog>,
        dayCount: Int,
        referenceMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DailyTrendPoint> {
        val safeDays = maxOf(1, dayCount)
        val today = Instant.ofEpochMilli(referenceMillis).atZone(zoneId).toLocalDate()
        val totalsByDate = logs.groupBy {
            Instant.ofEpochMilli(it.timestampMillis).atZone(zoneId).toLocalDate()
        }.mapValues { (_, list) -> list.sumOf { it.reps } }

        val formatter = if (safeDays <= 7) shortDayFormatter else monthDayFormatter
        return (safeDays - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            DailyTrendPoint(
                dateEpochDay = date.toEpochDay(),
                shortLabel = date.format(formatter),
                totalReps = totalsByDate[date] ?: 0
            )
        }
    }

    fun generateCsv(logs: List<WorkoutLog>, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val sb = StringBuilder()
        sb.append("timestamp,exercise,reps\n")
        val sorted = logs.sortedByDescending { it.timestampMillis }
        for (log in sorted) {
            val iso = Instant.ofEpochMilli(log.timestampMillis).atZone(zoneId).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            val escapedExercise = if (log.exercise.contains(",") || log.exercise.contains("\"")) {
                "\"${log.exercise.replace("\"", "\"\"")}\""
            } else {
                log.exercise
            }
            sb.append(iso).append(',').append(escapedExercise).append(',').append(log.reps).append('\n')
        }
        return sb.toString()
    }

    fun formatHourClock(hour24: Int): String {
        val normalized = ((hour24 % 24) + 24) % 24
        val period = if (normalized < 12) "AM" else "PM"
        val hour12 = when {
            normalized == 0 -> 12
            normalized > 12 -> normalized - 12
            else -> normalized
        }
        return "$hour12:00 $period"
    }

    fun dayKey(referenceMillis: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(referenceMillis).atZone(zoneId).toLocalDate()
        return date.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
}
