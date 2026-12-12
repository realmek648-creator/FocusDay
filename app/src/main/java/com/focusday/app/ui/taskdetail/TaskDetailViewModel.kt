package com.focusday.app.ui.taskdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusday.app.data.local.entity.SubTaskEntity
import com.focusday.app.data.local.model.RepeatRule
import com.focusday.app.data.local.model.TaskWithSubTasks
import com.focusday.app.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TaskDetailUiState(
    val taskDetail: TaskWithSubTasks? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: TaskRepository
) : ViewModel() {

    private val taskId: Long = checkNotNull(savedStateHandle["taskId"])

    val uiState: StateFlow<TaskDetailUiState> = repository.observeTaskDetail(taskId)
        .map { detail -> TaskDetailUiState(taskDetail = detail, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TaskDetailUiState()
        )

    fun updateTitle(newTitle: String) {
        val current = uiState.value.taskDetail?.task ?: return
        if (newTitle.isBlank() || newTitle == current.title) return
        viewModelScope.launch { repository.updateTask(current.copy(title = newTitle.trim())) }
    }

    fun updateNotes(newNotes: String) {
        val current = uiState.value.taskDetail?.task ?: return
        if (newNotes == current.notes) return
        viewModelScope.launch { repository.updateTask(current.copy(notes = newNotes)) }
    }

    fun toggleCompleted() {
        val current = uiState.value.taskDetail?.task ?: return
        viewModelScope.launch { repository.toggleTaskCompletion(current) }
    }

    fun toggleImportant() {
        val current = uiState.value.taskDetail?.task ?: return
        viewModelScope.launch { repository.toggleTaskImportance(current) }
    }

    fun toggleMyDay() {
        val current = uiState.value.taskDetail?.task ?: return
        viewModelScope.launch { repository.toggleTaskMyDay(current) }
    }

    fun updateDueDate(date: LocalDate?) {
        val current = uiState.value.taskDetail?.task ?: return
        viewModelScope.launch { repository.updateTask(current.copy(dueDate = date)) }
    }

    fun updateReminder(millis: Long?) {
        val current = uiState.value.taskDetail?.task ?: return
        viewModelScope.launch { repository.updateTask(current.copy(reminderTimeMillis = millis)) }
    }

    fun updateRepeatRule(rule: RepeatRule) {
        val current = uiState.value.taskDetail?.task ?: return
        viewModelScope.launch { repository.updateTask(current.copy(repeatRule = rule)) }
    }

    fun addSubTask(title: String) {
        val detail = uiState.value.taskDetail ?: return
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addSubTask(
                taskId = detail.task.id,
                title = title,
                sortOrder = detail.subTasks.size
            )
        }
    }

    fun toggleSubTask(subTask: SubTaskEntity) {
        viewModelScope.launch { repository.toggleSubTask(subTask) }
    }

    fun deleteSubTask(subTask: SubTaskEntity) {
        viewModelScope.launch { repository.deleteSubTask(subTask) }
    }

    fun deleteTask(onDeleted: () -> Unit) {
        val current = uiState.value.taskDetail?.task ?: return
        viewModelScope.launch {
            repository.deleteTask(current)
            onDeleted()
        }
    }
}
