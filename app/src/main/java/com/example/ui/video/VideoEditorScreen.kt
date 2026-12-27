package com.example.ui.video

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VideoStable
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.VideoFitMode
import com.example.R
import com.example.data.AspectRatioPreset
import com.example.data.CanvasStyle
import com.example.data.ChromaKeyConfig
import com.example.data.StudioProject
import com.example.data.TransitionType
import android.view.LayoutInflater
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.media3.common.PlaybackParameters
import com.example.data.BeautyRetouch
import com.example.data.DoodleStroke
import com.example.data.HslAdjustment
import com.example.data.MaskShape
import com.example.data.canvasGradientPalettes
import com.example.data.PipOverlayItem
import com.example.data.SpeedCurvePreset
import com.example.data.StickerOverlay
import com.example.data.TextOverlay
import com.example.data.VideoFxPreset
import com.example.media.CanvasRenderEngine
import com.example.media.ColorGradingEngine
import com.example.ui.components.AiBadgeChip
import com.example.ui.components.AnimatedStickerStageItem
import com.example.ui.components.AnimatedTextStageItem
import com.example.ui.components.BeautyRetouchPanel
import com.example.ui.components.DoodleMosaicStageOverlay
import com.example.ui.components.DoodleToolPanel
import com.example.ui.components.FilterSwatchStrip
import com.example.ui.components.FreehandCropPanel
import com.example.ui.components.FxPickerPanel
import com.example.ui.components.HslColorMixerPanel
import com.example.ui.components.PipInspectorPanel
import com.example.ui.components.PipStageOverlay
import com.example.ui.components.SpeedCurveGraph
import com.example.ui.components.StickerPickerPanel
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.TextStylePickerPanel
import com.example.ui.components.VideoFxOverlay
import com.example.ui.components.evaluateSpeedCurve
import com.example.ui.components.formatTimecode
import com.example.ui.theme.MonoTimecodeStyle
import com.example.viewmodel.AiUiState
import kotlin.math.roundToInt

private enum class VideoTool(val label: String, val icon: ImageVector) {
    EDIT("Edit", Icons.Rounded.ContentCut),
    CANVAS("Ratio/Stretch", Icons.Rounded.AspectRatio),
    PIP("PiP", Icons.Rounded.PictureInPictureAlt),
    FX("FX", Icons.Rounded.AutoFixHigh),
    FILTERS("Filters", Icons.Rounded.MovieFilter),
    ADJUST("Adjust", Icons.Rounded.Tune),
    HSL("HSL", Icons.Rounded.ColorLens),
    RETOUCH("Retouch", Icons.Rounded.FaceRetouchingNatural),
    CROP("Crop", Icons.Rounded.Crop),
    TRANSFORM("Mask", Icons.Rounded.CropRotate),
    CHROMA("Chroma", Icons.Rounded.FilterBAndW),
    STICKERS("Stickers", Icons.Rounded.EmojiEmotions),
    TEXT("Text", Icons.Rounded.TextFields),
    DOODLE("Draw", Icons.Rounded.Brush),
    KEYFRAME("Keyframe", Icons.Rounded.Timeline),
    SPEED("Speed", Icons.Rounded.Speed),
    BEATS("Beats", Icons.Rounded.MusicNote),
    STABILIZE("Stabilize", Icons.Rounded.VideoStable),
    AI("AI", Icons.Rounded.AutoAwesome)
}

