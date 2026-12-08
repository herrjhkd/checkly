package com.checkly

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.lifecycleScope
import com.checkly.alarm.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.checkly.alarm.ReminderReceiver
import com.checkly.ui.AppViewModel
import com.checkly.ui.ChecklyNav
import com.checkly.ui.theme.ChecklyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.postDelayed({
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
            }
        }, 600)
        ReminderReceiver.ensureChannel(this)
        lifecycleScope.launch(Dispatchers.IO) { ReminderScheduler(this@MainActivity).notifyMissed() }
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.factory(application))
            val mode by vm.darkMode.collectAsStateWithLifecycle()
            val dark = when (mode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            ChecklyTheme(darkTheme = dark) {
                val quick = intent?.data?.getQueryParameter("text") ?: intent?.getStringExtra("text")
                ChecklyNav(vm, initialQuick = quick)
            }
        }
    }
}
