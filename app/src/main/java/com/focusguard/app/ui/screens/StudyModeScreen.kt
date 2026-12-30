package com.focusguard.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusguard.app.data.local.SelectedAppEntity
import com.focusguard.app.data.repository.InstalledAppInfo
import com.focusguard.app.ui.components.AppIconImage
import com.focusguard.app.ui.components.FocusBackHeader
import com.focusguard.app.ui.components.FocusCard
import com.focusguard.app.ui.components.PrimaryPillButton
import com.focusguard.app.ui.theme.FocusTheme

/**
 * UI-06 Study Mode screen (FR-54 to FR-59).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyModeScreen(
    studyModeOnInitial: Boolean,
    installedApps: List<InstalledAppInfo>,
    savedSelection: List<SelectedAppEntity>,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onBack: () -> Unit,
    onSave: (Boolean, Int, Map<String, String>) -> Unit
) {
    var enabled by remember(studyModeOnInitial) { mutableStateOf(studyModeOnInitial) }
    var autoEndMinutes by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val selectedMap = remember(savedSelection) {
        mutableStateMapOf<String, String>().apply {
            savedSelection.filter { it.isStudy }.forEach {
                put(it.packageName, it.appLabel)
            }
        }
    }

    val filteredApps = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.categoryHint.contains(searchQuery, ignoreCase = true)
        }
    }

    val autoEndOptions = listOf(0 to "Off", 30 to "30 mins", 45 to "45 mins", 60 to "60 mins", 90 to "90 mins")

    Column(modifier = Modifier.fillMaxSize()) {
        FocusBackHeader(
            title = "Study Mode",
            subtitle = "Educational apps",
            subtitleColor = FocusTheme.semantics.studyPurple,
            darkMode = darkMode,
            onBack = onBack,
            onToggleDarkMode = onToggleDarkMode
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Purple hero card matching Stitch UI-06
            item {
                Surface(
                    color = FocusTheme.semantics.studyPurpleContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Study Mode",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = FocusTheme.semantics.onStudyPurpleContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Selected study apps won't count as recreational time or be restricted.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FocusTheme.semantics.onStudyPurpleContainer.copy(alpha = 0.92f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = enabled,
                            onCheckedChange = { enabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = FocusTheme.semantics.studyPurple,
                                checkedTrackColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        )
                    }
                }
            }

            // Optional Auto-end timer (FR-59)
            item {
                FocusCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = FocusTheme.semantics.studyPurple
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-end after",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Optional study timer",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            autoEndOptions.forEach { (mins, label) ->
                                val selected = autoEndMinutes == mins
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) {
                                        FocusTheme.semantics.studyPurple
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    onClick = { autoEndMinutes = mins }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSecondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Excluded study apps",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Other recreational apps stay monitored. Note: Study Mode works per whole app—excluding a browser or video app excludes everything viewed in it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search educational apps") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            items(filteredApps, key = { it.packageName }) { app ->
                val checked = app.packageName in selectedMap
                FocusCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.clickable {
                        if (checked) selectedMap.remove(app.packageName)
                        else selectedMap[app.packageName] = app.label
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(drawable = app.icon, contentDescription = app.label)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = app.categoryHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isNowChecked ->
                                if (isNowChecked) selectedMap[app.packageName] = app.label
                                else selectedMap.remove(app.packageName)
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = FocusTheme.semantics.studyPurple
                            )
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                PrimaryPillButton(
                    text = "Save Study Mode",
                    containerColor = FocusTheme.semantics.studyPurple,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = {
                        onSave(enabled, autoEndMinutes, selectedMap.toMap())
                        onBack()
                    }
                )
            }
        }
    }
}
