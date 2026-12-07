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
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.factory(application))
            val mode by vm.darkMode.collectAsStateWithLifecycle()
            val dark = when (mode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            ChecklyTheme(darkTheme = dark) {
                ChecklyNav(vm)
            }
        }
    }
}
