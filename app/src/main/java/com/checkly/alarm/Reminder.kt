package com.checkly.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.checkly.MainActivity
import com.checkly.R
import com.checkly.data.Task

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
            context, taskId.toInt(), intent,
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
            context, task.id.toInt(), intent,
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
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle(title)
            .setContentText(if (note.isBlank()) "小勾提醒" else note)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            nm.notify((intent.getLongExtra(EXTRA_ID, 0).toInt()), n)
        } catch (_: SecurityException) {
        }
    }

    companion object {
        const val CHANNEL_ID = "checkly_reminder"
        const val EXTRA_TITLE = "title"
        const val EXTRA_NOTE = "note"
        const val EXTRA_ID = "id"

        fun ensureChannel(context: Context) {
            val nm = NotificationManagerCompat.from(context)
            val channel = NotificationChannelCompat.Builder(
                CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH
            ).setName("任务提醒").setDescription("清单任务的到期提醒").build()
            nm.createNotificationChannel(channel)
        }
    }
}
