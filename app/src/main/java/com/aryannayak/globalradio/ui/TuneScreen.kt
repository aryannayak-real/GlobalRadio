package com.aryannayak.globalradio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aryannayak.globalradio.data.Library
import com.aryannayak.globalradio.data.RadioApi
import com.aryannayak.globalradio.data.Station
import com.aryannayak.globalradio.player.PlayerController
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The nostalgic part: a physical-feeling FM dial. The scale is cosmetic, but
 * every needle position is a real, working station from the directory.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TuneScreen(
    player: PlayerController,
    library: Library
) {
    val palette = LocalPalette.current
    var pool by remember { mutableStateOf<List<Station>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var scanning by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val fetched = RadioApi.topStations(75)
            pool = fetched
            val playingId = player.current?.id
            index = fetched.indexOfFirst { it.id == playingId }.takeIf { it >= 0 } ?: 0
        } catch (e: Exception) {
            error = e.message ?: "Could not reach the radio directory"
        }
        loading = false
    }

    LaunchedEffect(pool.size) {
        if (pool.isNotEmpty() && index !in pool.indices) index = 0
    }

    // Scan walks the band every few seconds and plays each stop.
    LaunchedEffect(scanning, pool) {
        if (!scanning || pool.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(6500)
            index = (index + 1) % pool.size
            val station = pool[index]
            player.playQueue(pool, station)
            library.addRecent(station)
        }
    }

    val station = pool.getOrNull(index)
    val fraction = if (pool.size > 1) index.toFloat() / (pool.size - 1) else 0f
    val mhz = 88.0 + fraction * 20.0
    val freqText = String.format(Locale.US, "%.1f", mhz)

    val playCurrent: () -> Unit = {
        val selected = pool.getOrNull(index)
        if (selected != null) {
            player.playQueue(pool, selected)
            library.addRecent(selected)
        }
    }

    val step: (Int) -> Unit = { delta ->
        scanning = false
        if (pool.isNotEmpty()) {
            index = (index + delta + pool.size) % pool.size
            playCurrent()
        }
    }

    val indexFor: (Float, Int) -> Int = { x, width ->
        if (pool.size <= 1 || width <= 0) {
            0
        } else {
            val pad = width * 0.045f
            val usable = (width - pad * 2).coerceAtLeast(1f)
            val f = ((x - pad) / usable).coerceIn(0f, 1f)
            (f * (pool.size - 1)).roundToInt()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 30.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("THE TUNER · BAND II", color = palette.dim)
            Spacer(Modifier.weight(1f))
            LiveDot(active = scanning || player.isPlaying, color = palette.accent)
            Spacer(Modifier.width(7.dp))
            MonoLabel(
                text = when {
                    scanning -> "SCANNING"
                    player.isPlaying -> "ON AIR"
                    else -> "STANDBY"
                },
                color = if (scanning || player.isPlaying) palette.accent else palette.dim
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Turn the dial.",
            style = MaterialTheme.typography.displayMedium,
            color = palette.ink
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = "Seventy-five live stations on one band. Drag the needle, let go, and listen.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted
        )

        Spacer(Modifier.height(20.dp))

        when {
            loading -> {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingRows(4)
                }
            }
            error != null -> ErrorState(
                message = error!!,
                onRetry = { reload += 1 }
            )
            station == null -> EmptyState(
                icon = Icons.Rounded.Radio,
                title = "The band is empty",
                message = "No stations came back from the directory."
            )
            else -> {
                Surface(
                    color = palette.panel,
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = freqText,
                                fontFamily = Serif,
                                fontSize = 48.sp,
                                color = palette.ink
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "MHz",
                                fontFamily = Mono,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                                color = palette.dim,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                            Spacer(Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                MonoLabel(
                                    text = if (scanning) "AUTO SCAN" else "MANUAL",
                                    color = if (scanning) palette.accent else palette.muted
                                )
                                Spacer(Modifier.height(4.dp))
                                MonoLabel("${pool.size} STOPS", color = palette.dim)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(128.dp)
                                .pointerInput(pool) {
                                    detectTapGestures { offset ->
                                        scanning = false
                                        index = indexFor(offset.x, size.width)
                                        playCurrent()
                                    }
                                }
                                .pointerInput(pool) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            scanning = false
                                            index = indexFor(offset.x, size.width)
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            change.consume()
                                            index = indexFor(change.position.x, size.width)
                                        },
                                        onDragEnd = { playCurrent() },
                                        onDragCancel = { }
                                    )
                                }
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val pad = size.width * 0.045f
                                val usable = size.width - pad * 2
                                val baseline = size.height * 0.66f

                                drawLine(
                                    color = palette.line,
                                    start = Offset(pad, baseline),
                                    end = Offset(size.width - pad, baseline),
                                    strokeWidth = 1.dp.toPx()
                                )

                                for (i in 0..100) {
                                    val x = pad + usable * (i / 100f)
                                    val long = i % 10 == 0
                                    val mid = i % 5 == 0
                                    val h = when {
                                        long -> 19.dp.toPx()
                                        mid -> 12.dp.toPx()
                                        else -> 6.dp.toPx()
                                    }
                                    drawLine(
                                        color = if (long) palette.ink.copy(alpha = 0.62f)
                                        else palette.muted.copy(alpha = 0.3f),
                                        start = Offset(x, baseline - h),
                                        end = Offset(x, baseline),
                                        strokeWidth = if (long) 1.6.dp.toPx() else 1.dp.toPx()
                                    )
                                }

                                pool.forEachIndexed { i, _ ->
                                    val x = if (pool.size > 1) {
                                        pad + usable * (i.toFloat() / (pool.size - 1))
                                    } else {
                                        pad + usable / 2f
                                    }
                                    drawCircle(
                                        color = if (i == index) {
                                            palette.accent
                                        } else {
                                            palette.muted.copy(alpha = 0.28f)
                                        },
                                        radius = if (i == index) 3.2.dp.toPx() else 1.2.dp.toPx(),
                                        center = Offset(x, baseline + 11.dp.toPx())
                                    )
                                }

                                val nx = pad + usable * fraction
                                drawLine(
                                    color = palette.accent,
                                    start = Offset(nx, 8.dp.toPx()),
                                    end = Offset(nx, baseline + 15.dp.toPx()),
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawCircle(
                                    color = palette.accent,
                                    radius = 5.5.dp.toPx(),
                                    center = Offset(nx, baseline)
                                )
                                drawCircle(
                                    color = palette.panel,
                                    radius = 2.dp.toPx(),
                                    center = Offset(nx, baseline)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("88", "92", "96", "100", "104", "108").forEach {
                                Text(
                                    text = it,
                                    fontFamily = Mono,
                                    fontSize = 8.sp,
                                    color = palette.dim
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        MonoLabel(
                            text = listOf(station.flag, station.place, station.quality)
                                .filter { it.isNotBlank() }
                                .joinToString("  "),
                            color = palette.accent
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = station.name,
                            style = MaterialTheme.typography.headlineLarge,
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
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Artwork(station, 76.dp, corner = 4.dp)
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { step(-1) }, modifier = Modifier.size(52.dp)) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous station",
                            tint = palette.ink,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(22.dp))
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .clickable {
                                if (player.current?.id == station.id) {
                                    player.toggleCurrent()
                                } else {
                                    playCurrent()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (player.current?.id == station.id && player.isPlaying) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (player.isPlaying) "Pause" else "Play",
                            tint = Color(0xFF1A0B07),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.width(22.dp))
                    IconButton(onClick = { step(1) }, modifier = Modifier.size(52.dp)) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Next station",
                            tint = palette.ink,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Pill(
                        text = if (scanning) "STOP SCANNING" else "SCAN THE BAND",
                        selected = scanning,
                        onClick = {
                            if (scanning) {
                                scanning = false
                            } else {
                                scanning = true
                                if (pool.isNotEmpty()) {
                                    index = (index + 1) % pool.size
                                    playCurrent()
                                }
                            }
                        }
                    )
                }

                val presets = (library.favorites + library.recents)
                    .distinctBy { it.id }
                    .take(6)
                if (presets.isNotEmpty()) {
                    Spacer(Modifier.height(26.dp))
                    MonoLabel("PRESETS · YOUR MEMORY", color = palette.dim)
                    Spacer(Modifier.height(9.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        presets.forEach { preset ->
                            Pill(
                                text = preset.name.take(22),
                                selected = player.current?.id == preset.id,
                                onClick = {
                                    scanning = false
                                    val inPool = pool.indexOfFirst { it.id == preset.id }
                                    if (inPool >= 0) {
                                        index = inPool
                                        playCurrent()
                                    } else {
                                        player.playQueue(listOf(preset), preset)
                                        library.addRecent(preset)
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.line.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "The dial is a mood, not a frequency — but every stop is a real " +
                            "broadcast from somewhere on earth.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.dim
                    )
                }
            }
        }
    }
}
