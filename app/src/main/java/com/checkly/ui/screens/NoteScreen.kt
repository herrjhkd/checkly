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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkly.data.Task
import com.checkly.ui.AppViewModel
import com.checkly.ui.components.CheckCircle
import com.checkly.ui.theme.Muted
import com.checkly.util.Dates
import com.checkly.util.Outline
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun NoteScreen(vm: AppViewModel, onBack: () -> Unit, onOpenTask: (Task) -> Unit) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var textValue by remember { mutableStateOf(TextFieldValue("")) }
    val text = textValue.text
    var loaded by remember { mutableStateOf(false) }
    val all by vm.allTasks.collectAsStateWithLifecycle()
    val dayTasks = all.filter { it.dueAt != null && Dates.localDate(it.dueAt!!) == date }

    LaunchedEffect(date) {
        loaded = false
        textValue = TextFieldValue(vm.loadNote(date.toString())?.content ?: "")
        loaded = true
    }

    LaunchedEffect(text) {
        if (!loaded) return@LaunchedEffect
        delay(600)
        vm.saveNote(date.toString(), text)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "返回") }
            IconButton(onClick = { date = date.minusDays(1) }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "前一天")
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${date.monthValue}月${date.dayOfMonth}日",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (date == LocalDate.now()) {
                    Text("今天", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            IconButton(onClick = { date = date.plusDays(1) }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "后一天")
            }
            TextButton(onClick = { date = LocalDate.now() }) { Text("今天") }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextButton(onClick = {
                val (value, cursor) = Outline.addBlock(textValue.text, textValue.selection.start)
                textValue = TextFieldValue(value, androidx.compose.ui.text.TextRange(cursor))
            }) { Text("+ 块") }
            TextButton(onClick = {
                val (value, cursor) = Outline.adjustCurrentLine(textValue.text, textValue.selection.start, true)
                textValue = TextFieldValue(value, androidx.compose.ui.text.TextRange(cursor))
            }) { Text("增加缩进") }
            TextButton(onClick = {
                val (value, cursor) = Outline.adjustCurrentLine(textValue.text, textValue.selection.start, false)
                textValue = TextFieldValue(value, androidx.compose.ui.text.TextRange(cursor))
            }) { Text("减少缩进") }
        }

        Surface(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Box(Modifier.padding(16.dp)) {
                if (text.isBlank()) {
                    Text("记录今天…", color = Muted)
                }
                BasicTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    modifier = Modifier.fillMaxSize(),
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary)
                )
            }
        }

        if (dayTasks.isNotEmpty()) {
            Text(
                "当天任务 · ${dayTasks.size}",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
            )
            LazyColumn(Modifier.weight(0.6f)) {
                items(dayTasks, key = { it.id }) { t ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { onOpenTask(t) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CheckCircle(done = t.completed, color = MaterialTheme.colorScheme.primary, onToggle = { vm.toggleTask(t) }, size = 20)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            t.title,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            color = if (t.completed) Muted else MaterialTheme.colorScheme.onSurface
                        )
                        if (t.dueAt != null) {
                            Text(Dates.fmtTime(t.dueAt), fontSize = 11.sp, color = Muted)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}
