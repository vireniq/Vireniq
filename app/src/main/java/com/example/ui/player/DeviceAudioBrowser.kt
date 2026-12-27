package com.example.ui.player

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.formatTimecode
import com.example.ui.theme.MonoTimecodeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class DeviceAudioEntry(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val folderId: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val formatBadge: String,
    val dateModifiedSec: Long
)

data class DeviceAudioFolder(
    val folderId: String,
    val name: String,
    val tracks: List<DeviceAudioEntry>,
    val totalSizeBytes: Long
)

enum class AudioSortOption(val label: String) {
    NEWEST("Newest"),
    NAME("Name"),
    ARTIST("Artist"),
    DURATION("Duration")
}

enum class AudioBrowserView(val label: String) {
    FOLDERS("Folders"),
    ALL("All Songs")
}

fun requiredAudioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

fun hasAudioReadPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, requiredAudioPermission()) == PackageManager.PERMISSION_GRANTED

private object AudioArtCache {
    private val cache = object : LruCache<Long, Bitmap>(64) {}
    fun get(id: Long): Bitmap? = cache.get(id)
    fun put(id: Long, bmp: Bitmap) {
        cache.put(id, bmp)
    }
}

suspend fun loadDeviceAudios(context: Context): List<DeviceAudioEntry> = withContext(Dispatchers.IO) {
    val result = mutableListOf<DeviceAudioEntry>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }
    val projection = buildList {
        add(MediaStore.Audio.Media._ID)
        add(MediaStore.Audio.Media.TITLE)
        add(MediaStore.Audio.Media.DISPLAY_NAME)
        add(MediaStore.Audio.Media.ARTIST)
        add(MediaStore.Audio.Media.ALBUM)
        add(MediaStore.Audio.Media.DURATION)
        add(MediaStore.Audio.Media.SIZE)
        add(MediaStore.Audio.Media.DATE_MODIFIED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(MediaStore.Audio.Media.RELATIVE_PATH)
        } else {
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
        }
    }.toTypedArray()

    runCatching {
        context.contentResolver.query(
            collection,
            projection,
            "${MediaStore.Audio.Media.DURATION} >= ?",
            arrayOf("2000"),
            "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
            val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val modCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
            val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            }

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(collection, id)
                val dispName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                val rawTitle = if (titleCol >= 0) cursor.getString(titleCol).orEmpty() else ""
                val cleanTitle = rawTitle.takeIf { it.isNotBlank() && it != "<unknown>" }
                    ?: dispName.substringBeforeLast('.').ifBlank { "Track_$id" }
                val artist = if (artistCol >= 0) {
                    cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                } else "Unknown Artist"
                val album = if (albumCol >= 0) {
                    cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Local Audio"
                } else "Local Audio"
                val dur = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                val mod = if (modCol >= 0) cursor.getLong(modCol).coerceAtLeast(0L) else 0L
                val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                val folderName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    rawPath.trim('/').substringAfterLast('/').ifBlank { "Music" }
                } else {
                    runCatching { File(rawPath).parentFile?.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Music"
                }
                val folderId = folderName.lowercase(Locale.US)
                val ext = dispName.substringAfterLast('.', "").uppercase(Locale.US)
                    .takeIf { it.length in 2..5 } ?: "AUDIO"
                result.add(
                    DeviceAudioEntry(
                        id = id,
                        uri = uri,
                        title = cleanTitle,
                        artist = artist,
                        album = album,
                        folderId = folderId,
                        folderName = folderName,
                        durationMs = dur,
                        sizeBytes = size,
                        formatBadge = ext,
                        dateModifiedSec = mod
                    )
                )
            }
        }
    }
    result
}

private fun sortAudios(list: List<DeviceAudioEntry>, sort: AudioSortOption): List<DeviceAudioEntry> = when (sort) {
    AudioSortOption.NEWEST -> list.sortedByDescending { it.dateModifiedSec }
    AudioSortOption.NAME -> list.sortedBy { it.title.lowercase(Locale.US) }
    AudioSortOption.ARTIST -> list.sortedBy { it.artist.lowercase(Locale.US) }
    AudioSortOption.DURATION -> list.sortedByDescending { it.durationMs }
}

