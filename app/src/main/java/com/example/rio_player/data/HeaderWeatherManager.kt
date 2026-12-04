package com.example.rio_player.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.roundToInt

enum class HeaderDisplayMode(val code: String) {
    CLOCK("clock"),
    WEATHER("weather");

    companion object {
        fun fromCode(code: String?): HeaderDisplayMode {
            return entries.find { it.code.equals(code, ignoreCase = true) } ?: CLOCK
        }
    }
}

enum class HeaderLeftDisplayMode(val code: String) {
    AUDIO_OUTPUT("audio_output"),
    NETWORK_STATUS("network_status");

    companion object {
        fun fromCode(code: String?): HeaderLeftDisplayMode {
            return entries.find { it.code.equals(code, ignoreCase = true) } ?: AUDIO_OUTPUT
        }
    }
}

enum class HeaderNetworkBadgeState {
    WIFI_CONNECTED,
    MOBILE_DATA_CONNECTED,
    OTHER_CONNECTED,
    DEVICE_OFFLINE,
    APP_OFFLINE,
    WIFI_BLOCKED,
    MOBILE_DATA_BLOCKED;

    val isOnlineAndAllowed: Boolean
        get() = this == WIFI_CONNECTED || this == MOBILE_DATA_CONNECTED || this == OTHER_CONNECTED

    fun getCompactLabel(isEnglish: Boolean): String {
        return when (this) {
            WIFI_CONNECTED -> "Wi-Fi"
            MOBILE_DATA_CONNECTED -> if (isEnglish) "Mobile data" else "Datos móviles"
            OTHER_CONNECTED -> if (isEnglish) "Connected" else "Conectado"
            DEVICE_OFFLINE -> if (isEnglish) "Offline" else "Sin conexión"
            APP_OFFLINE -> if (isEnglish) "Offline mode" else "Modo offline"
            WIFI_BLOCKED -> if (isEnglish) "Wi-Fi blocked" else "Wi-Fi bloq."
            MOBILE_DATA_BLOCKED -> if (isEnglish) "Data blocked" else "Datos bloq."
        }
    }
}

/**
 * Pure JVM resolver for the left-side Network Status chip in HeaderStatusStrip.
 */
fun resolveHeaderNetworkBadgeState(
    networkSettings: NetworkUsageSettings,
    activeTransport: ActiveNetworkTransport
): HeaderNetworkBadgeState {
    if (networkSettings.isAllNetworkBlocked) {
        return HeaderNetworkBadgeState.APP_OFFLINE
    }
    return when (activeTransport) {
        ActiveNetworkTransport.WIFI -> {
            if (networkSettings.blockWifi) HeaderNetworkBadgeState.WIFI_BLOCKED
            else HeaderNetworkBadgeState.WIFI_CONNECTED
        }
        ActiveNetworkTransport.CELLULAR -> {
            if (networkSettings.blockMobileData) HeaderNetworkBadgeState.MOBILE_DATA_BLOCKED
            else HeaderNetworkBadgeState.MOBILE_DATA_CONNECTED
        }
        ActiveNetworkTransport.OTHER -> HeaderNetworkBadgeState.OTHER_CONNECTED
        ActiveNetworkTransport.NONE -> HeaderNetworkBadgeState.DEVICE_OFFLINE
    }
}

enum class TemperatureUnit(val code: String, val symbol: String) {
    CELSIUS("c", "°C"),
    FAHRENHEIT("f", "°F");

    companion object {
        fun fromCode(code: String?): TemperatureUnit {
            return entries.find { it.code.equals(code, ignoreCase = true) } ?: CELSIUS
        }
    }
}

enum class WeatherCondition {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    OVERCAST,
    FOG,
    DRIZZLE,
    FREEZING_RAIN,
    RAIN,
    HEAVY_RAIN,
    SNOW,
    THUNDERSTORM,
    THUNDERSTORM_HAIL;

