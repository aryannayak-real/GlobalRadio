package com.aryannayak.globalradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aryannayak.globalradio.data.Country
import com.aryannayak.globalradio.data.CuratedApi
import com.aryannayak.globalradio.data.Facet
import com.aryannayak.globalradio.data.Library
import com.aryannayak.globalradio.data.RadioApi
import com.aryannayak.globalradio.data.Station
import com.aryannayak.globalradio.data.countryFlag
import com.aryannayak.globalradio.player.PlayerController
import kotlinx.coroutines.launch
import java.util.Locale

private const val PAGE_SIZE = 50

enum class BrowseKind { COUNTRY, TAG, LANGUAGE }

@Composable
fun ExploreScreen(
    player: PlayerController,
    library: Library,
    onOpenCountry: (Country) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenLanguage: (String) -> Unit,
    onOpenPlayer: () -> Unit
) {
    val palette = LocalPalette.current
    var tab by remember { mutableIntStateOf(0) }
    var countries by remember { mutableStateOf<List<Country>>(emptyList()) }
    var tags by remember { mutableStateOf<List<Facet>>(emptyList()) }
    var languages by remember { mutableStateOf<List<Facet>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            if (countries.isEmpty()) countries = RadioApi.countries()
            if (tags.isEmpty()) tags = RadioApi.tags(220)
            if (languages.isEmpty()) languages = RadioApi.languages(220)
        } catch (e: Exception) {
            error = e.message ?: "Could not load the directory"
        }
        loading = false
    }

    val needle = query.trim().lowercase(Locale.ROOT)
    val filteredCountries = remember(countries, needle) {
        if (needle.isEmpty()) countries
        else countries.filter { it.name.lowercase(Locale.ROOT).contains(needle) || it.code.lowercase(Locale.ROOT) == needle }
    }
    val filteredTags = remember(tags, needle) {
        if (needle.isEmpty()) tags else tags.filter { it.name.lowercase(Locale.ROOT).contains(needle) }
    }
    val filteredLanguages = remember(languages, needle) {
        if (needle.isEmpty()) languages else languages.filter { it.name.lowercase(Locale.ROOT).contains(needle) }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
            MonoLabel("THE DIRECTORY", color = palette.dim)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Explore the airwaves",
                style = MaterialTheme.typography.displayMedium,
                color = palette.ink
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Every country, genre and language that is on air right now.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted
            )
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(3.dp),
                placeholder = {
                    Text(
                        "Filter this list",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.dim
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    cursorColor = palette.accent,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.line,
                    focusedContainerColor = palette.panel,
                    unfocusedContainerColor = palette.panel,
                    focusedLeadingIconColor = palette.muted,
                    unfocusedLeadingIconColor = palette.muted
                )
            )
            Spacer(Modifier.height(14.dp))
            val tabs = listOf("Countries", "Genres", "Languages", "Curated")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(tabs) { label ->
                    Pill(
                        text = label,
                        selected = tab == tabs.indexOf(label),
                        onClick = { tab = tabs.indexOf(label) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Box(Modifier.weight(1f)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LoadingRows(8)
                }
                error != null -> ErrorState(message = error!!, onRetry = { reload += 1 })
                tab == 0 -> FacetList(
                    rows = filteredCountries.map {
                        FacetRowData(
                            title = it.name,
                            count = it.count,
                            leading = countryFlag(it.code),
                            onClick = { onOpenCountry(it) }
                        )
                    }
                )
                tab == 1 -> FacetList(
                    rows = filteredTags.map {
                        FacetRowData(
                            title = it.name,
                            count = it.count,
                            leading = null,
                            onClick = { onOpenTag(it.name) }
                        )
                    }
                )
                tab == 2 -> FacetList(
                    rows = filteredLanguages.map {
                        FacetRowData(
                            title = it.name,
                            count = it.count,
                            leading = null,
                            onClick = { onOpenLanguage(it.name) }
                        )
                    }
                )
                else -> CuratedTab(
                    player = player,
                    library = library,
                    query = needle,
                    onOpenPlayer = onOpenPlayer
                )
            }
        }
    }
}

