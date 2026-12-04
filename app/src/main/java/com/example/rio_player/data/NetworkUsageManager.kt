package com.example.rio_player.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

@Immutable
data class NetworkUsageSettings(
    val blockMobileData: Boolean = false,
    val blockWifi: Boolean = false
) {
    val isAllNetworkBlocked: Boolean
        get() = blockMobileData && blockWifi

    val hasAnyRestriction: Boolean
        get() = blockMobileData || blockWifi
}

enum class ActiveNetworkTransport {
    WIFI,
    CELLULAR,
    OTHER,
    NONE
}

enum class NetworkBlockReason {
    ALL_NETWORK_BLOCKED,
    MOBILE_DATA_BLOCKED,
    WIFI_BLOCKED
}

sealed class NetworkAccessDecision {
    data class Allowed(val transport: ActiveNetworkTransport) : NetworkAccessDecision()
    data class Blocked(
        val reason: NetworkBlockReason,
        val transport: ActiveNetworkTransport
    ) : NetworkAccessDecision()
}

class NetworkPolicyBlockedException(
    val reason: NetworkBlockReason,
    message: String
) : IOException(message)

/**
 * Pure JVM policy evaluator for mobile data / Wi-Fi / offline blocking.
 */
fun evaluateNetworkPolicy(
    settings: NetworkUsageSettings,
    activeTransport: ActiveNetworkTransport
): NetworkAccessDecision {
    if (settings.isAllNetworkBlocked) {
        return NetworkAccessDecision.Blocked(
            reason = NetworkBlockReason.ALL_NETWORK_BLOCKED,
            transport = activeTransport
        )
    }
    if (activeTransport == ActiveNetworkTransport.CELLULAR && settings.blockMobileData) {
        return NetworkAccessDecision.Blocked(
            reason = NetworkBlockReason.MOBILE_DATA_BLOCKED,
            transport = activeTransport
        )
    }
    if (activeTransport == ActiveNetworkTransport.WIFI && settings.blockWifi) {
        return NetworkAccessDecision.Blocked(
            reason = NetworkBlockReason.WIFI_BLOCKED,
            transport = activeTransport
        )
    }
    return NetworkAccessDecision.Allowed(activeTransport)
}

object NetworkUsageManager {

    private const val PREFS_NAME = "rio_player_network_usage_prefs"
    private const val KEY_BLOCK_MOBILE_DATA = "block_mobile_data"
    private const val KEY_BLOCK_WIFI = "block_wifi"

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var hasLoadedFromDisk: Boolean = false

