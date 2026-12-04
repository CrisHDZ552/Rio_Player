package com.example.rio_player

import android.app.Application
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.GoogleDriveBackupManager
import com.example.rio_player.data.HeaderWeatherManager
import com.example.rio_player.data.NetworkUsageManager

class RioPlayerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BugReportManager.installCrashHandler(this)
        NetworkUsageManager.init(this)
        HeaderWeatherManager.init(this)
        GoogleDriveBackupManager.init(this)
    }
}
