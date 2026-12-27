package com.example.ui.photo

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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.data.VideoFitMode
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import kotlin.math.roundToInt
import com.example.data.AspectRatioPreset
import com.example.data.BeautyRetouch
import com.example.data.CanvasStyle
import com.example.data.ColorAdjustments
import com.example.data.DoodleStroke
import com.example.data.HslAdjustment
import com.example.data.MaskShape
import com.example.data.StickerOverlay
import com.example.data.StudioProject
import com.example.data.TextFontStyle
import com.example.data.TextOverlay
import com.example.data.canvasGradientPalettes
import com.example.media.ColorGradingEngine
import com.example.ui.components.AiBadgeChip
import com.example.ui.components.AnimatedStickerStageItem
import com.example.ui.components.AnimatedTextStageItem
import com.example.ui.components.BeautyRetouchPanel
import com.example.ui.components.BeforeAfterPreview
import com.example.ui.components.DoodleMosaicStageOverlay
import com.example.ui.components.DoodleToolPanel
import com.example.ui.components.FilterSwatchStrip
import com.example.ui.components.FreehandCropPanel
import com.example.ui.components.HslColorMixerPanel
import com.example.ui.components.StickerPickerPanel
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.TextStylePickerPanel
import com.example.viewmodel.AiUiState

private enum class PhotoTool(val label: String, val icon: ImageVector) {
    FILTERS("Filters", Icons.Rounded.FilterVintage),
    ADJUST("Adjust", Icons.Rounded.Tune),
    HSL("HSL", Icons.Rounded.ColorLens),
    RETOUCH("Retouch", Icons.Rounded.FaceRetouchingNatural),
    CROP("Crop", Icons.Rounded.Crop),
    TRANSFORM("Mask", Icons.Rounded.CropRotate),
    CANVAS("Canvas", Icons.Rounded.AspectRatio),
    DOODLE("Draw", Icons.Rounded.Brush),
    STICKERS("Stickers", Icons.Rounded.EmojiEmotions),
    TEXT("Text", Icons.Rounded.TextFields),
    AI("AI", Icons.Rounded.AutoAwesome)
}

