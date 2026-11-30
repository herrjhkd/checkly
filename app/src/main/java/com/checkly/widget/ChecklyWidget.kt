package com.checkly.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.checkly.MainActivity
import com.checkly.data.AppDatabase
import com.checkly.util.Dates
import java.time.LocalDate

class ChecklyWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = AppDatabase.get(context)
        val today = LocalDate.now()
        val titles = db.taskDao().getAll()
            .filter { !it.completed && it.dueAt != null && Dates.localDate(it.dueAt!!) == today }
            .map { it.title }
        provideContent { WidgetContent(titles) }
    }
}

@Composable
private fun WidgetContent(titles: List<String>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(0xFFFFF3F0.toInt()))
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            "今天 · ${titles.size} 项",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = ColorProvider(0xFFE25555.toInt())
            )
        )
        Spacer(GlanceModifier.height(8.dp))
        if (titles.isEmpty()) {
            Text(
                "今天没有任务",
                style = TextStyle(fontSize = 13.sp, color = ColorProvider(0xFF8C7F7D.toInt()))
            )
        } else {
            titles.take(4).forEach { t ->
                Text(
                    "· $t",
                    style = TextStyle(fontSize = 13.sp, color = ColorProvider(0xFF2E2727.toInt())),
                    maxLines = 1
                )
            }
        }
    }
}

class ChecklyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChecklyWidget()
}
