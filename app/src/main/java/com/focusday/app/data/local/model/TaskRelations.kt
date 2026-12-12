package com.focusday.app.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import com.focusday.app.data.local.entity.SubTaskEntity
import com.focusday.app.data.local.entity.TaskEntity
import com.focusday.app.data.local.entity.TaskListEntity

data class TaskWithSubTasks(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subTasks: List<SubTaskEntity>
)

data class TaskListWithCount(
    @Embedded val taskList: TaskListEntity,
    val activeTaskCount: Int
)
