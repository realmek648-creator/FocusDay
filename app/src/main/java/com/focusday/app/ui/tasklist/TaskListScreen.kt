package com.focusday.app.ui.tasklist

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusday.app.ui.components.QuickAddTaskBar
import com.focusday.app.ui.components.TaskRowItem
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    onBack: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    viewModel: TaskListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accentColor = Color(state.accentColorHex)
    val context = LocalContext.current

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showTimePicker = true
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = accentColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        val headerText = if (state.iconEmoji != null) {
                            "${state.iconEmoji}${state.title}"
                        } else {
                            state.title
                        }
                        Text(headerText, fontWeight = FontWeight.Bold)
                        state.subtitle?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                }
            )
        },
        bottomBar = {
            QuickAddTaskBar(
                draft = state.quickAddDraft,
                accentColor = accentColor,
                onTitleChange = viewModel::onQuickAddTitleChange,
                onPickDueDate = { showDatePicker = true },
                onPickReminder = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) showTimePicker = true
                        else notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        showTimePicker = true
                    }
                },
                onToggleMyDay = viewModel::toggleQuickAddMyDay,
                onSubmit = viewModel::submitQuickAdd
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.isPlannedView) {
                state.plannedSections.forEach { (group, itemsInGroup) ->
                    item(key = "header_${group.name}") {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (group == PlannedGroup.OVERDUE) MaterialTheme.colorScheme.error else accentColor,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                    items(itemsInGroup, key = { it.task.id }) { item ->
                        TaskRowItem(
                            item = item,
                            accentColor = accentColor,
                            onToggleComplete = { viewModel.toggleTaskCompletion(item.task) },
                            onToggleImportant = { viewModel.toggleTaskImportance(item.task) },
                            onClick = { onOpenTaskDetail(item.task.id) }
                        )
                    }
                }
            } else {
                items(state.activeTasks, key = { it.task.id }) { item ->
                    TaskRowItem(
                        item = item,
                        accentColor = accentColor,
                        onToggleComplete = { viewModel.toggleTaskCompletion(item.task) },
                        onToggleImportant = { viewModel.toggleTaskImportance(item.task) },
                        onClick = { onOpenTaskDetail(item.task.id) }
                    )
                }
            }

            if (state.completedTasks.isNotEmpty()) {
                item(key = "completed_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleCompletedExpanded() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (state.isCompletedExpanded) {
                                Icons.Default.KeyboardArrowDown
                            } else {
                                Icons.Default.KeyboardArrowRight
                            },
                            contentDescription = null
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Completed (${state.completedTasks.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }

                item(key = "completed_list") {
                    AnimatedVisibility(visible = state.isCompletedExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.completedTasks.forEach { item ->
                                TaskRowItem(
                                    item = item,
                                    accentColor = accentColor,
                                    onToggleComplete = { viewModel.toggleTaskCompletion(item.task) },
                                    onToggleImportant = { viewModel.toggleTaskImportance(item.task) },
                                    onClick = { onOpenTaskDetail(item.task.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = datePickerState.selectedDateMillis?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneId.of("UTC")).toLocalDate()
                        }
                        viewModel.onQuickAddDueDateChange(selected)
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.onQuickAddDueDateChange(null)
                    showDatePicker = false
                }) { Text("Clear") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Set Reminder") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val baseDate = state.quickAddDraft.dueDate ?: LocalDate.now()
                        val reminderTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        var zoned = ZonedDateTime.of(baseDate, reminderTime, ZoneId.systemDefault())
                        if (zoned.toInstant().toEpochMilli() <= System.currentTimeMillis()) {
                            zoned = zoned.plusDays(1)
                        }
                        viewModel.onQuickAddReminderChange(zoned.toInstant().toEpochMilli())
                        showTimePicker = false
                    }
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.onQuickAddReminderChange(null)
                    showTimePicker = false
                }) { Text("Clear") }
            }
        )
    }
}
