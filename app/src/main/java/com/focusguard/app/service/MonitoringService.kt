package com.focusguard.app.service

import android.app.KeyguardManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.data.repository.FocusRepository
import com.focusguard.app.domain.FocusRuleEngine
import com.focusguard.app.domain.MonitoringStatus
import com.focusguard.app.domain.RuleEngineInput
import com.focusguard.app.domain.TimeFormatters
import com.focusguard.app.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service driving FocusGuard's 1-second rule loop (FR-19 to FR-25, FR-40 to FR-53).
 *
 * - Runs with a visible persistent notification.
 * - Counts time only for selected recreational apps while the screen is on and unlocked.
 * - Excludes Study Mode apps when Study Mode is ON.
 * - Saves progress to Room & DataStore every 30 seconds and on every state change (NFR-07).
 * - Shows BreakOverlayManager over restricted apps during a focus break.
 */
class MonitoringService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickJob: Job? = null

    private lateinit var repository: FocusRepository
    private lateinit var notificationHelper: NotificationHelper
    private lateinit var overlayManager: BreakOverlayManager
    private lateinit var alarmPlayer: AlarmPlayer
    private lateinit var usageTracker: UsageTracker

    private var protectedPackages: Set<String> = emptySet()
    private val pendingDeltaByPackage = mutableMapOf<String, Int>()
    private var secondsSinceLastFlush = 0
    private var sessionSecondsCache = 0
    private var lastNotificationUpdateSecond = -1

    override fun onCreate() {
        super.onCreate()
        val app = application as FocusGuardApp
        repository = app.repository
        notificationHelper = app.notificationHelper
        overlayManager = BreakOverlayManager(this)
        alarmPlayer = AlarmPlayer(this)
        usageTracker = UsageTracker(this)
        protectedPackages = repository.installedAppsRepository.getProtectedPackages()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                usageTracker.resetCache()
                promoteToForeground()
                serviceScope.launch {
                    val today = TimeFormatters.todayIsoDate()
                    val prefs = repository.preferences.getSnapshot()
                    if (prefs.lastTrackedDate != today) {
                        repository.preferences.resetForNewDay(today, prefs.limitMinutes)
                        sessionSecondsCache = 0
                    } else {
                        sessionSecondsCache = prefs.sessionSeconds
                    }
                    repository.ensureDailyRecord(today, prefs.dailyGoalMinutes)
                    repository.preferences.setMonitoringOn(true)
                    startLoopIfNeeded()
                }
            }

            ACTION_STOP -> {
                alarmPlayer.stop()
                overlayManager.hide()
                notificationHelper.cancelLimitAlertNotification()
                serviceScope.launch {
                    flushPendingUsage()
                    repository.preferences.setMonitoringOn(false)
                    LiveMonitorBus.update(
                        LiveMonitorSnapshot(
                            status = MonitoringStatus.OFF,
                            sessionSeconds = sessionSecondsCache,
                            breakRemainingMillis = 0L,
                            isServiceRunning = false
                        )
                    )
                    stopSelf()
                }
            }

            ACTION_START_BREAK -> {
                alarmPlayer.stop()
                notificationHelper.cancelLimitAlertNotification()
                promoteToForeground()
                val customMinutes = intent.getIntExtra(EXTRA_BREAK_MINUTES, -1)
                serviceScope.launch {
                    flushPendingUsage()
                    val prefs = repository.preferences.getSnapshot()
                    val minutes = if (customMinutes in 1..15) customMinutes else prefs.breakMinutes
                    val activeTask = repository.dao.getActivePendingTask()
                    repository.startBreak(minutes, activeTask?.id)
                    sessionSecondsCache = 0
                    startLoopIfNeeded()
                }
            }

            ACTION_REMIND_LATER -> {
                alarmPlayer.stop()
                notificationHelper.cancelLimitAlertNotification()
                serviceScope.launch {
                    val prefs = repository.preferences.getSnapshot()
                    repository.preferences.snoozeAlert(maxOf(sessionSecondsCache, prefs.sessionSeconds))
                }
            }

            ACTION_EMERGENCY_UNLOCK -> {
                alarmPlayer.stop()
                overlayManager.hide()
                notificationHelper.cancelLimitAlertNotification()
                val reason = intent.getStringExtra(EXTRA_UNLOCK_REASON) ?: "Other"
                serviceScope.launch {
                    flushPendingUsage()
                    val prefs = repository.preferences.getSnapshot()
                    repository.emergencyUnlockBreak(
                        breakId = prefs.activeBreakId,
                        reason = reason,
                        limitMinutes = prefs.limitMinutes
                    )
                    sessionSecondsCache = 0
                    if (prefs.monitoringOn && PermissionHelper.hasUsageAccess(this@MonitoringService)) {
                        startLoopIfNeeded()
                    } else {
                        LiveMonitorBus.update(
                            LiveMonitorSnapshot(
                                status = MonitoringStatus.OFF,
                                sessionSeconds = 0,
                                breakRemainingMillis = 0L,
                                isServiceRunning = false
                            )
                        )
                        stopSelf()
                    }
                }
            }

            ACTION_SILENCE_ALARM -> {
                alarmPlayer.stop()
            }

            else -> {
                // Service restarted by system (START_STICKY): restore state cleanly.
                promoteToForeground()
                serviceScope.launch {
                    val prefs = repository.preferences.getSnapshot()
                    sessionSecondsCache = prefs.sessionSeconds
                    if (prefs.monitoringOn || prefs.isBreakActive) {
                        startLoopIfNeeded()
                    } else {
                        stopSelf()
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        val notification = notificationHelper.buildMonitoringNotification(
            status = MonitoringStatus.MONITORING,
            sessionSeconds = sessionSecondsCache,
            limitMinutes = 30
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIF_MONITORING_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIF_MONITORING_ID, notification)
        }
    }

    private fun startLoopIfNeeded() {
        if (tickJob?.isActive == true) return
        tickJob = serviceScope.launch {
            while (isActive) {
                runCatching { performSingleTick() }
                delay(1_000L)
            }
        }
    }

    private suspend fun performSingleTick() {
        val now = System.currentTimeMillis()
        val today = TimeFormatters.todayIsoDate()
        val prefs = repository.preferences.getSnapshot()

        val hasUsageAccess = PermissionHelper.hasUsageAccess(this)
        val screenUnlockedAndOn = isScreenOnAndUnlocked()
        val foregroundPkg = if (hasUsageAccess && screenUnlockedAndOn) {
            usageTracker.queryCurrentForegroundPackage(now)
        } else {
            null
        }

        val recreationalSet = repository.dao.getRecreationalApps().map { it.packageName }.toSet()
        val studySet = repository.dao.getStudyApps().map { it.packageName }.toSet()

        val decision = FocusRuleEngine.evaluateTick(
            RuleEngineInput(
                nowEpochMillis = now,
                todayIsoDate = today,
                lastTrackedDate = prefs.lastTrackedDate.ifEmpty { today },
                monitoringOn = prefs.monitoringOn,
                hasUsageAccess = hasUsageAccess,
                screenUnlockedAndOn = screenUnlockedAndOn,
                foregroundPackage = foregroundPkg,
                protectedPackages = protectedPackages,
                recreationalPackages = recreationalSet,
                studyPackages = studySet,
                studyModeOn = prefs.studyModeOn,
                studyModeAutoEndMillis = prefs.studyModeAutoEndMillis,
                sessionSeconds = sessionSecondsCache.coerceAtLeast(prefs.sessionSeconds),
                nextAlertSeconds = prefs.nextAlertSeconds,
                limitMinutes = prefs.limitMinutes,
                alertOpen = prefs.alertOpen,
                breakActive = prefs.isBreakActive,
                breakEndEpochMillis = prefs.activeBreakEndEpochMillis
            )
        )

        // BR-10: Permission revoked -> pause monitoring, hide overlay, notify user.
        if (decision.shouldHandlePermissionRemoved) {
            flushPendingUsage()
            overlayManager.hide()
            alarmPlayer.stop()
            repository.preferences.setPermissionNeeded("Usage Access is needed to measure app time.")
            notificationHelper.showPermissionRemovedNotification()
            LiveMonitorBus.update(
                LiveMonitorSnapshot(
                    status = MonitoringStatus.PERMISSION_NEEDED,
                    sessionSeconds = decision.newSessionSeconds,
                    isServiceRunning = false
                )
            )
            LiveMonitorBus.emitEvent(MonitorUiEvent.OpenPermissions)
            stopSelf()
            return
        }

        // BR-09: Midnight rollover.
        if (decision.shouldResetForNewDay) {
            flushPendingUsage(prefs.lastTrackedDate.ifEmpty { today }, prefs.dailyGoalMinutes)
            repository.ensureDailyRecord(today, prefs.dailyGoalMinutes)
            repository.preferences.resetForNewDay(today, prefs.limitMinutes)
            sessionSecondsCache = 0
        }

        // FR-59: Automatic end of Study Mode.
        if (decision.shouldEndStudyModeAuto) {
            repository.preferences.setStudyMode(false, 0L)
        }

        // BR-07: Break countdown finished.
        if (decision.shouldCompleteBreak) {
            overlayManager.hide()
            alarmPlayer.stop()
            val pendingTask = repository.dao.getActivePendingTask()
            repository.completeBreak(prefs.activeBreakId, prefs.limitMinutes)
            sessionSecondsCache = 0
            notificationHelper.showBreakFinishedNotification(
                pendingTaskTitle = pendingTask?.title,
                hideTaskOnLockScreen = prefs.hideTaskOnLockScreen
            )
            LiveMonitorBus.emitEvent(MonitorUiEvent.OpenBreakFinished)
        }

        // BR-06: Break active overlay handling.
        val breakRemainingMillis = if (prefs.isBreakActive && !decision.shouldCompleteBreak) {
            (prefs.activeBreakEndEpochMillis - now).coerceAtLeast(0L)
        } else {
            0L
        }

        if (prefs.isBreakActive && !decision.shouldCompleteBreak) {
            val activeTask = repository.dao.getActivePendingTask()
            if (decision.shouldShowBreakOverlay) {
                overlayManager.showOrUpdate(breakRemainingMillis, activeTask?.title)
            } else if (decision.shouldHideBreakOverlay) {
                overlayManager.hide()
            }
            // Update ongoing notification every second during break countdown.
            notificationHelper.updateForegroundNotification(
                notificationHelper.buildBreakCountdownNotification(
                    remainingMillis = breakRemainingMillis,
                    pendingTaskTitle = activeTask?.title,
                    hideTaskOnLockScreen = prefs.hideTaskOnLockScreen
                )
            )
        } else {
            overlayManager.hide()
        }

        // BR-01: Add 1 second to recreational counters.
        if (decision.shouldAddSecond && decision.packageToCount != null) {
            sessionSecondsCache = decision.newSessionSeconds
            val pkg = decision.packageToCount
            pendingDeltaByPackage[pkg] = (pendingDeltaByPackage[pkg] ?: 0) + 1
            secondsSinceLastFlush++
            if (secondsSinceLastFlush >= 30) {
                flushPendingUsage(today, prefs.dailyGoalMinutes)
                repository.preferences.saveCounters(
                    sessionSeconds = sessionSecondsCache,
                    nextAlertSeconds = prefs.nextAlertSeconds,
                    alertOpen = prefs.alertOpen,
                    lastTrackedDate = today
                )
            }
        } else if (prefs.lastTrackedDate.isEmpty()) {
            repository.preferences.saveCounters(
                sessionSeconds = sessionSecondsCache,
                nextAlertSeconds = prefs.nextAlertSeconds,
                alertOpen = prefs.alertOpen,
                lastTrackedDate = today
            )
        }

        // BR-03 / FR-27 / FR-28 / FR-29 / FR-32 / FR-37: Trigger alert once when reaching limit.
        if (decision.shouldTriggerLimitAlert) {
            flushPendingUsage(today, prefs.dailyGoalMinutes)
            val pendingTask = repository.dao.getActivePendingTask()
            repository.preferences.saveCounters(
                sessionSeconds = sessionSecondsCache,
                nextAlertSeconds = prefs.nextAlertSeconds,
                alertOpen = true,
                lastTrackedDate = today
            )
            notificationHelper.showLimitAlertNotification(
                limitMinutes = prefs.limitMinutes,
                breakMinutes = prefs.breakMinutes,
                pendingTaskTitle = pendingTask?.title,
                hideTaskOnLockScreen = prefs.hideTaskOnLockScreen
            )
            alarmPlayer.playLimitAlert(
                soundEnabled = prefs.soundEnabled,
                vibrationEnabled = prefs.vibrationEnabled
            )
            LiveMonitorBus.emitEvent(MonitorUiEvent.OpenLimitAlert)
        }

        // Update persistent monitoring notification outside a break when seconds change meaningfully.
        if (!prefs.isBreakActive && prefs.monitoringOn) {
            val currentMinuteBucket = sessionSecondsCache / 15
            if (currentMinuteBucket != lastNotificationUpdateSecond) {
                lastNotificationUpdateSecond = currentMinuteBucket
                notificationHelper.updateForegroundNotification(
                    notificationHelper.buildMonitoringNotification(
                        status = decision.updatedStatus,
                        sessionSeconds = sessionSecondsCache,
                        limitMinutes = prefs.limitMinutes
                    )
                )
            }
        }

        // Push live snapshot to Compose UI.
        LiveMonitorBus.update(
            LiveMonitorSnapshot(
                status = decision.updatedStatus,
                sessionSeconds = sessionSecondsCache,
                breakRemainingMillis = breakRemainingMillis,
                activeForegroundPackage = foregroundPkg,
                isServiceRunning = true
            )
        )

        // Stop cleanly if neither monitoring nor break is active anymore.
        if (!prefs.monitoringOn && (!prefs.isBreakActive || decision.shouldCompleteBreak)) {
            flushPendingUsage(today, prefs.dailyGoalMinutes)
            LiveMonitorBus.update(
                LiveMonitorSnapshot(
                    status = MonitoringStatus.OFF,
                    sessionSeconds = sessionSecondsCache,
                    breakRemainingMillis = 0L,
                    isServiceRunning = false
                )
            )
            stopSelf()
        }
    }

    private suspend fun flushPendingUsage(
        date: String = TimeFormatters.todayIsoDate(),
        goalMinutes: Int = 120
    ) {
        if (pendingDeltaByPackage.isEmpty()) return
        val copy = pendingDeltaByPackage.toMap()
        pendingDeltaByPackage.clear()
        secondsSinceLastFlush = 0
        repository.flushUsageDelta(
            date = date,
            goalMinutes = goalMinutes,
            pendingDeltaByPackage = copy,
            nowMillis = System.currentTimeMillis()
        )
        val prefs = repository.preferences.getSnapshot()
        repository.preferences.saveCounters(
            sessionSeconds = sessionSecondsCache,
            nextAlertSeconds = prefs.nextAlertSeconds,
            alertOpen = prefs.alertOpen,
            lastTrackedDate = date
        )
    }

    private fun isScreenOnAndUnlocked(): Boolean {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return powerManager.isInteractive && !keyguardManager.isKeyguardLocked
    }

    override fun onDestroy() {
        alarmPlayer.stop()
        overlayManager.hide()
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.focusguard.app.service.ACTION_START"
        const val ACTION_STOP = "com.focusguard.app.service.ACTION_STOP"
        const val ACTION_START_BREAK = "com.focusguard.app.service.ACTION_START_BREAK"
        const val ACTION_REMIND_LATER = "com.focusguard.app.service.ACTION_REMIND_LATER"
        const val ACTION_EMERGENCY_UNLOCK = "com.focusguard.app.service.ACTION_EMERGENCY_UNLOCK"
        const val ACTION_SILENCE_ALARM = "com.focusguard.app.service.ACTION_SILENCE_ALARM"

        const val EXTRA_BREAK_MINUTES = "extra_break_minutes"
        const val EXTRA_UNLOCK_REASON = "extra_unlock_reason"

        fun startMonitoring(context: Context) {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopMonitoring(context: Context) {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun startBreak(context: Context, breakMinutes: Int) {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = ACTION_START_BREAK
                putExtra(EXTRA_BREAK_MINUTES, breakMinutes)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun remindLater(context: Context) {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = ACTION_REMIND_LATER
            }
            context.startService(intent)
        }

        fun emergencyUnlock(context: Context, reason: String) {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = ACTION_EMERGENCY_UNLOCK
                putExtra(EXTRA_UNLOCK_REASON, reason)
            }
            context.startService(intent)
        }

        fun silenceAlarm(context: Context) {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = ACTION_SILENCE_ALARM
            }
            context.startService(intent)
        }
    }
}
