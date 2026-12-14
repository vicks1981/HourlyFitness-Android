package com.hourlyfitness.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hourlyfitness.app.billing.BillingUiState
import com.hourlyfitness.app.domain.PromptSchedulerLogic
import com.hourlyfitness.app.domain.StreakCalculator
import com.hourlyfitness.app.health.HealthSyncState
import com.hourlyfitness.app.model.ExerciseCatalog
import com.hourlyfitness.app.model.PlannedPromptSlot
import com.hourlyfitness.app.model.TimeframeTab
import com.hourlyfitness.app.model.UserSettings
import com.hourlyfitness.app.model.WorkoutLog
import com.hourlyfitness.app.widget.HourlyFitnessWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app: HourlyFitnessApp = application as HourlyFitnessApp

    val logs: StateFlow<List<WorkoutLog>> = app.database.logs
    val settings: StateFlow<UserSettings> = app.settingsRepo.settings
    val healthState: StateFlow<HealthSyncState> = app.healthConnect.state
    val billingState: StateFlow<BillingUiState> = app.billing.state

    private val _selectedTab = MutableStateFlow(TimeframeTab.TODAY)
    val selectedTab: StateFlow<TimeframeTab> = _selectedTab.asStateFlow()

    private val _toastBanner = MutableStateFlow<String?>(null)
    val toastBanner: StateFlow<String?> = _toastBanner.asStateFlow()

    fun selectTab(tab: TimeframeTab) {
        _selectedTab.value = tab
    }

    fun clearBanner() {
        _toastBanner.value = null
    }

    fun refreshOnResume() {
        app.database.refreshFromDisk()
        app.healthConnect.refreshAvailability()
        if (app.settingsRepo.current.hasCompletedOnboarding) {
            app.scheduler.scheduleRollingPrompts(forceReschedule = false)
        }
        refreshWidget()
    }

    fun completeOnboarding() {
        app.settingsRepo.update { it.copy(hasCompletedOnboarding = true) }
        app.scheduler.scheduleRollingPrompts(forceReschedule = true)
        refreshWidget()
    }

    fun logManualSet(exercise: String, reps: Int) {
        if (reps <= 0) return
        viewModelScope.launch(Dispatchers.IO) {
            app.database.insert(WorkoutLog(exercise = exercise, reps = reps))
            app.healthConnect.syncTodaysWorkout()
            HourlyFitnessWidget.refreshAll(app)
        }
    }

    fun deleteLog(log: WorkoutLog) {
        viewModelScope.launch(Dispatchers.IO) {
            app.database.deleteById(log.id)
            app.healthConnect.syncTodaysWorkout()
            HourlyFitnessWidget.refreshAll(app)
        }
    }

    fun toggleExerciseEnabled(exercise: String) {
        val current = app.settingsRepo.current.enabledExercises
        val next = if (current.contains(exercise)) {
            if (current.size > 1) current - exercise else current
        } else {
            current + exercise
        }
        app.settingsRepo.update { it.copy(enabledExercises = next) }
        app.scheduler.scheduleRollingPrompts(forceReschedule = true)
        refreshWidget()
    }

    fun rollUpcomingPromptNow() {
        val currentSettings = app.settingsRepo.current
        val now = System.currentTimeMillis()
        val upcoming = currentSettings.upcomingPrompts.filter { it.fireAtMillis > now }.toMutableList()
        if (upcoming.isEmpty()) {
            app.scheduler.scheduleRollingPrompts(forceReschedule = true)
            return
        }
        val first = upcoming.first()
        val pool = ExerciseCatalog.allNames(currentSettings.customExercises)
            .filter { currentSettings.enabledExercises.contains(it) }
            .ifEmpty { ExerciseCatalog.builtInNames }
        val replacement = first.copy(
            exercise = PromptSchedulerLogic.pickExerciseForRollAgain(first.exercise, pool),
            reps = (currentSettings.minReps..maxOf(currentSettings.minReps, currentSettings.maxReps)).random()
        )
        upcoming[0] = replacement
        app.settingsRepo.saveUpcomingPrompts(upcoming)
        app.scheduler.scheduleRollingPrompts(forceReschedule = false)
        refreshWidget()
    }

    fun saveScheduleSettings(
        minReps: Int,
        maxReps: Int,
        startHour: Int,
        endHour: Int,
        dailyGoal: Int,
        activeWeekdays: Set<Int>
    ) {
        val isPro = app.billing.state.value.isProUnlocked
        app.settingsRepo.update { state ->
            state.copy(
                minReps = minReps,
                maxReps = maxOf(minReps, maxReps),
                startHour = startHour,
                endHour = maxOf(startHour, endHour),
                dailyGoalReps = dailyGoal,
                activeWeekdays = if (isPro && activeWeekdays.isNotEmpty()) activeWeekdays else state.activeWeekdays
            )
        }
        app.scheduler.scheduleRollingPrompts(forceReschedule = true)
        refreshWidget()
    }

    fun setPauseRestOfToday(paused: Boolean) {
        app.settingsRepo.setPausedToday(paused)
        app.scheduler.scheduleRollingPrompts(forceReschedule = true)
        refreshWidget()
    }

    fun setHealthConnectSyncEnabled(enabled: Boolean) {
        app.settingsRepo.update { it.copy(healthConnectSyncEnabled = enabled) }
        if (enabled) {
            syncHealthConnectNow()
        }
    }

    fun syncHealthConnectNow() {
        viewModelScope.launch(Dispatchers.IO) {
            app.healthConnect.syncTodaysWorkout()
        }
    }

    fun addCustomExercise(name: String, unitLabel: String, colorKey: String) {
        app.settingsRepo.addCustomExercise(name, unitLabel, colorKey)
        app.scheduler.scheduleRollingPrompts(forceReschedule = true)
    }

    fun removeCustomExercise(id: String) {
        app.settingsRepo.removeCustomExercise(id)
        app.scheduler.scheduleRollingPrompts(forceReschedule = true)
    }

    fun sendFiveSecondTestPrompt() {
        app.scheduler.sendFiveSecondTestPrompt()
        _toastBanner.value = "Test prompt scheduled for 5 seconds — lock screen or pull down shade to test Done / Roll Again / Skip!"
    }

    fun setDebugUnlockPro(enabled: Boolean) {
        app.billing.setDebugUnlockPro(enabled)
    }

    fun restorePurchases() {
        app.billing.restorePurchases()
    }

    fun hasNotificationPermission(): Boolean = app.scheduler.hasNotificationPermission()

    fun generateCsvExport(): String = StreakCalculator.generateCsv(app.database.getAllSync())

    fun nextUpcomingPrompt(settings: UserSettings): PlannedPromptSlot? {
        val now = System.currentTimeMillis()
        return settings.upcomingPrompts.firstOrNull { it.fireAtMillis > now }
    }

    private fun refreshWidget() {
        viewModelScope.launch(Dispatchers.IO) {
            HourlyFitnessWidget.refreshAll(app)
        }
    }
}
