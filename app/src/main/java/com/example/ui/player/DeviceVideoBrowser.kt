package com.example.ui.player

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import com.example.data.VideoHistoryState
import com.example.data.VideoResumeMode
import com.example.data.VideoWatchRecord
import com.example.ui.components.formatTimecode
import com.example.ui.theme.MonoTimecodeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class DeviceVideoEntry(
    val id: Long,
    val uri: Uri,
    val title: String,
    val folderId: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateModifiedSec: Long
)

data class DeviceVideoFolder(
    val folderId: String,
    val name: String,
    val videos: List<DeviceVideoEntry>,
    val totalSizeBytes: Long
)

enum class VideoSortOption(val label: String) {
    NEWEST("Newest"),
    NAME("Name"),
    SIZE("Size"),
    DURATION("Duration")
}

enum class VideoBrowserView(val label: String) {
    FOLDERS("Folders"),
    ALL("All Videos")
}

fun requiredVideoPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

fun hasVideoReadPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, requiredVideoPermission()) == PackageManager.PERMISSION_GRANTED

private object VideoThumbCache {
    private val cache = object : LruCache<Long, Bitmap>(64) {}
    fun get(id: Long): Bitmap? = cache.get(id)
    fun put(id: Long, bmp: Bitmap) {
        cache.put(id, bmp)
    }
}

suspend fun loadDeviceVideos(context: Context): List<DeviceVideoEntry> = withContext(Dispatchers.IO) {
    val result = mutableListOf<DeviceVideoEntry>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    }
    val projection = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.BUCKET_ID,
        MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.SIZE,
        MediaStore.Video.Media.WIDTH,
        MediaStore.Video.Media.HEIGHT,
        MediaStore.Video.Media.DATE_MODIFIED
    )
    runCatching {
        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
            val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
            val modCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(collection, id)
                val name = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: "Video_$id"
                val folderName = if (bucketNameCol >= 0) {
                    cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Internal Storage"
                } else "Videos"
                val folderId = if (bucketIdCol >= 0) {
                    cursor.getString(bucketIdCol)?.takeIf { it.isNotBlank() } ?: folderName
                } else folderName
                val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                val w = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0
                val h = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0
                val mod = if (modCol >= 0) cursor.getLong(modCol).coerceAtLeast(0L) else 0L
                result.add(DeviceVideoEntry(id, uri, name, folderId, folderName, duration, size, w, h, mod))
            }
        }
    }
    result
}

private fun sortVideos(list: List<DeviceVideoEntry>, sort: VideoSortOption): List<DeviceVideoEntry> = when (sort) {
    VideoSortOption.NEWEST -> list.sortedByDescending { it.dateModifiedSec }
    VideoSortOption.NAME -> list.sortedBy { it.title.lowercase(Locale.US) }
    VideoSortOption.SIZE -> list.sortedByDescending { it.sizeBytes }
    VideoSortOption.DURATION -> list.sortedByDescending { it.durationMs }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> String.format(Locale.US, "%.1f GB", bytes / 1_073_741_824.0)
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(Locale.US, "%d KB", bytes / 1024L)
    else -> "$bytes B"
}

