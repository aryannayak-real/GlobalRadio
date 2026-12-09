package com.aryannayak.globalradio.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aryannayak.globalradio.data.Country
import com.aryannayak.globalradio.data.Facet
import com.aryannayak.globalradio.data.Library
import com.aryannayak.globalradio.data.RadioApi
import com.aryannayak.globalradio.data.Station
import com.aryannayak.globalradio.data.WorldStats
import com.aryannayak.globalradio.player.PlayerController
import java.util.Locale

private val MOODS = listOf(
    "jazz", "classical", "rock", "electronic", "hip hop", "news", "talk",
    "ambient", "reggae", "metal", "folk", "blues", "soul", "latin",
    "bollywood", "oldies", "country", "funk", "punk", "gospel"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    player: PlayerController,
    library: Library,
    onOpenSearch: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenTune: () -> Unit,
    onOpenCountry: (Country) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenPlayer: () -> Unit
) {
    val palette = LocalPalette.current
    var trending by remember { mutableStateOf<List<Station>>(emptyList()) }
    var countries by remember { mutableStateOf<List<Country>>(emptyList()) }
    var tags by remember { mutableStateOf<List<Facet>>(emptyList()) }
    var stats by remember { mutableStateOf<WorldStats?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            trending = RadioApi.topStations(60)
            stats = runCatching { RadioApi.stats() }.getOrNull()
            countries = runCatching { RadioApi.countries() }
                .getOrDefault(emptyList())
                .take(8)
            tags = runCatching { RadioApi.tags(160) }.getOrDefault(emptyList())
        } catch (e: Exception) {
            error = e.message ?: "Could not reach the radio directory"
        }
        loading = false
    }

    val featured = remember(trending) { trending.shuffled().firstOrNull() }
    val tagCounts = remember(tags) { tags.associate { it.name.lowercase(Locale.ROOT) to it.count } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonoLabel("MERIDIAN · WORLD RADIO", color = palette.ink)
                    Spacer(Modifier.weight(1f))
                    LiveDot(active = player.isPlaying, color = palette.accent)
                    Spacer(Modifier.width(7.dp))
                    MonoLabel(
                        if (player.isPlaying) "ON AIR" else "STANDBY",
                        color = if (player.isPlaying) palette.accent else palette.dim
                    )
                }
                Spacer(Modifier.height(30.dp))
                Text(
                    text = "Every corner\nof the dial.",
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.ink
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Live radio from every country on the map. No account, no algorithm — just the world, broadcasting.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
                Spacer(Modifier.height(20.dp))
                SearchLauncher(onClick = onOpenSearch)
                Spacer(Modifier.height(10.dp))
                TuneTeaser(onClick = onOpenTune)
                Spacer(Modifier.height(20.dp))
                StatStrip(stats)
            }
        }

        if (loading && trending.isEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                LoadingRows(6)
            }
        } else if (trending.isEmpty()) {
            item {
                ErrorState(
                    message = error ?: "Nothing came back from the directory.",
                    onRetry = { reload += 1 }
                )
            }
        } else {
            if (featured != null) {
                item {
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 30.dp)) {
                        MonoLabel("EDITOR'S PICK", color = palette.dim)
                        Spacer(Modifier.height(8.dp))
                        FeatureCard(
                            station = featured,
                            playing = player.current?.id == featured.id && player.isPlaying,
                            onPlay = {
                                player.playQueue(trending, featured)
                                library.addRecent(featured)
                                onOpenPlayer()
                            }
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Live now",
                    kicker = "MOST TUNED IN",
                    action = "Browse",
                    onAction = onOpenExplore
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(trending.take(20), key = { it.id }) { station ->
                        StationCard(
                            station = station,
                            playing = player.current?.id == station.id && player.isPlaying,
                            onPlay = {
                                player.playQueue(trending, station)
                                library.addRecent(station)
                            }
                        )
                    }
                }
            }

            if (countries.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Around the world",
                        kicker = "EVERY CONTINENT",
                        action = "All countries",
                        onAction = onOpenExplore
                    )
                }
                item {
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        countries.chunked(2).forEach { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { country ->
                                    CountryTile(
                                        country = country,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onOpenCountry(country) }
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Tune by mood",
                    kicker = "GENRES & FORMATS"
                )
            }
            item {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    MOODS.forEach { mood ->
                        val count = tagCounts[mood]
                        Pill(
                            text = if (count != null) "$mood  ${compact(count)}" else mood,
                            onClick = { onOpenTag(mood) }
                        )
                    }
                }
            }

            val recent = library.recents
            if (recent.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Back on the dial",
                        kicker = "RECENTLY PLAYED"
                    )
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recent.take(12), key = { it.id }) { station ->
                            StationCard(
                                station = station,
                                playing = player.current?.id == station.id && player.isPlaying,
                                onPlay = {
                                    player.playQueue(recent, station)
                                    library.addRecent(station)
                                }
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(34.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    MonoLabel(
                        text = "DATA FROM RADIO BROWSER · ${stats?.stations?.let { compact(it) } ?: "68,000+"} STATIONS",
                        color = palette.dim
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun TuneTeaser(onClick: () -> Unit) {
    val palette = LocalPalette.current
    Surface(
        color = palette.panel,
        shape = RoundedCornerShape(4.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.line),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Radio,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel("THE ANALOG TUNER", color = palette.dim)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Turn the dial by hand",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink
                )
            }
            MonoLabel("88—108", color = palette.dim)
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.dim,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun FeatureCard(
    station: Station,
    playing: Boolean,
    onPlay: () -> Unit
) {
    val palette = LocalPalette.current
    Surface(
        color = palette.panel,
        shape = RoundedCornerShape(4.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.line),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Artwork(station, 82.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                MonoLabel(station.place, color = palette.accent)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = station.quality.ifBlank { "LIVE STREAM" },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = Color(0xFF1A0B07),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun CountryTile(
    country: Country,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalPalette.current
    Surface(
        color = palette.panel,
        shape = RoundedCornerShape(3.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.line),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = countryFlagFor(country.code), fontSize = 18.sp)
            Spacer(Modifier.width(9.dp))
            Column {
                Text(
                    text = country.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MonoLabel("${compact(country.count)} STATIONS", color = palette.dim)
            }
        }
    }
}

@Composable
private fun StatStrip(stats: WorldStats?) {
    val palette = LocalPalette.current
    val stations = stats?.let { compact(it.stations) } ?: "68k+"
    val countries = stats?.countries?.toString() ?: "235"
    val tags = stats?.let { compact(it.tags) } ?: "12k"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.line, RoundedCornerShape(3.dp))
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatCell(stations, "STATIONS", Modifier.weight(1f))
        Box(Modifier.width(1.dp).height(26.dp).background(palette.line))
        StatCell(countries, "COUNTRIES", Modifier.weight(1f))
        Box(Modifier.width(1.dp).height(26.dp).background(palette.line))
        StatCell(tags, "GENRES", Modifier.weight(1f))
    }
}

@Composable
private fun StatCell(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = Serif,
            fontSize = 20.sp,
            color = palette.ink
        )
        Spacer(Modifier.height(2.dp))
        MonoLabel(label, color = palette.dim)
    }
}

private fun compact(value: Int): String =
    if (value >= 1000) String.format(Locale.US, "%,d", value) else value.toString()

@Composable
private fun countryFlagFor(code: String): String =
    com.aryannayak.globalradio.data.countryFlag(code)
