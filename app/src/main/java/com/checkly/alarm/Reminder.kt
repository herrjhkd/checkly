package com.checkly.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.checkly.MainActivity
import com.checkly.data.AppDatabase
import com.checkly.R
import com.checkly.data.PomodoroSession
import com.checkly.data.Task

private fun reqCode(taskId: Long, salt: Int): Int =
    ((taskId.hashCode() * 31 + salt) and 0x7FFFFFFF)

class ReminderScheduler(private val context: Context) {

    fun schedule(task: Task) {
        if (task.completed || task.remindAt == null) {
            cancel(task.id)
            return
        }
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(task)
        set(am, task.remindAt, pi)
    }

    private fun set(am: AlarmManager, at: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                val show = PendingIntent.getActivity(
                    context, 0,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(taskId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.checkly.REMIND.$taskId"
        }
        val pi = PendingIntent.getBroadcast(
            context, reqCode(taskId, 0), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    fun canExact(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: true
    }

    fun notificationsEnabled(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    suspend fun notifyMissed() {
        val db = AppDatabase.get(context)
        val now = System.currentTimeMillis()
        val prefs = context.getSharedPreferences("missed_reminders", Context.MODE_PRIVATE)
        db.taskDao().getAll().filter { task ->
            !task.completed && task.remindAt != null && task.remindAt in (now - 72 * 3600_000L)..now &&
                !prefs.getBoolean("${task.id}:${task.remindAt}", false)
        }.forEach { task ->
            ReminderReceiver.showNotification(context, task.title, "错过的提醒：${task.note}".trimEnd('：'), task.id)
            prefs.edit().putBoolean("${task.id}:${task.remindAt}", true).apply()
        }
    }

    fun test(delayMs: Long = 5000) {
        val at = System.currentTimeMillis() + delayMs
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.checkly.TEST.$at"
            putExtra(ReminderReceiver.EXTRA_TITLE, "测试提醒")
            putExtra(ReminderReceiver.EXTRA_NOTE, "看到这条说明提醒功能正常")
            putExtra(ReminderReceiver.EXTRA_ID, 999999)
        }
        val pi = PendingIntent.getBroadcast(
            context, 999999, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        set(am, at, pi)
    }

    private fun pendingIntent(task: Task): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.checkly.REMIND.${task.id}"
            putExtra(ReminderReceiver.EXTRA_TITLE, task.title)
            putExtra(ReminderReceiver.EXTRA_NOTE, task.note)
            putExtra(ReminderReceiver.EXTRA_ID, task.id)
        }
        return PendingIntent.getBroadcast(
            context, reqCode(task.id, 0), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "该做这件事了"
        val note = intent.getStringExtra(EXTRA_NOTE).orEmpty()
        val nm = NotificationManagerCompat.from(context)
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val taskId = intent.getLongExtra(EXTRA_ID, 0L)
        val completePi = PendingIntent.getBroadcast(
            context, reqCode(taskId, 1),
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ReminderActionReceiver.ACTION_COMPLETE
                putExtra(EXTRA_ID, taskId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val ackPi = PendingIntent.getBroadcast(
            context, reqCode(taskId, 3),
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ReminderActionReceiver.ACTION_ACK
                putExtra(EXTRA_ID, taskId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozePi = PendingIntent.getBroadcast(
            context, reqCode(taskId, 2),
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ReminderActionReceiver.ACTION_SNOOZE
                putExtra(EXTRA_ID, taskId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle(title)
            .setContentText(if (note.isBlank()) "小勾提醒" else note)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(R.drawable.ic_stat_check, "完成", completePi)
            .addAction(0, "知道了", ackPi)
            .addAction(0, "稍后 10 分钟", snoozePi)
            .build()
        try {
            nm.notify(reqCode(intent.getLongExtra(EXTRA_ID, 0L), 0), n)
        } catch (_: SecurityException) {
        }
    }

    companion object {
        const val CHANNEL_ID = "checkly_reminder"
        const val EXTRA_TITLE = "title"
        const val EXTRA_NOTE = "note"
        const val EXTRA_ID = "id"

        fun showNotification(context: Context, title: String, note: String, id: Long) {
            val nm = NotificationManagerCompat.from(context)
            ensureChannel(context)
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val n = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_check).setContentTitle(title).setContentText(note)
                .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true).setContentIntent(open).build()
            try { nm.notify(reqCode(id, 0), n) } catch (_: SecurityException) { }
        }

        fun ensureChannel(context: Context) {
            val nm = NotificationManagerCompat.from(context)
            val channel = NotificationChannelCompat.Builder(
                CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH
            ).setName("任务提醒").setDescription("清单任务的到期提醒").build()
            nm.createNotificationChannel(channel)
        }
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderReceiver.EXTRA_ID, -1L)
        if (id <= 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.get(context)
                when (intent.action) {
                    ACTION_COMPLETE -> {
                        val t = db.taskDao().getById(id)
                        if (t != null) {
                            db.taskDao().update(t.copy(completed = true, completedAt = System.currentTimeMillis(), status = 2))
                        }
                        ReminderScheduler(context).cancel(id)
                    }
                    ACTION_ACK -> {
                        // 只关闭本次通知，不修改任务和提醒时间
                    }
                    ACTION_SNOOZE -> {
                        val t = db.taskDao().getById(id)
                        if (t != null) {
                            val at = System.currentTimeMillis() + 10 * 60 * 1000L
                            db.taskDao().update(t.copy(remindAt = at))
                            ReminderScheduler(context).schedule(t.copy(remindAt = at))
                        }
                    }
                }
                NotificationManagerCompat.from(context).cancel(reqCode(id, 0))
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE = "com.checkly.ACTION_COMPLETE"
        const val ACTION_SNOOZE = "com.checkly.ACTION_SNOOZE"
        const val ACTION_ACK = "com.checkly.ACTION_ACK"
    }
}

class PomodoroScheduler(private val context: Context) {
    fun scheduleSeconds(seconds: Long, taskId: Long?, minutes: Int) {
        val at = System.currentTimeMillis() + seconds * 1000L
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, PomodoroReceiver::class.java).apply {
            action = "com.checkly.POMODORO_DONE"
            putExtra("taskId", taskId ?: -1L)
            putExtra("minutes", minutes)
        }
        val pi = PendingIntent.getBroadcast(
            context, 888888, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel() {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            context, 888888,
            Intent(context, PomodoroReceiver::class.java).apply { action = "com.checkly.POMODORO_DONE" },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }
}

class PomodoroReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nm = NotificationManagerCompat.from(context)
        ReminderReceiver.ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, ReminderReceiver.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle("番茄完成")
            .setContentText("这一轮专注结束了，休息一下吧")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            nm.notify(888888, n)
        } catch (_: SecurityException) {
        }

        val taskId = intent.getLongExtra("taskId", -1L)
        val minutes = intent.getIntExtra("minutes", 25)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AppDatabase.get(context).pomodoroDao().insert(
                    PomodoroSession(
                        taskId = if (taskId > 0) taskId else null,
                        startedAt = System.currentTimeMillis(),
                        minutes = minutes,
                        completed = true
                    )
                )
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }
}
