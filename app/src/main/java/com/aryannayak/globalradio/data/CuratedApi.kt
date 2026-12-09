package com.aryannayak.globalradio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Hand-picked, listener-supported stations that sit outside the Radio Browser
 * directory. SomaFM is fetched live; Radio Paradise exposes stable public
 * streams so it is baked in.
 */
object CuratedApi {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) Meridian/2.1 (Radio; +https://github.com/aryannayak-real/GlobalRadio)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(40, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Volatile
    private var somaCache: List<Station>? = null

    suspend fun somaFm(): List<Station> {
        somaCache?.let { return it }
        val result = withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("https://somafm.com/channels.json")
                .header("User-Agent", USER_AGENT)
                .build()
            val raw = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList<Station>()
                response.body?.string() ?: ""
            }
            val channels = runCatching {
                JSONObject(raw).optJSONArray("channels")
            }.getOrNull() ?: return@withContext emptyList<Station>()

            val drafts = ArrayList<Station>(channels.length())
            for (i in 0 until channels.length()) {
                val o = channels.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val title = o.optString("title").trim()
                if (id.isBlank() || title.isBlank()) continue
                val playlists = o.optJSONArray("playlists") ?: continue
                val choices = buildList {
                    for (p in 0 until playlists.length()) {
                        val item = playlists.optJSONObject(p) ?: continue
                        val url = item.optString("url").trim()
                        if (url.isBlank()) continue
                        add(
                            Triple(
                                url,
                                item.optString("format").trim().lowercase(Locale.ROOT),
                                item.optString("quality").trim().lowercase(Locale.ROOT)
                            )
                        )
                    }
                }
                val chosen = choices.firstOrNull { it.second == "mp3" }
                    ?: choices.firstOrNull { it.second == "aac" }
                    ?: choices.firstOrNull()
                    ?: continue
                val genre = o.optString("genre")
                    .split('|')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val tags = (genre + listOf("somafm", "curated"))
                    .distinct()
                    .take(8)
                drafts.add(
                    Station(
                        id = "somafm-$id",
                        name = title,
                        streamUrl = chosen.first,
                        fallbackUrl = choices.firstOrNull { it != chosen }?.first,
                        homepage = "https://somafm.com/$id/",
                        favicon = o.optString("image").trim().takeIf { it.isNotBlank() },
                        tags = tags,
                        country = "United States",
                        countryCode = "US",
                        state = "California",
                        language = "English",
                        codec = if (chosen.second == "mp3") "MP3" else "AAC",
                        bitrate = if (chosen.third == "highest") 128 else 64,
                        hls = false
                    )
                )
            }

            // Expand the .pls files once so the first tap connects straight to
            // an icecast mirror instead of waiting on a playlist fetch.
            coroutineScope {
                drafts.map { station ->
                    async {
                        if (!StreamResolver.isPlaylist(station.streamUrl)) return@async station
                        val mirrors = StreamResolver.resolvePlaylist(station.streamUrl)
                        if (mirrors.isEmpty()) {
                            station
                        } else {
                            station.copy(
                                streamUrl = mirrors.first(),
                                fallbackUrl = mirrors.getOrNull(1) ?: station.fallbackUrl
                            )
                        }
                    }
                }.awaitAll()
            }
        }
        if (result.isNotEmpty()) somaCache = result
        return result
    }

    fun radioParadise(): List<Station> = listOf(
        paradise(
            id = "main",
            name = "Radio Paradise · Main Mix",
            stream = "https://stream.radioparadise.com/aac-320",
            fallback = "https://stream.radioparadise.com/mp3-320",
            tagline = "eclectic"
        ),
        paradise(
            id = "mellow",
            name = "Radio Paradise · Mellow Mix",
            stream = "https://stream.radioparadise.com/mellow-320",
            fallback = "https://stream.radioparadise.com/aac-320",
            tagline = "mellow"
        ),
        paradise(
            id = "rock",
            name = "Radio Paradise · Rock Mix",
            stream = "https://stream.radioparadise.com/rock-320",
            fallback = "https://stream.radioparadise.com/aac-320",
            tagline = "rock"
        ),
        paradise(
            id = "global",
            name = "Radio Paradise · Global Mix",
            stream = "https://stream.radioparadise.com/global-320",
            fallback = "https://stream.radioparadise.com/aac-320",
            tagline = "global"
        )
    )

    private fun paradise(
        id: String,
        name: String,
        stream: String,
        fallback: String,
        tagline: String
    ) = Station(
        id = "rp-$id",
        name = name,
        streamUrl = stream,
        fallbackUrl = fallback,
        homepage = "https://radioparadise.com/",
        tags = listOf(tagline, "curated", "radioparadise"),
        country = "United States",
        countryCode = "US",
        state = "California",
        language = "English",
        codec = "AAC",
        bitrate = 320,
        hls = false
    )
}
