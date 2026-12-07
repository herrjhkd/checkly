package com.checkly.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<Folder>>

    @Insert
    suspend fun insert(folder: Folder): Long

    @Update
    suspend fun update(folder: Folder)

    @Delete
    suspend fun delete(folder: Folder)

    @Query("SELECT * FROM folders ORDER BY id")
    suspend fun getAll(): List<Folder>

    @Query("UPDATE task_lists SET folderId = :folderId WHERE id = :listId")
    suspend fun moveList(listId: Long, folderId: Long)
}

@Dao
interface TaskListDao {
    @Query("SELECT * FROM task_lists ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<TaskList>>

    @Insert
    suspend fun insert(list: TaskList): Long

    @Update
    suspend fun update(list: TaskList)

    @Delete
    suspend fun delete(list: TaskList)

    @Query("SELECT * FROM task_lists WHERE id = :id")
    suspend fun getById(id: Long): TaskList?

    @Query("SELECT COUNT(*) FROM task_lists")
    suspend fun count(): Int

    @Query("SELECT * FROM task_lists ORDER BY id")
    suspend fun getAll(): List<TaskList>
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE completed = 0 ORDER BY completed, dueAt IS NULL, dueAt, priority DESC, id DESC")
    fun observeActive(): Flow<List<Task>>

    @Query("SELECT * FROM tasks ORDER BY completed, dueAt IS NULL, dueAt, priority DESC, id DESC")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE listId = :listId AND completed = 0 ORDER BY completed, dueAt IS NULL, dueAt, priority DESC, id DESC")
    fun observeActiveByList(listId: Long): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE completed = 0 AND dueAt IS NOT NULL AND dueAt < :end ORDER BY dueAt")
    fun observeDueBefore(end: Long): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE listId = :listId ORDER BY sortOrder, id")
    suspend fun getByList(listId: Long): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeById(id: Long): Flow<Task?>

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)

    @Query("DELETE FROM tasks WHERE listId = :listId")
    suspend fun deleteByList(listId: Long)

    @Query("UPDATE tasks SET completed = :done, completedAt = :at WHERE id = :id")
    suspend fun setCompleted(id: Long, done: Boolean, at: Long?)

    @Query("SELECT * FROM tasks ORDER BY id")
    suspend fun getAll(): List<Task>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM tasks WHERE listId = :listId")
    suspend fun maxSortOrder(listId: Long): Int

    @Query("SELECT COUNT(*) FROM tasks WHERE pinned = 1 AND completed = 0")
    suspend fun countPinned(): Int

    @Query("SELECT * FROM tasks WHERE listId = :listId")
    suspend fun getAllByList(listId: Long): List<Task>

    @Query("SELECT * FROM tasks WHERE completed = 0 AND dueAt >= :start AND dueAt < :end ORDER BY dueAt")
    suspend fun getDueBetween(start: Long, end: Long): List<Task>
}

data class SubTaskProgress(
    val taskId: Long,
    val total: Int,
    val doneCount: Int
)

@Dao
interface SubTaskDao {
    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder, id")
    fun observeByTask(taskId: Long): Flow<List<SubTask>>

    @Query("SELECT * FROM subtasks")
    fun observeAll(): Flow<List<SubTask>>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder, id")
    suspend fun getByTask(taskId: Long): List<SubTask>

    @Insert
    suspend fun insert(sub: SubTask): Long

    @Update
    suspend fun update(sub: SubTask)

    @Delete
    suspend fun delete(sub: SubTask)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteByTask(taskId: Long)

    @Query("SELECT COUNT(*) FROM subtasks WHERE taskId = :taskId")
    suspend fun countByTask(taskId: Long): Int

    @Query("SELECT * FROM subtasks ORDER BY id")
    suspend fun getAll(): List<SubTask>

