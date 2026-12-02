package com.checkly.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.SectionHeader
import com.checkly.ui.components.TaskRow
import com.checkly.ui.theme.Coral
import com.checkly.ui.theme.Muted
import com.checkly.util.Dates
import com.checkly.util.Natural
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    vm: AppViewModel,
    onOpenTask: (Task) -> Unit,
    onNew: (Long) -> Unit,
    onPomodoro: () -> Unit,
    onSearch: () -> Unit
) {
    val tasks by vm.activeTasks.collectAsState()
    val lists by vm.lists.collectAsState()
    val subtasks by vm.allSubtasks.collectAsState()
    val progress = remember(subtasks) {
        subtasks.groupBy { it.taskId }.mapValues { (_, v) -> v.count { it.done } to v.size }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    var quick by remember { mutableStateOf("") }

    val todayStart = Dates.todayStart()
    val todayEnd = Dates.endOfDay(todayStart)

    val overdue = tasks.filter { it.dueAt != null && it.dueAt < todayStart }.sortedBy { it.dueAt }
    val todayList = tasks.filter { it.dueAt != null && it.dueAt in todayStart..todayEnd }.sortedBy { it.dueAt }
    val noDate = tasks.filter { it.dueAt == null }
    val listMap = lists.associateBy { it.id }

    fun submitQuick() {
        val text = quick.trim()
        if (text.isBlank()) return
        val listId = lists.firstOrNull()?.id ?: return
        val p = Natural.parse(text)
        vm.addTask(p.title.ifBlank { text }, listId, dueAt = p.dueAt, remindAt = p.dueAt)
        quick = ""
        keyboard?.hide()
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                val now = LocalDate.now()
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            now.format(DateTimeFormatter.ofPattern("M月d日")),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            weekdayCn(now),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
                    }
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Default.Search, contentDescription = "搜索", tint = Muted)
                    }
                    TextButton(onClick = onPomodoro) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(" 番茄", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (overdue.isNotEmpty()) {
                item { SectionHeader("已逾期", overdue.size) }
                items(overdue, key = { it.id }) { t ->
                    TaskRow(t, listMap[t.listId], onClick = { onOpenTask(t) }, onToggle = { vm.toggleTask(t) }, progress = progress[t.id])
                }
            }
            item { SectionHeader("今天", todayList.size) }
            if (todayList.isEmpty() && overdue.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 34.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("今天还没有任务", style = MaterialTheme.typography.titleMedium, color = Muted)
                            Text("在下方输入框直接添加", style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                    }
                }
            }
            items(todayList, key = { it.id }) { t ->
                TaskRow(t, listMap[t.listId], onClick = { onOpenTask(t) }, onToggle = { vm.toggleTask(t) }, progress = progress[t.id])
            }
            if (noDate.isNotEmpty()) {
                item { SectionHeader("待安排", noDate.size) }
                items(noDate, key = { it.id }) { t ->
                    TaskRow(t, listMap[t.listId], onClick = { onOpenTask(t) }, onToggle = { vm.toggleTask(t) }, progress = progress[t.id])
                }
            }
            item { Spacer(Modifier.height(150.dp)) }
        }

        FloatingActionButton(
            onClick = { onNew(lists.firstOrNull()?.id ?: 0L) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).padding(bottom = 72.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) {
            Icon(Icons.Default.Add, contentDescription = "新建任务")
        }

        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                OutlinedTextField(
                    value = quick,
                    onValueChange = { quick = it },
                    placeholder = { Text("快速添加，如：明天3点开会") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitQuick() })
                )
                IconButton(onClick = { submitQuick() }) {
                    Icon(Icons.Default.Send, contentDescription = "添加", tint = Coral)
                }
            }
        }
    }
}

fun weekdayCn(d: LocalDate): String = when (d.dayOfWeek.value) {
    1 -> "星期一"
    2 -> "星期二"
    3 -> "星期三"
    4 -> "星期四"
    5 -> "星期五"
    6 -> "星期六"
    else -> "星期日"
}
