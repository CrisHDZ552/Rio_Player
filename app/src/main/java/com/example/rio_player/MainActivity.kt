package com.example.rio_player

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.GoogleAutoBackupTrigger
import com.example.rio_player.data.GoogleDriveBackupManager
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.RioAchievementsManager
import com.example.rio_player.player.AppThemeIconManager
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.player.EqualizerPreset
import com.example.rio_player.player.EqualizerProfileIO
import com.example.rio_player.player.ImportedSongPackage
import com.example.rio_player.player.SongPackageIO
import com.example.rio_player.ui.components.MainHomeScreen
import com.example.rio_player.ui.i18n.ProvideAppLanguage
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.ProvidePerformanceOptimization
import com.example.rio_player.ui.theme.Rio_PlayerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val pendingImportedEqProfile = mutableStateOf<EqualizerPreset?>(null)
    private val pendingImportedSongPackage = mutableStateOf<ImportedSongPackage?>(null)
    private val importErrorMessage = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BugReportManager.installCrashHandler(applicationContext)
        enableEdgeToEdge()

        val stateStore = PlaybackStateStore(this)
        val savedThemeName = stateStore.getLastTheme()
        var savedTheme = PlayerThemeOption.entries.find { it.name == savedThemeName } ?: PlayerThemeOption.KRIX_OTTER_BLUE

        // Security locking: lock all developer themes except the currently active one
        stateStore.lockDeveloperThemesExceptActive(savedTheme.name)

        val unlockedDevThemes = stateStore.getUnlockedDeveloperThemes()
        val isTempAdminUnlocked = stateStore.isTempAdminThemesUnlocked()
        val achievementsState = RioAchievementsManager.ensureLoaded(this)
        AppThemeIconManager.ensurePinnedIconLoaded(this)
        val claimedAchievements = achievementsState.claimedIds
        val currentRpgLevel = RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp).level
        if (!savedTheme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked, claimedAchievements, currentRpgLevel)) {
            savedTheme = PlayerThemeOption.KRIX_OTTER_BLUE
            stateStore.saveLastTheme(savedTheme.name)
        }
        val targetIconTheme = savedTheme
        lifecycleScope.launch(Dispatchers.IO) {
            AppThemeIconManager.updateIconForTheme(applicationContext, targetIconTheme)
        }

        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())

        handleIncomingRioFileIntent(intent)

        setContent {
            ProvideAppLanguage {
                ProvidePerformanceOptimization {
                    Rio_PlayerTheme(darkTheme = true) {
                        MainHomeScreen(
                            pendingImportedEqProfile = pendingImportedEqProfile.value,
                            onConsumeImportedEqProfile = { pendingImportedEqProfile.value = null },
                            pendingImportedSongPackage = pendingImportedSongPackage.value,
                            onConsumeImportedSongPackage = {
                                val pkgToClean = pendingImportedSongPackage.value
                                pendingImportedSongPackage.value = null
                                if (pkgToClean != null) {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        SongPackageIO.cleanupStagedPackage(pkgToClean)
                                    }
                                }
                            },
                            importEqErrorMessage = importErrorMessage.value,
                            onConsumeImportEqError = { importErrorMessage.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!isChangingConfigurations) {
            GoogleDriveBackupManager.scheduleSilentAutoBackup(
                context = applicationContext,
                trigger = GoogleAutoBackupTrigger.APP_OPEN
            )
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            val stateStore = PlaybackStateStore(this)
            stateStore.lockDeveloperThemesExceptActive(stateStore.getLastTheme())
            runCatching { AudioPlayerManager.getInstance(applicationContext).listeningStatsStore.flushToDisk() }
            GoogleDriveBackupManager.scheduleSilentAutoBackup(
                context = applicationContext,
                trigger = GoogleAutoBackupTrigger.APP_CLOSE
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingRioFileIntent(intent)
    }

    private fun handleIncomingRioFileIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val uri: Uri? = when (action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> null
        }

        if (uri != null) {
            lifecycleScope.launch {
                val result = withContext(Dispatchers.IO) {
                    // 1. Check exclusive .riosong music package first (fast 8-byte signature peek)
                    val songPkg = SongPackageIO.stageAndInspectFromUri(this@MainActivity, uri)
                    if (songPkg != null) {
                        return@withContext Pair<Any?, String?>(songPkg, null)
                    }
                    // 2. Otherwise check exclusive .rioeq equalizer profile
                    val eqProfile = EqualizerProfileIO.readProfileFromUri(this@MainActivity, uri)
                    if (eqProfile != null) {
                        return@withContext Pair<Any?, String?>(eqProfile, null)
                    }
                    Pair<Any?, String?>(
                        null,
                        "Este archivo no es compatible con Rio Player (.riosong o .rioeq)"
                    )
                }

                when (val payload = result.first) {
                    is ImportedSongPackage -> {
                        SongPackageIO.cleanupStagedPackage(pendingImportedSongPackage.value)
                        pendingImportedSongPackage.value = payload
                        importErrorMessage.value = null
                    }
                    is EqualizerPreset -> {
                        pendingImportedEqProfile.value = payload
                        importErrorMessage.value = null
                    }
                    else -> {
                        importErrorMessage.value = result.second
                    }
                }
            }
        }
    }
}