    @Query("SELECT taskId, COUNT(*) AS total, SUM(CASE WHEN done THEN 1 ELSE 0 END) AS doneCount FROM subtasks GROUP BY taskId")
    fun observeProgress(): Flow<List<SubTaskProgress>>
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name")
    fun observeAll(): Flow<List<Tag>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: Tag): Long

    @Delete
    suspend fun delete(tag: Tag)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(ref: TaskTagCrossRef)

    @Query("DELETE FROM task_tags WHERE taskId = :taskId")
    suspend fun unlinkAll(taskId: Long)

    @Query("SELECT t.* FROM tags t INNER JOIN task_tags r ON r.tagId = t.id WHERE r.taskId = :taskId")
    suspend fun tagsForTask(taskId: Long): List<Tag>

    @Query("SELECT * FROM task_tags")
    fun observeAllLinks(): Flow<List<TaskTagCrossRef>>

    @Query("SELECT * FROM tags ORDER BY id")
    suspend fun getAll(): List<Tag>

    @Query("SELECT * FROM task_tags")
    suspend fun getAllLinks(): List<TaskTagCrossRef>

    @Query("SELECT tagId FROM task_tags WHERE taskId = :taskId")
    suspend fun tagIdsForTask(taskId: Long): List<Long>
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt")
    fun observeAll(): Flow<List<Habit>>

    @Insert
    suspend fun insert(habit: Habit): Long

    @Update
    suspend fun update(habit: Habit)

    @Delete
    suspend fun delete(habit: Habit)

    @Query("SELECT * FROM habit_checkins ORDER BY date")
    fun observeAllCheckIns(): Flow<List<HabitCheckIn>>

    @Query("SELECT * FROM habit_checkins WHERE habitId = :habitId ORDER BY date")
    fun observeCheckIns(habitId: Long): Flow<List<HabitCheckIn>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun checkIn(item: HabitCheckIn)

    @Query("DELETE FROM habit_checkins WHERE habitId = :habitId AND date = :date")
    suspend fun uncheck(habitId: Long, date: String): Int

    @Query("DELETE FROM habit_checkins WHERE habitId = :habitId")
    suspend fun deleteCheckIns(habitId: Long)

    @Query("SELECT * FROM habits ORDER BY id")
    suspend fun getAll(): List<Habit>

    @Query("SELECT * FROM habit_checkins")
    suspend fun getAllCheckIns(): List<HabitCheckIn>
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<TaskTemplate>>

    @Insert
    suspend fun insert(template: TaskTemplate): Long

    @Delete
    suspend fun delete(template: TaskTemplate)

    @Query("SELECT * FROM templates ORDER BY id")
    suspend fun getAll(): List<TaskTemplate>
}

@Dao
interface SmartListDao {
    @Query("SELECT * FROM smart_lists ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<SmartList>>

    @Insert
    suspend fun insert(list: SmartList): Long

    @Delete
    suspend fun delete(list: SmartList)

    @Query("SELECT * FROM smart_lists ORDER BY id")
    suspend fun getAll(): List<SmartList>
}

@Dao
interface ReferenceDao {
    @Query("DELETE FROM `references` WHERE sourceType = :sourceType AND sourceKey = :sourceKey")
    suspend fun deleteSource(sourceType: String, sourceKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reference: Reference)

    @Query("SELECT * FROM `references` WHERE targetType = :targetType AND targetKey = :targetKey")
    suspend fun inbound(targetType: String, targetKey: String): List<Reference>

    @Query("SELECT * FROM `references`")
    suspend fun getAll(): List<Reference>
}

@Dao
interface DailyNoteDao {
    @Query("SELECT * FROM daily_notes WHERE date = :date")
    suspend fun get(date: String): DailyNote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: DailyNote)

    @Query("SELECT * FROM daily_notes ORDER BY date")
    suspend fun getAll(): List<DailyNote>
}

@Dao
interface PomodoroDao {
    @Query("SELECT * FROM pomodoro_sessions ORDER BY startedAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<PomodoroSession>>

    @Insert
    suspend fun insert(session: PomodoroSession): Long

    @Query("SELECT COALESCE(SUM(minutes), 0) FROM pomodoro_sessions WHERE completed = 1 AND startedAt >= :since")
    fun observeMinutesSince(since: Long): Flow<Int>

    @Query("SELECT * FROM pomodoro_sessions ORDER BY id")
    suspend fun getAll(): List<PomodoroSession>

    @Query("DELETE FROM pomodoro_sessions WHERE taskId = :taskId")
    suspend fun deleteByTask(taskId: Long)
}
