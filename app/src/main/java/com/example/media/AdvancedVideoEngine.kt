package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.AspectRatioPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.min

/**
 * Offline Media3-backed engines for:
 * - Time-Lapse / Hyperlapse MP4 compilation
 * - Real Reversed MP4 export
 * - Frame-blended Smooth Slow-Mo MP4 export (InShot-style fluid slow flow)
 */
object AdvancedVideoEngine {

    @OptIn(UnstableApi::class)
    suspend fun exportImageSequenceMp4(
        context: Context,
        frameUris: List<Uri>,
        frameDurationMs: Long,
        ratio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
        fps: Int = 30,
        outputPrefix: String = "Vreniq_Seq",
        onProgress: (Float) -> Unit = {}
    ): Result<Uri> {
        if (frameUris.size < 2) {
            return Result.failure(IllegalArgumentException("Need at least 2 frames to build video."))
        }
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "${outputPrefix}_${System.currentTimeMillis()}.mp4")
        val targetH = 1080
        val targetW = ((targetH * ratio.ratio.coerceIn(0.45f, 2.2f)).toInt() and 0xFFFE).coerceAtLeast(480)
        val clampedMs = frameDurationMs.coerceIn(33L, 2000L)

        val effects = listOf<Effect>(
            Presentation.createForWidthAndHeight(targetW, targetH, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
        )
        val items = frameUris.map { uri ->
            val mi = MediaItem.Builder()
                .setUri(uri)
                .setImageDurationMs(clampedMs)
                .build()
            EditedMediaItem.Builder(mi)
                .setFrameRate(fps.coerceIn(15, 60))
                .setEffects(Effects(emptyList(), effects))
                .build()
        }
        val composition = Composition.Builder(
            listOf(EditedMediaItemSequence.Builder(items).build())
        ).build()

        return withContext(Dispatchers.Main) {
            val exportRes = suspendCancellableCoroutine<Result<File>> { cont ->
                var done = false
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (!done) {
                                done = true
                                cont.resume(Result.success(outFile))
                            }
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (!done) {
                                done = true
                                cont.resume(Result.failure(exportException))
                            }
                        }
                    })
                    .build()
                transformer.start(composition, outFile.absolutePath)
                cont.invokeOnCancellation { runCatching { transformer.cancel() } }

