package com.focusguard.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusguard.app.data.preferences.FocusPreferences
import com.focusguard.app.ui.components.FocusBrandHeader
import com.focusguard.app.ui.components.FocusCard
import com.focusguard.app.ui.components.SoftPillButton
import com.focusguard.app.ui.theme.FocusTheme
import com.focusguard.app.util.PermissionStatusSnapshot

/**
 * UI-13 Settings & Data Control screen (FR-67 to FR-71).
 */
@Composable
fun SettingsScreen(
    preferences: FocusPreferences,
    permissions: PermissionStatusSnapshot,
    recreationalCount: Int,
    studyCount: Int,
    onToggleDarkMode: () -> Unit,
    onOpenLimitSettings: () -> Unit,
    onOpenRecreationalApps: () -> Unit,
    onOpenStudyApps: () -> Unit,
    onOpenPermissions: () -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onHideTaskChange: (Boolean) -> Unit,
    onDeleteAllData: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        FocusBrandHeader(
            subtitle = "Settings",
            darkMode = preferences.darkMode,
            onToggleDarkMode = onToggleDarkMode
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Focus rules",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            FocusCard(cornerRadius = 20.dp) {
                Column {
                    SettingsNavRow(
                        title = "Usage limit & break length",
                        subtitle = "${preferences.limitMinutes}m limit · ${preferences.breakMinutes}m break · ${preferences.dailyGoalMinutes}m daily goal",
                        onClick = onOpenLimitSettings
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    SettingsNavRow(
                        title = "Monitored recreational apps",
                        subtitle = "$recreationalCount selected",
                        onClick = onOpenRecreationalApps
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    SettingsNavRow(
                        title = "Study Mode & educational apps",
                        subtitle = "$studyCount excluded app${if (studyCount == 1) "" else "s"}",
                        onClick = onOpenStudyApps
                    )
                }
            }

            Text(
                text = "Alerts & privacy",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            FocusCard(cornerRadius = 20.dp) {
                Column {
                    SettingsCheckboxRow(
                        title = "Alarm sound",
                        subtitle = "Respects silent and Do Not Disturb settings",
                        checked = preferences.soundEnabled,
                        onCheckedChange = onSoundChange
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    SettingsCheckboxRow(
                        title = "Vibration alert",
                        subtitle = "Gentle vibration when limit is reached",
                        checked = preferences.vibrationEnabled,
                        onCheckedChange = onVibrationChange
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    SettingsCheckboxRow(
                        title = "Hide task on lock screen",
                        subtitle = "Keep task text private until unlocked",
                        checked = preferences.hideTaskOnLockScreen,
                        onCheckedChange = onHideTaskChange
                    )
                }
            }

            Text(
                text = "Permissions",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            FocusCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (permissions.allCoreGranted) {
                                "All 3 permissions active"
                            } else {
                                "${permissions.activeCoreCount} of 3 permissions active"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Usage Access · Overlay · Notifications",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (permissions.allCoreGranted) {
                                FocusTheme.semantics.success
                            } else {
                                FocusTheme.semantics.warning
                            }
                        )
                    }
                    SoftPillButton(text = "Check", onClick = onOpenPermissions)
                }
            }

            FocusCard(cornerRadius = 20.dp) {
                SettingsNavRow(
                    title = "Quick guide & known limitations",
                    subtitle = "How FocusGuard works offline on Android",
                    onClick = { showGuideDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Delete all stored data button (FR-70)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                onClick = { showDeleteDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Delete all stored data",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete all data?") },
            text = {
                Text(
                    "This removes your selected apps, usage history, tasks, breaks, unlock records, and settings from this phone, then returns to the welcome screen."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAllData()
                    }
                ) {
                    Text("Delete data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text("About FocusGuard v1.0") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• FocusGuard is 100% rule-based and offline. No account, no server, no internet permission.")
                    Text("• It tracks only app names, durations, tasks, break records, and settings on your device.")
                    Text("• Known limits: it cannot freeze the phone, block calls/Settings/SMS/FocusGuard, or detect Reels/Shorts/lessons inside an app.")
                    Text("• Restriction can be bypassed by revoking permissions, force stopping, or uninstalling the app.")
                    Text("• Uses Display over apps (overlay) instead of Accessibility Service for stronger privacy.")
                }
            },
            confirmButton = {
                Button(onClick = { showGuideDialog = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsCheckboxRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
        )
    }
}
