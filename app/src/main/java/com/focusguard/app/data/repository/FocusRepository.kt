package com.focusguard.app.data.repository

import com.focusguard.app.data.local.AppUsageTotal
import com.focusguard.app.data.local.BreakEventEntity
import com.focusguard.app.data.local.DailyRecordEntity
import com.focusguard.app.data.local.FocusGuardDao
import com.focusguard.app.data.local.SelectedAppEntity
import com.focusguard.app.data.local.TaskEntity
import com.focusguard.app.data.local.UnlockEventEntity
import com.focusguard.app.data.local.UsageSessionEntity
import com.focusguard.app.data.preferences.FocusPreferences
import com.focusguard.app.data.preferences.FocusPreferencesRepository
import com.focusguard.app.domain.TimeFormatters
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

/**
 * Single repository coordinating Room history storage and DataStore settings.
 */
class FocusRepository(
    val dao: FocusGuardDao,
    val preferences: FocusPreferencesRepository,
    val installedAppsRepository: InstalledAppsRepository
) {
    val preferencesFlow: Flow<FocusPreferences> = preferences.preferencesFlow
    val selectedAppsFlow: Flow<List<SelectedAppEntity>> = dao.observeSelectedApps()
    val allTasksFlow: Flow<List<TaskEntity>> = dao.observeAllTasks()
    val pendingTasksFlow: Flow<List<TaskEntity>> = dao.observePendingTasks()
    val activePendingTaskFlow: Flow<TaskEntity?> = dao.observeActivePendingTask()
    val completedTasksFlow: Flow<List<TaskEntity>> = dao.observeCompletedTasks()

    fun observeDailyRecord(date: String): Flow<DailyRecordEntity?> = dao.observeDailyRecord(date)
    fun observeAppTotals(date: String): Flow<List<AppUsageTotal>> = dao.observeAppTotalsForDate(date)
    fun observeBreaks(date: String): Flow<List<BreakEventEntity>> = dao.observeBreaksForDate(date)
    fun observeCompletedBreaksCount(date: String): Flow<Int> = dao.observeCompletedBreaksCount(date)

    fun observeUnlockEventsForDate(date: String): Flow<List<UnlockEventEntity>> {
        val (start, end) = dayEpochBounds(date)
        return dao.observeUnlockEventsBetween(start, end)
    }

    suspend fun ensureDailyRecord(date: String, goalMinutes: Int): DailyRecordEntity {
        val existing = dao.getDailyRecord(date)
        if (existing != null) return existing
        val created = DailyRecordEntity(date = date, totalSeconds = 0, goalMinutes = goalMinutes)
        dao.upsertDailyRecord(created)
        return created
    }

    suspend fun saveRecreationalSelection(selected: Map<String, String>) {
        val existing = dao.getSelectedApps().associateBy { it.packageName }
        dao.clearAllRecreationalFlags()
        val updated = selected.map { (pkg, label) ->
            val current = existing[pkg]
            SelectedAppEntity(
                packageName = pkg,
                appLabel = label,
                isRecreational = true,
                isStudy = current?.isStudy ?: false
            )
        }
        if (updated.isNotEmpty()) {
            dao.upsertSelectedApps(updated)
        }
        dao.pruneUnselectedApps()
    }

    suspend fun saveStudySelection(selected: Map<String, String>) {
        val existing = dao.getSelectedApps().associateBy { it.packageName }
        dao.clearAllStudyFlags()
        val updated = selected.map { (pkg, label) ->
            val current = existing[pkg]
            SelectedAppEntity(
                packageName = pkg,
                appLabel = label,
                isRecreational = current?.isRecreational ?: false,
                isStudy = true
            )
        }
        if (updated.isNotEmpty()) {
            dao.upsertSelectedApps(updated)
        }
        dao.pruneUnselectedApps()
    }

    suspend fun addTask(title: String): Result<Long> {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Please enter a task."))
        if (trimmed.length > 100) {
            return Result.failure(IllegalArgumentException("Task must be 100 characters or fewer."))
        }
        return runCatching {
            dao.insertTask(
                TaskEntity(
                    title = trimmed,
                    status = TaskEntity.STATUS_PENDING,
                    isPinned = false,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun editTask(task: TaskEntity, newTitle: String): Result<Unit> {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Task cannot be empty."))
        if (trimmed.length > 100) {
            return Result.failure(IllegalArgumentException("Task must be 100 characters or fewer."))
        }
        return runCatching {
            dao.updateTask(task.copy(title = trimmed))
        }
    }

    suspend fun togglePinTask(task: TaskEntity) {
        if (task.status != TaskEntity.STATUS_PENDING) return
        if (task.isPinned) {
            dao.unpinTask(task.id)
        } else {
            dao.pinTaskExclusive(task.id)
        }
    }

    suspend fun markTaskDone(taskId: Long) {
        dao.markTaskDone(taskId, System.currentTimeMillis())
    }

    suspend fun deleteTask(taskId: Long) {
        dao.deleteTask(taskId)
    }

    suspend fun flushUsageDelta(
        date: String,
        goalMinutes: Int,
        pendingDeltaByPackage: Map<String, Int>,
        nowMillis: Long
    ) {
        if (pendingDeltaByPackage.isEmpty()) return
        ensureDailyRecord(date, goalMinutes)
        var totalAdded = 0
        for ((pkg, deltaSeconds) in pendingDeltaByPackage) {
            if (deltaSeconds <= 0) continue
            dao.insertUsageSession(
                UsageSessionEntity(
                    packageName = pkg,
                    date = date,
                    startTimeMillis = nowMillis - (deltaSeconds * 1000L),
                    durationSeconds = deltaSeconds
                )
            )
            totalAdded += deltaSeconds
        }
        if (totalAdded > 0) {
            dao.addSecondsToDailyRecord(date, totalAdded)
        }
    }

    suspend fun startBreak(plannedMinutes: Int, taskId: Long?): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val safeMinutes = plannedMinutes.coerceIn(
            FocusPreferences.MIN_BREAK_MINUTES,
            FocusPreferences.MAX_BREAK_MINUTES
        )
        val endEpochMillis = now + (safeMinutes * 60_000L)
        val today = TimeFormatters.todayIsoDate()
        val breakId = dao.insertBreakEvent(
            BreakEventEntity(
                date = today,
                startTimeMillis = now,
                endTimeMillis = null,
                plannedMinutes = safeMinutes,
                status = BreakEventEntity.STATUS_ACTIVE,
                taskId = taskId
            )
        )
        preferences.saveActiveBreak(breakId, endEpochMillis, safeMinutes)
        return breakId to endEpochMillis
    }

    suspend fun completeBreak(breakId: Long, limitMinutes: Int) {
        val now = System.currentTimeMillis()
        if (breakId > 0L) {
            dao.closeBreakEvent(breakId, BreakEventEntity.STATUS_COMPLETED, now)
        }
        preferences.clearActiveBreakAndResetSession(limitMinutes, showFinishedBanner = true)
    }

    suspend fun emergencyUnlockBreak(breakId: Long, reason: String, limitMinutes: Int) {
        val now = System.currentTimeMillis()
        val safeReason = if (reason in UnlockEventEntity.ALL_REASONS) {
            reason
        } else {
            UnlockEventEntity.REASON_OTHER
        }
        if (breakId > 0L) {
            dao.closeBreakEvent(breakId, BreakEventEntity.STATUS_UNLOCKED, now)
            dao.insertUnlockEvent(
                UnlockEventEntity(
                    breakId = breakId,
                    timeMillis = now,
                    reason = safeReason
                )
            )
        }
        // Per FR-53: Unlocked break does NOT count as completed; session counter resets.
        preferences.clearActiveBreakAndResetSession(limitMinutes, showFinishedBanner = false)
    }

    suspend fun pruneOldData() {
        val cutoffDate = LocalDate.now().minusDays(30)
        val cutoffIso = cutoffDate.toString()
        val cutoffMillis = cutoffDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        dao.deleteSessionsBefore(cutoffIso)
        dao.deleteDailyRecordsBefore(cutoffIso)
        dao.deleteBreaksBefore(cutoffIso)
        dao.deleteUnlocksBefore(cutoffMillis)
    }

    suspend fun deleteAllDataAndReset() {
        dao.deleteAllData()
        preferences.clearAll()
    }

    fun dayEpochBounds(dateIso: String): Pair<Long, Long> {
        val localDate = runCatching { LocalDate.parse(dateIso) }.getOrElse { LocalDate.now() }
        val zone = ZoneId.systemDefault()
        val start = localDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = localDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
        return start to end
    }
}
