package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.DoodleStroke
import com.example.data.PipBlendMode
import com.example.data.PipMaskShape
import com.example.data.PipOverlayItem
import com.example.data.SpeedCurvePreset
import com.example.data.VideoFxPreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun safeColor(hex: String, fallback: Color = Color.White): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}

/**
 * Returns the exact Compose Shape matching PipMaskShape so users can mask any PIP video/photo
 * into Circle, Oval, Rounded Card, Heart, Diamond, Star, or Split H/V shapes.
 */
fun pipMaskShapeFor(mask: PipMaskShape): Shape = when (mask) {
    PipMaskShape.NONE -> RectangleShape
    PipMaskShape.CIRCLE -> CircleShape
    PipMaskShape.ROUNDED -> RoundedCornerShape(22.dp)
    PipMaskShape.OVAL -> GenericShape { size, _ ->
        addOval(Rect(size.width * 0.06f, 0f, size.width * 0.94f, size.height))
    }
    PipMaskShape.HEART -> GenericShape { size, _ ->
        val w = size.width; val h = size.height
        moveTo(w * 0.5f, h * 0.92f)
        cubicTo(w * 0.12f, h * 0.65f, 0f, h * 0.34f, w * 0.25f, h * 0.16f)
        cubicTo(w * 0.39f, h * 0.06f, w * 0.5f, h * 0.18f, w * 0.5f, h * 0.28f)
        cubicTo(w * 0.5f, h * 0.18f, w * 0.61f, h * 0.06f, w * 0.75f, h * 0.16f)
        cubicTo(w, h * 0.34f, w * 0.88f, h * 0.65f, w * 0.5f, h * 0.92f)
        close()
    }
    PipMaskShape.DIAMOND -> GenericShape { size, _ ->
        val w = size.width; val h = size.height
        moveTo(w * 0.5f, 0f)
        lineTo(w, h * 0.5f)
        lineTo(w * 0.5f, h)
        lineTo(0f, h * 0.5f)
        close()
    }
    PipMaskShape.STAR -> GenericShape { size, _ ->
        val cx = size.width / 2f; val cy = size.height / 2f
        val outerR = minOf(cx, cy)
        val innerR = outerR * 0.48f
        for (i in 0 until 10) {
            val angle = (-PI / 2.0) + i * (PI / 5.0)
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    PipMaskShape.SPLIT_H -> GenericShape { size, _ ->
        addRect(Rect(0f, 0f, size.width, size.height * 0.55f))
    }
    PipMaskShape.SPLIT_V -> GenericShape { size, _ ->
        addRect(Rect(0f, 0f, size.width * 0.55f, size.height))
    }
}

/**
 * Live draggable Picture-in-Picture overlay playing real video or showing a photo,
 * clipped cleanly to its chosen PipMaskShape with border & rotation support.
 */
@Composable
fun PipStageOverlay(
    pip: PipOverlayItem,
    selected: Boolean,
    isPlaying: Boolean,
    stageW: Float,
    stageH: Float,
    onSelect: () -> Unit,
    onUpdate: ((PipOverlayItem) -> PipOverlayItem) -> Unit
) {
    val context = LocalContext.current
    val shape = remember(pip.maskShape) { pipMaskShapeFor(pip.maskShape) }
    val borderCol = safeColor(pip.borderColorHex, Color.White)
    val boxDp = (135f * pip.scale.coerceIn(0.22f, 0.95f) / 0.42f).coerceIn(72f, 240f).dp
    val boxPx = boxDp.value * context.resources.displayMetrics.density

    val exoPlayer = remember(pip.uriString, pip.isVideo) {
        if (pip.isVideo && !pip.uriString.isNullOrBlank()) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(pip.uriString)))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = 0f // avoid double audio clash with main track
                prepare()
            }
        } else null
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer?.release() }
    }
    LaunchedEffect(isPlaying, exoPlayer) {
        exoPlayer?.playWhenReady = isPlaying
    }

    val pipAlpha = when (pip.blendMode) {
        PipBlendMode.SCREEN -> (pip.opacity * 0.82f)
        PipBlendMode.MULTIPLY -> (pip.opacity * 0.88f)
        PipBlendMode.OVERLAY -> (pip.opacity * 0.78f)
        PipBlendMode.NORMAL -> pip.opacity
    }.coerceIn(0.15f, 1f)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (pip.posX * stageW - boxPx / 2f).roundToInt(),
                    (pip.posY * stageH - boxPx / 2f).roundToInt()
                )
            }
            .size(boxDp)
            .graphicsLayer {
                rotationZ = pip.rotationDeg
                alpha = pipAlpha
            }
            .clip(shape)
            .border(
                width = if (selected) 2.5.dp else pip.borderWidthDp.dp,
                color = if (selected) Color.White else borderCol,
                shape = shape
            )
            .background(if (pip.chromaEnabled) Color(0xFF00A84F).copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.5f))
            .pointerInput(pip.id, stageW, stageH) {
                detectTransformGestures { _, pan, zoom, rotate ->
                    onSelect()
                    onUpdate { cur ->
                        cur.copy(
                            posX = (cur.posX + pan.x / stageW).coerceIn(0.08f, 0.92f),
                            posY = (cur.posY + pan.y / stageH).coerceIn(0.08f, 0.92f),
                            scale = (cur.scale * zoom).coerceIn(0.22f, 0.90f),
                            rotationDeg = (cur.rotationDeg + rotate).coerceIn(-180f, 180f)
                        )
                    }
                }
            }
            .clickable { onSelect() }
    ) {
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (!pip.uriString.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(pip.uriString),
                contentDescription = pip.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun PipInspectorPanel(
    pips: List<PipOverlayItem>,
    selectedPipId: String?,
    onSelectPip: (String?) -> Unit,
    onAddPip: (uri: Uri, isVideo: Boolean) -> Unit,
    onUpdatePip: (String, (PipOverlayItem) -> PipOverlayItem) -> Unit,
    onRemovePip: (String) -> Unit,
    onSwitchToMain: ((String) -> Unit)? = null
) {
    val photoPipPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onAddPip(uri, false) }

    val videoPipPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onAddPip(uri, true) }

    val selected = pips.firstOrNull { it.id == selectedPipId } ?: pips.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { videoPipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                modifier = Modifier.weight(1f).testTag("add_pip_video_btn")
            ) {
                Icon(Icons.Rounded.VideoLibrary, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Video PiP")
            }
            OutlinedButton(
                onClick = { photoPipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f).testTag("add_pip_photo_btn")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Photo PiP")
            }
        }

        if (pips.isEmpty()) {
            Text(
                "Add a photo or second video layer on top of your main clip, then mask it into Circle, Heart, Star, Diamond or Split.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(pips, key = { it.id }) { p ->
                    FilterChip(
                        selected = selected?.id == p.id,
                        onClick = { onSelectPip(p.id) },
                        label = { Text(if (p.isVideo) "Video • ${p.maskShape.label}" else "Photo • ${p.maskShape.label}") },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove PiP",
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(18.dp)
                                    .clickable {
                                        onRemovePip(p.id)
                                        if (selectedPipId == p.id) onSelectPip(null)
                                    }
                            )
                        }
                    )
                }
            }
        }

        if (selected != null) {
            if (onSwitchToMain != null) {
                OutlinedButton(
                    onClick = { onSwitchToMain(selected.id) },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().testTag("pip_switch_to_main_btn")
                ) {
                    Text("Switch to Main Track", color = Color.White)
                }
            }
            Text("PiP Mask Shape", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PipMaskShape.entries) { m ->
                    FilterChip(
                        selected = selected.maskShape == m,
                        onClick = { onUpdatePip(selected.id) { it.copy(maskShape = m) } },
                        label = { Text(m.label) },
                        modifier = Modifier.testTag("pip_mask_${m.name.lowercase()}")
                    )
                }
            }

            StudioSliderRow("Mask Feather", selected.maskFeather, 0f..1f, "${(selected.maskFeather * 100).roundToInt()}%", { v ->
                onUpdatePip(selected.id) { it.copy(maskFeather = v) }
            })
            StudioSliderRow("Size", selected.scale, 0.22f..0.90f, "${(selected.scale * 100).roundToInt()}%", { v ->
                onUpdatePip(selected.id) { it.copy(scale = v) }
            })
            StudioSliderRow("Rotate", selected.rotationDeg, -45f..45f, "${selected.rotationDeg.roundToInt()}°", { v ->
                onUpdatePip(selected.id) { it.copy(rotationDeg = v) }
            })
            StudioSliderRow("Opacity", selected.opacity, 0.2f..1f, "${(selected.opacity * 100).roundToInt()}%", { v ->
                onUpdatePip(selected.id) { it.copy(opacity = v) }
            })
            StudioSliderRow("Border", selected.borderWidthDp, 0f..8f, "${selected.borderWidthDp.roundToInt()} dp", { v ->
                onUpdatePip(selected.id) { it.copy(borderWidthDp = v) }
            })

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Border Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf("#FFFFFF", "#000000", "#00F5FF", "#FF5A3D", "#FFD600", "#E1306C").forEach { hex ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(safeColor(hex))
                            .border(1.5.dp, if (selected.borderColorHex == hex) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape)
                            .clickable { onUpdatePip(selected.id) { it.copy(borderColorHex = hex) } }
                    )
                }
            }

            Text("Blend Mode", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PipBlendMode.entries) { bm ->
                    FilterChip(
                        selected = selected.blendMode == bm,
                        onClick = { onUpdatePip(selected.id) { it.copy(blendMode = bm) } },
                        label = { Text(bm.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Chroma Key Cutout Hint", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = selected.chromaEnabled,
                    onCheckedChange = { c -> onUpdatePip(selected.id) { it.copy(chromaEnabled = c) } }
                )
            }
        }
    }
}

