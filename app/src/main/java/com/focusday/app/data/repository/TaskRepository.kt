package com.focusday.app.data.repository

import com.focusday.app.data.local.dao.TaskDao
import com.focusday.app.data.local.dao.TaskListDao
import com.focusday.app.data.local.entity.SubTaskEntity
import com.focusday.app.data.local.entity.TaskEntity
import com.focusday.app.data.local.entity.TaskListEntity
import com.focusday.app.data.local.model.RepeatRule
import com.focusday.app.data.local.model.TaskListWithCount
import com.focusday.app.data.local.model.TaskWithSubTasks
import com.focusday.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

enum class SmartListType {
    MY_DAY, IMPORTANT, PLANNED, ALL
}

data class SmartListCounts(
    val myDay: Int = 0,
    val important: Int = 0,
    val planned: Int = 0,
    val all: Int = 0
)

interface TaskRepository {
    fun observeListsWithCounts(): Flow<List<TaskListWithCount>>
    fun observeListById(listId: Long): Flow<TaskListEntity?>
    fun observeSmartListTasks(type: SmartListType): Flow<List<TaskWithSubTasks>>
    fun observeTasksByListId(listId: Long): Flow<List<TaskWithSubTasks>>
    fun observeTaskDetail(taskId: Long): Flow<TaskWithSubTasks?>
    fun searchTasks(query: String): Flow<List<TaskWithSubTasks>>
    fun observeMyDayActiveCount(): Flow<Int>
    fun observeImportantActiveCount(): Flow<Int>
    fun observePlannedActiveCount(): Flow<Int>
    fun observeAllActiveCount(): Flow<Int>

    suspend fun createList(name: String, colorHex: Long, iconEmoji: String): Long
    suspend fun updateList(list: TaskListEntity)
    suspend fun deleteList(list: TaskListEntity)

    suspend fun addTask(
        title: String,
        listId: Long?,
        isMyDay: Boolean,
        isImportant: Boolean,
        dueDate: LocalDate?,
        reminderTimeMillis: Long?
    ): Long

    suspend fun updateTask(task: TaskEntity)
    suspend fun toggleTaskCompletion(task: TaskEntity)
    suspend fun toggleTaskImportance(task: TaskEntity)
    suspend fun toggleTaskMyDay(task: TaskEntity)
    suspend fun deleteTask(task: TaskEntity)

