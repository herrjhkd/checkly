package com.checkly.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.theme.Coral
import com.checkly.ui.theme.CoralSoft
import com.checkly.ui.theme.Muted
import com.checkly.alarm.PomodoroScheduler
import com.checkly.util.Dates
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun PomodoroScreen(vm: AppViewModel, onBack: () -> Unit) {
    val tasks by vm.activeTasks.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    var totalSeconds by remember { mutableStateOf(25 * 60) }
    var remaining by remember { mutableStateOf(totalSeconds) }
    var running by remember { mutableStateOf(false) }
    var selectedTask by remember { mutableStateOf<Task?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    val todayKey = Dates.dateKey(LocalDate.now())
    val ctx = LocalContext.current
    val pomoToday = sessions.count { it.completed && Dates.dateKey(it.startedAt) == todayKey }
    val prefs = remember { ctx.getSharedPreferences("pomodoro", android.content.Context.MODE_PRIVATE) }

    LaunchedEffect(Unit) {
        val savedTotal = prefs.getInt("total", totalSeconds)
        if (savedTotal > 0) totalSeconds = savedTotal
        val endAt = prefs.getLong("endAt", 0L)
        val paused = prefs.getBoolean("paused", false)
        val savedRemaining = prefs.getInt("remaining", totalSeconds)
        val now = System.currentTimeMillis()
        if (endAt > now && !paused) {
            remaining = ((endAt - now) / 1000L).toInt().coerceAtLeast(1)
            running = true
        } else if (paused && savedRemaining in 1 until totalSeconds) {
            remaining = savedRemaining
        }
    }

    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining -= 1
        }
        if (running && remaining <= 0) {
            running = false
            vm.savePomodoro(selectedTask?.id, totalSeconds / 60, true)
            PomodoroScheduler(ctx).cancel()
            prefs.edit().clear().apply()
            remaining = totalSeconds
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            Text("番茄专注", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { 1f - remaining.toFloat() / totalSeconds },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 14.dp,
                    color = Coral,
                    trackColor = CoralSoft
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "%02d:%02d".format(remaining / 60, remaining % 60),
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (running) "专注中…" else "准备开始",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.clickable { menuOpen = true }
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            selectedTask?.title ?: "关联一个任务（可选）",
                            color = if (selectedTask == null) Muted else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.ExpandMore, contentDescription = null, tint = Muted)
                    }
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("不关联任务") }, onClick = { selectedTask = null; menuOpen = false })
                    tasks.forEach { t ->
                        DropdownMenuItem(text = { Text(t.title) }, onClick = { selectedTask = t; menuOpen = false })
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Button(
                onClick = {
                    if (running) {
                        running = false
                        PomodoroScheduler(ctx).cancel()
                        prefs.edit()
                            .putBoolean("paused", true)
                            .putInt("remaining", remaining)
                            .putInt("total", totalSeconds)
                            .apply()
                    } else {
                        if (remaining <= 0) remaining = totalSeconds
                        val endAt = System.currentTimeMillis() + remaining * 1000L
                        prefs.edit()
                            .putLong("endAt", endAt)
                            .putBoolean("paused", false)
                            .putInt("total", totalSeconds)
                            .apply()
                        PomodoroScheduler(ctx).scheduleSeconds(remaining.toLong(), selectedTask?.id, totalSeconds / 60)
                        running = true
                    }
                },
                modifier = Modifier.height(52.dp).width(150.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Coral)
            ) {
                Text(if (running) "暂停" else "开始专注", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(14.dp))
            OutlinedButton(
                onClick = {
                    running = false
                    PomodoroScheduler(ctx).cancel()
                    prefs.edit().clear().apply()
                    remaining = totalSeconds
                },
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) { Text("重置") }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "今天已完成 $pomoToday 个番茄",
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = Muted,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
