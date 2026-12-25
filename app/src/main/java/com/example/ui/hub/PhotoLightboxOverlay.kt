package com.example.ui.hub

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.HubMediaHelper
import com.example.data.HubMediaItem
import com.example.data.HubMediaSource
import kotlinx.coroutines.launch

@Composable
fun PhotoLightboxOverlay(
    photos: List<HubMediaItem>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onEditPhoto: (HubMediaItem) -> Unit,
    onRemoveItem: (HubMediaItem) -> Unit,
    onPhotoConverted: (Uri, String, String) -> Unit
) {
    if (photos.isEmpty()) {
        onDismiss()
        return
    }
    val safeIndex = currentIndex.coerceIn(0, photos.lastIndex)
    val item = photos[safeIndex]
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var chromeVisible by remember { mutableStateOf(true) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }

    var showConvertDialog by remember { mutableStateOf(false) }
    var isConverting by remember { mutableStateOf(false) }

    // Reset zoom/rotation when switching photos
    LaunchedEffect(item.id) {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
        rotationDeg = 0f
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Main zoomable/rotatable image canvas
        SubcomposeAsyncImage(
            model = item.uri,
            contentDescription = item.title,
            contentScale = ContentScale.Fit,
            loading = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF00C2FF))
                }
            },
            error = {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.BrokenImage, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Unable to load this photo", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("It may have been moved or removed from your device.", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                    rotationZ = rotationDeg
                }
                .pointerInput(item.id) {
                    detectTapGestures(
                        onTap = { chromeVisible = !chromeVisible },
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                                rotationDeg = 0f
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                }
                .pointerInput(item.id) {
                    detectTransformGestures { _, pan, zoom, rotate ->
                        val nextScale = (scale * zoom).coerceIn(1f, 5f)
                        scale = nextScale
                        if (nextScale > 1.02f) {
                            offsetX += pan.x
                            offsetY += pan.y
                            rotationDeg = (rotationDeg + rotate) % 360f
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                            rotationDeg = 0f
                        }
                    }
                }
        )

        // Left / Right Quick Nav Arrows when multiple photos exist
        AnimatedVisibility(
            visible = chromeVisible && photos.size > 1,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
        ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                IconButton(
                    onClick = { if (safeIndex > 0) onIndexChange(safeIndex - 1) },
                    enabled = safeIndex > 0,
                    modifier = Modifier.testTag("lightbox_prev_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.NavigateBefore,
                        contentDescription = "Previous photo",
                        tint = if (safeIndex > 0) Color.White else Color.White.copy(alpha = 0.3f)
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = chromeVisible && photos.size > 1,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
        ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                IconButton(
                    onClick = { if (safeIndex < photos.lastIndex) onIndexChange(safeIndex + 1) },
                    enabled = safeIndex < photos.lastIndex,
                    modifier = Modifier.testTag("lightbox_next_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.NavigateNext,
                        contentDescription = "Next photo",
                        tint = if (safeIndex < photos.lastIndex) Color.White else Color.White.copy(alpha = 0.3f)
                    )
                }
            }
        }

        // Top Bar
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("lightbox_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to Gallery", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${safeIndex + 1} / ${photos.size} • ${item.source.label}" +
                            if (item.formatLabel.isNotBlank()) " • ${item.formatLabel}" else "",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (scale > 1.05f || kotlin.math.abs(rotationDeg) > 1f) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xFF00C2FF).copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color(0xFF00C2FF)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                                rotationDeg = 0f
                            }
                            .testTag("lightbox_reset_zoom_btn")
                    ) {
                        Text(
                            "${"%.1f".format(scale)}× Reset",
                            color = Color(0xFF80F0FF),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Bottom Action Bar
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))))
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LightboxAction(
                    icon = Icons.Rounded.Edit,
                    label = if (item.source == HubMediaSource.DRAFT) "Open Draft" else "Edit",
                    tint = Color(0xFF00C2FF),
                    testTag = "lightbox_edit_btn",
                    onClick = { onEditPhoto(item) }
                )
                LightboxAction(
                    icon = Icons.Rounded.Transform,
                    label = "Convert",
                    tint = Color.White,
                    testTag = "lightbox_convert_btn",
                    onClick = { showConvertDialog = true }
                )
                LightboxAction(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    tint = Color.White,
                    testTag = "lightbox_share_btn",
                    onClick = {
                        runCatching {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "image/*"
                                putExtra(Intent.EXTRA_STREAM, item.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, "Share Photo"))
                        }.onFailure {
                            Toast.makeText(context, "Unable to share this photo.", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                LightboxAction(
                    icon = Icons.Rounded.DeleteOutline,
                    label = if (item.source == HubMediaSource.DRAFT) "Delete" else "Remove",
                    tint = Color(0xFFFF8A80),
                    testTag = "lightbox_remove_btn",
                    onClick = { onRemoveItem(item) }
                )
            }
        }
    }

    if (showConvertDialog) {
        AlertDialog(
            onDismissRequest = { if (!isConverting) showConvertDialog = false },
            title = { Text("Convert Photo Format") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Save a converted copy of this photo to Pictures/Vreniq.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isConverting) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Converting...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        val targets = listOf(
                            Triple("JPG (Small & Universal)", "jpg", "image/jpeg" to Bitmap.CompressFormat.JPEG),
                            Triple("PNG (Lossless Quality)", "png", "image/png" to Bitmap.CompressFormat.PNG),
                            Triple(
                                "WEBP (Modern Compact)",
                                "webp",
                                "image/webp" to if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    Bitmap.CompressFormat.WEBP_LOSSY
                                } else {
                                    @Suppress("DEPRECATION")
                                    Bitmap.CompressFormat.WEBP
                                }
                            )
                        )
                        targets.forEach { (label, ext, meta) ->
                            OutlinedButton(
                                onClick = {
                                    isConverting = true
                                    scope.launch {
                                        val saved = HubMediaHelper.convertAndSavePhoto(
                                            context = context,
                                            sourceUri = item.uri,
                                            title = item.title,
                                            format = meta.second,
                                            extension = ext,
                                            mimeType = meta.first
                                        )
                                        isConverting = false
                                        showConvertDialog = false
                                        if (saved != null) {
                                            onPhotoConverted(saved, "${item.title.substringBeforeLast('.')}.${ext}", meta.first)
                                            Toast.makeText(context, "Saved as ${ext.uppercase()} in Pictures/Vreniq", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Could not convert this photo.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showConvertDialog = false },
                    enabled = !isConverting
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun LightboxAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = tint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}
