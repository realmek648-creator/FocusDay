package com.focusday.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusday.app.data.local.model.RepeatRule
import java.time.LocalDate

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["listId"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val listId: Long? = null,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val isImportant: Boolean = false,
    val isMyDay: Boolean = false,
    val dueDate: LocalDate? = null,
    val reminderTimeMillis: Long? = null,
    val repeatRule: RepeatRule = RepeatRule.NONE,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)
