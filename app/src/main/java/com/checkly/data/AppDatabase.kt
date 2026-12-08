package com.checkly.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Folder::class,
        TaskList::class,
        Task::class,
        SubTask::class,
        Tag::class,
        TaskTagCrossRef::class,
        Habit::class,
        HabitCheckIn::class,
        DailyNote::class,
        Reference::class,
        SmartList::class,
        TaskTemplate::class,
        PomodoroSession::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun taskListDao(): TaskListDao
    abstract fun taskDao(): TaskDao
    abstract fun subTaskDao(): SubTaskDao
    abstract fun tagDao(): TagDao
    abstract fun habitDao(): HabitDao
    abstract fun pomodoroDao(): PomodoroDao
    abstract fun dailyNoteDao(): DailyNoteDao
    abstract fun referenceDao(): ReferenceDao
    abstract fun smartListDao(): SmartListDao
    abstract fun templateDao(): TemplateDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `folders` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL)"
                )
                db.execSQL("ALTER TABLE `task_lists` ADD COLUMN `folderId` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `pinned` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `status` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `daily_notes` (" +
                        "`date` TEXT NOT NULL PRIMARY KEY, " +
                        "`content` TEXT NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `smart_lists` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`query` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `templates` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`items` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_task_lists_folderId ON task_lists(folderId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_completed_dueAt ON tasks(completed, dueAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_list_sort ON tasks(listId, sortOrder)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_pinned ON tasks(pinned)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_dueAt ON tasks(dueAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_subtasks_taskId ON subtasks(taskId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_task_tags_tagId ON task_tags(tagId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_pomodoro_taskId ON pomodoro_sessions(taskId)")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `references` (" +
                        "`sourceType` TEXT NOT NULL, `sourceKey` TEXT NOT NULL, " +
                        "`targetType` TEXT NOT NULL, `targetKey` TEXT NOT NULL, " +
                        "PRIMARY KEY(`sourceType`, `sourceKey`, `targetType`, `targetKey`))"
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `seriesDueAt` INTEGER")
            }
        }

        fun get(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "checkly.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
