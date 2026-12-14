package com.hourlyfitness.app.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.Instant
import java.util.UUID

data class WorkoutLog(
    val id: String = UUID.randomUUID().toString(),
    val exercise: String,
    val reps: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Serializable
data class CustomExercise(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val unitLabel: String = "reps",
    val colorKey: String = "teal"
)

enum class TimeframeTab(val title: String) {
    TODAY("Today"),
    WEEK("This Week"),
    MONTH("This Month")
}

/**
 * Matches java.time.DayOfWeek values (1 = Monday .. 7 = Sunday) with friendly UI display order (Sun..Sat).
 */
enum class Weekday(val isoDay: Int, val shortSymbol: String, val fullName: String) {
    SUNDAY(DayOfWeek.SUNDAY.value, "S", "Sunday"),
    MONDAY(DayOfWeek.MONDAY.value, "M", "Monday"),
    TUESDAY(DayOfWeek.TUESDAY.value, "T", "Tuesday"),
    WEDNESDAY(DayOfWeek.WEDNESDAY.value, "W", "Wednesday"),
    THURSDAY(DayOfWeek.THURSDAY.value, "T", "Thursday"),
    FRIDAY(DayOfWeek.FRIDAY.value, "F", "Friday"),
    SATURDAY(DayOfWeek.SATURDAY.value, "S", "Saturday");

    companion object {
        val allDays: Set<Int> = entries.map { it.isoDay }.toSet()
        val weekdaysOnly: Set<Int> = setOf(
            DayOfWeek.MONDAY.value,
            DayOfWeek.TUESDAY.value,
            DayOfWeek.WEDNESDAY.value,
            DayOfWeek.THURSDAY.value,
            DayOfWeek.FRIDAY.value
        )
    }
}

object ExerciseCatalog {
    val builtInNames: List<String> = listOf(
        "Pushups",
        "Squats",
        "Sit-ups",
        "Burpees",
        "Jumping Jacks"
    )

    val availableColorKeys: List<String> = listOf(
        "blue", "green", "orange", "purple", "cyan", "pink", "teal", "amber"
    )

    fun allNames(customExercises: List<CustomExercise>): List<String> {
        val seen = builtInNames.map { it.lowercase() }.toMutableSet()
        val result = builtInNames.toMutableList()
        for (custom in customExercises) {
            val trimmed = custom.name.trim()
            if (trimmed.isNotEmpty() && seen.add(trimmed.lowercase())) {
                result.add(trimmed)
            }
        }
        return result
    }

    fun unitLabel(exercise: String, customExercises: List<CustomExercise>): String {
        val custom = customExercises.firstOrNull { it.name.equals(exercise, ignoreCase = true) }
        return custom?.unitLabel?.takeIf { it.isNotBlank() } ?: "reps"
    }

    fun colorKey(exercise: String, customExercises: List<CustomExercise>): String {
        return when (exercise) {
            "Pushups" -> "blue"
            "Squats" -> "green"
            "Sit-ups" -> "orange"
            "Burpees" -> "purple"
            "Jumping Jacks" -> "cyan"
            else -> customExercises.firstOrNull { it.name.equals(exercise, ignoreCase = true) }?.colorKey ?: "teal"
        }
    }

    fun shortLabel(exercise: String): String = when (exercise) {
        "Jumping Jacks" -> "J. Jacks"
        else -> if (exercise.length > 9) exercise.take(8) + "…" else exercise
    }
}

data class DailyTrendPoint(
    val dateEpochDay: Long,
    val shortLabel: String,
    val totalReps: Int
)

@Serializable
data class PlannedPromptSlot(
    val identifier: String,
    val exercise: String,
    val reps: Int,
    val fireAtMillis: Long
)

@Serializable
data class UserSettings(
    val hasCompletedOnboarding: Boolean = false,
    val minReps: Int = 5,
    val maxReps: Int = 10,
    val startHour: Int = 8,
    val endHour: Int = 20,
    val dailyGoalReps: Int = 100,
    val activeWeekdays: Set<Int> = Weekday.allDays,
    val pauseRestOfTodayDayKey: String? = null,
    val enabledExercises: Set<String> = ExerciseCatalog.builtInNames.toSet(),
    val customExercises: List<CustomExercise> = emptyList(),
    val healthConnectSyncEnabled: Boolean = false,
    val loggedNotificationIds: Set<String> = emptySet(),
    val upcomingPrompts: List<PlannedPromptSlot> = emptyList()
)

data class DailyHealthWorkoutSummary(
    val dayKey: String,
    val startInstant: Instant,
    val endInstant: Instant,
    val totalDurationSeconds: Long,
    val totalActiveKilocalories: Double,
    val totalReps: Int,
    val setCount: Int,
    val isCardioMajority: Boolean,
    val breakdownText: String
) {
    val durationMinutes: Int
        get() = maxOf(1, ((totalDurationSeconds + 30L) / 60L).toInt())

    val formattedSummary: String
        get() {
            val cal = kotlin.math.round(totalActiveKilocalories).toInt()
            val setWord = if (setCount == 1) "set" else "sets"
            return "Synced today: $durationMinutes min · $cal cal ($setCount $setWord)"
        }
}
