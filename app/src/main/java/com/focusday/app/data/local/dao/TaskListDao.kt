package com.focusday.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusday.app.data.local.entity.TaskListEntity
import com.focusday.app.data.local.model.TaskListWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskListDao {
    @Query(
        """
        SELECT tl.*, 
               COUNT(CASE WHEN t.isCompleted = 0 THEN 1 END) AS activeTaskCount
        FROM task_lists tl
        LEFT JOIN tasks t ON tl.id = t.listId
        GROUP BY tl.id
        ORDER BY tl.createdAt ASC
        """
    )
    fun observeListsWithCounts(): Flow<List<TaskListWithCount>>

    @Query("SELECT * FROM task_lists WHERE id = :listId")
    fun observeListById(listId: Long): Flow<TaskListEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: TaskListEntity): Long

    @Update
    suspend fun updateList(list: TaskListEntity)

    @Delete
    suspend fun deleteList(list: TaskListEntity)
}
