package com.focusguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focusguard.app.data.local.TaskEntity
import com.focusguard.app.domain.FocusRuleEngine
import com.focusguard.app.ui.components.PrimaryPillButton
import com.focusguard.app.ui.components.RoundHeaderIconButton
import com.focusguard.app.ui.components.SoftPillButton
import com.focusguard.app.ui.components.StatusPill
import com.focusguard.app.ui.theme.FocusTheme

/**
 * UI-08 Limit Alert & Responsibility Reminder screen (FR-27 to FR-32, FR-37).
 */
@Composable
fun LimitAlertScreen(
    limitMinutes: Int,
    breakMinutes: Int,
    activeTask: TaskEntity?,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onStartBreak: () -> Unit,
    onRemindLater: () -> Unit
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
                label = "Limit reached",
                icon = Icons.Filled.NotificationsActive,
                containerColor = FocusTheme.semantics.warningContainer,
                contentColor = FocusTheme.semantics.onWarningContainer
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
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.SelfImprovement,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(42.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "You've reached $limitMinutes minutes",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Time for a short $breakMinutes-minute break?",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Purple task reminder card matching Stitch UI-08
        Surface(
            color = FocusTheme.semantics.studyPurpleContainer,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = FocusTheme.semantics.onStudyPurpleContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Your planned task",
                        style = MaterialTheme.typography.labelLarge,
                        color = FocusTheme.semantics.onStudyPurpleContainer.copy(alpha = 0.9f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "\"${FocusRuleEngine.formatTaskReminder(activeTask?.title)}\"",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = FocusTheme.semantics.onStudyPurpleContainer
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PrimaryPillButton(
            text = "Start $breakMinutes-minute break",
            leadingIcon = Icons.Filled.HourglassTop,
            onClick = onStartBreak
        )

        Spacer(modifier = Modifier.height(10.dp))

        SoftPillButton(
            text = "Remind me later (+5m)",
            onClick = onRemindLater,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}