@Composable
fun VideoEditorScreen(
    project: StudioProject,
    playheadMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    aiState: AiUiState,
    extractingAudio: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddClip: (Uri, Int) -> Unit,
    onSplitClip: (String) -> Unit,
    onDuplicateClip: (String) -> Unit,
    onDeleteClip: (String) -> Unit,
    onClipSpeed: (String, Float) -> Unit,
    onClipReverseToggle: (String) -> Unit,
    onClipTransition: (String, TransitionType) -> Unit,
    onFilterSelect: (String) -> Unit,
    onAdjustChange: (com.example.data.ColorAdjustments) -> Unit,
    onChromaChange: (ChromaKeyConfig) -> Unit,
    onAspectRatio: (AspectRatioPreset) -> Unit,
    onCanvasStyle: (CanvasStyle) -> Unit,
    onCanvasColor: (String) -> Unit,
    onCanvasBlur: (Float) -> Unit = {},
    onCanvasGradient: (Int) -> Unit = {},
    onTopFadeMask: (Float) -> Unit = {},
    onBottomFadeMask: (Float) -> Unit = {},
    onFadeMaskColor: (String) -> Unit = {},
    onCanvasPadding: (Float) -> Unit,
    onVideoFitMode: (VideoFitMode) -> Unit = {},
    onVideoZoom: (Float) -> Unit = {},
    onVideoPan: (Float, Float) -> Unit = { _, _ -> },
    onVideoRotation: (Float) -> Unit = {},
    onVideoTransformGesture: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onResetVideoTransform: () -> Unit = {},
    onStabilize: (Int) -> Unit,
    onAddText: (String) -> Unit,
    onAddTextItem: (TextOverlay) -> Unit = { onAddText(it.text) },
    onUpdateText: (String, (TextOverlay) -> TextOverlay) -> Unit = { _, _ -> },
    onRemoveText: (String) -> Unit,
    onAddSticker: (String) -> Unit = {},
    onAddStickerItem: (StickerOverlay) -> Unit = { onAddSticker(it.emoji) },
    onUpdateSticker: (String, (StickerOverlay) -> StickerOverlay) -> Unit = { _, _ -> },
    onRemoveSticker: (String) -> Unit = {},
    onAddKeyframe: () -> Unit = {},
    onRemoveKeyframe: (String) -> Unit = {},
    onRenameProject: (String) -> Unit = {},
    onTrimClip: (String, Long, Long) -> Unit = { _, _, _ -> },
    onFreezeFrame: (String) -> Unit = {},
    onRotate90: () -> Unit = {},
    onFlipH: () -> Unit = {},
    onFlipV: () -> Unit = {},
    onMaskShape: (MaskShape) -> Unit = {},
    onAddPip: (Uri, Boolean) -> Unit = { _, _ -> },
    onUpdatePip: (String, (PipOverlayItem) -> PipOverlayItem) -> Unit = { _, _ -> },
    onRemovePip: (String) -> Unit = {},
    onAddDoodle: (DoodleStroke) -> Unit = {},
    onUndoDoodle: () -> Unit = {},
    onClearDoodles: () -> Unit = {},
    onSpeedCurve: (SpeedCurvePreset) -> Unit = {},
    onVideoFx: (VideoFxPreset) -> Unit = {},
    onVideoFxIntensity: (Float) -> Unit = {},
    onAutoBeats: () -> Unit = {},
    onClearBeats: () -> Unit = {},
    onHslChange: (HslAdjustment) -> Unit = {},
    onRetouchChange: (BeautyRetouch) -> Unit = {},
    onBgReplace: (Uri?) -> Unit = {},
    onCropBounds: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onExtractAudio: (Uri) -> Unit,
    onImportAudioFile: (Uri) -> Unit = {},
    onToggleSmoothSlowMo: (String) -> Unit = {},
    onExportReversedMp4: (String) -> Unit = {},
    onExportSmoothSlowMoMp4: (String) -> Unit = {},
    onToggleProjectDucking: () -> Unit = {},
    onOpenSubtitles: () -> Unit = {},
    onCopyGrade: () -> Unit = {},
    onPasteGrade: () -> Unit = {},
    hasCopiedGrade: Boolean = false,
    onOpenMusicTab: () -> Unit,
    onRunAiEnhance: () -> Unit,
    onGenerateAiCaption: (String) -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTool by remember { mutableStateOf(VideoTool.EDIT) }
    var selectedClipId by remember(project.clips.size) {
        mutableStateOf(project.clips.firstOrNull()?.id)
    }
    var transitionTargetId by remember { mutableStateOf<String?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var stageW by remember { mutableFloatStateOf(1f) }
    var stageH by remember { mutableFloatStateOf(1f) }
    var selectedStickerId by remember { mutableStateOf<String?>(null) }
    var selectedTextId by remember { mutableStateOf<String?>(null) }
    var selectedPipId by remember { mutableStateOf<String?>(null) }
    var doodleMosaic by remember { mutableStateOf(false) }
    var doodleColorHex by remember { mutableStateOf("#FF5A3D") }
    var doodleWidthDp by remember { mutableFloatStateOf(8f) }
    var lastSnapAngle by remember { mutableStateOf<Int?>(null) }
    val haptic = LocalHapticFeedback.current
    val latestZoom by rememberUpdatedState(project.videoZoom)
    val latestPanX by rememberUpdatedState(project.videoPanX)
    val latestPanY by rememberUpdatedState(project.videoPanY)
    val latestRot by rememberUpdatedState(project.rotationDeg)
    val latestStageW by rememberUpdatedState(stageW)
    val latestStageH by rememberUpdatedState(stageH)
    val latestOnTransform by rememberUpdatedState(onVideoTransformGesture)

    val mainClipPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onAddClip(uri, 0) }

    val overlayPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onAddClip(uri, 1) }

    val filesAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportAudioFile(uri) }

    val selectedClip = project.clips.firstOrNull { it.id == selectedClipId } ?: project.clips.firstOrNull()
    val composeFilter = remember(project.filterId, project.filterStrength, project.adjustments) {
        ColorGradingEngine.buildComposeColorFilter(project.filterId, project.filterStrength, project.adjustments)
    }

    val activeVideoUri = selectedClip?.uriString?.let { Uri.parse(it) }
    val activeVideoBgFrame by produceState<Bitmap?>(initialValue = null, key1 = activeVideoUri, key2 = project.canvasStyle) {
        val uri = activeVideoUri
        if (uri == null || project.canvasStyle != CanvasStyle.BLUR) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, uri)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                    mmr.getScaledFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 320)
                } else {
                    mmr.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
            } catch (_: Exception) {
                null
            } finally {
                runCatching { mmr.release() }
            }
        }
    }
    val exoPlayer = remember(activeVideoUri) {
        activeVideoUri?.let { uri ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
            }
        }
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer?.release() }
    }
    LaunchedEffect(isPlaying, exoPlayer) {
        exoPlayer?.playWhenReady = isPlaying
    }
    LaunchedEffect(selectedClip?.speed, selectedClip?.smoothSlowMo, project.speedCurve, playheadMs, project.totalDurationMs, exoPlayer) {
        val baseSpd = selectedClip?.speed ?: 1f
        val progress = (playheadMs.toFloat() / project.totalDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        val curveMul = if (project.speedCurve != SpeedCurvePreset.NORMAL) {
            evaluateSpeedCurve(project.speedCurve, progress)
        } else 1f
        val spd = (baseSpd * curveMul).coerceIn(0.2f, 4f)
        // Keep pitch natural at 1.0f especially during Smooth Slow-Mo flow
        exoPlayer?.setPlaybackParameters(PlaybackParameters(spd, 1.0f))
    }
    val smoothFlowActive = selectedClip?.smoothSlowMo == true && (selectedClip.speed < 0.9f)
    val smoothPulse = if (smoothFlowActive && isPlaying) {
        rememberInfiniteTransition(label = "smoothFlow").animateFloat(
            initialValue = 1.0f,
            targetValue = 1.008f,
            animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
            label = "smoothFlowScale"
        ).value
    } else 1.0f
    val interpKf = remember(project.keyframes, playheadMs) {
        if (project.keyframes.isNotEmpty()) {
            CanvasRenderEngine.interpolateKeyframe(project.keyframes, playheadMs)
        } else null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Preview Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            val canvasBgColor = try {
                Color(android.graphics.Color.parseColor(project.canvasColorHex))
            } catch (_: Exception) {
                Color(0xFF0C0C10)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(project.aspectRatio.ratio.coerceIn(0.45f, 2.35f))
                    .clip(RoundedCornerShape(project.canvasCornerDp.coerceAtLeast(0f).dp))
                    .background(canvasBgColor),
                contentAlignment = Alignment.Center
            ) {
                // Canvas Background (InShot-style adjustable blur, 6 gradients, or solid colors)
                val liveBlurDp = (project.canvasBlurAmount.coerceIn(0f, 1f) * 42f).dp
                when (project.canvasStyle) {
                    CanvasStyle.BLUR -> {
                        val realBg = activeVideoBgFrame
                        if (realBg != null) {
                            Image(
                                bitmap = realBg.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().blur(liveBlurDp)
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.img_sample_cinema),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().blur(liveBlurDp)
                            )
                        }
                    }
                    CanvasStyle.GRADIENT -> {
                        val gradHexes = canvasGradientPalettes.getOrElse(project.canvasGradientIndex) { canvasGradientPalettes.first() }.second
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.linearGradient(gradHexes.map { Color(android.graphics.Color.parseColor(it)) })
                            )
                        )
                    }
                    CanvasStyle.SOLID -> Unit
                }

                // Active Video / Sample Layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(project.canvasPaddingDp.dp)
                        .clip(
                            when (project.maskShape) {
                                MaskShape.CIRCLE -> CircleShape
                                MaskShape.RECT -> RoundedCornerShape(32.dp)
                                MaskShape.LINEAR -> RoundedCornerShape(topStart = 4.dp, topEnd = 48.dp, bottomStart = 48.dp, bottomEnd = 4.dp)
                                MaskShape.NONE -> RoundedCornerShape(project.canvasCornerDp.coerceAtLeast(0f).dp)
                            }
                        )
                        .onSizeChanged {
                            stageW = it.width.toFloat().coerceAtLeast(1f)
                            stageH = it.height.toFloat().coerceAtLeast(1f)
                        }
                        .pointerInput(activeTool == VideoTool.DOODLE) {
                            if (activeTool == VideoTool.DOODLE) return@pointerInput
                            detectTransformGestures(panZoomLock = false) { _, pan, zoom, rotation ->
                                if (zoom == 1f && rotation == 0f && pan.x == 0f && pan.y == 0f) return@detectTransformGestures
                                val newZoom = (latestZoom * zoom).coerceIn(0.35f, 4.0f)
                                val newPanX = (latestPanX + (pan.x / (latestStageW * 0.45f).coerceAtLeast(1f))).coerceIn(-1.5f, 1.5f)
                                val newPanY = (latestPanY + (pan.y / (latestStageH * 0.45f).coerceAtLeast(1f))).coerceIn(-1.5f, 1.5f)
                                val rawRot = latestRot + rotation
                                val normRot = ((rawRot + 180f) % 360f + 360f) % 360f - 180f
                                // Subtle haptic tick when crossing 0°, ±90°, or ±180°
                                val snapHit = listOf(-180, -90, 0, 90, 180).firstOrNull { kotlin.math.abs(normRot - it) < 2.2f }
                                if (snapHit != null && snapHit != lastSnapAngle && kotlin.math.abs(rotation) > 0.1f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    lastSnapAngle = snapHit
                                } else if (snapHit == null) {
                                    lastSnapAngle = null
                                }
                                latestOnTransform(newZoom, newPanX, newPanY, normRot)
                            }
                        }
                ) {
                    // Compute live InShot-style split-cut transition animation at clip boundaries!
                    val splitCutFx = remember(project.clips, playheadMs) {
                        val mainClips = project.clips.filter { it.layerTrack == 0 }
                        var accumMs = 0L
                        var activeType = TransitionType.NONE
                        var progress = 0f // 0=edge of cut, 1=settled
                        for (idx in 0 until mainClips.size - 1) {
                            val clip = mainClips[idx]
                            accumMs += clip.durationMs
                            val halfWin = (clip.transitionDurationMs.coerceIn(250L, 1400L)) / 2L
                            val dist = kotlin.math.abs(playheadMs - accumMs)
                            if (clip.transitionAfter != TransitionType.NONE && dist <= halfWin) {
                                activeType = clip.transitionAfter
                                progress = (dist.toFloat() / halfWin.toFloat()).coerceIn(0f, 1f)
                                break
                            }
                        }
                        activeType to (1f - progress) // intensity: 0 -> 1 at exact cut
                    }
                    val trType = splitCutFx.first
                    val trStrength = splitCutFx.second
                    val trAlpha = when (trType) {
                        TransitionType.CROSSFADE, TransitionType.DISSOLVE -> (1f - trStrength * 0.78f).coerceIn(0.15f, 1f)
                        else -> 1f
                    }
                    val trScale = when (trType) {
                        TransitionType.ZOOM_IN -> 1f + trStrength * 0.35f
                        TransitionType.ZOOM_OUT -> (1f - trStrength * 0.25f).coerceAtLeast(0.72f)
                        TransitionType.GLITCH -> 1f + trStrength * 0.08f
                        else -> 1f
                    }
                    val trTx = when (trType) {
                        TransitionType.SLIDE_LEFT -> -trStrength * stageW * 0.32f
                        TransitionType.SLIDE_RIGHT -> trStrength * stageW * 0.32f
                        TransitionType.WHIP -> trStrength * stageW * 0.45f
                        TransitionType.GLITCH -> if ((playheadMs / 40L) % 2L == 0L) trStrength * 22f else -trStrength * 22f
                        else -> 0f
                    }
                    val trRot = if (trType == TransitionType.WHIP) trStrength * 6f else 0f

                    val mediaModifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = project.rotationDeg + (interpKf?.rotationDeg ?: 0f) + trRot
                            translationX = trTx + project.videoPanX * stageW * 0.45f
                            translationY = project.videoPanY * stageH * 0.45f
                            scaleX = (if (project.flipH) -1f else 1f) * (interpKf?.scale ?: 1f) * smoothPulse * trScale * project.videoZoom
                            scaleY = (if (project.flipV) -1f else 1f) * (interpKf?.scale ?: 1f) * smoothPulse * trScale * project.videoZoom
                            alpha = (interpKf?.opacity ?: 1f) * trAlpha
                        }

                    val targetResizeMode = when (project.videoFitMode) {
                        VideoFitMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        VideoFitMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        VideoFitMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    }
                    val targetContentScale = when (project.videoFitMode) {
                        VideoFitMode.FIT -> ContentScale.Fit
                        VideoFitMode.FILL -> ContentScale.Crop
                        VideoFitMode.STRETCH -> ContentScale.FillBounds
                    }

                    if (exoPlayer != null) {
                        AndroidView(
                            factory = { ctx ->
                                (LayoutInflater.from(ctx).inflate(R.layout.video_editor_player_view, null) as PlayerView).apply {
                                    player = exoPlayer
                                    useController = false
                                    resizeMode = targetResizeMode
                                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                }
                            },
                            update = { view ->
                                if (view.player !== exoPlayer) view.player = exoPlayer
                                view.resizeMode = targetResizeMode
                            },
                            modifier = mediaModifier
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.img_sample_cinema),
                            contentDescription = "Video canvas preview",
                            colorFilter = composeFilter,
                            contentScale = targetContentScale,
                            modifier = mediaModifier
                        )
                    }

                    // Flash / Glitch Cut Overlay at Split Point
                    if (trType == TransitionType.FLASH && trStrength > 0.05f) {
                        Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = (trStrength * 0.85f).coerceIn(0f, 0.85f))))
                    } else if (trType == TransitionType.GLITCH && trStrength > 0.05f) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF00F5FF).copy(alpha = trStrength * 0.22f)))
                    }

                    // Live Video FX Overlay
                    VideoFxOverlay(
                        fx = project.videoFx,
                        intensity = project.videoFxIntensity
                    )

                    // Soft Top / Bottom Linear Fade Mask Overlay (WYSIWYG with exported video)
                    val fadeColor = remember(project.fadeMaskColorHex) {
                        runCatching { Color(android.graphics.Color.parseColor(project.fadeMaskColorHex)) }.getOrDefault(Color.Black)
                    }
                    if (project.topFadeMask > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight((project.topFadeMask * 0.55f).coerceIn(0.05f, 0.55f))
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(fadeColor.copy(alpha = (0.35f + project.topFadeMask * 0.65f).coerceIn(0f, 1f)), Color.Transparent)
                                    )
                                )
                        )
                    }
                    if (project.bottomFadeMask > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight((project.bottomFadeMask * 0.55f).coerceIn(0.05f, 0.55f))
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, fadeColor.copy(alpha = (0.35f + project.bottomFadeMask * 0.65f).coerceIn(0f, 1f)))
                                    )
                                )
                        )
                    }

                    // Picture-in-Picture (PiP) Photo/Video Layers with Mask Shapes
                    project.pips.forEach { pip ->
                        PipStageOverlay(
                            pip = pip,
                            selected = pip.id == selectedPipId,
                            isPlaying = isPlaying,
                            stageW = stageW,
                            stageH = stageH,
                            onSelect = {
                                selectedPipId = pip.id
                                selectedStickerId = null
                                selectedTextId = null
                                activeTool = VideoTool.PIP
                            },
                            onUpdate = { transform -> onUpdatePip(pip.id, transform) }
                        )
                    }

                    // Doodle & Mosaic Privacy Blur Brush Layer
                    DoodleMosaicStageOverlay(
                        strokes = project.doodles,
                        drawingEnabled = activeTool == VideoTool.DOODLE,
                        isMosaicBrush = doodleMosaic,
                        brushColorHex = doodleColorHex,
                        brushWidthDp = doodleWidthDp,
                        stageW = stageW,
                        stageH = stageH,
                        onAddStroke = onAddDoodle
                    )

                    // Draggable Animated Emoji & Social CTA Stickers
                    project.stickers.forEach { st ->
                        AnimatedStickerStageItem(
                            sticker = st,
                            selected = st.id == selectedStickerId,
                            stageW = stageW,
                            stageH = stageH,
                            onSelect = {
                                selectedStickerId = st.id
                                selectedTextId = null
                                selectedPipId = null
                                activeTool = VideoTool.STICKERS
                            },
                            onUpdate = { transform -> onUpdateSticker(st.id, transform) }
                        )
                    }

                    // Draggable Animated Styled Text Overlays
                    project.textOverlays.forEach { ov ->
                        AnimatedTextStageItem(
                            overlay = ov,
                            selected = ov.id == selectedTextId,
                            stageW = stageW,
                            stageH = stageH,
                            onSelect = {
                                selectedTextId = ov.id
                                selectedStickerId = null
                                selectedPipId = null
                                activeTool = VideoTool.TEXT
                            },
                            onUpdate = { transform -> onUpdateText(ov.id, transform) }
                        )
                    }

                    // Status badges
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (project.pips.isNotEmpty()) {
                            MiniBadge("${project.pips.size} PiP", Color(0xFF00F5FF))
                        }
                        if (project.videoFx != VideoFxPreset.NONE) {
                            MiniBadge(project.videoFx.label.uppercase(), Color(0xFFE040FB))
                        }
                        if (project.stabilizeLevel > 0) {
                            MiniBadge("STAB L${project.stabilizeLevel}", Color(0xFF26D0E3))
                        }
                        if (project.chromaKey.chromaEnabled) {
                            MiniBadge("CHROMA ON", Color(0xFF2FD68B))
                        }
                        if (smoothFlowActive) {
                            MiniBadge("SMOOTH SLO-MO", Color(0xFF00E5FF))
                        }
                        if (project.keyframes.isNotEmpty()) {
                            MiniBadge("${project.keyframes.size} KF", Color(0xFFFFB74D))
                        }
                    }

                    // Live Zoom & Rotation HUD pill with quick Reset
                    if (kotlin.math.abs(project.videoZoom - 1f) > 0.02f ||
                        kotlin.math.abs(project.rotationDeg) > 0.5f ||
                        kotlin.math.abs(project.videoPanX) > 0.02f ||
                        kotlin.math.abs(project.videoPanY) > 0.02f
                    ) {
                        val normDeg = (((project.rotationDeg + 180f) % 360f + 360f) % 360f - 180f).roundToInt()
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .clickable(onClick = onResetVideoTransform)
                                .testTag("video_transform_hud_reset")
                        ) {
                            Text(
                                text = "${"%.2f".format(project.videoZoom)}× • ${if (normDeg > 0) "+" else ""}${normDeg}°  ↺",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Transport & Actions Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatTimecode(playheadMs)} / ${formatTimecode(project.totalDurationMs)}",
                style = MonoTimecodeStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(126.dp)
            )
            IconButton(onClick = onTogglePlay, modifier = Modifier.testTag("video_play_pause_btn")) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("video_undo_btn")) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
            }
            IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("video_redo_btn")) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
            }
            IconButton(onClick = { showRenameDialog = true }, modifier = Modifier.testTag("video_rename_btn")) {
                Icon(Icons.Rounded.Edit, contentDescription = "Rename project")
            }
            // One-tap visible Fit / Fill-Crop / Stretch pill right on main toolbar!
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (project.videoFitMode == VideoFitMode.STRETCH) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (project.videoFitMode == VideoFitMode.STRETCH) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable {
                        val next = when (project.videoFitMode) {
                            VideoFitMode.FIT -> VideoFitMode.FILL
                            VideoFitMode.FILL -> VideoFitMode.STRETCH
                            VideoFitMode.STRETCH -> VideoFitMode.FIT
                        }
                        onVideoFitMode(next)
                    }
                    .testTag("video_quick_stretch_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.AspectRatio,
                        contentDescription = "Cycle Fit, Fill/Crop, or Stretch",
                        tint = if (project.videoFitMode == VideoFitMode.STRETCH) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        project.videoFitMode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (project.videoFitMode == VideoFitMode.STRETCH) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onExportClick,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("video_export_btn")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Multi-Track Timeline
        VideoTimelineBar(
            project = project,
            selectedClipId = selectedClip?.id,
            playheadMs = playheadMs,
            onSelectClip = { selectedClipId = it },
            onTrimClip = onTrimClip,
            onTransitionClick = { transitionTargetId = it },
            onSeek = { ms ->
                onSeek(ms)
                exoPlayer?.seekTo(ms)
            }
        )

        // Transition Picker Strip (when user taps transition pill)
        transitionTargetId?.let { clipId ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Split Transition Animation", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            val activeTrans = project.clips.firstOrNull { it.id == clipId }?.transitionAfter ?: TransitionType.NONE
                            Text(
                                "Apply All",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .clickable {
                                        project.clips.forEach { c -> onClipTransition(c.id, activeTrans) }
                                    }
                                    .testTag("transition_apply_all_btn")
                            )
                            Text(
                                "Done",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { transitionTargetId = null }
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(TransitionType.entries) { type ->
                            FilterChip(
                                selected = project.clips.firstOrNull { it.id == clipId }?.transitionAfter == type,
                                onClick = { onClipTransition(clipId, type) },
                                label = { Text(type.label) },
                                modifier = Modifier.testTag("transition_chip_${type.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Active Tool Inspector Panel
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    when (activeTool) {
                        VideoTool.PIP,
                        VideoTool.STICKERS,
                        VideoTool.TEXT,
                        VideoTool.RETOUCH,
                        VideoTool.CROP,
                        VideoTool.DOODLE,
                        VideoTool.SPEED -> 268.dp
                        else -> 154.dp
                    }
                )
        ) {
            when (activeTool) {
                VideoTool.PIP -> PipInspectorPanel(
                    pips = project.pips,
                    selectedPipId = selectedPipId,
                    onSelectPip = { selectedPipId = it },
                    onAddPip = onAddPip,
                    onUpdatePip = onUpdatePip,
                    onRemovePip = onRemovePip
                )

                VideoTool.FX -> FxPickerPanel(
                    activeFx = project.videoFx,
                    intensity = project.videoFxIntensity,
                    onSelectFx = onVideoFx,
                    onIntensityChange = onVideoFxIntensity
                )

                VideoTool.HSL -> HslColorMixerPanel(
                    hsl = project.hsl,
                    onChange = onHslChange
                )

                VideoTool.RETOUCH -> BeautyRetouchPanel(
                    retouch = project.retouch,
                    onChange = onRetouchChange,
                    bgReplaceUri = project.bgReplaceUriString,
                    onPickBgReplace = onBgReplace
                )

                VideoTool.CROP -> FreehandCropPanel(
                    left = project.cropLeft,
                    top = project.cropTop,
                    right = project.cropRight,
                    bottom = project.cropBottom,
                    onChange = onCropBounds
                )

                VideoTool.DOODLE -> DoodleToolPanel(
                    isMosaic = doodleMosaic,
                    colorHex = doodleColorHex,
                    widthDp = doodleWidthDp,
                    strokeCount = project.doodles.size,
                    onModeChange = { doodleMosaic = it },
                    onColorChange = { doodleColorHex = it },
                    onWidthChange = { doodleWidthDp = it },
                    onUndo = onUndoDoodle,
                    onClear = onClearDoodles
                )

                VideoTool.BEATS -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Auto Beat Sync Markers", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAutoBeats, modifier = Modifier.testTag("video_auto_beats_btn")) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Detect Beats")
                        }
                        if (project.beatMarkersMs.isNotEmpty()) {
                            OutlinedButton(onClick = onClearBeats) {
                                Text("Clear (${project.beatMarkersMs.size})")
                            }
                        }
                    }
                    Text(
                        if (project.beatMarkersMs.isEmpty()) "Detects rhythm peaks from your audio track and places gold beat markers on the timeline."
                        else "${project.beatMarkersMs.size} gold beat markers synced to the timeline ruler.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                VideoTool.EDIT -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionChipBtn(Icons.Rounded.Add, "Clip") {
                            mainClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                        ActionChipBtn(Icons.Rounded.Layers, "Overlay") {
                            overlayPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }
                        ActionChipBtn(Icons.Rounded.ContentCut, "Split") {
                            selectedClip?.let { onSplitClip(it.id) }
                        }
                        ActionChipBtn(Icons.Rounded.ContentCopy, "Copy") {
                            selectedClip?.let { onDuplicateClip(it.id) }
                        }
                        ActionChipBtn(Icons.Rounded.AcUnit, "Freeze") {
                            selectedClip?.let { onFreezeFrame(it.id) }
                        }
                        ActionChipBtn(Icons.Rounded.GraphicEq, if (extractingAudio) "Extracting..." else "Audio (Gallery)") {
                            val uri = selectedClip?.uriString?.let { Uri.parse(it) }
                            if (uri != null) onExtractAudio(uri) else onOpenMusicTab()
                        }
                        ActionChipBtn(Icons.Rounded.FolderOpen, "Audio (Files)") {
                            filesAudioPicker.launch(arrayOf("audio/*"))
                        }
                        ActionChipBtn(Icons.Rounded.Subtitles, "Subtitles") {
                            onOpenSubtitles()
                        }
                        ActionChipBtn(Icons.Rounded.Palette, "Copy Look") {
                            onCopyGrade()
                        }
                        if (hasCopiedGrade) {
                            ActionChipBtn(Icons.Rounded.ContentPaste, "Paste Look") {
                                onPasteGrade()
                            }
                        }
                        ActionChipBtn(Icons.Rounded.DeleteOutline, "Delete") {
                            selectedClip?.let { onDeleteClip(it.id) }
                        }
                    }
                    Text(
                        text = if (selectedClip != null) "Selected: ${selectedClip.label} • Drag clip edges to trim • Tap transition pill"
                        else "Add a video clip or overlay layer using Android Photo Picker",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                VideoTool.FILTERS -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    FilterSwatchStrip(
                        previewUri = project.photoUriString,
                        fallbackResId = R.drawable.img_sample_cinema,
                        selectedFilterId = project.filterId,
                        onSelect = onFilterSelect
                    )
                }

                VideoTool.ADJUST -> Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val adj = project.adjustments
                    StudioSliderRow("Brightness", adj.brightness, -0.5f..0.5f, "%+.2f".format(adj.brightness), { onAdjustChange(adj.copy(brightness = it)) })
                    StudioSliderRow("Contrast", adj.contrast, 0.5f..1.8f, "%.2f".format(adj.contrast), { onAdjustChange(adj.copy(contrast = it)) })
                    StudioSliderRow("Saturation", adj.saturation, 0f..2f, "%.2f".format(adj.saturation), { onAdjustChange(adj.copy(saturation = it)) })
                    StudioSliderRow("Warmth", adj.warmth, -0.5f..0.5f, "%+.2f".format(adj.warmth), { onAdjustChange(adj.copy(warmth = it)) })
                    StudioSliderRow("Exposure", adj.exposure, -1f..1f, "%+.2f EV".format(adj.exposure), { onAdjustChange(adj.copy(exposure = it)) })
                    StudioSliderRow("Sharpness", adj.sharpness, 0f..1f, "${(adj.sharpness * 100).toInt()}%", { onAdjustChange(adj.copy(sharpness = it)) })
                    StudioSliderRow("Vignette", adj.vignette, 0f..1f, "${(adj.vignette * 100).toInt()}%", { onAdjustChange(adj.copy(vignette = it)) })
                }

                VideoTool.TRANSFORM -> Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionChipBtn(Icons.Rounded.Rotate90DegreesCw, "Rotate 90°", onRotate90)
                        FilterChip(selected = project.flipH, onClick = onFlipH, label = { Text("Flip H") })
                        FilterChip(selected = project.flipV, onClick = onFlipV, label = { Text("Flip V") })
                        ActionChipBtn(Icons.Rounded.AcUnit, "Freeze Frame") {
                            selectedClip?.let { onFreezeFrame(it.id) }
                        }
                    }
                    Text("Clip Mask Shape", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MaskShape.entries) { m ->
                            FilterChip(selected = project.maskShape == m, onClick = { onMaskShape(m) }, label = { Text(m.label) })
                        }
                    }
                    Text("Top & Bottom Soft Fade Mask", style = MaterialTheme.typography.titleSmall)
                    StudioSliderRow("Top Fade", project.topFadeMask, 0f..1f, "${(project.topFadeMask * 100).toInt()}%", onTopFadeMask)
                    StudioSliderRow("Bottom Fade", project.bottomFadeMask, 0f..1f, "${(project.bottomFadeMask * 100).toInt()}%", onBottomFadeMask)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Fade Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf("#000000", "#FFFFFF", "#0E1A2B", "#2E1437", "#3B1F16").forEach { hex ->
                            val selected = project.fadeMaskColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(if (selected) 28.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(hex)))
                                    .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.4f), CircleShape)
                                    .clickable { onFadeMaskColor(hex) }
                            )
                        }
                    }
                }

                VideoTool.CHROMA -> Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val ck = project.chromaKey
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Chroma Key (Green / Blue Screen)", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = ck.chromaEnabled, onCheckedChange = { onChromaChange(ck.copy(chromaEnabled = it)) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#00D65C" to "Green", "#0066FF" to "Blue", "#FF2EC4" to "Magenta").forEach { (hex, name) ->
                            FilterChip(
                                selected = ck.keyColorHex == hex,
                                onClick = { onChromaChange(ck.copy(keyColorHex = hex, chromaEnabled = true)) },
                                label = { Text(name) }
                            )
                        }
                    }
                    StudioSliderRow("Similarity", ck.similarity, 0.05f..0.85f, "${(ck.similarity * 100).toInt()}%", { onChromaChange(ck.copy(similarity = it)) })
                    StudioSliderRow("Smoothness", ck.smoothness, 0.02f..0.5f, "${(ck.smoothness * 100).toInt()}%", { onChromaChange(ck.copy(smoothness = it)) })
                    StudioSliderRow("Spill Fix", ck.spill, 0f..1f, "${(ck.spill * 100).toInt()}%", { onChromaChange(ck.copy(spill = it)) })
                }

                VideoTool.CANVAS -> Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ratio & Fit / Stretch", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = onResetVideoTransform, modifier = Modifier.testTag("canvas_reset_transform_btn")) {
                            Text("Reset")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AspectRatioPreset.entries) { r ->
                            FilterChip(selected = project.aspectRatio == r, onClick = { onAspectRatio(r) }, label = { Text(r.label) })
                        }
                    }
                    // Fit / Fill-Crop / Stretch Mode (e.g. 3:4 → 16:9 full stretch!)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoFitMode.entries.forEach { mode ->
                            FilterChip(
                                selected = project.videoFitMode == mode,
                                onClick = { onVideoFitMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("video_fit_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        "Pinch with 2 fingers on preview to zoom, rotate & drag freely",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StudioSliderRow(
                        label = "Zoom In / Out",
                        value = project.videoZoom,
                        valueRange = 0.35f..4.0f,
                        valueLabel = "${"%.2f".format(project.videoZoom)}×",
                        onValueChange = onVideoZoom
                    )
                    val displayDeg = (((project.rotationDeg + 180f) % 360f + 360f) % 360f - 180f)
                    StudioSliderRow(
                        label = "Rotate",
                        value = displayDeg,
                        valueRange = -180f..180f,
                        valueLabel = "${displayDeg.roundToInt()}°",
                        onValueChange = onVideoRotation
                    )
                    StudioSliderRow(
                        label = "Pan X",
                        value = project.videoPanX,
                        valueRange = -1.5f..1.5f,
                        valueLabel = "${(project.videoPanX * 100).toInt()}%",
                        onValueChange = { onVideoPan(it, project.videoPanY) }
                    )
                    StudioSliderRow(
                        label = "Pan Y",
                        value = project.videoPanY,
                        valueRange = -1.5f..1.5f,
                        valueLabel = "${(project.videoPanY * 100).toInt()}%",
                        onValueChange = { onVideoPan(project.videoPanX, it) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CanvasStyle.entries.forEach { st ->
                            FilterChip(selected = project.canvasStyle == st, onClick = { onCanvasStyle(st) }, label = { Text(st.label) })
                        }
                    }
                    if (project.canvasStyle == CanvasStyle.BLUR) {
                        StudioSliderRow(
                            label = "Canvas Blur",
                            value = project.canvasBlurAmount,
                            valueRange = 0f..1f,
                            valueLabel = "${(project.canvasBlurAmount * 100).toInt()}%",
                            onValueChange = onCanvasBlur
                        )
                    } else if (project.canvasStyle == CanvasStyle.GRADIENT) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(canvasGradientPalettes.size) { idx ->
                                val (name, hexes) = canvasGradientPalettes[idx]
                                val sel = project.canvasGradientIndex == idx
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onCanvasGradient(idx) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 34.dp)
                                            .background(Brush.linearGradient(hexes.map { Color(android.graphics.Color.parseColor(it)) })),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(name, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(listOf("#0C0C10", "#FFFFFF", "#262930", "#FF5A3D", "#0E3C47", "#14213D", "#D4AF37", "#4A1D4F")) { hex ->
                                val sel = project.canvasColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(if (sel) 30.dp else 26.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(hex)))
                                        .border(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.4f), CircleShape)
                                        .clickable { onCanvasColor(hex) }
                                )
                            }
                        }
                    }
                    StudioSliderRow("Top Fade", project.topFadeMask, 0f..1f, "${(project.topFadeMask * 100).toInt()}%", onTopFadeMask)
                    StudioSliderRow("Bottom Fade", project.bottomFadeMask, 0f..1f, "${(project.bottomFadeMask * 100).toInt()}%", onBottomFadeMask)
                    StudioSliderRow("Padding", project.canvasPaddingDp, 0f..36f, "${project.canvasPaddingDp.toInt()} dp", onCanvasPadding)
                }

                VideoTool.STICKERS -> StickerPickerPanel(
                    stickers = project.stickers,
                    selectedStickerId = selectedStickerId,
                    onSelectSticker = { selectedStickerId = it },
                    onAddSticker = onAddStickerItem,
                    onUpdateSticker = onUpdateSticker,
                    onRemoveSticker = onRemoveSticker
                )

                VideoTool.TEXT -> Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onOpenSubtitles,
                            shape = RoundedCornerShape(99.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("video_open_subtitles_btn")
                        ) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Auto Subtitles (Mic / SRT)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        TextStylePickerPanel(
                            overlays = project.textOverlays,
                            selectedTextId = selectedTextId,
                            onSelectText = { selectedTextId = it },
                            onAddText = onAddTextItem,
                            onUpdateText = onUpdateText,
                            onRemoveText = onRemoveText,
                            showAutoCaption = true,
                            aiLoading = aiState is AiUiState.Loading,
                            onAutoCaptionClick = { onGenerateAiCaption(project.title) }
                        )
                    }
                }

                VideoTool.KEYFRAME -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onAddKeyframe, modifier = Modifier.testTag("video_add_keyframe_btn")) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add at ${formatTimecode(playheadMs)}")
                        }
                        Text(
                            "${project.keyframes.size} keyframe(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(project.keyframes.sortedBy { it.timeMs }) { kf ->
                            FilterChip(
                                selected = true,
                                onClick = { onRemoveKeyframe(kf.id) },
                                label = { Text("${formatTimecode(kf.timeMs)} (${"%.1f".format(kf.scale)}×) ×") }
                            )
                        }
                    }
                }

                VideoTool.SPEED -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val spd = selectedClip?.speed ?: 1f
                    StudioSliderRow("Clip Speed", spd, 0.2f..4.0f, "%.2f×".format(spd), {
                        selectedClip?.let { c -> onClipSpeed(c.id, it) }
                    })
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedClip?.smoothSlowMo == true) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selectedClip?.smoothSlowMo == true) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.SlowMotionVideo,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        "Smooth Slow-Mo Flow",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        "Smooth optical frame blending for 0.2×–0.9× speed (works offline)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = selectedClip?.smoothSlowMo == true,
                                onCheckedChange = {
                                    selectedClip?.let { c -> onToggleSmoothSlowMo(c.id) }
                                },
                                modifier = Modifier.testTag("smooth_slow_mo_switch")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedClip?.reversed == true,
                                onClick = { selectedClip?.let { c -> onClipReverseToggle(c.id) } },
                                label = { Text("Reverse") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = project.audioDucking,
                                onClick = onToggleProjectDucking,
                                label = { Text(if (project.audioDucking) "Ducking ON" else "Audio Ducking") },
                                modifier = Modifier.testTag("video_ducking_chip")
                            )
                        }
                        items(listOf(0.25f, 0.5f, 1f, 1.5f, 2f, 4f)) { s ->
                            FilterChip(
                                selected = kotlin.math.abs(spd - s) < 0.05f,
                                onClick = { selectedClip?.let { c -> onClipSpeed(c.id, s) } },
                                label = { Text("${s}×") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectedClip?.let { c -> onExportReversedMp4(c.id) } },
                            enabled = selectedClip?.uriString != null,
                            modifier = Modifier.weight(1f).testTag("export_reversed_mp4_btn")
                        ) {
                            Text("Export Reversed MP4", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { selectedClip?.let { c -> onExportSmoothSlowMoMp4(c.id) } },
                            enabled = selectedClip?.uriString != null,
                            modifier = Modifier.weight(1f).testTag("export_smooth_slomo_mp4_btn")
                        ) {
                            Text("Export Slow-Mo MP4", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("Velocity Curve Preset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SpeedCurveGraph(curve = project.speedCurve)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SpeedCurvePreset.entries) { preset ->
                            FilterChip(
                                selected = project.speedCurve == preset,
                                onClick = { onSpeedCurve(preset) },
                                label = { Text(preset.label) },
                                modifier = Modifier.testTag("speed_curve_${preset.name.lowercase()}")
                            )
                        }
                    }
                }

                VideoTool.STABILIZE -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Video Stabilization (Smooth Crop Margin)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Off", 1 to "Light", 2 to "Standard", 3 to "Strong").forEach { (lvl, name) ->
                            FilterChip(selected = project.stabilizeLevel == lvl, onClick = { onStabilize(lvl) }, label = { Text(name) })
                        }
                    }
                    Text(
                        "Applies smooth optical crop compensation (${when (project.stabilizeLevel) { 1 -> "5%"; 2 -> "10%"; 3 -> "16%"; else -> "0%" }} margin) during export.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                VideoTool.AI -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiBadgeChip(
                            label = "AI Quality Enhance",
                            loading = aiState is AiUiState.Loading,
                            onClick = onRunAiEnhance
                        )
                        OutlinedButton(
                            onClick = { onGenerateAiCaption(project.title) },
                            enabled = aiState !is AiUiState.Loading,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI Hook")
                        }
                    }
                    when (aiState) {
                        is AiUiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        is AiUiState.StreamingCaption -> Text("Drafting: ${aiState.text}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        is AiUiState.Success -> Text(aiState.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        is AiUiState.Error -> Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        AiUiState.Idle -> Text(
                            project.aiSummary ?: "Vreniq AI analyzes your clip for clarity, dynamic range, denoise & stabilization.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Bottom Tool Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            VideoTool.entries.forEach { tool ->
                val selected = activeTool == tool
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable { activeTool = tool }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("video_tool_${tool.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = tool.label,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tool.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        var titleDraft by remember(project.title) { mutableStateOf(project.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    singleLine = true,
                    label = { Text("Project name") },
                    modifier = Modifier.fillMaxWidth().testTag("rename_project_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleDraft.isNotBlank()) onRenameProject(titleDraft.trim())
                        showRenameDialog = false
                    },
                    modifier = Modifier.testTag("rename_project_save_btn")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MiniBadge(text: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Black.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.7f))
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = tint, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
    }
}

@Composable
private fun ActionChipBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
