package com.focusguard.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests covering every business rule BR-01 to BR-11 from SRS Section 5.
 */
class FocusRuleEngineTest {

    private fun baseInput(
        monitoringOn: Boolean = true,
        hasUsageAccess: Boolean = true,
        screenUnlockedAndOn: Boolean = true,
        foregroundPackage: String? = "com.instagram.android",
        studyModeOn: Boolean = false,
        studyModeAutoEndMillis: Long = 0L,
        sessionSeconds: Int = 0,
        nextAlertSeconds: Int = 30 * 60,
        limitMinutes: Int = 30,
        alertOpen: Boolean = false,
        breakActive: Boolean = false,
        breakEndEpochMillis: Long = 0L,
        lastTrackedDate: String = "2026-12-28",
        todayIsoDate: String = "2026-12-28",
        nowEpochMillis: Long = 1_000_000L
    ) = RuleEngineInput(
        nowEpochMillis = nowEpochMillis,
        todayIsoDate = todayIsoDate,
        lastTrackedDate = lastTrackedDate,
        monitoringOn = monitoringOn,
        hasUsageAccess = hasUsageAccess,
        screenUnlockedAndOn = screenUnlockedAndOn,
        foregroundPackage = foregroundPackage,
        protectedPackages = setOf("com.focusguard.app", "com.android.dialer", "com.android.settings"),
        recreationalPackages = setOf("com.instagram.android", "com.google.android.youtube"),
        studyPackages = setOf("com.google.android.youtube", "org.khanacademy.android"),
        studyModeOn = studyModeOn,
        studyModeAutoEndMillis = studyModeAutoEndMillis,
        sessionSeconds = sessionSeconds,
        nextAlertSeconds = nextAlertSeconds,
        limitMinutes = limitMinutes,
        alertOpen = alertOpen,
        breakActive = breakActive,
        breakEndEpochMillis = breakEndEpochMillis
    )

    @Test
    fun br01_countsOneSecondForSelectedRecreationalAppWhenUnlocked() {
        val decision = FocusRuleEngine.evaluateTick(baseInput(sessionSeconds = 100))
        assertEquals(MonitoringStatus.MONITORING, decision.updatedStatus)
        assertTrue(decision.shouldAddSecond)
        assertEquals("com.instagram.android", decision.packageToCount)
        assertEquals(101, decision.newSessionSeconds)
        assertFalse(decision.shouldTriggerLimitAlert)
    }

    @Test
    fun br01_doesNotCountWhenScreenLockedOrOff() {
        val decision = FocusRuleEngine.evaluateTick(baseInput(screenUnlockedAndOn = false, sessionSeconds = 100))
        assertFalse(decision.shouldAddSecond)
        assertNull(decision.packageToCount)
        assertEquals(100, decision.newSessionSeconds)
    }

    @Test
    fun br02_studyModeExcludesAppEvenIfAlsoMarkedRecreational() {
        val decision = FocusRuleEngine.evaluateTick(
            baseInput(
                foregroundPackage = "com.google.android.youtube",
                studyModeOn = true,
                sessionSeconds = 500
            )
        )
        assertEquals(MonitoringStatus.STUDY_MODE, decision.updatedStatus)
        assertFalse(decision.shouldAddSecond)
        assertFalse(decision.shouldShowBreakOverlay)
        assertEquals(500, decision.newSessionSeconds)
    }

    @Test
    fun br02_studyModeStillCountsOtherRecreationalApps() {
        val decision = FocusRuleEngine.evaluateTick(
            baseInput(
                foregroundPackage = "com.instagram.android",
                studyModeOn = true,
                sessionSeconds = 500
            )
        )
        assertEquals(MonitoringStatus.STUDY_MODE, decision.updatedStatus)
        assertTrue(decision.shouldAddSecond)
        assertEquals(501, decision.newSessionSeconds)
    }

