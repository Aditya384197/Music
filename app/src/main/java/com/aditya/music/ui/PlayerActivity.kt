
package com.aditya.music.ui

import android.content.ComponentName
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aditya.music.data.FavoritesStore
import com.aditya.music.data.HistoryStore
import com.aditya.music.data.formatDuration
import com.aditya.music.playback.PlaybackService
import com.google.common.util.concurrent.ListenableFuture

@androidx.media3.common.util.UnstableApi
class PlayerActivity : ComponentActivity() {

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var playbackState by androidx.compose.runtime.mutableStateOf(PlaybackUiState())
    private val handler = Handler(Looper.getMainLooper())
    private val progressTask = object : Runnable {
        override fun run() {
            refreshPlaybackState()
            handler.postDelayed(this, 500L)
        }
    }

    private val equalizerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            MusicTheme(dynamicColors = false) {
                PlayerScreen(
                    state = playbackState,
                    onClose = { finish() },
                    onPlayPause = { togglePlayPause() },
                    onPrevious = { controller?.seekToPreviousMediaItem() },
                    onNext = { controller?.seekToNextMediaItem() },
                    onToggleShuffle = { toggleShuffle() },
                    onCycleRepeat = { cycleRepeat() },
                    onToggleFavorite = { toggleFavorite() },
                    onSeekTo = { position -> controller?.seekTo(position); refreshPlaybackState() },
                    onOpenEqualizer = { openEqualizer() },
                    onSetSleepTimer = { minutes -> setSleepTimer(minutes) },
                    onSetSpeed = { speed -> setPlaybackSpeed(speed) },
                    onSelectQueueItem = { index ->
                        controller?.let {
                            if (index in 0 until it.mediaItemCount) {
                                it.seekToDefaultPosition(index)
                                it.play()
                                refreshPlaybackState(refreshQueue = true)
                            }
                        }
                    },
                    onMoveQueueItem = { from, to ->
                        controller?.let {
                            if (from in 0 until it.mediaItemCount && to in 0 until it.mediaItemCount) {
                                it.moveMediaItem(from, to)
                                refreshPlaybackState(refreshQueue = true)
                            }
                        }
                    },
                    onRemoveQueueItem = { index ->
                        controller?.let {
                            if (index in 0 until it.mediaItemCount) {
                                it.removeMediaItem(index)
                                refreshPlaybackState(refreshQueue = true)
                            }
                        }
                    },
                    onClearQueue = {
                        controller?.clearMediaItems()
                        refreshPlaybackState(refreshQueue = true)
                    }
                )
            }
        }
        connectController()
    }

    override fun onStart() {
        super.onStart()
        handler.removeCallbacks(progressTask)
        handler.post(progressTask)
    }

    override fun onStop() {
        handler.removeCallbacks(progressTask)
        super.onStop()
    }

    private fun connectController() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching { future.get() }
                .onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) = refreshPlaybackState()
                        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                            mediaItem?.mediaId?.toLongOrNull()?.let { HistoryStore.record(this@PlayerActivity, it) }
                            refreshPlaybackState(refreshQueue = true)
                        }
                        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) =
                            refreshPlaybackState(refreshQueue = true)
                        override fun onPlaybackStateChanged(playbackState: Int) = refreshPlaybackState()
                        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = refreshPlaybackState()
                        override fun onRepeatModeChanged(repeatMode: Int) = refreshPlaybackState()
                        override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) = refreshPlaybackState()
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            Log.e(TAG, "Media3 playback error: " + error.errorCodeName, error)
                            Toast.makeText(this@PlayerActivity, "Playback error: " + error.errorCodeName, Toast.LENGTH_LONG).show()
                        }
                    })
                    refreshPlaybackState(refreshQueue = true)
                }
                .onFailure { error ->
                    Log.e(TAG, "Now Playing could not connect to the media session", error)
                    Toast.makeText(this, "Playback controls could not connect. Return and try again.", Toast.LENGTH_LONG).show()
                }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun refreshPlaybackState(refreshQueue: Boolean = false) {
        val player = controller ?: return
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val id = item?.mediaId?.toLongOrNull()
        val queue = if (refreshQueue) {
            buildList {
                for (index in 0 until player.mediaItemCount) {
                    val queueItem = player.getMediaItemAt(index)
                    val queueMetadata = queueItem.mediaMetadata
                    add(
                        QueueTrackUi(
                            mediaId = queueItem.mediaId,
                            title = queueMetadata.title?.toString()?.ifBlank { "Unknown title" } ?: "Unknown title",
                            artist = queueMetadata.artist?.toString()?.ifBlank { "Unknown artist" } ?: "Unknown artist",
                            artworkUri = queueMetadata.artworkUri
                        )
                    )
                }
            }
        } else {
            playbackState.queue
        }
        playbackState = PlaybackUiState(
            songId = id,
            title = metadata?.title?.toString()?.ifBlank { "Unknown title" } ?: "Nothing playing",
            artist = metadata?.artist?.toString()?.ifBlank { "Unknown artist" } ?: "Choose a song to start",
            artworkUri = metadata?.artworkUri,
            isPlaying = player.isPlaying,
            isFavorite = id != null && FavoritesStore.contains(this, id),
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it > 0L } ?: 0L,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            speed = player.playbackParameters.speed,
            queue = queue,
            currentQueueIndex = player.currentMediaItemIndex
        )
    }

    private fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
        refreshPlaybackState()
    }

    private fun toggleShuffle() {
        controller?.let {
            it.shuffleModeEnabled = !it.shuffleModeEnabled
            refreshPlaybackState()
        }
    }

    private fun cycleRepeat() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        refreshPlaybackState()
    }

    private fun toggleFavorite() {
        val id = controller?.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        FavoritesStore.toggle(this, id)
        refreshPlaybackState()
    }

    private fun openEqualizer() {
        val sessionId = getSharedPreferences("aditya_music_audio", MODE_PRIVATE)
            .getInt("audio_session_id", 0)
        if (sessionId <= 0) {
            Toast.makeText(this, "Start playback before opening sound effects", Toast.LENGTH_SHORT).show()
            return
        }
        val effectIntent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        }
        runCatching { equalizerLauncher.launch(effectIntent) }
            .onFailure { Toast.makeText(this, "No compatible equalizer is installed", Toast.LENGTH_LONG).show() }
    }

    private fun setSleepTimer(minutes: Int) {
        PlaybackService.setSleepTimer(this, minutes)
        Toast.makeText(
            this,
            if (minutes == 0) "Sleep timer cancelled" else "Playback pauses in " + minutes + " minutes",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun setPlaybackSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
        refreshPlaybackState()
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressTask)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "MusicNowPlaying"
    }
}
