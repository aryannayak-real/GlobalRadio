package com.aryannayak.globalradio.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aryannayak.globalradio.data.Library
import com.aryannayak.globalradio.data.Station
import com.aryannayak.globalradio.player.PlayerController

@Composable
fun LibraryScreen(
    library: Library,
    player: PlayerController,
    onOpenPlayer: () -> Unit
) {
    val palette = LocalPalette.current
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 10.dp, top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                MonoLabel("YOUR SHELF", color = palette.dim)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.ink
                )
            }
            IconButton(onClick = { library.toggleTheme() }) {
                Icon(
                    imageVector = if (library.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (library.isDark) "Switch to paper theme" else "Switch to dark theme",
                    tint = palette.muted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Pill(
                text = "Favourites ${library.favorites.size}",
                selected = tab == 0,
                onClick = { tab = 0 }
            )
            Pill(
                text = "Recent",
                selected = tab == 1,
                onClick = { tab = 1 }
            )
            Pill(
                text = "My streams",
                selected = tab == 2,
                onClick = { tab = 2 }
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.line)
        )

        Box(Modifier.weight(1f)) {
            when (tab) {
                0 -> StationList(
                    stations = library.favorites,
                    emptyTitle = "Nothing saved yet",
                    emptyMessage = "Tap the heart on any station and it will land here.",
                    emptyIcon = Icons.Rounded.FavoriteBorder,
                    player = player,
                    library = library,
                    onOpenPlayer = onOpenPlayer
                )
                1 -> Column(Modifier.fillMaxSize()) {
                    if (library.recents.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.History,
                            title = "No listening history",
                            message = "Stations you play will show up here."
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonoLabel("LAST 40 STATIONS", color = palette.dim)
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "CLEAR",
                                fontFamily = Mono,
                                fontSize = 9.sp,
                                letterSpacing = 1.2.sp,
                                color = palette.accent,
                                modifier = Modifier
                                    .clickable { library.clearRecents() }
                                    .padding(4.dp)
                            )
                        }
                        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(library.recents, key = { it.id }) { station ->
                                StationRow(
                                    station = station,
                                    playing = player.current?.id == station.id && player.isPlaying,
                                    favorite = library.isFavorite(station.id),
                                    onClick = {
                                        player.playQueue(library.recents, station)
                                        library.addRecent(station)
                                        onOpenPlayer()
                                    },
                                    onToggleFavorite = { library.toggleFavorite(station) }
                                )
                            }
                        }
                    }
                }
                else -> Column(Modifier.fillMaxSize()) {
                    AddStreamButton(onClick = { showAdd = true })
                    if (library.customStations.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.Radio,
                            title = "Bring your own stream",
                            message = "Paste any internet radio URL and it becomes part of your dial."
                        )
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(library.customStations, key = { it.id }) { station ->
                                StationRow(
                                    station = station,
                                    playing = player.current?.id == station.id && player.isPlaying,
                                    favorite = library.isFavorite(station.id),
                                    onClick = {
                                        player.playQueue(library.customStations, station)
                                        library.addRecent(station)
                                        onOpenPlayer()
                                    },
                                    onToggleFavorite = { library.toggleFavorite(station) },
                                    trailing = {
                                        IconButton(
                                            onClick = { library.removeCustomStation(station.id) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Delete stream",
                                                tint = palette.dim,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            MonoLabel("MERIDIAN 2.0 · STATIONS VIA RADIO BROWSER", color = palette.dim)
        }
    }

    if (showAdd) {
        AddStreamDialog(
            onDismiss = { showAdd = false },
            onAdd = { name, url ->
                library.addCustomStation(name, url)
                showAdd = false
            }
        )
    }
}

@Composable
private fun StationList(
    stations: List<Station>,
    emptyTitle: String,
    emptyMessage: String,
    emptyIcon: androidx.compose.ui.graphics.vector.ImageVector,
    player: PlayerController,
    library: Library,
    onOpenPlayer: () -> Unit
) {
    if (stations.isEmpty()) {
        EmptyState(icon = emptyIcon, title = emptyTitle, message = emptyMessage)
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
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
    }
}

@Composable
private fun AddStreamButton(onClick: () -> Unit) {
    val palette = LocalPalette.current
    Surface(
        color = palette.panel,
        shape = RoundedCornerShape(3.dp),
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = "Add a stream URL",
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                modifier = Modifier.weight(1f)
            )
            MonoLabel("CUSTOM", color = palette.dim)
        }
    }
}

@Composable
private fun AddStreamDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    val palette = LocalPalette.current
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        titleContentColor = palette.ink,
        textContentColor = palette.muted,
        shape = RoundedCornerShape(4.dp),
        title = {
            Text(
                text = "Add a stream",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.ink
            )
        },
        text = {
            Column {
                Text(
                    text = "Any direct MP3, AAC or HLS stream URL will work.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
                Spacer(Modifier.height(14.dp))
                DialogField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "Station name"
                )
                Spacer(Modifier.height(10.dp))
                DialogField(
                    value = url,
                    onValueChange = {
                        url = it
                        invalid = false
                    },
                    placeholder = "https://stream.example.com/radio",
                    isError = invalid
                )
                if (invalid) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Enter a full http:// or https:// URL",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accent
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmed = url.trim()
                if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                    invalid = true
                } else {
                    onAdd(name.trim(), trimmed)
                }
            }) {
                Text(
                    "Add station",
                    fontFamily = Grotesk,
                    fontWeight = FontWeight.Medium,
                    color = palette.accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontFamily = Grotesk, color = palette.muted)
            }
        }
    )
}

@Composable
private fun DialogField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isError: Boolean = false
) {
    val palette = LocalPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(3.dp),
        placeholder = {
            Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = palette.dim)
        },
        textStyle = MaterialTheme.typography.bodyMedium,
        isError = isError,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.ink,
            unfocusedTextColor = palette.ink,
            cursorColor = palette.accent,
            focusedBorderColor = if (isError) palette.accent else palette.accent,
            unfocusedBorderColor = if (isError) palette.accent else palette.line,
            focusedContainerColor = palette.bg,
            unfocusedContainerColor = palette.bg
        )
    )
}
