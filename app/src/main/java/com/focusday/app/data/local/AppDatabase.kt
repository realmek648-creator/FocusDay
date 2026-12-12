package com.focusday.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.focusday.app.data.local.dao.TaskDao
import com.focusday.app.data.local.dao.TaskListDao
import com.focusday.app.data.local.entity.SubTaskEntity
import com.focusday.app.data.local.entity.TaskEntity
import com.focusday.app.data.local.entity.TaskListEntity
import com.focusday.app.data.local.model.RepeatRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

@Database(
    entities = [TaskListEntity::class, TaskEntity::class, SubTaskEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskListDao(): TaskListDao
    abstract fun taskDao(): TaskDao

    companion object {
        fun buildDatabase(context: Context): AppDatabase {
            lateinit var instance: AppDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "focusday.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            seedInitialData(instance)
                        }
                    }
                })
                .build()
            return instance
        }

        private suspend fun seedInitialData(db: AppDatabase) {
            val listDao = db.taskListDao()
            val taskDao = db.taskDao()
            val today = LocalDate.now()

            val groceriesId = listDao.insertList(
                TaskListEntity(
                    name = "Groceries",
                    colorHex = 0xFF00897B,
                    iconEmoji = "🛒"
                )
            )

            val morningTaskId = taskDao.insertTask(
                TaskEntity(
                    title = "Review weekly project milestones",
                    notes = "Prepare summary points for the 10 AM standup.",
                    isImportant = true,
                    isMyDay = true,
                    dueDate = today,
                    repeatRule = RepeatRule.WEEKDAYS
                )
            )
            taskDao.insertSubTask(SubTaskEntity(taskId = morningTaskId, title = "Check sprint board", sortOrder = 0))
            taskDao.insertSubTask(SubTaskEntity(taskId = morningTaskId, title = "Update blockers list", sortOrder = 1))

            taskDao.insertTask(
                TaskEntity(
                    listId = groceriesId,
                    title = "Pick up coffee beans, oat milk, and avocados",
                    isMyDay = true,
                    dueDate = today
                )
            )

            taskDao.insertTask(
                TaskEntity(
                    title = "Book dentist checkup",
                    isImportant = true,
                    dueDate = today.plusDays(1)
                )
            )

            taskDao.insertTask(
                TaskEntity(
                    title = "Pay electricity bill",
                    dueDate = today.minusDays(1),
                    notes = "Use the utility portal before late fee applies."
                )
            )

            taskDao.insertTask(
                TaskEntity(
                    listId = groceriesId,
                    title = "Restock sparkling water",
                    isCompleted = true,
                    completedAt = System.currentTimeMillis()
                )
            )
        }
    }
}
