package com.checkly.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.checkly.ChecklyApp
import com.checkly.alarm.ReminderScheduler
import com.checkly.data.Habit
import com.checkly.data.HabitCheckIn
import com.checkly.data.PomodoroSession
import com.checkly.data.SubTask
import com.checkly.data.Tag
import com.checkly.data.Task
import com.checkly.data.TaskList
import com.checkly.data.TaskTagCrossRef
import com.checkly.util.Dates
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = (app as ChecklyApp).database
    private val scheduler = ReminderScheduler(app)

    val lists: StateFlow<List<TaskList>> = db.taskListDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeTasks: StateFlow<List<Task>> = db.taskDao().observeActive()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allTasks: StateFlow<List<Task>> = db.taskDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val habits: StateFlow<List<Habit>> = db.habitDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val checkIns: StateFlow<List<HabitCheckIn>> = db.habitDao().observeAllCheckIns()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sessions: StateFlow<List<PomodoroSession>> = db.pomodoroDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tags: StateFlow<List<Tag>> = db.tagDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tagLinks: StateFlow<List<TaskTagCrossRef>> = db.tagDao().observeAllLinks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            if (db.taskListDao().count() == 0) {
                db.taskListDao().insert(TaskList(name = "收件箱", color = 0xFFFF6B6B.toInt(), icon = "inbox", sortOrder = 0))
                db.taskListDao().insert(TaskList(name = "工作", color = 0xFF2EC4B6.toInt(), icon = "work", sortOrder = 1))
                db.taskListDao().insert(TaskList(name = "生活", color = 0xFFFFC93C.toInt(), icon = "home", sortOrder = 2))
            }
        }
    }

    fun addList(name: String, color: Int) = viewModelScope.launch {
        val order = lists.value.size
        db.taskListDao().insert(TaskList(name = name, color = color, sortOrder = order))
    }

    fun deleteList(list: TaskList) = viewModelScope.launch {
        db.taskDao().deleteByList(list.id)
        db.taskListDao().delete(list)
    }

    fun addTask(
        title: String,
        listId: Long,
        note: String = "",
        dueAt: Long? = null,
        remindAt: Long? = null,
        priority: Int = 0,
        repeatRule: String = "NONE",
        tagIds: List<Long> = emptyList()
    ) = viewModelScope.launch {
        val t = Task(
            listId = listId,
            title = title,
            note = note,
            dueAt = dueAt,
            remindAt = remindAt,
            priority = priority,
            repeatRule = repeatRule
        )
        val id = db.taskDao().insert(t)
        tagIds.forEach { db.tagDao().link(TaskTagCrossRef(id, it)) }
        scheduler.schedule(t.copy(id = id))
    }

    fun updateTask(task: Task, tagIds: List<Long>) = viewModelScope.launch {
        db.taskDao().update(task)
        db.tagDao().unlinkAll(task.id)
        tagIds.forEach { db.tagDao().link(TaskTagCrossRef(task.id, it)) }
        scheduler.schedule(task)
    }

    suspend fun addTagSuspend(name: String): Long = db.tagDao().insert(Tag(name = name, color = 0xFF9B6BFF.toInt()))

    suspend fun loadTags(taskId: Long): List<Tag> = db.tagDao().tagsForTask(taskId)

    fun deleteTask(task: Task) = viewModelScope.launch {
        scheduler.cancel(task.id)
        db.subTaskDao().deleteByTask(task.id)
        db.taskDao().delete(task)
    }

    fun toggleTask(task: Task) = viewModelScope.launch {
        if (task.completed) {
            db.taskDao().setCompleted(task.id, false, null)
            scheduler.schedule(task.copy(completed = false))
            return@launch
        }
        db.taskDao().setCompleted(task.id, true, System.currentTimeMillis())
        scheduler.cancel(task.id)
        if (task.repeatRule != "NONE" && task.dueAt != null) {
            val next = Dates.nextOccurrence(task.dueAt, task.repeatRule) ?: return@launch
            val shift = if (task.remindAt != null) task.dueAt - task.remindAt else 0L
            val newTask = task.copy(
                id = 0,
                completed = false,
                completedAt = null,
                dueAt = next,
                remindAt = if (task.remindAt != null) next - shift else null
            )
            val newId = db.taskDao().insert(newTask)
            db.subTaskDao().getByTask(task.id).forEach { s ->
                db.subTaskDao().insert(s.copy(id = 0, taskId = newId, done = false))
            }
            scheduler.schedule(newTask.copy(id = newId))
        }
    }

    fun addSubTask(taskId: Long, title: String) = viewModelScope.launch {
        val count = db.subTaskDao().countByTask(taskId)
        db.subTaskDao().insert(SubTask(taskId = taskId, title = title, sortOrder = count))
    }

    fun toggleSubTask(sub: SubTask) = viewModelScope.launch {
        db.subTaskDao().update(sub.copy(done = !sub.done))
    }

    fun deleteSubTask(sub: SubTask) = viewModelScope.launch {
        db.subTaskDao().delete(sub)
    }

    fun deleteCompleted() = viewModelScope.launch {
        allTasks.value.filter { it.completed }.forEach { db.taskDao().delete(it) }
    }

    fun addHabit(name: String, color: Int) = viewModelScope.launch {
        db.habitDao().insert(Habit(name = name, color = color))
    }

    fun deleteHabit(habit: Habit) = viewModelScope.launch {
        db.habitDao().delete(habit)
    }

    fun toggleCheckIn(habitId: Long, dateKey: String) = viewModelScope.launch {
        val exists = checkIns.value.any { it.habitId == habitId && it.date == dateKey }
        if (exists) db.habitDao().uncheck(habitId, dateKey)
        else db.habitDao().checkIn(HabitCheckIn(habitId = habitId, date = dateKey))
    }

    fun subtasksOf(taskId: Long) = db.subTaskDao().observeByTask(taskId)

    fun savePomodoro(taskId: Long?, minutes: Int, completed: Boolean) = viewModelScope.launch {
        db.pomodoroDao().insert(
            PomodoroSession(startedAt = System.currentTimeMillis(), minutes = minutes, completed = completed, taskId = taskId)
        )
    }

    companion object {
        fun factory(app: Application) = viewModelFactory {
            initializer { AppViewModel(app) }
        }
    }
}
