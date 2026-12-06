
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.aditya.music.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.Canvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.music.data.MusicPlaylist
import com.aditya.music.data.Song
import com.aditya.music.data.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val AppBackground = Color(0xFF090A0F)
private val AppSurface = Color(0xFF141620)
private val AppSurfaceRaised = Color(0xFF1B1E2A)
private val AppText = Color(0xFFF4F4F8)
private val AppMuted = Color(0xFF9296A7)
private val AppAccent = Color(0xFF9B83FF)
private val AppAccentSoft = Color(0xFF28213F)
private val AppBorder = Color(0xFF292C38)

enum class MainDestination { Home, Search, Library, Settings }
enum class LibraryFilter(val label: String) {
    Songs("Songs"), Albums("Albums"), Artists("Artists"), Playlists("Playlists"),
    Folders("Folders"), Favorites("Favorites"), Recent("Recent")
}

data class QueueTrackUi(
    val mediaId: String,
    val title: String,
    val artist: String,
    val artworkUri: Uri?
)

data class PlaybackUiState(
    val songId: Long? = null,
    val title: String = "Nothing playing",
    val artist: String = "Choose a song to start",
    val artworkUri: Uri? = null,
    val isPlaying: Boolean = false,
    val isFavorite: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0,
    val speed: Float = 1f,
    val queue: List<QueueTrackUi> = emptyList(),
    val currentQueueIndex: Int = -1
)

private data class UiCollection(
    val title: String,
    val subtitle: String,
    val tracks: List<Song>,
    val artworkUri: Uri?,
    val isPlaylist: Boolean = false
)

@Composable
fun MusicTheme(dynamicColors: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scheme = if (dynamicColors && android.os.Build.VERSION.SDK_INT >= 31) {
        dynamicDarkColorScheme(context)
    } else {
        darkColorScheme(
            primary = AppAccent,
            onPrimary = Color.White,
            secondary = Color(0xFF7AD8F1),
            background = AppBackground,
            surface = AppSurface,
            onSurface = AppText,
            onBackground = AppText,
            surfaceVariant = AppSurfaceRaised,
            onSurfaceVariant = AppMuted
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun MusicAppRoot(
    destination: MainDestination,
    libraryFilter: LibraryFilter,
    searchQuery: String,
    songs: List<Song>,
    favorites: Set<Long>,
    recentIds: List<Long>,
    playlists: List<MusicPlaylist>,
    playback: PlaybackUiState,
    hasAudioPermission: Boolean,
    isLoading: Boolean,
    pickerMode: Boolean,
    onNavigate: (MainDestination) -> Unit,
    onOpenLibrary: (LibraryFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onGrantPermission: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onSelectSong: (Song) -> Unit,
    onOpenPlayer: () -> Unit,
    onPlayPause: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddNext: (Song) -> Unit,
    onShare: (Song) -> Unit,
    onTrackInfo: (Song) -> Unit,
    onCreatePlaylist: (String) -> Boolean,
    onDeletePlaylist: (String) -> Unit,
    onRemoveTrackFromPlaylist: (String, Long) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    dynamicColors: Boolean,
    onDynamicColorsChange: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(AppBackground).navigationBarsPadding()) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f).statusBarsPadding()) {
            if (!hasAudioPermission) {
                PermissionContent(onGrantPermission)
            } else {
                when (if (pickerMode) MainDestination.Library else destination) {
                    MainDestination.Home -> HomeContent(
                        songs, favorites, recentIds, playlists, playback, isLoading,
                        onRefreshLibrary,
                        { onNavigate(MainDestination.Search) },
                        { onNavigate(MainDestination.Settings) },
                        { onOpenLibrary(it) },
                        { list, index -> onPlaySongs(list, index, false) },
                        onToggleFavorite, onAddToPlaylist, onAddNext, onShare, onTrackInfo
                    )
                    MainDestination.Search -> SearchContent(
                        songs, favorites, searchQuery, playback.songId,
                        onSearchQueryChange,
                        { list, index -> onPlaySongs(list, index, false) },
                        onToggleFavorite, onAddToPlaylist, onAddNext, onShare, onTrackInfo
                    )
                    MainDestination.Library -> LibraryContent(
                        songs, favorites, recentIds, playlists, libraryFilter, playback.songId,
                        onOpenLibrary, onRefreshLibrary, onPlaySongs, onSelectSong, pickerMode,
                        onToggleFavorite, onAddToPlaylist, onAddNext, onShare, onTrackInfo,
                        onCreatePlaylist, onDeletePlaylist, onRemoveTrackFromPlaylist
                    )
                    MainDestination.Settings -> SettingsContent(
                        songs.size, dynamicColors,
                        onDynamicColorsChange, onRefreshLibrary, onOpenEqualizer, onOpenSleepTimer,
                        onOpenPlayer, { onOpenLibrary(LibraryFilter.Songs) }, onOpenNotificationSettings
                    )
                }
            }
        }
        if (!pickerMode) {
            if (playback.songId != null) MiniPlayer(playback, onOpenPlayer, onPlayPause)
            MainNavigationBar(destination, onNavigate)
        }
    }
}