@Composable
private fun VideoThumbnailBox(
    video: DeviceVideoEntry,
    watchRecord: VideoWatchRecord?,
    isLastPlayed: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = VideoThumbCache.get(video.id), key1 = video.id) {
        if (value != null) return@produceState
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(video.uri, Size(240, 160), null)
                } else {
                    val mmr = MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, video.uri)
                        mmr.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } finally {
                        runCatching { mmr.release() }
                    }
                }
            }.getOrNull()
        }
        if (loaded != null) {
            VideoThumbCache.put(video.id, loaded)
            value = loaded
        }
    }

    val progress = remember(watchRecord, video.durationMs) {
        when {
            watchRecord == null -> 0f
            watchRecord.completed -> 1f
            watchRecord.durationMs > 0L -> watchRecord.progressFraction
            video.durationMs > 0L -> (watchRecord.positionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1A1F28)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = thumb
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color(0xFF00C2FF).copy(alpha = 0.7f),
                modifier = Modifier.size(26.dp)
            )
        }

        // Last played overlay play badge
        if (isLastPlayed) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF00C2FF),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Last played",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (video.durationMs > 0L) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.Black.copy(alpha = 0.74f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = 4.dp, end = 4.dp, bottom = if (progress > 0.01f) 7.dp else 4.dp)
            ) {
                Text(
                    text = formatTimecode(video.durationMs),
                    style = MonoTimecodeStyle,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        // MX Player-style cyan progress bar along bottom edge of thumbnail
        if (progress > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .background(if (watchRecord?.completed == true) Color(0xFF4ADE80) else Color(0xFF00C2FF))
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceVideoBrowserScreen(
    hasPermission: Boolean,
    decoderMode: PlayerDecoderMode,
    resizeMode: PlayerResizeMode,
    historyState: VideoHistoryState,
    browserView: VideoBrowserView,
    sortOption: VideoSortOption,
    selectedFolderId: String?,
    onBrowserViewChange: (VideoBrowserView) -> Unit,
    onSortOptionChange: (VideoSortOption) -> Unit,
    onSelectedFolderChange: (String?) -> Unit,
    onResumeModeChange: (VideoResumeMode) -> Unit,
    onClearHistory: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenGalleryPicker: () -> Unit,
    onOpenFilesPicker: () -> Unit,
    onDecoderChange: (PlayerDecoderMode) -> Unit,
    onResizeChange: (PlayerResizeMode) -> Unit,
    onPlayVideo: (Uri, List<Uri>, Int, String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var videos by remember { mutableStateOf<List<DeviceVideoEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettingsSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedFolderId != null || searchOpen) {
        if (searchOpen) {
            searchOpen = false
            searchQuery = ""
        } else {
            onSelectedFolderChange(null)
        }
    }

    LaunchedEffect(hasPermission, refreshTick) {
        if (!hasPermission) {
            videos = emptyList()
            return@LaunchedEffect
        }
        isLoading = true
        videos = loadDeviceVideos(context)
        isLoading = false
    }

    val filteredVideos = remember(videos, searchQuery, sortOption) {
        val q = searchQuery.trim().lowercase(Locale.US)
        val base = if (q.isEmpty()) videos else videos.filter {
            it.title.lowercase(Locale.US).contains(q) || it.folderName.lowercase(Locale.US).contains(q)
        }
        sortVideos(base, sortOption)
    }

    val folders = remember(filteredVideos, sortOption) {
        filteredVideos
            .groupBy { it.folderId }
            .map { (fid, list) ->
                DeviceVideoFolder(
                    folderId = fid,
                    name = list.firstOrNull()?.folderName ?: "Videos",
                    videos = list,
                    totalSizeBytes = list.sumOf { it.sizeBytes }
                )
            }
            .let { fList ->
                when (sortOption) {
                    VideoSortOption.NAME -> fList.sortedBy { it.name.lowercase(Locale.US) }
                    VideoSortOption.SIZE -> fList.sortedByDescending { it.totalSizeBytes }
                    VideoSortOption.DURATION -> fList.sortedByDescending { f -> f.videos.sumOf { it.durationMs } }
                    VideoSortOption.NEWEST -> fList.sortedByDescending { f -> f.videos.maxOfOrNull { it.dateModifiedSec } ?: 0L }
                }
            }
    }

    val activeFolder = remember(folders, selectedFolderId) {
        selectedFolderId?.let { id -> folders.firstOrNull { it.folderId == id } }
    }

    val lastPlayedRecord = historyState.lastPlayedRecord
    val lastPlayedUri = lastPlayedRecord?.uriString

    fun playLastPlayed() {
        val rec = lastPlayedRecord ?: return
        val matchedVideo = videos.firstOrNull { it.uri.toString() == rec.uriString }
        if (matchedVideo != null) {
            val sameFolder = videos.filter { it.folderId == matchedVideo.folderId }
            val queue = sortVideos(sameFolder, sortOption)
            val idx = queue.indexOfFirst { it.id == matchedVideo.id }.coerceAtLeast(0)
            onPlayVideo(
                matchedVideo.uri,
                queue.map { it.uri },
                idx,
                matchedVideo.title,
                matchedVideo.folderName
            )
        } else {
            onPlayVideo(rec.uri, listOf(rec.uri), 0, rec.title, rec.folderName)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0E14))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (activeFolder != null) onSelectedFolderChange(null) else onBack()
                    },
                    modifier = Modifier.testTag("mx_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeFolder?.name ?: "Vreniq Video Player",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasPermission) {
                        Text(
                            text = if (activeFolder != null) {
                                "${activeFolder.videos.size} video${if (activeFolder.videos.size == 1) "" else "s"} • ${formatFileSize(activeFolder.totalSizeBytes)}"
                            } else {
                                "${folders.size} folders • ${filteredVideos.size} videos"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
                if (hasPermission) {
                    IconButton(onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search videos",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(Icons.Rounded.Refresh, "Refresh videos", tint = Color.White)
                    }
                }
                IconButton(
                    onClick = { showSettingsSheet = true },
                    modifier = Modifier.testTag("mx_browser_settings_btn")
                ) {
                    Icon(Icons.Rounded.Settings, "Player settings", tint = Color.White)
                }
            }

            AnimatedVisibility(visible = hasPermission && searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search folders or videos…", color = Color.White.copy(alpha = 0.5f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF00C2FF),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            if (!hasPermission) {
                // Permission Prompt State
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF00C2FF).copy(alpha = 0.16f),
                            border = BorderStroke(1.5.dp, Color(0xFF00C2FF)),
                            modifier = Modifier.size(84.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Folder, null, tint = Color(0xFF00C2FF), modifier = Modifier.size(40.dp))
                            }
                        }
                        Text(
                            "Show All Phone Videos",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Allow video access to automatically load all videos from your device organized by folder — with resume playback & last-played tracking.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onRequestPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C2FF), contentColor = Color.Black),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(50.dp)
                                .testTag("mx_allow_video_perm_btn")
                        ) {
                            Text("Allow Video Access", fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = onOpenGalleryPicker,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("mx_pick_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.VideoLibrary, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Gallery", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = onOpenFilesPicker,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("mx_pick_file_btn")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Files / MKV", color = Color.White)
                            }
                        }
                    }
                }
            } else {
                // View & Sort Toggle Chips (Folders | All Videos)
                if (activeFolder == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VideoBrowserView.entries.forEach { v ->
                            FilterChip(
                                selected = browserView == v,
                                onClick = { onBrowserViewChange(v) },
                                label = { Text(v.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (v == VideoBrowserView.FOLDERS) Icons.Rounded.Folder else Icons.Rounded.ViewList,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF00C2FF),
                                    selectedLabelColor = Color.Black,
                                    selectedLeadingIconColor = Color.Black,
                                    labelColor = Color.White.copy(alpha = 0.85f),
                                    iconColor = Color.White.copy(alpha = 0.7f)
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { showSettingsSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, null, tint = Color(0xFF00C2FF), modifier = Modifier.size(15.dp))
                                Text(sortOption.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }

                // MX Player-style "Last Played / Continue Watching" Quick Card on root
                if (activeFolder == null && searchQuery.isBlank() && lastPlayedRecord != null) {
                    LastPlayedQuickCard(
                        record = lastPlayedRecord,
                        onClick = ::playLastPlayed,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                if (isLoading) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = Color(0xFF00C2FF))
                            Text("Scanning device videos…", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else if (activeFolder != null) {
                    val queueUris = remember(activeFolder) { activeFolder.videos.map { it.uri } }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeFolder.videos, key = { it.id }) { video ->
                            val idx = activeFolder.videos.indexOfFirst { it.id == video.id }.coerceAtLeast(0)
                            val rec = historyState.recordFor(video.uri)
                            VideoListRow(
                                video = video,
                                watchRecord = rec,
                                isLastPlayed = video.uri.toString() == lastPlayedUri
                            ) {
                                onPlayVideo(video.uri, queueUris, idx, video.title, video.folderName)
                            }
                        }
                    }
                } else if (filteredVideos.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.VideoLibrary, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(52.dp))
                            Text(
                                if (searchQuery.isNotBlank()) "No matching videos found" else "No videos found on device",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            OutlinedButton(onClick = onOpenFilesPicker, border = BorderStroke(1.dp, Color(0xFF00C2FF))) {
                                Icon(Icons.Rounded.FolderOpen, null, tint = Color(0xFF00C2FF), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Browse Files / MKV", color = Color.White)
                            }
                        }
                    }
                } else if (browserView == VideoBrowserView.FOLDERS) {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(folders, key = { it.folderId }) { folder ->
                            val hasLastPlayed = lastPlayedUri != null && folder.videos.any { it.uri.toString() == lastPlayedUri }
                            val inProgressCount = folder.videos.count { historyState.resumableRecordFor(it.uri) != null }
                            FolderRow(
                                folder = folder,
                                hasLastPlayed = hasLastPlayed,
                                inProgressCount = inProgressCount
                            ) {
                                onSelectedFolderChange(folder.folderId)
                            }
                        }
                    }
                } else {
                    val allUris = remember(filteredVideos) { filteredVideos.map { it.uri } }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredVideos, key = { it.id }) { video ->
                            val idx = filteredVideos.indexOfFirst { it.id == video.id }.coerceAtLeast(0)
                            val rec = historyState.recordFor(video.uri)
                            VideoListRow(
                                video = video,
                                watchRecord = rec,
                                isLastPlayed = video.uri.toString() == lastPlayedUri,
                                showFolderTag = true
                            ) {
                                onPlayVideo(video.uri, allUris, idx, video.title, video.folderName)
                            }
                        }
                    }
                }
            }
        }

        // MX Player-style Floating Resume / Last Played Button
        if (lastPlayedRecord != null) {
            ExtendedFloatingActionButton(
                onClick = ::playLastPlayed,
                containerColor = Color(0xFF00C2FF),
                contentColor = Color.Black,
                shape = RoundedCornerShape(18.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume last played video",
                        modifier = Modifier.size(24.dp)
                    )
                },
                text = {
                    Text(
                        text = if (lastPlayedRecord.isResumable) "Resume" else "Last Played",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 20.dp)
                    .testTag("mx_resume_last_fab")
            )
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Video Player Settings", style = MaterialTheme.typography.headlineSmall)

                Text("Resume Playback", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoResumeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = historyState.resumeMode == mode,
                            onClick = { onResumeModeChange(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("mx_resume_mode_${mode.name.lowercase()}")
                        )
                    }
                }
                Text(
                    historyState.resumeMode.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("View Mode", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoBrowserView.entries.forEach { v ->
                        FilterChip(
                            selected = browserView == v,
                            onClick = { onBrowserViewChange(v); onSelectedFolderChange(null) },
                            label = { Text(v.label) }
                        )
                    }
                }

                Text("Sort Order", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoSortOption.entries.forEach { opt ->
                        FilterChip(
                            selected = sortOption == opt,
                            onClick = { onSortOptionChange(opt) },
                            label = { Text(opt.label) }
                        )
                    }
                }

                Text("Default Decoder", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerDecoderMode.entries.forEach { dec ->
                        FilterChip(
                            selected = decoderMode == dec,
                            onClick = { onDecoderChange(dec) },
                            label = { Text(dec.badge) }
                        )
                    }
                }

                Text("Default Screen Fit", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PlayerResizeMode.FIT, PlayerResizeMode.STRETCH, PlayerResizeMode.CROP).forEach { r ->
                        FilterChip(
                            selected = resizeMode == r,
                            onClick = { onResizeChange(r) },
                            label = { Text(r.label) }
                        )
                    }
                }

                Text("Manual Open", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { showSettingsSheet = false; onOpenGalleryPicker() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.VideoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery")
                    }
                    OutlinedButton(onClick = { showSettingsSheet = false; onOpenFilesPicker() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Files / MKV")
                    }
                }

                if (historyState.records.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            onClearHistory()
                            showSettingsSheet = false
                        },
                        modifier = Modifier.fillMaxWidth().testTag("mx_clear_history_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear Watch History (${historyState.records.size})")
                    }
                }
            }
        }
    }
}

