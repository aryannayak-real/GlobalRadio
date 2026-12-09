package com.aryannayak.globalradio.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aryannayak.globalradio.data.RadioApi
import com.aryannayak.globalradio.data.Station
import com.aryannayak.globalradio.data.StreamResolver
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Bridges the UI to the background [PlaybackService] through a MediaController.
 * All observable state lives here as Compose snapshot state.
 */
class PlayerController(
    private val context: Context,
    initialVolume: Float
) {

    var current by mutableStateOf<Station?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var volume by mutableFloatStateOf(initialVolume.coerceIn(0f, 1f))
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var sleepMinutes by mutableIntStateOf(0)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var connecting: ListenableFuture<MediaController>? = null
    private var sleepJob: Job? = null
    private var queue: List<Station> = emptyList()
    private var pendingStation: Station? = null
    private var pendingQueue: List<Station> = emptyList()
    private var lastAudibleVolume = initialVolume.coerceIn(0.1f, 1f)
    private val attemptedUrls = mutableSetOf<String>()
    private var fallbackJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
            if (playing) isBuffering = false
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            isBuffering = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_READY) error = null
        }

        override fun onPlayerError(playerError: PlaybackException) {
            isBuffering = false
            val station = current
            if (station == null) {
                error = friendly(playerError)
                return
            }
            val failed = controller?.currentMediaItem?.localConfiguration?.uri?.toString()
            attemptedUrls.add(failed ?: station.streamUrl)
            attemptedUrls.add(station.streamUrl)
            fallbackJob?.cancel()
            fallbackJob = scope.launch {
                isBuffering = true
                val next = runCatching {
                    StreamResolver.candidates(station, attemptedUrls.toSet())
                }.getOrDefault(emptyList()).firstOrNull()
                if (next != null) {
                    attemptedUrls.add(next)
                    playUrl(station, next)
                } else {
                    isBuffering = false
                    error = friendly(playerError)
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            queue.firstOrNull { it.id == id }?.let {
                current = it
                RadioApi.reportClick(it.id)
            }
        }
    }

    fun connect() {
        if (controller != null || connecting != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        connecting = future
        future.addListener({
            try {
                val mediaController = future.get()
                controller = mediaController
                mediaController.addListener(listener)
                mediaController.volume = volume
                val pending = pendingStation
                if (pending != null) {
                    pendingStation = null
                    playQueue(pendingQueue.ifEmpty { listOf(pending) }, pending)
                }
            } catch (e: Exception) {
                error = "Player service unavailable"
            } finally {
                connecting = null
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun play(station: Station) {
        playQueue(listOf(station), station)
    }

    fun playQueue(stations: List<Station>, station: Station) {
        val list = stations.ifEmpty { listOf(station) }
        fallbackJob?.cancel()
        attemptedUrls.clear()
        attemptedUrls.add(station.streamUrl)
        queue = list
        current = station
        error = null
        val mediaController = controller
        if (mediaController == null) {
            pendingStation = station
            pendingQueue = list
            connect()
            return
        }
        val index = list.indexOfFirst { it.id == station.id }.coerceAtLeast(0)
        mediaController.setMediaItems(list.map { it.toMediaItem() }, index, 0L)
        mediaController.prepare()
        mediaController.play()
        RadioApi.reportClick(station.id)
    }

    /** Re-opens the current station from scratch, clearing failed attempts. */
    fun retry() {
        val station = current ?: return
        error = null
        playQueue(queue.ifEmpty { listOf(station) }, station)
    }

    fun toggle(station: Station) {
        if (current?.id == station.id && controller?.mediaItemCount != 0) {
            if (isPlaying) pause() else resume()
        } else {
            play(station)
        }
    }

    fun toggleCurrent() {
        val station = current ?: return
        if (isPlaying) pause() else {
            if (controller?.playbackState == Player.STATE_IDLE) {
                play(station)
            } else {
                resume()
            }
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun resume() {
        controller?.play()
    }

    fun stop() {
        controller?.stop()
        isPlaying = false
    }

    fun next() {
        val mediaController = controller ?: return
        if (mediaController.hasNextMediaItem()) mediaController.seekToNextMediaItem()
    }

    fun previous() {
        val mediaController = controller ?: return
        if (mediaController.hasPreviousMediaItem()) mediaController.seekToPreviousMediaItem()
    }

    fun shuffleFrom(stations: List<Station>) {
        if (stations.isEmpty()) return
        val pick = stations[Random.nextInt(stations.size)]
        playQueue(stations, pick)
    }

    fun changeVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        if (volume > 0f) lastAudibleVolume = volume
        controller?.volume = volume
    }

    fun toggleMute() {
        if (volume > 0f) {
            lastAudibleVolume = volume
            changeVolume(0f)
        } else {
            changeVolume(lastAudibleVolume.coerceAtLeast(0.2f))
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        sleepJob = null
        sleepMinutes = minutes.coerceAtLeast(0)
        if (minutes <= 0) return
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            pause()
            sleepMinutes = 0
        }
    }

    fun clearError() {
        error = null
    }

    /**
     * Swaps the URI of the item currently on air without disturbing the rest
     * of the queue. Used when a mirror or playlist entry needs retrying.
     */
    private fun playUrl(station: Station, url: String) {
        val mediaController = controller ?: return
        val item = station.toMediaItem(url)
        if (mediaController.mediaItemCount == 0) {
            mediaController.setMediaItem(item)
        } else {
            mediaController.replaceMediaItem(
                mediaController.currentMediaItemIndex.coerceAtLeast(0),
                item
            )
        }
        mediaController.prepare()
        mediaController.play()
        current = station
        isBuffering = true
    }

    private fun Station.toMediaItem(url: String = streamUrl): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(name)
            .setArtist(subtitle)
            .setAlbumTitle("Meridian Radio")
            .apply {
                this@toMediaItem.favicon?.let { art ->
                    runCatching { setArtworkUri(Uri.parse(art)) }
                }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(url)
            .apply {
                // Some HLS endpoints omit the .m3u8 suffix. Trust the directory
                // unless the fallback is clearly a progressive audio file.
                val path = url.substringBefore('?').lowercase()
                val progressive = listOf(".mp3", ".aac", ".ogg", ".opus", ".flac")
                    .any { path.endsWith(it) }
                if (path.endsWith(".m3u8") || (hls && !progressive)) {
                    setMimeType(MimeTypes.APPLICATION_M3U8)
                }
            }
            .setMediaMetadata(metadata)
            .build()
    }

    private fun friendly(error: PlaybackException): String = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
            "No connection to this stream. Try a mirror?"
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
            "This stream is offline right now"
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
            "This station uses a format this phone can't decode"
        else -> "This stream can't be played right now"
    }
}
