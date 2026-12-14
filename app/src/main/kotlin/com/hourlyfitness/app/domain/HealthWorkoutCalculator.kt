package com.hourlyfitness.app.domain

import com.hourlyfitness.app.model.CustomExercise
import com.hourlyfitness.app.model.DailyHealthWorkoutSummary
import com.hourlyfitness.app.model.ExerciseCatalog
import com.hourlyfitness.app.model.WorkoutLog
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.round

/**
 * Pure MET-based calorie and consolidated daily workout calculator (1:1 parity with iOS HealthWorkoutCalculator).
 */
object HealthWorkoutCalculator {
    const val DEFAULT_BODY_MASS_KG: Double = 75.0

    fun metValue(exercise: String): Double = when (exercise) {
        "Burpees" -> 8.0
        "Jumping Jacks" -> 7.0
        "Pushups", "Squats", "Lunges" -> 5.5
        "Sit-ups" -> 4.5
        else -> {
            val lower = exercise.lowercase()
            when {
                lower.contains("burpee") || lower.contains("jump") || lower.contains("sprint") ||
                    lower.contains("hiit") || lower.contains("run") -> 7.5
                lower.contains("plank") || lower.contains("stretch") || lower.contains("yoga") ||
                    lower.contains("wall sit") -> 4.0
                else -> 5.0
            }
        }
    }

    fun isCardioExercise(exercise: String): Boolean = metValue(exercise) >= 7.0

    fun estimatedDurationSeconds(reps: Int, unitLabel: String): Long {
        if (reps <= 0) return 60L
        return if (unitLabel.equals("sec", ignoreCase = true)) {
            reps.toLong().coerceIn(60L, 300L)
        } else {
            (reps.toLong() * 3L).coerceIn(60L, 180L)
        }
    }

    fun estimatedActiveKilocalories(
        exercise: String,
        reps: Int,
        unitLabel: String,
        bodyMassKg: Double = DEFAULT_BODY_MASS_KG
    ): Double {
        val clampedMass = bodyMassKg.coerceIn(35.0, 200.0)
        val durationHours = estimatedDurationSeconds(reps, unitLabel) / 3600.0
        return metValue(exercise) * clampedMass * durationHours
    }

    fun summarize(
        logs: List<WorkoutLog>,
        customExercises: List<CustomExercise> = emptyList(),
        bodyMassKg: Double = DEFAULT_BODY_MASS_KG,
        referenceMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyHealthWorkoutSummary? {
        val targetDate = Instant.ofEpochMilli(referenceMillis).atZone(zoneId).toLocalDate()
        val todaysLogs = logs.filter {
            Instant.ofEpochMilli(it.timestampMillis).atZone(zoneId).toLocalDate() == targetDate
        }
        if (todaysLogs.isEmpty()) return null

        var totalSeconds = 0L
        var totalKcal = 0.0
        var totalReps = 0
        var cardioSets = 0
        val repsByExercise = mutableMapOf<String, Int>()
        var latestMillis = todaysLogs.first().timestampMillis

        for (log in todaysLogs) {
            val unit = ExerciseCatalog.unitLabel(log.exercise, customExercises)
            totalSeconds += estimatedDurationSeconds(log.reps, unit)
            totalKcal += estimatedActiveKilocalories(log.exercise, log.reps, unit, bodyMassKg)
            totalReps += log.reps
            repsByExercise[log.exercise] = (repsByExercise[log.exercise] ?: 0) + log.reps
            if (isCardioExercise(log.exercise)) cardioSets += 1
            if (log.timestampMillis > latestMillis) latestMillis = log.timestampMillis
        }

        val startOfDay = targetDate.atStartOfDay(zoneId).toInstant()
        val nextDayStart = targetDate.plusDays(1).atStartOfDay(zoneId).toInstant()
        val maxDayDuration = maxOf(60L, nextDayStart.epochSecond - startOfDay.epochSecond - 60L)
        val clampedDuration = totalSeconds.coerceIn(60L, maxDayDuration)

        val earliestValidEnd = startOfDay.plusSeconds(clampedDuration)
        val latestValidEnd = nextDayStart.minusSeconds(1)
        val latestInstant = Instant.ofEpochMilli(latestMillis)
        val endInstant = when {
            latestInstant.isBefore(earliestValidEnd) -> earliestValidEnd
            latestInstant.isAfter(latestValidEnd) -> latestValidEnd
            else -> latestInstant
        }
        val startInstant = endInstant.minusSeconds(clampedDuration)

        val roundedKcal = maxOf(1.0, round(totalKcal * 10.0) / 10.0)
        val breakdownText = repsByExercise.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .joinToString(", ") { "${it.key}: ${it.value}" }

        return DailyHealthWorkoutSummary(
            dayKey = targetDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
            startInstant = startInstant,
            endInstant = endInstant,
            totalDurationSeconds = clampedDuration,
            totalActiveKilocalories = roundedKcal,
            totalReps = totalReps,
            setCount = todaysLogs.size,
            isCardioMajority = cardioSets * 2 > todaysLogs.size,
            breakdownText = breakdownText
        )
    }
}
