package com.aryannayak.globalradio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aryannayak.globalradio.data.Station
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Frame-clock driven phase. Unlike an infinite transition this keeps moving
 * even when the system animation scale is set to zero, which is why the
 * waveform used to look frozen on some phones.
 */
@Composable
private fun rememberFramePhase(periodMs: Long, running: Boolean): Float {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(periodMs, running) {
        if (!running) {
            phase = 0.3f
            return@LaunchedEffect
        }
        val periodNanos = periodMs.coerceAtLeast(1L) * 1_000_000L
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                phase = ((now - start) % periodNanos).toFloat() / periodNanos.toFloat()
            }
        }
    }
    return phase
}

@Composable
fun MonoLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalPalette.current.muted
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = color,
        fontFamily = Mono,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 1.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

private val artworkPalette = listOf(
    Color(0xFF33413A),
    Color(0xFF42322C),
    Color(0xFF2D3542),
    Color(0xFF43392A),
    Color(0xFF382E42),
    Color(0xFF284040),
    Color(0xFF422E2E),
    Color(0xFF2E3342)
)

fun stationColor(id: String): Color =
    artworkPalette[((id.hashCode() ushr 1) and Int.MAX_VALUE) % artworkPalette.size]

@Composable
fun Artwork(
    station: Station,
    size: Dp,
    modifier: Modifier = Modifier,
    corner: Dp = 3.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(stationColor(station.id)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = station.name.trim().take(1).uppercase(),
            fontFamily = Serif,
            fontSize = (size.value * 0.4f).sp,
            color = Color(0xFFF4EFE4).copy(alpha = 0.82f)
        )
        val art = station.favicon
        if (!art.isNullOrBlank()) {
            AsyncImage(
                model = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(corner))
        )
    }
}

@Composable
fun EqualizerBars(
    playing: Boolean,
    color: Color,
    barCount: Int = 4,
    modifier: Modifier = Modifier
) {
    val phase = rememberFramePhase(1100, playing)
    Canvas(modifier = modifier) {
        val slot = size.width / barCount
        val barWidth = slot * 0.45f
        for (i in 0 until barCount) {
            val wave = abs(sin((phase + i * 0.21f) * Math.PI)).toFloat()
            val heightFraction = if (playing) 0.25f + 0.75f * wave else 0.22f
            val barHeight = size.height * heightFraction
            drawRoundRect(
                color = color,
                topLeft = Offset(i * slot + (slot - barWidth) / 2f, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f)
            )
        }
    }
}

@Composable
fun Waveform(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 34
) {
    val phase = rememberFramePhase(1600, playing)
    Canvas(modifier = modifier) {
        val slot = size.width / barCount
        for (i in 0 until barCount) {
            val centered = i.toFloat() / (barCount - 1) * 2f - 1f
            val envelope = 1f - centered * centered * 0.72f
            val wave = abs(sin((phase * 2f + i * 0.18f) * Math.PI)).toFloat()
            val fraction = if (playing) (0.12f + 0.88f * wave * envelope) else 0.08f
            val barHeight = size.height * fraction
            val barWidth = slot * 0.42f
            drawRoundRect(
                color = color.copy(alpha = 0.35f + 0.65f * envelope),
                topLeft = Offset(i * slot + (slot - barWidth) / 2f, (size.height - barHeight) / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f)
            )
        }
    }
}

@Composable
fun Pill(text: String, selected: Boolean = false, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.accent.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) palette.accent else palette.line,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            fontFamily = Grotesk,
            fontSize = 12.sp,
            color = if (selected) palette.accent else palette.ink,
            maxLines = 1
        )
    }
}

