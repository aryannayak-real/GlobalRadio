package com.aryannayak.globalradio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Community radio is messy: streams move between http and https, hide behind
 * shoutcast/icecast playlists, or only answer on a mirror. This resolver turns
 * one station into an ordered list of URLs to try, and remembers playlists it
 * has already expanded.
 */
object StreamResolver {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) Meridian/2.1 (Radio; +https://github.com/aryannayak-real/GlobalRadio)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val playlistCache = ConcurrentHashMap<String, List<String>>()

    fun isPlaylist(url: String): Boolean {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        return path.endsWith(".pls") || path.endsWith(".m3u") || path.endsWith(".asx")
    }

    /** Fetches a .pls/.m3u/.asx playlist and returns the direct stream URLs. */
    suspend fun resolvePlaylist(url: String): List<String> = withContext(Dispatchers.IO) {
        playlistCache[url]?.let { return@withContext it }
        val result = runCatching { parsePlaylist(fetch(url)) }.getOrDefault(emptyList())
        if (result.isNotEmpty()) playlistCache[url] = result
        result
    }

    /**
     * Every URL worth trying for [station], in priority order, minus anything
     * already attempted during this playback session.
     */
    suspend fun candidates(station: Station, attempted: Set<String>): List<String> =
        withContext(Dispatchers.IO) {
            val ordered = LinkedHashSet<String>()
            val primary = station.streamUrl
            val fallback = station.fallbackUrl

            // Playlist URLs are expanded first: their mirrors are usually the
            // actual working streams.
            if (isPlaylist(primary)) ordered += resolvePlaylist(primary)

            if (!fallback.isNullOrBlank() && fallback != primary) {
                if (isPlaylist(fallback)) {
                    ordered += resolvePlaylist(fallback)
                } else {
                    ordered += fallback
                }
            }

            // Old servers sometimes only speak one scheme.
            ordered += swappedScheme(primary)
            if (!fallback.isNullOrBlank() && fallback != primary) {
                ordered += swappedScheme(fallback)
            }

            ordered
                .asSequence()
                .map { it.trim() }
                .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
                .filterNot { isPlaylist(it) }
                .filterNot { it in attempted }
                .distinct()
                .toList()
        }

    private fun swappedScheme(url: String): List<String> = runCatching {
        val parsed = url.toHttpUrlOrNull() ?: return emptyList()
        val other = if (parsed.isHttps) "http" else "https"
        listOf(parsed.newBuilder().scheme(other).build().toString())
    }.getOrDefault(emptyList())

    private fun fetch(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "*/*")
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return ""
            // Playlists are a few lines; the short read timeout protects us if
            // a server mislabels an endless audio stream as a playlist.
            response.body?.string() ?: ""
        }
    }

    private fun parsePlaylist(text: String): List<String> {
        val href = Regex("(?i)href\\s*=\\s*[\"'](https?://[^\"']+)[\"']")
        return text.lineSequence()
            .map { line -> line.trim() }
            .mapNotNull { line ->
                when {
                    line.startsWith("File", ignoreCase = true) && line.contains('=') ->
                        line.substringAfter('=').trim()
                    line.startsWith("http", ignoreCase = true) ->
                        line.substringBefore(' ').trim()
                    else ->
                        href.find(line)?.groupValues?.getOrNull(1)
                }
            }
            .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
            .filterNot { isPlaylist(it) }
            .distinct()
            .take(8)
            .toList()
    }
}