@Composable
private fun CuratedTab(
    player: PlayerController,
    library: Library,
    query: String,
    onOpenPlayer: () -> Unit
) {
    val palette = LocalPalette.current
    var soma by remember { mutableStateOf<List<Station>>(emptyList()) }
    var paradise by remember { mutableStateOf<List<Station>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            soma = CuratedApi.somaFm()
            paradise = CuratedApi.radioParadise()
        } catch (e: Exception) {
            error = e.message ?: "Could not reach the curated stations"
        }
        loading = false
    }

    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LoadingRows(8)
        }
        return
    }
    if (error != null) {
        ErrorState(message = error!!, onRetry = { reload += 1 })
        return
    }

    val somaFiltered = soma.filter { query.isBlank() || it.name.lowercase(Locale.ROOT).contains(query) }
    val paradiseFiltered = paradise.filter { query.isBlank() || it.name.lowercase(Locale.ROOT).contains(query) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 26.dp)
    ) {
        item {
            SectionHeader(
                title = "SomaFM",
                kicker = "LISTENER SUPPORTED · SAN FRANCISCO"
            )
        }
        items(somaFiltered, key = { it.id }) { station ->
            StationRow(
                station = station,
                playing = player.current?.id == station.id && player.isPlaying,
                favorite = library.isFavorite(station.id),
                onClick = {
                    player.playQueue(somaFiltered, station)
                    library.addRecent(station)
                    onOpenPlayer()
                },
                onToggleFavorite = { library.toggleFavorite(station) }
            )
        }
        item {
            SectionHeader(
                title = "Radio Paradise",
                kicker = "HAND MIXED · CALIFORNIA"
            )
        }
        items(paradiseFiltered, key = { it.id }) { station ->
            StationRow(
                station = station,
                playing = player.current?.id == station.id && player.isPlaying,
                favorite = library.isFavorite(station.id),
                onClick = {
                    player.playQueue(paradiseFiltered, station)
                    library.addRecent(station)
                    onOpenPlayer()
                },
                onToggleFavorite = { library.toggleFavorite(station) }
            )
        }
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Text(
                    text = "Both services are free and listener-supported. " +
                        "If you love a channel, buy them a coffee.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dim
                )
            }
        }
    }
}

private data class FacetRowData(
    val title: String,
    val count: Int,
    val leading: String?,
    val onClick: () -> Unit
)

@Composable
private fun FacetList(rows: List<FacetRowData>) {
    val palette = LocalPalette.current
    if (rows.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Search,
            title = "Nothing here",
            message = "No matches in this part of the directory."
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(rows, key = { it.title }) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = row.onClick)
                    .padding(horizontal = 20.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (row.leading != null) {
                    Text(text = row.leading, fontSize = 17.sp)
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = row.title.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MonoLabel(formatCount(row.count), color = palette.dim)
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.dim,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp)
                    .height(1.dp)
                    .background(palette.line.copy(alpha = 0.6f))
            )
        }
    }
}

@Composable
fun BrowseScreen(
    title: String,
    subtitle: String,
    flag: String?,
    kind: BrowseKind,
    value: String,
    player: PlayerController,
    library: Library,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val palette = LocalPalette.current
    var sort by remember { mutableStateOf("clickcount") }
    var stations by remember { mutableStateOf<List<Station>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var canLoadMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val fetch: suspend (Int) -> List<Station> = { offset ->
        RadioApi.search(
            countryCode = if (kind == BrowseKind.COUNTRY) value else "",
            tag = if (kind == BrowseKind.TAG) value else "",
            language = if (kind == BrowseKind.LANGUAGE) value else "",
            order = sort,
            reverse = sort != "name",
            limit = PAGE_SIZE,
            offset = offset
        )
    }

    LaunchedEffect(sort, reload) {
        loading = true
        error = null
        stations = emptyList()
        canLoadMore = false
        try {
            val page = fetch(0)
            stations = page
            canLoadMore = page.size >= PAGE_SIZE
        } catch (e: Exception) {
            error = e.message ?: "Could not load stations"
        }
        loading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 26.dp)
    ) {
        item {
            Column {
                BackBar(title = "", onBack = onBack)
                Column(Modifier.padding(horizontal = 20.dp)) {
                    if (flag != null) {
                        Text(text = flag, fontSize = 30.sp)
                        Spacer(Modifier.height(8.dp))
                    }
                    MonoLabel(subtitle, color = palette.accent)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = title.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.ink
                    )
                    Spacer(Modifier.height(16.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(
                            listOf(
                                "clickcount" to "Popular",
                                "votes" to "Most loved",
                                "name" to "A–Z"
                            )
                        ) { option ->
                            Pill(
                                text = option.second,
                                selected = sort == option.first,
                                onClick = {
                                    if (sort != option.first) sort = option.first
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.line)
                )
            }
        }

        when {
            loading -> item { LoadingRows(8) }
            error != null -> item {
                ErrorState(message = error!!, onRetry = { reload += 1 })
            }
            stations.isEmpty() -> item {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Nothing on this frequency",
                    message = "No working streams were found here."
                )
            }
            else -> {
                items(stations, key = { it.id }) { station ->
                    StationRow(
                        station = station,
                        playing = player.current?.id == station.id && player.isPlaying,
                        favorite = library.isFavorite(station.id),
                        onClick = {
                            player.playQueue(stations, station)
                            library.addRecent(station)
                            onOpenPlayer()
                        },
                        onToggleFavorite = { library.toggleFavorite(station) }
                    )
                }
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (loadingMore) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else if (canLoadMore) {
                            TextButton(onClick = {
                                loadingMore = true
                                scope.launch {
                                    try {
                                        val page = fetch(stations.size)
                                        stations = stations + page
                                        canLoadMore = page.size >= PAGE_SIZE
                                    } catch (_: Exception) {
                                    }
                                    loadingMore = false
                                }
                            }) {
                                Text(
                                    "Load more stations",
                                    fontFamily = Grotesk,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatCount(value: Int): String =
    if (value >= 1000) String.format(Locale.US, "%,d", value) else value.toString()
