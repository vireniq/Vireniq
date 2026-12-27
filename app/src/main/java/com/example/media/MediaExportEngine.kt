package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaCodecList
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Contrast
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.ExportConfig
import com.example.data.StudioProject
import com.example.data.VideoFitMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.resume
import kotlin.math.pow

data class DeviceEncoderCaps(
    val supports4K: Boolean,
    val supports2K: Boolean,
    val supportsHevc: Boolean,
    val maxSupportedLabel: String
)

object MediaExportEngine {

    fun inspectHardwareCaps(): DeviceEncoderCaps {
        return try {
            val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            var max4k = false
            var max2k = false
            var hevc = false
            for (info in codecs) {
                if (!info.isEncoder) continue
                for (type in info.supportedTypes) {
                    if (type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)) {
                        hevc = true
                    }
                    if (type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) ||
                        type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)
                    ) {
                        val caps = info.getCapabilitiesForType(type).videoCapabilities ?: continue
                        if (caps.isSizeSupported(3840, 2160) || caps.isSizeSupported(2160, 3840)) {
                            max4k = true
                        }
                        if (caps.isSizeSupported(2560, 1440) || caps.isSizeSupported(1440, 2560)) {
                            max2k = true
                        }
                    }
                }
            }
            DeviceEncoderCaps(
                supports4K = max4k,
                supports2K = max2k || max4k,
                supportsHevc = hevc,
                maxSupportedLabel = when {
                    max4k -> "4K UHD"
                    max2k -> "2K QHD"
                    else -> "1080p Full HD"
                }
            )
        } catch (_: Exception) {
            DeviceEncoderCaps(false, false, false, "1080p Full HD")
        }
    }

    /**
     * Extracts a single freeze-frame bitmap from a video URI at the specified playhead timestamp.
     */
    suspend fun extractFreezeFrame(context: Context, videoUri: Uri, timeMs: Long): Result<Uri> =
        withContext(Dispatchers.IO) {
            val mmr = android.media.MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, videoUri)
                val bmp = mmr.getFrameAtTime(timeMs.coerceAtLeast(0L) * 1000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@withContext Result.failure(IllegalStateException("Could not grab frame at current playhead."))
                val dir = File(context.filesDir, "captures").apply { mkdirs() }
                val file = File(dir, "Vreniq_Freeze_${System.currentTimeMillis()}.jpg")
                java.io.FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, 94, it) }
                Result.success(Uri.fromFile(file))
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { mmr.release() } catch (_: Exception) {}
            }
        }

    /**
     * Real Media3 Transformer multi-clip Composition export pipeline with:
     * - Multiple video clip concatenation + trimming
     * - Resolution scaling (720p/1080p/2K/4K via Presentation)
     * - FPS targeting (FrameDropEffect)
     * - Color grading, RGB gain, stabilization crop, rotation/flip
     * - Parallel audio track mixing when real audio URIs exist
     * - Optional text overlays, emoji stickers, and removable watermark (BitmapOverlay)
     * - Bitrate Mbps targeting & H.264/HEVC codec selection
     */
    @OptIn(UnstableApi::class)
    suspend fun exportVideo(
        context: Context,
        project: StudioProject,
        config: ExportConfig,
        onProgress: (Float) -> Unit
    ): Result<Uri> {
        val mainClips = project.clips.filter { it.layerTrack == 0 && !it.uriString.isNullOrBlank() }
        if (mainClips.isEmpty()) {
            return Result.failure(IllegalStateException("Import at least one video clip before exporting an MP4."))
        }

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "Vreniq_${System.currentTimeMillis()}.mp4")
        val mime = if (config.codec == "HEVC") MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264

        val targetHeight = when (config.resolution) {
            "720p" -> 720
            "2K" -> 1440
            "4K" -> 2160
            else -> 1080
        }
        val targetWidth = ((targetHeight * project.aspectRatio.ratio.coerceIn(0.45f, 2.2f)).toInt() and 0xFFFE).coerceAtLeast(360)
        val evenTargetHeight = (targetHeight and 0xFFFE).coerceAtLeast(360)

        val gradedAdj = project.adjustments.copy(
            brightness = (project.adjustments.brightness + project.retouch.brighten * 0.22f).coerceIn(-1f, 1f),
            warmth = (project.adjustments.warmth + project.retouch.warmSkin * 0.2f + (project.hsl.reds + project.hsl.yellows) * 0.1f - project.hsl.blues * 0.1f).coerceIn(-1f, 1f),
            contrast = (project.adjustments.contrast + project.retouch.clarity * 0.2f - project.retouch.smooth * 0.08f).coerceIn(0.4f, 2.2f),
            saturation = (project.adjustments.saturation + (project.hsl.reds + project.hsl.greens + project.hsl.blues + project.hsl.magentas) * 0.1f).coerceIn(0f, 2.5f)
        )
        val combinedAdj = ColorGradingEngine.combine(project.filterId, project.filterStrength, gradedAdj)
        val baseVideoEffects = mutableListOf<Effect>()

        val presentationLayout = when (project.videoFitMode) {
            VideoFitMode.FIT -> Presentation.LAYOUT_SCALE_TO_FIT
            VideoFitMode.FILL -> Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            VideoFitMode.STRETCH -> Presentation.LAYOUT_STRETCH_TO_FIT
        }
        baseVideoEffects += Presentation.createForWidthAndHeight(targetWidth, evenTargetHeight, presentationLayout)

        if (config.fps in listOf(24, 30, 60)) {
            baseVideoEffects += FrameDropEffect.createDefaultFrameDropEffect(config.fps.toFloat())
        }

        val contrastDelta = (combinedAdj.contrast - 1f).coerceIn(-0.9f, 0.9f)
        if (kotlin.math.abs(contrastDelta) > 0.02f) {
            baseVideoEffects += Contrast(contrastDelta)
        }

        val satAdj = ((combinedAdj.saturation - 1f) * 100f).coerceIn(-100f, 100f)
        val lightAdj = (combinedAdj.brightness * 55f).coerceIn(-100f, 100f)
        val hueDeg = (combinedAdj.hue * 45f).coerceIn(-180f, 180f)
        if (kotlin.math.abs(satAdj) > 2f || kotlin.math.abs(lightAdj) > 2f || kotlin.math.abs(hueDeg) > 1f) {
            baseVideoEffects += HslAdjustment.Builder()
                .adjustHue(hueDeg)
                .adjustSaturation(satAdj)
                .adjustLightness(lightAdj)
                .build()
        }

        val evScale = 2.0.pow(combinedAdj.exposure.toDouble()).toFloat()
        val rScale = (evScale * (1f + combinedAdj.warmth * 0.25f)).coerceIn(0.4f, 2f)
        val gScale = (evScale * (1f - combinedAdj.tint * 0.18f)).coerceIn(0.4f, 2f)
        val bScale = (evScale * (1f - combinedAdj.warmth * 0.25f)).coerceIn(0.4f, 2f)
        if (kotlin.math.abs(rScale - 1f) > 0.02f || kotlin.math.abs(gScale - 1f) > 0.02f || kotlin.math.abs(bScale - 1f) > 0.02f) {
            baseVideoEffects += RgbAdjustment.Builder()
                .setRedScale(rScale)
                .setGreenScale(gScale)
                .setBlueScale(bScale)
                .build()
        }

        var canvasCutoutRect: android.graphics.RectF? = null
        var canvasBlurSource: Bitmap? = null
        val needsCutout = project.videoFitMode == VideoFitMode.FIT ||
            project.canvasPaddingDp > 0.5f ||
            project.canvasCornerDp > 0.5f ||
            project.maskShape != com.example.data.MaskShape.NONE ||
            !project.bgReplaceUriString.isNullOrBlank()
        if (needsCutout) {
            val firstUri = mainClips.firstOrNull()?.uriString?.let { Uri.parse(it) }
            if (firstUri != null) {
                val mmr = android.media.MediaMetadataRetriever()
                try {
                    mmr.setDataSource(context, firstUri)
                    val vw = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toFloatOrNull() ?: 0f
                    val vh = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toFloatOrNull() ?: 0f
                    val vRot = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    val effW = if (vRot == 90 || vRot == 270) vh else vw
                    val effH = if (vRot == 90 || vRot == 270) vw else vh
                    if (effW > 0f && effH > 0f) {
                        val padPx = (project.canvasPaddingDp / 180f) * minOf(targetWidth, evenTargetHeight)
                        val availW = (targetWidth - padPx * 2f).coerceAtLeast(16f)
                        val availH = (evenTargetHeight - padPx * 2f).coerceAtLeast(16f)
                        val scale = minOf(availW / effW, availH / effH)
                        val drawW = effW * scale
                        val drawH = effH * scale
                        val left = (targetWidth - drawW) / 2f
                        val top = (evenTargetHeight - drawH) / 2f
                        canvasCutoutRect = android.graphics.RectF(left, top, left + drawW, top + drawH)
                    }
                    if (project.canvasStyle == com.example.data.CanvasStyle.BLUR) {
                        canvasBlurSource = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            mmr.getScaledFrameAtTime(500_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 320)
                        } else {
                            mmr.getFrameAtTime(500_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    runCatching { mmr.release() }
                }
            }
        }

        val overlayClipPips = project.clips
            .filter { it.layerTrack == 1 && !it.uriString.isNullOrBlank() }
            .map { ovClip ->
                com.example.data.PipOverlayItem(
                    id = ovClip.id,
                    label = ovClip.label,
                    uriString = ovClip.uriString,
                    isVideo = !ovClip.frozen,
                    posX = 0.5f,
                    posY = 0.5f,
                    scale = 0.55f,
                    opacity = ovClip.opacity,
                    maskShape = com.example.data.PipMaskShape.ROUNDED
                )
            }
        val overlayEffect = CanvasRenderEngine.buildOverlayBitmap(
            width = targetWidth,
            height = evenTargetHeight,
            textOverlays = project.textOverlays,
            stickers = project.stickers,
            includeWatermark = config.includeWatermark,
            doodles = project.doodles,
            context = context,
            pips = project.pips + overlayClipPips,
            videoFx = project.videoFx,
            videoFxIntensity = project.videoFxIntensity,
            customWatermarkText = config.customWatermarkText,
            topFadeMask = project.topFadeMask,
            bottomFadeMask = project.bottomFadeMask,
            fadeMaskColorHex = project.fadeMaskColorHex,
            canvasCutoutRect = canvasCutoutRect,
            canvasStyle = project.canvasStyle,
            canvasColorHex = project.canvasColorHex,
            canvasGradientIndex = project.canvasGradientIndex,
            canvasBlurAmount = project.canvasBlurAmount,
            canvasBlurSource = canvasBlurSource,
            bgReplaceUriString = project.bgReplaceUriString,
            canvasCornerDp = project.canvasCornerDp,
            maskShape = project.maskShape,
            vignette = combinedAdj.vignette
        )
        canvasBlurSource?.let { if (!it.isRecycled) it.recycle() }
        val stabZoom = when (project.stabilizeLevel) {
            1 -> 1.05f
            2 -> 1.10f
            3 -> 1.16f
            else -> 1f
        }

        val videoEditedItems = mainClips.map { clip ->
            val clipEffects = baseVideoEffects.toMutableList()
            val rot = -(clip.rotationDeg + project.rotationDeg)
            val totalZoom = (stabZoom * project.videoZoom.coerceIn(0.35f, 4.0f))
            val sx = totalZoom * (if (clip.flipH || project.flipH) -1f else 1f)
            val sy = totalZoom * (if (clip.flipV || project.flipV) -1f else 1f)
            if (kotlin.math.abs(totalZoom - 1f) > 0.01f || kotlin.math.abs(rot) > 0.1f || sx != 1f || sy != 1f) {
                clipEffects += ScaleAndRotateTransformation.Builder()
                    .setScale(sx, sy)
                    .setRotationDegrees(rot)
                    .build()
            }
            if (kotlin.math.abs(project.videoPanX) > 0.01f || kotlin.math.abs(project.videoPanY) > 0.01f) {
                val tx = (project.videoPanX * 0.9f).coerceIn(-1.5f, 1.5f)
                val ty = (-project.videoPanY * 0.9f).coerceIn(-1.5f, 1.5f)
                clipEffects += MatrixTransformation {
                    android.graphics.Matrix().apply { postTranslate(tx, ty) }
                }
            }
            if (overlayEffect != null) {
                clipEffects += OverlayEffect(
                    listOf(BitmapOverlay.createStaticBitmapOverlay(overlayEffect))
                )
            }
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.startMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.endMs.coerceAtLeast(clip.startMs + 500L))
                        .build()
                )
                .build()
            val clipProcessors = mutableListOf<AudioProcessor>()
            val clipSpeed = clip.speed.coerceIn(0.2f, 4.0f)
            if (kotlin.math.abs(clipSpeed - 1f) > 0.04f) {
                clipProcessors += SonicAudioProcessor().apply { setSpeed(clipSpeed) }
            }
            EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(clipProcessors, clipEffects))
                .setRemoveAudio(clip.muted)
                .build()
        }

        val videoSequence = EditedMediaItemSequence.Builder(videoEditedItems).build()
        val sequences = mutableListOf(videoSequence)

        val realAudioTracks = project.audioTracks.filter { !it.muted && !it.uriString.isNullOrBlank() }
        if (realAudioTracks.isNotEmpty()) {
            val audioItems = realAudioTracks.map { tr ->
                val item = MediaItem.Builder()
                    .setUri(Uri.parse(tr.uriString))
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(tr.trimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(tr.trimEndMs.coerceAtLeast(tr.trimStartMs + 500L))
                            .build()
                    )
                    .build()
                val processors = mutableListOf<AudioProcessor>()
                val pitch = (tr.voiceEffect.pitchMul * 2.0.pow(tr.pitchSemitones / 12.0).toFloat()).coerceIn(0.5f, 2f)
                val spd = (tr.voiceEffect.speedMul * tr.speed).coerceIn(0.5f, 2f)
                if (kotlin.math.abs(pitch - 1f) > 0.04f || kotlin.math.abs(spd - 1f) > 0.04f) {
                    processors += SonicAudioProcessor().apply {
                        setPitch(pitch)
                        setSpeed(spd)
                    }
                }
                EditedMediaItem.Builder(item)
                    .setEffects(Effects(processors, emptyList()))
                    .setRemoveVideo(true)
                    .build()
            }
            sequences += EditedMediaItemSequence.Builder(audioItems).build()
        }

        val composition = Composition.Builder(sequences).build()
        val targetBitrateBps = (config.bitrateMbps.coerceIn(2, 80)) * 1_000_000

        return withContext(Dispatchers.Main) {
            var completed = false
            val exportResult = suspendCancellableCoroutine<Result<File>> { cont ->
                val encoderSettings = VideoEncoderSettings.Builder()
                    .setBitrate(targetBitrateBps)
                    .build()
                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(encoderSettings)
                    .build()
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(mime)
                    .setEncoderFactory(encoderFactory)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            completed = true
                            onProgress(1f)
                            if (cont.isActive) cont.resume(Result.success(outFile))
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            completed = true
                            if (cont.isActive) cont.resume(Result.failure(exportException))
                        }
                    })
                    .build()

                cont.invokeOnCancellation { transformer.cancel() }

                try {
                    transformer.start(composition, outFile.absolutePath)
                    val holder = ProgressHolder()
                    android.os.Handler(android.os.Looper.getMainLooper()).post(object : Runnable {
                        override fun run() {
                            if (completed || !cont.isActive) return
                            val state = transformer.getProgress(holder)
                            if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                                onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                            }
                            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this, 200L)
                        }
                    })
                } catch (e: Exception) {
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
            }

            overlayEffect?.recycle()
            exportResult.fold(
                onSuccess = { file ->
                    delay(100)
                    saveVideoToMediaStore(context, file)
                },
                onFailure = { Result.failure(it) }
            )
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun exportSlideshowVideo(
        context: Context,
        photoUris: List<Uri>,
        secondsPerSlide: Float,
        ratio: com.example.data.AspectRatioPreset,
        filterId: String,
        includeWatermark: Boolean,
        customWatermarkText: String,
        onProgress: (Float) -> Unit
    ): Result<Uri> {
        if (photoUris.size < 2) {
            return Result.failure(IllegalArgumentException("Select at least 2 photos for a slideshow."))
        }
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "Vreniq_Slideshow_${System.currentTimeMillis()}.mp4")
        val targetH = 1080
        val targetW = (targetH * ratio.ratio.coerceIn(0.45f, 2.2f)).toInt().coerceAtLeast(480)
        val slideDurationMs = (secondsPerSlide.coerceIn(1.5f, 8f) * 1000f).toLong()
        val graded = ColorGradingEngine.combine(filterId, 1f, com.example.data.ColorAdjustments())

        val effects = mutableListOf<Effect>(
            Presentation.createForWidthAndHeight(targetW, targetH, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
        )
        val contrastDelta = (graded.contrast - 1f).coerceIn(-0.9f, 0.9f)
        if (kotlin.math.abs(contrastDelta) > 0.02f) {
            effects += Contrast(contrastDelta)
        }
        val overlayBmp = if (includeWatermark) {
            CanvasRenderEngine.buildOverlayBitmap(
                width = targetW,
                height = targetH,
                textOverlays = emptyList(),
                stickers = emptyList(),
                includeWatermark = true,
                customWatermarkText = customWatermarkText
            )
        } else null
        if (overlayBmp != null) {
            effects += OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBmp)))
        }

        val items = photoUris.map { uri ->
            val mi = MediaItem.Builder()
                .setUri(uri)
                .setImageDurationMs(slideDurationMs)
                .build()
            EditedMediaItem.Builder(mi)
                .setFrameRate(30)
                .setEffects(Effects(emptyList(), effects))
                .build()
        }
        val composition = Composition.Builder(
            listOf(EditedMediaItemSequence.Builder(items).build())
        ).build()

        return withContext(Dispatchers.Main) {
            var completed = false
            val res = suspendCancellableCoroutine<Result<File>> { cont ->
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            completed = true
                            onProgress(1f)
                            if (cont.isActive) cont.resume(Result.success(outFile))
                        }
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            completed = true
                            if (cont.isActive) cont.resume(Result.failure(exportException))
                        }
                    })
                    .build()
                cont.invokeOnCancellation { transformer.cancel() }
                try {
                    transformer.start(composition, outFile.absolutePath)
                    val holder = ProgressHolder()
                    android.os.Handler(android.os.Looper.getMainLooper()).post(object : Runnable {
                        override fun run() {
                            if (completed || !cont.isActive) return
                            if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                                onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                            }
                            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this, 200L)
                        }
                    })
                } catch (e: Exception) {
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
            }
            overlayBmp?.recycle()
            res.fold(
                onSuccess = { saveVideoToMediaStore(context, it) },
                onFailure = { Result.failure(it) }
            )
        }
    }

    suspend fun exportPhoto(
        context: Context,
        sourceBitmap: Bitmap,
        project: StudioProject,
        config: ExportConfig
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val processed = CanvasRenderEngine.renderFramedPhoto(
                source = sourceBitmap,
                project = project,
                includeWatermark = config.includeWatermark,
                context = context
            )
            if (config.imageFormat.equals("GIF", ignoreCase = true)) {
                GifAndTtsEngine.exportAnimatedGifToMediaStore(context, processed)
            } else {
                saveBitmapToMediaStore(context, processed, config.imageFormat, config.imageQuality)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveBitmapToMediaStore(
        context: Context,
        bitmap: Bitmap,
        imageFormat: String = "JPEG",
        quality: Int = 92
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val (ext, mime, format) = when (imageFormat) {
                "PNG" -> Triple("png", "image/png", Bitmap.CompressFormat.PNG)
                "WebP" -> Triple(
                    "webp",
                    "image/webp",
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
                    else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                )
                else -> Triple("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG)
            }
            val displayName = "Vreniq_${System.currentTimeMillis()}.$ext"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Vreniq")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(IllegalStateException("Unable to create MediaStore entry."))
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(format, quality.coerceIn(50, 100), out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveAudioToMediaStore(context: Context, file: File): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, file.name)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Vreniq")
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.success(
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    )
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                Result.success(uri)
            } catch (_: Exception) {
                Result.success(
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                )
            }
        }

    private suspend fun saveVideoToMediaStore(context: Context, file: File): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "Vreniq_${System.currentTimeMillis()}.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Vreniq")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.success(
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    )
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                Result.success(uri)
            } catch (_: Exception) {
                Result.success(
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                )
            }
        }

    fun loadBitmapFromUri(context: Context, uriString: String?, fallbackResId: Int): Bitmap? {
        return try {
            if (!uriString.isNullOrBlank()) {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } else {
                BitmapFactory.decodeResource(context.resources, fallbackResId)
            }
        } catch (_: Exception) {
            BitmapFactory.decodeResource(context.resources, fallbackResId)
        }
    }

    fun launchShareSheet(context: Context, uri: Uri, mimeType: String, targetPackage: String? = null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
        }
        try {
            if (targetPackage != null && intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                intent.setPackage(null)
                context.startActivity(Intent.createChooser(intent, "Share from Vreniq"))
            }
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(fallback, "Share from Vreniq"))
        }
    }
}
