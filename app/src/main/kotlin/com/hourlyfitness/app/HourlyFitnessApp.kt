package com.hourlyfitness.app

import android.app.Application
import com.hourlyfitness.app.billing.BillingManager
import com.hourlyfitness.app.data.SettingsRepository
import com.hourlyfitness.app.data.WorkoutDatabase
import com.hourlyfitness.app.health.HealthConnectManager
import com.hourlyfitness.app.notifications.HourlyNotificationScheduler

class HourlyFitnessApp : Application() {

    lateinit var database: WorkoutDatabase
        private set
    lateinit var settingsRepo: SettingsRepository
        private set
    lateinit var scheduler: HourlyNotificationScheduler
        private set
    lateinit var healthConnect: HealthConnectManager
        private set
    lateinit var billing: BillingManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = WorkoutDatabase(this)
        settingsRepo = SettingsRepository(this)
        scheduler = HourlyNotificationScheduler(this, settingsRepo)
        healthConnect = HealthConnectManager(this, database, settingsRepo)
        billing = BillingManager(this)

        scheduler.ensureNotificationChannel()
        if (settingsRepo.current.hasCompletedOnboarding) {
            scheduler.scheduleRollingPrompts(forceReschedule = false)
        }
        billing.connect()
    }
}
