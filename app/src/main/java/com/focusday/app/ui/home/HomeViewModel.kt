package com.focusday.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusday.app.data.local.entity.TaskEntity
import com.focusday.app.data.local.entity.TaskListEntity
import com.focusday.app.data.local.model.TaskListWithCount
import com.focusday.app.data.local.model.TaskWithSubTasks
import com.focusday.app.data.repository.SmartListCounts
import com.focusday.app.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val smartListCounts: SmartListCounts = SmartListCounts(),
    val customLists: List<TaskListWithCount> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<TaskWithSubTasks> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: TaskRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    private val countsFlow = combine(
        repository.observeMyDayActiveCount(),
        repository.observeImportantActiveCount(),
        repository.observePlannedActiveCount(),
        repository.observeAllActiveCount()
    ) { myDay, important, planned, all ->
        SmartListCounts(myDay = myDay, important = important, planned = planned, all = all)
    }

    private val searchResultsFlow = searchQuery.flatMapLatest { query ->
        if (query.isBlank()) flowOf(emptyList()) else repository.searchTasks(query.trim())
    }

    val uiState: StateFlow<HomeUiState> = combine(
        countsFlow,
        repository.observeListsWithCounts(),
        searchQuery,
        searchResultsFlow
    ) { counts, lists, query, results ->
        HomeUiState(
            smartListCounts = counts,
            customLists = lists,
            searchQuery = query,
            searchResults = results
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun createList(name: String, colorHex: Long, iconEmoji: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createList(name, colorHex, iconEmoji)
        }
    }

    fun renameList(list: TaskListEntity, newName: String, colorHex: Long, iconEmoji: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.updateList(list.copy(name = newName.trim(), colorHex = colorHex, iconEmoji = iconEmoji))
        }
    }

    fun deleteList(list: TaskListEntity) {
        viewModelScope.launch {
            repository.deleteList(list)
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompletion(task) }
    }

    fun toggleTaskImportance(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskImportance(task) }
    }
}
