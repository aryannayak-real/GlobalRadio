package com.aryannayak.globalradio.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * A single radio stream. The [streamUrl] is what the player actually opens;
 * [fallbackUrl] is the directory's raw url in case the resolved one dies.
 */
data class Station(
    val id: String,
    val name: String,
    val streamUrl: String,
    val fallbackUrl: String? = null,
    val homepage: String? = null,
    val favicon: String? = null,
    val tags: List<String> = emptyList(),
    val country: String = "",
    val countryCode: String = "",
    val state: String = "",
    val language: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val votes: Int = 0,
    val clickCount: Int = 0,
    val hls: Boolean = false,
    val custom: Boolean = false
) {
    val flag: String get() = countryFlag(countryCode)

    val place: String get() = country.ifBlank { "Worldwide" }

    val quality: String
        get() = buildList {
            if (codec.isNotBlank()) add(codec.uppercase(Locale.ROOT))
            if (bitrate > 0) add("$bitrate kbps")
            if (hls) add("HLS")
        }.joinToString(" · ")

    val tagLine: String get() = tags.take(3).joinToString(" · ")

    val subtitle: String
        get() = listOf(place, tags.firstOrNull().orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" — ")

    fun withFallback(): Station? =
        fallbackUrl?.takeIf { it.isNotBlank() && it != streamUrl }?.let { copy(streamUrl = it, fallbackUrl = null) }
}

data class Country(val name: String, val code: String, val count: Int)

data class Facet(val name: String, val count: Int)

data class WorldStats(val stations: Int, val countries: Int, val tags: Int)

/** Turns a two letter ISO code into a regional-indicator flag. */
fun countryFlag(code: String): String {
    if (code.length != 2 || code.any { !it.isLetter() }) return "🌍"
    val base = 0x1F1E6
    val first = code[0].uppercaseChar().code - 'A'.code
    val second = code[1].uppercaseChar().code - 'A'.code
    if (first !in 0..25 || second !in 0..25) return "🌍"
    return String(Character.toChars(base + first)) + String(Character.toChars(base + second))
}

private fun JSONObject.str(key: String): String =
    if (isNull(key)) "" else optString(key).trim()

fun JSONObject.toStation(): Station? {
    val stream = str("url_resolved").ifBlank { str("url") }
    if (stream.isBlank()) return null
    val stationName = str("name")
    if (stationName.isBlank()) return null
    val isCustom = optBoolean("custom", false)
    // Hide entries we physically cannot play (mms/rtsp) and streams the
    // directory already knows are down. Custom streams are user supplied.
    if (!isCustom && !stream.startsWith("http://", ignoreCase = true) &&
        !stream.startsWith("https://", ignoreCase = true)
    ) {
        return null
    }
    if (!isCustom && optInt("lastcheckok", 1) == 0) return null
    val tags = str("tags")
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(8)
    return Station(
        id = str("stationuuid").ifBlank { stream },
        name = stationName,
        streamUrl = stream,
        fallbackUrl = str("url").takeIf { it.isNotBlank() && it != stream },
        homepage = str("homepage").takeIf { it.isNotBlank() },
        favicon = str("favicon").takeIf { it.isNotBlank() },
        tags = tags,
        country = str("country"),
        countryCode = str("countrycode"),
        state = str("state"),
        language = str("language"),
        codec = str("codec"),
        bitrate = optInt("bitrate", 0),
        votes = optInt("votes", 0),
        clickCount = optInt("clickcount", 0),
        hls = optInt("hls", 0) == 1,
        custom = isCustom
    )
}

fun Station.toJson(): JSONObject = JSONObject().apply {
    put("stationuuid", id)
    put("name", name)
    put("url_resolved", streamUrl)
    put("url", fallbackUrl ?: streamUrl)
    put("homepage", homepage ?: "")
    put("favicon", favicon ?: "")
    put("tags", tags.joinToString(","))
    put("country", country)
    put("countrycode", countryCode)
    put("state", state)
    put("language", language)
    put("codec", codec)
    put("bitrate", bitrate)
    put("votes", votes)
    put("clickcount", clickCount)
    put("hls", if (hls) 1 else 0)
    put("custom", custom)
}

fun stationsToJson(stations: List<Station>): String {
    val array = JSONArray()
    stations.forEach { array.put(it.toJson()) }
    return array.toString()
}

fun stationsFromJson(raw: String?): List<Station> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                array.optJSONObject(i)?.toStation()?.let { add(it) }
            }
        }
    }.getOrDefault(emptyList())
}
