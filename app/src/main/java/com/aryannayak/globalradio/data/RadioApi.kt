package com.aryannayak.globalradio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Thin client for the community run Radio Browser directory.
 * Docs: https://api.radio-browser.info
 */
object RadioApi {

    private val hosts = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://all.api.radio-browser.info"
    )

    private const val USER_AGENT = "MeridianRadio/2.0 (Android; github.com/aryannayak-real/GlobalRadio)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private var countryCache: Pair<Long, List<Country>>? = null
    private var tagCache: Pair<Long, List<Facet>>? = null
    private var languageCache: Pair<Long, List<Facet>>? = null
    private var statsCache: Pair<Long, WorldStats>? = null

    private const val FACET_TTL = 60 * 60 * 1000L

    private suspend fun getJson(
        path: String,
        params: List<Pair<String, String>> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (host in hosts) {
            try {
                val base = (host + path).toHttpUrlOrNull() ?: continue
                val builder = base.newBuilder()
                params.forEach { (key, value) -> builder.addQueryParameter(key, value) }
                val request = Request.Builder()
                    .url(builder.build())
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Directory returned HTTP ${response.code}")
                    }
                    return@withContext response.body?.string()
                        ?: throw IOException("Empty response")
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Could not reach the radio directory")
    }

    private fun parseStations(raw: String): List<Station> {
        val array = runCatching { JSONArray(raw) }.getOrElse { return emptyList() }
        val result = ArrayList<Station>(array.length())
        val seen = HashSet<String>()
        for (i in 0 until array.length()) {
            val station = array.optJSONObject(i)?.toStation() ?: continue
            val key = station.name.lowercase(Locale.ROOT) + "|" + station.streamUrl
            if (seen.add(key)) result.add(station)
        }
        return result
    }

    suspend fun topStations(limit: Int = 50): List<Station> =
        parseStations(
            getJson(
                "/json/stations/topclick/$limit",
                listOf("hidebroken" to "true")
            )
        )

    suspend fun topVoted(limit: Int = 50): List<Station> =
        parseStations(
            getJson(
                "/json/stations/topvote/$limit",
                listOf("hidebroken" to "true")
            )
        )

    suspend fun search(
        query: String = "",
        countryCode: String = "",
        tag: String = "",
        language: String = "",
        codec: String = "",
        minBitrate: Int = 0,
        order: String = "clickcount",
        reverse: Boolean = true,
        limit: Int = 40,
        offset: Int = 0
    ): List<Station> {
        val params = mutableListOf<Pair<String, String>>()
        if (query.isNotBlank()) params += "name" to query
        if (countryCode.isNotBlank()) params += "countrycode" to countryCode
        if (tag.isNotBlank()) params += "tag" to tag
        if (language.isNotBlank()) params += "language" to language
        if (codec.isNotBlank()) params += "codec" to codec
        if (minBitrate > 0) params += "bitrateMin" to minBitrate.toString()
        params += "order" to order
        params += "reverse" to reverse.toString()
        params += "hidebroken" to "true"
        params += "limit" to limit.toString()
        params += "offset" to offset.toString()
        return parseStations(getJson("/json/stations/search", params))
    }

    suspend fun randomStations(limit: Int = 20): List<Station> =
        parseStations(
            getJson(
                "/json/stations/search",
                listOf(
                    "order" to "random",
                    "limit" to limit.toString(),
                    "hidebroken" to "true"
                )
            )
        )

    suspend fun byCountry(code: String, limit: Int = 50, offset: Int = 0): List<Station> =
        search(countryCode = code, limit = limit, offset = offset)

    suspend fun countries(): List<Country> {
        val cached = countryCache
        if (cached != null && System.currentTimeMillis() - cached.first < FACET_TTL) return cached.second
        val raw = getJson("/json/countries")
        val array = runCatching { JSONArray(raw) }.getOrElse { return emptyList() }
        val result = ArrayList<Country>(array.length())
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            val code = o.optString("iso_3166_1").trim()
            val count = o.optInt("stationcount", 0)
            if (name.isNotBlank() && code.length == 2) {
                result.add(Country(name, code, count))
            }
        }
        val sorted = result.sortedByDescending { it.count }
        countryCache = System.currentTimeMillis() to sorted
        return sorted
    }

    suspend fun tags(limit: Int = 220): List<Facet> {
        val cached = tagCache
        if (cached != null && System.currentTimeMillis() - cached.first < FACET_TTL) return cached.second
        val result = parseFacets(
            getJson(
                "/json/tags",
                listOf(
                    "order" to "stationcount",
                    "reverse" to "true",
                    "hidebroken" to "true",
                    "limit" to limit.toString()
                )
            )
        )
        tagCache = System.currentTimeMillis() to result
        return result
    }

    suspend fun languages(limit: Int = 220): List<Facet> {
        val cached = languageCache
        if (cached != null && System.currentTimeMillis() - cached.first < FACET_TTL) return cached.second
        val result = parseFacets(
            getJson(
                "/json/languages",
                listOf(
                    "order" to "stationcount",
                    "reverse" to "true",
                    "hidebroken" to "true",
                    "limit" to limit.toString()
                )
            )
        )
        languageCache = System.currentTimeMillis() to result
        return result
    }

    private fun parseFacets(raw: String): List<Facet> {
        val array = runCatching { JSONArray(raw) }.getOrElse { return emptyList() }
        val result = ArrayList<Facet>(array.length())
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isNotBlank()) result.add(Facet(name, o.optInt("stationcount", 0)))
        }
        return result
    }

    suspend fun stats(): WorldStats {
        val cached = statsCache
        if (cached != null && System.currentTimeMillis() - cached.first < FACET_TTL) return cached.second
        val o = JSONObject(getJson("/json/stats"))
        val stats = WorldStats(
            stations = o.optInt("stations", 0),
            countries = o.optInt("countries", 0),
            tags = o.optInt("tags", 0)
        )
        statsCache = System.currentTimeMillis() to stats
        return stats
    }

    /** Best effort play counter. Never blocks the UI and never throws. */
    fun reportClick(stationId: String) {
        if (stationId.isBlank() || stationId.startsWith("custom-")) return
        runCatching {
            val request = Request.Builder()
                .url("https://de1.api.radio-browser.info/json/url/$stationId")
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) = Unit
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    response.close()
                }
            })
        }
    }
}
