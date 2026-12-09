package com.example.rio_player.data

import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.coroutineContext

enum class MusicCatalogSource(
    val displayName: String,
    val badgeLabel: String
) {
    ALL("Todos", "MULTI"),
    DOWNLOADABLE("Solo Descargables", "MP3"),
    AUDIUS("Audius", "AUDIUS"),
    DEEZER("Deezer", "DEEZER"),
    ITUNES("iTunes", "ITUNES"),
    OPENVERSE("Openverse CC", "OPENVERSE"),
    ARCHIVE("Archive.org", "ARCHIVE"),
    YOUTUBE("YouTube", "YOUTUBE")
}

@Immutable
data class DownloadableTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSeconds: Int = 0,
    val durationText: String = "",
    val source: MusicCatalogSource,
    val streamOrPageUrl: String,
    val externalWebUrl: String? = null,
    val artworkUrl: String? = null,
    val genre: String? = null,
    val playCount: Long = 0L,
    val formatLabel: String = "MP3",
    val licenseLabel: String? = null,
    val canDownload: Boolean = true,
    val recommendationReason: String? = null,
    val isCollection: Boolean = false,
    val collectionId: String? = null
)

@Immutable
data class DownloadableCollection(
    val id: String,
    val title: String,
    val creator: String,
    val source: MusicCatalogSource,
    val artworkUrl: String? = null,
    val trackCount: Int = 0,
    val description: String = ""
)

enum class DownloadTaskStatus {
    QUEUED,
    DOWNLOADING,
    VERIFYING,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Immutable
data class DownloadQueueItem(
    val queueId: String,
    val track: DownloadableTrack,
    val targetFolder: String,
    val customTitle: String = track.title,
    val customArtist: String = track.artist,
    val status: DownloadTaskStatus = DownloadTaskStatus.QUEUED,
    val progress: Float = -1f,
    val statusMessage: String = "En cola...",
    val errorMessage: String? = null,
    val savedFileName: String? = null,
    val completedAtMs: Long? = null
)

data class ResolvedAudioStream(
    val url: String,
    val mimeType: String,
    val extension: String,
    val durationSeconds: Int? = null,
    val resolvedTitle: String? = null,
    val resolvedArtist: String? = null
)

data class DetectedAudioFormat(
    val mimeType: String,
    val extension: String
)

object DownloaderArtworkCache {
    private val bitmapCache = LruCache<String, ImageBitmap>(72)

    fun get(url: String?): ImageBitmap? {
        if (url.isNullOrBlank()) return null
        return bitmapCache.get(url)
    }

    suspend fun load(context: Context, url: String?): ImageBitmap? {
        if (url.isNullOrBlank()) return null
        bitmapCache.get(url)?.let { return it }
        if (NetworkUsageManager.checkNetworkAllowed(context) is NetworkAccessDecision.Blocked) {
            return null
        }
        return withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.setRequestProperty("User-Agent", MusicCatalogDownloaderEngine.USER_AGENT)
                conn.connectTimeout = 6000
                conn.readTimeout = 6000
                conn.instanceFollowRedirects = true
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.size < 64 || bytes.size > 3_500_000) return@withContext null

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 240) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                    ?: return@withContext null
                val imageBmp = bmp.asImageBitmap()
                bitmapCache.put(url, imageBmp)
                imageBmp
            } catch (_: Exception) {
                null
            } finally {
                conn?.disconnect()
            }
        }
    }
}

object MusicCatalogDownloaderEngine {

    private const val TAG = "MusicCatalogEngine"
    const val AUDIUS_APP_NAME = "RioPlayer"
    const val USER_AGENT = "RioPlayer/1.0 (Android Music Player)"

    @Volatile
    private var cachedAudiusHosts: List<String> = emptyList()

    @Volatile
    private var cachedAudiusHostsAtMs: Long = 0L

    private data class CachedPersonalizedResult(
        val cacheKey: String,
        val fetchedAtMs: Long,
        val tracks: List<DownloadableTrack>,
        val collections: List<DownloadableCollection>
    )

    @Volatile
    private var cachedPersonalizedFeed: CachedPersonalizedResult? = null

    fun invalidatePersonalizedCache() {
        cachedPersonalizedFeed = null
    }

    private fun encodeUrlParam(value: String): String {
        return try {
            URLEncoder.encode(value, "UTF-8").replace("+", "%20")
        } catch (_: Exception) {
            value.replace(" ", "%20")
        }
    }

    fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return ""
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            "%d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%d:%02d".format(mins, secs)
        }
    }

    fun parseDurationToSeconds(text: String): Int {
        if (text.isBlank()) return 180
        return try {
            val parts = text.split(":")
            when (parts.size) {
                2 -> {
                    val min = parts[0].trim().toIntOrNull() ?: 0
                    val sec = parts[1].trim().toIntOrNull() ?: 0
                    (min * 60 + sec).coerceAtLeast(10)
                }
                3 -> {
                    val hrs = parts[0].trim().toIntOrNull() ?: 0
                    val min = parts[1].trim().toIntOrNull() ?: 0
                    val sec = parts[2].trim().toIntOrNull() ?: 0
                    (hrs * 3600 + min * 60 + sec).coerceAtLeast(10)
                }
                else -> 180
            }
        } catch (_: Exception) {
            180
        }
    }

    fun formatPlayCount(count: Long): String {
        return when {
            count >= 1_000_000L -> "%.1fM".format(count / 1_000_000f)
            count >= 1_000L -> "%.1fK".format(count / 1_000f)
            count > 0L -> count.toString()
            else -> ""
        }
    }

    private suspend fun resolveAudiusHosts(): List<String> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (cachedAudiusHosts.isNotEmpty() && now - cachedAudiusHostsAtMs < 10 * 60_000L) {
            return@withContext cachedAudiusHosts
        }
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val hosts = mutableListOf<String>()
        var conn: HttpURLConnection? = null
        try {
            conn = URL("https://api.audius.co").openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = 3500
            conn.readTimeout = 3500
            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().readText()
                val dataArray = JSONObject(responseText).optJSONArray("data")
                if (dataArray != null) {
                    for (i in 0 until dataArray.length().coerceAtMost(2)) {
                        val host = dataArray.optString(i).trim().trimEnd('/')
                        if (host.startsWith("https://") && !hosts.contains(host)) {
                            hosts.add(host)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audius host discovery fallback: ${e.message}")
        } finally {
            conn?.disconnect()
        }

        val fallbacks = listOf(
            "https://api.audius.co",
            "https://discoveryprovider.audius.co"
        )
        for (fb in fallbacks) {
            if (hosts.size >= 3) break
            if (!hosts.contains(fb)) hosts.add(fb)
        }
        cachedAudiusHosts = hosts
        cachedAudiusHostsAtMs = now
        hosts
    }

    private fun httpGetJson(urlString: String, connectTimeoutMs: Int = 8000, readTimeoutMs: Int = 9000): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(urlString).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = connectTimeoutMs
            conn.readTimeout = readTimeoutMs
            conn.instanceFollowRedirects = true
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                conn.inputStream.bufferedReader().readText()
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "HTTP GET failed for $urlString: ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }

    // ==================== PARSERS (Pure & Unit-Testable) ====================

    internal fun parseAudiusTracksJson(jsonText: String, host: String, maxItems: Int = 30): List<DownloadableTrack> {
        val data = JSONObject(jsonText).optJSONArray("data") ?: return emptyList()
        val cleanHost = host.trimEnd('/')
        val results = mutableListOf<DownloadableTrack>()
        for (i in 0 until data.length().coerceAtMost(maxItems)) {
            val track = data.optJSONObject(i) ?: continue
            if (track.optBoolean("is_stream_gated", false)) continue
            if (!track.optBoolean("is_streamable", true)) continue

            val trackId = track.optString("id").trim()
            val title = track.optString("title").trim()
            if (trackId.isBlank() || title.isBlank()) continue

            val userObj = track.optJSONObject("user")
            val artistName = userObj?.optString("name")?.trim()
                ?.ifBlank { userObj.optString("handle").trim() }
                ?.ifBlank { "Artista" }
                ?: "Artista"
            val durationSec = track.optInt("duration", 0).coerceAtLeast(0)
            val artworkObj = track.optJSONObject("artwork")
            val artworkUrl = artworkObj?.optString("480x480")?.takeIf { it.startsWith("http") }
                ?: artworkObj?.optString("150x150")?.takeIf { it.startsWith("http") }
            val genre = track.optString("genre").trim().takeIf { it.isNotBlank() }
            val playCount = track.optLong("play_count", 0L).coerceAtLeast(0L)

            val streamUrl = "$cleanHost/v1/tracks/${encodeUrlParam(trackId)}/stream?app_name=$AUDIUS_APP_NAME"
            results.add(
                DownloadableTrack(
                    id = "audius_$trackId",
                    title = title,
                    artist = artistName,
                    album = genre ?: "Audius",
                    durationSeconds = durationSec,
                    durationText = formatDuration(durationSec),
                    source = MusicCatalogSource.AUDIUS,
                    streamOrPageUrl = streamUrl,
                    artworkUrl = artworkUrl,
                    genre = genre,
                    playCount = playCount,
                    formatLabel = "MP3 320k"
                )
            )
        }
        return results
    }

    internal fun parseAudiusPlaylistsJson(jsonText: String, maxItems: Int = 12): List<DownloadableCollection> {
        val data = JSONObject(jsonText).optJSONArray("data") ?: return emptyList()
        val results = mutableListOf<DownloadableCollection>()
        for (i in 0 until data.length().coerceAtMost(maxItems)) {
            val pl = data.optJSONObject(i) ?: continue
            val id = pl.optString("id").trim()
            val name = pl.optString("playlist_name").trim()
            if (id.isBlank() || name.isBlank()) continue

            val userObj = pl.optJSONObject("user")
            val creator = userObj?.optString("name")?.trim()
                ?.ifBlank { userObj.optString("handle").trim() }
                ?.ifBlank { "Curador Audius" }
                ?: "Curador Audius"
            val artworkObj = pl.optJSONObject("artwork")
            val artworkUrl = artworkObj?.optString("480x480")?.takeIf { it.startsWith("http") }
                ?: artworkObj?.optString("150x150")?.takeIf { it.startsWith("http") }
            val trackCount = pl.optInt("track_count", 0).coerceAtLeast(
                pl.optJSONArray("playlist_contents")?.length() ?: 0
            )
            val description = pl.optString("description").trim()
            results.add(
                DownloadableCollection(
                    id = id,
                    title = name,
                    creator = creator,
                    source = MusicCatalogSource.AUDIUS,
                    artworkUrl = artworkUrl,
                    trackCount = trackCount,
                    description = description
                )
            )
        }
        return results
    }

    internal fun parseOpenverseAudioJson(jsonText: String, maxItems: Int = 20): List<DownloadableTrack> {
        val resultsArr = JSONObject(jsonText).optJSONArray("results") ?: return emptyList()
        val items = mutableListOf<DownloadableTrack>()
        for (i in 0 until resultsArr.length().coerceAtMost(maxItems)) {
            val obj = resultsArr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            val directUrl = obj.optString("url").trim()
            if (id.isBlank() || title.isBlank() || !directUrl.startsWith("http")) continue

            val creator = obj.optString("creator").trim().ifBlank {
                obj.optString("source").trim().ifBlank { "Artista CC" }
            }
            val rawDuration = obj.optLong("duration", 0L)
            // Openverse returns duration in milliseconds (e.g., 185000 ms -> 185 s)
            val durationSec = when {
                rawDuration > 3600L -> (rawDuration / 1000L).toInt()
                rawDuration > 0L -> rawDuration.toInt()
                else -> 0
            }.coerceAtLeast(0)

            val filetype = obj.optString("filetype").trim().uppercase()
                .ifBlank { mimeToExtension(directUrl).uppercase() }
            val license = obj.optString("license").trim().uppercase().takeIf { it.isNotBlank() }
            val provider = obj.optString("provider").trim()
                .replaceFirstChar { it.uppercase() }
                .ifBlank { "Openverse" }
            val thumbnail = obj.optString("thumbnail").trim().takeIf { it.startsWith("http") }
            val genresArr = obj.optJSONArray("genres")
            val firstGenre = if (genresArr != null && genresArr.length() > 0) {
                genresArr.optString(0).trim().takeIf { it.isNotBlank() }
            } else null

            items.add(
                DownloadableTrack(
                    id = "openverse_$id",
                    title = title,
                    artist = creator,
                    album = provider,
                    durationSeconds = durationSec,
                    durationText = formatDuration(durationSec),
                    source = MusicCatalogSource.OPENVERSE,
                    streamOrPageUrl = directUrl,
                    artworkUrl = thumbnail,
                    genre = firstGenre ?: provider,
                    formatLabel = filetype.ifBlank { "MP3" },
                    licenseLabel = license?.let { "CC-$it" }
                )
            )
        }
        return items
    }

    internal fun parseArchiveSearchJson(jsonText: String, maxItems: Int = 20): List<DownloadableTrack> {
        val docs = JSONObject(jsonText)
            .optJSONObject("response")
            ?.optJSONArray("docs")
            ?: return emptyList()
        val results = mutableListOf<DownloadableTrack>()
        for (i in 0 until docs.length().coerceAtMost(maxItems)) {
            val doc = docs.optJSONObject(i) ?: continue
            val identifier = doc.optString("identifier").trim()
            val title = extractJsonStringField(doc, "title")
            val creator = extractJsonStringField(doc, "creator").ifBlank { "Internet Archive" }
            val downloads = doc.optLong("downloads", 0L).coerceAtLeast(0L)
            if (identifier.isBlank() || title.isBlank()) continue

            results.add(
                DownloadableTrack(
                    id = "archive_$identifier",
                    title = title,
                    artist = creator,
                    album = "Internet Archive",
                    durationSeconds = 0,
                    durationText = "Álbum / Audio",
                    source = MusicCatalogSource.ARCHIVE,
                    streamOrPageUrl = "https://archive.org/details/$identifier",
                    artworkUrl = "https://archive.org/services/img/${encodeUrlParam(identifier)}",
                    genre = "Archivo Libre",
                    playCount = downloads,
                    formatLabel = "MP3/OGG",
                    isCollection = true,
                    collectionId = identifier
                )
            )
        }
        return results
    }

    internal fun parseArchiveMetadataTracksJson(
        jsonText: String,
        identifier: String,
        fallbackAlbum: String = "Internet Archive",
        fallbackArtist: String = "Internet Archive"
    ): List<DownloadableTrack> {
        val root = JSONObject(jsonText)
        val metadata = root.optJSONObject("metadata")
        val albumTitle = metadata?.let { extractJsonStringField(it, "title") }?.ifBlank { fallbackAlbum } ?: fallbackAlbum
        val itemCreator = metadata?.let { extractJsonStringField(it, "creator") }?.ifBlank { fallbackArtist } ?: fallbackArtist
        val files = root.optJSONArray("files") ?: return emptyList()

        data class Candidate(
            val stem: String,
            val score: Int,
            val trackNumber: Int,
            val track: DownloadableTrack
        )

        val bestByStem = LinkedHashMap<String, Candidate>()
        val artworkUrl = "https://archive.org/services/img/${encodeUrlParam(identifier)}"

        for (i in 0 until files.length()) {
            val fileObj = files.optJSONObject(i) ?: continue
            if (fileObj.optString("private").equals("true", ignoreCase = true)) continue
            val name = fileObj.optString("name").trim()
            if (name.isBlank()) continue
            val lowerName = name.lowercase()
            val sizeBytes = fileObj.optString("size").toLongOrNull() ?: -1L
            if (sizeBytes in 0..16383) continue

            val format = fileObj.optString("format").lowercase()
            val (ext, baseScore) = when {
                lowerName.endsWith(".mp3") -> {
                    val bonus = when {
                        format.contains("vbr mp3") -> 35
                        format == "mp3" -> 32
                        format.contains("128kbps") -> 30
                        else -> 25
                    }
                    "MP3" to (100 + bonus)
                }
                lowerName.endsWith(".m4a") -> "M4A" to 92
                lowerName.endsWith(".ogg") -> "OGG" to 88
                lowerName.endsWith(".flac") -> "FLAC" to 72
                lowerName.endsWith(".wav") -> "WAV" to 60
                else -> continue
            }

            var score = baseScore
            if (lowerName.contains("sample") || lowerName.contains("preview")) score -= 25

            val durationSec = parseArchiveDurationSeconds(fileObj.optString("length")) ?: 0
            val trackNum = fileObj.optString("track")
                .substringBefore("/")
                .trim()
                .toIntOrNull() ?: (i + 1)

            val stem = name.substringAfterLast("/").substringBeforeLast(".").lowercase()
            val cleanTitle = fileObj.optString("title").trim().ifBlank {
                name.substringAfterLast("/")
                    .substringBeforeLast(".")
                    .replace("_", " ")
                    .trim()
            }
            val trackArtist = fileObj.optString("artist").trim()
                .ifBlank { fileObj.optString("creator").trim() }
                .ifBlank { itemCreator }

            val encodedPath = name.split("/").joinToString("/") { encodeUrlParam(it) }
            val downloadUrl = "https://archive.org/download/${encodeUrlParam(identifier)}/$encodedPath"

            val track = DownloadableTrack(
                id = "archive_${identifier}_$stem",
                title = cleanTitle.ifBlank { albumTitle },
                artist = trackArtist,
                album = albumTitle,
                durationSeconds = durationSec,
                durationText = formatDuration(durationSec),
                source = MusicCatalogSource.ARCHIVE,
                streamOrPageUrl = downloadUrl,
                artworkUrl = artworkUrl,
                genre = "Archive.org",
                formatLabel = ext
            )

            val existing = bestByStem[stem]
            if (existing == null || score > existing.score) {
                bestByStem[stem] = Candidate(stem, score, trackNum, track)
            }
        }

        return bestByStem.values
            .sortedBy { it.trackNumber }
            .map { it.track }
    }

    internal fun parseDeezerTracksJson(jsonText: String, maxItems: Int = 20): List<DownloadableTrack> {
        val data = JSONObject(jsonText).optJSONArray("data") ?: return emptyList()
        val results = mutableListOf<DownloadableTrack>()
        for (i in 0 until data.length().coerceAtMost(maxItems)) {
            val obj = data.optJSONObject(i) ?: continue
            val id = obj.optLong("id", 0L)
            val title = obj.optString("title").trim()
            val preview = obj.optString("preview").trim()
            if (id <= 0L || title.isBlank()) continue

            val artistName = obj.optJSONObject("artist")?.optString("name")?.trim()?.ifBlank { "Artista" } ?: "Artista"
            val albumObj = obj.optJSONObject("album")
            val albumTitle = albumObj?.optString("title")?.trim().orEmpty()
            val artwork = albumObj?.optString("cover_medium")?.takeIf { it.startsWith("http") }
                ?: albumObj?.optString("cover_big")?.takeIf { it.startsWith("http") }
            val durationSec = obj.optInt("duration", 0).coerceAtLeast(0)
            val webLink = obj.optString("link").trim().takeIf { it.startsWith("http") }
                ?: "https://www.deezer.com/track/$id"

            results.add(
                DownloadableTrack(
                    id = "deezer_$id",
                    title = title,
                    artist = artistName,
                    album = albumTitle,
                    durationSeconds = durationSec,
                    durationText = formatDuration(durationSec),
                    source = MusicCatalogSource.DEEZER,
                    streamOrPageUrl = preview.takeIf { it.startsWith("http") } ?: webLink,
                    externalWebUrl = webLink,
                    artworkUrl = artwork,
                    genre = "Catálogo Global",
                    formatLabel = "SOLO ONLINE",
                    canDownload = false
                )
            )
        }
        return results
    }

    internal fun parseItunesTracksJson(jsonText: String, maxItems: Int = 20): List<DownloadableTrack> {
        val arr = JSONObject(jsonText).optJSONArray("results") ?: return emptyList()
        val results = mutableListOf<DownloadableTrack>()
        for (i in 0 until arr.length().coerceAtMost(maxItems)) {
            val obj = arr.optJSONObject(i) ?: continue
            val trackId = obj.optLong("trackId", 0L)
            val title = obj.optString("trackName").trim()
            if (trackId <= 0L || title.isBlank()) continue

            val artist = obj.optString("artistName").trim().ifBlank { "Artista" }
            val album = obj.optString("collectionName").trim()
            val previewUrl = obj.optString("previewUrl").trim()
            val webUrl = obj.optString("trackViewUrl").trim().takeIf { it.startsWith("http") }
            val rawArt = obj.optString("artworkUrl100").trim()
            val highResArt = rawArt.takeIf { it.startsWith("http") }?.replace("100x100bb", "300x300bb")
            val durationSec = (obj.optLong("trackTimeMillis", 0L) / 1000L).toInt().coerceAtLeast(0)
            val genre = obj.optString("primaryGenreName").trim().takeIf { it.isNotBlank() }

            if (previewUrl.isBlank() && webUrl.isNullOrBlank()) continue
            results.add(
                DownloadableTrack(
                    id = "itunes_$trackId",
                    title = title,
                    artist = artist,
                    album = album,
                    durationSeconds = durationSec,
                    durationText = formatDuration(durationSec),
                    source = MusicCatalogSource.ITUNES,
                    streamOrPageUrl = previewUrl.takeIf { it.startsWith("http") } ?: webUrl!!,
                    externalWebUrl = webUrl ?: previewUrl,
                    artworkUrl = highResArt,
                    genre = genre,
                    formatLabel = "SOLO ONLINE",
                    canDownload = false
                )
            )
        }
        return results
    }

    fun isYouTubeUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.contains("youtube.com/") || lower.contains("youtu.be/") || lower.contains("music.youtube.com/")
    }

    suspend fun resolveYouTubeOEmbed(youtubeUrl: String): DownloadableTrack? = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext null
        }
        val clean = youtubeUrl.trim()
        if (!isYouTubeUrl(clean)) return@withContext null
        val oembedUrl = "https://www.youtube.com/oembed?url=${encodeUrlParam(clean)}&format=json"
        val body = httpGetJson(oembedUrl, connectTimeoutMs = 7000, readTimeoutMs = 8000) ?: return@withContext null
        runCatching {
            val obj = JSONObject(body)
            val title = obj.optString("title").trim().ifBlank { return@runCatching null }
            val author = obj.optString("author_name").trim().ifBlank { "YouTube" }
            val thumb = obj.optString("thumbnail_url").trim().takeIf { it.startsWith("http") }
            DownloadableTrack(
                id = "yt_${clean.hashCode()}",
                title = title,
                artist = author,
                album = "YouTube",
                durationSeconds = 0,
                durationText = "YouTube",
                source = MusicCatalogSource.YOUTUBE,
                streamOrPageUrl = clean,
                externalWebUrl = clean,
                artworkUrl = thumb,
                genre = "YouTube",
                formatLabel = "YOUTUBE ONLINE",
                canDownload = false
            )
        }.getOrNull()
    }

    suspend fun searchDeezerTracks(query: String, limit: Int = 20): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val apiUrl = "https://api.deezer.com/search?q=${encodeUrlParam(clean)}&limit=$limit"
        val body = httpGetJson(apiUrl, connectTimeoutMs = 7000, readTimeoutMs = 8000) ?: return@withContext emptyList()
        runCatching { parseDeezerTracksJson(body, limit) }.getOrDefault(emptyList())
    }

    suspend fun fetchDeezerChartTracks(limit: Int = 20): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val apiUrl = "https://api.deezer.com/chart/0/tracks?limit=$limit"
        val body = httpGetJson(apiUrl, connectTimeoutMs = 7000, readTimeoutMs = 8000) ?: return@withContext emptyList()
        runCatching { parseDeezerTracksJson(body, limit) }.getOrDefault(emptyList())
    }

    suspend fun searchItunesTracks(query: String, limit: Int = 20): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val apiUrl = "https://itunes.apple.com/search?term=${encodeUrlParam(clean)}&media=music&entity=song&limit=$limit"
        val body = httpGetJson(apiUrl, connectTimeoutMs = 7000, readTimeoutMs = 8000) ?: return@withContext emptyList()
        runCatching { parseItunesTracksJson(body, limit) }.getOrDefault(emptyList())
    }

    // ==================== LIVE NETWORK CATALOG QUERIES ====================

    suspend fun fetchAudiusTrending(
        genre: String? = null,
        underground: Boolean = false,
        time: String = "week",
        limit: Int = 25
    ): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val hosts = resolveAudiusHosts()
        for (host in hosts) {
            val apiUrl = if (underground) {
                "$host/v1/tracks/trending/underground?limit=$limit&app_name=$AUDIUS_APP_NAME"
            } else {
                buildString {
                    append("$host/v1/tracks/trending?time=${encodeUrlParam(time)}&limit=$limit&app_name=$AUDIUS_APP_NAME")
                    if (!genre.isNullOrBlank()) {
                        append("&genre=${encodeUrlParam(genre)}")
                    }
                }
            }
            val body = httpGetJson(apiUrl, connectTimeoutMs = 4500, readTimeoutMs = 5500) ?: continue
            val parsed = runCatching { parseAudiusTracksJson(body, host, limit) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return@withContext parsed
        }
        emptyList()
    }

    suspend fun fetchAudiusTrendingPlaylists(limit: Int = 10): List<DownloadableCollection> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val hosts = resolveAudiusHosts()
        for (host in hosts) {
            val apiUrl = "$host/v1/playlists/trending?time=week&limit=$limit&app_name=$AUDIUS_APP_NAME"
            val body = httpGetJson(apiUrl, connectTimeoutMs = 4500, readTimeoutMs = 5500) ?: continue
            val parsed = runCatching { parseAudiusPlaylistsJson(body, limit) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return@withContext parsed
        }
        emptyList()
    }

    suspend fun fetchAudiusPlaylistTracks(playlistId: String): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val hosts = resolveAudiusHosts()
        for (host in hosts) {
            val apiUrl = "$host/v1/playlists/${encodeUrlParam(playlistId)}/tracks?app_name=$AUDIUS_APP_NAME"
            val body = httpGetJson(apiUrl, connectTimeoutMs = 9000, readTimeoutMs = 10000) ?: continue
            val parsed = runCatching { parseAudiusTracksJson(body, host, maxItems = 50) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return@withContext parsed
        }
        emptyList()
    }

    suspend fun searchAudiusTracks(query: String, genre: String? = null, limit: Int = 25): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()
        val encodedQuery = encodeUrlParam(cleanQuery)
        val hosts = resolveAudiusHosts()

        for (host in hosts) {
            val apiUrl = buildString {
                append("$host/v1/tracks/search?query=$encodedQuery&limit=$limit&app_name=$AUDIUS_APP_NAME")
                if (!genre.isNullOrBlank()) {
                    append("&genre=${encodeUrlParam(genre)}")
                }
            }
            val body = httpGetJson(apiUrl, connectTimeoutMs = 4500, readTimeoutMs = 5500) ?: continue
            val parsed = runCatching { parseAudiusTracksJson(body, host, limit) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return@withContext parsed
        }
        emptyList()
    }

    suspend fun searchAudiusPlaylists(query: String, limit: Int = 8): List<DownloadableCollection> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()
        val hosts = resolveAudiusHosts()
        for (host in hosts) {
            val apiUrl = "$host/v1/playlists/search?query=${encodeUrlParam(cleanQuery)}&limit=$limit&app_name=$AUDIUS_APP_NAME"
            val body = httpGetJson(apiUrl, connectTimeoutMs = 4500, readTimeoutMs = 5500) ?: continue
            val parsed = runCatching { parseAudiusPlaylistsJson(body, limit) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return@withContext parsed
        }
        emptyList()
    }

    suspend fun searchOpenverseMusic(
        query: String,
        pageSize: Int = 20,
        fallbackQuery: String? = null
    ): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val candidates = buildList {
            val clean = query.trim()
            if (clean.isNotBlank()) add(clean)
            val fb = fallbackQuery?.trim()
            if (!fb.isNullOrBlank() && !fb.equals(clean, ignoreCase = true)) {
                add(fb)
            }
        }
        for (candidate in candidates) {
            val apiUrl = "https://api.openverse.org/v1/audio/?q=${encodeUrlParam(candidate)}&category=music&page_size=$pageSize&mature=false"
            val body = httpGetJson(apiUrl, connectTimeoutMs = 7000, readTimeoutMs = 8000) ?: continue
            val parsed = runCatching { parseOpenverseAudioJson(body, pageSize) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return@withContext parsed
        }
        emptyList()
    }

    suspend fun searchArchiveAudio(
        query: String,
        limit: Int = 18,
        fallbackQuery: String? = null
    ): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val queryCandidates = buildList {
            val clean = query.replace(Regex("[()\\[\\]{}:\"*?\\\\^~&/]"), " ").replace(Regex("\\s+"), " ").trim()
            if (clean.isNotBlank()) add(clean)
            val fb = fallbackQuery?.replace(Regex("[()\\[\\]{}:\"*?\\\\^~&/]"), " ")?.replace(Regex("\\s+"), " ")?.trim()
            if (!fb.isNullOrBlank() && !fb.equals(clean, ignoreCase = true)) {
                add(fb)
            }
        }
        for (sanitized in queryCandidates) {
            val encodedTerms = encodeUrlParam(sanitized)
            val searchUrls = listOf(
                "https://archive.org/advancedsearch.php?q=($encodedTerms)+AND+mediatype:(audio)+AND+(format:%22VBR%20MP3%22+OR+format:%22MP3%22+OR+format:%22Ogg%20Vorbis%22)&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=downloads&sort[]=downloads+desc&rows=$limit&page=1&output=json",
                "https://archive.org/advancedsearch.php?q=($encodedTerms)+AND+mediatype:(audio)&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=downloads&sort[]=downloads+desc&rows=$limit&page=1&output=json"
            )
            for (apiUrl in searchUrls) {
                val body = httpGetJson(apiUrl, connectTimeoutMs = 8000, readTimeoutMs = 9000) ?: continue
                val parsed = runCatching { parseArchiveSearchJson(body, limit) }.getOrDefault(emptyList())
                if (parsed.isNotEmpty()) return@withContext parsed
            }
        }
        emptyList()
    }

    /**
     * Merges and interleaves directly-downloadable tracks from Audius, Openverse CC, and Archive.org,
     * keeping only downloadable items and deduplicating by normalized title + artist.
     */
    internal fun mergeDownloadableTracks(
        audiusTracks: List<DownloadableTrack>,
        openverseTracks: List<DownloadableTrack>,
        archiveTracks: List<DownloadableTrack>,
        maxItems: Int = 30
    ): List<DownloadableTrack> {
        val a = audiusTracks.filter { it.canDownload }
        val o = openverseTracks.filter { it.canDownload }
        val r = archiveTracks.filter { it.canDownload }
        val merged = mutableListOf<DownloadableTrack>()
        val seenKeys = HashSet<String>()
        var ia = 0
        var io = 0
        var ir = 0

        fun addUnique(item: DownloadableTrack) {
            if (merged.size >= maxItems) return
            val key = "${DownloaderTasteProfileStore.normalizeToken(item.title)}|${DownloaderTasteProfileStore.normalizeToken(item.artist)}"
            if (seenKeys.add(key)) {
                merged.add(item)
            }
        }

        while (merged.size < maxItems && (ia < a.size || io < o.size || ir < r.size)) {
            if (ia < a.size) addUnique(a[ia++])
            if (io < o.size) addUnique(o[io++])
            if (io < o.size) addUnique(o[io++])
            if (ir < r.size) addUnique(r[ir++])
            if (ia < a.size) addUnique(a[ia++])
        }
        return merged
    }

    /**
     * Fetches directly-downloadable tracks for any discovery category (Tendencias, Underground, Electrónica,
     * Hip-Hop, Pop, Latin, Lo-Fi, Rock, R&B, House, EDM, OST, Clásica) by querying Audius (with a fast
     * timeout so dead/auth-gated hosts never stall the UI), Openverse CC, and Archive.org in parallel.
     */
    suspend fun fetchDownloadableCategoryFeed(
        audiusGenre: String? = null,
        underground: Boolean = false,
        openverseQuery: String,
        openverseFallbackQuery: String = "music",
        archiveQuery: String,
        audiusFallbackQuery: String? = null,
        limit: Int = 28
    ): List<DownloadableTrack> = coroutineScope {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@coroutineScope emptyList()
        }
        val audiusDef = async {
            withTimeoutOrNull(6500L) {
                val trending = fetchAudiusTrending(
                    genre = audiusGenre,
                    underground = underground,
                    limit = 16
                )
                if (trending.isNotEmpty()) {
                    trending
                } else if (!audiusFallbackQuery.isNullOrBlank()) {
                    searchAudiusTracks(audiusFallbackQuery, genre = audiusGenre, limit = 14)
                } else {
                    emptyList()
                }
            }.orEmpty()
        }
        val openverseDef = async {
            searchOpenverseMusic(
                query = openverseQuery,
                pageSize = 20,
                fallbackQuery = openverseFallbackQuery
            )
        }
        val archiveDef = async {
            searchArchiveAudio(
                query = archiveQuery,
                limit = 16,
                fallbackQuery = "music"
            )
        }

        mergeDownloadableTracks(
            audiusTracks = audiusDef.await(),
            openverseTracks = openverseDef.await(),
            archiveTracks = archiveDef.await(),
            maxItems = limit
        )
    }

    suspend fun fetchArchiveItemTracks(
        identifier: String,
        fallbackAlbum: String = "Internet Archive",
        fallbackArtist: String = "Internet Archive"
    ): List<DownloadableTrack> = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val metadataUrl = "https://archive.org/metadata/${encodeUrlParam(identifier)}"
        val body = httpGetJson(metadataUrl, connectTimeoutMs = 10000, readTimeoutMs = 10000) ?: return@withContext emptyList()
        runCatching {
            parseArchiveMetadataTracksJson(body, identifier, fallbackAlbum, fallbackArtist)
        }.getOrDefault(emptyList())
    }

    /**
     * Searches across all selected music catalogs in parallel (both directly downloadable open catalogs
     * AND mainstream online catalogs like Deezer & Apple iTunes so virtually any song is findable!).
     * When the same song appears in both a downloadable and online-only source, keeps the downloadable version.
     */
    suspend fun searchAcrossCatalogs(
        query: String,
        sourceFilter: MusicCatalogSource = MusicCatalogSource.ALL,
        genreFilter: String? = null
    ): List<DownloadableTrack> = coroutineScope {
        val includeDownloadable = sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DOWNLOADABLE
        val audiusDeferred = if (includeDownloadable || sourceFilter == MusicCatalogSource.AUDIUS) {
            async {
                if (sourceFilter == MusicCatalogSource.AUDIUS) {
                    searchAudiusTracks(query, genre = genreFilter, limit = 22)
                } else {
                    withTimeoutOrNull(6500L) {
                        searchAudiusTracks(query, genre = genreFilter, limit = 22)
                    }.orEmpty()
                }
            }
        } else null

        val openverseDeferred = if (includeDownloadable || sourceFilter == MusicCatalogSource.OPENVERSE) {
            async { searchOpenverseMusic(query, pageSize = 16) }
        } else null

        val archiveDeferred = if (includeDownloadable || sourceFilter == MusicCatalogSource.ARCHIVE) {
            async { searchArchiveAudio(query, limit = 14) }
        } else null

        val deezerDeferred = if (sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DEEZER) {
            async { searchDeezerTracks(query, limit = 20) }
        } else null

        val itunesDeferred = if (sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.ITUNES) {
            async { searchItunesTracks(query, limit = 16) }
        } else null

        val audiusList = audiusDeferred?.await().orEmpty()
        val openverseList = openverseDeferred?.await().orEmpty()
        val archiveList = archiveDeferred?.await().orEmpty()
        val deezerList = deezerDeferred?.await().orEmpty()
        val itunesList = itunesDeferred?.await().orEmpty()

        when (sourceFilter) {
            MusicCatalogSource.AUDIUS -> return@coroutineScope audiusList
            MusicCatalogSource.OPENVERSE -> return@coroutineScope openverseList
            MusicCatalogSource.ARCHIVE -> return@coroutineScope archiveList
            MusicCatalogSource.DEEZER -> return@coroutineScope deezerList
            MusicCatalogSource.ITUNES -> return@coroutineScope itunesList
            MusicCatalogSource.YOUTUBE -> return@coroutineScope emptyList()
            else -> Unit
        }

        // Interleave downloadable & mainstream online catalogs cleanly (preferring downloadable on duplicate title+artist)
        val merged = mutableListOf<DownloadableTrack>()
        val seenKeys = HashSet<String>()
        var ia = 0
        var idz = 0
        var iit = 0
        var io = 0
        var ir = 0

        fun addUnique(item: DownloadableTrack) {
            val dedupKey = "${DownloaderTasteProfileStore.normalizeToken(item.title)}|${DownloaderTasteProfileStore.normalizeToken(item.artist)}"
            if (seenKeys.add(dedupKey)) {
                merged.add(item)
            }
        }

        // First register downloadable tracks interleaved with mainstream Deezer/iTunes hits
        while (ia < audiusList.size || idz < deezerList.size || iit < itunesList.size || io < openverseList.size || ir < archiveList.size) {
            if (ia < audiusList.size) addUnique(audiusList[ia++])
            if (idz < deezerList.size) addUnique(deezerList[idz++])
            if (ia < audiusList.size) addUnique(audiusList[ia++])
            if (io < openverseList.size) addUnique(openverseList[io++])
            if (iit < itunesList.size) addUnique(itunesList[iit++])
            if (ir < archiveList.size) addUnique(archiveList[ir++])
        }
        merged
    }

    /**
     * Fetches a personalized "Para Ti" feed on Dispatchers.IO using the user's [RecommendationPlan],
     * fusing songs previously listened to in Rio Player + Playlist Online + downloader searches/downloads.
     * Queries both downloadable catalogs AND mainstream Deezer/iTunes so recommendations actually match
     * the exact artists and styles the user listens to!
     */
    suspend fun fetchPersonalizedRecommendations(
        plan: RecommendationPlan,
        tasteStore: DownloaderTasteProfileStore,
        sourceFilter: MusicCatalogSource = MusicCatalogSource.ALL,
        forceRefresh: Boolean = false
    ): Pair<List<DownloadableTrack>, List<DownloadableCollection>> = withContext(Dispatchers.IO) {
        val cacheKey = "${sourceFilter.name}|${plan.seedQueries.joinToString(",")}|${plan.preferredGenres.joinToString(",")}"
        val now = System.currentTimeMillis()
        val cached = cachedPersonalizedFeed
        if (!forceRefresh && cached != null && cached.cacheKey == cacheKey && (now - cached.fetchedAtMs) < 10 * 60_000L) {
            return@withContext cached.tracks to cached.collections
        }

        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext emptyList<DownloadableTrack>() to emptyList()
        }

        val (finalTracks, finalCollections) = coroutineScope {
            if (!plan.hasPersonalSignals) {
                val includeDownloadable = sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DOWNLOADABLE
                val audiusDef = if (includeDownloadable || sourceFilter == MusicCatalogSource.AUDIUS) {
                    async {
                        if (sourceFilter == MusicCatalogSource.AUDIUS) {
                            fetchAudiusTrending(limit = 18)
                        } else {
                            withTimeoutOrNull(6500L) { fetchAudiusTrending(limit = 18) }.orEmpty()
                        }
                    }
                } else null
                val deezerDef = if (sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DEEZER) {
                    async { fetchDeezerChartTracks(limit = 16) }
                } else null
                val openverseDef = if (includeDownloadable || sourceFilter == MusicCatalogSource.OPENVERSE) {
                    async { searchOpenverseMusic("pop", pageSize = 20, fallbackQuery = "music") }
                } else null
                val archiveDef = if (includeDownloadable || sourceFilter == MusicCatalogSource.ARCHIVE) {
                    async { searchArchiveAudio("popular music", limit = 18, fallbackQuery = "music") }
                } else null
                val itunesDef = if (sourceFilter == MusicCatalogSource.ITUNES) {
                    async { searchItunesTracks("top hits", limit = 20) }
                } else null
                val playlistsDef = if (sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DOWNLOADABLE || sourceFilter == MusicCatalogSource.AUDIUS) {
                    async { withTimeoutOrNull(5000L) { fetchAudiusTrendingPlaylists(limit = 10) }.orEmpty() }
                } else null

                val combined = when (sourceFilter) {
                    MusicCatalogSource.DOWNLOADABLE -> mergeDownloadableTracks(
                        audiusTracks = audiusDef?.await().orEmpty(),
                        openverseTracks = openverseDef?.await().orEmpty(),
                        archiveTracks = archiveDef?.await().orEmpty(),
                        maxItems = 28
                    )
                    MusicCatalogSource.ALL -> {
                        val dl = mergeDownloadableTracks(
                            audiusTracks = audiusDef?.await().orEmpty(),
                            openverseTracks = openverseDef?.await().orEmpty(),
                            archiveTracks = archiveDef?.await().orEmpty(),
                            maxItems = 18
                        )
                        val d = deezerDef?.await().orEmpty()
                        buildList {
                            var idl = 0; var id = 0
                            while (idl < dl.size || id < d.size) {
                                if (idl < dl.size) add(dl[idl++])
                                if (id < d.size) add(d[id++])
                            }
                        }
                    }
                    else -> buildList {
                        addAll(audiusDef?.await().orEmpty())
                        addAll(deezerDef?.await().orEmpty())
                        addAll(openverseDef?.await().orEmpty())
                        addAll(archiveDef?.await().orEmpty())
                        addAll(itunesDef?.await().orEmpty())
                    }
                }
                return@coroutineScope combined to playlistsDef?.await().orEmpty()
            }

            // Use up to 3 top seeds (from previously listened songs, Playlist Online, and searches!)
            val seeds = plan.seedsWithReasons.take(3)
            val primaryGenre = plan.preferredGenres.firstOrNull()

            val seedJobs = seeds.mapIndexed { idx, seed ->
                async {
                    val found = if (idx == 0) {
                        searchAcrossCatalogs(query = seed.query, sourceFilter = sourceFilter)
                    } else {
                        // Lighter secondary seed query across active catalogs to stay fast and resilient
                        val includeAudius = sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DOWNLOADABLE || sourceFilter == MusicCatalogSource.AUDIUS
                        val includeOnline = sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DEEZER || sourceFilter == MusicCatalogSource.ITUNES
                        val includeOpenverse = sourceFilter == MusicCatalogSource.DOWNLOADABLE || sourceFilter == MusicCatalogSource.OPENVERSE
                        val includeArchive = sourceFilter == MusicCatalogSource.DOWNLOADABLE || sourceFilter == MusicCatalogSource.ARCHIVE
                        val aDef = if (includeAudius) async {
                            if (sourceFilter == MusicCatalogSource.AUDIUS) searchAudiusTracks(seed.query, limit = 10)
                            else withTimeoutOrNull(5500L) { searchAudiusTracks(seed.query, limit = 10) }.orEmpty()
                        } else null
                        val dDef = if (includeOnline) async {
                            if (sourceFilter == MusicCatalogSource.ITUNES) searchItunesTracks(seed.query, limit = 10)
                            else searchDeezerTracks(seed.query, limit = 10)
                        } else null
                        val oDef = if (includeOpenverse) async { searchOpenverseMusic(seed.query, pageSize = 10) } else null
                        val rDef = if (includeArchive) async { searchArchiveAudio(seed.query, limit = 10) } else null
                        aDef?.await().orEmpty() + dDef?.await().orEmpty() + oDef?.await().orEmpty() + rDef?.await().orEmpty()
                    }
                    found.map { it.copy(recommendationReason = seed.reasonLabel) }
                }
            }

            val genreTrendingDef = if (primaryGenre != null && (sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DOWNLOADABLE || sourceFilter == MusicCatalogSource.AUDIUS)) {
                async {
                    val fetched = if (sourceFilter == MusicCatalogSource.AUDIUS) {
                        fetchAudiusTrending(genre = primaryGenre, limit = 10)
                    } else {
                        withTimeoutOrNull(5500L) { fetchAudiusTrending(genre = primaryGenre, limit = 10) }.orEmpty()
                    }
                    fetched.map {
                        it.copy(recommendationReason = "Género que escuchas: $primaryGenre")
                    }
                }
            } else null

            val playlistsDef = if (sourceFilter == MusicCatalogSource.ALL || sourceFilter == MusicCatalogSource.DOWNLOADABLE || sourceFilter == MusicCatalogSource.AUDIUS) {
                async {
                    withTimeoutOrNull(5500L) {
                        val primarySeed = seeds.firstOrNull()?.query
                        val bySeed = primarySeed?.let { searchAudiusPlaylists(it, limit = 6) }.orEmpty()
                        if (bySeed.size >= 4) bySeed else (bySeed + fetchAudiusTrendingPlaylists(limit = 6)).distinctBy { it.id }
                    }.orEmpty()
                }
            } else null

            val rawCandidates = buildList {
                seedJobs.forEach { addAll(it.await()) }
                addAll(genreTrendingDef?.await().orEmpty())
            }

            // Deduplicate preferring downloadable versions when same title+artist exists
            val deduped = LinkedHashMap<String, DownloadableTrack>()
            for (track in rawCandidates) {
                val key = "${DownloaderTasteProfileStore.normalizeToken(track.title)}|${DownloaderTasteProfileStore.normalizeToken(track.artist)}"
                val existing = deduped[key]
                if (existing == null || (!existing.canDownload && track.canDownload)) {
                    deduped[key] = track
                }
            }

            val ranked = deduped.values
                .sortedByDescending { track ->
                    val base = tasteStore.scoreCandidateTrack(track, plan)
                    // Small boost for downloadable tracks when tied, while keeping strong mainstream artist matches high!
                    if (track.canDownload) base + 0.6 else base
                }
                .take(40)

            val playlists = playlistsDef?.await().orEmpty()
            ranked to playlists
        }

        if (finalTracks.isNotEmpty()) {
            cachedPersonalizedFeed = CachedPersonalizedResult(
                cacheKey = cacheKey,
                fetchedAtMs = System.currentTimeMillis(),
                tracks = finalTracks,
                collections = finalCollections
            )
        }
        finalTracks to finalCollections
    }

    // ==================== STREAM RESOLUTION & MEDIASTORE DOWNLOAD ====================

    private fun extractArchiveIdentifier(url: String): String? {
        return try {
            val uri = Uri.parse(url.trim())
            val host = uri.host?.lowercase() ?: return null
            if (!host.endsWith("archive.org")) return null
            val segments = uri.pathSegments
            if (segments.size >= 2 && (segments[0] == "details" || segments[0] == "metadata" || segments[0] == "download")) {
                segments[1].takeIf { it.isNotBlank() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resolveAudiusWebUrl(webUrl: String): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val clean = webUrl.trim()
        if (!clean.contains("audius.co", ignoreCase = true)) return@withContext null
        val hosts = resolveAudiusHosts()
        for (host in hosts) {
            val resolveEndpoint = "$host/v1/resolve?url=${encodeUrlParam(clean)}&app_name=$AUDIUS_APP_NAME"
            val body = httpGetJson(resolveEndpoint) ?: continue
            val resolved = runCatching {
                val dataObj = JSONObject(body).optJSONObject("data") ?: return@runCatching null
                val trackId = dataObj.optString("id").trim().ifBlank { dataObj.optString("track_id").trim() }
                if (trackId.isBlank()) return@runCatching null
                val title = dataObj.optString("title").trim().takeIf { it.isNotBlank() }
                val artist = dataObj.optJSONObject("user")?.optString("name")?.trim()?.takeIf { it.isNotBlank() }
                val duration = dataObj.optInt("duration", 0).takeIf { it > 0 }
                val streamUrl = "${host.trimEnd('/')}/v1/tracks/${encodeUrlParam(trackId)}/stream?app_name=$AUDIUS_APP_NAME"
                ResolvedAudioStream(
                    url = streamUrl,
                    mimeType = "audio/mpeg",
                    extension = "mp3",
                    durationSeconds = duration,
                    resolvedTitle = title,
                    resolvedArtist = artist
                )
            }.getOrNull()
            if (resolved != null) return@withContext resolved
        }
        null
    }

    suspend fun fetchDirectAudioStream(inputUrl: String): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
            return@withContext null
        }
        val cleanInput = inputUrl.trim()
        val lowerInput = cleanInput.lowercase()

        // 1. Direct Audius v1 stream/download URLs (320 kbps MP3)
        if (lowerInput.contains("/v1/tracks/") && (lowerInput.contains("/stream") || lowerInput.contains("/download"))) {
            return@withContext ResolvedAudioStream(cleanInput, "audio/mpeg", "mp3")
        }

        // 2. Canonical audius.co track web URL -> resolve via /v1/resolve
        if (lowerInput.contains("audius.co/") && !lowerInput.contains("/v1/")) {
            resolveAudiusWebUrl(cleanInput)?.let { return@withContext it }
        }

        // 3. Direct file extension URLs
        val pathNoQuery = lowerInput.substringBefore("?")
        when {
            pathNoQuery.endsWith(".mp3") -> return@withContext ResolvedAudioStream(cleanInput, "audio/mpeg", "mp3")
            pathNoQuery.endsWith(".m4a") -> return@withContext ResolvedAudioStream(cleanInput, "audio/mp4", "m4a")
            pathNoQuery.endsWith(".wav") -> return@withContext ResolvedAudioStream(cleanInput, "audio/wav", "wav")
            pathNoQuery.endsWith(".ogg") -> return@withContext ResolvedAudioStream(cleanInput, "audio/ogg", "ogg")
            pathNoQuery.endsWith(".flac") -> return@withContext ResolvedAudioStream(cleanInput, "audio/flac", "flac")
            pathNoQuery.endsWith(".aac") -> return@withContext ResolvedAudioStream(cleanInput, "audio/aac", "aac")
        }

        // 4. Internet Archive item URL -> pick highest-scoring playable audio file
        val archiveId = extractArchiveIdentifier(cleanInput)
        if (!archiveId.isNullOrBlank()) {
            val tracks = fetchArchiveItemTracks(archiveId)
            val first = tracks.firstOrNull()
            if (first != null) {
                val ext = first.formatLabel.lowercase()
                val mime = when (ext) {
                    "mp3" -> "audio/mpeg"
                    "m4a" -> "audio/mp4"
                    "ogg" -> "audio/ogg"
                    "flac" -> "audio/flac"
                    "wav" -> "audio/wav"
                    else -> "audio/mpeg"
                }
                return@withContext ResolvedAudioStream(
                    url = first.streamOrPageUrl,
                    mimeType = mime,
                    extension = ext,
                    durationSeconds = first.durationSeconds.takeIf { it > 0 },
                    resolvedTitle = first.title,
                    resolvedArtist = first.artist
                )
            }
            return@withContext null
        }

        // 5. Reject non-direct streaming platform web pages
        if (lowerInput.contains("youtube.com") || lowerInput.contains("youtu.be") || lowerInput.contains("spotify.com")) {
            return@withContext null
        }

        ResolvedAudioStream(cleanInput, "audio/mpeg", "mp3")
    }

    suspend fun downloadTrackToMediaStore(
        context: Context,
        targetFolder: String,
        url: String,
        title: String,
        artist: String = "Artista desconocido",
        album: String = "",
        onProgress: (Float, String) -> Unit,
        onSuccess: (savedFileName: String) -> Unit,
        onError: (String) -> Unit
    ) {
        suspend fun reportProgress(progress: Float, msg: String) = withContext(Dispatchers.Main) {
            onProgress(progress, msg)
        }
        suspend fun reportSuccess(fileName: String) = withContext(Dispatchers.Main) {
            onSuccess(fileName)
        }
        suspend fun reportError(msg: String) = withContext(Dispatchers.Main) {
            onError(msg)
        }

        withContext(Dispatchers.IO) {
            var urlConnection: HttpURLConnection? = null
            var audioUri: Uri? = null
            val resolver = context.contentResolver
            try {
                NetworkUsageManager.requireNetworkAllowed(context)
                reportProgress(-1f, "Resolviendo audio de alta calidad...")
                val resolved = fetchDirectAudioStream(url)
                if (resolved == null || resolved.url.isBlank()) {
                    reportError("No se encontró un flujo de audio descargable en este enlace.")
                    return@withContext
                }
                coroutineContext.ensureActive()

                var activeConn = URL(resolved.url).openConnection() as HttpURLConnection
                urlConnection = activeConn
                activeConn.setRequestProperty("User-Agent", USER_AGENT)
                activeConn.connectTimeout = 15000
                activeConn.readTimeout = 20000
                activeConn.instanceFollowRedirects = true
                activeConn.connect()

                var status = activeConn.responseCode
                var redirectCount = 0
                while ((status == HttpURLConnection.HTTP_MOVED_TEMP ||
                        status == HttpURLConnection.HTTP_MOVED_PERM ||
                        status == HttpURLConnection.HTTP_SEE_OTHER ||
                        status == 307 || status == 308) && redirectCount < 6
                ) {
                    val newUrl = activeConn.getHeaderField("Location")
                    if (newUrl.isNullOrBlank()) break
                    val resolvedRedirect = URL(activeConn.url, newUrl)
                    activeConn.disconnect()
                    activeConn = resolvedRedirect.openConnection() as HttpURLConnection
                    urlConnection = activeConn
                    activeConn.setRequestProperty("User-Agent", USER_AGENT)
                    activeConn.connectTimeout = 15000
                    activeConn.readTimeout = 20000
                    activeConn.connect()
                    status = activeConn.responseCode
                    redirectCount++
                }

                if (status != HttpURLConnection.HTTP_OK && status != HttpURLConnection.HTTP_PARTIAL) {
                    reportError("El servidor respondió con código HTTP $status")
                    return@withContext
                }

                val serverContentType = activeConn.contentType?.substringBefore(";")?.trim()?.lowercase() ?: ""
                if (serverContentType.startsWith("text/") ||
                    serverContentType.contains("html") ||
                    serverContentType.contains("json") ||
                    serverContentType.contains("xml") ||
                    serverContentType.startsWith("image/")
                ) {
                    reportError("El enlace devolvió contenido web ($serverContentType) en lugar de audio.")
                    return@withContext
                }

                val fileLength = activeConn.contentLengthLong
                val input = activeConn.inputStream

                val firstChunk = ByteArray(8192)
                var firstChunkBytes = 0
                while (firstChunkBytes < 64) {
                    val n = input.read(firstChunk, firstChunkBytes, firstChunk.size - firstChunkBytes)
                    if (n == -1) break
                    firstChunkBytes += n
                }

                if (firstChunkBytes < 16 || looksLikeWebOrTextPayload(firstChunk, firstChunkBytes)) {
                    input.close()
                    reportError("La respuesta no contiene audio válido. Descarga cancelada.")
                    return@withContext
                }

                val detectedFromBytes = detectAudioFormatFromMagicBytes(firstChunk, firstChunkBytes)
                val finalMimeType = detectedFromBytes?.mimeType
                    ?: serverContentType.takeIf { it.startsWith("audio/") }
                    ?: resolved.mimeType
                val finalExtension = detectedFromBytes?.extension
                    ?: mimeToExtension(finalMimeType)

                val displayTitle = title.trim().ifBlank { resolved.resolvedTitle ?: "Audio Descargado" }
                val displayArtist = artist.trim().ifBlank { resolved.resolvedArtist ?: "Artista desconocido" }
                val safeBaseName = displayTitle
                    .replace(Regex("\\.(mp3|m4a|ogg|wav|flac|webm|aac)$", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("[^\\p{L}\\p{N}._\\- ]"), "_")
                    .trim()
                    .take(80)
                    .ifBlank { "Audio_${System.currentTimeMillis() / 1000}" }
                val fileName = "$safeBaseName.$finalExtension"

                val relPath = resolveRelativeDownloadPath(targetFolder)

                val contentValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.TITLE, displayTitle)
                    put(MediaStore.Audio.Media.ARTIST, displayArtist)
                    if (album.isNotBlank()) {
                        put(MediaStore.Audio.Media.ALBUM, album)
                    }
                    put(MediaStore.Audio.Media.MIME_TYPE, finalMimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Audio.Media.RELATIVE_PATH, relPath)
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                }

                audioUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
                val createdUri = audioUri
                if (createdUri == null) {
                    input.close()
                    reportError("No se pudo crear el archivo en el almacenamiento")
                    return@withContext
                }

                var downloadedBytes = 0L
                try {
                    resolver.openOutputStream(createdUri)?.use { output ->
                        input.use { stream ->
                            output.write(firstChunk, 0, firstChunkBytes)
                            downloadedBytes = firstChunkBytes.toLong()

                            val data = ByteArray(16384)
                            var count: Int
                            var lastUiUpdateMs = 0L
                            while (stream.read(data).also { count = it } != -1) {
                                coroutineContext.ensureActive()
                                downloadedBytes += count
                                output.write(data, 0, count)

                                val now = System.currentTimeMillis()
                                if (now - lastUiUpdateMs >= 140L) {
                                    lastUiUpdateMs = now
                                    if (fileLength > 0) {
                                        val progress = (downloadedBytes.toFloat() / fileLength.toFloat()).coerceIn(0f, 0.96f)
                                        val mbDown = downloadedBytes / (1024f * 1024f)
                                        val mbTotal = fileLength / (1024f * 1024f)
                                        reportProgress(progress, "%.1f MB / %.1f MB".format(mbDown, mbTotal))
                                    } else {
                                        val mbDown = downloadedBytes / (1024f * 1024f)
                                        reportProgress(-1f, "Descargando %.1f MB...".format(mbDown))
                                    }
                                }
                            }
                        }
                    }

                    if (downloadedBytes < 16_384L) {
                        resolver.delete(createdUri, null, null)
                        audioUri = null
                        reportError("Archivo incompleto (${downloadedBytes / 1024} KB). Eliminado automáticamente.")
                        return@withContext
                    }

                    reportProgress(0.98f, "Verificando integridad del audio...")
                    if (!verifyPlayableAudioUri(context, createdUri)) {
                        resolver.delete(createdUri, null, null)
                        audioUri = null
                        reportError("El archivo descargado no contiene audio reproducible.")
                        return@withContext
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val publishValues = ContentValues().apply {
                            put(MediaStore.Audio.Media.IS_PENDING, 0)
                        }
                        resolver.update(createdUri, publishValues, null, null)
                    }
                } catch (ce: CancellationException) {
                    runCatching { resolver.delete(createdUri, null, null) }
                    audioUri = null
                    throw ce
                } catch (e: Exception) {
                    runCatching { resolver.delete(createdUri, null, null) }
                    audioUri = null
                    throw e
                }

                reportProgress(1.0f, "Guardado en /$relPath")
                reportSuccess(fileName)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: NetworkPolicyBlockedException) {
                audioUri?.let { runCatching { resolver.delete(it, null, null) } }
                reportError(e.message ?: NetworkUsageManager.getBlockedMessage(context, e.reason))
            } catch (e: Exception) {
                Log.e(TAG, "Download failed", e)
                audioUri?.let { runCatching { resolver.delete(it, null, null) } }
                reportError(e.message ?: "Error al descargar el archivo de audio")
            } finally {
                urlConnection?.disconnect()
            }
        }
    }

    internal fun resolveRelativeDownloadPath(targetFolder: String): String {
        val clean = targetFolder.trim().trim('/')
        return when {
            clean.equals("Download", ignoreCase = true) -> Environment.DIRECTORY_DOWNLOADS
            clean.startsWith("Download/", ignoreCase = true) -> {
                val sub = clean.substringAfter("/").replace(Regex("[^a-zA-Z0-9._\\- /]"), "").trim()
                if (sub.isNotBlank()) "${Environment.DIRECTORY_DOWNLOADS}/$sub" else Environment.DIRECTORY_DOWNLOADS
            }
            clean.equals("Podcasts", ignoreCase = true) -> Environment.DIRECTORY_PODCASTS
            clean.equals("Music", ignoreCase = true) -> Environment.DIRECTORY_MUSIC
            clean.startsWith("Music/", ignoreCase = true) -> {
                val sub = clean.substringAfter("/").replace(Regex("[^a-zA-Z0-9._\\- /]"), "").trim()
                if (sub.isNotBlank()) "${Environment.DIRECTORY_MUSIC}/$sub" else Environment.DIRECTORY_MUSIC
            }
            clean.isNotBlank() -> "${Environment.DIRECTORY_MUSIC}/${clean.replace(Regex("[^a-zA-Z0-9._\\- ]"), "")}"
            else -> Environment.DIRECTORY_MUSIC
        }
    }

    internal fun mimeToExtension(mimeOrUrl: String): String {
        val clean = mimeOrUrl.substringBefore(";").substringBefore("?").trim().lowercase()
        return when {
            clean.contains("mpeg") || clean.endsWith(".mp3") || clean.contains("mp3") -> "mp3"
            clean.contains("mp4") || clean.endsWith(".m4a") || clean.contains("m4a") || clean.contains("aac") -> "m4a"
            clean.contains("ogg") || clean.endsWith(".ogg") || clean.contains("opus") -> "ogg"
            clean.contains("flac") || clean.endsWith(".flac") -> "flac"
            clean.contains("wav") || clean.endsWith(".wav") -> "wav"
            clean.contains("webm") || clean.endsWith(".webm") -> "webm"
            else -> "mp3"
        }
    }

    internal fun looksLikeWebOrTextPayload(bytes: ByteArray, length: Int): Boolean {
        if (length <= 0) return true
        val previewLen = length.coerceAtMost(256)
        val header = String(bytes, 0, previewLen, Charsets.UTF_8).trimStart().lowercase()
        return header.startsWith("<!doctype") ||
            header.startsWith("<html") ||
            header.startsWith("<head") ||
            header.startsWith("<?xml") ||
            header.startsWith("<body") ||
            header.startsWith("<script") ||
            header.startsWith("{\"") ||
            header.startsWith("[{\"")
    }

    internal fun detectAudioFormatFromMagicBytes(bytes: ByteArray, length: Int): DetectedAudioFormat? {
        if (length < 4) return null
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF

        if (b0 == 0x49 && b1 == 0x44 && b2 == 0x33) return DetectedAudioFormat("audio/mpeg", "mp3")
        if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) {
            val layer = (b1 shr 1) and 0x03
            return if (layer == 0) DetectedAudioFormat("audio/aac", "aac") else DetectedAudioFormat("audio/mpeg", "mp3")
        }
        if (length >= 8 &&
            bytes[4].toInt() == 0x66 &&
            bytes[5].toInt() == 0x74 &&
            bytes[6].toInt() == 0x79 &&
            bytes[7].toInt() == 0x70
        ) return DetectedAudioFormat("audio/mp4", "m4a")
        if (b0 == 0x4F && b1 == 0x67 && b2 == 0x67 && b3 == 0x53) return DetectedAudioFormat("audio/ogg", "ogg")
        if (b0 == 0x66 && b1 == 0x4C && b2 == 0x61 && b3 == 0x43) return DetectedAudioFormat("audio/flac", "flac")
        if (length >= 12 &&
            b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46 &&
            bytes[8].toInt() == 0x57 && bytes[9].toInt() == 0x41 &&
            bytes[10].toInt() == 0x56 && bytes[11].toInt() == 0x45
        ) return DetectedAudioFormat("audio/wav", "wav")
        if (b0 == 0x1A && b1 == 0x45 && b2 == 0xDF && b3 == 0xA3) return DetectedAudioFormat("audio/webm", "webm")
        return null
    }

    private fun extractJsonStringField(obj: JSONObject, key: String): String {
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            is String -> raw.trim()
            is JSONArray -> {
                (0 until raw.length())
                    .mapNotNull { idx -> raw.optString(idx).takeIf { it.isNotBlank() } }
                    .firstOrNull()
                    ?.trim()
                    ?: ""
            }
            else -> raw.toString().trim()
        }
    }

    private fun parseArchiveDurationSeconds(lengthRaw: String): Int? {
        val clean = lengthRaw.trim()
        if (clean.isBlank()) return null
        clean.toDoubleOrNull()?.let { sec ->
            if (sec > 0.0) return sec.toInt().coerceAtLeast(1)
        }
        if (clean.contains(":")) {
            return parseDurationToSeconds(clean)
        }
        return null
    }

    private fun verifyPlayableAudioUri(context: Context, uri: Uri): Boolean {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            val hasAudio = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
            val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            hasAudio.equals("yes", ignoreCase = true) || durationMs > 0L
        } catch (e: Exception) {
            Log.e(TAG, "Audio integrity verification failed for $uri", e)
            false
        } finally {
            runCatching { mmr.release() }
        }
    }
}
