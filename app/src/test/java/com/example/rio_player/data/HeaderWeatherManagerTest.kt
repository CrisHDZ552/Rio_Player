package com.example.rio_player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeaderWeatherManagerTest {

    @Test
    fun wmoCodesMapToExpectedDayNightAndPrecipitationConditions() {
        assertEquals(WeatherCondition.CLEAR_DAY, mapWmoCodeToCondition(0, isDay = true))
        assertEquals(WeatherCondition.CLEAR_NIGHT, mapWmoCodeToCondition(0, isDay = false))
        assertEquals(WeatherCondition.CLEAR_DAY, mapWmoCodeToCondition(1, isDay = true))
        assertEquals(WeatherCondition.PARTLY_CLOUDY_DAY, mapWmoCodeToCondition(2, isDay = true))
        assertEquals(WeatherCondition.PARTLY_CLOUDY_NIGHT, mapWmoCodeToCondition(2, isDay = false))
        assertEquals(WeatherCondition.OVERCAST, mapWmoCodeToCondition(3, isDay = true))
        assertEquals(WeatherCondition.FOG, mapWmoCodeToCondition(45, isDay = true))
        assertEquals(WeatherCondition.FOG, mapWmoCodeToCondition(48, isDay = false))
        assertEquals(WeatherCondition.DRIZZLE, mapWmoCodeToCondition(53, isDay = true))
        assertEquals(WeatherCondition.FREEZING_RAIN, mapWmoCodeToCondition(66, isDay = true))
        assertEquals(WeatherCondition.RAIN, mapWmoCodeToCondition(61, isDay = true))
        assertEquals(WeatherCondition.RAIN, mapWmoCodeToCondition(80, isDay = false))
        assertEquals(WeatherCondition.HEAVY_RAIN, mapWmoCodeToCondition(65, isDay = true))
        assertEquals(WeatherCondition.HEAVY_RAIN, mapWmoCodeToCondition(82, isDay = true))
        assertEquals(WeatherCondition.SNOW, mapWmoCodeToCondition(73, isDay = false))
        assertEquals(WeatherCondition.THUNDERSTORM, mapWmoCodeToCondition(95, isDay = true))
        assertEquals(WeatherCondition.THUNDERSTORM_HAIL, mapWmoCodeToCondition(99, isDay = false))
    }

    @Test
    fun weatherConditionsProvideSpanishAndEnglishLabels() {
        WeatherCondition.entries.forEach { condition ->
            assertTrue(condition.getLabel(isEnglish = false).isNotBlank())
            assertTrue(condition.getLabel(isEnglish = true).isNotBlank())
        }
        assertEquals("Lluvia", WeatherCondition.RAIN.getLabel(isEnglish = false))
        assertEquals("Rain", WeatherCondition.RAIN.getLabel(isEnglish = true))
        assertEquals("Tormenta eléctrica", WeatherCondition.THUNDERSTORM.getLabel(isEnglish = false))
        assertEquals("Thunderstorm", WeatherCondition.THUNDERSTORM.getLabel(isEnglish = true))
    }

    @Test
    fun formatsTemperaturesInCelsiusAndFahrenheit() {
        assertEquals("0°C", formatTemperature(0.0, TemperatureUnit.CELSIUS))
        assertEquals("32°F", formatTemperature(0.0, TemperatureUnit.FAHRENHEIT))
        assertEquals("24°C", formatTemperature(23.6, TemperatureUnit.CELSIUS))
        assertEquals("75°F", formatTemperature(24.0, TemperatureUnit.FAHRENHEIT))
        assertEquals("-5°C", formatTemperature(-4.7, TemperatureUnit.CELSIUS))
    }

    @Test
    fun offlineAndNetworkUsagePoliciesBlockWeatherCorrectly() {
        val unrestricted = NetworkUsageSettings(blockMobileData = false, blockWifi = false)
        assertTrue(
            evaluateWeatherNetworkAvailability(unrestricted, ActiveNetworkTransport.WIFI) is WeatherNetworkAvailability.Available
        )
        assertTrue(
            evaluateWeatherNetworkAvailability(unrestricted, ActiveNetworkTransport.CELLULAR) is WeatherNetworkAvailability.Available
        )
        assertEquals(
            WeatherNetworkAvailability.DeviceOffline,
            evaluateWeatherNetworkAvailability(unrestricted, ActiveNetworkTransport.NONE)
        )

        val offlineMode = NetworkUsageSettings(blockMobileData = true, blockWifi = true)
        ActiveNetworkTransport.entries.forEach { transport ->
            val avail = evaluateWeatherNetworkAvailability(offlineMode, transport)
            assertFalse("Weather must be unavailable when all network is blocked ($transport)", avail.isOnlineAndAllowed)
            assertTrue(avail is WeatherNetworkAvailability.BlockedByApp)
            assertEquals(NetworkBlockReason.ALL_NETWORK_BLOCKED, (avail as WeatherNetworkAvailability.BlockedByApp).reason)
        }

        val wifiOnly = NetworkUsageSettings(blockMobileData = true, blockWifi = false)
        assertTrue(evaluateWeatherNetworkAvailability(wifiOnly, ActiveNetworkTransport.WIFI).isOnlineAndAllowed)
        assertFalse(evaluateWeatherNetworkAvailability(wifiOnly, ActiveNetworkTransport.CELLULAR).isOnlineAndAllowed)
        assertFalse(evaluateWeatherNetworkAvailability(wifiOnly, ActiveNetworkTransport.NONE).isOnlineAndAllowed)
    }

    @Test
    fun regionLabelsDeduplicateRepeatedNamesAndFormatUrlWithDotDecimals() {
        val mexicoCity = WeatherRegion(
            name = "Ciudad de México",
            admin1 = "Ciudad de México",
            country = "México",
            countryCode = "MX",
            latitude = 19.4326,
            longitude = -99.1332
        )
        assertEquals("Ciudad de México, México", mexicoCity.displayLabel)
        assertEquals("México", mexicoCity.subtitleLabel)
        assertEquals("Ciudad de México, MX", mexicoCity.shortLabel)

        val monterrey = WeatherRegion(
            name = "Monterrey",
            admin1 = "Nuevo León",
            country = "México",
            countryCode = "MX",
            latitude = 25.6866,
            longitude = -100.3161
        )
        assertEquals("Monterrey, Nuevo León, México", monterrey.displayLabel)
        assertEquals("Nuevo León, México", monterrey.subtitleLabel)
        assertTrue(monterrey.isSameCoordinates(monterrey.copy(latitude = 25.6867)))
        assertFalse(monterrey.isSameCoordinates(mexicoCity))

        val forecastUrl = buildOpenMeteoForecastUrl(25.6866, -100.3161)
        assertTrue(forecastUrl.contains("latitude=25.6866"))
        assertTrue(forecastUrl.contains("longitude=-100.3161"))
        assertFalse("URL must never use locale comma decimal separator", forecastUrl.contains("25,68"))

        val geocodingUrl = buildOpenMeteoGeocodingUrl("Ciudad de México", "es")
        assertTrue(geocodingUrl.contains("language=es"))
        assertTrue(geocodingUrl.startsWith("https://geocoding-api.open-meteo.com/v1/search?name="))
    }

    @Test
    fun enumCodeParsingFallsBackSafely() {
        assertEquals(HeaderDisplayMode.CLOCK, HeaderDisplayMode.fromCode(null))
        assertEquals(HeaderDisplayMode.CLOCK, HeaderDisplayMode.fromCode("unknown"))
        assertEquals(HeaderDisplayMode.WEATHER, HeaderDisplayMode.fromCode("weather"))
        assertEquals(HeaderDisplayMode.WEATHER, HeaderDisplayMode.fromCode("WEATHER"))

        assertEquals(TemperatureUnit.CELSIUS, TemperatureUnit.fromCode(null))
        assertEquals(TemperatureUnit.CELSIUS, TemperatureUnit.fromCode("invalid"))
        assertEquals(TemperatureUnit.FAHRENHEIT, TemperatureUnit.fromCode("f"))
        assertEquals(TemperatureUnit.FAHRENHEIT, TemperatureUnit.fromCode("F"))

        assertEquals(HeaderLeftDisplayMode.AUDIO_OUTPUT, HeaderLeftDisplayMode.fromCode(null))
        assertEquals(HeaderLeftDisplayMode.AUDIO_OUTPUT, HeaderLeftDisplayMode.fromCode("unknown"))
        assertEquals(HeaderLeftDisplayMode.NETWORK_STATUS, HeaderLeftDisplayMode.fromCode("network_status"))
        assertEquals(HeaderLeftDisplayMode.NETWORK_STATUS, HeaderLeftDisplayMode.fromCode("NETWORK_STATUS"))
    }

    @Test
    fun resolvesHeaderNetworkBadgeStateAcrossAllTransportsAndPolicies() {
        val allowAll = NetworkUsageSettings(blockMobileData = false, blockWifi = false)
        assertEquals(
            HeaderNetworkBadgeState.WIFI_CONNECTED,
            resolveHeaderNetworkBadgeState(allowAll, ActiveNetworkTransport.WIFI)
        )
        assertEquals(
            HeaderNetworkBadgeState.MOBILE_DATA_CONNECTED,
            resolveHeaderNetworkBadgeState(allowAll, ActiveNetworkTransport.CELLULAR)
        )
        assertEquals(
            HeaderNetworkBadgeState.OTHER_CONNECTED,
            resolveHeaderNetworkBadgeState(allowAll, ActiveNetworkTransport.OTHER)
        )
        assertEquals(
            HeaderNetworkBadgeState.DEVICE_OFFLINE,
            resolveHeaderNetworkBadgeState(allowAll, ActiveNetworkTransport.NONE)
        )

        val offlineApp = NetworkUsageSettings(blockMobileData = true, blockWifi = true)
        ActiveNetworkTransport.entries.forEach { transport ->
            val state = resolveHeaderNetworkBadgeState(offlineApp, transport)
            assertEquals(HeaderNetworkBadgeState.APP_OFFLINE, state)
            assertFalse(state.isOnlineAndAllowed)
        }

        val blockMobileOnly = NetworkUsageSettings(blockMobileData = true, blockWifi = false)
        assertEquals(
            HeaderNetworkBadgeState.WIFI_CONNECTED,
            resolveHeaderNetworkBadgeState(blockMobileOnly, ActiveNetworkTransport.WIFI)
        )
        assertEquals(
            HeaderNetworkBadgeState.MOBILE_DATA_BLOCKED,
            resolveHeaderNetworkBadgeState(blockMobileOnly, ActiveNetworkTransport.CELLULAR)
        )

        val blockWifiOnly = NetworkUsageSettings(blockMobileData = false, blockWifi = true)
        assertEquals(
            HeaderNetworkBadgeState.WIFI_BLOCKED,
            resolveHeaderNetworkBadgeState(blockWifiOnly, ActiveNetworkTransport.WIFI)
        )
        assertEquals(
            HeaderNetworkBadgeState.MOBILE_DATA_CONNECTED,
            resolveHeaderNetworkBadgeState(blockWifiOnly, ActiveNetworkTransport.CELLULAR)
        )

        HeaderNetworkBadgeState.entries.forEach { state ->
            assertTrue(state.getCompactLabel(isEnglish = false).isNotBlank())
            assertTrue(state.getCompactLabel(isEnglish = true).isNotBlank())
        }
    }
}
