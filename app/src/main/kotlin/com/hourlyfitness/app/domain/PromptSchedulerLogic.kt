package com.hourlyfitness.app.domain

import com.hourlyfitness.app.model.PlannedPromptSlot
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random

object PromptSchedulerLogic {

    fun pickExerciseForRollAgain(
        excluding: String?,
        activePool: List<String>,
        random: Random = Random.Default
    ): String {
        if (activePool.isEmpty()) return "Pushups"
        if (activePool.size == 1) return activePool.first()
        val filtered = if (excluding != null) {
            activePool.filterNot { it.equals(excluding, ignoreCase = true) }
        } else {
            activePool
        }
        val candidates = filtered.ifEmpty { activePool }
        return candidates[random.nextInt(candidates.size)]
    }

    fun slotIdentifier(year: Int, month: Int, day: Int, hour: Int): String =
        "workout-$year-$month-$day-$hour"

    fun planRollingSlots(
        nowMillis: Long,
        dayCount: Int = 3,
        startHour: Int,
        endHour: Int,
        minReps: Int,
        maxReps: Int,
        activePool: List<String>,
        activeWeekdays: Set<Int>,
        pauseRestOfToday: Boolean,
        existingIds: Set<String> = emptySet(),
        loggedIds: Set<String> = emptySet(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        minuteProvider: () -> Int = { Random.nextInt(0, 16) },
        exerciseProvider: (List<String>) -> String = { pool -> pool[Random.nextInt(pool.size)] },
        repsProvider: (IntRange) -> Int = { range -> Random.nextInt(range.first, range.last + 1) }
    ): List<PlannedPromptSlot> {
        if (activePool.isEmpty() || activeWeekdays.isEmpty()) return emptyList()
        val safeStart = startHour.coerceIn(0, 23)
        val safeEnd = endHour.coerceIn(safeStart, 23)
        val safeMinReps = maxOf(1, minReps)
        val safeMaxReps = maxOf(safeMinReps, maxReps)
        val repRange = safeMinReps..safeMaxReps

        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZoned.toLocalDate()
        val results = mutableListOf<PlannedPromptSlot>()

        for (dayOffset in 0 until maxOf(1, dayCount)) {
            if (dayOffset == 0 && pauseRestOfToday) continue

            val date = today.plusDays(dayOffset.toLong())
            if (!activeWeekdays.contains(date.dayOfWeek.value)) continue

            for (hour in safeStart..safeEnd) {
                val id = slotIdentifier(date.year, date.monthValue, date.dayOfMonth, hour)
                if (existingIds.contains(id) || loggedIds.contains(id)) continue

                val minute = minuteProvider().coerceIn(0, 59)
                val fireZoned = date.atTime(hour, minute).atZone(zoneId)
                val fireMillis = fireZoned.toInstant().toEpochMilli()
                if (fireMillis <= nowMillis) continue

                results.add(
                    PlannedPromptSlot(
                        identifier = id,
                        exercise = exerciseProvider(activePool),
                        reps = repsProvider(repRange),
                        fireAtMillis = fireMillis
                    )
                )
            }
        }
        return results
    }
}
