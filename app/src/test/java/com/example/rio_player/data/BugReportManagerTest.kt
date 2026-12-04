package com.example.rio_player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BugReportManagerTest {

    @Test
    fun defaultDeveloperTelegramIsConfigured() {
        val target = BugReportManager.resolveTelegramTarget()
        assertTrue(target.isConfigured)
        assertEquals("@leongarcia119", target.displayHandle)
        assertEquals("leongarcia119", target.username)
        assertEquals("https://t.me/leongarcia119", target.webUrl)
        assertEquals("tg://resolve?domain=leongarcia119", target.deepLinkUrl)
        assertTrue(target.supportsPrefilledText)
    }

    @Test
    fun resolveTelegramTargetHandlesUnconfiguredPlaceholders() {
        val placeholders = listOf(
            "",
            "   ",
            "TU_USUARIO_TELEGRAM",
            "@TU_USUARIO_TELEGRAM",
            "https://t.me/TU_USUARIO_TELEGRAM"
        )
        placeholders.forEach { raw ->
            val target = BugReportManager.resolveTelegramTarget(raw)
            assertFalse("Expected unconfigured for '$raw'", target.isConfigured)
            assertNull(target.username)
        }
    }

    @Test
    fun resolveTelegramTargetParsesUsernamesAndUrls() {
        val inputs = listOf(
            "KrisDev_99",
            "@KrisDev_99",
            "https://t.me/KrisDev_99",
            "http://t.me/KrisDev_99?start=bug",
            "t.me/KrisDev_99/",
            "https://telegram.me/KrisDev_99",
            "tg://resolve?domain=KrisDev_99"
        )
        inputs.forEach { raw ->
            val target = BugReportManager.resolveTelegramTarget(raw)
            assertTrue("Expected configured for '$raw'", target.isConfigured)
            assertEquals("@KrisDev_99", target.displayHandle)
            assertEquals("KrisDev_99", target.username)
            assertEquals("https://t.me/KrisDev_99", target.webUrl)
            assertEquals("tg://resolve?domain=KrisDev_99", target.deepLinkUrl)
            assertTrue(target.supportsPrefilledText)
        }
    }

    @Test
    fun resolveTelegramTargetParsesInviteLinks() {
        val plusLink = BugReportManager.resolveTelegramTarget("https://t.me/+AbCdEf12345")
        assertTrue(plusLink.isConfigured)
        assertNull(plusLink.username)
        assertEquals("https://t.me/+AbCdEf12345", plusLink.webUrl)
        assertNull(plusLink.deepLinkUrl)
        assertFalse(plusLink.supportsPrefilledText)

        val joinchat = BugReportManager.resolveTelegramTarget("t.me/joinchat/XYZ987")
        assertTrue(joinchat.isConfigured)
        assertNull(joinchat.username)
        assertEquals("https://t.me/joinchat/XYZ987", joinchat.webUrl)
        assertFalse(joinchat.supportsPrefilledText)
    }

    @Test
    fun buildTelegramPrefilledUrisEncodesSpacesAndTruncatesLongReports() {
        val target = BugReportManager.resolveTelegramTarget("@KrisDev")
        val (deepLink, webLink) = BugReportManager.buildTelegramPrefilledUris(
            target = target,
            fullReportText = "Hola Kris error de audio"
        )
        assertNotNull(deepLink)
        assertTrue(deepLink!!.startsWith("tg://resolve?domain=KrisDev&text="))
        assertTrue(deepLink.contains("Hola%20Kris%20error%20de%20audio"))
        assertFalse("Spaces should use %20 instead of +", deepLink.contains("+"))
        assertTrue(webLink.startsWith("https://t.me/KrisDev?text="))

        // Long report gets compactly truncated with clipboard hint
        val longReport = "X".repeat(3000)
        val (longDeepLink, _) = BugReportManager.buildTelegramPrefilledUris(target, longReport)
        assertNotNull(longDeepLink)
        assertTrue(longDeepLink!!.contains("portapapeles"))
    }

    @Test
    fun problemTriggerEvaluatorHandlesRepeatedWarningsCriticalAndCooldowns() {
        val evaluator = BugProblemTriggerEvaluator(
            repeatedErrorWindowMs = 60_000L,
            repeatedErrorsTriggerCount = 2,
            dismissCooldownMs = 30_000L,
            criticalDedupeCooldownMs = 15_000L
        )

        // Single warning does not interrupt with full dialog
        assertFalse(
            evaluator.onProblemRecorded(
                severity = ProblemSeverity.INFO_WARNING,
                nowMs = 1_000L,
                autoDetectEnabled = true,
                isPromptCurrentlyVisible = false
            )
        )
        // Second warning inside window triggers auto-prompt
        assertTrue(
            evaluator.onProblemRecorded(
                severity = ProblemSeverity.INFO_WARNING,
                nowMs = 20_000L,
                autoDetectEnabled = true,
                isPromptCurrentlyVisible = false
            )
        )

        // User dismisses -> cooldown suppresses warnings
        evaluator.markPromptDismissed(nowMs = 25_000L)
        assertFalse(
            evaluator.onProblemRecorded(
                severity = ProblemSeverity.INFO_WARNING,
                nowMs = 30_000L,
                autoDetectEnabled = true,
                isPromptCurrentlyVisible = false
            )
        )
        assertFalse(
            evaluator.onProblemRecorded(
                severity = ProblemSeverity.INFO_WARNING,
                nowMs = 40_000L,
                autoDetectEnabled = true,
                isPromptCurrentlyVisible = false
            )
        )

        // Critical problem triggers immediately once dedupe window passes
        assertTrue(
            evaluator.onProblemRecorded(
                severity = ProblemSeverity.CRITICAL,
                nowMs = 41_000L,
                autoDetectEnabled = true,
                isPromptCurrentlyVisible = false
            )
        )
        // Immediate duplicate critical error is deduped
        assertFalse(
            evaluator.onProblemRecorded(
                severity = ProblemSeverity.CRITICAL,
                nowMs = 45_000L,
                autoDetectEnabled = true,
                isPromptCurrentlyVisible = false
            )
        )
        // Auto-detect disabled suppresses prompts
        assertFalse(
            evaluator.onProblemRecorded(
                severity = ProblemSeverity.CRITICAL,
                nowMs = 90_000L,
                autoDetectEnabled = false,
                isPromptCurrentlyVisible = false
            )
        )
    }

    @Test
    fun formatDiagnosticReportContainsTechnicalDetailsWhenEnabledAndOmitsWhenDisabled() {
        val env = DiagnosticEnvironmentSnapshot(
            appVersionName = "0.2.7",
            appVersionCode = 21L,
            androidRelease = "15",
            androidSdkInt = 35,
            deviceManufacturer = "Google",
            deviceModel = "Pixel 9",
            activeThemeName = "KRIX_OTTER_BLUE",
            activeLanguage = "SPANISH",
            heapUsedMb = 64L,
            heapMaxMb = 256L,
            isOptimizedMode = false,
            targetFpsLimit = 60,
            currentScreen = "FullPlayer"
        )
        val detected = DetectedProblem(
            category = ProblemCategory.PLAYBACK_ERROR,
            severity = ProblemSeverity.INFO_WARNING,
            titleEs = "Error de reproducción",
            titleEn = "Playback error",
            summaryEs = "Fallo de codec MP3",
            summaryEn = "MP3 codec failure",
            technicalDetails = "PlaybackException: ERROR_CODE_DECODING_FAILED"
        )

        val fullReportEs = BugReportManager.formatDiagnosticReport(
            category = ProblemCategory.PLAYBACK_ERROR,
            userDescription = "Se trabó al cambiar pista",
            detectedProblem = detected,
            includeTechnicalDetails = true,
            environment = env,
            isEnglish = false
        )
        assertTrue(fullReportEs.contains("Reporte de Fallo"))
        assertTrue(fullReportEs.contains("Se trabó al cambiar pista"))
        assertTrue(fullReportEs.contains("Rio Player v0.2.7"))
        assertTrue(fullReportEs.contains("ERROR_CODE_DECODING_FAILED"))

        val minimalReportEn = BugReportManager.formatDiagnosticReport(
            category = ProblemCategory.USER_MANUAL,
            userDescription = "Minor UI glitch",
            detectedProblem = null,
            includeTechnicalDetails = false,
            environment = env,
            isEnglish = true
        )
        assertTrue(minimalReportEn.contains("Bug Report"))
        assertTrue(minimalReportEn.contains("Minor UI glitch"))
        assertFalse(minimalReportEn.contains("Pixel 9"))
    }

    @Test
    fun historicalCrashCandidateSelectsNewestUnseenCrashAndDeduplicatesJavaCrash() {
        val exits = listOf(
            HistoricalExitSummary(
                timestampMs = 10_000L,
                kind = HistoricalCrashKind.ANR,
                description = "Old ANR before baseline"
            ),
            HistoricalExitSummary(
                timestampMs = 50_000L,
                kind = HistoricalCrashKind.NATIVE_CRASH,
                description = "SIGSEGV in audio decoder"
            ),
            HistoricalExitSummary(
                timestampMs = 70_000L,
                kind = HistoricalCrashKind.JAVA_CRASH,
                description = "NullPointerException"
            )
        )

        // First-run uninitialized watermark (0) must NOT trigger on ancient crashes
        assertNull(
            resolveHistoricalCrashCandidate(
                exits = exits,
                lastSeenExitTsMs = 0L
            )
        )

        // After watermark 20_000, selects newest crash (70_000)
        val newest = resolveHistoricalCrashCandidate(
            exits = exits,
            lastSeenExitTsMs = 20_000L
        )
        assertNotNull(newest)
        assertEquals(70_000L, newest?.timestampMs)
        assertEquals(HistoricalCrashKind.JAVA_CRASH, newest?.kind)

        // When Java crash at ~69_000 was already captured by UncaughtExceptionHandler, deduplicates it
        // and surfaces the earlier unseen native crash at 50_000 instead
        val deduped = resolveHistoricalCrashCandidate(
            exits = exits,
            lastSeenExitTsMs = 20_000L,
            pendingJavaCrashTsMs = 69_500L
        )
        assertNotNull(deduped)
        assertEquals(50_000L, deduped?.timestampMs)
        assertEquals(HistoricalCrashKind.NATIVE_CRASH, deduped?.kind)

        // When watermark is already past all exits, returns null
        assertNull(
            resolveHistoricalCrashCandidate(
                exits = exits,
                lastSeenExitTsMs = 70_000L
            )
        )
    }
}