                // Poll progress lightly on main looper via delayed runnable
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                val holder = ProgressHolder()
                val poll = object : Runnable {
                    override fun run() {
                        if (done) return
                        if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress((holder.progress / 100f).coerceIn(0f, 0.96f))
                        }
                        handler.postDelayed(this, 180L)
                    }
                }
                handler.post(poll)
            }
            exportRes.mapCatching { file ->
                val uri = saveVideoToGallery(context, file, "${outputPrefix}_${System.currentTimeMillis()}.mp4")
                onProgress(1f)
                uri
            }
        }
    }

    suspend fun exportReversedVideo(
        context: Context,
        sourceUri: Uri,
        ratio: AspectRatioPreset,
        maxFrames: Int = 72,
        onProgress: (Float) -> Unit
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "rev_${System.currentTimeMillis()}").apply { mkdirs() }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, sourceUri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 4000L
            val clampedDur = durMs.coerceIn(500L, 12000L)
            val frameCount = min(maxFrames, ((clampedDur / 1000f) * 12f).toInt().coerceIn(14, maxFrames))
            val stepMs = clampedDur.toFloat() / frameCount.toFloat()
            val uris = ArrayList<Uri>(frameCount)

            for (i in 0 until frameCount) {
                val timeMs = (clampedDur - i * stepMs).toLong().coerceAtLeast(0L)
                val raw = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(timeMs * 1000L)
                    ?: continue
                val scaled = scaleForSequence(raw, 960)
                val f = File(tempDir, "f_${"%04d".format(i)}.jpg")
                FileOutputStream(f).use { scaled.compress(Bitmap.CompressFormat.JPEG, 86, it) }
                if (scaled !== raw) scaled.recycle()
                raw.recycle()
                uris += Uri.fromFile(f)
                onProgress((i + 1f) / frameCount * 0.52f)
            }
            if (uris.size < 2) {
                return@withContext Result.failure(IllegalStateException("Could not decode frames for reverse export."))
            }
            val frameDurMs = (clampedDur / uris.size).coerceIn(45L, 180L)
            exportImageSequenceMp4(
                context = context,
                frameUris = uris,
                frameDurationMs = frameDurMs,
                ratio = ratio,
                fps = 24,
                outputPrefix = "Vreniq_Reverse",
                onProgress = { p -> onProgress(0.52f + p * 0.48f) }
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { retriever.release() }
            runCatching { tempDir.deleteRecursively() }
        }
    }

    /**
     * Smooth Slow-Mo exporter: extracts frames from the clip and synthesizes alpha-blended
     * midpoint interpolated frames between every adjacent pair for fluid slow motion.
     */
    suspend fun exportSmoothSlowMoVideo(
        context: Context,
        sourceUri: Uri,
        speed: Float,
        ratio: AspectRatioPreset,
        maxSourceFrames: Int = 42,
        onProgress: (Float) -> Unit
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "slomo_${System.currentTimeMillis()}").apply { mkdirs() }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, sourceUri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 4000L
            val clampedDur = durMs.coerceIn(500L, 10000L)
            val safeSpeed = speed.coerceIn(0.2f, 0.9f)
            val srcCount = min(maxSourceFrames, ((clampedDur / 1000f) * 10f).toInt().coerceIn(10, maxSourceFrames))
            val stepMs = clampedDur.toFloat() / srcCount.toFloat()
            val uris = ArrayList<Uri>(srcCount * 2)
            var prevBmp: Bitmap? = null
            var outIdx = 0
            val blendPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            for (i in 0 until srcCount) {
                val timeMs = (i * stepMs).toLong().coerceIn(0L, clampedDur)
                val raw = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(timeMs * 1000L)
                    ?: continue
                val cur = scaleForSequence(raw, 960)
                if (cur !== raw) raw.recycle()

                val p = prevBmp
                if (p != null && p.width == cur.width && p.height == cur.height) {
                    // Synthesize smooth midpoint frame between previous and current frame
                    val mid = Bitmap.createBitmap(cur.width, cur.height, Bitmap.Config.ARGB_8888)
                    val c = Canvas(mid)
                    blendPaint.alpha = 255
                    c.drawBitmap(p, 0f, 0f, blendPaint)
                    blendPaint.alpha = 128
                    c.drawBitmap(cur, 0f, 0f, blendPaint)
                    val mf = File(tempDir, "f_${"%04d".format(outIdx++)}.jpg")
                    FileOutputStream(mf).use { mid.compress(Bitmap.CompressFormat.JPEG, 86, it) }
                    mid.recycle()
                    uris += Uri.fromFile(mf)
                }

                val cf = File(tempDir, "f_${"%04d".format(outIdx++)}.jpg")
                FileOutputStream(cf).use { cur.compress(Bitmap.CompressFormat.JPEG, 86, it) }
                uris += Uri.fromFile(cf)

                prevBmp?.recycle()
                prevBmp = cur
                onProgress((i + 1f) / srcCount * 0.56f)
            }
            prevBmp?.recycle()

            if (uris.size < 2) {
                return@withContext Result.failure(IllegalStateException("Could not decode frames for slow-mo export."))
            }
            val targetTotalMs = (clampedDur / safeSpeed).toLong().coerceIn(2500L, 28000L)
            val frameDurMs = (targetTotalMs / uris.size).coerceIn(38L, 180L)
            exportImageSequenceMp4(
                context = context,
                frameUris = uris,
                frameDurationMs = frameDurMs,
                ratio = ratio,
                fps = 30,
                outputPrefix = "Vreniq_SmoothSlowMo",
                onProgress = { p -> onProgress(0.56f + p * 0.44f) }
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { retriever.release() }
            runCatching { tempDir.deleteRecursively() }
        }
    }

    private fun scaleForSequence(src: Bitmap, maxEdge: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxEdge) return src
        val ratio = maxEdge.toFloat() / largest.toFloat()
        val w = ((src.width * ratio).toInt() and 0xFFFE).coerceAtLeast(320)
        val h = ((src.height * ratio).toInt() and 0xFFFE).coerceAtLeast(320)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun saveVideoToGallery(context: Context, file: File, displayName: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Vreniq")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: return Uri.fromFile(file)
        resolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { inp -> inp.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }
}
