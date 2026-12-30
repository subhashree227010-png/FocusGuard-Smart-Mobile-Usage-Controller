package com.focusguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusguard.app.data.local.TaskEntity
import com.focusguard.app.data.local.UnlockEventEntity
import com.focusguard.app.domain.TimeFormatters
import com.focusguard.app.ui.components.FocusBackHeader
import com.focusguard.app.ui.components.FocusCard
import com.focusguard.app.ui.components.PrimaryPillButton
import com.focusguard.app.ui.components.ProgressRing
import com.focusguard.app.ui.components.RoundHeaderIconButton
import com.focusguard.app.ui.components.SoftPillButton
import com.focusguard.app.ui.components.StatusPill
import com.focusguard.app.ui.theme.FocusTheme

/**
 * UI-09 No-Scroll Countdown Screen (FR-40 to FR-47).
 */
@Composable
fun CountdownScreen(
    remainingMillis: Long,
    plannedMinutes: Int,
    activeTask: TaskEntity?,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenEmergencyUnlock: () -> Unit
) {
    val totalPlannedMillis = (plannedMinutes.coerceAtLeast(1) * 60_000L).toFloat()
    val progress = (1f - (remainingMillis.toFloat() / totalPlannedMillis)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = "On Break · Restricted",
                icon = Icons.Filled.HourglassTop,
                containerColor = FocusTheme.semantics.studyPurple,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
            RoundHeaderIconButton(
                icon = if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = "Toggle dark mode",
                onClick = onToggleDarkMode
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        ProgressRing(
            progress = progress,
            activeColor = FocusTheme.semantics.studyPurple,
            size = 216.dp,
            strokeWidth = 14.dp
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Time left",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = TimeFormatters.formatCountdownMmSs(remainingMillis),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 38.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "No scrolling for now",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Your chosen recreational apps are paused until the timer ends. Phone calls still work normally.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        FocusCard(
            containerColor = FocusTheme.semantics.surfaceSubtle,
            cornerRadius = 20.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Pending responsibility",
                    style = MaterialTheme.typography.labelLarge,
                    color = FocusTheme.semantics.studyPurple
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = activeTask?.title ?: "Take a breather, stretch, or drink some water.",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        SoftPillButton(
            text = "Emergency Unlock",
            leadingIcon = Icons.Filled.LockOpen,
            onClick = onOpenEmergencyUnlock,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Available anytime during a restricted break",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * UI-10 Emergency Unlock Screen (FR-48 to FR-53).
 * One confirmation, no typing, no waiting period.
 */
@Composable
fun EmergencyUnlockScreen(
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onCancel: () -> Unit,
    onConfirmUnlock: (reason: String) -> Unit
) {
    var selectedReason by remember { mutableStateOf(UnlockEventEntity.REASON_IMPORTANT_CALL) }

    val options = listOf(
        Triple(
            UnlockEventEntity.REASON_IMPORTANT_CALL,
            Icons.Filled.Call,
            MaterialTheme.colorScheme.primary
        ),
        Triple(
            UnlockEventEntity.REASON_FAMILY_EMERGENCY,
            Icons.Filled.FamilyRestroom,
            FocusTheme.semantics.studyPurple
        ),
        Triple(
            UnlockEventEntity.REASON_OTHER,
            Icons.Filled.MoreHoriz,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    )

    Column(modifier = Modifier.fillMaxSize()) {
        FocusBackHeader(
            title = "Emergency Unlock",
            subtitle = "Immediate access",
            subtitleColor = FocusTheme.semantics.warning,
            darkMode = darkMode,
            onBack = onCancel,
            onToggleDarkMode = onToggleDarkMode
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(FocusTheme.semantics.warningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LockOpen,
                    contentDescription = null,
                    tint = FocusTheme.semantics.onWarningContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Emergency Unlock",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Pick a reason and tap unlock once. Your apps will open right away—no waiting or typing needed.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Why do you need access now?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                options.forEach { (reason, icon, tint) ->
                    val isSelected = selectedReason == reason
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = FocusTheme.semantics.surfaceCard,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                FocusTheme.semantics.cardBorder.copy(alpha = 0.6f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .clickable { selectedReason = reason }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedReason = reason },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = MaterialTheme.colorScheme.primary
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tint
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            PrimaryPillButton(
                text = "Unlock apps now",
                onClick = { onConfirmUnlock(selectedReason) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            SoftPillButton(
                text = "Cancel, stay on break",
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * UI-11 Break Finished Screen (FR-46, FR-47).
 */
@Composable
fun BreakFinishedScreen(
    activeTask: TaskEntity?,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onMarkTaskDone: (Long) -> Unit,
    onBackToDashboard: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = "Break complete",
                icon = Icons.Filled.CheckCircle,
                containerColor = FocusTheme.semantics.successContainer,
                contentColor = FocusTheme.semantics.onSuccessContainer
            )
            RoundHeaderIconButton(
                icon = if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = "Toggle dark mode",
                onClick = onToggleDarkMode
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(FocusTheme.semantics.successContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Celebration,
                contentDescription = null,
                tint = FocusTheme.semantics.onSuccessContainer,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Break complete",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Your apps are available again, and your session timer has reset to zero.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (activeTask != null) {
            Spacer(modifier = Modifier.height(24.dp))
            FocusCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Your responsibility",
                        style = MaterialTheme.typography.labelLarge,
                        color = FocusTheme.semantics.studyPurple
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = activeTask.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onMarkTaskDone(activeTask.id) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusTheme.semantics.studyPurple,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark task done", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PrimaryPillButton(
            text = "Back to dashboard",
            onClick = onBackToDashboard
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}
