package com.focusguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import kotlinx.coroutines.delay
import com.focusguard.app.data.local.TaskEntity
import com.focusguard.app.domain.TaskValidator
import com.focusguard.app.ui.components.FocusBrandHeader
import com.focusguard.app.ui.components.FocusCard
import com.focusguard.app.ui.components.PrimaryPillButton
import com.focusguard.app.ui.components.StatusPill
import com.focusguard.app.ui.theme.FocusTheme

/**
 * UI-04 Task Entry & List (Responsibility Reminder Mode, FR-33 to FR-39).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddTask: (String, () -> Unit, (String) -> Unit) -> Unit,
    onEditTask: (TaskEntity, String, (String) -> Unit) -> Unit,
    onTogglePin: (TaskEntity) -> Unit,
    onMarkDone: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    var taskBeingEdited by remember { mutableStateOf<TaskEntity?>(null) }
    var editText by remember { mutableStateOf("") }
    var editError by remember { mutableStateOf<String?>(null) }

    val pendingTasks = remember(tasks) { tasks.filter { it.status == TaskEntity.STATUS_PENDING } }
    val completedTasks = remember(tasks) { tasks.filter { it.status == TaskEntity.STATUS_DONE } }
    val keyboardController = LocalSoftwareKeyboardController.current

    val saveCurrentTask: () -> Unit = {
        when (val check = TaskValidator.validate(inputText)) {
            is TaskValidator.ValidationResult.Valid -> {
                keyboardController?.hide()
                onAddTask(
                    check.cleanedTitle,
                    { inputText = ""; inputError = null },
                    { inputError = it }
                )
            }
            is TaskValidator.ValidationResult.Invalid -> {
                inputError = check.message
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        FocusBrandHeader(
            subtitle = "Responsibilities",
            darkMode = darkMode,
            onToggleDarkMode = onToggleDarkMode,
            onSettingsClick = onOpenSettings
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Add Responsibility Card
            FocusCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Add responsibility",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "We'll gently remind you of this task when your screen limit is reached.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "What do you plan to do?",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${inputText.length} / ${TaskValidator.MAX_LENGTH}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (inputText.length >= TaskValidator.MAX_LENGTH) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { next ->
                            if (next.length <= TaskValidator.MAX_LENGTH) {
                                inputText = next
                                inputError = null
                            }
                        },
                        placeholder = { Text("e.g., Help your mother with groceries") },
                        singleLine = true,
                        isError = inputError != null,
                        supportingText = inputError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { saveCurrentTask() }),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Quick examples (tap to fill)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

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
                                    inputText = example
                                    inputError = null
                                }
                            ) {
                                Text(
                                    text = example,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    PrimaryPillButton(
                        text = "Save task",
                        leadingIcon = Icons.Filled.AddTask,
                        onClick = saveCurrentTask
                    )
                }
            }

            // Pending tasks header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pending tasks",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                StatusPill(
                    label = "${pendingTasks.size} pending",
                    icon = Icons.Filled.PushPin,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (pendingTasks.isEmpty()) {
                FocusCard(containerColor = FocusTheme.semantics.surfaceSubtle) {
                    Text(
                        text = "No pending responsibilities yet. Add one above so reminders stay meaningful.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                pendingTasks.forEach { task ->
                    FocusCard(
                        cornerRadius = 20.dp,
                        borderColor = if (task.isPinned) {
                            FocusTheme.semantics.studyPurple.copy(alpha = 0.55f)
                        } else {
                            FocusTheme.semantics.cardBorder.copy(alpha = 0.55f)
                        }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (task.isPinned) {
                                    StatusPill(
                                        label = "Pinned",
                                        icon = Icons.Filled.PushPin,
                                        containerColor = FocusTheme.semantics.studyPurple,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                    Text(
                                        text = "Active reminder",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FocusTheme.semantics.studyPurple
                                    )
                                } else {
                                    StatusPill(
                                        label = "Pending",
                                        icon = Icons.Filled.Schedule,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onMarkDone(task.id) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (task.isPinned) {
                                            FocusTheme.semantics.studyPurple
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        contentColor = if (task.isPinned) {
                                            MaterialTheme.colorScheme.onSecondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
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

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    IconButton(onClick = { onTogglePin(task) }) {
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = if (task.isPinned) "Unpin task" else "Pin task",
                                            tint = if (task.isPinned) {
                                                FocusTheme.semantics.studyPurple
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    IconButton(onClick = {
                                        taskBeingEdited = task
                                        editText = task.title
                                        editError = null
                                    }) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit task",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    IconButton(onClick = { onDeleteTask(task.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete task",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (completedTasks.isNotEmpty()) {
                Text(
                    text = "Completed tasks",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                completedTasks.forEach { task ->
                    FocusCard(cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = FocusTheme.semantics.success
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge,
                                color = FocusTheme.semantics.success
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete completed task",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit task dialog (FR-35)
    taskBeingEdited?.let { editing ->
        val editFocusRequester = remember { FocusRequester() }
        LaunchedEffect(editing.id) {
            delay(120)
            runCatching {
                editFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
        val submitEdit: () -> Unit = {
            when (val result = TaskValidator.validate(editText)) {
                is TaskValidator.ValidationResult.Valid -> {
                    keyboardController?.hide()
                    onEditTask(editing, result.cleanedTitle) { editError = it }
                    taskBeingEdited = null
                }
                is TaskValidator.ValidationResult.Invalid -> {
                    editError = result.message
                }
            }
        }
        AlertDialog(
            onDismissRequest = {
                keyboardController?.hide()
                taskBeingEdited = null
            },
            title = { Text("Edit task") },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = {
                        if (it.length <= TaskValidator.MAX_LENGTH) {
                            editText = it
                            editError = null
                        }
                    },
                    singleLine = true,
                    isError = editError != null,
                    supportingText = {
                        Text(editError ?: "${editText.length} / ${TaskValidator.MAX_LENGTH}")
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitEdit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(editFocusRequester)
                )
            },
            confirmButton = {
                Button(onClick = submitEdit) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        keyboardController?.hide()
                        taskBeingEdited = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
