package com.checkly.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class Folder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "task_lists", indices = [Index(value = ["folderId"], name = "idx_task_lists_folderId")])
data class TaskList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int,
    val icon: String = "list",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val folderId: Long = 0
)

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["completed", "dueAt"], name = "idx_tasks_completed_dueAt"),
        Index(value = ["listId", "sortOrder"], name = "idx_tasks_list_sort"),
        Index(value = ["pinned"], name = "idx_tasks_pinned"),
        Index(value = ["dueAt"], name = "idx_tasks_dueAt")
    ]
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val title: String,
    val note: String = "",
    val dueAt: Long? = null,
    val remindAt: Long? = null,
    val priority: Int = 0,
    val repeatRule: String = "NONE",
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
    val pinned: Boolean = false,
    val status: Int = 0,
    val seriesDueAt: Long? = null
)

@Entity(tableName = "subtasks", indices = [Index(value = ["taskId"], name = "idx_subtasks_taskId")])
data class SubTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val done: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int
)

@Entity(tableName = "task_tags", primaryKeys = ["taskId", "tagId"], indices = [Index(value = ["tagId"], name = "idx_task_tags_tagId")])
data class TaskTagCrossRef(
    val taskId: Long,
    val tagId: Long
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int,
    val icon: String = "star",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_checkins", primaryKeys = ["habitId", "date"])
data class HabitCheckIn(
    val habitId: Long,
    val date: String,
    val checkedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "templates")
data class TaskTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val items: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "smart_lists")
data class SmartList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val query: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "references", primaryKeys = ["sourceType", "sourceKey", "targetType", "targetKey"])
data class Reference(
    val sourceType: String,
    val sourceKey: String,
    val targetType: String,
    val targetKey: String
)

@Entity(tableName = "daily_notes")
data class DailyNote(
    @PrimaryKey val date: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pomodoro_sessions", indices = [Index(value = ["taskId"], name = "idx_pomodoro_taskId")])
data class PomodoroSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long? = null,
    val startedAt: Long,
    val minutes: Int,
    val completed: Boolean
)
