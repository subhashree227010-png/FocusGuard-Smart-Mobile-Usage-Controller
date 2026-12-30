package com.focusguard.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskValidatorAndReportTest {

    @Test
    fun taskValidatorAccepts1To100CharsAndRejects0And101() {
        assertTrue(TaskValidator.validate("") is TaskValidator.ValidationResult.Invalid)
        assertTrue(TaskValidator.validate("   ") is TaskValidator.ValidationResult.Invalid)
        assertTrue(TaskValidator.validate("a") is TaskValidator.ValidationResult.Valid)
        assertTrue(TaskValidator.validate("x".repeat(100)) is TaskValidator.ValidationResult.Valid)
        assertTrue(TaskValidator.validate("x".repeat(101)) is TaskValidator.ValidationResult.Invalid)
    }

    @Test
    fun timeFormattersFormatDurationsAndCountdownsCleanly() {
        assertEquals("0m", TimeFormatters.formatCompactDuration(0))
        assertEquals("18m", TimeFormatters.formatCompactDuration(18 * 60))
        assertEquals("1h 12m", TimeFormatters.formatCompactDuration(72 * 60))
        assertEquals("04:12", TimeFormatters.formatCountdownMmSs(252_000L))
        assertEquals("12m left", TimeFormatters.formatRemainingCompact(12 * 60))
    }

    @Test
    fun reportBuilderComputesTopAppGoalPercentAndEmptyState() {
        val summary = ReportBuilder.buildSummary(
            dateIso = "2026-12-28",
            recordedDailySeconds = 42 * 60,
            goalMinutes = 120,
            appSeconds = listOf(
                "com.google.android.youtube" to 14 * 60,
                "com.instagram.android" to 22 * 60,
                "com.kiloo.subwaysurf" to 6 * 60
            ),
            labelsByPackage = mapOf(
                "com.instagram.android" to "Instagram",
                "com.google.android.youtube" to "YouTube",
                "com.kiloo.subwaysurf" to "Subway Surfers"
            ),
            completedBreaks = 2,
            unlockEvents = emptyList(),
            tasksCompletedToday = 1,
            totalPendingTasks = 2
        )

        assertTrue(summary.hasAnyActivity)
        assertEquals("Instagram", summary.mostUsedAppName)
        assertEquals(35, summary.goalPercent)
        assertEquals(2, summary.completedBreaks)
        assertEquals(0, summary.emergencyUnlocks)
        assertEquals(1, summary.tasksCompletedToday)

        val empty = ReportBuilder.buildSummary(
            dateIso = "2026-12-27",
            recordedDailySeconds = 0,
            goalMinutes = 120,
            appSeconds = emptyList(),
            labelsByPackage = emptyMap(),
            completedBreaks = 0,
            unlockEvents = emptyList(),
            tasksCompletedToday = 0,
            totalPendingTasks = 1
        )
        assertFalse(empty.hasAnyActivity)
    }
}
