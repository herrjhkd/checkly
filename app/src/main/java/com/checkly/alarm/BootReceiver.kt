package com.checkly.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.checkly.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON"
        ) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.get(context)
                val scheduler = ReminderScheduler(context)
                val now = System.currentTimeMillis()
                db.taskDao().getAll()
                    .filter { !it.completed && it.remindAt != null && it.remindAt > now }
                    .forEach { scheduler.schedule(it) }
            } finally {
                pending.finish()
            }
        }
    }
}
