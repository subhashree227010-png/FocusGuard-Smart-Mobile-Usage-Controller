package com.focusguard.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.data.local.BreakEventEntity
import com.focusguard.app.data.local.SelectedAppEntity
import com.focusguard.app.data.local.TaskEntity
import com.focusguard.app.data.preferences.FocusPreferences
import com.focusguard.app.data.repository.InstalledAppInfo
import com.focusguard.app.domain.DailyReportSummary
import com.focusguard.app.domain.FocusRuleEngine
import com.focusguard.app.domain.MonitoringStatus
import com.focusguard.app.domain.ReportBuilder
import com.focusguard.app.domain.TimeFormatters
import com.focusguard.app.domain.UnlockReportItem
import com.focusguard.app.service.LiveMonitorBus
import com.focusguard.app.service.LiveMonitorSnapshot
import com.focusguard.app.service.MonitoringService
import com.focusguard.app.util.PermissionHelper
import com.focusguard.app.util.PermissionStatusSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Single ViewModel backing FocusGuard Compose screens.
 * Screens never talk to Room or Android services directly (SRS Section 7.1).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FocusGuardViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FocusGuardApp
    private val repository = app.repository

    private val _preferencesLoaded = MutableStateFlow(false)
    val preferencesLoaded: StateFlow<Boolean> = _preferencesLoaded.asStateFlow()

    val preferences: StateFlow<FocusPreferences> = repository.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        FocusPreferences()
    )

    val selectedApps: StateFlow<List<SelectedAppEntity>> = repository.selectedAppsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val allTasks: StateFlow<List<TaskEntity>> = repository.allTasksFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val activePendingTask: StateFlow<TaskEntity?> = repository.activePendingTaskFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null
    )

    val liveMonitor: StateFlow<LiveMonitorSnapshot> = LiveMonitorBus.state

    private val _permissions = MutableStateFlow(PermissionHelper.snapshot(application))
    val permissions: StateFlow<PermissionStatusSnapshot> = _permissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _selectedReportDate = MutableStateFlow(TimeFormatters.todayIsoDate())
    val selectedReportDate: StateFlow<String> = _selectedReportDate.asStateFlow()

    private val _todayDate = MutableStateFlow(TimeFormatters.todayIsoDate())
    val todayDate: StateFlow<String> = _todayDate.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val todayRecord = _todayDate.flatMapLatest { date ->
        repository.observeDailyRecord(date)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val todayCompletedBreaksCount = _todayDate.flatMapLatest { date ->
        repository.observeCompletedBreaksCount(date)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val breakRemainingMillis: StateFlow<Long> = MutableStateFlow(0L).also { flow ->
        viewModelScope.launch {
            while (isActive) {
                val prefs = preferences.value
                val live = liveMonitor.value
                val remaining = when {
                    live.isServiceRunning && live.breakRemainingMillis > 0L -> live.breakRemainingMillis
                    prefs.isBreakActive -> (prefs.activeBreakEndEpochMillis - System.currentTimeMillis())
                        .coerceAtLeast(0L)
                    else -> 0L
                }
                flow.value = remaining
                delay(500L)
            }
        }
    }

    val reportSummary: StateFlow<DailyReportSummary> = _selectedReportDate.flatMapLatest { dateIso ->
        val (dayStart, dayEnd) = repository.dayEpochBounds(dateIso)
        combine(
            repository.observeDailyRecord(dateIso),
            repository.observeAppTotals(dateIso),
            repository.observeBreaks(dateIso),
            repository.observeUnlockEventsForDate(dateIso),
            combine(
                repository.allTasksFlow,
                repository.selectedAppsFlow,
                repository.preferencesFlow
            ) { tasks, apps, prefs -> Triple(tasks, apps, prefs) }
        ) { record, appTotals, breaks, unlocks, extras ->
            val (tasks, apps, prefs) = extras
            val labels = apps.associate {
                it.packageName to repository.installedAppsRepository.resolveLabelOrFallback(
                    it.packageName,
                    it.appLabel
                )
            }.toMutableMap()
            appTotals.forEach { total ->
                if (total.packageName !in labels) {
                    labels[total.packageName] =
                        repository.installedAppsRepository.resolveLabelOrFallback(total.packageName)
                }
            }
            val completedBreaks = breaks.count { it.status == BreakEventEntity.STATUS_COMPLETED }
            val completedTasksForDay = tasks.count {
                it.status == TaskEntity.STATUS_DONE &&
                    it.completedAt != null &&
                    it.completedAt in dayStart..dayEnd
            }
            val pendingCount = tasks.count { it.status == TaskEntity.STATUS_PENDING }

            ReportBuilder.buildSummary(
                dateIso = dateIso,
                recordedDailySeconds = record?.totalSeconds ?: 0,
                goalMinutes = record?.goalMinutes ?: prefs.dailyGoalMinutes,
                appSeconds = appTotals.map { it.packageName to it.totalSeconds },
                labelsByPackage = labels,
                completedBreaks = completedBreaks,
                unlockEvents = unlocks.map {
                    UnlockReportItem(id = it.id, timeMillis = it.timeMillis, reason = it.reason)
                },
                tasksCompletedToday = completedTasksForDay,
                totalPendingTasks = pendingCount
            )
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ReportBuilder.buildSummary(
            dateIso = TimeFormatters.todayIsoDate(),
            recordedDailySeconds = 0,
            goalMinutes = FocusPreferences.DEFAULT_DAILY_GOAL_MINUTES,
            appSeconds = emptyList(),
            labelsByPackage = emptyMap(),
            completedBreaks = 0,
            unlockEvents = emptyList(),
            tasksCompletedToday = 0,
            totalPendingTasks = 0
        )
    )

    init {
        refreshPermissions()
        refreshInstalledApps()
        viewModelScope.launch {
            repository.preferencesFlow.collect {
                _preferencesLoaded.value = true
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val nowDate = TimeFormatters.todayIsoDate()
                if (_todayDate.value != nowDate) {
                    _todayDate.value = nowDate
                }
                delay(15_000L)
            }
        }
    }

    fun resolveDisplayStatus(prefs: FocusPreferences, perms: PermissionStatusSnapshot): MonitoringStatus {
        return FocusRuleEngine.resolveDisplayStatus(
            hasUsageAccess = perms.usageAccessGranted,
            isBreakActive = prefs.isBreakActive,
            monitoringOn = prefs.monitoringOn,
            studyModeOn = prefs.studyModeOn
        )
    }

    fun refreshPermissions() {
        val snap = PermissionHelper.snapshot(app)
        _permissions.value = snap
        viewModelScope.launch {
            if (snap.usageAccessGranted && preferences.value.permissionNeededReason.isNotEmpty()) {
                repository.preferences.setPermissionNeeded("")
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = repository.installedAppsRepository.getLaunchableApps()
            _isLoadingApps.value = false
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.preferences.setOnboardingCompleted(true)
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.preferences.setDarkMode(!preferences.value.darkMode)
        }
    }

    fun startMonitoring() {
        refreshPermissions()
        if (!_permissions.value.usageAccessGranted) {
            _feedbackMessage.value = "Monitoring is off. Usage Access is needed to measure app time."
            return
        }
        val recreationalCount = selectedApps.value.count { it.isRecreational }
        if (recreationalCount == 0) {
            _feedbackMessage.value = "Choose at least one app to start monitoring."
            return
        }
        MonitoringService.startMonitoring(app)
    }

    fun stopMonitoring() {
        MonitoringService.stopMonitoring(app)
    }

    fun startBreak(minutes: Int? = null) {
        val breakMinutes = (minutes ?: preferences.value.breakMinutes).coerceIn(1, 15)
        MonitoringService.startBreak(app, breakMinutes)
    }

    fun remindMeLater() {
        MonitoringService.remindLater(app)
    }

    fun silenceAlarm() {
        MonitoringService.silenceAlarm(app)
    }

    fun confirmEmergencyUnlock(reason: String) {
        MonitoringService.emergencyUnlock(app, reason)
    }

    fun dismissBreakFinishedBanner() {
        viewModelScope.launch {
            repository.preferences.setShowBreakFinishedBanner(false)
        }
    }

    fun saveRecreationalApps(selectedMap: Map<String, String>) {
        viewModelScope.launch {
            repository.saveRecreationalSelection(selectedMap)
            _feedbackMessage.value = if (selectedMap.isEmpty()) {
                "Selection cleared. Choose at least one app to start monitoring."
            } else {
                "Saved ${selectedMap.size} monitored app${if (selectedMap.size == 1) "" else "s"}."
            }
        }
    }

    fun saveStudyMode(enabled: Boolean, autoEndMinutes: Int, selectedStudyMap: Map<String, String>) {
        viewModelScope.launch {
            repository.saveStudySelection(selectedStudyMap)
            val autoEndMillis = if (enabled && autoEndMinutes > 0) {
                System.currentTimeMillis() + autoEndMinutes * 60_000L
            } else {
                0L
            }
            repository.preferences.setStudyMode(enabled, autoEndMillis)
            _feedbackMessage.value = if (enabled) {
                "Study Mode is on for ${selectedStudyMap.size} app${if (selectedStudyMap.size == 1) "" else "s"}."
            } else {
                "Study Mode settings saved."
            }
        }
    }

    fun toggleStudyModeQuick(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setStudyMode(enabled, 0L)
        }
    }

    fun saveLimitsAndBreak(limitMinutes: Int, breakMinutes: Int, dailyGoalMinutes: Int) {
        viewModelScope.launch {
            repository.preferences.updateLimitsAndBreak(limitMinutes, breakMinutes, dailyGoalMinutes)
            val today = TimeFormatters.todayIsoDate()
            repository.ensureDailyRecord(today, dailyGoalMinutes)
            repository.dao.updateDailyGoal(today, dailyGoalMinutes)
            _feedbackMessage.value = "Limits and break settings saved."
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setVibrationEnabled(enabled) }
    }

    fun setHideTaskOnLockScreen(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setHideTaskOnLockScreen(enabled) }
    }

    fun addTask(title: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.addTask(title)
                .onSuccess {
                    _feedbackMessage.value = "Task added."
                    onSuccess()
                }
                .onFailure { onError(it.message ?: "Could not save task.") }
        }
    }

    fun editTask(task: TaskEntity, newTitle: String, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.editTask(task, newTitle)
                .onSuccess { _feedbackMessage.value = "Task updated." }
                .onFailure { onError(it.message ?: "Could not update task.") }
        }
    }

    fun togglePinTask(task: TaskEntity) {
        viewModelScope.launch { repository.togglePinTask(task) }
    }

    fun markTaskDone(taskId: Long) {
        viewModelScope.launch {
            repository.markTaskDone(taskId)
            _feedbackMessage.value = "Nice work! Task marked done."
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            _feedbackMessage.value = "Task deleted."
        }
    }

    fun selectReportDate(date: LocalDate) {
        _selectedReportDate.value = date.toString()
    }

    fun deleteAllData(onDone: () -> Unit) {
        MonitoringService.stopMonitoring(app)
        viewModelScope.launch {
            repository.deleteAllDataAndReset()
            _selectedReportDate.value = TimeFormatters.todayIsoDate()
            _feedbackMessage.value = "All FocusGuard data deleted."
            onDone()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
