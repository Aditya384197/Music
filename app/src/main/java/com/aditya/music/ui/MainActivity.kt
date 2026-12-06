
package com.aditya.music.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.media.audiofx.AudioEffect
import android.os.Bundle
import android.provider.Settings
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
import com.aditya.music.data.MusicRepository
import com.aditya.music.data.PlaylistStore
import com.aditya.music.data.Song
import com.aditya.music.data.formatDuration
import com.aditya.music.playback.PlaybackService
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executors

@androidx.media3.common.util.UnstableApi
class MainActivity : ComponentActivity() {

    private var songs by androidx.compose.runtime.mutableStateOf<List<Song>>(emptyList())
    private var favorites by androidx.compose.runtime.mutableStateOf<Set<Long>>(emptySet())
    private var recentIds by androidx.compose.runtime.mutableStateOf<List<Long>>(emptyList())
    private var playlists by androidx.compose.runtime.mutableStateOf(emptyList<com.aditya.music.data.MusicPlaylist>())
    private var destination by androidx.compose.runtime.mutableStateOf(MainDestination.Home)
    private var libraryFilter by androidx.compose.runtime.mutableStateOf(LibraryFilter.Songs)
    private var searchQuery by androidx.compose.runtime.mutableStateOf("")
    private var hasAudioPermission by androidx.compose.runtime.mutableStateOf(false)
    private var isLoading by androidx.compose.runtime.mutableStateOf(false)
    private var dynamicColors by androidx.compose.runtime.mutableStateOf(false)
    private var playbackState by androidx.compose.runtime.mutableStateOf(PlaybackUiState())
    private var pickerMode = false

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private val libraryExecutor = Executors.newSingleThreadExecutor()
    private val progressHandler = android.os.Handler(android.os.Looper.getMainLooper())

    private val progressTask = object : Runnable {
        override fun run() {
            refreshPlaybackState()
            progressHandler.postDelayed(this, 500L)
        }
    }