@Composable
private fun LastPlayedQuickCard(
    record: VideoWatchRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF10212D),
        border = BorderStroke(1.dp, Color(0xFF00C2FF).copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("mx_last_played_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF00C2FF),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play last video",
                            tint = Color.Black,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.History, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(14.dp))
                        Text(
                            text = if (record.isResumable) "CONTINUE WATCHING" else "LAST PLAYED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF)
                        )
                    }
                    Text(
                        text = record.title.ifBlank { "Video" },
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = when {
                        record.completed -> "Watched • Tap to play again"
                        record.isResumable && record.durationMs > 0L ->
                            "${formatTimecode(record.positionMs)} / ${formatTimecode(record.durationMs)} • ${formatTimecode(record.remainingMs)} left"
                        record.isResumable -> "Left off at ${formatTimecode(record.positionMs)}"
                        else -> "Tap to play"
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (record.progressFraction > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(record.progressFraction.coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .background(if (record.completed) Color(0xFF4ADE80) else Color(0xFF00C2FF))
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderRow(
    folder: DeviceVideoFolder,
    hasLastPlayed: Boolean,
    inProgressCount: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (hasLastPlayed) Color(0xFF13222E) else Color(0xFF141922),
        border = BorderStroke(
            if (hasLastPlayed) 1.2.dp else 1.dp,
            if (hasLastPlayed) Color(0xFF00C2FF).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.06f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF00C2FF).copy(alpha = if (hasLastPlayed) 0.24f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = Color(0xFF00C2FF),
                    modifier = Modifier.size(32.dp)
                )
                if (hasLastPlayed) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF00C2FF),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (hasLastPlayed) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF00C2FF)
                        ) {
                            Text(
                                text = "LAST",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                val suffix = if (inProgressCount > 0) " • $inProgressCount watching" else ""
                Text(
                    text = "${folder.videos.size} video${if (folder.videos.size == 1) "" else "s"} • ${formatFileSize(folder.totalSizeBytes)}$suffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.62f)
                )
            }
        }
    }
}

