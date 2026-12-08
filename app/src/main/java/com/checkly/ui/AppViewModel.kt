package com.checkly.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.checkly.ChecklyApp
import com.checkly.alarm.ReminderScheduler
import com.checkly.data.DailyNote
import com.checkly.data.Folder
import com.checkly.data.Habit
import com.checkly.data.SmartList
import com.checkly.data.HabitCheckIn
import com.checkly.data.PomodoroSession
import com.checkly.data.SubTask
import com.checkly.data.Tag
import com.checkly.data.Task
import com.checkly.data.TaskTemplate
import com.checkly.data.TaskList
import com.checkly.data.Reference
import com.checkly.data.TaskTagCrossRef
import com.checkly.util.Dates
import com.checkly.util.Markdown
import com.checkly.util.Links
import com.checkly.util.SmartQuery
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.settingsDataStore by preferencesDataStore(name = "checkly_settings")

class AppViewModel(private val app: Application) : AndroidViewModel(app) {

    private val db = (app as ChecklyApp).database
    private val scheduler = ReminderScheduler(app)

    val templates: StateFlow<List<TaskTemplate>> = db.templateDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val smartLists: StateFlow<List<SmartList>> = db.smartListDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<Folder>> = db.folderDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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

    /** 0 = 跟随系统，1 = 浅色，2 = 深色 */
    val darkMode: StateFlow<Int> = app.settingsDataStore.data
        .map { it[DARK_MODE] ?: 0 }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setDarkMode(value: Int) = viewModelScope.launch {
        app.settingsDataStore.edit { it[DARK_MODE] = value }
    }

