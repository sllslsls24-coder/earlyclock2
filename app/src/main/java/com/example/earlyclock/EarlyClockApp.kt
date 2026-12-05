package com.example.earlyclock

import android.app.Application

class EarlyClockApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContextHolder.context = applicationContext
    }
}
