package com.hourlyfitness.app

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.health.connect.client.PermissionController
import com.hourlyfitness.app.health.HealthConnectManager
import com.hourlyfitness.app.ui.CustomExercisesDialog
import com.hourlyfitness.app.ui.DashboardScreen
import com.hourlyfitness.app.ui.OnboardingScreen
import com.hourlyfitness.app.ui.PaywallSheet
import com.hourlyfitness.app.ui.SettingsSheet
import com.hourlyfitness.app.ui.theme.HourlyFitnessTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        viewModel.refreshOnResume()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            HourlyFitnessTheme {
                val logs by viewModel.logs.collectAsState()
                val settings by viewModel.settings.collectAsState()
                val selectedTab by viewModel.selectedTab.collectAsState()
                val healthState by viewModel.healthState.collectAsState()
                val billingState by viewModel.billingState.collectAsState()
                val toastBanner by viewModel.toastBanner.collectAsState()

                var showSettings by remember { mutableStateOf(false) }
                var showPaywall by remember { mutableStateOf(false) }
                var showCustomExercises by remember { mutableStateOf(false) }
                var notifPermissionTick by remember { mutableStateOf(0) }

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    notifPermissionTick += 1
                    if (!settings.hasCompletedOnboarding) {
                        viewModel.completeOnboarding()
                    }
                }

                val healthPermissionLauncher = rememberLauncherForActivityResult(
                    contract = PermissionController.createRequestPermissionResultContract()
                ) { granted ->
                    if (granted.isNotEmpty()) {
                        viewModel.setHealthConnectSyncEnabled(true)
                    }
                }

                val hasNotifPerm = remember(notifPermissionTick, settings.hasCompletedOnboarding) {
                    viewModel.hasNotificationPermission()
                }

                if (!settings.hasCompletedOnboarding) {
                    OnboardingScreen(
                        onRequestNotificationsAndStart = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.completeOnboarding()
                            }
                        }
                    )
                } else {
                    DashboardScreen(
                        allLogs = logs,
                        settings = settings,
                        selectedTab = selectedTab,
                        billingState = billingState,
                        hasNotificationPermission = hasNotifPerm,
                        nextPrompt = viewModel.nextUpcomingPrompt(settings),
                        toastBanner = toastBanner,
                        onSelectTab = viewModel::selectTab,
                        onLogManualSet = viewModel::logManualSet,
                        onDeleteLog = viewModel::deleteLog,
                        onToggleExerciseEnabled = viewModel::toggleExerciseEnabled,
                        onRollNextPrompt = viewModel::rollUpcomingPromptNow,
                        onOpenSettings = { showSettings = true },
                        onOpenPaywall = { showPaywall = true },
                        onExportCsv = {
                            val csv = viewModel.generateCsvExport()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "HourlyFitness Workout Log.csv")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            startActivity(Intent.createChooser(sendIntent, "Export HourlyFitness CSV"))
                        },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onDismissBanner = viewModel::clearBanner
                    )
                }

                if (showSettings) {
                    val app = application as HourlyFitnessApp
                    SettingsSheet(
                        settings = settings,
                        isPausedToday = app.settingsRepo.isPausedToday(),
                        billingState = billingState,
                        healthState = healthState,
                        onSaveSchedule = viewModel::saveScheduleSettings,
                        onTogglePauseToday = viewModel::setPauseRestOfToday,
                        onToggleHealthSync = { enabled ->
                            if (enabled) {
                                healthPermissionLauncher.launch(HealthConnectManager.requiredPermissions)
                            } else {
                                viewModel.setHealthConnectSyncEnabled(false)
                            }
                        },
                        onSyncHealthNow = viewModel::syncHealthConnectNow,
                        onOpenCustomExercises = { showCustomExercises = true },
                        onOpenPaywall = { showPaywall = true },
                        onRestorePurchases = viewModel::restorePurchases,
                        onSendTestAlert = {
                            viewModel.sendFiveSecondTestPrompt()
                            showSettings = false
                        },
                        onToggleDebugPro = viewModel::setDebugUnlockPro,
                        onDismiss = { showSettings = false }
                    )
                }

                if (showCustomExercises) {
                    CustomExercisesDialog(
                        customExercises = settings.customExercises,
                        onAdd = viewModel::addCustomExercise,
                        onDelete = viewModel::removeCustomExercise,
                        onDismiss = { showCustomExercises = false }
                    )
                }

                if (showPaywall) {
                    val app = application as HourlyFitnessApp
                    PaywallSheet(
                        billingState = billingState,
                        onBuyLifetime = { act -> app.billing.launchLifetimePurchase(act) },
                        onBuyAnnual = { act -> app.billing.launchAnnualPurchase(act) },
                        onRestore = viewModel::restorePurchases,
                        onDismiss = { showPaywall = false }
                    )
                }
            }
        }
    }
}
