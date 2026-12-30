package com.focusguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.focusguard.app.data.local.TaskEntity
import com.focusguard.app.data.preferences.FocusPreferences
import com.focusguard.app.domain.MonitoringStatus
import com.focusguard.app.domain.TaskValidator
import com.focusguard.app.domain.TimeFormatters
import com.focusguard.app.ui.components.FocusBrandHeader
import com.focusguard.app.ui.components.FocusCard
import com.focusguard.app.ui.components.PrimaryPillButton
import com.focusguard.app.ui.components.ProgressRing
import com.focusguard.app.ui.components.SoftPillButton
import com.focusguard.app.ui.components.StatusPill
import com.focusguard.app.ui.theme.FocusTheme
import com.focusguard.app.util.PermissionStatusSnapshot

/**
 * UI-03 Home Dashboard matching the FocusGuard Stitch design and SRS FR-07 to FR-12.
 */
@Composable
fun DashboardScreen(
    todayDateIso: String,
    preferences: FocusPreferences,
    permissions: PermissionStatusSnapshot,
    displayStatus: MonitoringStatus,
    sessionSeconds: Int,
    todayTotalSeconds: Int,
    completedBreaksToday: Int,
    monitoredAppsCount: Int,
    activeTask: TaskEntity?,
    onToggleDarkMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenStudyMode: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenCountdown: () -> Unit,
    onStartMonitoring: () -> Unit,
    onStopMonitoring: () -> Unit,
    onAddTask: (title: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onAddQuickTaskAndStart: (String) -> Unit,
    onMarkTaskDone: (Long) -> Unit,
    onToggleStudyMode: (Boolean) -> Unit
) {
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showTaskPromptDialog by remember { mutableStateOf(false) }

    val limitSeconds = (preferences.limitMinutes * 60).coerceAtLeast(60)
    val remainingSeconds = (limitSeconds - sessionSeconds).coerceAtLeast(0)
    val ringProgress = (sessionSeconds.toFloat() / limitSeconds.toFloat()).coerceIn(0f, 1f)
    val safeTodayTotal = maxOf(todayTotalSeconds, sessionSeconds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        FocusBrandHeader(
            subtitle = TimeFormatters.formatHeaderDate(todayDateIso),
            darkMode = preferences.darkMode,
            onToggleDarkMode = onToggleDarkMode,
            onSettingsClick = onOpenSettings
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status badge row (icon + text + color - NFR-11)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (displayStatus) {
                    MonitoringStatus.MONITORING -> StatusPill(
                        label = "Monitoring",
                        icon = Icons.Filled.Shield,
                        containerColor = FocusTheme.semantics.successContainer,
                        contentColor = FocusTheme.semantics.onSuccessContainer
                    )
                    MonitoringStatus.STUDY_MODE -> StatusPill(
                        label = "Study Mode",
                        icon = Icons.Filled.School,
                        containerColor = FocusTheme.semantics.studyPurple.copy(alpha = 0.14f),
                        contentColor = FocusTheme.semantics.studyPurple
                    )
                    MonitoringStatus.ON_BREAK -> StatusPill(
                        label = "On Break",
                        icon = Icons.Filled.HourglassTop,
                        containerColor = FocusTheme.semantics.studyPurple,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                    MonitoringStatus.PERMISSION_NEEDED -> StatusPill(
                        label = "Permission Needed",
                        icon = Icons.Filled.WarningAmber,
                        containerColor = FocusTheme.semantics.warningContainer,
                        contentColor = FocusTheme.semantics.onWarningContainer
                    )
                    MonitoringStatus.OFF -> StatusPill(
                        label = "Off",
                        icon = Icons.Filled.PauseCircleOutline,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "$monitoredAppsCount app${if (monitoredAppsCount == 1) "" else "s"} active",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Friendly banner if Usage Access or Overlay permission is missing (FR-04, FR-06)
            if (!permissions.usageAccessGranted) {
                FocusCard(
                    containerColor = FocusTheme.semantics.warningContainer,
                    borderColor = FocusTheme.semantics.warning.copy(alpha = 0.35f),
                    cornerRadius = 16.dp,
                    modifier = Modifier.clickable { onOpenPermissions() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = FocusTheme.semantics.onWarningContainer
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Monitoring is off. Usage Access is needed to measure app time. Tap to fix.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FocusTheme.semantics.onWarningContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else if (!permissions.overlayGranted) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPermissions() }
                ) {
                    Text(
                        text = "Reminders are active, but app restriction is off until Display over apps is allowed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Main Session Progress Card
            FocusCard(cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Session progress",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${preferences.limitMinutes}m limit",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    val ringColor = when (displayStatus) {
                        MonitoringStatus.STUDY_MODE, MonitoringStatus.ON_BREAK ->
                            FocusTheme.semantics.studyPurple
                        else -> MaterialTheme.colorScheme.primary
                    }

                    ProgressRing(
                        progress = ringProgress,
                        activeColor = ringColor,
                        size = 196.dp,
                        strokeWidth = 14.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Time used",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TimeFormatters.formatCompactDuration(sessionSeconds),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 36.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = TimeFormatters.formatRemainingCompact(remainingSeconds),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = FocusTheme.semantics.studyPurple
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Today's total",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = TimeFormatters.formatCompactDuration(safeTodayTotal),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = " / ${TimeFormatters.formatGoalLabel(preferences.dailyGoalMinutes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Breaks today",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$completedBreaksToday done",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    when {
                        displayStatus == MonitoringStatus.ON_BREAK -> {
                            PrimaryPillButton(
                                text = "Open break countdown",
                                onClick = onOpenCountdown,
                                containerColor = FocusTheme.semantics.studyPurple,
                                leadingIcon = Icons.Filled.HourglassTop
                            )
                        }

                        preferences.monitoringOn -> {
                            PrimaryPillButton(
                                text = "Stop monitoring",
                                onClick = onStopMonitoring,
                                leadingIcon = Icons.Filled.StopCircle
                            )
                        }

                        else -> {
                            PrimaryPillButton(
                                text = "Start monitoring",
                                onClick = {
                                    if (!permissions.usageAccessGranted) {
                                        onOpenPermissions()
                                    } else if (monitoredAppsCount == 0) {
                                        onOpenApps()
                                    } else if (activeTask == null) {
                                        // FR-33: Ask for a pending task when monitoring starts and none exists.
                                        showTaskPromptDialog = true
                                    } else {
                                        onStartMonitoring()
                                    }
                                },
                                leadingIcon = Icons.Filled.PlayArrow
                            )
                        }
                    }
                }
            }

            // Next Responsibility Card (FR-11, FR-37)
            FocusCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TaskAlt,
                            contentDescription = null,
                            tint = FocusTheme.semantics.studyPurple,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Next responsibility",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeTask?.isPinned == true) {
                            Text(
                                text = "Pinned",
                                style = MaterialTheme.typography.labelMedium,
                                color = FocusTheme.semantics.studyPurple
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (activeTask != null) {
                        Text(
                            text = activeTask.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Shown in your next break reminder",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onMarkTaskDone(activeTask.id) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FocusTheme.semantics.studyPurple,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mark done", style = MaterialTheme.typography.labelLarge)
                            }
                            SoftPillButton(
                                text = "Add task",
                                onClick = { showAddTaskDialog = true }
                            )
                        }
                    } else {
                        Text(
                            text = "No pending task yet. Add something you want to remember today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SoftPillButton(
                            text = "Add task",
                            onClick = { showAddTaskDialog = true }
                        )
                    }
                }
            }

            // Study Mode Quick Toggle Card (FR-55, FR-58)
            FocusCard(
                cornerRadius = 20.dp,
                modifier = Modifier.clickable { onOpenStudyMode() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Study Mode",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (preferences.studyModeOn) {
                                "Active · Educational apps excluded"
                            } else {
                                "Pause limits for educational apps"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (preferences.studyModeOn) {
                                FocusTheme.semantics.studyPurple
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Switch(
                        checked = preferences.studyModeOn,
                        onCheckedChange = onToggleStudyMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                            checkedTrackColor = FocusTheme.semantics.studyPurple
                        )
                    )
                }
            }

            // Quick Links Row: Monitored Apps & Daily Report
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FocusCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenApps() }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Monitored apps",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$monitoredAppsCount recreational",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FocusCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenReport() }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                tint = FocusTheme.semantics.studyPurple
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Daily report",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "7-day summary",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Direct Add Task dialog opened by the Dashboard "Add task" button.
    if (showAddTaskDialog) {
        TaskEntryDialog(
            title = "Add responsibility",
            description = "Type what you plan to do. FocusGuard will save it immediately and show it in Next responsibility.",
            confirmLabel = "Save",
            dismissLabel = "Cancel",
            secondaryActionLabel = "Manage all tasks",
            onSecondaryAction = {
                showAddTaskDialog = false
                onOpenTasks()
            },
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { cleanedTitle, onSaveError ->
                onAddTask(
                    cleanedTitle,
                    { showAddTaskDialog = false },
                    onSaveError
                )
            }
        )
    }

    // FR-33: Optional pending task dialog when monitoring starts and none exists.
    if (showTaskPromptDialog) {
        TaskEntryDialog(
            title = "What do you plan to do?",
            description = "Enter a responsibility so FocusGuard can gently remind you when your limit is reached. You can also skip this.",
            confirmLabel = "Save & Start",
            dismissLabel = "Skip",
            onDismiss = { showTaskPromptDialog = false },
            onSkip = {
                showTaskPromptDialog = false
                onStartMonitoring()
            },
            onConfirm = { cleanedTitle, _ ->
                showTaskPromptDialog = false
                onAddQuickTaskAndStart(cleanedTitle)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEntryDialog(
    title: String,
    description: String,
    confirmLabel: String,
    dismissLabel: String,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSkip: (() -> Unit)? = null,
    onConfirm: (cleanedTitle: String, onError: (String) -> Unit) -> Unit
) {
    var taskText by remember { mutableStateOf("") }
    var taskError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        // Short delay ensures the AlertDialog window is attached before requesting focus & keyboard.
        delay(120)
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val submit: () -> Unit = {
        if (!isSaving) {
            when (val result = TaskValidator.validate(taskText)) {
                is TaskValidator.ValidationResult.Valid -> {
                    isSaving = true
                    keyboardController?.hide()
                    onConfirm(result.cleanedTitle) { err ->
                        isSaving = false
                        taskError = err
                    }
                }
                is TaskValidator.ValidationResult.Invalid -> {
                    taskError = result.message
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            keyboardController?.hide()
            onDismiss()
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = taskText,
                    onValueChange = {
                        if (it.length <= TaskValidator.MAX_LENGTH) {
                            taskText = it
                            taskError = null
                        }
                    },
                    placeholder = { Text("e.g., Complete homework") },
                    singleLine = true,
                    isError = taskError != null,
                    supportingText = {
                        if (taskError != null) {
                            Text(taskError!!)
                        } else {
                            Text("${taskText.length} / ${TaskValidator.MAX_LENGTH}")
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
                Text(
                    text = "Quick examples",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskValidator.QUICK_EXAMPLES.forEach { example ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                FocusTheme.semantics.cardBorder.copy(alpha = 0.55f)
                            ),
                            onClick = {
                                taskText = example
                                taskError = null
                            }
                        ) {
                            Text(
                                text = example,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    TextButton(
                        onClick = {
                            keyboardController?.hide()
                            onSecondaryAction()
                        }
                    ) {
                        Text(secondaryActionLabel)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = submit
            ) {
                Text(if (isSaving) "Saving..." else confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    keyboardController?.hide()
                    if (onSkip != null) onSkip() else onDismiss()
                }
            ) {
                Text(dismissLabel)
            }
        }
    )
}