/**
 * Live animated Video FX overlay rendered right inside the video preview canvas.
 */
@Composable
fun VideoFxOverlay(fx: VideoFxPreset, intensity: Float, modifier: Modifier = Modifier) {
    if (fx == VideoFxPreset.NONE) return
    val inf = rememberInfiniteTransition(label = "vfx_${fx.name}")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (fx) {
                    VideoFxPreset.GLITCH, VideoFxPreset.FLASH_BEAT -> 450
                    VideoFxPreset.SHAKE, VideoFxPreset.ZOOM_BEAT -> 700
                    else -> 2800
                },
                easing = LinearEasing
            ),
            repeatMode = if (fx == VideoFxPreset.SNOW || fx == VideoFxPreset.CONFETTI) RepeatMode.Restart else RepeatMode.Reverse
        ),
        label = "vfx_t"
    )
    val a = intensity.coerceIn(0.15f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (fx) {
            VideoFxPreset.GLITCH -> {
                drawRect(Color(0xFF00F5FF).copy(alpha = 0.14f * a), Offset(-14f * t, h * 0.2f), Size(w, h * 0.08f))
                drawRect(Color(0xFFFF006E).copy(alpha = 0.16f * a), Offset(14f * t, h * 0.62f), Size(w, h * 0.06f))
            }
            VideoFxPreset.VHS -> {
                var y = 0f
                while (y < h) {
                    drawLine(Color.Black.copy(alpha = 0.18f * a), Offset(0f, y), Offset(w, y), 2f)
                    y += 10f
                }
                drawRect(Color.White.copy(alpha = 0.12f * a), Offset(0f, h * t), Size(w, 6f))
            }
            VideoFxPreset.FILM_GRAIN -> {
                for (i in 0 until 60) {
                    val x = ((i * 73 + (t * 500).toInt()) % 100) / 100f * w
                    val y = ((i * 41 + (t * 300).toInt()) % 100) / 100f * h
                    drawCircle(Color.White.copy(alpha = 0.18f * a), radius = 2.2f, center = Offset(x, y))
                }
            }
            VideoFxPreset.LIGHT_LEAK -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF8F00).copy(alpha = 0.42f * a), Color.Transparent),
                        center = Offset(w * (0.15f + 0.7f * t), h * 0.25f),
                        radius = w * 0.85f
                    )
                )
            }
            VideoFxPreset.FLASH_BEAT -> {
                drawRect(Color.White.copy(alpha = (if (t > 0.78f) 0.42f else 0.04f) * a))
            }
            VideoFxPreset.SNOW -> {
                for (i in 0 until 28) {
                    val x = ((i * 37) % 100) / 100f * w
                    val y = (((i * 23) / 100f + t) % 1f) * h
                    drawCircle(Color.White.copy(alpha = 0.78f * a), radius = (3f + (i % 4)), center = Offset(x, y))
                }
            }
            VideoFxPreset.CONFETTI -> {
                val colors = listOf(Color(0xFFFF5A3D), Color(0xFFFFD600), Color(0xFF00F5FF), Color(0xFFE1306C), Color(0xFF00E676))
                for (i in 0 until 26) {
                    val x = ((i * 29 + 11) % 100) / 100f * w
                    val y = (((i * 19) / 100f + t) % 1f) * h
                    drawRect(colors[i % colors.size].copy(alpha = 0.88f * a), Offset(x, y), Size(9f, 5f))
                }
            }
            VideoFxPreset.RGB_SPLIT -> {
                val shift = (12f + 16f * t) * a
                drawRect(Color(0xFFFF0055).copy(alpha = 0.22f * a), Offset(0f, 0f), Size(shift * 2.2f, h))
                drawRect(Color(0xFF00F0FF).copy(alpha = 0.22f * a), Offset(w - shift * 2.2f, 0f), Size(shift * 2.2f, h))
                drawRect(Color(0xFF00FF66).copy(alpha = 0.08f * a), Offset(0f, h * t), Size(w, 8f))
            }
            VideoFxPreset.TV_NOISE -> {
                for (i in 0 until 95) {
                    val x = ((i * 67 + (t * 800).toInt()) % 100) / 100f * w
                    val y = ((i * 43 + (t * 600).toInt()) % 100) / 100f * h
                    drawRect(Color.White.copy(alpha = 0.28f * a), Offset(x, y), Size(14f, 3f))
                }
            }
            VideoFxPreset.STROBE -> {
                val on = ((t * 8f).toInt() % 2) == 0
                if (on) drawRect(Color.White.copy(alpha = 0.34f * a))
                else drawRect(Color.Black.copy(alpha = 0.28f * a))
            }
            VideoFxPreset.FLICKER -> {
                val fAlpha = (0.08f + kotlin.math.abs(kotlin.math.sin(t * 22f)) * 0.28f) * a
                drawRect(Color.Black.copy(alpha = fAlpha))
            }
            VideoFxPreset.BASS_SHAKE -> {
                val pulse = (1f - kotlin.math.abs(t - 0.5f) * 2f).coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xFFFF3D6E).copy(alpha = 0.32f * pulse * a)),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * 0.7f
                    )
                )
            }
            VideoFxPreset.FADE_WHITE -> {
                drawRect(Color.White.copy(alpha = (0.18f + 0.58f * t) * a))
            }
            VideoFxPreset.FADE_BLACK -> {
                drawRect(Color.Black.copy(alpha = (0.2f + 0.65f * t) * a))
            }
            VideoFxPreset.MOSAIC_BLUR -> {
                val cell = (18f + 16f * a).coerceAtLeast(12f)
                var x = 0f
                while (x < w) {
                    var y = 0f
                    while (y < h) {
                        val tint = if (((x / cell).toInt() + (y / cell).toInt()) % 2 == 0) Color.White else Color.Black
                        drawRect(tint.copy(alpha = 0.14f * a), Offset(x, y), Size(cell - 1f, cell - 1f))
                        y += cell
                    }
                    x += cell
                }
            }
            VideoFxPreset.BW_POP -> {
                drawRect(Color.LightGray.copy(alpha = 0.22f * a))
            }
            VideoFxPreset.PRISM_BLUR -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF00F5FF).copy(alpha = 0.22f * a),
                            Color.Transparent,
                            Color(0xFFFF4081).copy(alpha = 0.22f * a),
                            Color(0xFFFFD600).copy(alpha = 0.14f * a)
                        ),
                        start = Offset(w * t, 0f),
                        end = Offset(w * (1f - t), h)
                    )
                )
            }
            VideoFxPreset.SOUL -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF9C27B0).copy(alpha = 0.25f * t * a), Color.Transparent),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * (0.4f + 0.4f * t)
                    )
                )
            }
            VideoFxPreset.WARP, VideoFxPreset.WHIRL, VideoFxPreset.TILT_X, VideoFxPreset.TILT_Y -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f * a)),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * 0.65f
                    )
                )
            }
            VideoFxPreset.SLOW_ZOOM, VideoFxPreset.JUMP_ZOOM, VideoFxPreset.ZOOM_OUT,
            VideoFxPreset.TREMBLE, VideoFxPreset.THRILL, VideoFxPreset.FLIP_FX,
            VideoFxPreset.SHAKE, VideoFxPreset.ZOOM_BEAT, VideoFxPreset.NONE -> Unit
        }
    }
}