@Composable
private fun VideoListRow(
    video: DeviceVideoEntry,
    watchRecord: VideoWatchRecord?,
    isLastPlayed: Boolean,
    showFolderTag: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isLastPlayed) Color(0xFF13222E) else Color(0xFF141922),
        border = BorderStroke(
            if (isLastPlayed) 1.2.dp else 1.dp,
            if (isLastPlayed) Color(0xFF00C2FF).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.06f)
        ),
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
            VideoThumbnailBox(
                video = video,
                watchRecord = watchRecord,
                isLastPlayed = isLastPlayed,
                modifier = Modifier
                    .width(108.dp)
                    .height(64.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isLastPlayed) Color(0xFF9AEFFF) else Color.White,
                    fontWeight = if (isLastPlayed) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatFileSize(video.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    if (video.width > 0 && video.height > 0) {
                        val res = when {
                            maxOf(video.width, video.height) >= 3800 -> "4K"
                            maxOf(video.width, video.height) >= 1900 -> "1080p"
                            maxOf(video.width, video.height) >= 1200 -> "720p"
                            else -> "${video.height}p"
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF00C2FF).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = res,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF00C2FF),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (isLastPlayed) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF00C2FF)
                        ) {
                            Text(
                                text = "LAST",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (showFolderTag) {
                        Text(
                            text = "• ${video.folderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (watchRecord != null) {
                    val statusLabel = when {
                        watchRecord.completed -> "Watched"
                        watchRecord.isResumable -> "Paused at ${formatTimecode(watchRecord.positionMs)}"
                        else -> null
                    }
                    if (statusLabel != null) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (watchRecord.completed) Color(0xFF4ADE80) else Color(0xFF00E5FF)
                        )
                    }
                }
            }
        }
    }
}
