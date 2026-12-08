package com.checkly.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkly.data.Task
import com.checkly.data.TaskList
import com.checkly.ui.theme.Leaf
import com.checkly.ui.theme.Line
import com.checkly.ui.theme.Muted
import com.checkly.ui.theme.PriorityHigh
import com.checkly.ui.theme.PriorityLow
import com.checkly.ui.theme.PriorityMid
import com.checkly.util.Dates

fun priorityColor(p: Int): Color = when (p) {
    3 -> PriorityHigh
    2 -> PriorityMid
    1 -> PriorityLow
    else -> Color.Transparent
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskRow(
    task: Task,
    list: TaskList?,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    progress: Pair<Int, Int>? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 38.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (task.priority > 0) priorityColor(task.priority) else Color.Transparent)
            )
            Spacer(Modifier.width(10.dp))
            val listColor = list?.let { Color(it.color) } ?: MaterialTheme.colorScheme.primary
            CheckCircle(done = task.completed, color = listColor, onToggle = onToggle)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (task.completed) Muted else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null
                )
                if (task.note.isNotBlank()) {
                    Text(
                        text = task.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.dueAt != null) {
                        val overdue = !task.completed && task.dueAt < System.currentTimeMillis() && task.dueAt < Dates.endOfDay(System.currentTimeMillis())
                        Text(
                            text = Dates.countdownLabel(task.dueAt) + " · " + Dates.fmtTime(task.dueAt),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = if (overdue) PriorityHigh else Muted
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    if (list != null) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(list.color)))
                        Spacer(Modifier.width(4.dp))
                        Text(list.name, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, color = Muted)
                    }
                    if (task.repeatRule != "NONE") {
                        Spacer(Modifier.width(8.dp))
                        Text("↻", color = Muted, fontSize = 11.sp)
                    }
                    if (task.status == 1) {
                        Spacer(Modifier.width(8.dp))
                        Text("进行中", color = PriorityMid, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                    if (progress != null && progress.second > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${progress.first}/${progress.second}",
                            color = if (progress.first == progress.second) Leaf else Muted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CheckCircle(done: Boolean, color: Color, onToggle: () -> Unit, size: Int = 24) {
    val bg = if (done) color else Color.Transparent
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.6.dp, if (done) color else Line, CircleShape)
            .clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        if (done) {
            Icon(Icons.Default.Check, contentDescription = "完成", tint = Color.White, modifier = Modifier.size((size - 6).dp))
        }
    }
}

@Composable
fun SectionHeader(text: String, count: Int? = null, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            Text("$count", style = MaterialTheme.typography.labelMedium, color = Muted)
        }
    }
}
