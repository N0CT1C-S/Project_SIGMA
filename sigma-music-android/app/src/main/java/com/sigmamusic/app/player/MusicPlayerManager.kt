package com.sigmamusic.app.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.data.remote.dto.TrackDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@OptIn(UnstableApi::class)
class MusicPlayerManager(private val appContext: Context) {

    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("SigmaMusicAndroid/1.3")
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(30_000)

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(10_000, 30_000, 400, 1_000)
        .build()

    val player: ExoPlayer = ExoPlayer.Builder(appContext)
        .setLoadControl(loadControl)
        .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _playerError = MutableStateFlow<String?>(null)
    val playerError: StateFlow<String?> = _playerError.asStateFlow()

    var onTrackCompleted: (() -> Unit)? = null
    private var retryAttemptedForId: String? = null
    private var currentTrackId: String? = null

    private var mvPlayerInstance: ExoPlayer? = null
    private var cachedMvVideoId: String? = null
    private val _mvFirstFrameReady = MutableStateFlow(false)
    val mvFirstFrameReady: StateFlow<Boolean> = _mvFirstFrameReady.asStateFlow()
    private val _mvAspectRatio = MutableStateFlow(16f / 9f)
    val mvAspectRatio: StateFlow<Float> = _mvAspectRatio.asStateFlow()
    private val _mvBuffering = MutableStateFlow(true)
    val mvBuffering: StateFlow<Boolean> = _mvBuffering.asStateFlow()

    fun getOrPrepareMvPlayer(videoId: String): ExoPlayer {
        val existing = mvPlayerInstance
        if (existing != null && cachedMvVideoId == videoId) {
            return existing
        }
        existing?.release()
        _mvFirstFrameReady.value = false
        _mvBuffering.value = true
        _mvAspectRatio.value = 16f / 9f
        cachedMvVideoId = videoId

        val mvDsFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("SigmaMusicAndroid/1.3")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(10_000)
        val mvLoadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(10_000, 30_000, 1_000, 1_500)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        return ExoPlayer.Builder(appContext)
            .setLoadControl(mvLoadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(mvDsFactory))
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        _mvBuffering.value = (state == Player.STATE_BUFFERING)
                    }
                    override fun onRenderedFirstFrame() {
                        _mvFirstFrameReady.value = true
                    }
                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        if (videoSize.width > 0 && videoSize.height > 0) {
                            val ratio = (videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                            if (ratio > 0f) _mvAspectRatio.value = ratio
                        }
                    }
                })
                setMediaItem(MediaItem.fromUri(NetworkModule.buildMvStreamUrl(videoId)))
                prepare()
                playWhenReady = false
            }
            .also { mvPlayerInstance = it }
    }

    fun getCachedMvPlayer(videoId: String): ExoPlayer? {
        return if (cachedMvVideoId == videoId) mvPlayerInstance else null
    }

    fun pauseMvPlayer() {
        mvPlayerInstance?.apply {
            playWhenReady = false
            pause()
        }
    }

    fun releaseMvPlayer() {
        mvPlayerInstance?.release()
        mvPlayerInstance = null
        cachedMvVideoId = null
        _mvFirstFrameReady.value = false
        _mvBuffering.value = true
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            _isPlaying.value = playing
            if (playing) _playerError.value = null
        }

        override fun onPlaybackStateChanged(state: Int) {
            _isBuffering.value = (state == Player.STATE_BUFFERING)
            if (state == Player.STATE_READY) {
                _playerError.value = null
                retryAttemptedForId = null
            } else if (state == Player.STATE_ENDED) {
                onTrackCompleted?.invoke()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val id = currentTrackId
            if (id != null && retryAttemptedForId != id) {
                retryAttemptedForId = id
                player.prepare()
                player.play()
                return
            }
            _isBuffering.value = false
            _isPlaying.value = false
            _playerError.value = "Gagal memutar audio (${error.errorCodeName}): cek koneksi server backend"
        }
    }

    init {
        player.addListener(listener)
    }

    fun clearError() {
        _playerError.value = null
    }

    fun playTrack(track: TrackDto) {
        _playerError.value = null
        currentTrackId = track.id
        retryAttemptedForId = null
        if (cachedMvVideoId != null && cachedMvVideoId != track.id) {
            releaseMvPlayer()
        }
        val streamUrl = NetworkModule.buildStreamUrl(track.id)
        val artUri = track.coverUrl?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setArtworkUri(artUri)
            .build()

        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(streamUrl)
            .setMediaMetadata(metadata)
            .build()

        runCatching {
            ContextCompat.startForegroundService(
                appContext,
                Intent(appContext, MusicPlaybackService::class.java)
            )
        }

        player.setMediaItem(mediaItem)
        player.prepare()
        player.play()
    }

    fun play() {
        player.play()
    }

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun setShuffleEnabled(enabled: Boolean) {
        player.shuffleModeEnabled = enabled
    }

    fun setRepeatMode(mode: Int) {
        player.repeatMode = mode
    }

    fun currentPositionMs(): Long = player.currentPosition.coerceAtLeast(0L)
    fun durationMs(): Long = player.duration.takeIf { it > 0L } ?: 0L
}
