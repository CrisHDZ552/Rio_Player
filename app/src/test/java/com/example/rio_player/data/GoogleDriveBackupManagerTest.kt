package com.example.rio_player.data

import com.google.android.gms.common.api.CommonStatusCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleDriveBackupManagerTest {

    @Test
    fun formatsBackupSizesReadably() {
        assertEquals("0 KB", formatBackupSize(0L))
        assertEquals("1 KB", formatBackupSize(512L))
        assertEquals("48 KB", formatBackupSize(48L * 1024L))
        assertEquals("1.5 MB", formatBackupSize((1.5 * 1024.0 * 1024.0).toLong()))
    }

    @Test
    fun sanitizesAvatarFileExtensionsSafely() {
        assertEquals("gif", sanitizeAvatarExtension("/data/user/0/app/files/avatars/a.gif"))
        assertEquals("gif", sanitizeAvatarExtension("AVATAR.GIF"))
        assertEquals("gif", sanitizeAvatarExtension("gif"))
        assertEquals("webp", sanitizeAvatarExtension("webp"))
        assertEquals("webp", sanitizeAvatarExtension("/data/user/0/app/files/avatars/a.webp"))
        assertEquals("webp", sanitizeAvatarExtension(null))
        assertEquals("webp", sanitizeAvatarExtension("something.exe"))
    }

    @Test
    fun buildsValidAppDataDriveQueryUrl() {
        val url = buildDriveAppDataListUrl(GoogleDriveBackupManager.BACKUP_JSON_FILE_NAME)
        assertTrue(url.startsWith("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder"))
        assertTrue(url.contains("rio_player_backup_v1.json"))
        assertTrue(url.contains("trashed"))
        assertTrue(url.contains("modifiedTime"))
    }

    @Test
    fun buildsMultipartRelatedPayloadWithMetadataAndBinaryBody() {
        val metadata = """{"name":"rio_player_backup_v1.json","parents":["appDataFolder"]}"""
        val body = """{"schemaVersion":1}""".toByteArray(Charsets.UTF_8)
        val payload = buildDriveMultipartPayload(
            metadataJson = metadata,
            contentType = "application/json",
            bodyBytes = body,
            boundary = "test_boundary"
        )
        val text = String(payload, Charsets.UTF_8)
        assertTrue(text.startsWith("--test_boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"))
        assertTrue(text.contains(metadata))
        assertTrue(text.contains("Content-Type: application/json\r\n\r\n{\"schemaVersion\":1}"))
        assertTrue(text.endsWith("\r\n--test_boundary--\r\n"))
    }

    @Test
    fun mapsGoogleAuthErrorCodesInSpanishAndEnglish() {
        val devErrEs = mapGoogleAuthErrorMessage(CommonStatusCodes.DEVELOPER_ERROR, null, isEnglish = false)
        val devErrEn = mapGoogleAuthErrorMessage(CommonStatusCodes.DEVELOPER_ERROR, null, isEnglish = true)
        assertFalse(devErrEs.contains("SHA-1", ignoreCase = true))
        assertFalse(devErrEs.contains("Cloud Console", ignoreCase = true))
        assertFalse(devErrEs.contains("com.krix.rioplayer", ignoreCase = true))
        assertFalse(devErrEn.contains("SHA-1", ignoreCase = true))
        assertTrue(devErrEs.contains("Google", ignoreCase = true))
        assertTrue(devErrEn.contains("Google", ignoreCase = true))

        val cancelEs = mapGoogleAuthErrorMessage(CommonStatusCodes.CANCELED, null, isEnglish = false)
        val cancelEn = mapGoogleAuthErrorMessage(CommonStatusCodes.CANCELED, null, isEnglish = true)
        assertEquals("Se canceló la vinculación con Google.", cancelEs)
        assertEquals("Google sign-in was cancelled.", cancelEn)

        val netEs = mapGoogleAuthErrorMessage(CommonStatusCodes.NETWORK_ERROR, null, isEnglish = false)
        assertFalse(netEs.isBlank())
        assertFalse(netEs.contains("SHA-1", ignoreCase = true))
    }

    @Test
    fun formatsSha1DigestBytesAsUppercaseColonHex() {
        val bytes = byteArrayOf(0xDB.toByte(), 0x5D, 0x90.toByte(), 0x0A, 0xFF.toByte())
        assertEquals("DB:5D:90:0A:FF", formatCertSha1ColonHex(bytes))
    }

    @Test
    fun cloudReminderShowsOnlyFirstThreeEntriesUnlessDismissedOrLinkedOrOffline() {
        // First 3 entries (counts 0, 1, 2) while unlinked and online
        assertTrue(shouldShowCloudBackupReminderPrompt(isGoogleLinked = false, neverRemind = false, shownCount = 0, isOnlineAndAllowed = true))
        assertTrue(shouldShowCloudBackupReminderPrompt(isGoogleLinked = false, neverRemind = false, shownCount = 1, isOnlineAndAllowed = true))
        assertTrue(shouldShowCloudBackupReminderPrompt(isGoogleLinked = false, neverRemind = false, shownCount = 2, isOnlineAndAllowed = true))

        // 4th entry and beyond: never shows
        assertFalse(shouldShowCloudBackupReminderPrompt(isGoogleLinked = false, neverRemind = false, shownCount = 3, isOnlineAndAllowed = true))
        assertFalse(shouldShowCloudBackupReminderPrompt(isGoogleLinked = false, neverRemind = false, shownCount = 10, isOnlineAndAllowed = true))

        // "Never remind" button immediately stops prompts even on entry 1 or 2
        assertFalse(shouldShowCloudBackupReminderPrompt(isGoogleLinked = false, neverRemind = true, shownCount = 0, isOnlineAndAllowed = true))
        assertFalse(shouldShowCloudBackupReminderPrompt(isGoogleLinked = false, neverRemind = true, shownCount = 1, isOnlineAndAllowed = true))

        // Already linked or offline: never shows
        assertFalse(shouldShowCloudBackupReminderPrompt(isGoogleLinked = true, neverRemind = false, shownCount = 0, isOnlineAndAllowed = true))
        assertFalse(shouldShowCloudBackupReminderPrompt(isGoogleLinked = false, neverRemind = false, shownCount = 0, isOnlineAndAllowed = false))
    }

    @Test
    fun silentAutoBackupRespectsConnectionPolicyToggleAndCooldowns() {
        val now = 1_000_000L

        // Requires linked + enabled + online
        assertFalse(shouldRunSilentAutoBackup(false, true, true, GoogleAutoBackupTrigger.APP_OPEN, 0L, now))
        assertFalse(shouldRunSilentAutoBackup(true, false, true, GoogleAutoBackupTrigger.APP_OPEN, 0L, now))
        assertFalse(shouldRunSilentAutoBackup(true, true, false, GoogleAutoBackupTrigger.APP_OPEN, 0L, now))
        assertFalse(shouldRunSilentAutoBackup(true, true, false, GoogleAutoBackupTrigger.APP_CLOSE, 0L, now))

        // First backup runs immediately when online
        assertTrue(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_OPEN, 0L, now))
        assertTrue(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_CLOSE, 0L, now))

        // Open cooldown (2 min)
        assertFalse(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_OPEN, now - 60_000L, now))
        assertTrue(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_OPEN, now - AUTO_BACKUP_OPEN_MIN_INTERVAL_MS, now))

        // Close cooldown (45 s)
        assertFalse(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_CLOSE, now - 20_000L, now))
        assertTrue(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_CLOSE, now - AUTO_BACKUP_CLOSE_MIN_INTERVAL_MS, now))

        // ASK and MANUAL modes never run silent overwrite automatically
        assertFalse(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_OPEN, 0L, now, GoogleSyncControlMode.ASK))
        assertFalse(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_CLOSE, 0L, now, GoogleSyncControlMode.ASK))
        assertFalse(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_OPEN, 0L, now, GoogleSyncControlMode.MANUAL))
        assertFalse(shouldRunSilentAutoBackup(true, true, true, GoogleAutoBackupTrigger.APP_CLOSE, 0L, now, GoogleSyncControlMode.MANUAL))
    }

    @Test
    fun syncControlModesAndRemoteConflictTimestampDetectionWork() {
        assertEquals(GoogleSyncControlMode.AUTO, GoogleSyncControlMode.fromCode(null))
        assertEquals(GoogleSyncControlMode.AUTO, GoogleSyncControlMode.fromCode("unknown"))
        assertEquals(GoogleSyncControlMode.ASK, GoogleSyncControlMode.fromCode("ask"))
        assertEquals(GoogleSyncControlMode.MANUAL, GoogleSyncControlMode.fromCode("MANUAL"))

        val parsed = parseIso8601ToEpochMs("2026-12-04T19:18:22.000Z")
        assertTrue(parsed > 0L)
        assertEquals(0L, parseIso8601ToEpochMs("not-a-date"))

        // Remote newer than local beyond 15s tolerance -> true (triggers Save vs Load choice)
        assertTrue(isRemoteBackupSignificantlyNewer(remoteModifiedEpochMs = parsed, localLastBackupEpochMs = 0L))
        assertTrue(isRemoteBackupSignificantlyNewer(remoteModifiedEpochMs = parsed, localLastBackupEpochMs = parsed - 60_000L))
        // Within tolerance or older -> false
        assertFalse(isRemoteBackupSignificantlyNewer(remoteModifiedEpochMs = parsed, localLastBackupEpochMs = parsed - 5_000L))
        assertFalse(isRemoteBackupSignificantlyNewer(remoteModifiedEpochMs = parsed, localLastBackupEpochMs = parsed + 30_000L))
        assertFalse(isRemoteBackupSignificantlyNewer(remoteModifiedEpochMs = 0L, localLastBackupEpochMs = 0L))
    }

    @Test
    fun detectsHttp401UnauthorizedAndFormatsBilingualRecoveryMessage() {
        assertTrue(isDriveUnauthorizedStatus(401))
        assertFalse(isDriveUnauthorizedStatus(200))
        assertFalse(isDriveUnauthorizedStatus(403))
        assertFalse(isDriveUnauthorizedStatus(404))
        assertFalse(isDriveUnauthorizedStatus(500))

        val esMsg = mapDriveUnauthorizedMessage(isEnglish = false)
        val enMsg = mapDriveUnauthorizedMessage(isEnglish = true)
        assertTrue(esMsg.contains("Google", ignoreCase = true))
        assertTrue(enMsg.contains("Google", ignoreCase = true))
        assertFalse(esMsg == enMsg)
    }
}
