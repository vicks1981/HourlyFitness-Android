package com.hourlyfitness.app

import com.hourlyfitness.app.domain.HealthWorkoutCalculator
import com.hourlyfitness.app.domain.PromptSchedulerLogic
import com.hourlyfitness.app.domain.StreakCalculator
import com.hourlyfitness.app.model.CustomExercise
import com.hourlyfitness.app.model.ExerciseCatalog
import com.hourlyfitness.app.model.TimeframeTab
import com.hourlyfitness.app.model.Weekday
import com.hourlyfitness.app.model.WorkoutLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class HourlyFitnessCoreTests {

    private val utc = ZoneOffset.UTC

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 9, minute: Int = 0, second: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute, second).toInstant(utc).toEpochMilli()

    // MARK: - StreakCalculator Tests

    @Test
    fun activeDayStreakCountsConsecutiveDaysIncludingToday() {
        val now = millis(2026, 12, 10, 15)
        val timestamps = listOf(
            millis(2026, 12, 10, 9),
            millis(2026, 12, 10, 11),
            millis(2026, 12, 9, 10),
            millis(2026, 12, 8, 14),
            millis(2026, 12, 6, 10) // gap on Dec 7
        )
        assertEquals(3, StreakCalculator.activeDayStreak(timestamps, now, utc))
    }

    @Test
    fun activeDayStreakContinuesFromYesterdayIfNothingLoggedToday() {
        val now = millis(2026, 12, 10, 8)
        val timestamps = listOf(
            millis(2026, 12, 9, 18),
            millis(2026, 12, 8, 12)
        )
        assertEquals(2, StreakCalculator.activeDayStreak(timestamps, now, utc))
    }

    @Test
    fun activeDayStreakResetsWhenYesterdayAndTodayMissed() {
        val now = millis(2026, 12, 10, 12)
        assertEquals(0, StreakCalculator.activeDayStreak(listOf(millis(2026, 12, 8, 12)), now, utc))
    }

    @Test
    fun filterLogsAndCsvExportWorkAcrossTimeframes() {
        val now = millis(2026, 12, 10, 15)
        val todayLog = WorkoutLog(exercise = "Pushups", reps = 10, timestampMillis = millis(2026, 12, 10, 10))
        val weekLog = WorkoutLog(exercise = "Squats", reps = 8, timestampMillis = millis(2026, 12, 5, 10))
        val monthLog = WorkoutLog(exercise = "Burpees", reps = 6, timestampMillis = millis(2026, 11, 20, 10))
        val oldLog = WorkoutLog(exercise = "Sit-ups", reps = 12, timestampMillis = millis(2026, 10, 1, 10))
        val all = listOf(todayLog, weekLog, monthLog, oldLog)

        assertEquals(1, StreakCalculator.filterLogs(all, TimeframeTab.TODAY, now, utc).size)
        assertEquals(2, StreakCalculator.filterLogs(all, TimeframeTab.WEEK, now, utc).size)
        assertEquals(3, StreakCalculator.filterLogs(all, TimeframeTab.MONTH, now, utc).size)

        val csv = StreakCalculator.generateCsv(listOf(todayLog, weekLog), utc)
        assertTrue(csv.startsWith("timestamp,exercise,reps\n"))
        assertTrue(csv.contains(",Pushups,10"))
        assertTrue(csv.contains(",Squats,8"))
    }

    @Test
    fun formatHourClockHandlesMidnightNoonAndPm() {
        assertEquals("12:00 AM", StreakCalculator.formatHourClock(0))
        assertEquals("8:00 AM", StreakCalculator.formatHourClock(8))
        assertEquals("12:00 PM", StreakCalculator.formatHourClock(12))
        assertEquals("8:00 PM", StreakCalculator.formatHourClock(20))
    }

    // MARK: - PromptSchedulerLogic Tests

    @Test
    fun rollAgainExcludesCurrentExerciseWhenMultipleActive() {
        val pool = listOf("Pushups", "Squats", "Burpees")
        repeat(25) {
            val next = PromptSchedulerLogic.pickExerciseForRollAgain("Pushups", pool)
            assertNotEquals("Pushups", next)
            assertTrue(pool.contains(next))
        }
    }

    @Test
    fun rollAgainFallsBackWhenOnlyOneExerciseEnabled() {
        assertEquals("Pushups", PromptSchedulerLogic.pickExerciseForRollAgain("Pushups", listOf("Pushups")))
    }

    @Test
    fun planRollingSlotsRespectsWeekdaysExistingAndLoggedIds() {
        // 2026-12-04 is Friday -> Sat (5), Sun (6), Mon (7)
        val fridayMorning = millis(2026, 12, 4, 7, 30)
        val slots = PromptSchedulerLogic.planRollingSlots(
            nowMillis = fridayMorning,
            dayCount = 4,
            startHour = 8,
            endHour = 10,
            minReps = 5,
            maxReps = 10,
            activePool = listOf("Pushups", "Squats"),
            activeWeekdays = Weekday.weekdaysOnly,
            pauseRestOfToday = false,
            existingIds = setOf("workout-2026-12-4-8"),
            loggedIds = setOf("workout-2026-12-4-9"),
            zoneId = utc,
            minuteProvider = { 5 },
            exerciseProvider = { it.first() },
            repsProvider = { it.first }
        )

        assertEquals(
            listOf(
                "workout-2026-12-4-10",
                "workout-2026-12-7-8",
                "workout-2026-12-7-9",
                "workout-2026-12-7-10"
            ),
            slots.map { it.identifier }
        )
        assertTrue(slots.all { it.reps == 5 && it.exercise == "Pushups" })
    }

    @Test
    fun planRollingSlotsSkipsTodayWhenPaused() {
        val fridayMorning = millis(2026, 12, 4, 7, 30)
        val slots = PromptSchedulerLogic.planRollingSlots(
            nowMillis = fridayMorning,
            dayCount = 2,
            startHour = 8,
            endHour = 9,
            minReps = 6,
            maxReps = 12,
            activePool = listOf("Squats"),
            activeWeekdays = Weekday.allDays,
            pauseRestOfToday = true,
            zoneId = utc,
            minuteProvider = { 10 },
            exerciseProvider = { it.first() },
            repsProvider = { it.last }
        )

        assertEquals(listOf("workout-2026-12-5-8", "workout-2026-12-5-9"), slots.map { it.identifier })
        assertTrue(slots.all { it.reps == 12 })
    }

    // MARK: - ExerciseCatalog Tests

    @Test
    fun exerciseCatalogMergesCustomExercisesWithoutDuplicates() {
        val custom = listOf(
            CustomExercise(name = "Pull-ups", unitLabel = "reps", colorKey = "pink"),
            CustomExercise(name = "Plank", unitLabel = "sec", colorKey = "teal"),
            CustomExercise(name = "Pushups", unitLabel = "reps", colorKey = "blue") // duplicate ignored
        )
        val names = ExerciseCatalog.allNames(custom)
        assertEquals(7, names.size)
        assertEquals("sec", ExerciseCatalog.unitLabel("Plank", custom))
        assertEquals("pink", ExerciseCatalog.colorKey("Pull-ups", custom))
    }

    // MARK: - HealthWorkoutCalculator Tests

    @Test
    fun consolidatedWorkoutComputesDurationCaloriesAndBreakdown() {
        val day = millis(2026, 12, 10, 15)
        val logs = listOf(
            WorkoutLog(exercise = "Pushups", reps = 10, timestampMillis = millis(2026, 12, 10, 9)),
            WorkoutLog(exercise = "Squats", reps = 15, timestampMillis = millis(2026, 12, 10, 11)),
            WorkoutLog(exercise = "Burpees", reps = 10, timestampMillis = millis(2026, 12, 10, 14)),
            WorkoutLog(exercise = "Pushups", reps = 12, timestampMillis = millis(2026, 12, 9, 10))
        )

        val summary = HealthWorkoutCalculator.summarize(
            logs = logs,
            bodyMassKg = 80.0,
            referenceMillis = day,
            zoneId = utc
        )

        assertNotNull(summary)
        summary!!
        assertEquals("2026-12-10", summary.dayKey)
        assertEquals(3, summary.setCount)
        assertEquals(35, summary.totalReps)
        assertEquals(3, summary.durationMinutes)
        assertFalse(summary.isCardioMajority)
        assertEquals("Squats: 15, Burpees: 10, Pushups: 10", summary.breakdownText)
        assertEquals(25.3, summary.totalActiveKilocalories, 0.1)
    }

    @Test
    fun consolidatedWorkoutDetectsCardioMajority() {
        val day = millis(2026, 12, 10, 12)
        val logs = listOf(
            WorkoutLog(exercise = "Burpees", reps = 10, timestampMillis = millis(2026, 12, 10, 9)),
            WorkoutLog(exercise = "Jumping Jacks", reps = 30, timestampMillis = millis(2026, 12, 10, 10)),
            WorkoutLog(exercise = "Pushups", reps = 10, timestampMillis = millis(2026, 12, 10, 11))
        )

        val summary = HealthWorkoutCalculator.summarize(logs = logs, referenceMillis = day, zoneId = utc)
        assertNotNull(summary)
        assertTrue(summary!!.isCardioMajority)
        assertEquals(210L, summary.totalDurationSeconds)
    }

    @Test
    fun consolidatedWorkoutReturnsNullWhenEmptyAndClampsMidnight() {
        val midnight = millis(2026, 12, 10, 0, 0, 0)
        assertNull(HealthWorkoutCalculator.summarize(emptyList(), referenceMillis = midnight, zoneId = utc))

        val earlyLog = WorkoutLog(exercise = "Pushups", reps = 10, timestampMillis = millis(2026, 12, 10, 0, 0, 10))
        val summary = HealthWorkoutCalculator.summarize(listOf(earlyLog), referenceMillis = midnight, zoneId = utc)
        assertNotNull(summary)
        assertEquals(60L, summary!!.endInstant.epochSecond - summary.startInstant.epochSecond)
        assertEquals(
            summary.startInstant.atZone(utc).toLocalDate(),
            summary.endInstant.atZone(utc).toLocalDate()
        )
    }
}
