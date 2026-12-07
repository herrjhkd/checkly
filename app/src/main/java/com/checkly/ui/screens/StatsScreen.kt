package com.checkly.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkly.ui.AppViewModel
import com.checkly.ui.theme.Coral
import com.checkly.ui.theme.Mint
import com.checkly.ui.theme.Muted
import com.checkly.util.Dates
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max

@Composable
fun StatsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val all by vm.allTasks.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()

    val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
    val donePerDay = days.map { d -> all.count { it.completedAt != null && Dates.localDate(it.completedAt!!) == d } }
    val pomoPerDay = days.map { d -> sessions.filter { it.completed && Dates.localDate(it.startedAt) == d }.sumOf { it.minutes } }
    val totalDone = all.count { it.completed }
    val totalPomo = sessions.filter { it.completed }.sumOf { it.minutes }
    val maxDone = max(donePerDay.maxOrNull() ?: 0, 1)

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            Text("统计", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("累计完成", "${totalDone} 项", Modifier.weight(1f))
            StatCard("番茄总时长", "${totalPomo} 分钟", Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("近 7 天完成", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                    val n = days.size
                    val slot = size.width / n
                    val barW = slot * 0.48f
                    val gap = slot * 0.18f
                    donePerDay.forEachIndexed { i, v ->
                        val h = size.height * (v.toFloat() / maxDone) * 0.86f
                        val x = i * slot + gap
                        val y = size.height - h
                        drawRoundRect(
                            color = Coral,
                            topLeft = Offset(x, y),
                            size = Size(barW, h.coerceAtLeast(2f)),
                            cornerRadius = CornerRadius(barW / 3, barW / 3)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    days.forEach { d -> Text(d.format(DateTimeFormatter.ofPattern("M/d")), Modifier.weight(1f), fontSize = 10.sp, color = Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("近 7 天番茄（分钟）", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    days.forEachIndexed { i, _ ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${pomoPerDay[i]}", color = Mint, fontWeight = FontWeight.Bold)
                            Text(days[i].format(DateTimeFormatter.ofPattern("M/d")), fontSize = 10.sp, color = Muted)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
        }
    }
}
