package com.checkly.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.TaskRow
import com.checkly.ui.theme.Muted

@Composable
fun ListDetailScreen(
    vm: AppViewModel,
    listId: Long,
    onBack: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onNew: () -> Unit
) {
    val tasks by vm.activeTasks.collectAsStateWithLifecycle()
    val lists by vm.lists.collectAsStateWithLifecycle()
    val list = lists.firstOrNull { it.id == listId }
    val listTasks = tasks.filter { it.listId == listId }.sortedBy { it.sortOrder }
    val progress by vm.subtaskProgress.collectAsStateWithLifecycle()
    var menuTask by remember { mutableStateOf<Task?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp)) {
                    Box {
                        IconButton(onClick = onBack, modifier = Modifier.padding(start = 6.dp)) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                        }
                    }
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(12.dp).clip(CircleShape)
                                    .background(Color(list?.color ?: 0xFFFF6B6B.toInt()))
                            )
                            Spacer(Modifier.padding(horizontal = 5.dp))
                            Text(
                                list?.name ?: "清单",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("${listTasks.size} 项待完成", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (listTasks.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 60.dp), contentAlignment = Alignment.Center) {
                        Text("这个清单还是空的", color = Muted)
                    }
                }
            }
            items(listTasks, key = { it.id }) { t ->
                Box {
                    TaskRow(
                        t, list,
                        onClick = { onOpenTask(t) },
                        onToggle = { vm.toggleTask(t) },
                        onLongClick = { menuTask = t },
                        progress = progress[t.id]
                    )
                    DropdownMenu(
                        expanded = menuTask?.id == t.id,
                        onDismissRequest = { menuTask = null }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (t.status == 1) "标记为待办" else "标记为进行中") },
                            onClick = { vm.setTaskStatus(t, if (t.status == 1) 0 else 1); menuTask = null }
                        )
                        DropdownMenuItem(text = { Text("复制任务") }, onClick = { vm.duplicateTask(t); menuTask = null })
                        DropdownMenuItem(text = { Text("上移") }, onClick = { vm.moveTask(t, true); menuTask = null })
                        DropdownMenuItem(text = { Text("下移") }, onClick = { vm.moveTask(t, false); menuTask = null })
                    }
                }
            }
            item { Spacer(Modifier.height(90.dp)) }
        }
        FloatingActionButton(
            onClick = onNew,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) { Icon(Icons.Default.Add, contentDescription = "新建任务") }
    }
}