/**
 * Interactive Doodle & Mosaic/Pixelate Privacy Blur drawing layer.
 */
@Composable
fun DoodleMosaicStageOverlay(
    strokes: List<DoodleStroke>,
    drawingEnabled: Boolean,
    isMosaicBrush: Boolean,
    brushColorHex: String,
    brushWidthDp: Float,
    stageW: Float,
    stageH: Float,
    onAddStroke: (DoodleStroke) -> Unit
) {
    val activePts = remember { mutableStateListOf<Pair<Float, Float>>() }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (drawingEnabled) {
                    Modifier.pointerInput(isMosaicBrush, brushColorHex, brushWidthDp, stageW, stageH) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                activePts.clear()
                                activePts += (pos.x / stageW).coerceIn(0f, 1f) to (pos.y / stageH).coerceIn(0f, 1f)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activePts += (change.position.x / stageW).coerceIn(0f, 1f) to (change.position.y / stageH).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                if (activePts.size >= 2) {
                                    onAddStroke(
                                        DoodleStroke(
                                            points = activePts.toList(),
                                            colorHex = brushColorHex,
                                            widthDp = brushWidthDp,
                                            isMosaic = isMosaicBrush
                                        )
                                    )
                                }
                                activePts.clear()
                            },
                            onDragCancel = { activePts.clear() }
                        )
                    }
                } else Modifier
            )
    ) {
        val w = size.width
        val h = size.height

        fun renderStroke(pts: List<Pair<Float, Float>>, hex: String, widthDp: Float, mosaic: Boolean) {
            if (pts.size < 2) return
            if (mosaic) {
                val block = (widthDp * 2.4f).coerceIn(14f, 44f)
                pts.forEach { (nx, ny) ->
                    val cx = nx * w
                    val cy = ny * h
                    drawRect(
                        color = Color(0xFFB8BEC9).copy(alpha = 0.72f),
                        topLeft = Offset(cx - block / 2f, cy - block / 2f),
                        size = Size(block, block)
                    )
                    drawRect(
                        color = Color(0xFF3E4554).copy(alpha = 0.45f),
                        topLeft = Offset(cx, cy),
                        size = Size(block / 2f, block / 2f)
                    )
                }
            } else {
                val path = Path().apply {
                    moveTo(pts.first().first * w, pts.first().second * h)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].first * w, pts[i].second * h)
                    }
                }
                drawPath(
                    path = path,
                    color = safeColor(hex, Color(0xFFFF5A3D)),
                    style = Stroke(width = widthDp * 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        strokes.forEach { st -> renderStroke(st.points, st.colorHex, st.widthDp, st.isMosaic) }
        if (activePts.size >= 2) {
            renderStroke(activePts, brushColorHex, brushWidthDp, isMosaicBrush)
        }
    }
}

/**
 * Evaluates smooth interpolated playback speed along a Velocity Curve preset.
 */
fun evaluateSpeedCurve(curve: SpeedCurvePreset, progress: Float): Float {
    val pts = curve.points
    if (pts.size < 2) return 1f
    val p = progress.coerceIn(0f, 1f) * (pts.size - 1)
    val idx = p.toInt().coerceIn(0, pts.size - 2)
    val frac = p - idx
    return (pts[idx] + (pts[idx + 1] - pts[idx]) * frac).coerceIn(0.25f, 4f)
}

@Composable
fun SpeedCurveGraph(curve: SpeedCurvePreset, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val guide = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        val w = size.width; val h = size.height
        val y1x = h * (1f - (1f / 3.2f))
        drawLine(guide, Offset(0f, y1x), Offset(w, y1x), 1.5f)
        val pts = curve.points
        val path = Path()
        pts.forEachIndexed { idx, spd ->
            val x = (idx.toFloat() / (pts.size - 1).coerceAtLeast(1)) * w
            val y = h * (1f - (spd / 3.2f).coerceIn(0.05f, 0.98f))
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(accent, radius = 5f, center = Offset(x, y))
        }
        drawPath(path, accent, style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
