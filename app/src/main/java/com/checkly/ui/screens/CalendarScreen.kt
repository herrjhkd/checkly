package com.checkly.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.TaskRow
import com.checkly.ui.theme.Coral
import com.checkly.ui.theme.Muted
import com.checkly.util.Dates
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(vm: AppViewModel, onOpenTask: (Task) -> Unit) {
    var anchor by remember { mutableStateOf(LocalDate.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var weekMode by remember { mutableStateOf(false) }
    val tasks by vm.allTasks.collectAsState()
    val lists by vm.lists.collectAsState()
    val subtasks by vm.allSubtasks.collectAsState()
    val progress = remember(subtasks) { subtasks.groupBy { it.taskId }.mapValues { (_, v) -> v.count { it.done } to v.size } }
    val listMap = lists.associateBy { it.id }

    val pendingByDate = tasks.filter { !it.completed && it.dueAt != null }
        .groupBy { Dates.localDate(it.dueAt!!) }
    val dayTasks = tasks.filter { !it.completed && it.dueAt != null && Dates.localDate(it.dueAt) == selected }

    val weekStart: LocalDate = anchor.with(DayOfWeek.MONDAY)
    val weekDays = (0..6).map { weekStart.plusDays(it.toLong()) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (weekMode) anchor = anchor.minusWeeks(1) else anchor = anchor.minusMonths(1)
            }) { Icon(Icons.Default.ChevronLeft, contentDescription = "上一个") }
            Text(
                if (weekMode) "${weekStart.monthValue}月${weekStart.dayOfMonth}日 - ${weekStart.plusDays(6).monthValue}月${weekStart.plusDays(6).dayOfMonth}日"
                else "${anchor.year}年${anchor.monthValue}月",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = {
                if (weekMode) anchor = anchor.plusWeeks(1) else anchor = anchor.plusMonths(1)
            }) { Icon(Icons.Default.ChevronRight, contentDescription = "下一个") }
            TextButton(onClick = { weekMode = !weekMode }) {
                Text(if (weekMode) "月" else "周")
            }
        }

        if (weekMode) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                weekDays.forEach { d ->
                    val isSel = d == selected
                    val isToday = d == LocalDate.now()
                    val count = pendingByDate[d]?.size ?: 0
                    Column(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { selected = d }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            when (d.dayOfWeek.value) {
                                1 -> "一"; 2 -> "二"; 3 -> "三"; 4 -> "四"; 5 -> "五"; 6 -> "六"; else -> "日"
                            },
                            fontSize = 11.sp,
                            color = if (isSel) Color.White else Muted
                        )
                        Text(
                            "${d.dayOfMonth}",
                            fontSize = 16.sp,
                            fontWeight = if (isToday || isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) Color.White else if (isToday) Coral else MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            Modifier.size(4.dp).clip(CircleShape)
                                .background(if (count > 0) (if (isSel) Color.White else Coral) else Color.Transparent)
                        )
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                    Text(
                        it, Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall, color = Muted
                    )
                }
            }
            val month = YearMonth.from(anchor)
            val first = month.atDay(1)
            val offset = first.dayOfWeek.value - 1
            val days = month.lengthOfMonth()
            val rows = (offset + days + 6) / 7
            Column(Modifier.padding(horizontal = 10.dp)) {
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth().height(48.dp)) {
                        for (c in 0..6) {
                            val idx = r * 7 + c
                            val dayNum = idx - offset + 1
                            if (dayNum in 1..days) {
                                val date = month.atDay(dayNum)
                                val isSelected = date == selected
                                val isToday = date == LocalDate.now()
                                val dots = pendingByDate[date]?.size ?: 0
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Column(
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable { selected = date }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "$dayNum",
                                            fontSize = 14.sp,
                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color.White else if (isToday) Coral else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (dots > 0) {
                                            Box(
                                                Modifier.size(5.dp).clip(CircleShape)
                                                    .background(if (isSelected) Color.White else Coral)
                                            )
                                        } else {
                                            Spacer(Modifier.height(5.dp))
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        Text(
            "${selected.monthValue}月${selected.dayOfMonth}日 · ${dayTasks.size} 项",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 4.dp)
        )

        LazyColumn(Modifier.weight(1f)) {
            if (dayTasks.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                        Text("这天没有安排", color = Muted)
                    }
                }
            }
            items(dayTasks, key = { it.id }) { t ->
                TaskRow(t, listMap[t.listId], onClick = { onOpenTask(t) }, onToggle = { vm.toggleTask(t) }, progress = progress[t.id])
            }
        }
    }
}
