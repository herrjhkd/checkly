package com.checkly.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.checkly.data.Task
import com.checkly.ui.components.TaskEditor
import com.checkly.ui.screens.CalendarScreen
import com.checkly.ui.screens.CompletedScreen
import com.checkly.ui.screens.HabitsScreen
import com.checkly.ui.screens.ListDetailScreen
import com.checkly.ui.screens.ListsScreen
import com.checkly.ui.screens.NoteScreen
import com.checkly.ui.screens.PomodoroScreen
import com.checkly.ui.screens.ProfileScreen
import com.checkly.ui.screens.SearchScreen
import com.checkly.ui.screens.SmartListScreen
import com.checkly.ui.screens.StatsScreen
import com.checkly.ui.screens.TemplatesScreen
import com.checkly.ui.screens.TodayScreen

@Composable
fun ChecklyNav(vm: AppViewModel, initialQuick: String? = null) {
    val nav = rememberNavController()
    val lists by vm.lists.collectAsStateWithLifecycle()
    var editorOpen by remember { mutableStateOf(false) }
    var editorTask by remember { mutableStateOf<Task?>(null) }
    var editorListId by remember { mutableStateOf(0L) }

    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "today"

    fun openTask(t: Task) { editorTask = t; editorListId = t.listId; editorOpen = true }
    fun newTask(listId: Long) { editorTask = null; editorListId = listId; editorOpen = true }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                val items = listOf(
                    Triple("today", "今天", Icons.Default.WbSunny),
                    Triple("lists", "清单", Icons.Default.FormatListBulleted),
                    Triple("calendar", "日历", Icons.Default.CalendarMonth),
                    Triple("habits", "习惯", Icons.Default.LocalFireDepartment),
                    Triple("profile", "我的", Icons.Default.Person)
                )
                items.forEach { (r, label, icon) ->
                    NavigationBarItem(
                        selected = route == r,
                        onClick = {
                            if (route != r) nav.navigate(r) {
                                popUpTo("today") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "today", modifier = Modifier.padding(pad)) {
            composable("today") {
                TodayScreen(
                    vm = vm,
                    onOpenTask = { openTask(it) },
                    onNew = { newTask(it) },
                    onPomodoro = { nav.navigate("pomodoro") },
                    onSearch = { nav.navigate("search") },
                    onNote = { nav.navigate("note") },
                    initialQuick = initialQuick
                )
            }
            composable("lists") {
                ListsScreen(
                    vm = vm,
                    onOpenList = { nav.navigate("list/$it") },
                    onOpenSmart = { nav.navigate("smart/$it") }
                )
            }
            composable("list/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
                ListDetailScreen(
                    vm = vm,
                    listId = id,
                    onBack = { nav.popBackStack() },
                    onOpenTask = { openTask(it) },
                    onNew = { newTask(id) }
                )
            }
            composable("calendar") {
                CalendarScreen(vm = vm, onOpenTask = { openTask(it) })
            }
            composable("habits") { HabitsScreen(vm) }
            composable("profile") {
                ProfileScreen(
                    vm = vm,
                    onOpenCompleted = { nav.navigate("completed") },
                    onOpenStats = { nav.navigate("stats") },
                    onOpenTemplates = { nav.navigate("templates") }
                )
            }
            composable("completed") {
                CompletedScreen(vm, onBack = { nav.popBackStack() }, onOpenTask = { openTask(it) })
            }
            composable("stats") {
                StatsScreen(vm, onBack = { nav.popBackStack() })
            }
            composable("pomodoro") {
                PomodoroScreen(vm = vm, onBack = { nav.popBackStack() })
            }
            composable("note") {
                NoteScreen(vm = vm, onBack = { nav.popBackStack() }, onOpenTask = { openTask(it) })
            }
            composable("templates") {
                TemplatesScreen(vm = vm, onBack = { nav.popBackStack() })
            }
            composable("smart/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
                SmartListScreen(vm = vm, smartListId = id, onBack = { nav.popBackStack() }, onOpenTask = { openTask(it) })
            }
            composable("search") {
                SearchScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpenTask = { openTask(it) }
                )
            }
        }
    }

    if (editorOpen) {
        val fallback = lists.firstOrNull()?.id ?: 0L
        TaskEditor(
            vm = vm,
            task = editorTask,
            lists = lists,
            defaultListId = if (editorListId != 0L) editorListId else fallback,
            onDismiss = { editorOpen = false }
        )
    }
}
