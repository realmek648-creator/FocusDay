package com.focusday.app.ui.taskdetail

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusday.app.data.local.model.RepeatRule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    onBack: () -> Unit,
    viewModel: TaskDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val detail = state.taskDetail
    val context = LocalContext.current

    var titleInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    var newStepInput by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRepeatMenu by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showTimePicker = true
    }

    LaunchedEffect(detail?.task?.id) {
        detail?.let {
            titleInput = it.task.title
            notesInput = it.task.notes
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.updateTitle(titleInput)
                        viewModel.updateNotes(notesInput)
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Task Details") },
                actions = {
                    if (detail != null) {
                        IconButton(onClick = viewModel::toggleImportant) {
                            Icon(
                                imageVector = if (detail.task.isImportant) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Toggle Important"
                            )
                        }
                        IconButton(onClick = { viewModel.deleteTask(onBack) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Task")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(if (state.isLoading) "Loading..." else "Task not found")
            }
            return@Scaffold
        }

        val task = detail.task
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = task.isCompleted,
                    onCheckedChange = { viewModel.toggleCompleted() }
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = {
                        titleInput = it
                        viewModel.updateTitle(it)
                    },
                    label = { Text("Task title") },
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider()

            Text("Steps", style = MaterialTheme.typography.titleSmall)
            detail.subTasks.sortedBy { it.sortOrder }.forEach { subTask ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = subTask.isCompleted,
                        onCheckedChange = { viewModel.toggleSubTask(subTask) }
                    )
                    Text(
                        text = subTask.title,
                        modifier = Modifier.weight(1f),
                        textDecoration = if (subTask.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )
                    IconButton(onClick = { viewModel.deleteSubTask(subTask) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove step")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newStepInput,
                    onValueChange = { newStepInput = it },
                    placeholder = { Text("Add step") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        viewModel.addSubTask(newStepInput)
                        newStepInput = ""
                    },
                    enabled = newStepInput.isNotBlank()
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add step")
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.WbSunny, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text("Add to My Day", modifier = Modifier.weight(1f))
                Switch(checked = task.isMyDay, onCheckedChange = { viewModel.toggleMyDay() })
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = task.dueDate?.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
                        ?: "Add due date",
                    modifier = Modifier.weight(1f)
                )
                if (task.dueDate != null) {
                    IconButton(onClick = { viewModel.updateDueDate(null) }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear due date")
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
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
                    }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Notifications, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                val reminderLabel = task.reminderTimeMillis?.let {
                    Instant.ofEpochMilli(it)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
                } ?: "Remind me"
                Text(text = reminderLabel, modifier = Modifier.weight(1f))
                if (task.reminderTimeMillis != null) {
                    IconButton(onClick = { viewModel.updateReminder(null) }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear reminder")
                    }
                }
            }

            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRepeatMenu = true }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Repeat, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (task.repeatRule == RepeatRule.NONE) "Repeat" else "Repeat: ${task.repeatRule.label}",
                        modifier = Modifier.weight(1f)
                    )
                }
                DropdownMenu(
                    expanded = showRepeatMenu,
                    onDismissRequest = { showRepeatMenu = false }
                ) {
                    RepeatRule.entries.forEach { rule ->
                        DropdownMenuItem(
                            text = { Text(rule.label) },
                            onClick = {
                                viewModel.updateRepeatRule(rule)
                                showRepeatMenu = false
                            }
                        )
                    }
                }
            }

            HorizontalDivider()

            OutlinedTextField(
                value = notesInput,
                onValueChange = {
                    notesInput = it
                    viewModel.updateNotes(it)
                },
                label = { Text("Notes") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))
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
                        viewModel.updateDueDate(selected)
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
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
                        val baseDate = detail?.task?.dueDate ?: LocalDate.now()
                        val reminderTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        var zoned = ZonedDateTime.of(baseDate, reminderTime, ZoneId.systemDefault())
                        if (zoned.toInstant().toEpochMilli() <= System.currentTimeMillis()) {
                            zoned = zoned.plusDays(1)
                        }
                        viewModel.updateReminder(zoned.toInstant().toEpochMilli())
                        showTimePicker = false
                    }
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}