private fun formatAudioSize(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> String.format(Locale.US, "%.1f GB", bytes / 1_073_741_824.0)
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(Locale.US, "%d KB", bytes / 1024L)
    else -> "$bytes B"
}

@Composable
private fun AudioArtThumb(entry: DeviceAudioEntry, accent: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val art by produceState<Bitmap?>(initialValue = AudioArtCache.get(entry.id), key1 = entry.id) {
        if (value != null) return@produceState
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(entry.uri, Size(140, 140), null)
                } else {
                    val mmr = MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, entry.uri)
                        val bytes = mmr.embeddedPicture
                        if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
                    } finally {
                        runCatching { mmr.release() }
                    }
                }
            }.getOrNull()
        }
        if (loaded != null) {
            AudioArtCache.put(entry.id, loaded)
            value = loaded
        }
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (art != null) {
            Image(
                bitmap = art!!.asImageBitmap(),
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = accent, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
fun DeviceAudioBrowserContent(
    hasPermission: Boolean,
    accent: Color,
    accentCyan: Color,
    onRequestPermission: () -> Unit,
    onOpenFilesPicker: () -> Unit,
    onOpenStreamDialog: () -> Unit,
    onPlayFromList: (tracks: List<DeviceAudioEntry>, startIndex: Int) -> Unit,
    currentPlayingUri: Uri?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tracks by remember { mutableStateOf<List<DeviceAudioEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableStateOf(0) }
    var viewMode by remember { mutableStateOf(AudioBrowserView.FOLDERS) }
    var sortOption by remember { mutableStateOf(AudioSortOption.NEWEST) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = selectedFolderId != null) {
        selectedFolderId = null
    }

    LaunchedEffect(hasPermission, refreshTick) {
        if (!hasPermission) {
            tracks = emptyList()
            return@LaunchedEffect
        }
        isLoading = true
        tracks = loadDeviceAudios(context)
        isLoading = false
    }

    val filtered = remember(tracks, searchQuery, sortOption) {
        val q = searchQuery.trim().lowercase(Locale.US)
        val base = if (q.isEmpty()) tracks else tracks.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.artist.lowercase(Locale.US).contains(q) ||
                it.folderName.lowercase(Locale.US).contains(q)
        }
        sortAudios(base, sortOption)
    }

    val folders = remember(filtered, sortOption) {
        filtered
            .groupBy { it.folderId }
            .map { (fid, list) ->
                DeviceAudioFolder(
                    folderId = fid,
                    name = list.firstOrNull()?.folderName ?: "Music",
                    tracks = list,
                    totalSizeBytes = list.sumOf { it.sizeBytes }
                )
            }
            .let { fList ->
                when (sortOption) {
                    AudioSortOption.NAME -> fList.sortedBy { it.name.lowercase(Locale.US) }
                    AudioSortOption.ARTIST -> fList.sortedBy { it.tracks.firstOrNull()?.artist?.lowercase(Locale.US) ?: "" }
                    AudioSortOption.DURATION -> fList.sortedByDescending { f -> f.tracks.sumOf { it.durationMs } }
                    AudioSortOption.NEWEST -> fList.sortedByDescending { f -> f.tracks.maxOfOrNull { it.dateModifiedSec } ?: 0L }
                }
            }
    }

    val activeFolder = remember(folders, selectedFolderId) {
        selectedFolderId?.let { id -> folders.firstOrNull { it.folderId == id } }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!hasPermission) {
            Box(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.LibraryMusic, null, tint = accent, modifier = Modifier.size(40.dp))
                        }
                    }
                    Text(
                        "Show All Your Music",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Allow audio access to browse all songs, music & recordings folder-wise right here — no need to pick files one by one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth(0.82f).height(50.dp).testTag("audio_allow_perm_btn")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Allow Audio Access", fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenFilesPicker,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Icon(Icons.Rounded.Folder, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Browse Files", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = onOpenStreamDialog,
                            border = BorderStroke(1.dp, accentCyan.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Rounded.Radio, null, tint = accentCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stream URL", color = accentCyan)
                        }
                    }
                }
            }
            return@Column
        }

        // Toolbar row: Folder back / count / search / sort / refresh
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeFolder != null) {
                IconButton(onClick = { selectedFolderId = null }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to folders", tint = Color.White)
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = if (activeFolder == null) 4.dp else 0.dp)) {
                Text(
                    text = activeFolder?.name ?: "Device Music",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (activeFolder != null) {
                        "${activeFolder.tracks.size} song${if (activeFolder.tracks.size == 1) "" else "s"} • ${formatAudioSize(activeFolder.totalSizeBytes)}"
                    } else {
                        "${folders.size} folders • ${filtered.size} tracks"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
            IconButton(onClick = {
                searchOpen = !searchOpen
                if (!searchOpen) searchQuery = ""
            }) {
                Icon(
                    if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    "Search audio",
                    tint = Color.White
                )
            }
            IconButton(onClick = {
                val vals = AudioSortOption.entries
                sortOption = vals[(vals.indexOf(sortOption) + 1) % vals.size]
            }) {
                Icon(Icons.AutoMirrored.Rounded.Sort, "Sort: ${sortOption.label}", tint = accent)
            }
            IconButton(onClick = { refreshTick++ }) {
                Icon(Icons.Rounded.Refresh, "Refresh audio library", tint = Color.White)
            }
        }

        AnimatedVisibility(visible = searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search songs, artists or folders…", color = Color.White.copy(alpha = 0.5f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }

        if (activeFolder == null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AudioBrowserView.entries.forEach { vm ->
                    val sel = viewMode == vm
                    FilterChip(
                        selected = sel,
                        onClick = { viewMode = vm },
                        label = { Text(vm.label) },
                        leadingIcon = {
                            Icon(
                                if (vm == AudioBrowserView.FOLDERS) Icons.Rounded.Folder else Icons.Rounded.ViewList,
                                null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent,
                            selectedLabelColor = Color.Black,
                            selectedLeadingIconColor = Color.Black,
                            labelColor = Color.White
                        )
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "Sort: ${sortOption.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = accent)
            }
        } else if (activeFolder != null) {
            // Folder track list
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Button(
                        onClick = { onPlayFromList(activeFolder.tracks, 0) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play All (${activeFolder.tracks.size})", fontWeight = FontWeight.Bold)
                    }
                }
                itemsIndexed(activeFolder.tracks, key = { _, e -> e.id }) { idx, entry ->
                    AudioTrackRow(
                        entry = entry,
                        accent = accent,
                        isPlayingCurrent = entry.uri == currentPlayingUri,
                        onClick = { onPlayFromList(activeFolder.tracks, idx) }
                    )
                }
            }
        } else if (viewMode == AudioBrowserView.FOLDERS) {
            if (folders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No local audio files found on this device.\nTap + above to pick files or stream a URL.",
                        color = Color.White.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(folders, key = { it.folderId }) { folder ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedFolderId = folder.folderId }
                                .testTag("audio_folder_${folder.folderId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, null, tint = accent, modifier = Modifier.size(28.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        folder.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${folder.tracks.size} song${if (folder.tracks.size == 1) "" else "s"} • ${formatAudioSize(folder.totalSizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                }
                                IconButton(onClick = { onPlayFromList(folder.tracks, 0) }) {
                                    Icon(Icons.Rounded.PlayArrow, "Play folder", tint = accent)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No songs match your search.",
                        color = Color.White.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(filtered, key = { _, e -> e.id }) { idx, entry ->
                        AudioTrackRow(
                            entry = entry,
                            accent = accent,
                            isPlayingCurrent = entry.uri == currentPlayingUri,
                            onClick = { onPlayFromList(filtered, idx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioTrackRow(
    entry: DeviceAudioEntry,
    accent: Color,
    isPlayingCurrent: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isPlayingCurrent) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, if (isPlayingCurrent) accent else Color.White.copy(alpha = 0.09f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AudioArtThumb(entry, accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isPlayingCurrent) accent else Color.White,
                    fontWeight = if (isPlayingCurrent) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${entry.artist} • ${entry.formatBadge} • ${entry.folderName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                formatTimecode(entry.durationMs),
                style = MonoTimecodeStyle,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}