@Composable
fun PhotoStudioScreen(
    project: StudioProject,
    aiState: AiUiState,
    onPickPhoto: (Uri) -> Unit,
    onFilterSelect: (String) -> Unit,
    onFilterStrength: (Float) -> Unit,
    onAdjustChange: (ColorAdjustments) -> Unit,
    onResetAdjust: () -> Unit,
    onAspectRatio: (AspectRatioPreset) -> Unit,
    onCanvasStyle: (CanvasStyle) -> Unit,
    onCanvasColor: (String) -> Unit,
    onCanvasBlur: (Float) -> Unit = {},
    onCanvasGradient: (Int) -> Unit = {},
    onTopFadeMask: (Float) -> Unit = {},
    onBottomFadeMask: (Float) -> Unit = {},
    onFadeMaskColor: (String) -> Unit = {},
    onCanvasPadding: (Float) -> Unit,
    onCanvasCorner: (Float) -> Unit,
    onAddText: (String) -> Unit,
    onAddTextItem: (TextOverlay) -> Unit = { onAddText(it.text) },
    onUpdateText: (String, (TextOverlay) -> TextOverlay) -> Unit = { _, _ -> },
    onRemoveText: (String) -> Unit,
    onAddSticker: (String) -> Unit = {},
    onAddStickerItem: (StickerOverlay) -> Unit = { onAddSticker(it.emoji) },
    onUpdateSticker: (String, (StickerOverlay) -> StickerOverlay) -> Unit = { _, _ -> },
    onRemoveSticker: (String) -> Unit = {},
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onRotate90: () -> Unit = {},
    onFlipH: () -> Unit = {},
    onFlipV: () -> Unit = {},
    onFitMode: (VideoFitMode) -> Unit = {},
    onZoom: (Float) -> Unit = {},
    onPan: (Float, Float) -> Unit = { _, _ -> },
    onRotation: (Float) -> Unit = {},
    onTransformGesture: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onResetTransform: () -> Unit = {},
    onMaskShape: (MaskShape) -> Unit = {},
    onToggleBgRemoved: () -> Unit = {},
    onAddDoodle: (DoodleStroke) -> Unit = {},
    onUndoDoodle: () -> Unit = {},
    onClearDoodles: () -> Unit = {},
    onHslChange: (HslAdjustment) -> Unit = {},
    onRetouchChange: (BeautyRetouch) -> Unit = {},
    onBgReplace: (Uri?) -> Unit = {},
    onCropBounds: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onOpenCollage: () -> Unit = {},
    onOpenMagicEraser: () -> Unit = {},
    onOpenBatchExport: () -> Unit = {},
    onCopyGrade: () -> Unit = {},
    onPasteGrade: () -> Unit = {},
    hasCopiedGrade: Boolean = false,
    onRunAiEnhance: () -> Unit,
    onExportClick: () -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeTool by remember { mutableStateOf(PhotoTool.FILTERS) }
    var compareEnabled by remember { mutableStateOf(false) }
    var stageW by remember { mutableFloatStateOf(1f) }
    var stageH by remember { mutableFloatStateOf(1f) }
    var selectedStickerId by remember { mutableStateOf<String?>(null) }
    var selectedTextId by remember { mutableStateOf<String?>(null) }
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
    val latestOnTransform by rememberUpdatedState(onTransformGesture)

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickPhoto(uri) }

    val mergedAdjust = remember(project.adjustments, project.retouch, project.hsl) {
        project.adjustments.copy(
            brightness = (project.adjustments.brightness + project.retouch.brighten * 0.16f).coerceIn(-0.6f, 0.6f),
            warmth = (project.adjustments.warmth + project.retouch.warmSkin * 0.18f + project.hsl.yellows * 0.1f).coerceIn(-0.6f, 0.6f),
            saturation = (project.adjustments.saturation + (project.hsl.reds + project.hsl.greens + project.hsl.blues + project.hsl.magentas) * 0.08f).coerceIn(0f, 2f),
            contrast = (project.adjustments.contrast + project.retouch.clarity * 0.2f - project.retouch.smooth * 0.08f).coerceIn(0.5f, 1.9f)
        )
    }

    val composeFilter = remember(project.filterId, project.filterStrength, mergedAdjust) {
        ColorGradingEngine.buildComposeColorFilter(project.filterId, project.filterStrength, mergedAdjust)
    }

    val canvasBgColor = try {
        Color(android.graphics.Color.parseColor(project.canvasColorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val darkBackdrop = Color(0xFF0E1015)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(darkBackdrop)
    ) {
        // Sleek 48dp Dark Studio Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF14171F))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("photo_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home", tint = Color.White)
            }
            Text(
                text = project.title.ifBlank { "Photo Studio" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.testTag("photo_import_btn")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Pick photo from gallery", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("photo_undo_btn")) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("photo_redo_btn")) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { compareEnabled = !compareEnabled }, modifier = Modifier.testTag("photo_compare_btn")) {
                Icon(
                    Icons.Rounded.Compare,
                    contentDescription = "Toggle before and after compare",
                    tint = if (compareEnabled) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = onExportClick,
                shape = RoundedCornerShape(99.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp).testTag("photo_export_btn")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
            }
        }

        // Maximized Dark Framed Photo Canvas Preview
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(darkBackdrop)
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
            Box(
                modifier = stageBoxSizeMod
                    .clip(RoundedCornerShape(project.canvasCornerDp.coerceAtLeast(0f).dp))
                    .background(canvasBgColor),
                contentAlignment = Alignment.Center
            ) {
                val liveBlurDp = (project.canvasBlurAmount.coerceIn(0f, 1f) * 42f).dp
                when (project.canvasStyle) {
                    CanvasStyle.BLUR -> {
                        if (!project.photoUriString.isNullOrBlank()) {
                            AsyncImage(
                                model = project.photoUriString,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().blur(liveBlurDp)
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.img_sample_portrait),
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
                    CanvasStyle.SOLID, CanvasStyle.NONE -> Unit
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(project.canvasPaddingDp.dp)
                        .clip(
                            when (project.maskShape) {
                                MaskShape.CIRCLE -> CircleShape
                                MaskShape.RECT -> RoundedCornerShape(36.dp)
                                else -> RoundedCornerShape(project.canvasCornerDp.dp)
                            }
                        )
                        .onSizeChanged {
                            stageW = it.width.toFloat().coerceAtLeast(1f)
                            stageH = it.height.toFloat().coerceAtLeast(1f)
                        }
                        .pointerInput(activeTool == PhotoTool.DOODLE, compareEnabled) {
                            if (activeTool == PhotoTool.DOODLE || compareEnabled) return@pointerInput
                            detectTransformGestures(panZoomLock = false) { _, pan, zoom, rotation ->
                                if (zoom == 1f && rotation == 0f && pan.x == 0f && pan.y == 0f) return@detectTransformGestures
                                val newZoom = (latestZoom * zoom).coerceIn(0.35f, 4.0f)
                                val newPanX = (latestPanX + (pan.x / (latestStageW * 0.45f).coerceAtLeast(1f))).coerceIn(-1.5f, 1.5f)
                                val newPanY = (latestPanY + (pan.y / (latestStageH * 0.45f).coerceAtLeast(1f))).coerceIn(-1.5f, 1.5f)
                                val rawRot = latestRot + rotation
                                val normRot = ((rawRot + 180f) % 360f + 360f) % 360f - 180f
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
                    // Optional custom background replacement photo behind the foreground photo
                    if (!project.bgReplaceUriString.isNullOrBlank()) {
                        AsyncImage(
                            model = Uri.parse(project.bgReplaceUriString),
                            contentDescription = "Replaced background",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    val cropZoomX = (1f / (project.cropRight - project.cropLeft).coerceIn(0.25f, 1f)).coerceAtMost(2.5f)
                    val cropZoomY = (1f / (project.cropBottom - project.cropTop).coerceIn(0.25f, 1f)).coerceAtMost(2.5f)
                    val cropScale = maxOf(cropZoomX, cropZoomY)
                    val targetContentScale = when (project.videoFitMode) {
                        VideoFitMode.FIT -> ContentScale.Fit
                        VideoFitMode.FILL -> ContentScale.Crop
                        VideoFitMode.STRETCH -> ContentScale.FillBounds
                    }

                    BeforeAfterPreview(
                        imageUri = project.photoUriString,
                        fallbackResId = R.drawable.img_sample_portrait,
                        colorFilter = composeFilter,
                        vignetteStrength = project.adjustments.vignette,
                        compareEnabled = compareEnabled,
                        contentScale = targetContentScale,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = project.rotationDeg
                                scaleX = (if (project.flipH) -1f else 1f) * cropScale * project.videoZoom
                                scaleY = (if (project.flipV) -1f else 1f) * cropScale * project.videoZoom
                                translationX = ((0.5f - (project.cropLeft + project.cropRight) / 2f) * stageW * cropScale * 0.6f) + project.videoPanX * stageW * 0.45f
                                translationY = ((0.5f - (project.cropTop + project.cropBottom) / 2f) * stageH * cropScale * 0.6f) + project.videoPanY * stageH * 0.45f
                                alpha = if (project.bgRemoved || !project.bgReplaceUriString.isNullOrBlank()) 0.90f else 1f
                            }
                    )

                    // Soft Top / Bottom Linear Fade Mask Overlay (WYSIWYG with exported photo)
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

                    // Interactive Doodle & Mosaic Privacy Blur Brush
                    DoodleMosaicStageOverlay(
                        strokes = project.doodles,
                        drawingEnabled = activeTool == PhotoTool.DOODLE,
                        isMosaicBrush = doodleMosaic,
                        brushColorHex = doodleColorHex,
                        brushWidthDp = doodleWidthDp,
                        stageW = stageW,
                        stageH = stageH,
                        onAddStroke = onAddDoodle
                    )

                    if (project.bgRemoved || !project.bgReplaceUriString.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                        ) {
                            Text(
                                if (!project.bgReplaceUriString.isNullOrBlank()) "BG REPLACED" else "BG CUTOUT ON",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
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
                                .clickable(onClick = onResetTransform)
                                .testTag("photo_transform_hud_reset")
                        ) {
                            Text(
                                text = "${"%.2f".format(project.videoZoom)}× • ${if (normDeg > 0) "+" else ""}${normDeg}°  ↺",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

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
                                activeTool = PhotoTool.STICKERS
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
                                activeTool = PhotoTool.TEXT
                            },
                            onUpdate = { transform -> onUpdateText(ov.id, transform) }
                        )
                    }
                }
            }
        }

        // Compact Secondary Quick-Actions Strip below canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF14171F))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = onResetAdjust, modifier = Modifier.testTag("photo_reset_btn")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset photo adjustments", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpenCollage, modifier = Modifier.testTag("photo_collage_btn")) {
                Icon(Icons.Rounded.GridView, contentDescription = "Open photo collage maker", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpenMagicEraser, modifier = Modifier.testTag("photo_magic_eraser_btn")) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Magic object eraser", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpenBatchExport, modifier = Modifier.testTag("photo_batch_export_btn")) {
                Icon(Icons.Rounded.Collections, contentDescription = "Batch export multiple photos", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onCopyGrade, modifier = Modifier.testTag("photo_copy_look_btn")) {
                Icon(Icons.Rounded.Palette, contentDescription = "Copy color look", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
            if (hasCopiedGrade) {
                IconButton(onClick = onPasteGrade, modifier = Modifier.testTag("photo_paste_look_btn")) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste color look", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Active Inspector Drawer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    when (activeTool) {
                        PhotoTool.STICKERS,
                        PhotoTool.TEXT,
                        PhotoTool.DOODLE,
                        PhotoTool.RETOUCH,
                        PhotoTool.CROP,
                        PhotoTool.TRANSFORM,
                        PhotoTool.CANVAS,
                        PhotoTool.HSL -> 192.dp
                        else -> 150.dp
                    }
                )
        ) {
            when (activeTool) {
                PhotoTool.HSL -> HslColorMixerPanel(
                    hsl = project.hsl,
                    onChange = onHslChange
                )

                PhotoTool.RETOUCH -> BeautyRetouchPanel(
                    retouch = project.retouch,
                    onChange = onRetouchChange,
                    bgReplaceUri = project.bgReplaceUriString,
                    onPickBgReplace = onBgReplace
                )

                PhotoTool.CROP -> FreehandCropPanel(
                    left = project.cropLeft,
                    top = project.cropTop,
                    right = project.cropRight,
                    bottom = project.cropBottom,
                    onChange = onCropBounds
                )

                PhotoTool.DOODLE -> DoodleToolPanel(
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

                PhotoTool.FILTERS -> Column(
                    modifier = Modifier.fillMaxSize().padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterSwatchStrip(
                        previewUri = project.photoUriString,
                        fallbackResId = R.drawable.img_sample_portrait,
                        selectedFilterId = project.filterId,
                        onSelect = onFilterSelect
                    )
                    StudioSliderRow(
                        label = "Filter Strength",
                        value = project.filterStrength,
                        valueRange = 0f..1f,
                        valueLabel = "${(project.filterStrength * 100).toInt()}%",
                        onValueChange = onFilterStrength,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                PhotoTool.ADJUST -> Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val adj = project.adjustments
                    StudioSliderRow("Brightness", adj.brightness, -0.5f..0.5f, "%+.2f".format(adj.brightness), { onAdjustChange(adj.copy(brightness = it)) })
                    StudioSliderRow("Contrast", adj.contrast, 0.5f..1.8f, "%.2f".format(adj.contrast), { onAdjustChange(adj.copy(contrast = it)) })
                    StudioSliderRow("Saturation", adj.saturation, 0f..2f, "%.2f".format(adj.saturation), { onAdjustChange(adj.copy(saturation = it)) })
                    StudioSliderRow("Exposure", adj.exposure, -1f..1f, "%+.2f EV".format(adj.exposure), { onAdjustChange(adj.copy(exposure = it)) })
                    StudioSliderRow("Warmth", adj.warmth, -0.5f..0.5f, "%+.2f".format(adj.warmth), { onAdjustChange(adj.copy(warmth = it)) })
                    StudioSliderRow("Tint", adj.tint, -0.5f..0.5f, "%+.2f".format(adj.tint), { onAdjustChange(adj.copy(tint = it)) })
                    StudioSliderRow("Sharpness", adj.sharpness, 0f..1f, "${(adj.sharpness * 100).toInt()}%", { onAdjustChange(adj.copy(sharpness = it)) })
                    StudioSliderRow("Vignette", adj.vignette, 0f..1f, "${(adj.vignette * 100).toInt()}%", { onAdjustChange(adj.copy(vignette = it)) })
                }

                PhotoTool.TRANSFORM -> Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Pinch with 2 fingers on photo to zoom, rotate & drag freely",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onRotate90, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Rotate90DegreesCw, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("90°")
                        }
                        FilterChip(selected = project.flipH, onClick = onFlipH, label = { Text("Flip H") })
                        FilterChip(selected = project.flipV, onClick = onFlipV, label = { Text("Flip V") })
                        OutlinedButton(onClick = onResetTransform, shape = RoundedCornerShape(12.dp)) {
                            Text("Reset")
                        }
                    }
                    StudioSliderRow(
                        label = "Zoom",
                        value = project.videoZoom,
                        valueRange = 0.35f..4.0f,
                        valueLabel = "${"%.2f".format(project.videoZoom)}×",
                        onValueChange = onZoom
                    )
                    val displayDeg = (((project.rotationDeg + 180f) % 360f + 360f) % 360f - 180f)
                    StudioSliderRow(
                        label = "Rotate",
                        value = displayDeg,
                        valueRange = -180f..180f,
                        valueLabel = "${displayDeg.roundToInt()}°",
                        onValueChange = onRotation
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaskShape.entries.forEach { m ->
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
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LayersClear, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text("Smart Background Remove", style = MaterialTheme.typography.titleSmall)
                        }
                        Switch(checked = project.bgRemoved, onCheckedChange = { onToggleBgRemoved() })
                    }
                }

                PhotoTool.STICKERS -> StickerPickerPanel(
                    stickers = project.stickers,
                    selectedStickerId = selectedStickerId,
                    onSelectSticker = { selectedStickerId = it },
                    onAddSticker = onAddStickerItem,
                    onUpdateSticker = onUpdateSticker,
                    onRemoveSticker = onRemoveSticker
                )

                PhotoTool.CANVAS -> Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AspectRatioPreset.entries) { r ->
                            FilterChip(selected = project.aspectRatio == r, onClick = { onAspectRatio(r) }, label = { Text(r.label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoFitMode.entries.forEach { mode ->
                            FilterChip(
                                selected = project.videoFitMode == mode,
                                onClick = { onFitMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("photo_fit_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                    StudioSliderRow("Zoom", project.videoZoom, 0.35f..4.0f, "${"%.2f".format(project.videoZoom)}×", onZoom)
                    val canvasDeg = (((project.rotationDeg + 180f) % 360f + 360f) % 360f - 180f)
                    StudioSliderRow("Rotate", canvasDeg, -180f..180f, "${canvasDeg.roundToInt()}°", onRotation)
                    StudioSliderRow("Pan X", project.videoPanX, -1.5f..1.5f, "${(project.videoPanX * 100).toInt()}%", { onPan(it, project.videoPanY) })
                    StudioSliderRow("Pan Y", project.videoPanY, -1.5f..1.5f, "${(project.videoPanY * 100).toInt()}%", { onPan(project.videoPanX, it) })
                    StudioSliderRow("Top Fade", project.topFadeMask, 0f..1f, "${(project.topFadeMask * 100).toInt()}%", onTopFadeMask)
                    StudioSliderRow("Bottom Fade", project.bottomFadeMask, 0f..1f, "${(project.bottomFadeMask * 100).toInt()}%", onBottomFadeMask)
                    StudioSliderRow("Frame Padding", project.canvasPaddingDp, 0f..36f, "${project.canvasPaddingDp.toInt()} dp", onCanvasPadding)
                    StudioSliderRow("Corner Radius", project.canvasCornerDp, 0f..36f, "${project.canvasCornerDp.toInt()} dp", onCanvasCorner)
                }

                PhotoTool.AI -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        AiBadgeChip(
                            label = "Auto AI Enhance",
                            loading = aiState is AiUiState.Loading,
                            onClick = {
                                compareEnabled = true
                                onRunAiEnhance()
                            }
                        )
                        FilterChip(
                            selected = compareEnabled,
                            onClick = { compareEnabled = !compareEnabled },
                            label = { Text("Compare") }
                        )
                    }
                    when (aiState) {
                        is AiUiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        is AiUiState.Success -> Text(aiState.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        is AiUiState.Error -> Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        else -> Text(
                            project.aiSummary ?: "Vreniq AI inspects lighting, skin tones, sharpness, and noise to build a custom enhancement recipe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PhotoTool.TEXT -> TextStylePickerPanel(
                    overlays = project.textOverlays,
                    selectedTextId = selectedTextId,
                    onSelectText = { selectedTextId = it },
                    onAddText = onAddTextItem,
                    onUpdateText = onUpdateText,
                    onRemoveText = onRemoveText
                )
            }
        }

        // Photo Tool Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            PhotoTool.entries.forEach { tool ->
                val sel = tool == activeTool
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable { activeTool = tool }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("photo_tool_${tool.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(tool.icon, contentDescription = tool.label, tint = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text(tool.label, style = MaterialTheme.typography.labelMedium, color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
