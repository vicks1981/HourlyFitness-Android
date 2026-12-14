package com.hourlyfitness.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.hourlyfitness.app.model.WorkoutLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, zero-annotation-processor ACID SQLite store for WorkoutLog entries.
 */
class WorkoutDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    private val _logs = MutableStateFlow<List<WorkoutLog>>(emptyList())
    val logs: StateFlow<List<WorkoutLog>> = _logs.asStateFlow()

    init {
        refreshFromDisk()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_LOGS (
                $COL_ID TEXT PRIMARY KEY NOT NULL,
                $COL_EXERCISE TEXT NOT NULL,
                $COL_REPS INTEGER NOT NULL,
                $COL_TIMESTAMP INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_workout_logs_timestamp ON $TABLE_LOGS ($COL_TIMESTAMP DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Initial v1 schema
    }

    @Synchronized
    fun insert(log: WorkoutLog) {
        val values = ContentValues().apply {
            put(COL_ID, log.id)
            put(COL_EXERCISE, log.exercise)
            put(COL_REPS, log.reps)
            put(COL_TIMESTAMP, log.timestampMillis)
        }
        writableDatabase.insertWithOnConflict(TABLE_LOGS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        refreshFromDisk()
    }

    @Synchronized
    fun deleteById(id: String) {
        writableDatabase.delete(TABLE_LOGS, "$COL_ID = ?", arrayOf(id))
        refreshFromDisk()
    }

    @Synchronized
    fun getAllSync(): List<WorkoutLog> {
        val list = mutableListOf<WorkoutLog>()
        readableDatabase.query(
            TABLE_LOGS,
            arrayOf(COL_ID, COL_EXERCISE, COL_REPS, COL_TIMESTAMP),
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    WorkoutLog(
                        id = cursor.getString(0),
                        exercise = cursor.getString(1),
                        reps = cursor.getInt(2),
                        timestampMillis = cursor.getLong(3)
                    )
                )
            }
        }
        return list
    }

    @Synchronized
    fun refreshFromDisk() {
        _logs.value = getAllSync()
    }

    companion object {
        private const val DB_NAME = "hourly_fitness.db"
        private const val DB_VERSION = 1
        private const val TABLE_LOGS = "workout_logs"
        private const val COL_ID = "id"
        private const val COL_EXERCISE = "exercise"
        private const val COL_REPS = "reps"
        private const val COL_TIMESTAMP = "timestamp_millis"
    }
}
