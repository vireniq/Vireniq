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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VideoStable
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.activity.compose.BackHandler
import com.example.data.ClipAnimationPreset
import com.example.data.ExportConfig
import com.example.ui.theme.MonoTimecodeStyle
import com.example.viewmodel.AiUiState
import kotlin.math.roundToInt

private enum class VideoTool(val label: String, val icon: ImageVector) {
    EDIT("Edit", Icons.Rounded.ContentCut),
    CANVAS("Canvas", Icons.Rounded.AspectRatio),
    PIP("PiP", Icons.Rounded.PictureInPictureAlt),
    FX("Effect", Icons.Rounded.AutoFixHigh),
    ANIMATION("Anim", Icons.Rounded.AutoAwesome),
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
    VOLUME("Volume", Icons.AutoMirrored.Rounded.VolumeUp),
    OPACITY("Opacity", Icons.Rounded.Opacity),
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
    onClipTransitionWithDuration: (String, TransitionType, Long) -> Unit = { id, t, _ -> onClipTransition(id, t) },
    onApplyTransitionAll: (TransitionType, Long) -> Unit = { _, _ -> },
    onApplySpeedAll: (Float) -> Unit = {},
    onClipVolume: (String, Float) -> Unit = { _, _ -> },
    onToggleClipMute: (String) -> Unit = {},
    onToggleMuteAllClips: () -> Unit = {},
    onClipOpacity: (String, Float) -> Unit = { _, _ -> },
    onReplaceClipUri: (String, Uri) -> Unit = { _, _ -> },
    onSwapClip: (String, Int) -> Unit = { _, _ -> },
    onSwitchClipToPip: (String) -> Unit = {},
    onSwitchPipToMain: (String) -> Unit = {},
    onFilterSelect: (String) -> Unit,
    onFilterStrength: (Float) -> Unit = {},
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
    onUpdateClipAnimation: (String, ClipAnimationPreset?, ClipAnimationPreset?, ClipAnimationPreset?, ClipAnimationPreset?, Long?) -> Unit = { _, _, _, _, _, _ -> },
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
    onUpdateExportConfig: (ExportConfig) -> Unit = {},
    onSaveDraft: () -> Unit = {},
    onExportClick: () -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTool by remember { mutableStateOf(VideoTool.EDIT) }
    var selectedClipId by remember(project.clips.size) {
        mutableStateOf(project.clips.firstOrNull()?.id)
    }
    var transitionTargetId by remember { mutableStateOf<String?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showExitDraftDialog by remember { mutableStateOf(false) }
    var showInShotExportDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    val uiScope = rememberCoroutineScope()
    BackHandler {
        when {
            isFullscreen -> isFullscreen = false
            transitionTargetId != null -> transitionTargetId = null
            else -> showExitDraftDialog = true
        }
    }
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

    val replaceClipPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val id = selectedClipId ?: project.clips.firstOrNull()?.id
        if (uri != null && id != null) onReplaceClipUri(id, uri)
    }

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
    LaunchedEffect(selectedClip?.volume, selectedClip?.muted, exoPlayer) {
        val vol = if (selectedClip?.muted == true) 0f else (selectedClip?.volume ?: 1f).coerceIn(0f, 1f)
        exoPlayer?.volume = vol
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

    val isDarkCanvasBackdrop = InShotDarkBg

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(isDarkCanvasBackdrop)
    ) {
        // Sleek 48dp Dark Matte + Yellow Studio Header Bar
        if (!isFullscreen) Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(InShotPanelBg)
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { showExitDraftDialog = true },
                modifier = Modifier.testTag("video_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Home",
                    tint = Color.White
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showRenameDialog = true }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("video_rename_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = project.title.ifBlank { "Untitled Video" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Rename project",
                    tint = InShotYellow.copy(alpha = 0.8f),
                    modifier = Modifier.size(14.dp)
                )
            }
            IconButton(
                onClick = { showHelpDialog = true },
                modifier = Modifier.testTag("video_help_btn")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = "Editor tips",
                    tint = InShotYellow,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = { showInShotExportDialog = true },
                shape = RoundedCornerShape(99.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = InShotYellow,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("video_export_btn")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    "Export",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Maximized Dark Preview Stage
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(isDarkCanvasBackdrop)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val targetRatio = project.aspectRatio.ratio.coerceIn(0.45f, 2.35f)
            val availW = maxWidth
            val availH = maxHeight
            val stageBoxSizeMod = if (availH > 0.dp && (availW / availH) > targetRatio) {
                Modifier.fillMaxHeight().aspectRatio(targetRatio)
            } else {
                Modifier.fillMaxWidth().aspectRatio(targetRatio)
            }
            val canvasBgColor = try {
                Color(android.graphics.Color.parseColor(project.canvasColorHex))
            } catch (_: Exception) {
                Color(0xFF0C0C10)
            }
            Box(
                modifier = stageBoxSizeMod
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
                        TransitionType.CROSSFADE, TransitionType.DISSOLVE, TransitionType.APERTURE ->
                            (1f - trStrength * 0.78f).coerceIn(0.15f, 1f)
                        TransitionType.FADE_BLACK, TransitionType.FADE_WHITE ->
                            (1f - trStrength * 0.9f).coerceIn(0.1f, 1f)
                        else -> 1f
                    }
                    val trScale = when (trType) {
                        TransitionType.ZOOM_IN, TransitionType.ZOOM_BLUR -> 1f + trStrength * 0.38f
                        TransitionType.ZOOM_OUT -> (1f - trStrength * 0.28f).coerceAtLeast(0.68f)
                        TransitionType.CIRCLE -> (1f - trStrength * 0.45f).coerceAtLeast(0.45f)
                        TransitionType.WARP -> 1f + trStrength * 0.22f
                        TransitionType.GLITCH, TransitionType.RGB_GLITCH, TransitionType.STATIC_GLITCH -> 1f + trStrength * 0.08f
                        else -> 1f
                    }
                    val trTx = when (trType) {
                        TransitionType.SLIDE_LEFT, TransitionType.WIPE_LEFT -> -trStrength * stageW * 0.36f
                        TransitionType.SLIDE_RIGHT, TransitionType.WIPE_RIGHT -> trStrength * stageW * 0.36f
                        TransitionType.WHIP -> trStrength * stageW * 0.45f
                        TransitionType.GLITCH, TransitionType.RGB_GLITCH, TransitionType.STATIC_GLITCH ->
                            if ((playheadMs / 40L) % 2L == 0L) trStrength * 22f else -trStrength * 22f
                        TransitionType.SLICE -> if ((playheadMs / 60L) % 2L == 0L) trStrength * 16f else -trStrength * 16f
                        else -> 0f
                    }
                    val trTy = when (trType) {
                        TransitionType.SLIDE_UP, TransitionType.WIPE_UP -> -trStrength * stageH * 0.28f
                        TransitionType.SLIDE_DOWN, TransitionType.WIPE_DOWN -> trStrength * stageH * 0.28f
                        else -> 0f
                    }
                    val trRot = when (trType) {
                        TransitionType.WHIP, TransitionType.SWING -> trStrength * 8f
                        TransitionType.SPIN, TransitionType.RADIAL_BLUR -> trStrength * 24f
                        else -> 0f
                    }
                    val trRotY = when (trType) {
                        TransitionType.FLIP_3D -> trStrength * 75f
                        TransitionType.CUBE_3D -> trStrength * 45f
                        TransitionType.FOLD -> trStrength * 60f
                        else -> 0f
                    }

                    val mediaModifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = project.rotationDeg + (interpKf?.rotationDeg ?: 0f) + trRot
                            val clipIn = selectedClip?.inAnimation ?: ClipAnimationPreset.NONE
                            val clipOut = selectedClip?.outAnimation ?: ClipAnimationPreset.NONE
                            val clipCombo = selectedClip?.comboAnimation ?: ClipAnimationPreset.NONE
                            val clipLoop = selectedClip?.loopAnimation ?: ClipAnimationPreset.NONE
                            val animDur = (selectedClip?.animDurationMs ?: 600L).coerceAtLeast(200L).toFloat()
                            val totalMs = project.totalDurationMs.coerceAtLeast(1000L).toFloat()
                            val inFrac = (playheadMs / animDur).coerceIn(0f, 1f)
                            val outFrac = ((totalMs - playheadMs) / animDur).coerceIn(0f, 1f)
                            var animScale = 1f
                            var animAlpha = 1f
                            var animTx = 0f
                            var animTy = 0f
                            var animRot = 0f
                            if (clipIn != ClipAnimationPreset.NONE && inFrac < 1f) {
                                val inv = 1f - inFrac
                                when (clipIn) {
                                    ClipAnimationPreset.FADE -> animAlpha *= inFrac
                                    ClipAnimationPreset.ZOOM_IN -> animScale *= (0.72f + 0.28f * inFrac)
                                    ClipAnimationPreset.ZOOM_OUT -> animScale *= (1.35f - 0.35f * inFrac)
                                    ClipAnimationPreset.SLIDE_LEFT -> animTx -= stageW * 0.45f * inv
                                    ClipAnimationPreset.SLIDE_RIGHT -> animTx += stageW * 0.45f * inv
                                    ClipAnimationPreset.SLIDE_UP, ClipAnimationPreset.RISE -> animTy += stageH * 0.35f * inv
                                    ClipAnimationPreset.SLIDE_DOWN, ClipAnimationPreset.FALL -> animTy -= stageH * 0.35f * inv
                                    ClipAnimationPreset.SHAKE_IN -> animTx += kotlin.math.sin(inFrac * 24f) * 18f * inv
                                    else -> Unit
                                }
                            }
                            if (clipOut != ClipAnimationPreset.NONE && outFrac < 1f) {
                                val inv = 1f - outFrac
                                when (clipOut) {
                                    ClipAnimationPreset.FADE -> animAlpha *= outFrac
                                    ClipAnimationPreset.ZOOM_IN -> animScale *= (1f + 0.3f * inv)
                                    ClipAnimationPreset.ZOOM_OUT -> animScale *= (1f - 0.28f * inv)
                                    ClipAnimationPreset.SLIDE_LEFT -> animTx -= stageW * 0.45f * inv
                                    ClipAnimationPreset.SLIDE_RIGHT -> animTx += stageW * 0.45f * inv
                                    ClipAnimationPreset.SLIDE_UP, ClipAnimationPreset.RISE -> animTy -= stageH * 0.35f * inv
                                    ClipAnimationPreset.SLIDE_DOWN, ClipAnimationPreset.FALL -> animTy += stageH * 0.35f * inv
                                    else -> Unit
                                }
                            }
                            if (clipCombo != ClipAnimationPreset.NONE || clipLoop != ClipAnimationPreset.NONE) {
                                val ph = (playheadMs / 1000f) * Math.PI.toFloat() * 2f
                                when (if (clipLoop != ClipAnimationPreset.NONE) clipLoop else clipCombo) {
                                    ClipAnimationPreset.PULSE -> animScale *= (1f + kotlin.math.sin(ph * 1.4f) * 0.06f)
                                    ClipAnimationPreset.SWAY, ClipAnimationPreset.SWING -> animRot += kotlin.math.sin(ph) * 4f
                                    ClipAnimationPreset.WAVY, ClipAnimationPreset.FLOAT -> animTy += kotlin.math.sin(ph * 1.1f) * 12f
                                    ClipAnimationPreset.BOUNCE -> animTy -= kotlin.math.abs(kotlin.math.sin(ph * 1.5f)) * 16f
                                    ClipAnimationPreset.ZOOM_SWAY -> { animScale *= 1.04f; animRot += kotlin.math.sin(ph) * 3f }
                                    ClipAnimationPreset.SPIN, ClipAnimationPreset.SLOW_ROTATE -> animRot += (playheadMs / 25f) % 360f
                                    else -> Unit
                                }
                            }
                            rotationZ = (rotationZ + animRot)
                            rotationY = trRotY
                            translationX = trTx + project.videoPanX * stageW * 0.45f + animTx
                            translationY = trTy + project.videoPanY * stageH * 0.45f + animTy
                            scaleX = (if (project.flipH) -1f else 1f) * (interpKf?.scale ?: 1f) * smoothPulse * trScale * project.videoZoom * animScale
                            scaleY = (if (project.flipV) -1f else 1f) * (interpKf?.scale ?: 1f) * smoothPulse * trScale * project.videoZoom * animScale
                            alpha = (interpKf?.opacity ?: 1f) * trAlpha * animAlpha * (selectedClip?.opacity ?: 1f)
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

                    // Flash / Fade / Glitch Cut Overlay at Split Point
                    when (trType) {
                        TransitionType.FLASH, TransitionType.FADE_WHITE -> if (trStrength > 0.05f) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = (trStrength * 0.88f).coerceIn(0f, 0.88f))))
                        }
                        TransitionType.FADE_BLACK -> if (trStrength > 0.05f) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = (trStrength * 0.92f).coerceIn(0f, 0.92f))))
                        }
                        TransitionType.GLITCH, TransitionType.RGB_GLITCH, TransitionType.STATIC_GLITCH -> if (trStrength > 0.05f) {
                            val tintCol = if (trType == TransitionType.RGB_GLITCH) Color(0xFFFF2E93) else Color(0xFF00F5FF)
                            Box(modifier = Modifier.fillMaxSize().background(tintCol.copy(alpha = trStrength * 0.24f)))
                        }
                        else -> Unit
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

                    // Live Zoom & Rotation HUD pill relocated to transport bar so preview stays unobstructed
                }
            }
        }

        // Sleek Transport + Keyframe Diamond + Fullscreen Bar
        val hasCustomTransform = kotlin.math.abs(project.videoZoom - 1f) > 0.02f ||
            kotlin.math.abs(project.rotationDeg) > 0.5f ||
            kotlin.math.abs(project.videoPanX) > 0.02f ||
            kotlin.math.abs(project.videoPanY) > 0.02f
        val kfAtPlayhead = project.keyframes.firstOrNull { kotlin.math.abs(it.timeMs - playheadMs) < 250L }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(InShotPanelBg)
                .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "${formatTimecode(playheadMs).substringBefore('.')} / ${formatTimecode(project.totalDurationMs).substringBefore('.')}",
                style = MonoTimecodeStyle,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false
            )
            if (!isFullscreen) {
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("video_undo_btn")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("video_redo_btn")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            // Center Yellow Play/Pause Button
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("video_play_pause_btn")
            ) {
                Surface(
                    shape = CircleShape,
                    color = InShotYellow,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (hasCustomTransform) {
                val normDeg = (((project.rotationDeg + 180f) % 360f + 360f) % 360f - 180f).roundToInt()
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = InShotCardBg,
                    border = BorderStroke(1.dp, InShotYellow.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onResetVideoTransform)
                        .testTag("video_transform_hud_reset")
                ) {
                    Text(
                        text = "${"%.1f".format(project.videoZoom)}× ${normDeg}° ↺",
                        style = MaterialTheme.typography.labelSmall,
                        color = InShotYellow,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                }
            }
            // Keyframe Diamond Toggle (Yellow when active at playhead!)
            IconButton(
                onClick = {
                    if (kfAtPlayhead != null) onRemoveKeyframe(kfAtPlayhead.id)
                    else onAddKeyframe()
                },
                modifier = Modifier.testTag("video_keyframe_diamond_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = if (kfAtPlayhead != null) "Remove keyframe" else "Add keyframe",
                    tint = if (kfAtPlayhead != null) InShotYellow else Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(19.dp)
                )
            }
            // One-tap Fit / Fill / Stretch pill
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (project.videoFitMode == VideoFitMode.STRETCH) InShotYellow.copy(alpha = 0.2f) else InShotCardBg,
                border = BorderStroke(
                    1.dp,
                    if (project.videoFitMode == VideoFitMode.STRETCH) InShotYellow else Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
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
                Text(
                    text = project.videoFitMode.label.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (project.videoFitMode == VideoFitMode.STRETCH) InShotYellow else Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
            // Fullscreen preview toggle
            IconButton(
                onClick = { isFullscreen = !isFullscreen },
                modifier = Modifier.testTag("video_fullscreen_btn")
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen preview",
                    tint = if (isFullscreen) InShotYellow else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        if (!isFullscreen) {
            // InShot Horizontal Icon + Label Tool Dock ABOVE the timeline
            val captureCurrentFrame: () -> Unit = {
                val uriStr = selectedClip?.uriString
                if (uriStr.isNullOrBlank()) {
                    Toast.makeText(context, "Import a video clip first to capture a frame", Toast.LENGTH_SHORT).show()
                } else {
                    uiScope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            val mmr = MediaMetadataRetriever()
                            try {
                                mmr.setDataSource(context, Uri.parse(uriStr))
                                val bmp = mmr.getFrameAtTime(playheadMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                    ?: return@withContext false
                                val values = ContentValues().apply {
                                    put(MediaStore.Images.Media.DISPLAY_NAME, "Vreniq_Frame_${System.currentTimeMillis()}.jpg")
                                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Vreniq")
                                }
                                val outUri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                                    ?: return@withContext false
                                context.contentResolver.openOutputStream(outUri)?.use { os ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 95, os)
                                }
                                true
                            } catch (_: Exception) {
                                false
                            } finally {
                                runCatching { mmr.release() }
                            }
                        }
                        Toast.makeText(
                            context,
                            if (ok) "Frame captured to Pictures/Vreniq!" else "Could not capture frame",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InShotPanelBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                VideoTool.entries.forEach { tool ->
                    val selected = activeTool == tool && transitionTargetId == null
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) InShotYellow.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable {
                                transitionTargetId = null
                                activeTool = tool
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("video_tool_${tool.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = tool.label,
                            tint = if (selected) InShotYellow else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = tool.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) InShotYellow else Color.White.copy(alpha = 0.72f),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
                // One-tap InShot quick clip actions right in the dock
                QuickDockAction(Icons.Rounded.SwapVert, "Switch", "video_quick_switch_pip") {
                    selectedClip?.let { onSwitchClipToPip(it.id) }
                }
                QuickDockAction(Icons.Rounded.FolderOpen, "Replace", "video_quick_replace") {
                    replaceClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                }
                QuickDockAction(Icons.Rounded.CameraAlt, "Capture", "video_quick_capture", captureCurrentFrame)
                QuickDockAction(Icons.Rounded.ContentCut, "Split", "video_quick_split") {
                    selectedClip?.let { onSplitClip(it.id) }
                }
                QuickDockAction(Icons.Rounded.AcUnit, "Freeze", "video_quick_freeze") {
                    selectedClip?.let { onFreezeFrame(it.id) }
                }
            }

            // Transition Picker Overlay (replaces inspector cleanly when tapping white square pill)
            val editingTransitionClip = transitionTargetId?.let { id -> project.clips.firstOrNull { it.id == id } }
            if (editingTransitionClip != null) {
                InShotTransitionPanel(
                    clipId = editingTransitionClip.id,
                    initialType = editingTransitionClip.transitionAfter,
                    initialDurationMs = editingTransitionClip.transitionDurationMs,
                    onApply = { id, t, dur -> onClipTransitionWithDuration(id, t, dur) },
                    onApplyAll = { t, dur ->
                        onApplyTransitionAll(t, dur)
                        transitionTargetId = null
                    },
                    onCancel = { transitionTargetId = null }
                )
            } else {

        // Active Tool Inspector Panel
        Surface(
            color = InShotPanelBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    when (activeTool) {
                        VideoTool.PIP,
                        VideoTool.FX,
                        VideoTool.ANIMATION,
                        VideoTool.FILTERS,
                        VideoTool.ADJUST,
                        VideoTool.STICKERS,
                        VideoTool.TEXT,
                        VideoTool.RETOUCH,
                        VideoTool.CROP,
                        VideoTool.DOODLE,
                        VideoTool.SPEED -> 200.dp
                        VideoTool.EDIT -> 100.dp
                        else -> 132.dp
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
                    onRemovePip = onRemovePip,
                    onSwitchToMain = onSwitchPipToMain
                )

                VideoTool.FX -> InShotEffectPickerPanel(
                    activeFx = project.videoFx,
                    intensity = project.videoFxIntensity,
                    onSelectFx = onVideoFx,
                    onIntensityChange = onVideoFxIntensity
                )

                VideoTool.ANIMATION -> InShotAnimationPanel(
                    clip = selectedClip,
                    onUpdateClipAnimation = onUpdateClipAnimation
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

                VideoTool.FILTERS -> InShotFilterPanel(
                    selectedFilterId = project.filterId,
                    filterStrength = project.filterStrength,
                    onSelectFilter = onFilterSelect,
                    onStrengthChange = onFilterStrength
                )

                VideoTool.ADJUST -> InShotAdjustPanel(
                    adjustments = project.adjustments,
                    onChange = onAdjustChange
                )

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

                VideoTool.SPEED -> InShotSpeedPanel(
                    clip = selectedClip,
                    totalProjectDurationMs = project.totalDurationMs,
                    speedCurve = project.speedCurve,
                    audioDucking = project.audioDucking,
                    onClipSpeed = onClipSpeed,
                    onApplySpeedAll = onApplySpeedAll,
                    onToggleSmoothSlowMo = onToggleSmoothSlowMo,
                    onReverseToggle = onClipReverseToggle,
                    onSpeedCurve = onSpeedCurve,
                    onToggleDucking = onToggleProjectDucking,
                    onExportReversedMp4 = onExportReversedMp4,
                    onExportSmoothSlowMoMp4 = onExportSmoothSlowMoMp4
                )

                VideoTool.VOLUME -> Column(
                    modifier = Modifier.fillMaxSize().background(InShotPanelBg).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val clip = selectedClip
                    val vol = clip?.volume ?: 1f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Clip Volume", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${(if (clip?.muted == true) 0 else (vol * 100).roundToInt())}%", color = InShotYellow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { clip?.let { onToggleClipMute(it.id) } }) {
                                Icon(
                                    if (clip?.muted == true) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    "Toggle mute",
                                    tint = InShotYellow
                                )
                            }
                        }
                    }
                    Slider(
                        value = if (clip?.muted == true) 0f else vol,
                        onValueChange = { v -> clip?.let { onClipVolume(it.id, v) } },
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(
                            thumbColor = InShotYellow,
                            activeTrackColor = InShotYellow,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Drag above 100% to boost quiet clips up to 200%.", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
                }

                VideoTool.OPACITY -> Column(
                    modifier = Modifier.fillMaxSize().background(InShotPanelBg).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val clip = selectedClip
                    val op = clip?.opacity ?: 1f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Clip Opacity", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${(op * 100).roundToInt()}%", color = InShotYellow, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = op,
                        onValueChange = { v -> clip?.let { onClipOpacity(it.id, v) } },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = InShotYellow,
                            activeTrackColor = InShotYellow,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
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
            } // end inspector Surface
            } // end inspector when (transitionTargetId == null)

            // Multi-Track Timeline anchored at bottom with coral '+' & Mute Clip
            VideoTimelineBar(
                project = project,
                selectedClipId = selectedClip?.id,
                activeTransitionClipId = transitionTargetId,
                playheadMs = playheadMs,
                onSelectClip = { selectedClipId = it },
                onAddClipClick = {
                    mainClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                onToggleMuteAllClips = onToggleMuteAllClips,
                onSwapClip = onSwapClip,
                onTrimClip = onTrimClip,
                onTransitionClick = { id ->
                    transitionTargetId = if (transitionTargetId == id) null else id
                },
                onSeek = { ms ->
                    onSeek(ms)
                    exoPlayer?.seekTo(ms)
                },
                modifier = Modifier.navigationBarsPadding()
            )
        } // end if (!isFullscreen)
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

    if (showInShotExportDialog) {
        InShotExportDialog(
            durationMs = project.totalDurationMs.coerceAtLeast(1000L),
            initialConfig = project.exportConfig,
            onDismiss = { showInShotExportDialog = false },
            onExport = { cfg ->
                onUpdateExportConfig(cfg)
                showInShotExportDialog = false
                onExportClick()
            }
        )
    }

    if (showExitDraftDialog) {
        InShotExitDraftDialog(
            onSaveDraft = {
                onSaveDraft()
                showExitDraftDialog = false
                onBack()
            },
            onDiscard = {
                showExitDraftDialog = false
                onBack()
            },
            onDismiss = { showExitDraftDialog = false }
        )
    }

    if (showHelpDialog) {
        InShotEditorHelpDialog(onDismiss = { showHelpDialog = false })
    }
}

@Composable
private fun QuickDockAction(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = InShotYellow.copy(alpha = 0.92f),
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1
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
