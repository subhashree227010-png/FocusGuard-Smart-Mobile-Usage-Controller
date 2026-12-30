package com.focusguard.app.domain

/**
 * Pure Kotlin state & rule engine matching SRS Section 5 (BR-01 to BR-11).
 * Kept completely separate from Android UI and services so it is fully unit-testable (NFR-13).
 */
enum class MonitoringStatus(val displayLabel: String) {
    OFF("Off"),
    MONITORING("Monitoring"),
    STUDY_MODE("Study Mode"),
    ON_BREAK("On Break"),
    PERMISSION_NEEDED("Permission Needed")
}

data class RuleEngineInput(
    val nowEpochMillis: Long,
    val todayIsoDate: String,
    val lastTrackedDate: String,
    val monitoringOn: Boolean,
    val hasUsageAccess: Boolean,
    val screenUnlockedAndOn: Boolean,
    val foregroundPackage: String?,
    val protectedPackages: Set<String>,
    val recreationalPackages: Set<String>,
    val studyPackages: Set<String>,
    val studyModeOn: Boolean,
    val studyModeAutoEndMillis: Long,
    val sessionSeconds: Int,
    val nextAlertSeconds: Int,
    val limitMinutes: Int,
    val alertOpen: Boolean,
    val breakActive: Boolean,
    val breakEndEpochMillis: Long
)

data class RuleEngineDecision(
    val updatedStatus: MonitoringStatus,
    val shouldResetForNewDay: Boolean = false,
    val shouldEndStudyModeAuto: Boolean = false,
    val shouldHandlePermissionRemoved: Boolean = false,
    val shouldAddSecond: Boolean = false,
    val packageToCount: String? = null,
    val newSessionSeconds: Int,
    val shouldTriggerLimitAlert: Boolean = false,
    val shouldShowBreakOverlay: Boolean = false,
    val shouldHideBreakOverlay: Boolean = false,
    val shouldCompleteBreak: Boolean = false
)

object FocusRuleEngine {

    const val SNOOZE_SECONDS = 5 * 60

