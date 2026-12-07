package com.checkly.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkly.data.TaskList
import com.checkly.ui.AppViewModel
import com.checkly.ui.theme.Coral
import com.checkly.ui.theme.Grape
import com.checkly.ui.theme.Leaf
import com.checkly.ui.theme.Mint
import com.checkly.ui.theme.Muted
import com.checkly.ui.theme.Sky
import com.checkly.ui.theme.Sun
import com.checkly.util.SmartQuery

val pickerColors = listOf(Coral, Mint, Sun, Sky, Grape, Leaf)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListsScreen(vm: AppViewModel, onOpenList: (Long) -> Unit, onOpenSmart: (Long) -> Unit) {
    val lists by vm.lists.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val smartLists by vm.smartLists.collectAsStateWithLifecycle()
    val tasks by vm.activeTasks.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var showAddFolder by remember { mutableStateOf(false) }
    var menuList by remember { mutableStateOf<TaskList?>(null) }
    var showAddSmart by remember { mutableStateOf(false) }

    fun countOf(listId: Long) = tasks.count { it.listId == listId }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 18.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("我的清单", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { showAddSmart = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = "新建智能清单", tint = Muted)
                    }
                    IconButton(onClick = { showAddFolder = true }) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "新建文件夹", tint = Muted)
                    }
                }
            }
            if (smartLists.isNotEmpty()) {
                item {
                    Text(
                        "智能清单",
                        style = MaterialTheme.typography.labelMedium,
                        color = Muted,
                        modifier = Modifier.padding(start = 20.dp, top = 6.dp, bottom = 2.dp)
                    )
                }
                items(smartLists, key = { "s${it.id}" }) { sl ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp)
                            .clickable { onOpenSmart(sl.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(sl.name, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
                        }
                    }
                }
            }
            if (lists.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        Text("还没有清单", color = Muted)
                    }
                }
            }
            val ungrouped = lists.filter { it.folderId == 0L }
            items(ungrouped, key = { "l${it.id}" }) { l ->
                ListRow(l, countOf(l.id), folders, onOpen = { onOpenList(l.id) }, onLong = { menuList = l }, onMove = { fid -> vm.moveListToFolder(l.id, fid); menuList = null })
            }
            folders.forEach { f ->
                item(key = "f${f.id}") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(f.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { vm.deleteFolder(f) }) { Text("删除", color = Muted, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                val inFolder = lists.filter { it.folderId == f.id }
                if (inFolder.isEmpty()) {
                    item(key = "e${f.id}") {
                        Text("空文件夹", color = Muted, style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 42.dp, bottom = 4.dp))
                    }
                }
                items(inFolder, key = { "l${it.id}" }) { l ->
                    ListRow(l, countOf(l.id), folders, onOpen = { onOpenList(l.id) }, onLong = { menuList = l }, onMove = { fid -> vm.moveListToFolder(l.id, fid); menuList = null })
                }
            }
            item { Spacer(Modifier.height(90.dp)) }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) { Icon(Icons.Default.Add, contentDescription = "新建清单") }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var color by remember { mutableStateOf(Coral) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("新建清单") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        placeholder = { Text("清单名称") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pickerColors.forEach { c ->
                            Box(
                                Modifier.size(28.dp).clip(CircleShape).background(c)
                                    .clickable { color = c },
                                contentAlignment = Alignment.Center
                            ) {
                                if (color == c) Text("✓", color = Color.White)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        vm.addList(name.trim(), color.toArgb())
                        showAdd = false
                    }
                }) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("取消") } }
        )
    }

    if (showAddFolder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFolder = false },
            title = { Text("新建文件夹") },
            text = {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    placeholder = { Text("文件夹名称") },
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) { vm.addFolder(name.trim()); showAddFolder = false }
                }) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showAddFolder = false }) { Text("取消") } }
        )
    }

    if (showAddSmart) {
        SmartListDialog(vm, lists) { showAddSmart = false }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListRow(
    list: TaskList,
    count: Int,
    folders: List<com.checkly.data.Folder>,
    onOpen: () -> Unit,
    onLong: () -> Unit,
    onMove: (Long) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                .combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                        .background(Color(list.color).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(14.dp).clip(CircleShape).background(Color(list.color)))
                }
                Spacer(Modifier.width(14.dp))
                Text(list.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text("$count", color = Muted)
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            Text("移动到", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Muted, style = MaterialTheme.typography.labelSmall)
            DropdownMenuItem(text = { Text("未分组") }, onClick = { onMove(0L); menu = false })
            folders.forEach { f ->
                DropdownMenuItem(text = { Text(f.name) }, onClick = { onMove(f.id); menu = false })
            }
        }
    }



}

@Composable
private fun SmartListDialog(vm: AppViewModel, lists: List<TaskList>, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var selectedLists by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var priorityMin by remember { mutableStateOf(0) }
    var dueRange by remember { mutableStateOf("ALL") }
    var includeDone by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建智能清单") },
        text = {
            Column {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    placeholder = { Text("名称，如：本周重点") },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text("清单（不选=全部）", style = MaterialTheme.typography.labelSmall, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    lists.forEach { l ->
                        FilterChip(
                            selected = l.id in selectedLists,
                            onClick = {
                                selectedLists = if (l.id in selectedLists) selectedLists - l.id else selectedLists + l.id
                            },
                            label = { Text(l.name) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("优先级", style = MaterialTheme.typography.labelSmall, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "不限", 2 to "中以上", 3 to "仅高").forEach { (v, n) ->
                        FilterChip(selected = priorityMin == v, onClick = { priorityMin = v }, label = { Text(n) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("时间", style = MaterialTheme.typography.labelSmall, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL" to "全部", "TODAY" to "今天", "WEEK" to "本周", "OVERDUE" to "已逾期").forEach { (v, n) ->
                        FilterChip(selected = dueRange == v, onClick = { dueRange = v }, label = { Text(n) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Text("包含已完成", modifier = Modifier.weight(1f))
                    Switch(checked = includeDone, onCheckedChange = { includeDone = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    vm.addSmartList(
                        name.trim(),
                        SmartQuery.Query(
                            listIds = selectedLists.toList(),
                            priorityMin = priorityMin,
                            dueRange = dueRange,
                            includeCompleted = includeDone
                        )
                    )
                    onDismiss()
                }
            }) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
