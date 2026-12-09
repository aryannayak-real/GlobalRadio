package com.aryannayak.globalradio.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aryannayak.globalradio.data.Library
import com.aryannayak.globalradio.data.RadioApi
import com.aryannayak.globalradio.data.Station
import com.aryannayak.globalradio.player.PlayerController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val QUICK_GENRES = listOf(
    "jazz", "classical", "rock", "electronic", "hip hop",
    "news", "reggae", "ambient", "latin", "bollywood"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    player: PlayerController,
    library: Library,
    onOpenPlayer: () -> Unit
) {
    val palette = LocalPalette.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var codec by remember { mutableStateOf("") }
    var bitrate by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf<List<Station>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, tag, codec, bitrate, reload) {
        if (query.isNotBlank()) delay(340)
        loading = true
        error = null
        try {
            results = RadioApi.search(
                query = query.trim(),
                tag = tag,
                codec = codec,
                minBitrate = bitrate,
                order = "clickcount",
                limit = 60
            )
        } catch (e: Exception) {
            error = e.message ?: "Search is unavailable"
            results = emptyList()
        }
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
            MonoLabel("FIND A FREQUENCY", color = palette.dim)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Search",
                style = MaterialTheme.typography.displayMedium,
                color = palette.ink
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(3.dp),
                placeholder = {
                    Text(
                        "Station, city, country or genre",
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
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.muted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                } else null,
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    cursorColor = palette.accent,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.line,
                    focusedContainerColor = palette.panel,
                    unfocusedContainerColor = palette.panel
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf("" to "Any codec", "mp3" to "MP3", "aac" to "AAC").forEach { option ->
                    Pill(
                        text = option.second,
                        selected = codec == option.first,
                        onClick = { codec = option.first }
                    )
                }
                listOf(0 to "Any bitrate", 64 to "64k+", 128 to "128k+").forEach { option ->
                    Pill(
                        text = option.second,
                        selected = bitrate == option.first,
                        onClick = { bitrate = option.first }
                    )
                }
            }

            if (tag.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(text = "$tag  ×", selected = true, onClick = { tag = "" })
                }
            }

            if (query.isBlank() && tag.isBlank()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    QUICK_GENRES.forEach { genre ->
                        Pill(text = genre, onClick = { tag = genre })
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(
                    text = if (loading) "SEARCHING…" else "${formatCount(results.size)} STATIONS",
                    color = palette.dim
                )
                Spacer(Modifier.weight(1f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable {
                            scope.launch {
                                val pool = if (results.isNotEmpty()) {
                                    results
                                } else {
                                    runCatching { RadioApi.randomStations(20) }
                                        .getOrDefault(emptyList())
                                }
                                if (pool.isNotEmpty()) {
                                    player.shuffleFrom(pool)
                                    onOpenPlayer()
                                }
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "SURPRISE ME",
                        fontFamily = Mono,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.accent
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        Box(Modifier.weight(1f)) {
            when {
                loading && results.isEmpty() -> LoadingRows(8)
                error != null && results.isEmpty() -> ErrorState(
                    message = error!!,
                    onRetry = { reload += 1 }
                )
                results.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No signal found",
                    message = "Try a different name, or tap a genre to browse."
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(results, key = { it.id }) { station ->
                        StationRow(
                            station = station,
                            playing = player.current?.id == station.id && player.isPlaying,
                            favorite = library.isFavorite(station.id),
                            onClick = {
                                player.playQueue(results, station)
                                library.addRecent(station)
                                onOpenPlayer()
                            },
                            onToggleFavorite = { library.toggleFavorite(station) }
                        )
                    }
                }
            }
        }
    }
}
