package com.checkly.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkly.ui.AppViewModel
import com.checkly.ui.theme.Muted
import org.json.JSONArray

@Composable
fun TemplatesScreen(vm: AppViewModel, onBack: () -> Unit) {
    val templates by vm.templates.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val ctx = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            Text("任务模板", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = "新建模板")
            }
        }

        if (templates.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("还没有模板，点右上角 + 新建", color = Muted)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(templates, key = { it.id }) { t ->
                    val count = runCatching { JSONArray(t.items).length() }.getOrDefault(0)
                    Surface(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(t.name, fontWeight = FontWeight.Medium)
                                Text("$count 个任务", style = MaterialTheme.typography.labelSmall, color = Muted)
                            }
                            TextButton(onClick = {
                                vm.applyTemplate(t)
                                Toast.makeText(ctx, "已生成 $count 个任务", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("使用", color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { vm.deleteTemplate(t) }) {
                                Icon(Icons.Default.Delete, contentDescription = "删除", tint = Muted)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("新建模板") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        placeholder = { Text("模板名称，如：每周复盘") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = text, onValueChange = { text = it },
                        placeholder = { Text("每行一个任务\n例如：\n总结本周\n整理收件箱\n规划下周") },
                        shape = RoundedCornerShape(12.dp),
                        minLines = 5
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val items = text.split('\n').map { it.trim() }.filter { it.isNotBlank() }
                    if (name.isNotBlank() && items.isNotEmpty()) {
                        vm.addTemplate(name.trim(), items)
                        showAdd = false
                    }
                }) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("取消") } }
        )
    }
}
