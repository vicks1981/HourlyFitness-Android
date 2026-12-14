package com.hourlyfitness.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hourlyfitness.app.MainActivity
import com.hourlyfitness.app.R
import com.hourlyfitness.app.data.SettingsRepository
import com.hourlyfitness.app.domain.PromptSchedulerLogic
import com.hourlyfitness.app.model.ExerciseCatalog
import com.hourlyfitness.app.model.PlannedPromptSlot

class HourlyNotificationScheduler(
    private val context: Context,
    private val settingsRepo: SettingsRepository
) {
    companion object {
        const val CHANNEL_PROMPTS = "hourly_fitness_prompts"
        const val ACTION_ALARM_FIRE = "com.hourlyfitness.app.ACTION_ALARM_FIRE"
        const val ACTION_DONE = "com.hourlyfitness.app.ACTION_DONE"
        const val ACTION_ROLL_AGAIN = "com.hourlyfitness.app.ACTION_ROLL_AGAIN"
        const val ACTION_SKIP = "com.hourlyfitness.app.ACTION_SKIP"

        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_EXERCISE = "extra_exercise"
        const val EXTRA_REPS = "extra_reps"
        const val EXTRA_ANDROID_NOTIFY_ID = "extra_android_notify_id"

        private const val MAX_SCHEDULED_ALARMS = 36
    }

    fun ensureNotificationChannel() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_PROMPTS,
            "Hourly Exercise Prompts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Hourly randomized bodyweight micro-workout reminders with one-tap Done, Roll Again, and Skip actions."
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun scheduleRollingPrompts(forceReschedule: Boolean = false) {
        ensureNotificationChannel()
        val settings = settingsRepo.current
        val now = System.currentTimeMillis()
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return

        // Cancel stale or all alarms when reshuffling
        val priorSlots = settings.upcomingPrompts
        if (forceReschedule) {
            priorSlots.forEach { cancelAlarm(alarmManager, it.identifier) }
        }

        val stillFutureExisting = if (forceReschedule) {
            emptyList()
        } else {
            priorSlots.filter {
                it.fireAtMillis > now && !settings.loggedNotificationIds.contains(it.identifier)
            }
        }

        val activePool = ExerciseCatalog.allNames(settings.customExercises)
            .filter { settings.enabledExercises.contains(it) }
            .ifEmpty { ExerciseCatalog.builtInNames }

        val newlyPlanned = PromptSchedulerLogic.planRollingSlots(
            nowMillis = now,
            dayCount = 3,
            startHour = settings.startHour,
            endHour = settings.endHour,
            minReps = settings.minReps,
            maxReps = settings.maxReps,
            activePool = activePool,
            activeWeekdays = settings.activeWeekdays,
            pauseRestOfToday = settingsRepo.isPausedToday(now),
            existingIds = stillFutureExisting.map { it.identifier }.toSet(),
            loggedIds = settings.loggedNotificationIds
        )

        val combined = (stillFutureExisting + newlyPlanned)
            .sortedBy { it.fireAtMillis }
            .take(MAX_SCHEDULED_ALARMS)

        combined.forEach { slot -> scheduleAlarm(alarmManager, slot) }
        settingsRepo.saveUpcomingPrompts(combined)
    }

    fun sendFiveSecondTestPrompt() {
        ensureNotificationChannel()
        val settings = settingsRepo.current
        val activePool = ExerciseCatalog.allNames(settings.customExercises)
            .filter { settings.enabledExercises.contains(it) }
            .ifEmpty { ExerciseCatalog.builtInNames }
        val exercise = activePool.random()
        val reps = (settings.minReps..maxOf(settings.minReps, settings.maxReps)).random()
        val testSlot = PlannedPromptSlot(
            identifier = "test-${System.currentTimeMillis()}",
            exercise = exercise,
            reps = reps,
            fireAtMillis = System.currentTimeMillis() + 5_000L
        )
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        scheduleAlarm(alarmManager, testSlot)
    }

    fun postPromptNotification(notificationId: String, exercise: String, reps: Int) {
        ensureNotificationChannel()
        if (!hasNotificationPermission()) return

        val unit = ExerciseCatalog.unitLabel(exercise, settingsRepo.current.customExercises)
        val androidNotifyId = notificationId.hashCode()

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            androidNotifyId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun actionPending(action: String, salt: Int): PendingIntent {
            val intent = Intent(context, NotificationActionReceiver::class.java).apply {
                this.action = action
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_EXERCISE, exercise)
                putExtra(EXTRA_REPS, reps)
                putExtra(EXTRA_ANDROID_NOTIFY_ID, androidNotifyId)
            }
            return PendingIntent.getBroadcast(
                context,
                androidNotifyId * 31 + salt,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_PROMPTS)
            .setSmallIcon(R.drawable.ic_stat_fitness)
            .setContentTitle("Hourly Movement")
            .setContentText("Time for $reps $unit of $exercise! Tap Done when finished.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Time for $reps $unit of $exercise! Tap Done when finished, or Roll Again for a different movement.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, "Done", actionPending(ACTION_DONE, 1))
            .addAction(0, "Roll Again", actionPending(ACTION_ROLL_AGAIN, 2))
            .addAction(0, "Skip", actionPending(ACTION_SKIP, 3))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(androidNotifyId, notification)
        }
    }

    private fun scheduleAlarm(alarmManager: AlarmManager, slot: PlannedPromptSlot) {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_ALARM_FIRE
            putExtra(EXTRA_NOTIFICATION_ID, slot.identifier)
            putExtra(EXTRA_EXERCISE, slot.exercise)
            putExtra(EXTRA_REPS, slot.reps)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            slot.identifier.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, slot.fireAtMillis, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, slot.fireAtMillis, pending)
        }
    }

    private fun cancelAlarm(alarmManager: AlarmManager, identifier: String) {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_ALARM_FIRE
        }
        val pending = PendingIntent.getBroadcast(
            context,
            identifier.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }
}
