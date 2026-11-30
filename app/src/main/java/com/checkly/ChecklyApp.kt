package com.checkly

import android.app.Application
import com.checkly.data.AppDatabase

class ChecklyApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }
}