@Composable
fun SearchLauncher(onClick: () -> Unit) {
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Search a station, city or genre",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                modifier = Modifier.weight(1f)
            )
            MonoLabel("FIND", color = palette.dim)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    kicker: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(Modifier.weight(1f)) {
            if (kicker != null) {
                MonoLabel(kicker, color = palette.dim)
                Spacer(Modifier.height(5.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.ink
            )
        }
        if (action != null && onAction != null) {
            Text(
                text = action.uppercase(),
                fontFamily = Mono,
                fontSize = 9.sp,
                letterSpacing = 1.3.sp,
                color = palette.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun StationRow(
    station: Station,
    playing: Boolean,
    favorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            Artwork(station, 54.dp)
            if (playing) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBars(
                        playing = true,
                        color = palette.accent,
                        barCount = 4,
                        modifier = Modifier.size(18.dp, 16.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (playing) palette.accent else palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = listOf(station.flag, station.place, station.tagLine)
                    .filter { it.isNotBlank() }
                    .joinToString("  "),
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (favorite) "Remove from favourites" else "Add to favourites",
                tint = if (favorite) palette.accent else palette.dim,
                modifier = Modifier.size(17.dp)
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun StationCard(
    station: Station,
    playing: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 152.dp
) {
    val palette = LocalPalette.current
    Column(
        modifier = modifier
            .width(width)
            .clickable(onClick = onPlay)
    ) {
        Box {
            Artwork(station, width)
            if (playing) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.4f))
                )
                EqualizerBars(
                    playing = true,
                    color = palette.accent,
                    barCount = 5,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .size(26.dp, 18.dp)
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = station.name,
            style = MaterialTheme.typography.titleSmall,
            color = if (playing) palette.accent else palette.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        MonoLabel(
            text = listOf(station.flag, station.place).joinToString(" "),
            color = palette.muted
        )
    }
}

@Composable
fun LoadingRows(rows: Int = 7) {
    val palette = LocalPalette.current
    val phase = rememberFramePhase(900, true)
    val alpha = 0.35f + 0.45f * abs(sin(phase * Math.PI)).toFloat()
    Column {
        repeat(rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.panelHigh.copy(alpha = alpha))
                )
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.62f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.panelHigh.copy(alpha = alpha))
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(0.38f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.panelHigh.copy(alpha = alpha * 0.8f))
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Rounded.WifiOff,
            contentDescription = null,
            tint = palette.dim,
            modifier = Modifier.size(30.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "The airwaves are quiet",
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = Color(0xFF1A0B07)
            ),
            shape = RoundedCornerShape(3.dp)
        ) {
            Text("Try again", fontFamily = Grotesk, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 52.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = palette.dim, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun BackBar(title: String, onBack: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = palette.ink,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.ink,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing?.invoke()
    }
}

@Composable
fun MiniPlayer(
    station: Station,
    playing: Boolean,
    buffering: Boolean,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit
) {
    val palette = LocalPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.panel)
            .clickable(onClick = onOpen)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.line)
        )
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Artwork(station, 40.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel(
                    text = when {
                        buffering -> "BUFFERING"
                        playing -> "ON AIR · ${station.place}"
                        else -> "PAUSED · ${station.place}"
                    },
                    color = if (playing) palette.accent else palette.muted
                )
            }
            IconButton(onClick = onToggle, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = palette.ink,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Next station",
                    tint = palette.muted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (playing || buffering) {
            // A small signal sweep, so the collapsed player feels alive even
            // when the rest of the screen is still.
            val phase = rememberFramePhase(2200, true)
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            ) {
                drawRect(color = palette.line.copy(alpha = 0.7f))
                val segment = size.width * 0.22f
                val x = (size.width + segment) * phase - segment
                drawRect(
                    color = palette.accent.copy(alpha = 0.85f),
                    topLeft = Offset(x, 0f),
                    size = Size(segment, size.height)
                )
            }
        }
    }
}

@Composable
fun BottomNav(selected: String, onSelect: (String) -> Unit) {
    val palette = LocalPalette.current
    val items = listOf(
        Triple("home", "Home", Icons.Rounded.Home),
        Triple("tune", "Tune", Icons.Rounded.Radio),
        Triple("explore", "Explore", Icons.Rounded.Explore),
        Triple("search", "Search", Icons.Rounded.Search),
        Triple("library", "Library", Icons.Rounded.LibraryMusic)
    )
    Column(Modifier.fillMaxWidth().background(palette.bg)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.line)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            items.forEach { (key, label, icon) ->
                val active = key == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onSelect(key) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .height(2.dp)
                            .width(14.dp)
                            .background(
                                if (active) palette.accent else Color.Transparent,
                                RoundedCornerShape(1.dp)
                            )
                    )
                    Spacer(Modifier.height(7.dp))
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (active) palette.accent else palette.muted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        fontFamily = Mono,
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp,
                        color = if (active) palette.ink else palette.dim
                    )
                }
            }
        }
    }
}

@Composable
fun LiveDot(active: Boolean, color: Color) {
    val phase = rememberFramePhase(1000, active)
    val alpha = if (active) 0.35f + 0.65f * abs(sin(phase * Math.PI)).toFloat() else 0.2f
    Canvas(Modifier.size(6.dp)) {
        drawCircle(color = color.copy(alpha = alpha), radius = size.minDimension / 2f)
    }
}

@Composable
fun ArtistMonogram(name: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.04f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.take(1).uppercase(),
            fontFamily = Serif,
            fontSize = (size.value * 0.42f).sp,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}

/** Draws the tick ring used behind the big player artwork. */
@Composable
fun TickRing(modifier: Modifier = Modifier, color: Color, active: Boolean) {
    val phase = rememberFramePhase(if (active) 24000L else 60000L, true)
    val spin = phase * 360f
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val ticks = 72
        for (i in 0 until ticks) {
            val angle = Math.toRadians((i * (360.0 / ticks) + spin).toDouble())
            val long = i % 6 == 0
            val inner = radius * if (long) 0.9f else 0.94f
            val outer = radius * 0.98f
            drawLine(
                color = color.copy(alpha = if (long) 0.65f else 0.28f),
                start = Offset(
                    center.x + cos(angle).toFloat() * inner,
                    center.y + sin(angle).toFloat() * inner
                ),
                end = Offset(
                    center.x + cos(angle).toFloat() * outer,
                    center.y + sin(angle).toFloat() * outer
                ),
                strokeWidth = if (long) 2f else 1f
            )
        }
    }
}