    fun getLabel(isEnglish: Boolean): String {
        return when (this) {
            CLEAR_DAY -> if (isEnglish) "Clear sky" else "Despejado"
            CLEAR_NIGHT -> if (isEnglish) "Clear night" else "Noche despejada"
            PARTLY_CLOUDY_DAY -> if (isEnglish) "Partly cloudy" else "Parcialmente nublado"
            PARTLY_CLOUDY_NIGHT -> if (isEnglish) "Partly cloudy" else "Parcialmente nublado"
            OVERCAST -> if (isEnglish) "Cloudy" else "Nublado"
            FOG -> if (isEnglish) "Fog" else "Neblina"
            DRIZZLE -> if (isEnglish) "Drizzle" else "Llovizna"
            FREEZING_RAIN -> if (isEnglish) "Freezing rain" else "Lluvia helada"
            RAIN -> if (isEnglish) "Rain" else "Lluvia"
            HEAVY_RAIN -> if (isEnglish) "Heavy rain" else "Lluvia intensa"
            SNOW -> if (isEnglish) "Snow" else "Nieve"
            THUNDERSTORM -> if (isEnglish) "Thunderstorm" else "Tormenta eléctrica"
            THUNDERSTORM_HAIL -> if (isEnglish) "Storm & hail" else "Tormenta con granizo"
        }
    }
}

@Immutable
data class WeatherRegion(
    val name: String,
    val admin1: String = "",
    val country: String = "",
    val countryCode: String = "",
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() {
            val parts = linkedSetOf<String>()
            if (name.isNotBlank()) parts.add(name.trim())
            if (admin1.isNotBlank() && !admin1.equals(name, ignoreCase = true)) {
                parts.add(admin1.trim())
            }
            if (country.isNotBlank() && !country.equals(name, ignoreCase = true)) {
                parts.add(country.trim())
            }
            return parts.joinToString(", ")
        }

    val subtitleLabel: String
        get() {
            val parts = linkedSetOf<String>()
            if (admin1.isNotBlank() && !admin1.equals(name, ignoreCase = true)) {
                parts.add(admin1.trim())
            }
            if (country.isNotBlank()) {
                parts.add(country.trim())
            } else if (countryCode.isNotBlank()) {
                parts.add(countryCode.trim().uppercase(Locale.ROOT))
            }
            return parts.joinToString(", ")
        }

    val shortLabel: String
        get() = when {
            countryCode.isNotBlank() -> "${name.trim()}, ${countryCode.trim().uppercase(Locale.ROOT)}"
            country.isNotBlank() -> "${name.trim()}, ${country.trim()}"
            else -> name.trim()
        }

    fun isSameCoordinates(other: WeatherRegion?): Boolean {
        if (other == null) return false
        return abs(latitude - other.latitude) < 0.0005 && abs(longitude - other.longitude) < 0.0005
    }
}

