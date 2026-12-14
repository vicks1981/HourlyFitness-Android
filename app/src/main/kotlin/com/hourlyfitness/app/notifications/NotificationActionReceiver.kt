package com.hourlyfitness.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.hourlyfitness.app.HourlyFitnessApp
import com.hourlyfitness.app.domain.PromptSchedulerLogic
import com.hourlyfitness.app.model.ExerciseCatalog
import com.hourlyfitness.app.model.WorkoutLog
import com.hourlyfitness.app.widget.HourlyFitnessWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? HourlyFitnessApp ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED -> {
                        app.scheduler.scheduleRollingPrompts(forceReschedule = true)
                        HourlyFitnessWidget.refreshAll(context)
                    }

                    HourlyNotificationScheduler.ACTION_ALARM_FIRE -> {
                        val id = intent.getStringExtra(HourlyNotificationScheduler.EXTRA_NOTIFICATION_ID)
                            ?: return@launch
                        val exercise = intent.getStringExtra(HourlyNotificationScheduler.EXTRA_EXERCISE)
                            ?: "Pushups"
                        val reps = intent.getIntExtra(HourlyNotificationScheduler.EXTRA_REPS, 10)

                        if (!app.settingsRepo.hasAlreadyLoggedNotification(id)) {
                            app.scheduler.postPromptNotification(id, exercise, reps)
                        }
                        app.scheduler.scheduleRollingPrompts(forceReschedule = false)
                        HourlyFitnessWidget.refreshAll(context)
                    }

                    HourlyNotificationScheduler.ACTION_DONE -> {
                        val id = intent.getStringExtra(HourlyNotificationScheduler.EXTRA_NOTIFICATION_ID)
                            ?: return@launch
                        val exercise = intent.getStringExtra(HourlyNotificationScheduler.EXTRA_EXERCISE)
                            ?: "Pushups"
                        val reps = intent.getIntExtra(HourlyNotificationScheduler.EXTRA_REPS, 10)
                        val notifyId = intent.getIntExtra(HourlyNotificationScheduler.EXTRA_ANDROID_NOTIFY_ID, id.hashCode())

                        NotificationManagerCompat.from(context).cancel(notifyId)

                        if (!app.settingsRepo.hasAlreadyLoggedNotification(id)) {
                            app.settingsRepo.markNotificationLogged(id)
                            app.database.insert(WorkoutLog(exercise = exercise, reps = reps))
                            app.healthConnect.syncTodaysWorkout()
                        }
                        app.scheduler.scheduleRollingPrompts(forceReschedule = false)
                        HourlyFitnessWidget.refreshAll(context)
                    }

                    HourlyNotificationScheduler.ACTION_ROLL_AGAIN -> {
                        val id = intent.getStringExtra(HourlyNotificationScheduler.EXTRA_NOTIFICATION_ID)
                            ?: "reroll-${System.currentTimeMillis()}"
                        val prevExercise = intent.getStringExtra(HourlyNotificationScheduler.EXTRA_EXERCISE)
                        val notifyId = intent.getIntExtra(HourlyNotificationScheduler.EXTRA_ANDROID_NOTIFY_ID, id.hashCode())
                        NotificationManagerCompat.from(context).cancel(notifyId)

                        val settings = app.settingsRepo.current
                        val pool = ExerciseCatalog.allNames(settings.customExercises)
                            .filter { settings.enabledExercises.contains(it) }
                            .ifEmpty { ExerciseCatalog.builtInNames }
                        val nextExercise = PromptSchedulerLogic.pickExerciseForRollAgain(prevExercise, pool)
                        val nextReps = (settings.minReps..maxOf(settings.minReps, settings.maxReps)).random()

                        app.scheduler.postPromptNotification(
                            notificationId = "reroll-${System.currentTimeMillis()}",
                            exercise = nextExercise,
                            reps = nextReps
                        )
                    }

                    HourlyNotificationScheduler.ACTION_SKIP -> {
                        val id = intent.getStringExtra(HourlyNotificationScheduler.EXTRA_NOTIFICATION_ID)
                        val notifyId = intent.getIntExtra(
                            HourlyNotificationScheduler.EXTRA_ANDROID_NOTIFY_ID,
                            id?.hashCode() ?: 0
                        )
                        NotificationManagerCompat.from(context).cancel(notifyId)
                        app.scheduler.scheduleRollingPrompts(forceReschedule = false)
                        HourlyFitnessWidget.refreshAll(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
