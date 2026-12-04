package com.example.rio_player.player

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

object EqualizerProfileIO {

    private const val TAG = "EqualizerProfileIO"
    const val FILE_EXTENSION = ".rioeq"
    private const val ENVELOPE_PREFIX = "RIOEQ1::"
    private const val MAGIC_SIGNATURE = "RIO_PLAYER_EQ_PROFILE"
    private const val FORMAT_VERSION = 2
    private const val MAX_IMPORT_BYTES = 64 * 1024

    fun buildSuggestedFileName(profileName: String): String {
        val sanitized = profileName
            .trim()
            .replace(Regex("[^a-zA-Z0-9áéíóúÁÉÍÓÚñÑ _-]"), "")
            .replace(Regex("\\s+"), "_")
            .take(40)
            .ifBlank { "Perfil_RioEQ" }
        return "$sanitized$FILE_EXTENSION"
    }

    fun encodeProfile(preset: EqualizerPreset, authorFallback: String? = null): String {
        val bandsArray = JSONArray()
        for (i in 0 until 5) {
            bandsArray.put(preset.bandLevels.getOrElse(i) { 0 }.coerceIn(-1500, 1500).toInt())
        }

        val resolvedAuthor = preset.author?.trim()?.takeIf { it.isNotEmpty() }
            ?: authorFallback?.trim()?.takeIf { it.isNotEmpty() }

        val json = JSONObject().apply {
            put("magic", MAGIC_SIGNATURE)
            put("formatVersion", FORMAT_VERSION)
            put("app", "Rio Player")
            put("name", preset.name.trim().ifBlank { "Perfil RioEQ" })
            if (resolvedAuthor != null) {
                put("author", resolvedAuthor)
            }
            put("bands", bandsArray)
            put("bassBoost", (preset.bassBoostLevel ?: 0).coerceIn(0, 1000).toInt())
            put("isMono", preset.isMono ?: false)
            put("channelBalance", (preset.channelBalance ?: 0f).coerceIn(-1f, 1f).toDouble())
            put("mirrorBothEars", preset.mirrorBalanceToBothEars ?: false)
            put("exportedAt", System.currentTimeMillis())
        }

        val encoded = Base64.encodeToString(
            json.toString().toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP
        )
        return "$ENVELOPE_PREFIX$encoded"
    }

    fun decodeProfile(rawContent: String): EqualizerPreset? {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return null

        val jsonString = when {
            trimmed.startsWith(ENVELOPE_PREFIX) -> {
                val payload = trimmed.removePrefix(ENVELOPE_PREFIX).trim()
                try {
                    String(
                        Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP),
                        Charsets.UTF_8
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Invalid RIOEQ base64 payload", e)
                    return null
                }
            }
            trimmed.startsWith("{") -> trimmed
            else -> return null
        }

        return try {
            val obj = JSONObject(jsonString)
            if (obj.optString("magic", "") != MAGIC_SIGNATURE) {
                return null
            }
            val name = obj.optString("name", "").trim().ifBlank { "Perfil Importado" }
            val bandsArray = obj.optJSONArray("bands") ?: return null
            if (bandsArray.length() < 5) return null

            val bands = List(5) { idx ->
                bandsArray.optInt(idx, 0).coerceIn(-1500, 1500).toShort()
            }
            val bassBoost = obj.optInt("bassBoost", 0).coerceIn(0, 1000).toShort()
            val author = obj.optString("author", "").trim().takeIf { it.isNotEmpty() }
            val isMono = obj.optBoolean("isMono", false)
            val channelBalance = obj.optDouble("channelBalance", 0.0).toFloat().coerceIn(-1f, 1f)
            val mirrorBothEars = obj.optBoolean("mirrorBothEars", false)

            EqualizerPreset(
                name = name,
                bandLevels = bands,
                bassBoostLevel = bassBoost,
                isCustom = true,
                author = author,
                isMono = isMono,
                channelBalance = channelBalance,
                mirrorBalanceToBothEars = mirrorBothEars
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed decoding .rioeq JSON", e)
            null
        }
    }

    fun readProfileFromUri(context: Context, uri: Uri): EqualizerPreset? {
        return try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_IMPORT_BYTES) {
                        return null
                    }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return null

            val text = String(rawBytes, Charsets.UTF_8)
            decodeProfile(text)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read .rioeq from URI: $uri", e)
            null
        }
    }

    fun exportProfileToUri(
        context: Context,
        uri: Uri,
        preset: EqualizerPreset,
        authorFallback: String? = null
    ): Boolean {
        return try {
            val content = encodeProfile(preset, authorFallback)
            context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                output.write(content.toByteArray(Charsets.UTF_8))
                output.flush()
            } ?: return false
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed exporting .rioeq to URI", e)
            false
        }
    }

    fun shareProfile(
        context: Context,
        preset: EqualizerPreset,
        authorFallback: String? = null
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "eq_profiles").apply {
                if (!exists()) mkdirs()
            }
            // Clean old cached share files so cache stays tidy
            dir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 24 * 60 * 60 * 1000L) {
                    old.delete()
                }
            }

            val fileName = buildSuggestedFileName(preset.name)
            val file = File(dir, fileName)
            file.writeText(encodeProfile(preset, authorFallback), Charsets.UTF_8)

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Perfil EQ de Rio Player: ${preset.name}")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Perfil de ecualizador \"${preset.name}\" para Rio Player ($fileName). Ábrelo con Rio Player para importarlo."
                )
                clipData = ClipData.newRawUri(fileName, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Compartir perfil \"${preset.name}\"")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed sharing .rioeq profile", e)
            false
        }
    }
}
