package com.focusday.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusday.app.data.local.entity.TaskListEntity
import com.focusday.app.data.repository.SmartListType
import com.focusday.app.ui.components.ColorPickerRow
import com.focusday.app.ui.components.TaskRowItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSmartList: (SmartListType) -> Unit,
    onOpenCustomList: (Long) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<TaskListEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "FocusDay",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "New list")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = { Text("Search tasks and notes") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (state.searchQuery.isNotBlank()) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.searchResults.isEmpty()) {
                        item {
                            Text(
                                text = "No matching tasks found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(state.searchResults, key = { it.task.id }) { item ->
                            TaskRowItem(
                                item = item,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onToggleComplete = { viewModel.toggleTaskCompletion(item.task) },
                                onToggleImportant = { viewModel.toggleTaskImportance(item.task) },
                                onClick = { onOpenTaskDetail(item.task.id) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    item {
                        val todaySubtitle = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                        SmartListRow(
                            icon = Icons.Default.WbSunny,
                            iconTint = Color(0xFF2564CF),
                            title = "My Day",
                            subtitle = todaySubtitle,
                            count = state.smartListCounts.myDay,
                            onClick = { onOpenSmartList(SmartListType.MY_DAY) }
                        )
                        SmartListRow(
                            icon = Icons.Default.Star,
                            iconTint = Color(0xFFB83B5E),
                            title = "Important",
                            count = state.smartListCounts.important,
                            onClick = { onOpenSmartList(SmartListType.IMPORTANT) }
                        )
                        SmartListRow(
                            icon = Icons.Default.CalendarMonth,
                            iconTint = Color(0xFF00897B),
                            title = "Planned",
                            count = state.smartListCounts.planned,
                            onClick = { onOpenSmartList(SmartListType.PLANNED) }
                        )
                        SmartListRow(
                            icon = Icons.Default.Home,
                            iconTint = Color(0xFF546E7A),
                            title = "Tasks",
                            count = state.smartListCounts.all,
                            onClick = { onOpenSmartList(SmartListType.ALL) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))
                    }

                    items(state.customLists, key = { it.taskList.id }) { item ->
                        CustomListRow(
                            list = item.taskList,
                            activeCount = item.activeTaskCount,
                            onClick = { onOpenCustomList(item.taskList.id) },
                            onEdit = { editingList = item.taskList },
                            onDelete = { viewModel.deleteList(item.taskList) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ListEditorDialog(
            title = "New List",
            initialName = "",
            initialColor = 0xFF2564CF,
            initialEmoji = "📋",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, color, emoji ->
                viewModel.createList(name, color, emoji)
                showCreateDialog = false
            }
        )
    }

    editingList?.let { list ->
        ListEditorDialog(
            title = "Edit List",
            initialName = list.name,
            initialColor = list.colorHex,
            initialEmoji = list.iconEmoji,
            onDismiss = { editingList = null },
            onConfirm = { name, color, emoji ->
                viewModel.renameList(list, name, color, emoji)
                editingList = null
            }
        )
    }
}

@Composable
private fun SmartListRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    count: Int,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CustomListRow(
    list: TaskListEntity,
    activeCount: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color(list.colorHex).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = list.iconEmoji)
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = list.name,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        if (activeCount > 0) {
            Text(
                text = activeCount.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "List options")
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Rename & Theme") },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete List") },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun ListEditorDialog(
    title: String,
    initialName: String,
    initialColor: Long,
    initialEmoji: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Long, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedColor by remember { mutableLongStateOf(initialColor) }
    var selectedEmoji by remember { mutableStateOf(initialEmoji) }
    val emojis = listOf("📋", "🛒", "💼", "📚", "🏠", "💪")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("List name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    emojis.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (emoji == selectedEmoji) Color(selectedColor).copy(alpha = 0.2f)
                                    else Color.Transparent
                                )
                                .clickable { selectedEmoji = emoji },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                ColorPickerRow(
                    selectedColorHex = selectedColor,
                    onColorSelected = { selectedColor = it }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, selectedColor, selectedEmoji) },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
