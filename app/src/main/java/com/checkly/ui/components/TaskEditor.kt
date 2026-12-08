package com.checkly.ui.components

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkly.data.Task
import com.checkly.data.TaskList
import com.checkly.ui.AppViewModel
import com.checkly.ui.theme.Coral
import com.checkly.ui.theme.Ink
import com.checkly.ui.theme.Line
import com.checkly.ui.theme.Muted
import com.checkly.util.Dates
import com.checkly.util.Natural
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.launch

private val repeatOptions = listOf(
    "NONE" to "不重复", "DAILY" to "每天", "WEEKDAYS" to "工作日",
    "WEEKLY" to "每周", "MONTHLY" to "每月", "YEARLY" to "每年"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditor(
    vm: AppViewModel,
    task: Task?,
    lists: List<TaskList>,
    defaultListId: Long,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(task?.title ?: "") }
    var note by remember { mutableStateOf(task?.note ?: "") }
    var listId by remember { mutableStateOf(task?.listId ?: defaultListId) }
    var priority by remember { mutableStateOf(task?.priority ?: 0) }
    var dueAt by remember { mutableStateOf(task?.dueAt) }
    var remind by remember { mutableStateOf(task?.remindAt != null) }
    var remindOffset by remember {
        val base = if (task?.dueAt != null && task.remindAt != null)
            ((task.dueAt - task.remindAt) / 60_000L).toInt() else 0
        mutableStateOf(base.coerceIn(0, 1440))
    }
    var repeat by remember { mutableStateOf(task?.repeatRule ?: "NONE") }
    var onlyThisOccurrence by remember(task?.id) { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }
    var newSub by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allTags by vm.tags.collectAsStateWithLifecycle()
    var selectedTagIds by remember(task?.id) { mutableStateOf<Set<Long>>(emptySet()) }
    var newTag by remember { mutableStateOf("") }
    var backlinks by remember(task?.id) { mutableStateOf<List<String>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(task?.id) {
        selectedTagIds = if (task != null) vm.loadTags(task.id).map { it.id }.toSet() else emptySet()
        backlinks = if (task != null) vm.backlinksForTask(task.id) else emptyList()
    }

    val subtasks = if (task != null) vm.subtasksOf(task.id).collectAsStateWithLifecycle(initialValue = emptyList()).value else emptyList()
    val parsed = remember(title) { if (title.isBlank()) null else Natural.parse(title) }

    fun setDate(ms: Long) {
        val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
        val old = dueAt
        val oldTime = if (old != null)
            Instant.ofEpochMilli(old).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
        else java.time.LocalTime.of(9, 0)
        dueAt = Dates.toEpoch(d, oldTime.hour, oldTime.minute)
        remind = true
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (task == null) "新建任务" else "编辑任务",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (task != null) {
                    IconButton(onClick = { vm.deleteTask(task); onDismiss() }) {
                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = Coral)
                    }
                }
                TextButton(onClick = {
                    if (title.isBlank()) return@TextButton
                    val finalDue = dueAt ?: parsed?.dueAt
                    val r = if (remind && finalDue != null) finalDue - remindOffset * 60_000L else null
                    if (task == null) {
                        vm.addTask(title.trim(), listId, note.trim(), finalDue, r, priority, repeat, selectedTagIds.toList())
                    } else {
                        vm.updateTask(
                            task.copy(
                                title = title.trim(), note = note.trim(), listId = listId,
                                dueAt = finalDue, remindAt = r, priority = priority, repeatRule = repeat,
                                seriesDueAt = if (onlyThisOccurrence && task.repeatRule != "NONE") task.dueAt else null
                            ),
                            selectedTagIds.toList()
                        )
                    }
                    onDismiss()
                }) { Text("保存", fontWeight = FontWeight.Bold) }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("要做什么？如：明天下午3点开会") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = RoundedCornerShape(14.dp)
            )
            if (parsed?.dueAt != null && dueAt == null) {
                Text(
                    "识别到：${parsed.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Coral,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("备注（可选）") },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                shape = RoundedCornerShape(14.dp),
                minLines = 2
            )

            Label("清单")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lists) { l ->
                    FilterChip(
                        selected = listId == l.id,
                        onClick = { listId = l.id },
                        label = { Text(l.name) },
                        leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(l.color))) }
                    )
                }
            }

            Label("优先级")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "无", 1 to "低", 2 to "中", 3 to "高").forEach { (p, name) ->
                    FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(name) })
                }
            }

            Label("截止与提醒")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (dueAt != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { showDate = true }
                ) {
                    Text(
                        if (dueAt == null) "选择日期" else Dates.fmtDate(dueAt),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (dueAt != null) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable {
                            val ldt = Instant.ofEpochMilli(dueAt!!).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
                            TimePickerDialog(ctx, { _, h, m ->
                                dueAt = Dates.toEpoch(Dates.localDate(dueAt!!), h, m)
                            }, ldt.hour, ldt.minute, true).show()
                        }
                    ) {
                        Text(Dates.fmtTime(dueAt), modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = { dueAt = null; remind = false }) {
                        Icon(Icons.Default.Close, contentDescription = "清除日期", tint = Muted)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "提醒",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    modifier = Modifier.clickable {
                        val willOn = !remind
                        if (willOn && dueAt == null) {
                            dueAt = Dates.toEpoch(java.time.LocalDate.now().plusDays(1), 9, 0)
                        }
                        remind = willOn
                    }
                )
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = remind,
                    enabled = true,
                    onCheckedChange = { on ->
                        remind = on
                        if (on && dueAt == null) {
                            dueAt = Dates.toEpoch(java.time.LocalDate.now().plusDays(1), 9, 0)
                        }
                    }
                )
            }

            if (remind && dueAt != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "准时", 5 to "提前5分", 10 to "提前10分", 30 to "提前30分", 60 to "提前1小时").forEach { (m, n) ->
                        FilterChip(
                            selected = remindOffset == m,
                            onClick = { remindOffset = m },
                            label = { Text(n) }
                        )
                    }
                }
            }

            if (task != null && task.repeatRule != "NONE") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = onlyThisOccurrence, onCheckedChange = { onlyThisOccurrence = it })
                    Text("仅修改这一次", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Label("重复")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(repeatOptions) { (k, v) ->
                    FilterChip(selected = repeat == k, onClick = { repeat = k }, label = { Text(v) })
                }
            }

            Label("标签")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allTags) { tag ->
                    FilterChip(
                        selected = tag.id in selectedTagIds,
                        onClick = {
                            selectedTagIds = if (tag.id in selectedTagIds) selectedTagIds - tag.id else selectedTagIds + tag.id
                        },
                        label = { Text(tag.name) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newTag, onValueChange = { newTag = it },
                    placeholder = { Text("新标签") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = {
                    val n = newTag.trim()
                    if (n.isNotEmpty()) {
                        scope.launch {
                            val id = vm.addTagSuspend(n)
                            selectedTagIds = selectedTagIds + id
                            newTag = ""
                        }
                    }
                }) { Icon(Icons.Default.Add, contentDescription = "新建标签", tint = Coral) }
            }

            if (task != null && backlinks.isNotEmpty()) {
                Label("反链")
                backlinks.forEach { source ->
                    Text("↳ $source", style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(vertical = 2.dp))
                }
            }

            if (task != null) {
                Label("子任务")
                subtasks.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        CheckCircle(done = s.done, color = MaterialTheme.colorScheme.primary, onToggle = { vm.toggleSubTask(s) }, size = 22)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            s.title,
                            modifier = Modifier.weight(1f),
                            color = if (s.done) Muted else MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp
                        )
                        IconButton(onClick = { vm.deleteSubTask(s) }) {
                            Icon(Icons.Default.Close, contentDescription = "删除子任务", tint = Muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newSub, onValueChange = { newSub = it },
                        placeholder = { Text("添加子任务") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = {
                        if (newSub.isNotBlank()) { vm.addSubTask(task.id, newSub.trim()); newSub = "" }
                    }) { Icon(Icons.Default.Add, contentDescription = "添加", tint = Coral) }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueAt ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { setDate(it) }
                    showDate = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("取消") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = Muted,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
}
