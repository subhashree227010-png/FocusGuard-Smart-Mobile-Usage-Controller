package com.focusguard.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.focusguard.app.service.LiveMonitorBus
import com.focusguard.app.service.MonitorUiEvent
import com.focusguard.app.service.NotificationHelper
import com.focusguard.app.ui.screens.AppSelectionScreen
import com.focusguard.app.ui.screens.BreakFinishedScreen
import com.focusguard.app.ui.screens.CountdownScreen
import com.focusguard.app.ui.screens.DailyReportScreen
import com.focusguard.app.ui.screens.DashboardScreen
import com.focusguard.app.ui.screens.EmergencyUnlockScreen
import com.focusguard.app.ui.screens.LimitAlertScreen
import com.focusguard.app.ui.screens.LimitSettingsScreen
import com.focusguard.app.ui.screens.SettingsScreen
import com.focusguard.app.ui.screens.StudyModeScreen
import com.focusguard.app.ui.screens.TasksScreen
import com.focusguard.app.ui.screens.WelcomePermissionsScreen
import com.focusguard.app.ui.theme.FocusGuardTheme

object FocusRoutes {
    const val WELCOME_PERMISSIONS = "welcome_permissions"
    const val PERMISSIONS_CHECK = "permissions_check"
    const val DASHBOARD = "dashboard"
    const val TASKS = "tasks"
    const val REPORT = "report"
    const val SETTINGS = "settings"
    const val APP_SELECTION = "app_selection"
    const val STUDY_MODE = "study_mode"
    const val LIMIT_SETTINGS = "limit_settings"
    const val LIMIT_ALERT = "limit_alert"
    const val COUNTDOWN = "countdown"
    const val EMERGENCY_UNLOCK = "emergency_unlock"
    const val BREAK_FINISHED = "break_finished"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomNavTabs = listOf(
    BottomNavTab(FocusRoutes.DASHBOARD, "Home", Icons.Filled.Home),
    BottomNavTab(FocusRoutes.TASKS, "Tasks", Icons.Filled.Checklist),
    BottomNavTab(FocusRoutes.REPORT, "Report", Icons.Filled.BarChart),
    BottomNavTab(FocusRoutes.SETTINGS, "Settings", Icons.Filled.Tune)
)

@Composable
fun FocusGuardRoot(
    viewModel: FocusGuardViewModel,
    pendingDeepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val preferencesLoaded by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()
    val selectedApps by viewModel.selectedApps.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val activeTask by viewModel.activePendingTask.collectAsStateWithLifecycle()
    val liveMonitor by viewModel.liveMonitor.collectAsStateWithLifecycle()
    val todayDate by viewModel.todayDate.collectAsStateWithLifecycle()
    val todayRecord by viewModel.todayRecord.collectAsStateWithLifecycle()
    val completedBreaksToday by viewModel.todayCompletedBreaksCount.collectAsStateWithLifecycle()
    val breakRemainingMillis by viewModel.breakRemainingMillis.collectAsStateWithLifecycle()
    val selectedReportDate by viewModel.selectedReportDate.collectAsStateWithLifecycle()
    val reportSummary by viewModel.reportSummary.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    if (!preferencesLoaded) {
        FocusGuardTheme(darkTheme = prefs.darkMode) {
            Box(modifier = Modifier.fillMaxSize())
        }
        return
    }

    val startDestination = if (prefs.onboardingCompleted) {
        FocusRoutes.DASHBOARD
    } else {
        FocusRoutes.WELCOME_PERMISSIONS
    }

    val showBottomBar = currentRoute in setOf(
        FocusRoutes.DASHBOARD,
        FocusRoutes.TASKS,
        FocusRoutes.REPORT,
        FocusRoutes.SETTINGS
    )

    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Handle notification / overlay deep links immediately once NavHost is ready.
    LaunchedEffect(pendingDeepLinkRoute, preferencesLoaded) {
        if (!preferencesLoaded) return@LaunchedEffect
        val target = when (pendingDeepLinkRoute) {
            NotificationHelper.ROUTE_LIMIT_ALERT -> FocusRoutes.LIMIT_ALERT
            NotificationHelper.ROUTE_COUNTDOWN -> FocusRoutes.COUNTDOWN
            NotificationHelper.ROUTE_EMERGENCY_UNLOCK -> FocusRoutes.EMERGENCY_UNLOCK
            NotificationHelper.ROUTE_BREAK_FINISHED -> FocusRoutes.BREAK_FINISHED
            NotificationHelper.ROUTE_PERMISSIONS -> FocusRoutes.PERMISSIONS_CHECK
            NotificationHelper.ROUTE_DASHBOARD -> FocusRoutes.DASHBOARD
            else -> null
        }
        if (target != null) {
            viewModel.silenceAlarm()
            navController.navigate(target) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        }
    }

    // Handle live in-app events from MonitoringService.
    LaunchedEffect(Unit) {
        LiveMonitorBus.events.collect { event ->
            when (event) {
                MonitorUiEvent.OpenLimitAlert -> {
                    navController.navigate(FocusRoutes.LIMIT_ALERT) { launchSingleTop = true }
                }
                MonitorUiEvent.OpenBreakFinished -> {
                    navController.navigate(FocusRoutes.BREAK_FINISHED) { launchSingleTop = true }
                }
                MonitorUiEvent.OpenPermissions -> {
                    navController.navigate(FocusRoutes.PERMISSIONS_CHECK) { launchSingleTop = true }
                }
            }
        }
    }

    val recreationalCount = selectedApps.count { it.isRecreational }
    val studyCount = selectedApps.count { it.isStudy }
    val displaySessionSeconds = maxOf(prefs.sessionSeconds, liveMonitor.sessionSeconds)
    val displayStatus = viewModel.resolveDisplayStatus(prefs, perms)

    FocusGuardTheme(darkTheme = prefs.darkMode) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        bottomNavTabs.forEach { tab ->
                            val isSelected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination
                ) {
                    composable(FocusRoutes.WELCOME_PERMISSIONS) {
                        WelcomePermissionsScreen(
                            permissions = perms,
                            darkMode = prefs.darkMode,
                            isFromSettings = false,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onRefreshPermissions = viewModel::refreshPermissions,
                            onContinue = {
                                viewModel.completeOnboarding()
                                navController.navigate(FocusRoutes.DASHBOARD) {
                                    popUpTo(FocusRoutes.WELCOME_PERMISSIONS) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(FocusRoutes.PERMISSIONS_CHECK) {
                        WelcomePermissionsScreen(
                            permissions = perms,
                            darkMode = prefs.darkMode,
                            isFromSettings = true,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onRefreshPermissions = viewModel::refreshPermissions,
                            onContinue = { navController.popBackStack() }
                        )
                    }

                    composable(FocusRoutes.DASHBOARD) {
                        DashboardScreen(
                            todayDateIso = todayDate,
                            preferences = prefs,
                            permissions = perms,
                            displayStatus = displayStatus,
                            sessionSeconds = displaySessionSeconds,
                            todayTotalSeconds = todayRecord?.totalSeconds ?: 0,
                            completedBreaksToday = completedBreaksToday,
                            monitoredAppsCount = recreationalCount,
                            activeTask = activeTask,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onOpenSettings = {
                                navController.navigate(FocusRoutes.SETTINGS) { launchSingleTop = true }
                            },
                            onOpenPermissions = {
                                navController.navigate(FocusRoutes.PERMISSIONS_CHECK) { launchSingleTop = true }
                            },
                            onOpenApps = {
                                viewModel.refreshInstalledApps()
                                navController.navigate(FocusRoutes.APP_SELECTION) { launchSingleTop = true }
                            },
                            onOpenStudyMode = {
                                viewModel.refreshInstalledApps()
                                navController.navigate(FocusRoutes.STUDY_MODE) { launchSingleTop = true }
                            },
                            onOpenReport = {
                                navController.navigate(FocusRoutes.REPORT) { launchSingleTop = true }
                            },
                            onOpenTasks = {
                                navController.navigate(FocusRoutes.TASKS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenCountdown = {
                                navController.navigate(FocusRoutes.COUNTDOWN) { launchSingleTop = true }
                            },
                            onStartMonitoring = viewModel::startMonitoring,
                            onStopMonitoring = viewModel::stopMonitoring,
                            onAddTask = viewModel::addTask,
                            onAddQuickTaskAndStart = { title ->
                                viewModel.addTask(
                                    title = title,
                                    onSuccess = { viewModel.startMonitoring() }
                                )
                            },
                            onMarkTaskDone = viewModel::markTaskDone,
                            onToggleStudyMode = viewModel::toggleStudyModeQuick
                        )
                    }

                    composable(FocusRoutes.TASKS) {
                        TasksScreen(
                            tasks = allTasks,
                            darkMode = prefs.darkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onOpenSettings = {
                                navController.navigate(FocusRoutes.SETTINGS) { launchSingleTop = true }
                            },
                            onAddTask = viewModel::addTask,
                            onEditTask = viewModel::editTask,
                            onTogglePin = viewModel::togglePinTask,
                            onMarkDone = viewModel::markTaskDone,
                            onDeleteTask = viewModel::deleteTask
                        )
                    }

                    composable(FocusRoutes.REPORT) {
                        DailyReportScreen(
                            selectedDateIso = selectedReportDate,
                            summary = reportSummary,
                            darkMode = prefs.darkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onOpenSettings = {
                                navController.navigate(FocusRoutes.SETTINGS) { launchSingleTop = true }
                            },
                            onSelectDate = viewModel::selectReportDate
                        )
                    }

                    composable(FocusRoutes.SETTINGS) {
                        SettingsScreen(
                            preferences = prefs,
                            permissions = perms,
                            recreationalCount = recreationalCount,
                            studyCount = studyCount,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onOpenLimitSettings = {
                                navController.navigate(FocusRoutes.LIMIT_SETTINGS) { launchSingleTop = true }
                            },
                            onOpenRecreationalApps = {
                                viewModel.refreshInstalledApps()
                                navController.navigate(FocusRoutes.APP_SELECTION) { launchSingleTop = true }
                            },
                            onOpenStudyApps = {
                                viewModel.refreshInstalledApps()
                                navController.navigate(FocusRoutes.STUDY_MODE) { launchSingleTop = true }
                            },
                            onOpenPermissions = {
                                navController.navigate(FocusRoutes.PERMISSIONS_CHECK) { launchSingleTop = true }
                            },
                            onSoundChange = viewModel::setSoundEnabled,
                            onVibrationChange = viewModel::setVibrationEnabled,
                            onHideTaskChange = viewModel::setHideTaskOnLockScreen,
                            onDeleteAllData = {
                                viewModel.deleteAllData {
                                    navController.navigate(FocusRoutes.WELCOME_PERMISSIONS) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable(FocusRoutes.APP_SELECTION) {
                        AppSelectionScreen(
                            installedApps = installedApps,
                            savedSelection = selectedApps,
                            isLoading = isLoadingApps,
                            darkMode = prefs.darkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onSave = viewModel::saveRecreationalApps
                        )
                    }

                    composable(FocusRoutes.STUDY_MODE) {
                        StudyModeScreen(
                            studyModeOnInitial = prefs.studyModeOn,
                            installedApps = installedApps,
                            savedSelection = selectedApps,
                            darkMode = prefs.darkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onSave = viewModel::saveStudyMode
                        )
                    }

                    composable(FocusRoutes.LIMIT_SETTINGS) {
                        LimitSettingsScreen(
                            preferences = prefs,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onSave = viewModel::saveLimitsAndBreak
                        )
                    }

                    composable(FocusRoutes.LIMIT_ALERT) {
                        LimitAlertScreen(
                            limitMinutes = prefs.limitMinutes,
                            breakMinutes = prefs.breakMinutes,
                            activeTask = activeTask,
                            darkMode = prefs.darkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onStartBreak = {
                                viewModel.startBreak(prefs.breakMinutes)
                                navController.navigate(FocusRoutes.COUNTDOWN) {
                                    popUpTo(FocusRoutes.LIMIT_ALERT) { inclusive = true }
                                }
                            },
                            onRemindLater = {
                                viewModel.remindMeLater()
                                navController.navigate(FocusRoutes.DASHBOARD) {
                                    popUpTo(FocusRoutes.LIMIT_ALERT) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(FocusRoutes.COUNTDOWN) {
                        CountdownScreen(
                            remainingMillis = breakRemainingMillis,
                            plannedMinutes = prefs.activeBreakPlannedMinutes,
                            activeTask = activeTask,
                            darkMode = prefs.darkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onOpenEmergencyUnlock = {
                                navController.navigate(FocusRoutes.EMERGENCY_UNLOCK) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(FocusRoutes.EMERGENCY_UNLOCK) {
                        EmergencyUnlockScreen(
                            darkMode = prefs.darkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onCancel = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(FocusRoutes.COUNTDOWN) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onConfirmUnlock = { reason ->
                                viewModel.confirmEmergencyUnlock(reason)
                                navController.navigate(FocusRoutes.DASHBOARD) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(FocusRoutes.BREAK_FINISHED) {
                        BreakFinishedScreen(
                            activeTask = activeTask,
                            darkMode = prefs.darkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onMarkTaskDone = { taskId ->
                                viewModel.markTaskDone(taskId)
                            },
                            onBackToDashboard = {
                                viewModel.dismissBreakFinishedBanner()
                                navController.navigate(FocusRoutes.DASHBOARD) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
