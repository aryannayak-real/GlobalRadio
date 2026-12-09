package com.aryannayak.globalradio.player

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.aryannayak.globalradio.MainActivity

/**
 * Holds the ExoPlayer instance for the lifetime of playback so the stream
 * keeps running with the screen off and the app in the background.
 */
class PlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var session: MediaSession? = null

    private companion object {
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) Meridian/2.1 (Radio; +https://github.com/aryannayak-real/GlobalRadio)"
    }

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        // The buffering configuration must satisfy ExoPlayer's invariants:
        // minBufferMs >= bufferForPlayback(AfterRebuffer)Ms. Getting this wrong
        // throws during service creation and takes the whole app down.
        val exo = runCatching {
            // Many community stations reject the default player user agent, so we
            // present ourselves as a normal listener and allow cross protocol hops.
            val dataSourceFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(USER_AGENT)
                .setDefaultRequestProperties(mapOf("Accept" to "*/*"))
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(25_000)
                .setAllowCrossProtocolRedirects(true)

            val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(3))

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    15_000, // fast enough to tune in, stable on slow servers
                    60_000, // generous cushion for dropouts
                    2_500,
                    5_000
                )
                .build()

            ExoPlayer.Builder(this)
                .setMediaSourceFactory(mediaSourceFactory)
                .setLoadControl(loadControl)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
        }.getOrElse {
            // Never let an audio tuning failure prevent the app from opening.
            ExoPlayer.Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val sessionIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        session = MediaSession.Builder(this, exo)
            .setSessionActivity(sessionIntent)
            .build()
        player = exo
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val exo = player
        if (exo == null || !exo.playWhenReady || exo.mediaItemCount == 0) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        session?.release()
        session = null
        player?.release()
        player = null
        super.onDestroy()
    }
}
