package com.checkly.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.TaskRow
import com.checkly.ui.theme.Muted
import com.checkly.util.Dates
import com.checkly.util.SmartQuery
import java.time.LocalDate

@Composable
fun SmartListScreen(
    vm: AppViewModel,
    smartListId: Long,
    onBack: () -> Unit,
    onOpenTask: (Task) -> Unit
) {
    val smartLists by vm.smartLists.collectAsState()
    val all by vm.allTasks.collectAsState()
    val links by vm.tagLinks.collectAsState()
    val lists by vm.lists.collectAsState()
    val subtasks by vm.allSubtasks.collectAsState()
    val smart = smartLists.firstOrNull { it.id == smartListId }
    val progress = remember(subtasks) { subtasks.groupBy { it.taskId }.mapValues { (_, v) -> v.count { it.done } to v.size } }
    val listMap = lists.associateBy { it.id }
    val taskTags = links.groupBy({ it.taskId }, { it.tagId })
    val today = LocalDate.now()

    if (smart == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("智能清单不存在", color = Muted)
        }
        return
    }

    val q = SmartQuery.parse(smart.query)
    val results = all.filter { t ->
        (q.includeCompleted || !t.completed) &&
            (q.listIds.isEmpty() || t.listId in q.listIds) &&
            (q.tagIds.isEmpty() || taskTags[t.id]?.any { it in q.tagIds } == true) &&
            t.priority >= q.priorityMin &&
            when (q.dueRange) {
                "TODAY" -> t.dueAt != null && Dates.localDate(t.dueAt!!) == today
                "WEEK" -> t.dueAt != null && Dates.localDate(t.dueAt!!) in today..today.plusDays(6)
                "OVERDUE" -> t.dueAt != null && t.dueAt < System.currentTimeMillis() && !t.completed
                else -> true
            }
    }.sortedWith(compareBy({ it.completed }, { it.dueAt ?: Long.MAX_VALUE }, { -it.priority }))

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            Column(Modifier.weight(1f)) {
                Text(smart.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(SmartQuery.summary(q), style = MaterialTheme.typography.labelSmall, color = Muted)
            }
            IconButton(onClick = { vm.deleteSmartList(smart); onBack() }) {
                Icon(Icons.Default.Delete, contentDescription = "删除", tint = Muted)
            }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            if (results.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        Text("没有符合条件的事", color = Muted)
                    }
                }
            }
            items(results, key = { it.id }) { t ->
                TaskRow(t, listMap[t.listId], onClick = { onOpenTask(t) }, onToggle = { vm.toggleTask(t) }, progress = progress[t.id])
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}
