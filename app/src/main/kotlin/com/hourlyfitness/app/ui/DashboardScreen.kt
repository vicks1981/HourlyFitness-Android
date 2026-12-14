package com.hourlyfitness.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hourlyfitness.app.billing.BillingUiState
import com.hourlyfitness.app.domain.StreakCalculator
import com.hourlyfitness.app.model.DailyTrendPoint
import com.hourlyfitness.app.model.ExerciseCatalog
import com.hourlyfitness.app.model.PlannedPromptSlot
import com.hourlyfitness.app.model.TimeframeTab
import com.hourlyfitness.app.model.UserSettings
import com.hourlyfitness.app.model.WorkoutLog
import com.hourlyfitness.app.ui.theme.BrandBackground
import com.hourlyfitness.app.ui.theme.BrandBlue
import com.hourlyfitness.app.ui.theme.BrandGreen
import com.hourlyfitness.app.ui.theme.BrandOrange
import com.hourlyfitness.app.ui.theme.BrandSurface
import com.hourlyfitness.app.ui.theme.BrandSurfaceVariant
import com.hourlyfitness.app.ui.theme.BrandTextSecondary
import com.hourlyfitness.app.ui.theme.exerciseColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    allLogs: List<WorkoutLog>,
    settings: UserSettings,
    selectedTab: TimeframeTab,
    billingState: BillingUiState,
    hasNotificationPermission: Boolean,
    nextPrompt: PlannedPromptSlot?,
    toastBanner: String?,
    onSelectTab: (TimeframeTab) -> Unit,
    onLogManualSet: (exercise: String, reps: Int) -> Unit,
    onDeleteLog: (WorkoutLog) -> Unit,
    onToggleExerciseEnabled: (String) -> Unit,
    onRollNextPrompt: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPaywall: () -> Unit,
    onExportCsv: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val now = System.currentTimeMillis()
    val filteredLogs = remember(allLogs, selectedTab, now) {
        StreakCalculator.filterLogs(allLogs, selectedTab, now)
    }
    val todaysLogs = remember(allLogs, now) {
        StreakCalculator.filterLogs(allLogs, TimeframeTab.TODAY, now)
    }
    val todaysTotalReps = todaysLogs.sumOf { it.reps }
    val streakDays = remember(allLogs, now) {
        StreakCalculator.activeDayStreak(allLogs.map { it.timestampMillis }, now)
    }
    val allExercises = remember(settings.customExercises) {
        ExerciseCatalog.allNames(settings.customExercises)
    }
    val totalsByExercise = remember(filteredLogs) {
        filteredLogs.groupBy { it.exercise }.mapValues { (_, list) -> list.sumOf { it.reps } }
    }
    val trendPoints = remember(allLogs, selectedTab, now) {
        val days = if (selectedTab == TimeframeTab.MONTH) 14 else 7
        StreakCalculator.dailyTrendPoints(allLogs, days, now)
    }

    var manualLogExercise by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = BrandBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBackground),
                title = {
                    Text(
                        text = "HourlyFitness",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                },
                actions = {
                    if (!billingState.isProUnlocked) {
                        TextButton(onClick = onOpenPaywall) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pro", color = BrandBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Optional notification warning banner
            if (!hasNotificationPermission) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF2D161A),
                        border = BorderStroke(1.dp, Color(0xFFFF453A).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = Color(0xFFFF453A))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Notifications Disabled", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Allow alerts to receive hourly prompts.", color = BrandTextSecondary, fontSize = 12.sp)
                            }
                            TextButton(onClick = onRequestNotificationPermission) {
                                Text("Enable", color = BrandBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (toastBanner != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BrandGreen.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrandGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(toastBanner, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = onDismissBanner) { Text("OK", color = BrandGreen) }
                        }
                    }
                }
            }

            // Segmented Timeframe Control (Today / This Week / This Month)
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BrandSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        TimeframeTab.entries.forEach { tab ->
                            val active = tab == selectedTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) BrandSurfaceVariant else Color.Transparent)
                                    .clickable { onSelectTab(tab) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.title,
                                    color = if (active) Color.White else BrandTextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Daily Goal Progress & Active Streak Card
            item {
                val goal = maxOf(1, settings.dailyGoalReps)
                val progress = (todaysTotalReps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
                val goalMet = todaysTotalReps >= goal
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BrandSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.TrackChanges,
                                    contentDescription = null,
                                    tint = if (goalMet) BrandGreen else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Today's Goal: $todaysTotalReps / $goal",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BrandOrange.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = BrandOrange,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${streakDays}d streak",
                                        color = BrandOrange,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (goalMet) BrandGreen else BrandBlue,
                            trackColor = BrandSurfaceVariant
                        )
                    }
                }
            }

            // Next Scheduled Prompt Card
            if (nextPrompt != null) {
                item {
                    val timeLabel = Instant.ofEpochMilli(nextPrompt.fireAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))
                    val unit = ExerciseCatalog.unitLabel(nextPrompt.exercise, settings.customExercises)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = BrandSurface,
                        border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                                    Text("Up Next · $timeLabel", color = BrandTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Text(
                                    text = "${nextPrompt.reps} $unit of ${nextPrompt.exercise}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = onRollNextPrompt,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(BrandSurfaceVariant)
                                ) {
                                    Icon(Icons.Rounded.Casino, contentDescription = "Roll Again", tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                                Button(
                                    onClick = { onLogManualSet(nextPrompt.exercise, nextPrompt.reps) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Done", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Exercise Totals Grid (Tap any card to log a custom set)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${selectedTab.title} Totals",
                        color = BrandTextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )

                    val totalRepsInPeriod = filteredLogs.sumOf { it.reps }
                    val cards: List<Pair<String, Int>> = allExercises.map { name ->
                        name to (totalsByExercise[name] ?: 0)
                    } + ("__TOTAL__" to totalRepsInPeriod)

                    cards.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { (name, value) ->
                                if (name == "__TOTAL__") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = BrandBlue.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.45f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "$value",
                                                color = Color.White,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Total (${filteredLogs.size} sets)",
                                                color = BrandBlue,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    val accent = exerciseColor(ExerciseCatalog.colorKey(name, settings.customExercises))
                                    Surface(
                                        onClick = { manualLogExercise = name },
                                        shape = RoundedCornerShape(16.dp),
                                        color = BrandSurface,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "$value",
                                                color = accent,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = name,
                                                color = BrandTextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Text(
                        text = "Tap any exercise card above to log a set immediately.",
                        color = BrandTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            // Breakdown Bar Chart
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Breakdown Chart", color = BrandTextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    BreakdownBarChartCard(
                        exercises = allExercises,
                        totals = totalsByExercise,
                        settings = settings
                    )
                }
            }

            // 7-Day / 14-Day Trend Chart
            item {
                val title = if (selectedTab == TimeframeTab.MONTH) "14-Day Rep Trend" else "7-Day Rep Trend"
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, color = BrandTextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    TrendChartCard(points = trendPoints, dailyGoal = settings.dailyGoalReps)
                }
            }

            // Notification Exercise Toggles
            item {
                val activeCount = allExercises.count { settings.enabledExercises.contains(it) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Notification Exercises ($activeCount/${allExercises.size})",
                        color = BrandTextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = BrandSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            allExercises.forEach { name ->
                                val accent = exerciseColor(ExerciseCatalog.colorKey(name, settings.customExercises))
                                val enabled = settings.enabledExercises.contains(name)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Text(name, color = Color.White, fontSize = 15.sp)
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { onToggleExerciseEnabled(name) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent History Header + CSV Export
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Recent Sets (${filteredLogs.size})",
                        color = BrandTextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    OutlinedButton(
                        onClick = {
                            if (billingState.isProUnlocked) onExportCsv() else onOpenPaywall()
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export CSV", fontSize = 12.sp)
                        if (!billingState.isProUnlocked) {
                            Spacer(modifier = Modifier.width(6.dp))
                            ProBadge()
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = BrandSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No sets logged for ${selectedTab.title.lowercase()} yet. Tap any exercise card above to log your first set!",
                            color = BrandTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredLogs.take(25), key = { it.id }) { log ->
                    val timeText = Instant.ofEpochMilli(log.timestampMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US))
                    val unit = ExerciseCatalog.unitLabel(log.exercise, settings.customExercises)
                    val accent = exerciseColor(ExerciseCatalog.colorKey(log.exercise, settings.customExercises))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BrandSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Column {
                                    Text("${log.reps} $unit · ${log.exercise}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(timeText, color = BrandTextSecondary, fontSize = 12.sp)
                                }
                            }
                            IconButton(onClick = { onDeleteLog(log) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = BrandTextSecondary)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    // Quick Manual Log Dialog
    manualLogExercise?.let { exercise ->
        val unit = ExerciseCatalog.unitLabel(exercise, settings.customExercises)
        var repValue by remember(exercise) { mutableFloatStateOf(settings.maxReps.toFloat()) }
        AlertDialog(
            onDismissRequest = { manualLogExercise = null },
            containerColor = BrandSurface,
            title = { Text("Log $exercise", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${repValue.roundToInt()} $unit",
                        color = BrandBlue,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = repValue,
                        onValueChange = { repValue = it },
                        valueRange = 1f..60f
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onLogManualSet(exercise, repValue.roundToInt())
                        manualLogExercise = null
                    }
                ) {
                    Text("Log Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { manualLogExercise = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BreakdownBarChartCard(
    exercises: List<String>,
    totals: Map<String, Int>,
    settings: UserSettings
) {
    val maxVal = maxOf(10, exercises.maxOfOrNull { totals[it] ?: 0 } ?: 10)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = BrandSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                exercises.forEach { name ->
                    val value = totals[name] ?: 0
                    val fraction = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val color = exerciseColor(ExerciseCatalog.colorKey(name, settings.customExercises))

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = if (value > 0) "$value" else "",
                            color = BrandTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(maxOf(6f, 112f * fraction).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(color, color.copy(alpha = 0.65f))
                                    )
                                )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                exercises.forEach { name ->
                    Text(
                        text = ExerciseCatalog.shortLabel(name),
                        color = BrandTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendChartCard(points: List<DailyTrendPoint>, dailyGoal: Int) {
    val maxVal = maxOf(dailyGoal, points.maxOfOrNull { it.totalReps } ?: dailyGoal)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = BrandSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                val count = maxOf(1, points.size)
                val gap = 8.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(6f)
                val goalY = size.height * (1f - (dailyGoal.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))

                // Dashed/subtle goal reference line
                drawLine(
                    color = BrandGreen.copy(alpha = 0.35f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 2f
                )

                points.forEachIndexed { idx, pt ->
                    val frac = (pt.totalReps.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val h = maxOf(4f, size.height * frac)
                    val x = idx * (barW + gap)
                    val color = if (pt.totalReps >= dailyGoal) BrandGreen else BrandBlue
                    drawRoundRect(
                        color = if (pt.totalReps > 0) color else BrandSurfaceVariant,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val step = if (points.size > 8) 2 else 1
                points.forEachIndexed { idx, pt ->
                    if (idx % step == 0 || idx == points.lastIndex) {
                        Text(pt.shortLabel, color = BrandTextSecondary, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
