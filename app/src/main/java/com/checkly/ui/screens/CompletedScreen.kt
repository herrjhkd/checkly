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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.CheckCircle
import com.checkly.ui.theme.Muted
import com.checkly.util.Dates

@Composable
fun CompletedScreen(vm: AppViewModel, onBack: () -> Unit, onOpenTask: (Task) -> Unit) {
    val all by vm.allTasks.collectAsStateWithLifecycle()
    val lists by vm.lists.collectAsStateWithLifecycle()
    val listMap = lists.associateBy { it.id }
    val done = all.filter { it.completed }.sortedByDescending { it.completedAt ?: 0L }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            Text("已完成", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (done.isNotEmpty()) {
                TextButton(onClick = { vm.deleteCompleted() }) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (done.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("还没有完成的任务", color = Muted)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(done, key = { it.id }) { t ->
                    Surface(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CheckCircle(
                                done = true,
                                color = listMap[t.listId]?.let { androidx.compose.ui.graphics.Color(it.color) }
                                    ?: MaterialTheme.colorScheme.primary,
                                onToggle = { vm.toggleTask(t) }
                            )
                            Spacer(Modifier.padding(horizontal = 5.dp))
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(
                                    t.title,
                                    textDecoration = TextDecoration.LineThrough,
                                    color = Muted,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    "完成于 " + Dates.fmtDate(t.completedAt) + " " + Dates.fmtTime(t.completedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Muted
                                )
                            }
                            IconButton(onClick = { vm.deleteTask(t) }) {
                                Icon(Icons.Default.Delete, contentDescription = "删除", tint = Muted)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }
}
