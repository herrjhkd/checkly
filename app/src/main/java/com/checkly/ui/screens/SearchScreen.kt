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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.TaskRow
import com.checkly.ui.theme.Muted

@Composable
fun SearchScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenTask: (Task) -> Unit
) {
    val tasks by vm.allTasks.collectAsState()
    val lists by vm.lists.collectAsState()
    val tags by vm.tags.collectAsState()
    val links by vm.tagLinks.collectAsState()
    var query by remember { mutableStateOf("") }
    var tagFilter by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val listMap = lists.associateBy { it.id }
    val taskTags = links.groupBy({ it.taskId }, { it.tagId })
    val subtasks by vm.allSubtasks.collectAsState()
    val progress = remember(subtasks) { subtasks.groupBy { it.taskId }.mapValues { (_, v) -> v.count { it.done } to v.size } }

    val results = tasks.filter {
        val text = query.isBlank() || it.title.contains(query, true) || it.note.contains(query, true)
        val tagOk = tagFilter.isEmpty() || (taskTags[it.id]?.any { id -> id in tagFilter } == true)
        text && tagOk
    }.sortedBy { it.completed }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 14.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("搜索任务、备注") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        if (tags.isNotEmpty()) {
            LazyRow(
                Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tags) { tag ->
                    FilterChip(
                        selected = tag.id in tagFilter,
                        onClick = {
                            tagFilter = if (tag.id in tagFilter) tagFilter - tag.id else tagFilter + tag.id
                        },
                        label = { Text(tag.name) }
                    )
                }
            }
        }

        Text(
            "找到 ${results.size} 项",
            style = MaterialTheme.typography.labelMedium,
            color = Muted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )

        LazyColumn(Modifier.fillMaxSize()) {
            if (results.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        Text("没有匹配的任务", color = Muted)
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
