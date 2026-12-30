package com.focusguard.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.focusDataStore: DataStore<Preferences> by preferencesDataStore(name = "focusguard_prefs")

/**
 * Snapshot of all persisted DataStore settings & runtime state (SRS Section 8.3).
 */
data class FocusPreferences(
    val onboardingCompleted: Boolean = false,
    val limitMinutes: Int = DEFAULT_LIMIT_MINUTES,
    val breakMinutes: Int = DEFAULT_BREAK_MINUTES,
    val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val studyModeOn: Boolean = false,
    val studyModeAutoEndMillis: Long = 0L,
    val monitoringOn: Boolean = false,
    val sessionSeconds: Int = 0,
    val nextAlertSeconds: Int = DEFAULT_LIMIT_MINUTES * 60,
    val alertOpen: Boolean = false,
    val activeBreakId: Long = 0L,
    val activeBreakEndEpochMillis: Long = 0L,
    val activeBreakPlannedMinutes: Int = DEFAULT_BREAK_MINUTES,
    val lastTrackedDate: String = "",
    val hideTaskOnLockScreen: Boolean = true,
    val darkMode: Boolean = false,
    val permissionNeededReason: String = "",
    val showBreakFinishedBanner: Boolean = false
) {
    val isBreakActive: Boolean
        get() = activeBreakId > 0L && activeBreakEndEpochMillis > 0L

    companion object {
        const val DEFAULT_LIMIT_MINUTES = 30
        const val DEFAULT_BREAK_MINUTES = 5
        const val DEFAULT_DAILY_GOAL_MINUTES = 120
        val ALLOWED_LIMITS = listOf(20, 30, 45, 60)
        const val MIN_BREAK_MINUTES = 1
        const val MAX_BREAK_MINUTES = 15
        const val SNOOZE_MINUTES = 5
    }
}

class FocusPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LIMIT_MINUTES = intPreferencesKey("limit_minutes")
        val BREAK_MINUTES = intPreferencesKey("break_minutes")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val STUDY_MODE_ON = booleanPreferencesKey("study_mode_on")
        val STUDY_MODE_AUTO_END = longPreferencesKey("study_mode_auto_end_millis")
        val MONITORING_ON = booleanPreferencesKey("monitoring_on")
        val SESSION_SECONDS = intPreferencesKey("session_seconds")
        val NEXT_ALERT_SECONDS = intPreferencesKey("next_alert_seconds")
        val ALERT_OPEN = booleanPreferencesKey("alert_open")
        val ACTIVE_BREAK_ID = longPreferencesKey("active_break_id")
        val ACTIVE_BREAK_END = longPreferencesKey("active_break_end_epoch_millis")
        val ACTIVE_BREAK_PLANNED_MINS = intPreferencesKey("active_break_planned_minutes")
        val LAST_TRACKED_DATE = stringPreferencesKey("last_tracked_date")
        val HIDE_TASK_LOCK_SCREEN = booleanPreferencesKey("hide_task_on_lock_screen")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val PERMISSION_NEEDED_REASON = stringPreferencesKey("permission_needed_reason")
        val SHOW_BREAK_FINISHED = booleanPreferencesKey("show_break_finished_banner")
    }

    val preferencesFlow: Flow<FocusPreferences> = context.focusDataStore.data.map { prefs ->
        val limit = prefs[Keys.LIMIT_MINUTES] ?: FocusPreferences.DEFAULT_LIMIT_MINUTES
        FocusPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            limitMinutes = limit,
            breakMinutes = prefs[Keys.BREAK_MINUTES] ?: FocusPreferences.DEFAULT_BREAK_MINUTES,
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: FocusPreferences.DEFAULT_DAILY_GOAL_MINUTES,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            studyModeOn = prefs[Keys.STUDY_MODE_ON] ?: false,
            studyModeAutoEndMillis = prefs[Keys.STUDY_MODE_AUTO_END] ?: 0L,
            monitoringOn = prefs[Keys.MONITORING_ON] ?: false,
            sessionSeconds = prefs[Keys.SESSION_SECONDS] ?: 0,
            nextAlertSeconds = prefs[Keys.NEXT_ALERT_SECONDS] ?: (limit * 60),
            alertOpen = prefs[Keys.ALERT_OPEN] ?: false,
            activeBreakId = prefs[Keys.ACTIVE_BREAK_ID] ?: 0L,
            activeBreakEndEpochMillis = prefs[Keys.ACTIVE_BREAK_END] ?: 0L,
            activeBreakPlannedMinutes = prefs[Keys.ACTIVE_BREAK_PLANNED_MINS] ?: FocusPreferences.DEFAULT_BREAK_MINUTES,
            lastTrackedDate = prefs[Keys.LAST_TRACKED_DATE] ?: "",
            hideTaskOnLockScreen = prefs[Keys.HIDE_TASK_LOCK_SCREEN] ?: true,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            permissionNeededReason = prefs[Keys.PERMISSION_NEEDED_REASON] ?: "",
            showBreakFinishedBanner = prefs[Keys.SHOW_BREAK_FINISHED] ?: false
        )
    }

    suspend fun getSnapshot(): FocusPreferences = preferencesFlow.first()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.focusDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateLimitsAndBreak(limitMinutes: Int, breakMinutes: Int, dailyGoalMinutes: Int) {
        val safeLimit = if (limitMinutes in FocusPreferences.ALLOWED_LIMITS) {
            limitMinutes
        } else {
            FocusPreferences.DEFAULT_LIMIT_MINUTES
        }
        val safeBreak = breakMinutes.coerceIn(
            FocusPreferences.MIN_BREAK_MINUTES,
            FocusPreferences.MAX_BREAK_MINUTES
        )
        val safeGoal = dailyGoalMinutes.coerceAtLeast(10)
        context.focusDataStore.edit { prefs ->
            val currentSession = prefs[Keys.SESSION_SECONDS] ?: 0
            val currentAlertOpen = prefs[Keys.ALERT_OPEN] ?: false
            prefs[Keys.LIMIT_MINUTES] = safeLimit
            prefs[Keys.BREAK_MINUTES] = safeBreak
            prefs[Keys.DAILY_GOAL_MINUTES] = safeGoal
            // Keep nextAlertSeconds consistent when changing limits before an alert is open.
            if (!currentAlertOpen && currentSession < safeLimit * 60) {
                prefs[Keys.NEXT_ALERT_SECONDS] = safeLimit * 60
            }
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.focusDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.focusDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setHideTaskOnLockScreen(enabled: Boolean) {
        context.focusDataStore.edit { it[Keys.HIDE_TASK_LOCK_SCREEN] = enabled }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.focusDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setStudyMode(enabled: Boolean, autoEndMillis: Long = 0L) {
        context.focusDataStore.edit {
            it[Keys.STUDY_MODE_ON] = enabled
            it[Keys.STUDY_MODE_AUTO_END] = if (enabled) autoEndMillis else 0L
        }
    }

    suspend fun setMonitoringOn(enabled: Boolean) {
        context.focusDataStore.edit {
            it[Keys.MONITORING_ON] = enabled
            if (enabled) {
                it[Keys.PERMISSION_NEEDED_REASON] = ""
            } else {
                it[Keys.ALERT_OPEN] = false
            }
        }
    }

    suspend fun setPermissionNeeded(reason: String) {
        context.focusDataStore.edit {
            it[Keys.PERMISSION_NEEDED_REASON] = reason
            if (reason.isNotEmpty()) {
                it[Keys.MONITORING_ON] = false
                it[Keys.ALERT_OPEN] = false
            }
        }
    }

    suspend fun saveCounters(
        sessionSeconds: Int,
        nextAlertSeconds: Int,
        alertOpen: Boolean,
        lastTrackedDate: String
    ) {
        context.focusDataStore.edit {
            it[Keys.SESSION_SECONDS] = sessionSeconds.coerceAtLeast(0)
            it[Keys.NEXT_ALERT_SECONDS] = nextAlertSeconds.coerceAtLeast(0)
            it[Keys.ALERT_OPEN] = alertOpen
            it[Keys.LAST_TRACKED_DATE] = lastTrackedDate
        }
    }

    suspend fun setAlertOpen(open: Boolean) {
        context.focusDataStore.edit { it[Keys.ALERT_OPEN] = open }
    }

    suspend fun snoozeAlert(currentSessionSeconds: Int) {
        val nextAlert = currentSessionSeconds + (FocusPreferences.SNOOZE_MINUTES * 60)
        context.focusDataStore.edit {
            it[Keys.ALERT_OPEN] = false
            it[Keys.NEXT_ALERT_SECONDS] = nextAlert
        }
    }

    suspend fun saveActiveBreak(
        breakId: Long,
        endEpochMillis: Long,
        plannedMinutes: Int
    ) {
        context.focusDataStore.edit {
            it[Keys.ACTIVE_BREAK_ID] = breakId
            it[Keys.ACTIVE_BREAK_END] = endEpochMillis
            it[Keys.ACTIVE_BREAK_PLANNED_MINS] = plannedMinutes
            it[Keys.ALERT_OPEN] = false
            it[Keys.SHOW_BREAK_FINISHED] = false
        }
    }

    suspend fun clearActiveBreakAndResetSession(
        limitMinutes: Int,
        showFinishedBanner: Boolean
    ) {
        context.focusDataStore.edit {
            it[Keys.ACTIVE_BREAK_ID] = 0L
            it[Keys.ACTIVE_BREAK_END] = 0L
            it[Keys.SESSION_SECONDS] = 0
            it[Keys.NEXT_ALERT_SECONDS] = limitMinutes * 60
            it[Keys.ALERT_OPEN] = false
            it[Keys.SHOW_BREAK_FINISHED] = showFinishedBanner
        }
    }

    suspend fun setShowBreakFinishedBanner(show: Boolean) {
        context.focusDataStore.edit { it[Keys.SHOW_BREAK_FINISHED] = show }
    }

    suspend fun resetForNewDay(todayDate: String, limitMinutes: Int) {
        context.focusDataStore.edit {
            it[Keys.LAST_TRACKED_DATE] = todayDate
            it[Keys.SESSION_SECONDS] = 0
            it[Keys.NEXT_ALERT_SECONDS] = limitMinutes * 60
            it[Keys.ALERT_OPEN] = false
        }
    }

    suspend fun clearAll() {
        context.focusDataStore.edit { it.clear() }
    }
}
