package com.focusday.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.focusday.app.data.local.entity.SubTaskEntity
import com.focusday.app.data.local.entity.TaskEntity
import com.focusday.app.data.local.model.TaskWithSubTasks
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks WHERE isMyDay = 1 ORDER BY isCompleted ASC, isImportant DESC, createdAt DESC")
    fun observeMyDayTasks(): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isImportant = 1 ORDER BY isCompleted ASC, createdAt DESC")
    fun observeImportantTasks(): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks 
        WHERE dueDate IS NOT NULL OR reminderTimeMillis IS NOT NULL 
        ORDER BY isCompleted ASC, dueDate ASC, createdAt DESC
        """
    )
    fun observePlannedTasks(): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, isImportant DESC, createdAt DESC")
    fun observeAllTasks(): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE listId = :listId ORDER BY isCompleted ASC, isImportant DESC, createdAt DESC")
    fun observeTasksByListId(listId: Long): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeTaskDetail(taskId: Long): Flow<TaskWithSubTasks?>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks 
        WHERE title LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%'
        ORDER BY isCompleted ASC, isImportant DESC, createdAt DESC
        """
    )
    fun searchTasks(query: String): Flow<List<TaskWithSubTasks>>

    @Query("SELECT COUNT(*) FROM tasks WHERE isMyDay = 1 AND isCompleted = 0")
    fun observeMyDayActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tasks WHERE isImportant = 1 AND isCompleted = 0")
    fun observeImportantActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tasks WHERE (dueDate IS NOT NULL OR reminderTimeMillis IS NOT NULL) AND isCompleted = 0")
    fun observePlannedActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tasks WHERE isCompleted = 0")
    fun observeAllActiveCount(): Flow<Int>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubTask(subTask: SubTaskEntity): Long

    @Update
    suspend fun updateSubTask(subTask: SubTaskEntity)

    @Delete
    suspend fun deleteSubTask(subTask: SubTaskEntity)
}