    private val audioPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasAudioPermission = granted
            if (granted) {
                requestNotificationPermission()
                refreshLibrary()
            }
        }

    private val notificationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val equalizerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pickerMode = intent.action == Intent.ACTION_GET_CONTENT || intent.action == Intent.ACTION_PICK
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        dynamicColors = getPreferences(MODE_PRIVATE).getBoolean("dynamic_colors", false)
        hasAudioPermission = checkAudioPermission()

        setContent {
            MusicTheme(dynamicColors = dynamicColors) {
                MusicAppRoot(
                    destination = destination,
                    libraryFilter = libraryFilter,
                    searchQuery = searchQuery,
                    songs = songs,
                    favorites = favorites,
                    recentIds = recentIds,
                    playlists = playlists,
                    playback = playbackState,
                    hasAudioPermission = hasAudioPermission,
                    isLoading = isLoading,
                    pickerMode = pickerMode,
                    onNavigate = { destination = it },
                    onOpenLibrary = {
                        libraryFilter = it
                        destination = MainDestination.Library
                    },
                    onSearchQueryChange = { searchQuery = it },
                    onGrantPermission = { requestAudioPermission() },
                    onRefreshLibrary = { refreshLibrary() },
                    onPlaySongs = { selected, index, shuffle -> startPlayback(selected, index, shuffle) },
                    onSelectSong = { song -> returnSelectedSong(song) },
                    onOpenPlayer = { openPlayer() },
                    onPlayPause = { togglePlayPause() },
                    onToggleFavorite = { song ->
                        FavoritesStore.toggle(this, song.id)
                        refreshSavedCollections()
                    },
                    onAddToPlaylist = { song -> showAddToPlaylist(song) },
                    onAddNext = { song -> addNext(song) },
                    onShare = { song -> shareSong(song) },
                    onTrackInfo = { song -> showSongInfo(song) },
                    onCreatePlaylist = { name ->
                        val created = PlaylistStore.create(this, name)
                        if (created) refreshSavedCollections()
                        created
                    },
                    onDeletePlaylist = { name ->
                        PlaylistStore.delete(this, name)
                        refreshSavedCollections()
                    },
                    onRemoveTrackFromPlaylist = { playlistName, songId ->
                        PlaylistStore.removeSong(this, playlistName, songId)
                        refreshSavedCollections()
                    },
                    onOpenEqualizer = { openEqualizer() },
                    onOpenSleepTimer = { openSleepTimer() },
                    onOpenNotificationSettings = { openNotificationSettings() },
                    dynamicColors = dynamicColors,
                    onDynamicColorsChange = {
                        dynamicColors = it
                        getPreferences(MODE_PRIVATE).edit().putBoolean("dynamic_colors", it).apply()
                    }
                )
            }
        }

        connectPlaybackController()
        if (hasAudioPermission) {
            requestNotificationPermission()
            refreshLibrary()
        } else if (!pickerMode) {
            requestAudioPermission()
        }
    }

    override fun onStart() {
        super.onStart()
        progressHandler.removeCallbacks(progressTask)
        progressHandler.post(progressTask)
    }

    override fun onStop() {
        progressHandler.removeCallbacks(progressTask)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        val granted = checkAudioPermission()
        hasAudioPermission = granted
        if (granted && songs.isEmpty() && !isLoading) refreshLibrary()
        refreshSavedCollections()
        refreshPlaybackState()
    }

    private fun checkAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun requestAudioPermission() {
        if (checkAudioPermission()) {
            hasAudioPermission = true
            refreshLibrary()
        } else {
            audioPermissionRequest.launch(Manifest.permission.READ_MEDIA_AUDIO)
        }
    }

    private fun requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun refreshLibrary() {
        if (!checkAudioPermission()) {
            hasAudioPermission = false
            return
        }
        if (isLoading) return
        isLoading = true
        libraryExecutor.execute {
            val result = runCatching { MusicRepository(this).loadSongs() }
            runOnUiThread {
                isLoading = false
                result.onSuccess { loaded ->
                    songs = loaded
                    refreshSavedCollections()
                }.onFailure { error ->
                    Log.e(TAG, "Music library scan failed", error)
                    Toast.makeText(
                        this,
                        "Could not scan music: " + (error.localizedMessage ?: "Unknown error"),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun refreshSavedCollections() {
        favorites = FavoritesStore.ids(this)
        recentIds = HistoryStore.recentIds(this)
        playlists = PlaylistStore.all(this)
    }

    private fun connectPlaybackController() {
        val token = SessionToken(this, android.content.ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching { future.get() }
                .onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) = refreshPlaybackState()
                        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                            mediaItem?.mediaId?.toLongOrNull()?.let { HistoryStore.record(this@MainActivity, it) }
                            refreshSavedCollections()
                            refreshPlaybackState()
                        }
                        override fun onPlaybackStateChanged(playbackState: Int) = refreshPlaybackState()
                        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = refreshPlaybackState()
                        override fun onRepeatModeChanged(repeatMode: Int) = refreshPlaybackState()
                        override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) = refreshPlaybackState()
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            Log.e(TAG, "Playback error: " + error.errorCodeName, error)
                            Toast.makeText(this@MainActivity, "Playback error: " + error.errorCodeName, Toast.LENGTH_LONG).show()
                        }
                    })
                    refreshPlaybackState()
                }
                .onFailure { error ->
                    Log.e(TAG, "Could not connect to playback service", error)
                    Toast.makeText(this, "Playback controls are reconnecting", Toast.LENGTH_LONG).show()
                }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun refreshPlaybackState() {
        val player = controller ?: return
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val id = item?.mediaId?.toLongOrNull()
        val queue = buildList {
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

    private fun startPlayback(selected: List<Song>, startIndex: Int, shuffle: Boolean) {
        if (selected.isEmpty()) {
            Toast.makeText(this, "No songs to play", Toast.LENGTH_SHORT).show()
            return
        }
        val player = controller
        if (player == null) {
            Toast.makeText(this, "Player is connecting. Try again in a moment.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val mediaItems = selected.map { it.toMediaItem() }
            val safeIndex = startIndex.coerceIn(0, mediaItems.lastIndex)
            player.setMediaItems(mediaItems, safeIndex, 0L)
            player.shuffleModeEnabled = shuffle
            player.prepare()
            player.play()
            selected.getOrNull(safeIndex)?.let { HistoryStore.record(this, it.id) }
            refreshSavedCollections()
            refreshPlaybackState()
            openPlayer()
        } catch (error: Exception) {
            Log.e(TAG, "Unable to start playback", error)
            Toast.makeText(this, "Could not start playback: " + (error.localizedMessage ?: "Unknown error"), Toast.LENGTH_LONG).show()
        }
    }

    private fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
        refreshPlaybackState()
    }

    private fun addNext(song: Song) {
        val player = controller
        if (player == null) {
            startPlayback(listOf(song), 0, false)
            return
        }
        if (player.mediaItemCount == 0 || player.currentMediaItemIndex < 0) {
            player.setMediaItem(song.toMediaItem())
            player.prepare()
            player.play()
        } else {
            player.addMediaItem(player.currentMediaItemIndex + 1, song.toMediaItem())
        }
        Toast.makeText(this, "Added next in queue", Toast.LENGTH_SHORT).show()
        refreshPlaybackState()
    }

    private fun showAddToPlaylist(song: Song) {
        val available = PlaylistStore.all(this)
        if (available.isEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle("No playlists yet")
                .setMessage("Create a playlist first, then add songs to it.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Add to playlist")
            .setItems(available.map { it.name }.toTypedArray()) { _, index ->
                PlaylistStore.addSong(this, available[index].name, song.id)
                refreshSavedCollections()
                Toast.makeText(this, "Added to " + available[index].name, Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun shareSong(song: Song) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, song.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, "Share audio"))
    }

    private fun showSongInfo(song: Song) {
        val sizeMb = song.sizeBytes / (1024.0 * 1024.0)
        val details = "Artist: " + song.artist +
            "\nAlbum: " + song.album +
            "\nDuration: " + formatDuration(song.durationMs) +
            "\nFile size: " + String.format("%.2f MB", sizeMb) +
            "\nFolder: " + song.relativePath
        MaterialAlertDialogBuilder(this)
            .setTitle(song.title)
            .setMessage(details)
            .setPositiveButton("Close", null)
            .show()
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
        try {
            equalizerLauncher.launch(effectIntent)
        } catch (error: ActivityNotFoundException) {
            Toast.makeText(this, "No compatible equalizer is installed on this device", Toast.LENGTH_LONG).show()
        }
    }

    private fun openNotificationSettings() {
        val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        runCatching { startActivity(settingsIntent) }
            .onFailure { Toast.makeText(this, "Notification settings are unavailable", Toast.LENGTH_SHORT).show() }
    }

    private fun openSleepTimer() {
        val labels = arrayOf("Off / Cancel", "15 minutes", "30 minutes", "45 minutes", "1 hour", "90 minutes", "2 hours")
        val values = intArrayOf(0, 15, 30, 45, 60, 90, 120)
        MaterialAlertDialogBuilder(this)
            .setTitle("Sleep timer")
            .setItems(labels) { _, index ->
                PlaybackService.setSleepTimer(this, values[index])
                val message = if (values[index] == 0) "Sleep timer cancelled" else "Playback pauses in " + labels[index]
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun returnSelectedSong(song: Song) {
        val result = Intent().apply {
            setDataAndType(song.uri, "audio/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        setResult(RESULT_OK, result)
        finish()
    }

    private fun openPlayer() {
        if (controller?.currentMediaItem == null) {
            Toast.makeText(this, "Choose a song first", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(this, PlayerActivity::class.java))
    }

    override fun onDestroy() {
        progressHandler.removeCallbacks(progressTask)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        libraryExecutor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "MusicHome"
    }
}
