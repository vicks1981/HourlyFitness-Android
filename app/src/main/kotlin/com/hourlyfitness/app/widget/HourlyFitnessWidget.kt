package com.hourlyfitness.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.hourlyfitness.app.HourlyFitnessApp
import com.hourlyfitness.app.MainActivity
import com.hourlyfitness.app.domain.StreakCalculator
import com.hourlyfitness.app.model.TimeframeTab
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class HourlyFitnessWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val fallback = computeSnapshot(context)

        provideContent {
            val prefs = currentState<Preferences>()
            val hasState = prefs[KEY_UPDATED_AT] != null

            val todaysReps = if (hasState) (prefs[KEY_TODAYS_REPS] ?: fallback.todaysReps) else fallback.todaysReps
            val dailyGoal = if (hasState) (prefs[KEY_DAILY_GOAL] ?: fallback.dailyGoal) else fallback.dailyGoal
            val streakDays = if (hasState) (prefs[KEY_STREAK_DAYS] ?: fallback.streakDays) else fallback.streakDays
            val nextExercise = if (hasState) prefs[KEY_NEXT_EXERCISE]?.takeIf { it.isNotEmpty() } else fallback.nextExercise
            val nextReps = if (hasState) prefs[KEY_NEXT_REPS]?.takeIf { it > 0 } else fallback.nextReps
            val nextTimeText = if (hasState) prefs[KEY_NEXT_TIME]?.takeIf { it.isNotEmpty() } else fallback.nextTimeText

            WidgetContent(
                todaysReps = todaysReps,
                dailyGoal = dailyGoal,
                streakDays = streakDays,
                nextExercise = nextExercise,
                nextReps = nextReps,
                nextTimeText = nextTimeText
            )
        }
    }

    @Composable
    private fun WidgetContent(
        todaysReps: Int,
        dailyGoal: Int,
        streakDays: Int,
        nextExercise: String?,
        nextReps: Int?,
        nextTimeText: String?
    ) {
        val safeGoal = maxOf(1, dailyGoal)
        val progress = (todaysReps.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
        val goalMet = todaysReps >= safeGoal
        val accent = if (goalMet) Color(0xFF30D158) else Color(0xFF0A84FF)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF141821))
                .cornerRadius(20.dp)
                .clickable(actionStartActivity<MainActivity>())
                .padding(14.dp),
            verticalAlignment = Alignment.Vertical.Top
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "$todaysReps",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = " / $safeGoal",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF9AA4B2)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "🔥 ${streakDays}d",
                    style = TextStyle(
                        color = ColorProvider(if (streakDays > 0) Color(0xFFFF9F0A) else Color(0xFF9AA4B2)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            LinearProgressIndicator(
                progress = progress,
                modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                color = ColorProvider(accent),
                backgroundColor = ColorProvider(Color(0xFF273042))
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            if (nextExercise != null && nextReps != null) {
                Text(
                    text = "Next: $nextReps $nextExercise",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                if (nextTimeText != null) {
                    Text(
                        text = nextTimeText,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF9AA4B2)),
                            fontSize = 11.sp
                        )
                    )
                }
            } else {
                Text(
                    text = if (goalMet) "Daily Goal Met!" else "Tap to log a set",
                    style = TextStyle(
                        color = ColorProvider(if (goalMet) Color(0xFF30D158) else Color(0xFF9AA4B2)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }

    private data class Snapshot(
        val todaysReps: Int,
        val dailyGoal: Int,
        val streakDays: Int,
        val nextExercise: String?,
        val nextReps: Int?,
        val nextTimeText: String?
    )

    companion object {
        private val KEY_TODAYS_REPS = intPreferencesKey("todays_reps")
        private val KEY_DAILY_GOAL = intPreferencesKey("daily_goal")
        private val KEY_STREAK_DAYS = intPreferencesKey("streak_days")
        private val KEY_NEXT_EXERCISE = stringPreferencesKey("next_exercise")
        private val KEY_NEXT_REPS = intPreferencesKey("next_reps")
        private val KEY_NEXT_TIME = stringPreferencesKey("next_time")
        private val KEY_UPDATED_AT = longPreferencesKey("updated_at")

        private fun computeSnapshot(context: Context): Snapshot {
            val app = context.applicationContext as? HourlyFitnessApp
            val allLogs = app?.database?.getAllSync().orEmpty()
            val settings = app?.settingsRepo?.current
            val now = System.currentTimeMillis()

            val todaysReps = StreakCalculator.filterLogs(allLogs, TimeframeTab.TODAY, now).sumOf { it.reps }
            val dailyGoal = maxOf(1, settings?.dailyGoalReps ?: 100)
            val streak = StreakCalculator.activeDayStreak(allLogs.map { it.timestampMillis }, now)
            val nextPrompt = settings?.upcomingPrompts?.firstOrNull { it.fireAtMillis > now }
            val timeText = nextPrompt?.let {
                Instant.ofEpochMilli(it.fireAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))
            }

            return Snapshot(
                todaysReps = todaysReps,
                dailyGoal = dailyGoal,
                streakDays = streak,
                nextExercise = nextPrompt?.exercise,
                nextReps = nextPrompt?.reps,
                nextTimeText = timeText
            )
        }

        /**
         * Writes fresh snapshot into Glance Preferences state so Jetpack Glance always recomposes
         * and pushes new RemoteViews immediately on every logged/deleted set.
         */
        suspend fun refreshAll(context: Context) {
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(HourlyFitnessWidget::class.java)
                if (ids.isEmpty()) return

                val snapshot = computeSnapshot(context)
                val widget = HourlyFitnessWidget()
                val now = System.currentTimeMillis()

                ids.forEach { glanceId ->
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[KEY_TODAYS_REPS] = snapshot.todaysReps
                            this[KEY_DAILY_GOAL] = snapshot.dailyGoal
                            this[KEY_STREAK_DAYS] = snapshot.streakDays
                            this[KEY_NEXT_EXERCISE] = snapshot.nextExercise.orEmpty()
                            this[KEY_NEXT_REPS] = snapshot.nextReps ?: 0
                            this[KEY_NEXT_TIME] = snapshot.nextTimeText.orEmpty()
                            this[KEY_UPDATED_AT] = now
                        }
                    }
                    widget.update(context, glanceId)
                }
            }
        }
    }
}

class HourlyFitnessWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HourlyFitnessWidget()
}