    private val _settings = MutableStateFlow(NetworkUsageSettings())
    val settings: StateFlow<NetworkUsageSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        loadFromPrefs(appCtx)
    }

    private fun loadFromPrefs(appContext: Context): NetworkUsageSettings {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = NetworkUsageSettings(
            blockMobileData = prefs.getBoolean(KEY_BLOCK_MOBILE_DATA, false),
            blockWifi = prefs.getBoolean(KEY_BLOCK_WIFI, false)
        )
        _settings.value = loaded
        hasLoadedFromDisk = true
        return loaded
    }

    fun getSettings(context: Context? = appContextRef): NetworkUsageSettings {
        val appCtx = context?.applicationContext ?: appContextRef
        if (appCtx != null) {
            appContextRef = appCtx
            if (!hasLoadedFromDisk) {
                return loadFromPrefs(appCtx)
            }
        }
        return _settings.value
    }

    fun saveSettings(context: Context, updated: NetworkUsageSettings) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        _settings.value = updated
        hasLoadedFromDisk = true
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BLOCK_MOBILE_DATA, updated.blockMobileData)
            .putBoolean(KEY_BLOCK_WIFI, updated.blockWifi)
            .apply()
    }

    fun setBlockMobileData(context: Context, blocked: Boolean) {
        val current = getSettings(context)
        saveSettings(context, current.copy(blockMobileData = blocked))
    }

    fun setBlockWifi(context: Context, blocked: Boolean) {
        val current = getSettings(context)
        saveSettings(context, current.copy(blockWifi = blocked))
    }

    fun setBlockAllNetwork(context: Context, blocked: Boolean) {
        saveSettings(
            context,
            NetworkUsageSettings(blockMobileData = blocked, blockWifi = blocked)
        )
    }

    fun detectActiveTransport(context: Context? = appContextRef): ActiveNetworkTransport {
        val appCtx = context?.applicationContext ?: appContextRef ?: return ActiveNetworkTransport.NONE
        return runCatching {
            val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return ActiveNetworkTransport.NONE
            val network = cm.activeNetwork ?: return ActiveNetworkTransport.NONE
            val caps = cm.getNetworkCapabilities(network) ?: return ActiveNetworkTransport.NONE
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return ActiveNetworkTransport.NONE
            }
            val hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val hasCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            when {
                hasWifi && !hasCellular -> ActiveNetworkTransport.WIFI
                hasCellular && !hasWifi -> ActiveNetworkTransport.CELLULAR
                hasWifi && hasCellular -> {
                    if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) {
                        ActiveNetworkTransport.WIFI
                    } else {
                        ActiveNetworkTransport.CELLULAR
                    }
                }
                else -> ActiveNetworkTransport.OTHER
            }
        }.getOrDefault(ActiveNetworkTransport.NONE)
    }

    fun checkNetworkAllowed(context: Context? = appContextRef): NetworkAccessDecision {
        val appCtx = context?.applicationContext ?: appContextRef
        val currentSettings = getSettings(appCtx)
        val transport = detectActiveTransport(appCtx)
        return evaluateNetworkPolicy(currentSettings, transport)
    }

    @Throws(NetworkPolicyBlockedException::class)
    fun requireNetworkAllowed(context: Context? = appContextRef) {
        val appCtx = context?.applicationContext ?: appContextRef
        when (val decision = checkNetworkAllowed(appCtx)) {
            is NetworkAccessDecision.Allowed -> Unit
            is NetworkAccessDecision.Blocked -> {
                throw NetworkPolicyBlockedException(
                    reason = decision.reason,
                    message = getBlockedMessage(appCtx, decision.reason)
                )
            }
        }
    }

    fun getBlockedMessage(reason: NetworkBlockReason, isEnglish: Boolean): String {
        return when (reason) {
            NetworkBlockReason.ALL_NETWORK_BLOCKED -> if (isEnglish) {
                "Data usage is disabled in Rio Player (Wi-Fi and mobile data blocked in Settings)."
            } else {
                "El uso de datos está desactivado en Rio Player (Wi-Fi y datos móviles bloqueados en Ajustes)."
            }
            NetworkBlockReason.MOBILE_DATA_BLOCKED -> if (isEnglish) {
                "Mobile data is blocked for Rio Player. Connect to Wi-Fi or allow it in Settings > Data Usage."
            } else {
                "Los datos móviles están bloqueados para Rio Player. Conéctate a Wi-Fi o permítelos en Ajustes > Uso de datos."
            }
            NetworkBlockReason.WIFI_BLOCKED -> if (isEnglish) {
                "Wi-Fi is blocked for Rio Player. Switch to mobile data or allow it in Settings > Data Usage."
            } else {
                "El Wi-Fi está bloqueado para Rio Player. Usa datos móviles o permítelo en Ajustes > Uso de datos."
            }
        }
    }

    fun getBlockedMessage(context: Context?, reason: NetworkBlockReason): String {
        val isEnglish = if (context != null) {
            val saved = AppLanguageManager.getSavedLanguage(context)
            AppLanguageManager.resolveLanguage(saved, context.resources.configuration) == ResolvedLanguage.ENGLISH
        } else {
            false
        }
        return getBlockedMessage(reason, isEnglish)
    }
}