    suspend fun addSubTask(taskId: Long, title: String, sortOrder: Int)
    suspend fun toggleSubTask(subTask: SubTaskEntity)
    suspend fun deleteSubTask(subTask: SubTaskEntity)
}

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskListDao: TaskListDao,
    private val taskDao: TaskDao,
    private val reminderScheduler: ReminderScheduler
) : TaskRepository {

    override fun observeListsWithCounts(): Flow<List<TaskListWithCount>> =
        taskListDao.observeListsWithCounts()

    override fun observeListById(listId: Long): Flow<TaskListEntity?> =
        taskListDao.observeListById(listId)

    override fun observeSmartListTasks(type: SmartListType): Flow<List<TaskWithSubTasks>> =
        when (type) {
            SmartListType.MY_DAY -> taskDao.observeMyDayTasks()
            SmartListType.IMPORTANT -> taskDao.observeImportantTasks()
            SmartListType.PLANNED -> taskDao.observePlannedTasks()
            SmartListType.ALL -> taskDao.observeAllTasks()
        }

    override fun observeTasksByListId(listId: Long): Flow<List<TaskWithSubTasks>> =
        taskDao.observeTasksByListId(listId)

    override fun observeTaskDetail(taskId: Long): Flow<TaskWithSubTasks?> =
        taskDao.observeTaskDetail(taskId)

    override fun searchTasks(query: String): Flow<List<TaskWithSubTasks>> =
        taskDao.searchTasks(query)

    override fun observeMyDayActiveCount(): Flow<Int> = taskDao.observeMyDayActiveCount()
    override fun observeImportantActiveCount(): Flow<Int> = taskDao.observeImportantActiveCount()
    override fun observePlannedActiveCount(): Flow<Int> = taskDao.observePlannedActiveCount()
    override fun observeAllActiveCount(): Flow<Int> = taskDao.observeAllActiveCount()

    override suspend fun createList(name: String, colorHex: Long, iconEmoji: String): Long =
        taskListDao.insertList(TaskListEntity(name = name.trim(), colorHex = colorHex, iconEmoji = iconEmoji))

    override suspend fun updateList(list: TaskListEntity) =
        taskListDao.updateList(list)

    override suspend fun deleteList(list: TaskListEntity) =
        taskListDao.deleteList(list)

    override suspend fun addTask(
        title: String,
        listId: Long?,
        isMyDay: Boolean,
        isImportant: Boolean,
        dueDate: LocalDate?,
        reminderTimeMillis: Long?
    ): Long {
        val task = TaskEntity(
            listId = listId,
            title = title.trim(),
            isMyDay = isMyDay,
            isImportant = isImportant,
            dueDate = dueDate,
            reminderTimeMillis = reminderTimeMillis
        )
        val id = taskDao.insertTask(task)
        if (reminderTimeMillis != null) {
            reminderScheduler.scheduleReminder(id, task.title, reminderTimeMillis)
        }
        return id
    }

    override suspend fun updateTask(task: TaskEntity) {
        taskDao.updateTask(task)
        if (task.reminderTimeMillis != null && !task.isCompleted) {
            reminderScheduler.scheduleReminder(task.id, task.title, task.reminderTimeMillis)
        } else {
            reminderScheduler.cancelReminder(task.id)
        }
    }

    override suspend fun toggleTaskCompletion(task: TaskEntity) {
        val nowCompleted = !task.isCompleted
        val updated = task.copy(
            isCompleted = nowCompleted,
            completedAt = if (nowCompleted) System.currentTimeMillis() else null
        )
        taskDao.updateTask(updated)

        if (nowCompleted) {
            reminderScheduler.cancelReminder(task.id)
            if (task.repeatRule != RepeatRule.NONE) {
                val baseDate = task.dueDate ?: LocalDate.now()
                val nextDate = nextOccurrenceDate(baseDate, task.repeatRule)
                taskDao.insertTask(
                    task.copy(
                        id = 0L,
                        isCompleted = false,
                        completedAt = null,
                        dueDate = nextDate,
                        reminderTimeMillis = null,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        } else if (updated.reminderTimeMillis != null) {
            reminderScheduler.scheduleReminder(updated.id, updated.title, updated.reminderTimeMillis)
        }
    }

    override suspend fun toggleTaskImportance(task: TaskEntity) {
        taskDao.updateTask(task.copy(isImportant = !task.isImportant))
    }

    override suspend fun toggleTaskMyDay(task: TaskEntity) {
        taskDao.updateTask(task.copy(isMyDay = !task.isMyDay))
    }

    override suspend fun deleteTask(task: TaskEntity) {
        reminderScheduler.cancelReminder(task.id)
        taskDao.deleteTask(task)
    }

    override suspend fun addSubTask(taskId: Long, title: String, sortOrder: Int) {
        taskDao.insertSubTask(
            SubTaskEntity(taskId = taskId, title = title.trim(), sortOrder = sortOrder)
        )
    }

    override suspend fun toggleSubTask(subTask: SubTaskEntity) {
        taskDao.updateSubTask(subTask.copy(isCompleted = !subTask.isCompleted))
    }

    override suspend fun deleteSubTask(subTask: SubTaskEntity) {
        taskDao.deleteSubTask(subTask)
    }

    private fun nextOccurrenceDate(from: LocalDate, rule: RepeatRule): LocalDate =
        when (rule) {
            RepeatRule.NONE -> from
            RepeatRule.DAILY -> from.plusDays(1)
            RepeatRule.WEEKLY -> from.plusWeeks(1)
            RepeatRule.WEEKDAYS -> {
                var next = from.plusDays(1)
                while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
                    next = next.plusDays(1)
                }
                next
            }
        }
}
