package com.hourlyfitness.app.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import com.hourlyfitness.app.data.SettingsRepository
import com.hourlyfitness.app.data.WorkoutDatabase
import com.hourlyfitness.app.domain.HealthWorkoutCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId

enum class HealthConnectAvailability {
    AVAILABLE,
    NEEDS_UPDATE_OR_INSTALL,
    UNAVAILABLE
}

data class HealthSyncState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val isSyncing: Boolean = false,
    val lastSyncSummary: String? = null,
    val lastError: String? = null
)

class HealthConnectManager(
    private val context: Context,
    private val database: WorkoutDatabase,
    private val settingsRepo: SettingsRepository
) {
    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

        val requiredPermissions: Set<String> = setOf(
            HealthPermission.getWritePermission(ExerciseSessionRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(WeightRecord::class)
        )
    }

    private val syncMutex = Mutex()

    private val _state = MutableStateFlow(HealthSyncState(availability = checkAvailability()))
    val state: StateFlow<HealthSyncState> = _state.asStateFlow()

    fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.NEEDS_UPDATE_OR_INSTALL
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun refreshAvailability() {
        _state.value = _state.value.copy(availability = checkAvailability())
    }

    suspend fun hasAllPermissions(): Boolean {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return false
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        }.getOrDefault(false)
    }

    /**
     * Upserts ONE consolidated daily ExerciseSessionRecord + ActiveCaloriesBurnedRecord
     * using deterministic clientRecordId ("hourlyfitness-day-YYYY-MM-DD") so Health Connect
     * updates in-place with zero feed clutter and zero double-counting.
     */
    suspend fun syncTodaysWorkout(referenceMillis: Long = System.currentTimeMillis()) {
        if (!settingsRepo.current.healthConnectSyncEnabled) return
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return

        syncMutex.withLock {
            _state.value = _state.value.copy(isSyncing = true, lastError = null)
            try {
                val client = HealthConnectClient.getOrCreate(context)
                val granted = client.permissionController.getGrantedPermissions()
                val canWriteExercise = granted.contains(HealthPermission.getWritePermission(ExerciseSessionRecord::class))
                if (!canWriteExercise) {
                    _state.value = _state.value.copy(
                        isSyncing = false,
                        lastError = "Grant Health Connect permissions to sync daily workouts."
                    )
                    return
                }

                val canWriteCalories = granted.contains(HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class))
                val canReadWeight = granted.contains(HealthPermission.getReadPermission(WeightRecord::class))
                val bodyMassKg = if (canReadWeight) {
                    fetchLatestWeightKg(client) ?: HealthWorkoutCalculator.DEFAULT_BODY_MASS_KG
                } else {
                    HealthWorkoutCalculator.DEFAULT_BODY_MASS_KG
                }

                val zone = ZoneId.systemDefault()
                val summary = HealthWorkoutCalculator.summarize(
                    logs = database.getAllSync(),
                    customExercises = settingsRepo.current.customExercises,
                    bodyMassKg = bodyMassKg,
                    referenceMillis = referenceMillis,
                    zoneId = zone
                )

                val dayKey = summary?.dayKey
                    ?: Instant.ofEpochMilli(referenceMillis).atZone(zone).toLocalDate().toString()
                val sessionClientId = "hourlyfitness-session-$dayKey"
                val caloriesClientId = "hourlyfitness-calories-$dayKey"

                if (summary == null) {
                    client.deleteRecords(
                        ExerciseSessionRecord::class,
                        recordIdsList = emptyList(),
                        clientRecordIdsList = listOf(sessionClientId)
                    )
                    if (canWriteCalories) {
                        client.deleteRecords(
                            ActiveCaloriesBurnedRecord::class,
                            recordIdsList = emptyList(),
                            clientRecordIdsList = listOf(caloriesClientId)
                        )
                    }
                    _state.value = _state.value.copy(
                        isSyncing = false,
                        lastSyncSummary = "No sets logged today."
                    )
                    return
                }

                val version = System.currentTimeMillis()
                val offset = zone.rules.getOffset(summary.startInstant)
                val exerciseType = if (summary.isCardioMajority) {
                    ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
                } else {
                    ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
                }

                val sessionRecord = ExerciseSessionRecord(
                    startTime = summary.startInstant,
                    startZoneOffset = offset,
                    endTime = summary.endInstant,
                    endZoneOffset = offset,
                    exerciseType = exerciseType,
                    title = "HourlyFitness (${summary.totalReps} reps)",
                    notes = "Sets: ${summary.setCount} · ${summary.breakdownText}",
                    metadata = Metadata.activelyRecorded(
                        device = Device(type = Device.TYPE_PHONE),
                        clientRecordId = sessionClientId,
                        clientRecordVersion = version
                    )
                )

                val recordsToInsert = mutableListOf<androidx.health.connect.client.records.Record>(sessionRecord)

                if (canWriteCalories) {
                    recordsToInsert.add(
                        ActiveCaloriesBurnedRecord(
                            startTime = summary.startInstant,
                            startZoneOffset = offset,
                            endTime = summary.endInstant,
                            endZoneOffset = offset,
                            energy = Energy.kilocalories(summary.totalActiveKilocalories),
                            metadata = Metadata.activelyRecorded(
                                device = Device(type = Device.TYPE_PHONE),
                                clientRecordId = caloriesClientId,
                                clientRecordVersion = version
                            )
                        )
                    )
                }

                client.insertRecords(recordsToInsert)
                _state.value = _state.value.copy(
                    isSyncing = false,
                    lastSyncSummary = summary.formattedSummary,
                    lastError = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isSyncing = false,
                    lastError = e.localizedMessage ?: "Health Connect sync failed."
                )
            }
        }
    }

    private suspend fun fetchLatestWeightKg(client: HealthConnectClient): Double? {
        return runCatching {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.before(Instant.now()),
                    ascendingOrder = false,
                    pageSize = 1
                )
            )
            response.records.firstOrNull()?.weight?.inKilograms?.takeIf { it > 0.0 }
        }.getOrNull()
    }
}
