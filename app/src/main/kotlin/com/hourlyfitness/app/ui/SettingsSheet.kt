package com.hourlyfitness.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hourlyfitness.app.BuildConfig
import com.hourlyfitness.app.billing.BillingUiState
import com.hourlyfitness.app.domain.StreakCalculator
import com.hourlyfitness.app.health.HealthConnectAvailability
import com.hourlyfitness.app.health.HealthConnectManager
import com.hourlyfitness.app.health.HealthSyncState
import com.hourlyfitness.app.model.UserSettings
import com.hourlyfitness.app.model.Weekday
import com.hourlyfitness.app.ui.theme.BrandBackground
import com.hourlyfitness.app.ui.theme.BrandBlue
import com.hourlyfitness.app.ui.theme.BrandGreen
import com.hourlyfitness.app.ui.theme.BrandPurple
import com.hourlyfitness.app.ui.theme.BrandSurface
import com.hourlyfitness.app.ui.theme.BrandSurfaceVariant
import com.hourlyfitness.app.ui.theme.BrandTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: UserSettings,
    isPausedToday: Boolean,
    billingState: BillingUiState,
    healthState: HealthSyncState,
    onSaveSchedule: (minReps: Int, maxReps: Int, startHour: Int, endHour: Int, dailyGoal: Int, activeWeekdays: Set<Int>) -> Unit,
    onTogglePauseToday: (Boolean) -> Unit,
    onToggleHealthSync: (Boolean) -> Unit,
    onSyncHealthNow: () -> Unit,
    onOpenCustomExercises: () -> Unit,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onSendTestAlert: () -> Unit,
    onToggleDebugPro: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var minReps by remember(settings) { mutableIntStateOf(settings.minReps) }
    var maxReps by remember(settings) { mutableIntStateOf(settings.maxReps) }
    var startHour by remember(settings) { mutableIntStateOf(settings.startHour) }
    var endHour by remember(settings) { mutableIntStateOf(settings.endHour) }
    var dailyGoal by remember(settings) { mutableIntStateOf(settings.dailyGoalReps) }
    var selectedDays by remember(settings) { mutableStateOf(settings.activeWeekdays) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BrandBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = BrandTextSecondary) }
                Text("Schedule & Settings", style = MaterialTheme.typography.titleMedium, color = Color.White)
                TextButton(
                    onClick = {
                        onSaveSchedule(minReps, maxReps, startHour, endHour, dailyGoal, selectedDays)
                        onDismiss()
                    }
                ) {
                    Text("Save", color = BrandBlue, fontWeight = FontWeight.Bold)
                }
            }

            // Rep Range Section
            SettingsSectionCard(title = "Hourly Prompt Rep Range") {
                StepperRow("Min Reps per Prompt", "$minReps") { delta ->
                    minReps = (minReps + delta).coerceIn(1, 40)
                    if (maxReps < minReps) maxReps = minReps
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                StepperRow("Max Reps per Prompt", "$maxReps") { delta ->
                    maxReps = (maxReps + delta).coerceIn(minReps, 50)
                }
            }

            // Active Schedule Section
            SettingsSectionCard(title = "Active Schedule") {
                StepperRow("Start Hour", StreakCalculator.formatHourClock(startHour)) { delta ->
                    startHour = (startHour + delta).coerceIn(5, 18)
                    if (endHour < startHour) endHour = startHour
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                StepperRow("End Hour", StreakCalculator.formatHourClock(endHour)) { delta ->
                    endHour = (endHour + delta).coerceIn(startHour, 22)
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Days", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        if (!billingState.isProUnlocked) ProBadge()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Weekday.entries.forEach { day ->
                            val isOn = selectedDays.contains(day.isoDay)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isOn) BrandBlue else BrandSurfaceVariant)
                                    .clickable {
                                        if (!billingState.isProUnlocked) {
                                            onOpenPaywall()
                                        } else if (isOn) {
                                            if (selectedDays.size > 1) selectedDays = selectedDays - day.isoDay
                                        } else {
                                            selectedDays = selectedDays + day.isoDay
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.shortSymbol,
                                    color = if (isOn) Color.White else BrandTextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    if (billingState.isProUnlocked) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { selectedDays = Weekday.weekdaysOnly },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Weekdays (Mon–Fri)", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { selectedDays = Weekday.allDays },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Every Day", fontSize = 12.sp)
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pause Prompts for Rest of Today", color = Color.White, fontSize = 14.sp)
                    Switch(checked = isPausedToday, onCheckedChange = onTogglePauseToday)
                }
            }

            // Daily Goal Section
            SettingsSectionCard(title = "Daily Goal") {
                StepperRow("Daily Target", "$dailyGoal reps") { delta ->
                    dailyGoal = (dailyGoal + delta * 10).coerceIn(20, 400)
                }
            }

            // Pro Integrations (Health Connect + Custom Exercises)
            SettingsSectionCard(title = "Integrations & Customization") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                        Text("Sync to Health Connect", color = Color.White, fontSize = 14.sp)
                        if (!billingState.isProUnlocked) ProBadge()
                    }
                    Switch(
                        checked = settings.healthConnectSyncEnabled && billingState.isProUnlocked,
                        onCheckedChange = { enabled ->
                            if (!billingState.isProUnlocked) {
                                onOpenPaywall()
                            } else {
                                onToggleHealthSync(enabled)
                            }
                        }
                    )
                }

                if (healthState.availability == HealthConnectAvailability.NEEDS_UPDATE_OR_INSTALL) {
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("market://details?id=${HealthConnectManager.PROVIDER_PACKAGE_NAME}")
                                    )
                                )
                            }
                        }
                    ) {
                        Text("Install Health Connect from Google Play", color = BrandBlue, fontSize = 13.sp)
                    }
                } else if (settings.healthConnectSyncEnabled && billingState.isProUnlocked) {
                    OutlinedButton(
                        onClick = onSyncHealthNow,
                        enabled = !healthState.isSyncing,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(if (healthState.isSyncing) "Syncing…" else "Sync Today to Health Connect Now")
                    }
                }

                val healthFooter = healthState.lastError
                    ?: healthState.lastSyncSummary?.let { "$it · Consolidates today's sets into one clean workout." }
                    ?: "Consolidates today's completed sets into one daily workout with active calories and exercise minutes."
                Text(
                    text = healthFooter,
                    fontSize = 12.sp,
                    color = if (healthState.lastError != null) Color(0xFFFF6961) else BrandTextSecondary
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (billingState.isProUnlocked) onOpenCustomExercises() else onOpenPaywall()
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Manage Custom Exercises (${settings.customExercises.size})",
                            color = BrandBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!billingState.isProUnlocked) ProBadge()
                }
            }

            // HourlyFitness Pro Section
            SettingsSectionCard(title = "HourlyFitness Pro") {
                if (billingState.isProUnlocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BrandGreen)
                        Text("HourlyFitness Pro Active", color = BrandGreen, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Button(
                        onClick = onOpenPaywall,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Upgrade to HourlyFitness Pro", fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(onClick = onRestorePurchases) {
                    Text("Restore Purchases", color = BrandBlue)
                }

                if (BuildConfig.DEBUG) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Debug: Preview Pro Unlocked", color = BrandPurple, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Switch(checked = billingState.debugUnlockPro, onCheckedChange = onToggleDebugPro)
                    }
                }
            }

            // Diagnostics
            SettingsSectionCard(title = "Diagnostics") {
                OutlinedButton(
                    onClick = onSendTestAlert,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Send 5-Second Test Prompt")
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = BrandTextSecondary,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = BrandSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onStep: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(label, color = Color.White, fontSize = 14.sp)
            Text(valueText, color = BrandBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onStep(-1) },
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrandSurfaceVariant)
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = Color.White)
            }
            IconButton(
                onClick = { onStep(1) },
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrandSurfaceVariant)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = Color.White)
            }
        }
    }
}

@Composable
fun ProBadge() {
    Surface(
        shape = RoundedCornerShape(50),
        color = BrandBlue.copy(alpha = 0.18f)
    ) {
        Text(
            text = "PRO",
            color = BrandBlue,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
