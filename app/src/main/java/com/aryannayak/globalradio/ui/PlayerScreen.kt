package com.aryannayak.globalradio.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aryannayak.globalradio.data.Library
import com.aryannayak.globalradio.player.PlayerController
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun PlayerScreen(
    player: PlayerController,
    library: Library,
    onClose: () -> Unit
) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    val station = player.current

    if (station == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Nothing is playing",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.muted
            )
        }
        return
    }

    val toast: (String) -> Unit = { message ->
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // A live tape counter. It gives the session a sense of moving time even
    // though a broadcast has no seekable progress.
    var elapsed by remember(station.id) { mutableLongStateOf(0L) }
    LaunchedEffect(station.id, player.isPlaying) {
        if (!player.isPlaying) return@LaunchedEffect
        val base = SystemClock.elapsedRealtime() - elapsed * 1000L
        while (true) {
            elapsed = (SystemClock.elapsedRealtime() - base) / 1000L
            delay(1000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Close player",
                    tint = palette.ink,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            MonoLabel("NOW PLAYING", color = palette.muted)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "${station.name} · ${station.streamUrl}"
                    )
                }
                runCatching {
                    context.startActivity(Intent.createChooser(send, "Share station"))
                }
            }) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "Share station",
                    tint = palette.ink,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        if (player.error != null) {
            Spacer(Modifier.height(6.dp))
            Surface(
                color = palette.accent.copy(alpha = 0.12f),
                shape = RoundedCornerShape(3.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = player.error ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "RETRY",
                        fontFamily = Mono,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.accent,
                        modifier = Modifier
                            .clickable { player.retry() }
                            .padding(4.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "NEXT",
                        fontFamily = Mono,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.muted,
                        modifier = Modifier
                            .clickable { player.next() }
                            .padding(4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val artSize = minOf(maxWidth * 0.72f, 340.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(artSize + 30.dp),
                contentAlignment = Alignment.Center
            ) {
                TickRing(
                    modifier = Modifier.size(artSize + 26.dp),
                    color = palette.ink,
                    active = player.isPlaying
                )
                Artwork(
                    station = station,
                    size = artSize,
                    modifier = Modifier.align(Alignment.Center),
                    corner = 6.dp
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                MonoLabel(
                    text = listOf(station.flag, station.place, station.quality)
                        .filter { it.isNotBlank() }
                        .joinToString("  "),
                    color = palette.accent
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (station.tags.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = station.tags.take(4).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = { library.toggleFavorite(station) }) {
                Icon(
                    imageVector = if (library.isFavorite(station.id)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favourite",
                    tint = if (library.isFavorite(station.id)) palette.accent else palette.dim,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Waveform(
            playing = player.isPlaying,
            color = palette.accent,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        )
        Spacer(Modifier.height(8.dp))
        MonoLabel(
            text = when {
                player.isBuffering -> "TUNING THE STREAM…"
                player.isPlaying -> "LIVE BROADCAST  ·  ${clock(elapsed)}"
                else -> "PAUSED  ·  ${clock(elapsed)}"
            },
            color = if (player.isPlaying) palette.accent else palette.dim
        )

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { player.shuffleFrom(library.recents.ifEmpty { listOf(station) }) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle recent stations",
                    tint = palette.muted,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            IconButton(
                onClick = { player.previous() },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous station",
                    tint = palette.ink,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .clickable { player.toggleCurrent() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (player.isPlaying) "Pause" else "Play",
                    tint = Color(0xFF1A0B07),
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            IconButton(
                onClick = { player.next() },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Next station",
                    tint = palette.ink,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            IconButton(
                onClick = {
                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clip?.setPrimaryClip(ClipData.newPlainText("Stream URL", station.streamUrl))
                    toast("Stream URL copied")
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Copy stream URL",
                    tint = palette.muted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { player.toggleMute() }) {
                Icon(
                    imageVector = if (player.volume == 0f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = "Mute",
                    tint = palette.muted,
                    modifier = Modifier.size(19.dp)
                )
            }
            Slider(
                value = player.volume,
                onValueChange = { player.changeVolume(it) },
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.line
                )
            )
            Spacer(Modifier.width(10.dp))
            MonoLabel("${(player.volume * 100).toInt()}%", color = palette.dim)
        }

        Spacer(Modifier.height(22.dp))

        MonoLabel("SLEEP TIMER", color = palette.dim)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "1h", 90 to "90m").forEach { option ->
                Pill(
                    text = option.second,
                    selected = player.sleepMinutes == option.first,
                    onClick = { player.setSleepTimer(option.first) }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Surface(
            color = palette.panel,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, palette.line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                DetailLine("STREAM", station.streamUrl)
                Spacer(Modifier.height(9.dp))
                DetailLine("CODEC", station.quality.ifBlank { "Unknown" })
                Spacer(Modifier.height(9.dp))
                DetailLine(
                    "COUNTRY",
                    listOf(station.flag, station.place).filter { it.isNotBlank() }.joinToString(" ")
                )
                Spacer(Modifier.height(9.dp))
                DetailLine("VOTES", station.votes.toString())
                val homepage = station.homepage
                if (!homepage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(homepage)))
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OPEN STATION WEBSITE",
                            fontFamily = Mono,
                            fontSize = 9.sp,
                            letterSpacing = 1.2.sp,
                            color = palette.accent,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))
    }
}

private fun clock(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    val palette = LocalPalette.current
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.width(70.dp)) {
            MonoLabel(label, color = palette.dim)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = palette.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
