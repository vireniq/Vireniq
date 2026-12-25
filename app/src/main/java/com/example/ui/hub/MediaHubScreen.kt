package com.example.ui.hub

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.HubMediaHelper
import com.example.data.HubMediaItem
import com.example.data.HubMediaKind
import com.example.data.HubMediaSource
import com.example.ui.components.formatTimecode
import com.example.ui.theme.MonoTimecodeStyle
import kotlinx.coroutines.launch

private enum class HubTab(val label: String) {
    GALLERY("Gallery"),
    VIDEOS("Videos")
}

private enum class HubFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    PHOTOS("Photos"),
    EXPORTS("Exports"),
    DRAFTS("Drafts")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaHubScreen(
    items: List<HubMediaItem>,
    onAddPinnedItems: (List<HubMediaItem>) -> Unit,
    onRemoveItem: (HubMediaItem) -> Unit,
    onPlayVideo: (Uri, List<Uri>, Int) -> Unit,
    onEditVideo: (HubMediaItem) -> Unit,
    onEditPhoto: (HubMediaItem) -> Unit,
    onConvertVideo: (Uri) -> Unit,
    onPhotoConverted: (Uri, String, String) -> Unit,
    onOpenEmptyPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mxCyan = Color(0xFF00C2FF)

    var activeTab by remember { mutableStateOf(HubTab.GALLERY) }
    var activeFilter by remember { mutableStateOf(HubFilter.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    var lightboxIndex by remember { mutableIntStateOf(-1) }
    var pendingDeleteDraft by remember { mutableStateOf<HubMediaItem?>(null) }

    val multiMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val resolved = uris.map { uri -> HubMediaHelper.resolvePickedItem(context, uri) }
                onAddPinnedItems(resolved)
                Toast.makeText(
                    context,
                    "Added ${resolved.size} ${if (resolved.size == 1) "item" else "items"} to Media Hub",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val videoDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val resolved = uris.map { uri ->
                    HubMediaHelper.resolvePickedItem(context, uri, forceKind = HubMediaKind.VIDEO)
                }
                onAddPinnedItems(resolved)
                Toast.makeText(
                    context,
                    "Added ${resolved.size} ${if (resolved.size == 1) "video" else "videos"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val filteredItems = remember(items, activeFilter) {
        when (activeFilter) {
            HubFilter.ALL -> items
            HubFilter.VIDEOS -> items.filter { it.kind == HubMediaKind.VIDEO }
            HubFilter.PHOTOS -> items.filter { it.kind == HubMediaKind.PHOTO }
            HubFilter.EXPORTS -> items.filter { it.source == HubMediaSource.EXPORT }
            HubFilter.DRAFTS -> items.filter { it.source == HubMediaSource.DRAFT }
        }
    }

    val videoItems = remember(items) { items.filter { it.kind == HubMediaKind.VIDEO } }
    val photoItems = remember(filteredItems) { filteredItems.filter { it.kind == HubMediaKind.PHOTO } }

    fun handleRemove(item: HubMediaItem) {
        if (item.source == HubMediaSource.DRAFT) {
            pendingDeleteDraft = item
        } else {
            onRemoveItem(item)
        }
    }

    fun launchVideoPlayback(target: HubMediaItem, list: List<HubMediaItem>) {
        val uris = list.filter { it.kind == HubMediaKind.VIDEO }.map { it.uri }
        val idx = uris.indexOfFirst { it.toString() == target.uriString }.coerceAtLeast(0)
        onPlayVideo(target.uri, uris, idx)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = mxCyan,
                    contentColor = Color.Black,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Add Media", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("hub_add_media_fab")
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Segmented Gallery | Videos Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HubTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val count = if (tab == HubTab.VIDEOS) videoItems.size else items.size
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (selected) mxCyan else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { activeTab = tab }
                                .testTag("hub_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (tab == HubTab.GALLERY) Icons.Rounded.PhotoLibrary else Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    tint = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${tab.label} ($count)",
                                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Quick open player pill + Filter Chips
                Crossfade(targetState = activeTab, label = "hubTabFade") { tab ->
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (tab == HubTab.GALLERY) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(HubFilter.entries) { filter ->
                                    val sel = activeFilter == filter
                                    FilterChip(
                                        selected = sel,
                                        onClick = { activeFilter = filter },
                                        label = { Text(filter.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.testTag("hub_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }

                            if (filteredItems.isEmpty()) {
                                HubEmptyState(
                                    title = when (activeFilter) {
                                        HubFilter.ALL -> "Your Media Hub is empty"
                                        HubFilter.VIDEOS -> "No videos yet"
                                        HubFilter.PHOTOS -> "No photos yet"
                                        HubFilter.EXPORTS -> "No Vreniq exports yet"
                                        HubFilter.DRAFTS -> "No saved drafts yet"
                                    },
                                    subtitle = "Pick photos & videos from your device (zero storage permission needed) or open an MKV/MP4 file.",
                                    onAddGallery = {
                                        multiMediaPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    onAddFiles = { videoDocPicker.launch(arrayOf("video/*")) },
                                    onOpenPlayer = onOpenEmptyPlayer
                                )
                            } else {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    val cols = when {
                                        maxWidth >= 900.dp -> 5
                                        maxWidth >= 600.dp -> 4
                                        else -> 3
                                    }
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(cols),
                                        contentPadding = PaddingValues(
                                            start = 12.dp,
                                            end = 12.dp,
                                            top = 8.dp,
                                            bottom = 96.dp
                                        ),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(filteredItems, key = { it.id }) { item ->
                                            GalleryGridTile(
                                                item = item,
                                                mxCyan = mxCyan,
                                                onClick = {
                                                    if (item.kind == HubMediaKind.VIDEO) {
                                                        launchVideoPlayback(item, filteredItems)
                                                    } else {
                                                        val pIdx = photoItems.indexOfFirst { it.id == item.id }
                                                        if (pIdx >= 0) lightboxIndex = pIdx
                                                    }
                                                },
                                                onRemove = { handleRemove(item) }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // MX-style Videos List
                            if (videoItems.isEmpty()) {
                                HubEmptyState(
                                    title = "No videos in your library",
                                    subtitle = "Add MP4, MKV, or MOV videos to watch them with brightness/volume side-drag controls, subtitles, and Stretch mode.",
                                    onAddGallery = {
                                        multiMediaPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    onAddFiles = { videoDocPicker.launch(arrayOf("video/*")) },
                                    onOpenPlayer = onOpenEmptyPlayer
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 8.dp,
                                        bottom = 96.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(videoItems, key = { it.id }) { video ->
                                        VideoListCard(
                                            item = video,
                                            mxCyan = mxCyan,
                                            onPlay = { launchVideoPlayback(video, videoItems) },
                                            onEdit = { onEditVideo(video) },
                                            onConvert = { onConvertVideo(video.uri) },
                                            onShare = {
                                                runCatching {
                                                    val send = Intent(Intent.ACTION_SEND).apply {
                                                        type = "video/*"
                                                        putExtra(Intent.EXTRA_STREAM, video.uri)
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    context.startActivity(Intent.createChooser(send, "Share Video"))
                                                }.onFailure {
                                                    Toast.makeText(context, "Unable to share this video.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            onRemove = { handleRemove(video) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Photo Lightbox Overlay
        if (lightboxIndex >= 0 && photoItems.isNotEmpty()) {
            PhotoLightboxOverlay(
                photos = photoItems,
                currentIndex = lightboxIndex.coerceIn(0, photoItems.lastIndex),
                onIndexChange = { lightboxIndex = it },
                onDismiss = { lightboxIndex = -1 },
                onEditPhoto = { photo ->
                    lightboxIndex = -1
                    onEditPhoto(photo)
                },
                onRemoveItem = { photo ->
                    handleRemove(photo)
                    if (photo.source != HubMediaSource.DRAFT && photoItems.size <= 1) {
                        lightboxIndex = -1
                    } else if (lightboxIndex >= photoItems.lastIndex) {
                        lightboxIndex = (photoItems.size - 2).coerceAtLeast(-1)
                    }
                },
                onPhotoConverted = onPhotoConverted
            )
        }
    }

    // Add Media Source Sheet
    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Add to Media Hub", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Select photos or videos privately with zero broad storage permissions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        showAddSheet = false
                        multiMediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("hub_pick_gallery_btn")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick Photos & Videos")
                }
                OutlinedButton(
                    onClick = {
                        showAddSheet = false
                        videoDocPicker.launch(arrayOf("video/*"))
                    },
                    modifier = Modifier.fillMaxWidth().testTag("hub_pick_mkv_btn")
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Browse Files / MKV Videos")
                }
                OutlinedButton(
                    onClick = {
                        showAddSheet = false
                        onOpenEmptyPlayer()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("hub_open_player_direct_btn")
                ) {
                    Icon(Icons.Rounded.PlayCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Vreniq Player")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Draft Deletion Confirmation Dialog
    pendingDeleteDraft?.let { draft ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDraft = null },
            title = { Text("Delete Draft?") },
            text = { Text("This removes \"${draft.title}\" from your saved drafts.") },
            confirmButton = {
                Button(
                    onClick = {
                        val toDel = draft
                        pendingDeleteDraft = null
                        if (lightboxIndex >= 0 && photoItems.size <= 1) lightboxIndex = -1
                        onRemoveItem(toDel)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDraft = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VideoThumbImage(
    uri: Uri,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bmp by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(uri) { mutableStateOf(false) }

    LaunchedEffect(uri) {
        failed = false
        val loaded = HubMediaHelper.loadVideoThumbnail(context, uri)
        if (loaded != null) {
            bmp = loaded
        } else {
            failed = true
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        val currentBmp = bmp
        when {
            currentBmp != null -> Image(
                bitmap = currentBmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            failed -> Icon(
                Icons.Rounded.Movie,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(30.dp)
            )
            else -> Icon(
                Icons.Rounded.VideoLibrary,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun GalleryGridTile(
    item: HubMediaItem,
    mxCyan: Color,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .testTag("hub_tile_${item.id}")
    ) {
        if (item.kind == HubMediaKind.VIDEO) {
            VideoThumbImage(
                uri = item.uri,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize()
            )
            // Center play chip
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                border = BorderStroke(1.dp, mxCyan.copy(alpha = 0.85f)),
                modifier = Modifier.align(Alignment.Center).size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = mxCyan, modifier = Modifier.size(22.dp))
                }
            }
        } else {
            SubcomposeAsyncImage(
                model = item.uri,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                error = {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(onClick = onRemove)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.BrokenImage,
                            contentDescription = "Unavailable media",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            "Tap to remove",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top-left source badge for Export / Draft
        if (item.source != HubMediaSource.DEVICE_PICKED) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (item.source == HubMediaSource.DRAFT) {
                    Color(0xFFFF8A00).copy(alpha = 0.88f)
                } else {
                    Color.Black.copy(alpha = 0.72f)
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = item.source.label.uppercase(),
                    color = if (item.source == HubMediaSource.DRAFT) Color.Black else mxCyan,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }

        // Bottom duration / format scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.kind == HubMediaKind.VIDEO && item.durationMs > 0L) {
                    Text(
                        formatTimecode(item.durationMs),
                        color = Color.White,
                        style = MonoTimecodeStyle
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (item.formatLabel.isNotBlank()) {
                    Text(
                        item.formatLabel,
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoListCard(
    item: HubMediaItem,
    mxCyan: Color,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onConvert: () -> Unit,
    onShare: () -> Unit,
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .testTag("hub_video_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(116.dp)
                    .height(70.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                VideoThumbImage(
                    uri = item.uri,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayCircle, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(28.dp))
                }
                if (item.durationMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                    ) {
                        Text(
                            formatTimecode(item.durationMs),
                            color = Color.White,
                            style = MonoTimecodeStyle,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = mxCyan.copy(alpha = 0.16f)
                    ) {
                        Text(
                            item.formatLabel.ifBlank { "VIDEO" },
                            color = mxCyan,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        item.source.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Video options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Play in Vreniq Player") },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                        onClick = { menuExpanded = false; onPlay() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (item.source == HubMediaSource.DRAFT) "Open Draft" else "Edit in Video Studio") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menuExpanded = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Convert Format") },
                        leadingIcon = { Icon(Icons.Rounded.SwapHoriz, null) },
                        onClick = { menuExpanded = false; onConvert() }
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Rounded.Share, null) },
                        onClick = { menuExpanded = false; onShare() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (item.source == HubMediaSource.DRAFT) "Delete Draft" else "Remove from Hub") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onRemove() }
                    )
                }
            }
        }
    }
}

@Composable
private fun HubEmptyState(
    title: String,
    subtitle: String,
    onAddGallery: () -> Unit,
    onAddFiles: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF00C2FF).copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color(0xFF00C2FF).copy(alpha = 0.4f)),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PhotoLibrary, null, tint = Color(0xFF00C2FF), modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onAddGallery,
                modifier = Modifier.testTag("hub_empty_pick_btn")
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Media")
            }
            OutlinedButton(
                onClick = onAddFiles,
                modifier = Modifier.testTag("hub_empty_files_btn")
            ) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("MKV / File")
            }
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onOpenPlayer) {
            Icon(Icons.Rounded.PlayCircle, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Launch Video Player")
        }
    }
}
