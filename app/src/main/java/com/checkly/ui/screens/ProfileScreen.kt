package com.checkly.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.checkly.alarm.ReminderScheduler
import com.checkly.ui.AppViewModel
import com.checkly.ui.theme.Coral
import com.checkly.ui.theme.Leaf
import com.checkly.ui.theme.Muted
import com.checkly.ui.theme.PriorityHigh
import com.checkly.util.Dates
import java.time.LocalDate

@Composable
fun ProfileScreen(vm: AppViewModel, onOpenCompleted: () -> Unit, onOpenStats: () -> Unit, onOpenTemplates: () -> Unit) {
    val allTasks by vm.allTasks.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val todayKey = Dates.dateKey(LocalDate.now())
    val ctx = LocalContext.current
    val scheduler = remember { ReminderScheduler(ctx) }
    var notifOn by remember { mutableStateOf(scheduler.notificationsEnabled()) }
    var exactOn by remember { mutableStateOf(scheduler.canExact()) }
    val owner = LocalLifecycleOwner.current
    val dark by vm.darkMode.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val markdownLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val md = vm.exportMarkdown()
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(md.toByteArray()) }
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val json = vm.exportJson()
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }
        }
    }
    val markdownImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: return@launch
                vm.importMarkdown(text)
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: return@launch
                vm.importJson(text)
            }
        }
    }

    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                notifOn = scheduler.notificationsEnabled()
                exactOn = scheduler.canExact()
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }

    val doneToday = allTasks.count {
        it.completedAt != null && Dates.dateKey(it.completedAt!!) == todayKey
    }
    val pomoToday = sessions.filter { Dates.dateKey(it.startedAt) == todayKey && it.completed }.sumOf { it.minutes }
    val completedTotal = allTasks.count { it.completed }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            "我的",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 10.dp)
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("今日完成", "$doneToday", Modifier.weight(1f))
            StatCard("今日番茄", "${pomoToday}分", Modifier.weight(1f))
            StatCard("习惯", "${habits.size}", Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("外观", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "跟随系统", 1 to "浅色", 2 to "深色").forEach { (v, name) ->
                        FilterChip(selected = dark == v, onClick = { vm.setDarkMode(v) }, label = { Text(name) })
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(vertical = 4.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenCompleted() }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("已完成", modifier = Modifier.weight(1f))
                    Text("${completedTotal} 项", color = Muted)
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
                }
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenStats() }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("统计", modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
                }
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenTemplates() }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("任务模板", modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("提醒自检", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                SettingRow("通知权限", if (notifOn) "已开启" else "未开启", ok = notifOn)
                SettingRow("精确闹钟", if (exactOn) "已允许" else "未允许", ok = exactOn)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { scheduler.test(5000) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Coral)
                    ) { Text("5 秒后测试", color = MaterialTheme.colorScheme.surface) }
                    if (!notifOn) {
                        OutlinedButton(
                            onClick = { openNotificationSettings(ctx) },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("开通知") }
                    }
                    if (!exactOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OutlinedButton(
                            onClick = { openExactAlarmSettings(ctx) },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("开闹钟") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "提示：部分国产系统还需在「设置 → 应用 → 小勾 Checkly」里允许自启动、后台运行和通知。",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(vertical = 6.dp)) {
                SettingRow("累计完成", "$completedTotal 项", ok = null)
                SettingRow("任务总数", "${allTasks.size} 项", ok = null)
                TextButton(onClick = { vm.deleteCompleted() }, modifier = Modifier.padding(horizontal = 10.dp)) {
                    Text("清除已完成任务", color = MaterialTheme.colorScheme.error)
                }
                Row(Modifier.padding(horizontal = 10.dp)) {
                    TextButton(onClick = { exportLauncher.launch("checkly-backup.json") }) { Text("导出备份") }
                    TextButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) { Text("导入备份") }
                    TextButton(onClick = { markdownLauncher.launch("checkly-export.md") }) { Text("导出 Markdown") }
                    TextButton(onClick = { markdownImportLauncher.launch(arrayOf("text/markdown", "text/plain")) }) { Text("导入 Markdown") }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("小勾 Checkly · 本地存储，数据不出手机", style = MaterialTheme.typography.labelSmall, color = Muted)
        }
        Spacer(Modifier.height(90.dp))
    }
}

private fun openNotificationSettings(ctx: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { ctx.startActivity(intent) }
}

private fun openExactAlarmSettings(ctx: android.content.Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { ctx.startActivity(intent) }.onFailure {
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
        }
    }
}

@Composable
private fun SettingRow(label: String, value: String, ok: Boolean?) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = when (ok) {
                true -> Leaf
                false -> PriorityHigh
                null -> Muted
            },
            fontWeight = FontWeight.Medium
        )
    }
}
