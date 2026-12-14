package com.hourlyfitness.app.data

import android.content.Context
import android.content.SharedPreferences
import com.hourlyfitness.app.domain.StreakCalculator
import com.hourlyfitness.app.model.CustomExercise
import com.hourlyfitness.app.model.PlannedPromptSlot
import com.hourlyfitness.app.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _settings = MutableStateFlow(loadFromDisk())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    val current: UserSettings
        get() = _settings.value

    @Synchronized
    fun update(transform: (UserSettings) -> UserSettings): UserSettings {
        val updated = transform(_settings.value)
        saveToDisk(updated)
        _settings.value = updated
        return updated
    }

    fun isPausedToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return current.pauseRestOfTodayDayKey == StreakCalculator.dayKey(nowMillis)
    }

    fun setPausedToday(paused: Boolean, nowMillis: Long = System.currentTimeMillis()) {
        val key = if (paused) StreakCalculator.dayKey(nowMillis) else null
        update { it.copy(pauseRestOfTodayDayKey = key) }
    }

    fun hasAlreadyLoggedNotification(notificationId: String): Boolean {
        return current.loggedNotificationIds.contains(notificationId)
    }

    fun markNotificationLogged(notificationId: String) {
        update { state ->
            val trimmed = (state.loggedNotificationIds + notificationId).toList().takeLast(200).toSet()
            state.copy(loggedNotificationIds = trimmed)
        }
    }

    fun saveUpcomingPrompts(slots: List<PlannedPromptSlot>) {
        update { it.copy(upcomingPrompts = slots.sortedBy { s -> s.fireAtMillis }) }
    }

    fun addCustomExercise(name: String, unitLabel: String, colorKey: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        update { state ->
            val exists = state.customExercises.any { it.name.equals(clean, ignoreCase = true) }
            if (exists) return@update state
            val added = CustomExercise(name = clean, unitLabel = unitLabel, colorKey = colorKey)
            state.copy(
                customExercises = state.customExercises + added,
                enabledExercises = state.enabledExercises + clean
            )
        }
    }

    fun removeCustomExercise(id: String) {
        update { state ->
            val target = state.customExercises.firstOrNull { it.id == id }
            state.copy(
                customExercises = state.customExercises.filterNot { it.id == id },
                enabledExercises = if (target != null) state.enabledExercises - target.name else state.enabledExercises
            )
        }
    }

    private fun loadFromDisk(): UserSettings {
        val raw = prefs.getString(KEY_SETTINGS_JSON, null) ?: return UserSettings()
        return runCatching { json.decodeFromString<UserSettings>(raw) }
            .getOrDefault(UserSettings())
    }

    private fun saveToDisk(settings: UserSettings) {
        prefs.edit().putString(KEY_SETTINGS_JSON, json.encodeToString(settings)).apply()
    }

    companion object {
        private const val PREFS_NAME = "hourly_fitness_prefs"
        private const val KEY_SETTINGS_JSON = "user_settings_v1"
    }
}
