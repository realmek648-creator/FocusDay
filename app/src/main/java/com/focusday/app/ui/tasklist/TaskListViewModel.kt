package com.focusday.app.ui.tasklist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusday.app.data.local.entity.TaskEntity
import com.focusday.app.data.local.model.TaskWithSubTasks
import com.focusday.app.data.repository.SmartListType
import com.focusday.app.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class PlannedGroup(val title: String) {
    OVERDUE("Overdue"),
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    LATER("Later")
}

data class QuickAddDraft(
    val title: String = "",
    val dueDate: LocalDate? = null,
    val reminderTimeMillis: Long? = null,
    val isMyDay: Boolean = false
)

data class TaskListUiState(
    val title: String = "",
    val subtitle: String? = null,
    val accentColorHex: Long = 0xFF2564CF,
    val iconEmoji: String? = null,
    val isPlannedView: Boolean = false,
    val isMyDayView: Boolean = false,
    val activeTasks: List<TaskWithSubTasks> = emptyList(),
    val plannedSections: Map<PlannedGroup, List<TaskWithSubTasks>> = emptyMap(),
    val completedTasks: List<TaskWithSubTasks> = emptyList(),
    val isCompletedExpanded: Boolean = false,
    val quickAddDraft: QuickAddDraft = QuickAddDraft()
)

@HiltViewModel
class TaskListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: TaskRepository
) : ViewModel() {

    private val smartTypeArg: String = savedStateHandle["smartType"] ?: "NONE"
    private val customListId: Long = savedStateHandle["customListId"] ?: -1L
    private val smartType: SmartListType? = runCatching { SmartListType.valueOf(smartTypeArg) }.getOrNull()

    private val isCompletedExpanded = MutableStateFlow(false)
    private val quickAddDraft = MutableStateFlow(
        QuickAddDraft(
            isMyDay = smartType == SmartListType.MY_DAY,
            dueDate = if (smartType == SmartListType.PLANNED) LocalDate.now() else null
        )
    )

    private val tasksFlow = when {
        customListId > 0L -> repository.observeTasksByListId(customListId)
        smartType != null -> repository.observeSmartListTasks(smartType)
        else -> repository.observeSmartListTasks(SmartListType.ALL)
    }

    private val customListFlow = if (customListId > 0L) {
        repository.observeListById(customListId)
    } else {
        flowOf(null)
    }

    val uiState: StateFlow<TaskListUiState> = combine(
        tasksFlow,
        customListFlow,
        isCompletedExpanded,
        quickAddDraft
    ) { tasks, customList, completedExpanded, draft ->
        val active = tasks.filter { !it.task.isCompleted }
        val completed = tasks.filter { it.task.isCompleted }

        val (title, subtitle, color) = when {
            customList != null -> Triple(customList.name, null, customList.colorHex)
            smartType == SmartListType.MY_DAY -> Triple("My Day", LocalDate.now().toFormattedHeader(), 0xFF2564CF)
            smartType == SmartListType.IMPORTANT -> Triple("Important", null, 0xFFB83B5E)
            smartType == SmartListType.PLANNED -> Triple("Planned", null, 0xFF00897B)
            else -> Triple("Tasks", null, 0xFF546E7A)
        }

        val plannedMap = if (smartType == SmartListType.PLANNED) {
            groupPlannedTasks(active)
        } else {
            emptyMap()
        }

        TaskListUiState(
            title = title,
            subtitle = subtitle,
            accentColorHex = color,
            iconEmoji = customList?.iconEmoji,
            isPlannedView = smartType == SmartListType.PLANNED,
            isMyDayView = smartType == SmartListType.MY_DAY,
            activeTasks = active,
            plannedSections = plannedMap,
            completedTasks = completed,
            isCompletedExpanded = completedExpanded,
            quickAddDraft = draft
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TaskListUiState()
    )

    fun toggleCompletedExpanded() {
        isCompletedExpanded.update { !it }
    }

    fun onQuickAddTitleChange(title: String) {
        quickAddDraft.update { it.copy(title = title) }
    }

    fun onQuickAddDueDateChange(date: LocalDate?) {
        quickAddDraft.update { it.copy(dueDate = date) }
    }

    fun onQuickAddReminderChange(millis: Long?) {
        quickAddDraft.update { it.copy(reminderTimeMillis = millis) }
    }

    fun toggleQuickAddMyDay() {
        quickAddDraft.update { it.copy(isMyDay = !it.isMyDay) }
    }

    fun submitQuickAdd() {
        val draft = quickAddDraft.value
        if (draft.title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(
                title = draft.title,
                listId = if (customListId > 0L) customListId else null,
                isMyDay = draft.isMyDay || smartType == SmartListType.MY_DAY,
                isImportant = smartType == SmartListType.IMPORTANT,
                dueDate = draft.dueDate,
                reminderTimeMillis = draft.reminderTimeMillis
            )
            quickAddDraft.value = QuickAddDraft(
                isMyDay = smartType == SmartListType.MY_DAY,
                dueDate = if (smartType == SmartListType.PLANNED) LocalDate.now() else null
            )
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompletion(task) }
    }

    fun toggleTaskImportance(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskImportance(task) }
    }

    private fun groupPlannedTasks(tasks: List<TaskWithSubTasks>): Map<PlannedGroup, List<TaskWithSubTasks>> {
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val grouped = linkedMapOf<PlannedGroup, MutableList<TaskWithSubTasks>>()
        PlannedGroup.entries.forEach { grouped[it] = mutableListOf() }

        tasks.forEach { item ->
            val date = item.task.dueDate
            val bucket = when {
                date == null -> PlannedGroup.TODAY
                date.isBefore(today) -> PlannedGroup.OVERDUE
                date.isEqual(today) -> PlannedGroup.TODAY
                date.isEqual(tomorrow) -> PlannedGroup.TOMORROW
                else -> PlannedGroup.LATER
            }
            grouped[bucket]?.add(item)
        }
        return grouped.filterValues { it.isNotEmpty() }
    }

    private fun LocalDate.toFormattedHeader(): String {
        val dayName = dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        val monthName = month.name.lowercase().replaceFirstChar { it.uppercase() }
        return "$dayName, $monthName $dayOfMonth"
    }
}