@Composable
private fun PermissionContent(onGrantPermission: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(25.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF6D45D8), Color(0xFF16A6D6)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.MusicNote, null, tint = Color.White, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text("Your music, together.", color = AppText, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Allow access to audio on this device so Music can organize and play your library.",
            color = AppMuted, fontSize = 13.sp, lineHeight = 20.sp
        )
        Spacer(Modifier.height(22.dp))
        Button(onClick = onGrantPermission, shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppAccent)) {
            Text("Allow music access", color = Color.White)
        }
    }
}

@Composable
private fun HomeContent(
    songs: List<Song>,
    favorites: Set<Long>,
    recentIds: List<Long>,
    playlists: List<MusicPlaylist>,
    playback: PlaybackUiState,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onOpenLibrary: (LibraryFilter) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddNext: (Song) -> Unit,
    onShare: (Song) -> Unit,
    onTrackInfo: (Song) -> Unit
) {
    val byId = remember(songs) { songs.associateBy { it.id } }
    val recentlyPlayed = remember(songs, recentIds) {
        recentIds.mapNotNull(byId::get).ifEmpty { songs.sortedByDescending { it.dateAddedSeconds } }.take(8)
    }
    val albumCount = remember(songs) { songs.asSequence().map { it.albumId }.distinct().count() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Music", color = AppText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                    Text("${songs.size} songs in your library", color = AppMuted, fontSize = 12.sp)
                }
                if (isLoading) {
                    CircularProgressIndicator(color = AppAccent, strokeWidth = 2.dp, modifier = Modifier.size(19.dp))
                } else {
                    IconAction(Icons.Filled.Refresh, "Refresh library", onRefresh)
                }
                IconAction(Icons.Filled.Search, "Search", onSearch)
                IconAction(Icons.Filled.Settings, "Settings", onSettings)
            }
        }
        if (songs.isEmpty()) {
            item { EmptyLibraryCard(onRefresh) }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAccessTile("Favorites", favorites.size.toString(), Icons.Filled.Favorite,
                        Modifier.weight(1f)) { onOpenLibrary(LibraryFilter.Favorites) }
                    QuickAccessTile("Playlists", playlists.size.toString(), Icons.AutoMirrored.Filled.QueueMusic,
                        Modifier.weight(1f)) { onOpenLibrary(LibraryFilter.Playlists) }
                    QuickAccessTile("Albums", albumCount.toString(), Icons.Filled.Album,
                        Modifier.weight(1f)) { onOpenLibrary(LibraryFilter.Albums) }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader("Recently played", "See all") { onOpenLibrary(LibraryFilter.Recent) }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        items(recentlyPlayed, key = { it.id }) { song ->
                            RecentTrackCard(song) {
                                onPlaySongs(songs, songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0))
                            }
                        }
                    }
                }
            }
            item {
                SectionHeader("All songs · ${songs.size}", "Shuffle") {
                    onPlaySongs(songs, 0)
                }
            }
            items(songs, key = { it.id }) { song ->
                SongRow(
                    song = song,
                    isFavorite = song.id in favorites,
                    isCurrent = song.id == playback.songId,
                    onClick = {
                        val index = songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                        onPlaySongs(songs, index)
                    },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onAddNext = { onAddNext(song) },
                    onShare = { onShare(song) },
                    onInfo = { onTrackInfo(song) }
                )
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(76.dp).clickable(onClick = onClick),
        color = AppSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AppBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = AppAccent, modifier = Modifier.size(18.dp))
            Column {
                Text(title, color = AppText, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(detail, color = AppMuted, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun RecentTrackCard(song: Song, onClick: () -> Unit) {
    Column(modifier = Modifier.width(108.dp).clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ArtworkImage(song.artworkUri, Modifier.size(108.dp), 15.dp, 108.dp)
        Text(song.title, color = AppText, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist.ifBlank { "Unknown artist" }, color = AppMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SearchContent(
    songs: List<Song>,
    favorites: Set<Long>,
    query: String,
    currentSongId: Long?,
    onQueryChange: (String) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddNext: (Song) -> Unit,
    onShare: (Song) -> Unit,
    onTrackInfo: (Song) -> Unit
) {
    val results = remember(songs, query) {
        if (query.isBlank()) emptyList()
        else songs.filter { song ->
            listOf(song.title, song.artist, song.album, song.relativePath)
                .any { it.contains(query.trim(), ignoreCase = true) }
        }.sortedBy { it.title.lowercase() }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 18.dp)) {
        Text("Search", color = AppText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Songs, artists, albums, folders", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = AppMuted) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, "Clear search", tint = AppMuted)
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppAccent,
                unfocusedBorderColor = AppBorder,
                focusedTextColor = AppText,
                unfocusedTextColor = AppText,
                cursorColor = AppAccent
            )
        )
        Spacer(Modifier.height(16.dp))
        when {
            query.isBlank() -> Text("Search your offline music library.", color = AppMuted, fontSize = 13.sp)
            results.isEmpty() -> Text("No matches found.", color = AppMuted, fontSize = 13.sp)
            else -> {
                Text(results.size.toString() + " results", color = AppMuted, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    items(results, key = { it.id }) { song ->
                        SongRow(
                            song, song.id in favorites, song.id == currentSongId,
                            { onPlaySongs(results, results.indexOf(song)) },
                            { onToggleFavorite(song) }, { onAddToPlaylist(song) },
                            { onAddNext(song) }, { onShare(song) }, { onTrackInfo(song) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryContent(
    songs: List<Song>,
    favorites: Set<Long>,
    recentIds: List<Long>,
    playlists: List<MusicPlaylist>,
    selectedFilter: LibraryFilter,
    currentSongId: Long?,
    onFilterChange: (LibraryFilter) -> Unit,
    onRefresh: () -> Unit,
    onPlaySongs: (List<Song>, Int, Boolean) -> Unit,
    onSelectSong: (Song) -> Unit,
    pickerMode: Boolean,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddNext: (Song) -> Unit,
    onShare: (Song) -> Unit,
    onTrackInfo: (Song) -> Unit,
    onCreatePlaylist: (String) -> Boolean,
    onDeletePlaylist: (String) -> Unit,
    onRemoveTrackFromPlaylist: (String, Long) -> Unit
) {
    var selectedCollection by remember { mutableStateOf<UiCollection?>(null) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var newPlaylistName by rememberSaveable { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedFilter) { selectedCollection = null }

    val collections = remember(songs, playlists, selectedFilter) {
        val byId = songs.associateBy { it.id }
        when (selectedFilter) {
            LibraryFilter.Albums -> songs.groupBy {
                (if (it.albumId > 0L) it.albumId.toString() else it.album.lowercase()) + "|" + it.artist.lowercase()
            }.values.map { group ->
                val first = group.first()
                UiCollection(
                    first.album.ifBlank { "Unknown album" },
                    (first.artist.ifBlank { "Unknown artist" }) + " · " + group.size + " songs",
                    group, first.artworkUri
                )
            }.sortedBy { it.title.lowercase() }

            LibraryFilter.Artists -> songs.groupBy { it.artist.ifBlank { "Unknown artist" } }
                .values.map { group ->
                    UiCollection(
                        group.first().artist.ifBlank { "Unknown artist" },
                        group.size.toString() + " songs",
                        group, group.firstOrNull()?.artworkUri
                    )
                }.sortedBy { it.title.lowercase() }

            LibraryFilter.Folders -> songs.groupBy { it.relativePath.ifBlank { "Unknown folder" } }
                .map { (path, group) ->
                    UiCollection(
                        path.trimEnd('/').substringAfterLast('/').ifBlank { "Music" },
                        path + " · " + group.size + " songs",
                        group, group.firstOrNull()?.artworkUri
                    )
                }.sortedBy { it.title.lowercase() }

            LibraryFilter.Playlists -> playlists.map { playlist ->
                val tracks = playlist.songIds.mapNotNull(byId::get)
                UiCollection(
                    playlist.name, tracks.size.toString() + " songs · Playlist",
                    tracks, tracks.firstOrNull()?.artworkUri, isPlaylist = true
                )
            }

            else -> emptyList()
        }
    }

    val visibleSongs = remember(songs, favorites, recentIds, selectedFilter) {
        when (selectedFilter) {
            LibraryFilter.Favorites -> songs.filter { it.id in favorites }
            LibraryFilter.Recent -> {
                val byId = songs.associateBy { it.id }
                recentIds.mapNotNull(byId::get)
            }
            else -> songs
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 18.dp)) {
        if (selectedCollection != null) {
            val collection = selectedCollection!!
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconAction(Icons.AutoMirrored.Filled.ArrowBack, "Back to library") { selectedCollection = null }
                Column(modifier = Modifier.weight(1f)) {
                    Text(collection.title, color = AppText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(collection.subtitle, color = AppMuted, fontSize = 11.sp)
                }
                IconAction(Icons.Filled.PlayArrow, "Play collection") { onPlaySongs(collection.tracks, 0, false) }
                IconAction(Icons.Filled.Shuffle, "Shuffle collection") { onPlaySongs(collection.tracks, 0, true) }
            }
            Spacer(Modifier.height(14.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(collection.tracks, key = { it.id }) { song ->
                    SongRow(
                        song, song.id in favorites, song.id == currentSongId,
                        { if (pickerMode) onSelectSong(song) else onPlaySongs(collection.tracks, collection.tracks.indexOf(song), false) },
                        { onToggleFavorite(song) }, { onAddToPlaylist(song) },
                        { onAddNext(song) }, { onShare(song) }, { onTrackInfo(song) },
                        onRemoveFromPlaylist = if (collection.isPlaylist) {
                            { onRemoveTrackFromPlaylist(collection.title, song.id) }
                        } else null
                    )
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (pickerMode) "Choose music" else "Your Library", color = AppText, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
                    Text(songs.size.toString() + " songs on this device", color = AppMuted, fontSize = 12.sp)
                }
                if (!pickerMode && selectedFilter == LibraryFilter.Playlists) {
                    IconAction(Icons.AutoMirrored.Filled.PlaylistAdd, "Create playlist") { showCreateDialog = true }
                }
                IconAction(Icons.Filled.Refresh, "Refresh library", onRefresh)
            }
            Spacer(Modifier.height(13.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(LibraryFilter.entries, key = { it.name }) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label, fontSize = 11.sp) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
            Spacer(Modifier.height(13.dp))

            when (selectedFilter) {
                LibraryFilter.Albums, LibraryFilter.Artists, LibraryFilter.Folders, LibraryFilter.Playlists -> {
                    if (collections.isEmpty()) {
                        EmptyListMessage(
                            title = when (selectedFilter) {
                                LibraryFilter.Playlists -> "No playlists yet"
                                LibraryFilter.Albums -> "No albums found"
                                LibraryFilter.Artists -> "No artists found"
                                else -> "No folders found"
                            },
                            subtitle = if (selectedFilter == LibraryFilter.Playlists) "Create a playlist to keep your favourites together." else "Add music to your device and refresh the library.",
                            actionLabel = if (selectedFilter == LibraryFilter.Playlists && !pickerMode) "Create playlist" else null,
                            onAction = { showCreateDialog = true }
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(collections, key = { it.title + it.subtitle }) { collection ->
                                CollectionRow(collection, { selectedCollection = collection }) { pendingDelete = collection.title }
                            }
                        }
                    }
                }
                else -> {
                    if (visibleSongs.isEmpty()) {
                        EmptyListMessage(
                            title = when (selectedFilter) {
                                LibraryFilter.Favorites -> "No favourites yet"
                                LibraryFilter.Recent -> "Nothing played yet"
                                else -> "No songs found"
                            },
                            subtitle = when (selectedFilter) {
                                LibraryFilter.Favorites -> "Tap the heart on a song to save it here."
                                LibraryFilter.Recent -> "Songs you play will appear here."
                                else -> "Add audio files to your device and refresh the library."
                            }
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            items(visibleSongs, key = { it.id }) { song ->
                                SongRow(
                                    song, song.id in favorites, song.id == currentSongId,
                                    { if (pickerMode) onSelectSong(song) else onPlaySongs(visibleSongs, visibleSongs.indexOf(song), false) },
                                    { onToggleFavorite(song) }, { onAddToPlaylist(song) },
                                    { onAddNext(song) }, { onShare(song) }, { onTrackInfo(song) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it.take(60) },
                    singleLine = true,
                    label = { Text("Playlist name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (onCreatePlaylist(newPlaylistName)) {
                        newPlaylistName = ""
                        showCreateDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }

    pendingDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete playlist?") },
            text = { Text("“" + name + "” will be removed. Your music files will stay on the device.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePlaylist(name)
                    pendingDelete = null
                }) { Text("Delete", color = Color(0xFFFF777F)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsContent(
    songCount: Int,
    dynamicColors: Boolean,
    onDynamicColorsChange: (Boolean) -> Unit,
    onRefreshLibrary: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text("Settings", color = AppText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Text("Make Music feel right for you.", color = AppMuted, fontSize = 12.sp)
        }
        item {
            SettingsGroup("SOUND & PLAYBACK") {
                SettingsRow(Icons.Filled.Equalizer, "Equalizer & sound effects",
                    "Use the audio effects available on this device", onOpenEqualizer)
                SettingsHorizontalDivider()
                SettingsRow(Icons.Filled.Timer, "Sleep timer", "Pause playback after a set time", onOpenSleepTimer)
                SettingsHorizontalDivider()
                SettingsRow(Icons.AutoMirrored.Filled.QueueMusic, "Now playing", "Open playback controls and queue", onOpenPlayer)
                SettingsHorizontalDivider()
                SettingsRow(Icons.Filled.Notifications, "Notification controls", "Manage Android playback notification access", onOpenNotificationSettings)
            }
        }
        item {
            SettingsGroup("YOUR LIBRARY") {
                SettingsRow(Icons.Filled.Refresh, "Rescan music", songCount.toString() + " tracks found on this device", onRefreshLibrary)
                SettingsHorizontalDivider()
                SettingsRow(Icons.Filled.Folder, "Open song library", "Browse music stored on this device", onOpenLibrary)
            }
        }
        item {
            SettingsGroup("APPEARANCE") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Tune, null, tint = AppAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Android system colours", color = AppText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Use your device's dynamic colour palette", color = AppMuted, fontSize = 11.sp)
                    }
                    Switch(checked = dynamicColors, onCheckedChange = onDynamicColorsChange)
                }
            }
        }
        item {
            Text("Music · Android 16 Edition\nDesigned for local listening.", color = AppMuted, fontSize = 11.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = AppMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        Surface(color = AppSurface, shape = RoundedCornerShape(17.dp), border = BorderStroke(1.dp, AppBorder)) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = AppAccent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AppText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = AppMuted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun SettingsHorizontalDivider() {
    HorizontalDivider(color = AppBorder, thickness = 0.6.dp, modifier = Modifier.padding(start = 46.dp))
}

@Composable
private fun MainNavigationBar(destination: MainDestination, onNavigate: (MainDestination) -> Unit) {
    Surface(color = AppBackground, tonalElevation = 0.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavigationItem(MainDestination.Home, destination, Icons.Filled.Home, "Home", onNavigate)
            NavigationItem(MainDestination.Search, destination, Icons.Filled.Search, "Search", onNavigate)
            NavigationItem(MainDestination.Library, destination, Icons.Filled.LibraryMusic, "Library", onNavigate)
            NavigationItem(MainDestination.Settings, destination, Icons.Filled.Settings, "Settings", onNavigate)
        }
    }
    HorizontalDivider(color = AppBorder, thickness = 0.6.dp)
}

@Composable
private fun NavigationItem(
    item: MainDestination,
    selected: MainDestination,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: (MainDestination) -> Unit
) {
    val active = selected == item
    Column(
        modifier = Modifier.width(76.dp).height(54.dp).clip(RoundedCornerShape(14.dp))
            .clickable { onClick(item) }.padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = if (active) AppAccent else AppMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (active) AppAccent else AppMuted, fontSize = 10.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun MiniPlayer(playback: PlaybackUiState, onOpen: () -> Unit, onPlayPause: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp)).background(AppSurfaceRaised)
            .clickable(onClick = onOpen).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(playback.artworkUri, Modifier.size(42.dp), 10.dp, 42.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(playback.title, color = AppText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(playback.artist, color = AppMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onPlayPause, modifier = Modifier.size(40.dp)) {
            Icon(if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (playback.isPlaying) "Pause" else "Play", tint = AppText, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun SongRow(
    song: Song,
    isFavorite: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onAddNext: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().height(66.dp).clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(song.artworkUri, Modifier.size(48.dp), 10.dp, 48.dp)
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                song.title.ifBlank { "Unknown title" },
                color = if (isCurrent) AppAccent else AppText,
                fontSize = 13.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                song.artist.ifBlank { "Unknown artist" },
                color = AppMuted, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Text(formatDuration(song.durationMs), color = AppMuted, fontSize = 10.sp)
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
            Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Favourite", tint = if (isFavorite) Color(0xFFFF7D9B) else AppMuted, modifier = Modifier.size(17.dp))
        }
        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.MoreVert, "More options", tint = AppMuted, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text(if (isFavorite) "Remove from favourites" else "Add to favourites") },
                    leadingIcon = { Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null) },
                    onClick = { menuExpanded = false; onToggleFavorite() }
                )
                DropdownMenuItem(text = { Text("Add to playlist") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) }, onClick = { menuExpanded = false; onAddToPlaylist() })
                DropdownMenuItem(text = { Text("Play next") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null) }, onClick = { menuExpanded = false; onAddNext() })
                DropdownMenuItem(text = { Text("Share audio") }, leadingIcon = { Icon(Icons.Filled.Share, null) }, onClick = { menuExpanded = false; onShare() })
                DropdownMenuItem(text = { Text("Track details") }, leadingIcon = { Icon(Icons.Filled.Info, null) }, onClick = { menuExpanded = false; onInfo() })
                if (onRemoveFromPlaylist != null) {
                    DropdownMenuItem(
                        text = { Text("Remove from this playlist") },
                        leadingIcon = { Icon(Icons.Filled.DeleteOutline, null) },
                        onClick = { menuExpanded = false; onRemoveFromPlaylist() }
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionRow(collection: UiCollection, onClick: () -> Unit, onDelete: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).padding(vertical = 5.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(collection.artworkUri, Modifier.size(50.dp), 11.dp, 50.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(collection.title, color = AppText, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(collection.subtitle, color = AppMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (collection.isPlaylist) {
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.MoreVert, "Playlist options", tint = AppMuted, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Delete playlist") },
                        leadingIcon = { Icon(Icons.Filled.DeleteOutline, null) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = AppText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
            Text(action, color = AppAccent, fontSize = 11.sp)
        }
    }
}

@Composable
private fun IconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(icon, description, tint = AppText, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun EmptyLibraryCard(onRefresh: () -> Unit) {
    Surface(color = AppSurface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, AppBorder)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 25.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.LibraryMusic, null, tint = AppAccent, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text("Your library is waiting", color = AppText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(5.dp))
            Text("Add audio files to your device, then scan your music.", color = AppMuted, fontSize = 12.sp)
            Spacer(Modifier.height(13.dp))
            TextButton(onClick = onRefresh) { Text("Scan library", color = AppAccent) }
        }
    }
}

@Composable
private fun EmptyListMessage(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 54.dp, start = 18.dp, end = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.MusicNote, null, tint = AppMuted, modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text(subtitle, color = AppMuted, fontSize = 12.sp, lineHeight = 18.sp)
        if (actionLabel != null) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onAction) { Text(actionLabel, color = AppAccent) }
        }
    }
}

private object ArtworkBitmapCache {
    private val cache = object : LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024L) / 16L).coerceIn(4L * 1024L, 24L * 1024L).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    fun get(uri: Uri, targetSizePx: Int): Bitmap? =
        synchronized(cache) { cache.get(cacheKey(uri, targetSizePx)) }

    fun load(context: android.content.Context, uri: Uri, targetSizePx: Int): Bitmap? {
        val key = cacheKey(uri, targetSizePx)
        synchronized(cache) { cache.get(key) }?.let { return it }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        }.onFailure { return null }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleTarget = (targetSizePx * 2).coerceAtLeast(128)
        val longestSide = maxOf(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (longestSide / sampleSize > sampleTarget && sampleSize < (1 shl 29)) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull() ?: return null

        synchronized(cache) { cache.put(key, bitmap) }
        return bitmap
    }

    private fun cacheKey(uri: Uri, targetSizePx: Int) = "$uri@$targetSizePx"
}

@Composable
private fun ArtworkImage(
    uri: Uri?,
    modifier: Modifier = Modifier,
    corner: Dp = 12.dp,
    targetSize: Dp = 160.dp
) {
    val context = LocalContext.current
    val targetSizePx = with(LocalDensity.current) { targetSize.roundToPx().coerceAtLeast(64) }
    val cached = remember(uri, targetSizePx) {
        uri?.let { ArtworkBitmapCache.get(it, targetSizePx) }
    }
    val bitmap: Bitmap? by produceState(initialValue = cached, key1 = uri, key2 = targetSizePx) {
        value = if (uri == null) null else cached ?: withContext(Dispatchers.IO) {
            ArtworkBitmapCache.load(context, uri, targetSizePx)
        }
    }

    val loadedBitmap = bitmap
    if (loadedBitmap != null) {
        Image(
            loadedBitmap.asImageBitmap(),
            contentDescription = "Album artwork",
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(corner))
        )
    } else {
        Box(
            modifier = modifier.clip(RoundedCornerShape(corner))
                .background(Brush.linearGradient(listOf(Color(0xFF3B2C69), Color(0xFF13506A), Color(0xFF20243A)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.MusicNote, null, tint = Color(0xFFD7D2FF), modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
fun PlayerScreen(
    state: PlaybackUiState,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenEqualizer: () -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSelectQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onClearQueue: () -> Unit
) {
    var sliderValue by remember(state.songId) { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showToolsMenu by remember { mutableStateOf(false) }

    val targetProgress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 450, easing = LinearEasing),
        label = "playback-progress"
    )

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF171626), Color(0xFF0C0D14), AppBackground))
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 24.dp).verticalScroll(rememberScrollState())
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                IconAction(Icons.AutoMirrored.Filled.ArrowBack, "Close player", onClose)
                Text("NOW PLAYING", color = AppMuted, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Box {
                    IconAction(Icons.AutoMirrored.Filled.QueueMusic, "Play queue") { showQueue = true }
                }
                Box {
                    IconAction(Icons.Filled.MoreVert, "Playback tools") { showToolsMenu = true }
                    DropdownMenu(expanded = showToolsMenu, onDismissRequest = { showToolsMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Sound quality & equalizer") },
                            leadingIcon = { Icon(Icons.Filled.Equalizer, null) },
                            onClick = { showToolsMenu = false; onOpenEqualizer() }
                        )
                        DropdownMenuItem(
                            text = { Text("Sleep timer") },
                            leadingIcon = { Icon(Icons.Filled.Timer, null) },
                            onClick = { showToolsMenu = false; showTimer = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Playback speed · ${state.speed}×") },
                            leadingIcon = { Icon(Icons.Filled.Speed, null) },
                            onClick = { showToolsMenu = false; showSpeed = true }
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ArtworkImage(state.artworkUri, Modifier.size(260.dp), 24.dp, 260.dp)
            }
            Spacer(Modifier.height(24.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.title, color = AppText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(state.artist, color = AppMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(44.dp)) {
                    Icon(
                        if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        "Favourite",
                        tint = if (state.isFavorite) Color(0xFFFF7D9B) else AppMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(15.dp))
            Canvas(
                modifier = Modifier.fillMaxWidth().height(28.dp)
                    .pointerInput(state.durationMs) {
                        detectTapGestures { point ->
                            val fraction = (point.x / size.width.toFloat()).coerceIn(0f, 1f)
                            sliderValue = fraction
                            onSeekTo((state.durationMs * fraction).toLong())
                        }
                    }
                    .pointerInput(state.durationMs) {
                        detectDragGestures(
                            onDragStart = { point ->
                                isDragging = true
                                sliderValue = (point.x / size.width.toFloat()).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                onSeekTo((state.durationMs * sliderValue).toLong())
                                isDragging = false
                            },
                            onDragCancel = { isDragging = false }
                        ) { change, _ ->
                            change.consume()
                            sliderValue = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                    }
            ) {
                val trackHeight = 3.dp.toPx()
                val centerY = size.height / 2f
                val visibleProgress = if (isDragging) sliderValue else animatedProgress
                val progressWidth = size.width * visibleProgress.coerceIn(0f, 1f)
                drawRoundRect(
                    color = AppBorder,
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(size.width, trackHeight),
                    cornerRadius = CornerRadius(trackHeight, trackHeight)
                )
                if (progressWidth > 0f) {
                    drawRoundRect(
                        color = AppAccent,
                        topLeft = Offset(0f, centerY - trackHeight / 2f),
                        size = Size(progressWidth, trackHeight),
                        cornerRadius = CornerRadius(trackHeight, trackHeight)
                    )
                    drawCircle(
                        color = AppAccent,
                        radius = 5.dp.toPx(),
                        center = Offset(progressWidth.coerceIn(5.dp.toPx(), size.width), centerY)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(if (isDragging) (state.durationMs * sliderValue).toLong() else state.positionMs), color = AppMuted, fontSize = 10.sp)
                Text(formatDuration(state.durationMs), color = AppMuted, fontSize = 10.sp)
            }

            Spacer(Modifier.height(17.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Filled.Shuffle, "Shuffle", tint = if (state.shuffleEnabled) AppAccent else AppMuted, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Filled.SkipPrevious, "Previous track", tint = AppText, modifier = Modifier.size(29.dp))
                }
                Surface(
                    modifier = Modifier.size(62.dp).clip(CircleShape).clickable(onClick = onPlayPause),
                    shape = CircleShape, color = AppAccent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (state.isPlaying) "Pause" else "Play", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Filled.SkipNext, "Next track", tint = AppText, modifier = Modifier.size(29.dp))
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(42.dp)) {
                    Icon(
                        if (state.repeatMode == 1) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        "Repeat",
                        tint = if (state.repeatMode != 0) AppAccent else AppMuted,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            if (state.queue.isNotEmpty()) {
                SectionHeader("Up next", "View queue") { showQueue = true }
                state.queue.drop((state.currentQueueIndex + 1).coerceAtLeast(0)).take(2).forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        ArtworkImage(item.artworkUri, Modifier.size(38.dp), 8.dp, 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(item.title, color = AppText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.artist, color = AppMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = AppSurface) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Play queue", color = AppText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(state.queue.size.toString() + " tracks", color = AppMuted, fontSize = 11.sp)
                    }
                    TextButton(onClick = { onClearQueue(); showQueue = false }) { Text("Clear", color = AppAccent) }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    itemsIndexed(state.queue, key = { index, item -> item.mediaId + "-" + index }) { index, item ->
                        QueueRow(
                            item, index == state.currentQueueIndex,
                            { onSelectQueueItem(index); showQueue = false },
                            { onMoveQueueItem(index, index - 1) },
                            { onMoveQueueItem(index, index + 1) },
                            { onRemoveQueueItem(index) },
                            index > 0, index < state.queue.lastIndex
                        )
                    }
                }
            }
        }
    }

    if (showTimer) {
        val timerOptions = listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "1 hour", 90 to "1.5 hours", 120 to "2 hours")
        AlertDialog(
            onDismissRequest = { showTimer = false },
            title = { Text("Sleep timer") },
            text = {
                Column {
                    timerOptions.forEach { (minutes, label) ->
                        TextButton(onClick = { onSetSleepTimer(minutes); showTimer = false }, modifier = Modifier.fillMaxWidth()) {
                            Text(label, color = AppText, modifier = Modifier.weight(1f))
                            if (minutes == 0) Icon(Icons.Filled.Close, null, tint = AppMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showSpeed) {
        val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
        AlertDialog(
            onDismissRequest = { showSpeed = false },
            title = { Text("Playback speed") },
            text = {
                Column {
                    speeds.forEach { speed ->
                        TextButton(onClick = { onSetSpeed(speed); showSpeed = false }, modifier = Modifier.fillMaxWidth()) {
                            Text(speed.toString() + "×", color = if (speed == state.speed) AppAccent else AppText, modifier = Modifier.weight(1f))
                            if (speed == state.speed) Icon(Icons.Filled.Check, null, tint = AppAccent, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun PlayerTool(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(68.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = AppAccent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, color = AppMuted, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun QueueRow(
    item: QueueTrackUi,
    isCurrent: Boolean,
    onSelect: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) AppAccentSoft else Color.Transparent)
            .clickable(onClick = onSelect).padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(item.artworkUri, Modifier.size(42.dp), 9.dp, 42.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, color = if (isCurrent) AppAccent else AppText, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.artist, color = AppMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.KeyboardArrowUp, "Move up", tint = if (canMoveUp) AppMuted else AppBorder, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.KeyboardArrowDown, "Move down", tint = if (canMoveDown) AppMuted else AppBorder, modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Filled.Close, "Remove from queue", tint = AppMuted, modifier = Modifier.size(17.dp))
        }
    }
}