    /**
     * Evaluates one 1-second tick following SRS Section 5.1 & 5.2 pseudocode.
     */
    fun evaluateTick(input: RuleEngineInput): RuleEngineDecision {
        // BR-10: A required permission is removed -> stop affected features and tell the user.
        if ((input.monitoringOn || input.breakActive) && !input.hasUsageAccess) {
            return RuleEngineDecision(
                updatedStatus = MonitoringStatus.PERMISSION_NEEDED,
                shouldHandlePermissionRemoved = true,
                newSessionSeconds = input.sessionSeconds,
                shouldHideBreakOverlay = true
            )
        }

        // BR-09: Local date changed -> start a new daily record and reset session counter.
        val dateChanged = input.lastTrackedDate.isNotEmpty() &&
            input.lastTrackedDate != input.todayIsoDate
        val effectiveSessionSeconds = if (dateChanged) 0 else input.sessionSeconds

        // FR-59: Optional Study Mode automatic end timer.
        val studyAutoEnded = input.studyModeOn &&
            input.studyModeAutoEndMillis > 0L &&
            input.nowEpochMillis >= input.studyModeAutoEndMillis
        val effectiveStudyMode = input.studyModeOn && !studyAutoEnded

        // If a break is active, break rules take priority over counting rules (BR-06, BR-07).
        if (input.breakActive) {
            // BR-07: Countdown reached zero -> restore access, notify, record, reset session.
            if (input.nowEpochMillis >= input.breakEndEpochMillis) {
                return RuleEngineDecision(
                    updatedStatus = when {
                        !input.monitoringOn -> MonitoringStatus.OFF
                        effectiveStudyMode -> MonitoringStatus.STUDY_MODE
                        else -> MonitoringStatus.MONITORING
                    },
                    shouldResetForNewDay = dateChanged,
                    shouldEndStudyModeAuto = studyAutoEnded,
                    newSessionSeconds = 0,
                    shouldHideBreakOverlay = true,
                    shouldCompleteBreak = true
                )
            }

            // BR-06: Show break overlay ONLY over restricted recreational apps (never protected or study apps).
            val fg = input.foregroundPackage
            val shouldRestrictForeground = input.screenUnlockedAndOn &&
                fg != null &&
                fg !in input.protectedPackages &&
                fg in input.recreationalPackages &&
                !(effectiveStudyMode && fg in input.studyPackages)

            return RuleEngineDecision(
                updatedStatus = MonitoringStatus.ON_BREAK,
                shouldResetForNewDay = dateChanged,
                shouldEndStudyModeAuto = studyAutoEnded,
                newSessionSeconds = effectiveSessionSeconds,
                shouldShowBreakOverlay = shouldRestrictForeground,
                shouldHideBreakOverlay = !shouldRestrictForeground
            )
        }

        // BR-11: Monitoring is off outside a break -> no counting, no alerts, no overlay.
        if (!input.monitoringOn) {
            return RuleEngineDecision(
                updatedStatus = if (!input.hasUsageAccess) {
                    MonitoringStatus.PERMISSION_NEEDED
                } else {
                    MonitoringStatus.OFF
                },
                shouldResetForNewDay = dateChanged,
                shouldEndStudyModeAuto = studyAutoEnded,
                newSessionSeconds = effectiveSessionSeconds,
                shouldHideBreakOverlay = true
            )
        }

        val currentStatus = if (effectiveStudyMode) {
            MonitoringStatus.STUDY_MODE
        } else {
            MonitoringStatus.MONITORING
        }

        // FR-21: Do not count while screen is off or locked.
        if (!input.screenUnlockedAndOn) {
            return RuleEngineDecision(
                updatedStatus = currentStatus,
                shouldResetForNewDay = dateChanged,
                shouldEndStudyModeAuto = studyAutoEnded,
                newSessionSeconds = effectiveSessionSeconds,
                shouldHideBreakOverlay = true
            )
        }

        val fg = input.foregroundPackage
        if (fg == null || fg in input.protectedPackages) {
            return RuleEngineDecision(
                updatedStatus = currentStatus,
                shouldResetForNewDay = dateChanged,
                shouldEndStudyModeAuto = studyAutoEnded,
                newSessionSeconds = effectiveSessionSeconds,
                shouldHideBreakOverlay = true
            )
        }

        // BR-02 / FR-56: Study Mode overrides recreational selection for educational apps.
        if (effectiveStudyMode && fg in input.studyPackages) {
            return RuleEngineDecision(
                updatedStatus = currentStatus,
                shouldResetForNewDay = dateChanged,
                shouldEndStudyModeAuto = studyAutoEnded,
                newSessionSeconds = effectiveSessionSeconds,
                shouldHideBreakOverlay = true
            )
        }

        // BR-01: Add 1 second if foreground app is a selected recreational app.
        if (fg in input.recreationalPackages) {
            val newSession = effectiveSessionSeconds + 1
            val effectiveNextAlert = if (dateChanged) {
                input.limitMinutes * 60
            } else {
                input.nextAlertSeconds
            }
            // BR-03 / FR-32: Trigger alert once when session >= next alert point and no alert is open.
            val shouldAlert = newSession >= effectiveNextAlert && !input.alertOpen
            return RuleEngineDecision(
                updatedStatus = currentStatus,
                shouldResetForNewDay = dateChanged,
                shouldEndStudyModeAuto = studyAutoEnded,
                shouldAddSecond = true,
                packageToCount = fg,
                newSessionSeconds = newSession,
                shouldTriggerLimitAlert = shouldAlert,
                shouldHideBreakOverlay = true
            )
        }

        return RuleEngineDecision(
            updatedStatus = currentStatus,
            shouldResetForNewDay = dateChanged,
            shouldEndStudyModeAuto = studyAutoEnded,
            newSessionSeconds = effectiveSessionSeconds,
            shouldHideBreakOverlay = true
        )
    }

    /**
     * BR-05 / FR-31: Compute next alert threshold after "Remind me later" (+5 counted minutes).
     */
    fun nextAlertAfterSnooze(currentSessionSeconds: Int): Int {
        return currentSessionSeconds + SNOOZE_SECONDS
    }

    /**
     * Computes status badge display state for Dashboard UI-03 (FR-09).
     */
    fun resolveDisplayStatus(
        hasUsageAccess: Boolean,
        isBreakActive: Boolean,
        monitoringOn: Boolean,
        studyModeOn: Boolean
    ): MonitoringStatus {
        return when {
            !hasUsageAccess -> MonitoringStatus.PERMISSION_NEEDED
            isBreakActive -> MonitoringStatus.ON_BREAK
            !monitoringOn -> MonitoringStatus.OFF
            studyModeOn -> MonitoringStatus.STUDY_MODE
            else -> MonitoringStatus.MONITORING
        }
    }

    /**
     * FR-37: Formats friendly, non-judging reminder copy referencing the user's pending task.
     */
    fun formatTaskReminder(taskTitle: String?): String {
        val clean = taskTitle?.trim().orEmpty()
        if (clean.isEmpty()) {
            return "Take a short breather, stretch, and step away from the screen."
        }
        val loweredFirst = clean.replaceFirstChar { it.lowercase() }
        return "Hey, you planned to $loweredFirst."
    }
}
