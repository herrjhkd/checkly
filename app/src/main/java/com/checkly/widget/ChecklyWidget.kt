package com.checkly.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.checkly.MainActivity
import com.checkly.data.AppDatabase
import com.checkly.util.Dates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ChecklyWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = AppDatabase.get(context)
        val today = LocalDate.now()
        val items = db.taskDao().getAll()
            .filter { !it.completed && it.dueAt != null && Dates.localDate(it.dueAt!!) == today }
            .map { it.id to it.title }
        provideContent { WidgetContent(context, items) }
    }
}

@Composable
private fun WidgetContent(context: Context, items: List<Pair<Long, String>>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(0xFFFFF3F0.toInt()))
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            "今天 · ${items.size} 项",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = ColorProvider(0xFFE25555.toInt())
            )
        )
        Text(
            "点标题打开，点 ✓ 完成",
            style = TextStyle(fontSize = 10.sp, color = ColorProvider(0xFF8C7F7D.toInt()))
        )
        if (items.isEmpty()) {
            Text(
                "今天没有任务",
                style = TextStyle(fontSize = 13.sp, color = ColorProvider(0xFF8C7F7D.toInt()))
            )
        } else {
            items.take(4).forEach { (id, title) ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "· $title",
                        modifier = GlanceModifier.defaultWeight()
                            .clickable(actionStartActivity<MainActivity>()),
                        style = TextStyle(fontSize = 13.sp, color = ColorProvider(0xFF2E2727.toInt())),
                        maxLines = 1
                    )
                    Text(
                        "✓",
                        modifier = GlanceModifier.clickable(
                            actionSendBroadcast(
                                Intent(context, WidgetActionReceiver::class.java).apply {
                                    action = WidgetActionReceiver.ACTION_COMPLETE
                                    putExtra("id", id)
                                }
                            )
                        ),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(0xFF44B678.toInt())
                        )
                    )
                }
            }
        }
    }
}

class ChecklyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChecklyWidget()
}

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("id", -1L)
        if (id <= 0 || intent.action != ACTION_COMPLETE) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AppDatabase.get(context).taskDao().setCompleted(id, true, System.currentTimeMillis())
                val w = ChecklyWidget()
                GlanceAppWidgetManager(context).getGlanceIds(ChecklyWidget::class.java).forEach { gid ->
                    w.update(context, gid)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE = "com.checkly.WIDGET_COMPLETE"
    }
}
