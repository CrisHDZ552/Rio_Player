package com.example.rio_player

import android.app.Application
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.GoogleDriveBackupManager
import com.example.rio_player.data.HeaderWeatherManager
import com.example.rio_player.data.NetworkUsageManager
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RioPlayerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BugReportManager.installCrashHandler(this)
        NetworkUsageManager.init(this)
        HeaderWeatherManager.init(this)
        GoogleDriveBackupManager.init(this)
        com.example.rio_player.data.TrustedTimeManager.syncAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { MobileAds.initialize(this@RioPlayerApplication) }
        }
    }
}
