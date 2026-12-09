package com.aryannayak.globalradio.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Everything the user keeps: favourites, listening history, custom streams
 * and preferences. Stored as JSON in SharedPreferences so the app works
 * without any account or database migration.
 */
class Library(context: Context) {

    private val prefs = context.getSharedPreferences("meridian_library", Context.MODE_PRIVATE)

    var favorites by mutableStateOf(stationsFromJson(prefs.getString(KEY_FAVORITES, null)))
        private set

    var recents by mutableStateOf(stationsFromJson(prefs.getString(KEY_RECENTS, null)))
        private set

    var customStations by mutableStateOf(stationsFromJson(prefs.getString(KEY_CUSTOM, null)))
        private set

    var theme by mutableStateOf(prefs.getString(KEY_THEME, "dark") ?: "dark")
        private set

    var volume by mutableStateOf(prefs.getFloat(KEY_VOLUME, 0.9f))
        private set

    val isDark: Boolean get() = theme != "light"

    fun isFavorite(id: String): Boolean = favorites.any { it.id == id }

    fun toggleFavorite(station: Station) {
        favorites = if (isFavorite(station.id)) {
            favorites.filterNot { it.id == station.id }
        } else {
            listOf(station) + favorites
        }
        prefs.edit().putString(KEY_FAVORITES, stationsToJson(favorites)).apply()
    }

    fun addRecent(station: Station) {
        if (station.id.startsWith("custom-") && station.name.isBlank()) return
        recents = (listOf(station) + recents.filterNot { it.id == station.id }).take(40)
        prefs.edit().putString(KEY_RECENTS, stationsToJson(recents)).apply()
    }

    fun clearRecents() {
        recents = emptyList()
        prefs.edit().remove(KEY_RECENTS).apply()
    }

    fun addCustomStation(name: String, url: String): Station {
        val cleanName = name.trim().ifBlank { "My stream" }
        val station = Station(
            id = "custom-" + System.currentTimeMillis().toString(36),
            name = cleanName,
            streamUrl = url.trim(),
            country = "Custom",
            countryCode = "",
            tags = listOf("custom"),
            codec = "",
            custom = true
        )
        customStations = customStations + station
        prefs.edit().putString(KEY_CUSTOM, stationsToJson(customStations)).apply()
        return station
    }

    fun removeCustomStation(id: String) {
        customStations = customStations.filterNot { it.id == id }
        favorites = favorites.filterNot { it.id == id }
        recents = recents.filterNot { it.id == id }
        prefs.edit()
            .putString(KEY_CUSTOM, stationsToJson(customStations))
            .putString(KEY_FAVORITES, stationsToJson(favorites))
            .putString(KEY_RECENTS, stationsToJson(recents))
            .apply()
    }

    fun applyTheme(value: String) {
        theme = value
        prefs.edit().putString(KEY_THEME, value).apply()
    }

    fun toggleTheme() = applyTheme(if (isDark) "light" else "dark")

    fun applyVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_VOLUME, volume).apply()
    }

    fun searchLibrary(query: String): List<Station> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return favorites
        return favorites.filter {
            it.name.lowercase(Locale.ROOT).contains(q) ||
                it.country.lowercase(Locale.ROOT).contains(q) ||
                it.tags.any { tag -> tag.lowercase(Locale.ROOT).contains(q) }
        }
    }

    private companion object {
        const val KEY_FAVORITES = "favorites"
        const val KEY_RECENTS = "recents"
        const val KEY_CUSTOM = "custom"
        const val KEY_THEME = "theme"
        const val KEY_VOLUME = "volume"
    }
}
