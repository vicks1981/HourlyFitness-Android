package com.hourlyfitness.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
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

    override suspend fun provideGlance(context: Context, id: GlanceId) {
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

        provideContent {
            WidgetContent(
                todaysReps = todaysReps,
                dailyGoal = dailyGoal,
                streakDays = streak,
                nextExercise = nextPrompt?.exercise,
                nextReps = nextPrompt?.reps,
                nextTimeText = timeText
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
        val progress = (todaysReps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
        val goalMet = todaysReps >= dailyGoal
        val accent = if (goalMet) Color(0xFF34C759) else Color(0xFF0A84FF)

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
                    text = " / $dailyGoal",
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
                        color = ColorProvider(if (goalMet) Color(0xFF34C759) else Color(0xFF9AA4B2)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching { HourlyFitnessWidget().updateAll(context) }
        }
    }
}

class HourlyFitnessWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HourlyFitnessWidget()
}