    val subtaskProgress: StateFlow<Map<Long, Pair<Int, Int>>> = db.subTaskDao().observeProgress()
        .map { list -> list.associate { it.taskId to (it.doneCount to it.total) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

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

    fun addTemplate(name: String, titles: List<String>) = viewModelScope.launch {
        val arr = org.json.JSONArray()
        titles.forEach { arr.put(it) }
        db.templateDao().insert(TaskTemplate(name = name, items = arr.toString(), sortOrder = templates.value.size))
    }

    fun deleteTemplate(t: TaskTemplate) = viewModelScope.launch {
        db.templateDao().delete(t)
    }

    fun applyTemplate(t: TaskTemplate) = viewModelScope.launch {
        val listId = lists.value.firstOrNull()?.id ?: return@launch
        val arr = runCatching { org.json.JSONArray(t.items) }.getOrNull() ?: return@launch
        val due = Dates.todayStart() + 9 * 3600_000L
        for (i in 0 until arr.length()) {
            val title = arr.optString(i, "")
            if (title.isNotBlank()) {
                val task = Task(listId = listId, title = title, dueAt = due)
                db.taskDao().insert(task)
            }
        }
    }

    fun addSmartList(name: String, query: SmartQuery.Query) = viewModelScope.launch {
        db.smartListDao().insert(
            SmartList(name = name, query = SmartQuery.toJson(query), sortOrder = smartLists.value.size)
        )
    }

    fun deleteSmartList(list: SmartList) = viewModelScope.launch {
        db.smartListDao().delete(list)
    }

    fun addFolder(name: String) = viewModelScope.launch {
        db.folderDao().insert(Folder(name = name, sortOrder = folders.value.size))
    }

    fun deleteFolder(folder: Folder) = viewModelScope.launch {
        lists.value.filter { it.folderId == folder.id }.forEach { l ->
            db.folderDao().moveList(l.id, 0L)
        }
        db.folderDao().delete(folder)
    }

    fun moveListToFolder(listId: Long, folderId: Long) = viewModelScope.launch {
        db.folderDao().moveList(listId, folderId)
    }

    fun deleteList(list: TaskList) = viewModelScope.launch {
        db.withTransaction {
            db.taskDao().getAllByList(list.id).forEach { t ->
                scheduler.cancel(t.id)
                db.subTaskDao().deleteByTask(t.id)
                db.tagDao().unlinkAll(t.id)
                db.pomodoroDao().deleteByTask(t.id)
            }
            db.taskDao().deleteByList(list.id)
            db.taskListDao().delete(list)
        }
    }

    private suspend fun rebuildTaskReferences(task: Task) {
        db.referenceDao().deleteSource("task", task.id.toString())
        val all = db.taskDao().getAll()
        val byTitle = all.filter { it.id != task.id }.associateBy { it.title.trim() }
        Links.targets(task.title + "\n" + task.note).forEach { target ->
            byTitle[target]?.let { targetTask ->
                db.referenceDao().insert(Reference("task", task.id.toString(), "task", targetTask.id.toString()))
            }
        }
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
        val order = db.taskDao().maxSortOrder(listId) + 1
        val t = Task(
            listId = listId,
            sortOrder = order,
            title = title,
            note = note,
            dueAt = dueAt,
            remindAt = remindAt,
            priority = priority,
            repeatRule = repeatRule
        )
        val id = db.taskDao().insert(t)
        tagIds.forEach { db.tagDao().link(TaskTagCrossRef(id, it)) }
        rebuildTaskReferences(t.copy(id = id))
        scheduler.schedule(t.copy(id = id))
    }

    fun duplicateTask(task: Task) = viewModelScope.launch {
        val copy = task.copy(id = 0, title = "${task.title}（副本）", completed = false, completedAt = null, status = 0, pinned = false,
            sortOrder = db.taskDao().maxSortOrder(task.listId) + 1)
        val id = db.taskDao().insert(copy)
        db.subTaskDao().getByTask(task.id).forEach { sub ->
            db.subTaskDao().insert(sub.copy(id = 0, taskId = id, done = false))
        }
        db.tagDao().tagIdsForTask(task.id).forEach { tid -> db.tagDao().link(TaskTagCrossRef(id, tid)) }
        rebuildTaskReferences(copy.copy(id = id))
        scheduler.schedule(copy.copy(id = id))
    }

    fun updateTask(task: Task, tagIds: List<Long>) = viewModelScope.launch {
        db.taskDao().update(task)
        db.tagDao().unlinkAll(task.id)
        tagIds.forEach { db.tagDao().link(TaskTagCrossRef(task.id, it)) }
        rebuildTaskReferences(task)
        scheduler.schedule(task)
    }

    fun togglePinned(task: Task) = viewModelScope.launch {
        db.withTransaction {
            if (task.pinned) {
                db.taskDao().update(task.copy(pinned = false))
            } else if (db.taskDao().countPinned() < 3) {
                db.taskDao().update(task.copy(pinned = true))
            }
        }
    }

    fun moveTask(task: Task, up: Boolean) = viewModelScope.launch {
        val items = db.taskDao().getByList(task.listId).sortedBy { it.sortOrder }
        val idx = items.indexOfFirst { it.id == task.id }
        val swap = if (up) idx - 1 else idx + 1
        if (idx < 0 || swap !in items.indices) return@launch
        val a = items[idx]
        val b = items[swap]
        db.taskDao().update(a.copy(sortOrder = b.sortOrder))
        db.taskDao().update(b.copy(sortOrder = a.sortOrder))
    }

    suspend fun addTagSuspend(name: String): Long = db.tagDao().insert(Tag(name = name, color = 0xFF9B6BFF.toInt()))

    suspend fun loadTags(taskId: Long): List<Tag> = db.tagDao().tagsForTask(taskId)

    suspend fun backlinksForTask(taskId: Long): List<String> {
        return db.referenceDao().inbound("task", taskId.toString()).mapNotNull { ref ->
            when (ref.sourceType) {
                "task" -> db.taskDao().getById(ref.sourceKey.toLongOrNull() ?: return@mapNotNull null)?.title
                "note" -> "每日笔记 ${ref.sourceKey}"
                else -> null
            }
        }
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        scheduler.cancel(task.id)
        db.withTransaction {
            db.subTaskDao().deleteByTask(task.id)
            db.tagDao().unlinkAll(task.id)
            db.pomodoroDao().deleteByTask(task.id)
            db.taskDao().delete(task)
        }
    }

    fun setTaskStatus(task: Task, status: Int) = viewModelScope.launch {
        if (status == 2) {
            db.taskDao().update(task.copy(status = 2, completed = true, completedAt = System.currentTimeMillis()))
            scheduler.cancel(task.id)
        } else {
            db.taskDao().update(task.copy(status = status, completed = false, completedAt = null))
            scheduler.schedule(task.copy(completed = false))
        }
    }

    fun toggleTask(task: Task) = viewModelScope.launch {
        if (task.completed) {
            db.taskDao().update(task.copy(completed = false, completedAt = null, status = 0))
            scheduler.schedule(task.copy(completed = false))
            return@launch
        }
        db.taskDao().update(task.copy(status = 2, completed = true, completedAt = System.currentTimeMillis()))
        scheduler.cancel(task.id)
        if (task.repeatRule != "NONE" && task.dueAt != null) {
            val recurrenceBase = task.seriesDueAt ?: task.dueAt
            val next = Dates.nextOccurrence(recurrenceBase, task.repeatRule) ?: return@launch
            val shift = if (task.remindAt != null) task.dueAt - task.remindAt else 0L
            val newTask = task.copy(
                id = 0,
                completed = false,
                completedAt = null,
                dueAt = next,
                remindAt = if (task.remindAt != null) next - shift else null,
                seriesDueAt = null
            )
            val newId = db.taskDao().insert(newTask)
            db.subTaskDao().getByTask(task.id).forEach { s ->
                db.subTaskDao().insert(s.copy(id = 0, taskId = newId, done = false))
            }
            db.tagDao().tagIdsForTask(task.id).forEach { tid ->
                db.tagDao().link(TaskTagCrossRef(newId, tid))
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
        val done = allTasks.value.filter { it.completed }
        db.withTransaction {
            done.forEach { t ->
                scheduler.cancel(t.id)
                db.subTaskDao().deleteByTask(t.id)
                db.tagDao().unlinkAll(t.id)
                db.pomodoroDao().deleteByTask(t.id)
                db.taskDao().delete(t)
            }
        }
    }

    fun addHabit(name: String, color: Int) = viewModelScope.launch {
        db.habitDao().insert(Habit(name = name, color = color))
    }

    fun updateHabit(habit: Habit) = viewModelScope.launch {
        db.habitDao().update(habit)
    }

    fun deleteHabit(habit: Habit) = viewModelScope.launch {
        db.withTransaction {
            db.habitDao().deleteCheckIns(habit.id)
            db.habitDao().delete(habit)
        }
    }

    fun toggleCheckIn(habitId: Long, dateKey: String) = viewModelScope.launch {
        val deleted = db.habitDao().uncheck(habitId, dateKey)
        if (deleted == 0) db.habitDao().checkIn(HabitCheckIn(habitId = habitId, date = dateKey))
    }

    fun subtasksOf(taskId: Long) = db.subTaskDao().observeByTask(taskId)

    suspend fun loadNote(date: String): DailyNote? = db.dailyNoteDao().get(date)

    fun saveNote(date: String, content: String) = viewModelScope.launch {
        db.dailyNoteDao().upsert(DailyNote(date = date, content = content, updatedAt = System.currentTimeMillis()))
        db.referenceDao().deleteSource("note", date)
        val byTitle = db.taskDao().getAll().associateBy { it.title.trim() }
        Links.targets(content).forEach { target ->
            byTitle[target]?.let { task ->
                db.referenceDao().insert(Reference("note", date, "task", task.id.toString()))
            }
        }
    }

    suspend fun importMarkdown(text: String): Int = withContext(Dispatchers.IO) {
        val parsed = Markdown.parseTasks(text)
        if (parsed.isEmpty()) return@withContext 0
        val listId = db.taskListDao().getAll().firstOrNull()?.id ?: return@withContext 0
        db.withTransaction {
            parsed.forEach { item ->
                db.taskDao().insert(
                    Task(
                        listId = listId,
                        title = item.title,
                        completed = item.completed,
                        completedAt = if (item.completed) System.currentTimeMillis() else null,
                        status = if (item.completed) 2 else 0,
                        sortOrder = db.taskDao().maxSortOrder(listId) + 1
                    )
                )
            }
        }
        parsed.size
    }

    suspend fun exportMarkdown(): String = withContext(Dispatchers.IO) {
        val lists = db.taskListDao().getAll().associateBy { it.id }
        val tasks = db.taskDao().getAll().sortedWith(compareBy({ it.completed }, { it.dueAt ?: Long.MAX_VALUE }, { it.sortOrder }))
        val subtasks = db.subTaskDao().getAll().groupBy { it.taskId }
        val tags = db.tagDao().getAll()
        val tagNames = tags.associateBy({ it.id }, { it.name })
        val notes = db.dailyNoteDao().getAll().sortedByDescending { it.date }
        buildString {
            appendLine("# 小勾 Checkly 导出")
            appendLine()
            appendLine("导出时间：${java.time.Instant.ofEpochMilli(System.currentTimeMillis())}")
            appendLine()
            if (notes.isNotEmpty()) {
                appendLine("## 每日笔记")
                appendLine()
                notes.forEach { note ->
                    appendLine("### ${note.date}")
                    appendLine()
                    appendLine(note.content)
                    appendLine()
                }
            }
            appendLine("## 任务")
            appendLine()
            lists.values.sortedBy { it.sortOrder }.forEach { list ->
                appendLine("### ${list.name}")
                appendLine()
                tasks.filter { it.listId == list.id }.forEach { task ->
                    val mark = if (task.completed) "x" else " "
                    val state = if (task.status == 1 && !task.completed) " **[进行中]**" else ""
                    append("- [$mark] ${task.title}$state")
                    task.dueAt?.let { append(" — ${Dates.relativeLabel(it)} ${Dates.fmtTime(it)}") }
                    if (task.priority > 0) append(" [优先级${task.priority}]")
                    val taskTagNames = db.tagDao().tagIdsForTask(task.id).mapNotNull { tagNames[it] }
                    if (taskTagNames.isNotEmpty()) append(" ${taskTagNames.joinToString(" ") { "#${it.replace(" ", "_")}" }}")
                    appendLine()
                    if (task.note.isNotBlank()) {
                        appendLine("  > " + task.note.replace("\n", "\n  > "))
                    }
                    subtasks[task.id].orEmpty().forEach { sub ->
                        appendLine("  - [${if (sub.done) "x" else " "}] ${sub.title}")
                    }
                }
                appendLine()
            }
        }
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("schemaVersion", 2)
        root.put("appVersion", "1.7")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("templates", JSONArray(db.templateDao().getAll().map {
            JSONObject().put("id", it.id).put("name", it.name).put("items", it.items).put("sortOrder", it.sortOrder)
        }))
        root.put("smartLists", JSONArray(db.smartListDao().getAll().map {
            JSONObject().put("id", it.id).put("name", it.name).put("query", it.query).put("sortOrder", it.sortOrder)
        }))
        root.put("folders", JSONArray(db.folderDao().getAll().map {
            JSONObject().put("id", it.id).put("name", it.name).put("sortOrder", it.sortOrder)
        }))
        root.put("lists", JSONArray(db.taskListDao().getAll().map {
            JSONObject().put("id", it.id).put("name", it.name).put("color", it.color)
                .put("icon", it.icon).put("sortOrder", it.sortOrder).put("createdAt", it.createdAt)
                .put("folderId", it.folderId)
        }))
        root.put("tasks", JSONArray(db.taskDao().getAll().map {
            JSONObject().put("id", it.id).put("listId", it.listId).put("title", it.title)
                .put("note", it.note).put("dueAt", it.dueAt).put("remindAt", it.remindAt)
                .put("priority", it.priority).put("repeatRule", it.repeatRule)
                .put("completed", it.completed).put("completedAt", it.completedAt).put("status", it.status)
                .put("createdAt", it.createdAt).put("sortOrder", it.sortOrder).put("pinned", it.pinned).put("seriesDueAt", it.seriesDueAt)
        }))
        root.put("subtasks", JSONArray(db.subTaskDao().getAll().map {
            JSONObject().put("id", it.id).put("taskId", it.taskId).put("title", it.title)
                .put("done", it.done).put("sortOrder", it.sortOrder)
        }))
        root.put("tags", JSONArray(db.tagDao().getAll().map {
            JSONObject().put("id", it.id).put("name", it.name).put("color", it.color)
        }))
        root.put("links", JSONArray(db.tagDao().getAllLinks().map {
            JSONObject().put("taskId", it.taskId).put("tagId", it.tagId)
        }))
        root.put("habits", JSONArray(db.habitDao().getAll().map {
            JSONObject().put("id", it.id).put("name", it.name).put("color", it.color)
                .put("icon", it.icon).put("createdAt", it.createdAt)
        }))
        root.put("checkins", JSONArray(db.habitDao().getAllCheckIns().map {
            JSONObject().put("habitId", it.habitId).put("date", it.date).put("checkedAt", it.checkedAt)
        }))
        root.put("notes", JSONArray(db.dailyNoteDao().getAll().map {
            JSONObject().put("date", it.date).put("content", it.content).put("updatedAt", it.updatedAt)
        }))
        root.put("references", JSONArray(db.referenceDao().getAll().map {
            JSONObject().put("sourceType", it.sourceType).put("sourceKey", it.sourceKey)
                .put("targetType", it.targetType).put("targetKey", it.targetKey)
        }))
        root.put("sessions", JSONArray(db.pomodoroDao().getAll().map {
            JSONObject().put("id", it.id).put("taskId", it.taskId).put("startedAt", it.startedAt)
                .put("minutes", it.minutes).put("completed", it.completed)
        }))
        root.toString(2)
    }

    suspend fun importJson(text: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(text)
            val schema = if (root.has("schemaVersion")) root.getInt("schemaVersion") else root.optInt("version", 1)
            if (schema !in 1..2) return@withContext false

            val lists = root.optJSONArray("lists") ?: return@withContext false
            val tasks = root.optJSONArray("tasks") ?: JSONArray()
            val subs = root.optJSONArray("subtasks") ?: JSONArray()
            val tags = root.optJSONArray("tags") ?: JSONArray()
            val links = root.optJSONArray("links") ?: JSONArray()

            val listIds = (0 until lists.length()).map { lists.getJSONObject(it).getLong("id") }.toSet()
            val taskIds = (0 until tasks.length()).map { tasks.getJSONObject(it).getLong("id") }.toSet()
            val tagIds = (0 until tags.length()).map { tags.getJSONObject(it).getLong("id") }.toSet()

            for (i in 0 until tasks.length()) {
                val o = tasks.getJSONObject(i)
                if (o.getString("title").isBlank()) return@withContext false
                if (!listIds.contains(o.getLong("listId"))) return@withContext false
            }
            for (i in 0 until subs.length()) {
                if (!taskIds.contains(subs.getJSONObject(i).getLong("taskId"))) return@withContext false
            }
            for (i in 0 until links.length()) {
                val o = links.getJSONObject(i)
                if (!taskIds.contains(o.getLong("taskId")) || !tagIds.contains(o.getLong("tagId"))) return@withContext false
            }

            db.withTransaction {
                val w = db.openHelper.writableDatabase
                listOf(
                    "tasks", "subtasks", "task_tags", "tags", "references", "habits", "habit_checkins",
                    "task_lists", "folders", "templates", "smart_lists", "daily_notes", "pomodoro_sessions"
                ).forEach { w.execSQL("DELETE FROM `$it`") }

                (root.optJSONArray("templates") ?: JSONArray()).let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.templateDao().insert(TaskTemplate(o.getLong("id"), o.getString("name"), o.getString("items"), o.optInt("sortOrder", 0)))
                    }
                }
                (root.optJSONArray("smartLists") ?: JSONArray()).let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.smartListDao().insert(SmartList(o.getLong("id"), o.getString("name"), o.getString("query"), o.optInt("sortOrder", 0)))
                    }
                }
                (root.optJSONArray("folders") ?: JSONArray()).let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.folderDao().insert(Folder(o.getLong("id"), o.getString("name"), o.optInt("sortOrder", 0)))
                    }
                }
                for (i in 0 until lists.length()) {
                    val o = lists.getJSONObject(i)
                    db.taskListDao().insert(TaskList(o.getLong("id"), o.getString("name"), o.getInt("color"),
                        o.optString("icon", "list"), o.optInt("sortOrder", 0), o.optLong("createdAt", System.currentTimeMillis()),
                        o.optLong("folderId", 0)))
                }
                for (i in 0 until tasks.length()) {
                    val o = tasks.getJSONObject(i)
                    db.taskDao().insert(Task(o.getLong("id"), o.getLong("listId"), o.getString("title"),
                        o.optString("note", ""),
                        if (o.isNull("dueAt")) null else o.getLong("dueAt"),
                        if (o.isNull("remindAt")) null else o.getLong("remindAt"),
                        o.optInt("priority", 0), o.optString("repeatRule", "NONE"),
                        o.optBoolean("completed", false),
                        if (o.isNull("completedAt")) null else o.getLong("completedAt"),
                        o.optLong("createdAt", System.currentTimeMillis()), o.optInt("sortOrder", 0),
                        o.optBoolean("pinned", false), o.optInt("status", 0),
                        if (o.isNull("seriesDueAt")) null else o.getLong("seriesDueAt")))
                }
                for (i in 0 until subs.length()) {
                    val o = subs.getJSONObject(i)
                    db.subTaskDao().insert(SubTask(o.getLong("id"), o.getLong("taskId"), o.getString("title"),
                        o.optBoolean("done", false), o.optInt("sortOrder", 0)))
                }
                for (i in 0 until tags.length()) {
                    val o = tags.getJSONObject(i)
                    db.tagDao().insert(Tag(o.getLong("id"), o.getString("name"), o.getInt("color")))
                }
                for (i in 0 until links.length()) {
                    val o = links.getJSONObject(i)
                    db.tagDao().link(TaskTagCrossRef(o.getLong("taskId"), o.getLong("tagId")))
                }
                (root.optJSONArray("habits") ?: JSONArray()).let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.habitDao().insert(Habit(o.getLong("id"), o.getString("name"), o.getInt("color"),
                            o.optString("icon", "star"), o.optLong("createdAt", System.currentTimeMillis())))
                    }
                }
                (root.optJSONArray("checkins") ?: JSONArray()).let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.habitDao().checkIn(HabitCheckIn(o.getLong("habitId"), o.getString("date"), o.optLong("checkedAt", System.currentTimeMillis())))
                    }
                }
                (root.optJSONArray("notes") ?: JSONArray()).let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.dailyNoteDao().upsert(DailyNote(o.getString("date"), o.getString("content"), o.optLong("updatedAt", System.currentTimeMillis())))
                    }
                }
                (root.optJSONArray("references") ?: JSONArray()).let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.referenceDao().insert(Reference(o.getString("sourceType"), o.getString("sourceKey"), o.getString("targetType"), o.getString("targetKey")))
                    }
                }
                (root.optJSONArray("sessions") ?: JSONArray()).let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        db.pomodoroDao().insert(PomodoroSession(o.getLong("id"),
                            if (o.isNull("taskId")) null else o.getLong("taskId"),
                            o.getLong("startedAt"), o.getInt("minutes"), o.optBoolean("completed", false)))
                    }
                }

                if (db.taskListDao().count() == 0) {
                    db.taskListDao().insert(TaskList(name = "收件箱", color = 0xFFFF6B6B.toInt(), icon = "inbox", sortOrder = 0))
                    db.taskListDao().insert(TaskList(name = "工作", color = 0xFF2EC4B6.toInt(), icon = "work", sortOrder = 1))
                    db.taskListDao().insert(TaskList(name = "生活", color = 0xFFFFC93C.toInt(), icon = "home", sortOrder = 2))
                }
            }

            db.taskDao().getAll()
                .filter { !it.completed && it.remindAt != null && it.remindAt > System.currentTimeMillis() }
                .forEach { scheduler.schedule(it) }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun savePomodoro(taskId: Long?, minutes: Int, completed: Boolean) = viewModelScope.launch {
        db.pomodoroDao().insert(
            PomodoroSession(startedAt = System.currentTimeMillis(), minutes = minutes, completed = completed, taskId = taskId)
        )
    }

    companion object {
        private val DARK_MODE = intPreferencesKey("dark_mode")

        fun factory(app: Application) = viewModelFactory {
            initializer { AppViewModel(app) }
        }
    }
}
