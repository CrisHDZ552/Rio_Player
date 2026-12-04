package com.example.rio_player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkUsageManagerTest {

    @Test
    fun defaultSettingsAllowBothWifiAndMobileData() {
        val settings = NetworkUsageSettings()
        assertFalse(settings.isAllNetworkBlocked)
        assertFalse(settings.hasAnyRestriction)

        assertTrue(evaluateNetworkPolicy(settings, ActiveNetworkTransport.WIFI) is NetworkAccessDecision.Allowed)
        assertTrue(evaluateNetworkPolicy(settings, ActiveNetworkTransport.CELLULAR) is NetworkAccessDecision.Allowed)
        assertTrue(evaluateNetworkPolicy(settings, ActiveNetworkTransport.OTHER) is NetworkAccessDecision.Allowed)
        assertTrue(evaluateNetworkPolicy(settings, ActiveNetworkTransport.NONE) is NetworkAccessDecision.Allowed)
    }

    @Test
    fun blockingMobileDataBlocksCellularOnlyAndAllowsWifi() {
        val settings = NetworkUsageSettings(blockMobileData = true, blockWifi = false)
        assertFalse(settings.isAllNetworkBlocked)
        assertTrue(settings.hasAnyRestriction)

        val cellular = evaluateNetworkPolicy(settings, ActiveNetworkTransport.CELLULAR)
        assertTrue(cellular is NetworkAccessDecision.Blocked)
        assertEquals(NetworkBlockReason.MOBILE_DATA_BLOCKED, (cellular as NetworkAccessDecision.Blocked).reason)

        assertTrue(evaluateNetworkPolicy(settings, ActiveNetworkTransport.WIFI) is NetworkAccessDecision.Allowed)
        assertTrue(evaluateNetworkPolicy(settings, ActiveNetworkTransport.OTHER) is NetworkAccessDecision.Allowed)
    }

    @Test
    fun blockingWifiBlocksWifiOnlyAndAllowsCellular() {
        val settings = NetworkUsageSettings(blockMobileData = false, blockWifi = true)
        assertFalse(settings.isAllNetworkBlocked)
        assertTrue(settings.hasAnyRestriction)

        val wifi = evaluateNetworkPolicy(settings, ActiveNetworkTransport.WIFI)
        assertTrue(wifi is NetworkAccessDecision.Blocked)
        assertEquals(NetworkBlockReason.WIFI_BLOCKED, (wifi as NetworkAccessDecision.Blocked).reason)

        assertTrue(evaluateNetworkPolicy(settings, ActiveNetworkTransport.CELLULAR) is NetworkAccessDecision.Allowed)
    }

    @Test
    fun blockingBothDisablesAllNetworkTransports() {
        val settings = NetworkUsageSettings(blockMobileData = true, blockWifi = true)
        assertTrue(settings.isAllNetworkBlocked)
        assertTrue(settings.hasAnyRestriction)

        ActiveNetworkTransport.entries.forEach { transport ->
            val decision = evaluateNetworkPolicy(settings, transport)
            assertTrue("Expected blocked for $transport", decision is NetworkAccessDecision.Blocked)
            assertEquals(NetworkBlockReason.ALL_NETWORK_BLOCKED, (decision as NetworkAccessDecision.Blocked).reason)
        }
    }

    @Test
    fun blockedMessagesAreLocalizedInSpanishAndEnglish() {
        val esMobile = NetworkUsageManager.getBlockedMessage(NetworkBlockReason.MOBILE_DATA_BLOCKED, isEnglish = false)
        val enMobile = NetworkUsageManager.getBlockedMessage(NetworkBlockReason.MOBILE_DATA_BLOCKED, isEnglish = true)
        assertTrue(esMobile.contains("datos móviles", ignoreCase = true))
        assertTrue(enMobile.contains("mobile data", ignoreCase = true))

        val esWifi = NetworkUsageManager.getBlockedMessage(NetworkBlockReason.WIFI_BLOCKED, isEnglish = false)
        val enWifi = NetworkUsageManager.getBlockedMessage(NetworkBlockReason.WIFI_BLOCKED, isEnglish = true)
        assertTrue(esWifi.contains("Wi-Fi"))
        assertTrue(enWifi.contains("Wi-Fi"))

        val esAll = NetworkUsageManager.getBlockedMessage(NetworkBlockReason.ALL_NETWORK_BLOCKED, isEnglish = false)
        val enAll = NetworkUsageManager.getBlockedMessage(NetworkBlockReason.ALL_NETWORK_BLOCKED, isEnglish = true)
        assertTrue(esAll.contains("desactivado", ignoreCase = true))
        assertTrue(enAll.contains("disabled", ignoreCase = true))
    }
}