@Immutable
data class WeatherSnapshot(
    val temperatureCelsius: Double,
    val apparentTempCelsius: Double? = null,
    val tempMaxCelsius: Double? = null,
    val tempMinCelsius: Double? = null,
    val humidityPercent: Int? = null,
    val windSpeedKmh: Double? = null,
    val weatherCode: Int,
    val isDay: Boolean,
    val condition: WeatherCondition,
    val fetchedAtEpochMs: Long,
    val regionName: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

@Immutable
data class HeaderWeatherSettings(
    val displayMode: HeaderDisplayMode = HeaderDisplayMode.CLOCK,
    val leftDisplayMode: HeaderLeftDisplayMode = HeaderLeftDisplayMode.AUDIO_OUTPUT,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val region: WeatherRegion? = null
)

sealed class WeatherNetworkAvailability {
    data class Available(val transport: ActiveNetworkTransport) : WeatherNetworkAvailability()
    data object DeviceOffline : WeatherNetworkAvailability()
    data class BlockedByApp(
        val reason: NetworkBlockReason,
        val transport: ActiveNetworkTransport
    ) : WeatherNetworkAvailability()

    val isOnlineAndAllowed: Boolean
        get() = this is Available
}

sealed class WeatherLoadState {
    data object Idle : WeatherLoadState()
    data object Loading : WeatherLoadState()
    data object NoRegionConfigured : WeatherLoadState()
    data class Offline(val blockReason: NetworkBlockReason? = null) : WeatherLoadState()
    data class Ready(val snapshot: WeatherSnapshot) : WeatherLoadState()
    data class Error(val message: String) : WeatherLoadState()
}

sealed class RegionSearchResult {
    data class Success(val regions: List<WeatherRegion>) : RegionSearchResult()
    data class Offline(val message: String) : RegionSearchResult()
    data class Error(val message: String) : RegionSearchResult()
}

/**
 * Pure JVM policy evaluator combining Rio Player's Data Usage rules and real connectivity state.
 */
fun evaluateWeatherNetworkAvailability(
    networkSettings: NetworkUsageSettings,
    activeTransport: ActiveNetworkTransport
): WeatherNetworkAvailability {
    return when (val policy = evaluateNetworkPolicy(networkSettings, activeTransport)) {
        is NetworkAccessDecision.Blocked -> WeatherNetworkAvailability.BlockedByApp(
            reason = policy.reason,
            transport = policy.transport
        )
        is NetworkAccessDecision.Allowed -> {
            if (activeTransport == ActiveNetworkTransport.NONE) {
                WeatherNetworkAvailability.DeviceOffline
            } else {
                WeatherNetworkAvailability.Available(activeTransport)
            }
        }
    }
}

/**
 * Pure JVM WMO weather code (Open-Meteo standard 0..99) mapper to WeatherCondition.
 */
fun mapWmoCodeToCondition(wmoCode: Int, isDay: Boolean): WeatherCondition {
    return when (wmoCode) {
        0, 1 -> if (isDay) WeatherCondition.CLEAR_DAY else WeatherCondition.CLEAR_NIGHT
        2 -> if (isDay) WeatherCondition.PARTLY_CLOUDY_DAY else WeatherCondition.PARTLY_CLOUDY_NIGHT
        3 -> WeatherCondition.OVERCAST
        45, 48 -> WeatherCondition.FOG
        51, 53, 55 -> WeatherCondition.DRIZZLE
        56, 57, 66, 67 -> WeatherCondition.FREEZING_RAIN
        61, 63, 80, 81 -> WeatherCondition.RAIN
        65, 82 -> WeatherCondition.HEAVY_RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95 -> WeatherCondition.THUNDERSTORM
        96, 99 -> WeatherCondition.THUNDERSTORM_HAIL
        else -> if (isDay) WeatherCondition.PARTLY_CLOUDY_DAY else WeatherCondition.PARTLY_CLOUDY_NIGHT
    }
}

fun celsiusToFahrenheit(celsius: Double): Double = (celsius * 9.0 / 5.0) + 32.0

fun formatTemperature(celsius: Double, unit: TemperatureUnit): String {
    val value = when (unit) {
        TemperatureUnit.CELSIUS -> celsius
        TemperatureUnit.FAHRENHEIT -> celsiusToFahrenheit(celsius)
    }
    return "${value.roundToInt()}${unit.symbol}"
}

fun buildOpenMeteoGeocodingUrl(query: String, languageCode: String): String {
    val encoded = URLEncoder.encode(query.trim(), "UTF-8")
    val lang = if (languageCode.equals("en", ignoreCase = true)) "en" else "es"
    return "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=$lang&format=json"
}

fun buildOpenMeteoForecastUrl(latitude: Double, longitude: Double): String {
    val latStr = String.format(Locale.US, "%.4f", latitude)
    val lonStr = String.format(Locale.US, "%.4f", longitude)
    return "https://api.open-meteo.com/v1/forecast" +
        "?latitude=$latStr&longitude=$lonStr" +
        "&current=temperature_2m,apparent_temperature,relative_humidity_2m,is_day,weather_code,wind_speed_10m" +
        "&daily=temperature_2m_max,temperature_2m_min" +
        "&timezone=auto&forecast_days=1"
}

internal fun parseGeocodingResponse(rawJson: String): List<WeatherRegion> {
    val root = JSONObject(rawJson)
    val results = root.optJSONArray("results") ?: return emptyList()
    val list = mutableListOf<WeatherRegion>()
    val seenKeys = mutableSetOf<String>()
    for (i in 0 until results.length()) {
        val obj = results.optJSONObject(i) ?: continue
        val name = obj.optString("name", "").trim()
        if (name.isBlank()) continue
        if (!obj.has("latitude") || !obj.has("longitude")) continue
        val lat = obj.optDouble("latitude", Double.NaN)
        val lon = obj.optDouble("longitude", Double.NaN)
        if (lat.isNaN() || lon.isNaN()) continue
        val admin1 = obj.optString("admin1", "").trim()
        val country = obj.optString("country", "").trim()
        val countryCode = obj.optString("country_code", "").trim()
        val dedupeKey = "${name.lowercase(Locale.ROOT)}|${admin1.lowercase(Locale.ROOT)}|${country.lowercase(Locale.ROOT)}"
        if (seenKeys.add(dedupeKey)) {
            list.add(
                WeatherRegion(
                    name = name,
                    admin1 = admin1,
                    country = country,
                    countryCode = countryCode,
                    latitude = lat,
                    longitude = lon
                )
            )
        }
    }
    return list
}

internal fun parseForecastResponse(
    rawJson: String,
    region: WeatherRegion,
    nowEpochMs: Long = System.currentTimeMillis()
): WeatherSnapshot? {
    val root = JSONObject(rawJson)
    val current = root.optJSONObject("current") ?: return null
    val temp = current.optDouble("temperature_2m", Double.NaN)
    if (temp.isNaN()) return null

    val weatherCode = current.optInt("weather_code", 0)
    val isDay = current.optInt("is_day", 1) == 1
    val apparent = current.optDouble("apparent_temperature", Double.NaN).takeUnless { it.isNaN() }
    val humidity = if (current.has("relative_humidity_2m") && !current.isNull("relative_humidity_2m")) {
        current.optInt("relative_humidity_2m")
    } else null
    val wind = current.optDouble("wind_speed_10m", Double.NaN).takeUnless { it.isNaN() }

    val daily = root.optJSONObject("daily")
    val maxArray = daily?.optJSONArray("temperature_2m_max")
    val minArray = daily?.optJSONArray("temperature_2m_min")
    val tempMax = if (maxArray != null && maxArray.length() > 0) {
        maxArray.optDouble(0, Double.NaN).takeUnless { it.isNaN() }
    } else null
    val tempMin = if (minArray != null && minArray.length() > 0) {
        minArray.optDouble(0, Double.NaN).takeUnless { it.isNaN() }
    } else null

    return WeatherSnapshot(
        temperatureCelsius = temp,
        apparentTempCelsius = apparent,
        tempMaxCelsius = tempMax,
        tempMinCelsius = tempMin,
        humidityPercent = humidity,
        windSpeedKmh = wind,
        weatherCode = weatherCode,
        isDay = isDay,
        condition = mapWmoCodeToCondition(weatherCode, isDay),
        fetchedAtEpochMs = nowEpochMs,
        regionName = region.displayLabel.ifBlank { region.name },
        latitude = region.latitude,
        longitude = region.longitude
    )
}

object HeaderWeatherManager {

    private const val PREFS_NAME = "rio_player_header_weather_prefs"
    private const val KEY_DISPLAY_MODE = "header_display_mode"
    private const val KEY_LEFT_DISPLAY_MODE = "header_left_display_mode"
    private const val KEY_TEMPERATURE_UNIT = "temperature_unit"
    private const val KEY_REGION_NAME = "region_name"
    private const val KEY_REGION_ADMIN1 = "region_admin1"
    private const val KEY_REGION_COUNTRY = "region_country"
    private const val KEY_REGION_COUNTRY_CODE = "region_country_code"
    private const val KEY_REGION_LAT = "region_lat"
    private const val KEY_REGION_LON = "region_lon"

    const val REFRESH_INTERVAL_MS = 15L * 60L * 1000L
    private const val HTTP_TIMEOUT_MS = 8_000

    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initialized = AtomicBoolean(false)
    private val fetchMutex = Mutex()

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var hasLoadedFromDisk: Boolean = false

    @Volatile
    private var lastSnapshot: WeatherSnapshot? = null

    private val _settings = MutableStateFlow(HeaderWeatherSettings())
    val settings: StateFlow<HeaderWeatherSettings> = _settings.asStateFlow()

    private val _activeTransport = MutableStateFlow(ActiveNetworkTransport.NONE)
    val activeTransport: StateFlow<ActiveNetworkTransport> = _activeTransport.asStateFlow()

    private val _networkAvailability = MutableStateFlow<WeatherNetworkAvailability>(
        WeatherNetworkAvailability.DeviceOffline
    )
    val networkAvailability: StateFlow<WeatherNetworkAvailability> = _networkAvailability.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherLoadState>(WeatherLoadState.Idle)
    val weatherState: StateFlow<WeatherLoadState> = _weatherState.asStateFlow()

    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        NetworkUsageManager.init(appCtx)
        if (!hasLoadedFromDisk) {
            loadFromPrefs(appCtx)
        }
        recomputeNetworkAvailability(appCtx)

        if (initialized.compareAndSet(false, true)) {
            registerConnectivityObserver(appCtx)
            managerScope.launch {
                NetworkUsageManager.settings.collect {
                    recomputeNetworkAvailability(appCtx)
                }
            }
        }
    }

    private fun loadFromPrefs(appContext: Context): HeaderWeatherSettings {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val displayMode = HeaderDisplayMode.fromCode(prefs.getString(KEY_DISPLAY_MODE, HeaderDisplayMode.CLOCK.code))
        val leftDisplayMode = HeaderLeftDisplayMode.fromCode(
            prefs.getString(KEY_LEFT_DISPLAY_MODE, HeaderLeftDisplayMode.AUDIO_OUTPUT.code)
        )
        val unit = TemperatureUnit.fromCode(prefs.getString(KEY_TEMPERATURE_UNIT, TemperatureUnit.CELSIUS.code))
        val regionName = prefs.getString(KEY_REGION_NAME, null)?.trim().orEmpty()
        val lat = prefs.getString(KEY_REGION_LAT, null)?.toDoubleOrNull()
        val lon = prefs.getString(KEY_REGION_LON, null)?.toDoubleOrNull()
        val region = if (regionName.isNotBlank() && lat != null && lon != null) {
            WeatherRegion(
                name = regionName,
                admin1 = prefs.getString(KEY_REGION_ADMIN1, "")?.trim().orEmpty(),
                country = prefs.getString(KEY_REGION_COUNTRY, "")?.trim().orEmpty(),
                countryCode = prefs.getString(KEY_REGION_COUNTRY_CODE, "")?.trim().orEmpty(),
                latitude = lat,
                longitude = lon
            )
        } else {
            null
        }
        val loaded = HeaderWeatherSettings(
            displayMode = displayMode,
            leftDisplayMode = leftDisplayMode,
            temperatureUnit = unit,
            region = region
        )
        _settings.value = loaded
        hasLoadedFromDisk = true
        return loaded
    }

    private fun persistSettings(appContext: Context, updated: HeaderWeatherSettings) {
        val editor = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_DISPLAY_MODE, updated.displayMode.code)
            .putString(KEY_LEFT_DISPLAY_MODE, updated.leftDisplayMode.code)
            .putString(KEY_TEMPERATURE_UNIT, updated.temperatureUnit.code)
        val region = updated.region
        if (region != null) {
            editor
                .putString(KEY_REGION_NAME, region.name)
                .putString(KEY_REGION_ADMIN1, region.admin1)
                .putString(KEY_REGION_COUNTRY, region.country)
                .putString(KEY_REGION_COUNTRY_CODE, region.countryCode)
                .putString(KEY_REGION_LAT, region.latitude.toString())
                .putString(KEY_REGION_LON, region.longitude.toString())
        } else {
            editor
                .remove(KEY_REGION_NAME)
                .remove(KEY_REGION_ADMIN1)
                .remove(KEY_REGION_COUNTRY)
                .remove(KEY_REGION_COUNTRY_CODE)
                .remove(KEY_REGION_LAT)
                .remove(KEY_REGION_LON)
        }
        editor.apply()
    }

    private fun registerConnectivityObserver(appContext: Context) {
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    recomputeNetworkAvailability(appContext)
                }

                override fun onLost(network: Network) {
                    recomputeNetworkAvailability(appContext)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    recomputeNetworkAvailability(appContext)
                }
            })
        }
    }

    fun recomputeNetworkAvailability(context: Context? = appContextRef): WeatherNetworkAvailability {
        val appCtx = context?.applicationContext ?: appContextRef
        val transport = NetworkUsageManager.detectActiveTransport(appCtx)
        _activeTransport.value = transport
        val netSettings = NetworkUsageManager.getSettings(appCtx)
        val availability = evaluateWeatherNetworkAvailability(netSettings, transport)
        val previous = _networkAvailability.value
        _networkAvailability.value = availability

        when (availability) {
            is WeatherNetworkAvailability.BlockedByApp -> {
                _weatherState.value = WeatherLoadState.Offline(blockReason = availability.reason)
            }
            WeatherNetworkAvailability.DeviceOffline -> {
                _weatherState.value = WeatherLoadState.Offline(blockReason = null)
            }
            is WeatherNetworkAvailability.Available -> {
                val currentSettings = _settings.value
                if (currentSettings.region == null) {
                    _weatherState.value = WeatherLoadState.NoRegionConfigured
                } else if (previous !is WeatherNetworkAvailability.Available ||
                    _weatherState.value is WeatherLoadState.Offline
                ) {
                    // Connection restored: restore valid cache immediately or refresh in background
                    val cached = lastSnapshot
                    val now = System.currentTimeMillis()
                    if (cached != null &&
                        abs(cached.latitude - currentSettings.region.latitude) < 0.0005 &&
                        abs(cached.longitude - currentSettings.region.longitude) < 0.0005 &&
                        (now - cached.fetchedAtEpochMs) < REFRESH_INTERVAL_MS
                    ) {
                        _weatherState.value = WeatherLoadState.Ready(cached)
                    } else if (currentSettings.displayMode == HeaderDisplayMode.WEATHER && appCtx != null) {
                        managerScope.launch {
                            refreshWeatherIfNeeded(appCtx, force = true)
                        }
                    }
                }
            }
        }
        return availability
    }

    fun setDisplayMode(context: Context, mode: HeaderDisplayMode) {
        val appCtx = context.applicationContext
        init(appCtx)
        val updated = _settings.value.copy(displayMode = mode)
        _settings.value = updated
        persistSettings(appCtx, updated)

        if (mode == HeaderDisplayMode.WEATHER) {
            val availability = recomputeNetworkAvailability(appCtx)
            if (availability.isOnlineAndAllowed) {
                if (updated.region == null) {
                    _weatherState.value = WeatherLoadState.NoRegionConfigured
                } else {
                    managerScope.launch {
                        refreshWeatherIfNeeded(appCtx, force = false)
                    }
                }
            }
        }
    }

    fun setLeftDisplayMode(context: Context, mode: HeaderLeftDisplayMode) {
        val appCtx = context.applicationContext
        init(appCtx)
        val updated = _settings.value.copy(leftDisplayMode = mode)
        _settings.value = updated
        persistSettings(appCtx, updated)
        recomputeNetworkAvailability(appCtx)
    }

    fun setTemperatureUnit(context: Context, unit: TemperatureUnit) {
        val appCtx = context.applicationContext
        init(appCtx)
        val updated = _settings.value.copy(temperatureUnit = unit)
        _settings.value = updated
        persistSettings(appCtx, updated)
    }

    fun setRegion(context: Context, region: WeatherRegion) {
        val appCtx = context.applicationContext
        init(appCtx)
        val sameCoords = _settings.value.region?.isSameCoordinates(region) == true
        val updated = _settings.value.copy(region = region)
        _settings.value = updated
        persistSettings(appCtx, updated)
        if (!sameCoords) {
            lastSnapshot = null
        }

        val availability = recomputeNetworkAvailability(appCtx)
        if (availability.isOnlineAndAllowed) {
            managerScope.launch {
                refreshWeatherIfNeeded(appCtx, force = true)
            }
        }
    }

    fun restoreSettings(context: Context, restored: HeaderWeatherSettings) {
        val appCtx = context.applicationContext
        init(appCtx)
        _settings.value = restored
        persistSettings(appCtx, restored)
        lastSnapshot = null
        recomputeNetworkAvailability(appCtx)
    }

    fun reloadFromDisk(context: Context) {
        val appCtx = context.applicationContext
        loadFromPrefs(appCtx)
        lastSnapshot = null
        val availability = recomputeNetworkAvailability(appCtx)
        if (availability.isOnlineAndAllowed && _settings.value.displayMode == HeaderDisplayMode.WEATHER && _settings.value.region != null) {
            managerScope.launch {
                refreshWeatherIfNeeded(appCtx, force = true)
            }
        }
    }

    fun getOfflineExplanation(
        context: Context?,
        availability: WeatherNetworkAvailability,
        isEnglish: Boolean
    ): String {
        return when (availability) {
            is WeatherNetworkAvailability.BlockedByApp -> {
                NetworkUsageManager.getBlockedMessage(availability.reason, isEnglish)
            }
            WeatherNetworkAvailability.DeviceOffline -> if (isEnglish) {
                "No internet connection. Weather is unavailable in offline mode."
            } else {
                "Sin conexión a internet. La opción de clima no funciona en modo sin conexión."
            }
            is WeatherNetworkAvailability.Available -> ""
        }
    }

    suspend fun searchRegions(context: Context, query: String): RegionSearchResult {
        val appCtx = context.applicationContext
        init(appCtx)
        val isEnglish = resolveIsEnglish(appCtx)
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return RegionSearchResult.Success(emptyList())
        }

        val availability = recomputeNetworkAvailability(appCtx)
        if (!availability.isOnlineAndAllowed) {
            return RegionSearchResult.Offline(getOfflineExplanation(appCtx, availability, isEnglish))
        }

        return withContext(Dispatchers.IO) {
            try {
                NetworkUsageManager.requireNetworkAllowed(appCtx)
                val urlStr = buildOpenMeteoGeocodingUrl(trimmed, if (isEnglish) "en" else "es")
                val body = httpGetString(urlStr)
                val regions = parseGeocodingResponse(body)
                RegionSearchResult.Success(regions)
            } catch (e: NetworkPolicyBlockedException) {
                recomputeNetworkAvailability(appCtx)
                RegionSearchResult.Offline(e.message ?: getOfflineExplanation(appCtx, _networkAvailability.value, isEnglish))
            } catch (_: Exception) {
                val postAvailability = recomputeNetworkAvailability(appCtx)
                if (!postAvailability.isOnlineAndAllowed) {
                    RegionSearchResult.Offline(getOfflineExplanation(appCtx, postAvailability, isEnglish))
                } else {
                    RegionSearchResult.Error(
                        if (isEnglish) "Could not search regions. Try again."
                        else "No se pudo buscar la región. Intenta de nuevo."
                    )
                }
            }
        }
    }

    suspend fun refreshWeatherIfNeeded(context: Context, force: Boolean = false) {
        val appCtx = context.applicationContext
        init(appCtx)
        val availability = recomputeNetworkAvailability(appCtx)
        if (!availability.isOnlineAndAllowed) {
            return
        }
        val region = _settings.value.region
        if (region == null) {
            _weatherState.value = WeatherLoadState.NoRegionConfigured
            return
        }

        fetchMutex.withLock {
            val latestAvailability = recomputeNetworkAvailability(appCtx)
            if (!latestAvailability.isOnlineAndAllowed) return

            val latestRegion = _settings.value.region ?: run {
                _weatherState.value = WeatherLoadState.NoRegionConfigured
                return
            }

            val now = System.currentTimeMillis()
            val cached = lastSnapshot
            if (!force &&
                cached != null &&
                abs(cached.latitude - latestRegion.latitude) < 0.0005 &&
                abs(cached.longitude - latestRegion.longitude) < 0.0005 &&
                (now - cached.fetchedAtEpochMs) < REFRESH_INTERVAL_MS
            ) {
                _weatherState.value = WeatherLoadState.Ready(cached)
                return
            }

            if (_weatherState.value !is WeatherLoadState.Ready || force) {
                _weatherState.value = WeatherLoadState.Loading
            }

            val isEnglish = resolveIsEnglish(appCtx)
            withContext(Dispatchers.IO) {
                try {
                    NetworkUsageManager.requireNetworkAllowed(appCtx)
                    val urlStr = buildOpenMeteoForecastUrl(latestRegion.latitude, latestRegion.longitude)
                    val body = httpGetString(urlStr)
                    val parsed = parseForecastResponse(body, latestRegion, System.currentTimeMillis())
                    if (parsed != null) {
                        lastSnapshot = parsed
                        // Verify network wasn't blocked while the request was in flight
                        if (recomputeNetworkAvailability(appCtx).isOnlineAndAllowed) {
                            _weatherState.value = WeatherLoadState.Ready(parsed)
                        }
                    } else {
                        _weatherState.value = WeatherLoadState.Error(
                            if (isEnglish) "Invalid weather data" else "Datos de clima inválidos"
                        )
                    }
                } catch (e: NetworkPolicyBlockedException) {
                    _weatherState.value = WeatherLoadState.Offline(blockReason = e.reason)
                } catch (_: Exception) {
                    val postAvailability = recomputeNetworkAvailability(appCtx)
                    if (!postAvailability.isOnlineAndAllowed) {
                        // Offline state already set by recomputeNetworkAvailability
                    } else if (cached != null &&
                        abs(cached.latitude - latestRegion.latitude) < 0.0005 &&
                        abs(cached.longitude - latestRegion.longitude) < 0.0005
                    ) {
                        _weatherState.value = WeatherLoadState.Ready(cached)
                    } else {
                        _weatherState.value = WeatherLoadState.Error(
                            if (isEnglish) "Could not load weather" else "No se pudo cargar el clima"
                        )
                    }
                }
            }
        }
    }

    private fun resolveIsEnglish(context: Context): Boolean {
        val saved = AppLanguageManager.getSavedLanguage(context)
        return AppLanguageManager.resolveLanguage(saved, context.resources.configuration) == ResolvedLanguage.ENGLISH
    }

    private fun httpGetString(urlString: String): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "RioPlayer-Android/1.0")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                val sb = StringBuilder()
                var line = reader.readLine()
                while (line != null) {
                    sb.append(line)
                    line = reader.readLine()
                }
                return sb.toString()
            }
        } finally {
            connection.disconnect()
        }
    }
}
