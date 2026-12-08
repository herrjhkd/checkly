package com.checkly.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.CheckCircle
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
    onSearch: () -> Unit,
    onNote: () -> Unit,
    initialQuick: String? = null
) {
    val tasks by vm.activeTasks.collectAsStateWithLifecycle()
    val lists by vm.lists.collectAsStateWithLifecycle()
    val progress by vm.subtaskProgress.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val ctx = LocalContext.current
    var quick by remember(initialQuick) { mutableStateOf(initialQuick.orEmpty()) }
    var menuTask by remember { mutableStateOf<Task?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!text.isNullOrBlank()) quick = text
    }

    val pinned = tasks.filter { it.pinned }.take(3)
    val pinnedCount = tasks.count { it.pinned }
    val todayStart = Dates.todayStart()
    val todayEnd = Dates.endOfDay(todayStart)

    val overdue = tasks.filter { it.dueAt != null && it.dueAt < todayStart && !it.pinned }.sortedBy { it.dueAt }
    val todayList = tasks.filter { it.dueAt != null && it.dueAt in todayStart..todayEnd && !it.pinned }.sortedBy { it.dueAt }
    val noDate = tasks.filter { it.dueAt == null && !it.pinned }
    val listMap = lists.associateBy { it.id }

    fun submitQuick() {
        val text = quick.trim()
        if (text.isBlank()) return
        val listId = lists.firstOrNull()?.id ?: return
        val p = Natural.parse(text)
        vm.addTask(p.title.ifBlank { text }, listId, dueAt = p.dueAt)
        quick = ""
        keyboard?.hide()
    }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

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
                        Text(weekdayCn(now), style = MaterialTheme.typography.bodyMedium, color = Muted)
                    }
                    IconButton(onClick = onNote) {
                        Icon(Icons.Default.EditNote, contentDescription = "每日笔记", tint = Muted)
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

            item {
                Surface(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("重点事项", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text("${pinned.size}/3", style = MaterialTheme.typography.labelSmall, color = Muted)
                            Spacer(Modifier.weight(1f))
                            if (pinned.isNotEmpty()) {
                                TextButton(onClick = { pinned.forEach { vm.togglePinned(it) } }) {
                                    Text("清空", color = Muted, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        for (i in 0 until 3) {
                            val t = pinned.getOrNull(i)
                            if (t == null) {
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable { showPicker = true }
                                        .padding(vertical = 9.dp)
                                ) {
                                    Text("+ 添加重点", color = Muted, fontSize = 13.sp)
                                }
                            } else {
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable { onOpenTask(t) }
                                        .padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CheckCircle(done = false, color = Coral, onToggle = { vm.toggleTask(t) }, size = 22)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        t.title,
                                        modifier = Modifier.weight(1f),
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (t.dueAt != null) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            Dates.relativeLabel(t.dueAt) + " " + Dates.fmtTime(t.dueAt),
                                            fontSize = 11.sp,
                                            color = Muted
                                        )
                                    }
                                    IconButton(onClick = { vm.togglePinned(t) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "取消重点", tint = Muted, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (overdue.isNotEmpty()) {
                item { SectionHeader("已逾期", overdue.size) }
                items(overdue, key = { it.id }) { t ->
                    TaskBox(t, listMap, progress, menuTask, { menuTask = it }, { menuTask = null }, { onOpenTask(t) }, { vm.toggleTask(t) }, pinnedCount, { vm.togglePinned(it) }, { st -> vm.setTaskStatus(t, st) }, { vm.duplicateTask(t) }, ::toast)
                }
            }
            item { SectionHeader("今天", todayList.size) }
            if (todayList.isEmpty() && overdue.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 26.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("今天还没有任务", style = MaterialTheme.typography.titleMedium, color = Muted)
                            Text("在下方输入框直接添加", style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                    }
                }
            }
            items(todayList, key = { it.id }) { t ->
                TaskBox(t, listMap, progress, menuTask, { menuTask = it }, { menuTask = null }, { onOpenTask(t) }, { vm.toggleTask(t) }, pinnedCount, { vm.togglePinned(it) }, { st -> vm.setTaskStatus(t, st) }, { vm.duplicateTask(t) }, ::toast)
            }
            if (noDate.isNotEmpty()) {
                item { SectionHeader("待安排", noDate.size) }
                items(noDate, key = { it.id }) { t ->
                    TaskBox(t, listMap, progress, menuTask, { menuTask = it }, { menuTask = null }, { onOpenTask(t) }, { vm.toggleTask(t) }, pinnedCount, { vm.togglePinned(it) }, { st -> vm.setTaskStatus(t, st) }, { vm.duplicateTask(t) }, ::toast)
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
                IconButton(onClick = {
                    runCatching {
                        voiceLauncher.launch(
                            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "说出要添加的任务")
                            }
                        )
                    }
                }) {
                    Icon(Icons.Default.Mic, contentDescription = "语音输入", tint = Muted)
                }
                IconButton(onClick = { submitQuick() }) {
                    Icon(Icons.Default.Send, contentDescription = "添加", tint = Coral)
                }
            }
        }
    }

    if (showPicker) {
        val candidates = tasks.filter { !it.pinned }
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("选择重点事项（最多 3 个）") },
            text = {
                if (candidates.isEmpty()) {
                    Text("没有可添加的任务", color = Muted)
                } else {
                    LazyColumn(Modifier.height(300.dp)) {
                        items(candidates, key = { it.id }) { t ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable {
                                        if (pinnedCount >= 3) {
                                            toast("重点事项最多 3 个，请先取消一个")
                                        } else {
                                            vm.togglePinned(t)
                                            showPicker = false
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (t.dueAt != null) {
                                    Text(Dates.relativeLabel(t.dueAt), fontSize = 11.sp, color = Muted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPicker = false }) { Text("关闭") } }
        )
    }
}

@Composable
private fun TaskBox(
    t: Task,
    listMap: Map<Long, com.checkly.data.TaskList>,
    progress: Map<Long, Pair<Int, Int>>,
    menuTask: Task?,
    onMenu: (Task) -> Unit,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    pinnedCount: Int,
    onPin: (Task) -> Unit,
    onStatus: (Int) -> Unit,
    onDuplicate: () -> Unit,
    toast: (String) -> Unit
) {
    Box {
        TaskRow(
            t, listMap[t.listId],
            onClick = onOpen,
            onToggle = onToggle,
            onLongClick = { onMenu(t) },
            progress = progress[t.id]
        )
        DropdownMenu(expanded = menuTask?.id == t.id, onDismissRequest = onDismiss) {
            DropdownMenuItem(
                text = { Text(if (t.status == 1) "标记为待办" else "标记为进行中") },
                onClick = {
                    onStatus(if (t.status == 1) 0 else 1)
                    onDismiss()
                }
            )
            DropdownMenuItem(
                text = { Text(if (t.pinned) "取消重点" else "设为重点") },
                onClick = {
                    if (!t.pinned && pinnedCount >= 3) toast("重点事项最多 3 个，请先取消一个")
                    else onPin(t)
                }
            )
            DropdownMenuItem(text = { Text("复制任务") }, onClick = { onDuplicate(); onDismiss() })
            DropdownMenuItem(text = { Text("编辑") }, onClick = onOpen)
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
