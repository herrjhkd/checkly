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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkly.data.Habit
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.CheckCircle
import com.checkly.ui.theme.Coral
import com.checkly.ui.theme.Muted
import com.checkly.util.Dates
import java.time.LocalDate

@Composable
fun HabitsScreen(vm: AppViewModel) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Habit?>(null) }
    val todayKey = Dates.dateKey(LocalDate.now())
    val today = LocalDate.now()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Text(
                    "习惯打卡",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp)
                )
            }
            if (habits.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 50.dp), contentAlignment = Alignment.Center) {
                        Text("还没有习惯，添加一个吧", color = Muted)
                    }
                }
            }
            items(habits, key = { it.id }) { h ->
                val mine = checkIns.filter { it.habitId == h.id }.map { it.date }.toSet()
                var streak = 0
                var d = today
                while (mine.contains(d.toString())) { streak++; d = d.minusDays(1) }

                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(11.dp))
                                    .background(Color(h.color).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) { Text("🔥") }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f).clickable { editing = h }) {
                                Text(h.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text("连续 $streak 天 · 点名字编辑", style = MaterialTheme.typography.labelSmall, color = Muted)
                            }
                            CheckCircle(
                                done = mine.contains(todayKey),
                                color = Color(h.color),
                                onToggle = { vm.toggleCheckIn(h.id, todayKey) },
                                size = 30
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (i in 6 downTo 0) {
                                val day = today.minusDays(i.toLong())
                                val checked = mine.contains(day.toString())
                                Box(
                                    Modifier.size(20.dp).clip(RoundedCornerShape(6.dp))
                                        .background(if (checked) Color(h.color) else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { vm.toggleCheckIn(h.id, day.toString()) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("近 30 天", style = MaterialTheme.typography.labelSmall, color = Muted)
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (i in 29 downTo 0) {
                                val day = today.minusDays(i.toLong())
                                val checked = mine.contains(day.toString())
                                Box(
                                    Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (checked) Color(h.color)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(90.dp)) }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) { Icon(Icons.Default.Add, contentDescription = "新建习惯") }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var color by remember { mutableStateOf(Coral) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("新建习惯") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        placeholder = { Text("比如：喝水、阅读、运动") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pickerColors.forEach { c ->
                            Box(
                                Modifier.size(28.dp).clip(CircleShape).background(c)
                                    .clickable { color = c }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) { vm.addHabit(name.trim(), color.toArgb()); showAdd = false }
                }) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("取消") } }
        )
    }

    editing?.let { h ->
        var name by remember(h.id) { mutableStateOf(h.name) }
        var color by remember(h.id) { mutableStateOf(Color(h.color)) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("编辑习惯") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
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
                        vm.updateHabit(h.copy(name = name.trim(), color = color.toArgb()))
                        editing = null
                    }
                }) { Text("保存") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { vm.deleteHabit(h); editing = null }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { editing = null }) { Text("取消") }
                }
            }
        )
    }
}