    @Test
    fun fr59_studyModeAutoEndsWhenTimerReached() {
        val decision = FocusRuleEngine.evaluateTick(
            baseInput(
                foregroundPackage = "com.google.android.youtube",
                studyModeOn = true,
                studyModeAutoEndMillis = 1_000_000L,
                nowEpochMillis = 1_000_500L,
                sessionSeconds = 10
            )
        )
        assertTrue(decision.shouldEndStudyModeAuto)
        assertEquals(MonitoringStatus.MONITORING, decision.updatedStatus)
        assertTrue(decision.shouldAddSecond)
    }

    @Test
    fun br03_triggersAlertOnceAtLimitAndPreventsDuplicates() {
        val firstHit = FocusRuleEngine.evaluateTick(
            baseInput(sessionSeconds = 1799, nextAlertSeconds = 1800, alertOpen = false)
        )
        assertTrue(firstHit.shouldTriggerLimitAlert)
        assertEquals(1800, firstHit.newSessionSeconds)

        val duplicateTick = FocusRuleEngine.evaluateTick(
            baseInput(sessionSeconds = 1800, nextAlertSeconds = 1800, alertOpen = true)
        )
        assertFalse(duplicateTick.shouldTriggerLimitAlert)
    }

    @Test
    fun br05_remindMeLaterAddsFiveMinutes() {
        assertEquals(2100, FocusRuleEngine.nextAlertAfterSnooze(1800))
    }

    @Test
    fun br06_breakShowsOverlayOnlyOverRestrictedApp() {
        val onRestricted = FocusRuleEngine.evaluateTick(
            baseInput(
                foregroundPackage = "com.instagram.android",
                breakActive = true,
                breakEndEpochMillis = 2_000_000L
            )
        )
        assertEquals(MonitoringStatus.ON_BREAK, onRestricted.updatedStatus)
        assertTrue(onRestricted.shouldShowBreakOverlay)

        val onDialer = FocusRuleEngine.evaluateTick(
            baseInput(
                foregroundPackage = "com.android.dialer",
                breakActive = true,
                breakEndEpochMillis = 2_000_000L
            )
        )
        assertFalse(onDialer.shouldShowBreakOverlay)
        assertTrue(onDialer.shouldHideBreakOverlay)
    }

    @Test
    fun br07_breakCompletesAtZeroAndResetsSession() {
        val done = FocusRuleEngine.evaluateTick(
            baseInput(
                breakActive = true,
                breakEndEpochMillis = 1_000_000L,
                nowEpochMillis = 1_000_000L,
                sessionSeconds = 1800
            )
        )
        assertTrue(done.shouldCompleteBreak)
        assertTrue(done.shouldHideBreakOverlay)
        assertEquals(0, done.newSessionSeconds)
    }

    @Test
    fun br09_localDateChangeResetsCounters() {
        val rollover = FocusRuleEngine.evaluateTick(
            baseInput(
                lastTrackedDate = "2026-12-27",
                todayIsoDate = "2026-12-28",
                sessionSeconds = 1500
            )
        )
        assertTrue(rollover.shouldResetForNewDay)
        assertEquals(1, rollover.newSessionSeconds)
    }

    @Test
    fun br10_permissionRevokedStopsFeaturesImmediately() {
        val revoked = FocusRuleEngine.evaluateTick(
            baseInput(hasUsageAccess = false, monitoringOn = true, breakActive = true)
        )
        assertEquals(MonitoringStatus.PERMISSION_NEEDED, revoked.updatedStatus)
        assertTrue(revoked.shouldHandlePermissionRemoved)
        assertTrue(revoked.shouldHideBreakOverlay)
    }

    @Test
    fun br11_stopOutsideBreakDoesNotCount() {
        val off = FocusRuleEngine.evaluateTick(baseInput(monitoringOn = false, sessionSeconds = 300))
        assertEquals(MonitoringStatus.OFF, off.updatedStatus)
        assertFalse(off.shouldAddSecond)
        assertEquals(300, off.newSessionSeconds)
    }

    @Test
    fun fr37_formatsTaskReminderFriendlyText() {
        assertEquals(
            "Hey, you planned to help your mother.",
            FocusRuleEngine.formatTaskReminder("Help your mother")
        )
    }
}
