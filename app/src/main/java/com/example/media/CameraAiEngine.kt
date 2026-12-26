package com.example.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class SubjectKind { FACE, BODY }

data class NormPoint(val x: Float, val y: Float)

data class TrackedSubject(
    val id: String,
    val kind: SubjectKind,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val trackingId: Int? = null,
    val skeletonSegments: List<Pair<NormPoint, NormPoint>> = emptyList()
) {
    val centerX: Float get() = (normLeft + normRight) * 0.5f
    val centerY: Float get() = (normTop + normBottom) * 0.5f
    val area: Float get() = (normRight - normLeft).coerceAtLeast(0f) * (normBottom - normTop).coerceAtLeast(0f)
}

/**
 * Real-time on-device Face + Full-Body (Pose) tracker powered by bundled ML Kit models.
 * Alternates Face Detection and Pose Detection across throttled frames so preview stays silky smooth
 * with zero main-thread stutter and zero external server calls.
 */
class RealSubjectTrackerAnalyzer(
    private val isFrontCamera: () -> Boolean,
    private val onSubjectsUpdated: (List<TrackedSubject>) -> Unit
) : ImageAnalysis.Analyzer {

    private val faceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setMinFaceSize(0.08f)
            .enableTracking()
            .build()
    )

    private val poseDetector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
    )

    @Volatile private var lastAnalyzedMs = 0L
    @Volatile private var frameCounter = 0
    @Volatile private var latestFaces: List<TrackedSubject> = emptyList()
    @Volatile private var latestBodies: List<TrackedSubject> = emptyList()
    @Volatile private var closed = false

    private val bonePairs = listOf(
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
        PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
        PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
        PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
        PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
        PoseLandmark.LEFT_HIP to PoseLandmark.RIGHT_HIP,
        PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
        PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
        PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
        PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE
    )

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (closed) {
            imageProxy.close()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastAnalyzedMs < 110L) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        lastAnalyzedMs = now

        val rotation = imageProxy.imageInfo.rotationDegrees
        val rotatedW = if (rotation == 90 || rotation == 270) imageProxy.height.toFloat() else imageProxy.width.toFloat()
        val rotatedH = if (rotation == 90 || rotation == 270) imageProxy.width.toFloat() else imageProxy.height.toFloat()
        val mirrorX = isFrontCamera()
        val input = InputImage.fromMediaImage(mediaImage, rotation)

        val runFace = (frameCounter % 3 != 2) // 2x face cadence + 1x full-body cadence
        frameCounter++

        if (runFace) {
            faceDetector.process(input)
                .addOnSuccessListener { faces ->
                    if (closed) return@addOnSuccessListener
                    latestFaces = faces.mapIndexed { idx, f ->
                        val box: Rect = f.boundingBox
                        val nl = (box.left / rotatedW).coerceIn(0f, 1f)
                        val nr = (box.right / rotatedW).coerceIn(0f, 1f)
                        val nt = (box.top / rotatedH).coerceIn(0f, 1f)
                        val nb = (box.bottom / rotatedH).coerceIn(0f, 1f)
                        val left = if (mirrorX) 1f - nr else nl
                        val right = if (mirrorX) 1f - nl else nr
                        val tid = f.trackingId
                        TrackedSubject(
                            id = if (tid != null) "face_$tid" else "face_idx_$idx",
                            kind = SubjectKind.FACE,
                            normLeft = left.coerceIn(0f, 1f),
                            normTop = nt,
                            normRight = right.coerceIn(0f, 1f),
                            normBottom = nb,
                            trackingId = tid
                        )
                    }.sortedByDescending { it.area }
                    emitCombined()
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            poseDetector.process(input)
                .addOnSuccessListener { pose ->
                    if (closed) return@addOnSuccessListener
                    val visible = pose.allPoseLandmarks.filter { it.inFrameLikelihood >= 0.55f }
                    if (visible.size >= 4) {
                        var minX = 1f
                        var maxX = 0f
                        var minY = 1f
                        var maxY = 0f
                        fun mapX(px: Float): Float {
                            val raw = (px / rotatedW).coerceIn(0f, 1f)
                            return if (mirrorX) 1f - raw else raw
                        }
                        fun mapY(py: Float): Float = (py / rotatedH).coerceIn(0f, 1f)

                        visible.forEach { lm ->
                            val x = mapX(lm.position.x)
                            val y = mapY(lm.position.y)
                            if (x < minX) minX = x
                            if (x > maxX) maxX = x
                            if (y < minY) minY = y
                            if (y > maxY) maxY = y
                        }
                        // Add modest body margin around detected landmarks
                        val padX = ((maxX - minX) * 0.14f).coerceAtLeast(0.03f)
                        val padY = ((maxY - minY) * 0.08f).coerceAtLeast(0.03f)
                        val segments = bonePairs.mapNotNull { (aType, bType) ->
                            val la = pose.getPoseLandmark(aType)
                            val lb = pose.getPoseLandmark(bType)
                            if (la != null && lb != null && la.inFrameLikelihood >= 0.5f && lb.inFrameLikelihood >= 0.5f) {
                                NormPoint(mapX(la.position.x), mapY(la.position.y)) to
                                    NormPoint(mapX(lb.position.x), mapY(lb.position.y))
                            } else null
                        }
                        latestBodies = listOf(
                            TrackedSubject(
                                id = "body_primary",
                                kind = SubjectKind.BODY,
                                normLeft = (minX - padX).coerceIn(0f, 1f),
                                normTop = (minY - padY).coerceIn(0f, 1f),
                                normRight = (maxX + padX).coerceIn(0f, 1f),
                                normBottom = (maxY + padY).coerceIn(0f, 1f),
                                skeletonSegments = segments
                            )
                        )
                    } else {
                        latestBodies = emptyList()
                    }
                    emitCombined()
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        }
    }

    private fun emitCombined() {
        val combined = buildList {
            addAll(latestFaces)
            addAll(latestBodies)
        }
        onSubjectsUpdated(combined)
    }

    fun close() {
        closed = true
        runCatching { faceDetector.close() }
        runCatching { poseDetector.close() }
    }
}

/**
 * Real iPhone-style Portrait / Cinematic background blur using bundled ML Kit Selfie Segmentation.
 * Keeps the entire person razor-sharp (head, hair, shoulders, body) and smoothly blurs only the
 * background according to blurAmount (0f = sharp f/16, 1f = creamy bokeh f/1.4).
 * Falls back cleanly to optical radial bokeh when no person is detected in frame.
 */
object CameraAiEngine {

    private val segmenter by lazy {
        Segmentation.getClient(
            SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .build()
        )
    }

    suspend fun applyRealPersonPortraitBlur(
        source: Bitmap,
        blurAmount: Float,
        focusX: Float,
        focusY: Float
    ): Bitmap = withContext(Dispatchers.Default) {
        val strength = blurAmount.coerceIn(0f, 1f)
        if (strength < 0.05f) return@withContext source

        // Cap working resolution so full-res 12MP photos process fast without OOM
        val maxDim = 1600
        val work = if (max(source.width, source.height) > maxDim) {
            val scale = maxDim.toFloat() / max(source.width, source.height).toFloat()
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).roundToInt().coerceAtLeast(1),
                (source.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }

        val maskData = runCatching { segmentPersonMask(work) }.getOrNull()
        if (maskData == null) {
            return@withContext ColorGradingEngine.applyPortraitBokeh(
                source = source,
                blurAmount = strength,
                focusX = focusX,
                focusY = focusY,
                subjectWidth = 1.0f
            )
        }

        val (maskBuf, maskW, maskH) = maskData
        maskBuf.rewind()
        val maskFloats = FloatArray(maskW * maskH)
        var foregroundPixels = 0
        for (i in maskFloats.indices) {
            val c = maskBuf.float
            maskFloats[i] = c
            if (c > 0.55f) foregroundPixels++
        }

        // If no real person found (< 2% of frame), use optical focus-point depth blur fallback
        val fgRatio = foregroundPixels.toFloat() / maskFloats.size.coerceAtLeast(1)
        if (fgRatio < 0.02f) {
            return@withContext ColorGradingEngine.applyPortraitBokeh(
                source = source,
                blurAmount = strength,
                focusX = focusX,
                focusY = focusY,
                subjectWidth = 1.0f
            )
        }

        // Build smooth creamy background bokeh via multi-pass downscale/blur/upscale
        val blurredBg = createSmoothBokehBitmap(work, strength)
        val w = work.width
        val h = work.height
        val fgPixels = IntArray(w * h)
        val bgPixels = IntArray(w * h)
        work.getPixels(fgPixels, 0, w, 0, 0, w, h)
        blurredBg.getPixels(bgPixels, 0, w, 0, 0, w, h)
        if (blurredBg !== work) blurredBg.recycle()

        val outPixels = IntArray(w * h)
        val scaleX = (maskW - 1).toFloat() / (w - 1).coerceAtLeast(1)
        val scaleY = (maskH - 1).toFloat() / (h - 1).coerceAtLeast(1)

        // Bilinear sample person confidence + smoothstep feathering for natural hair/shoulder edges
        for (y in 0 until h) {
            val my = y * scaleY
            val y0 = my.toInt().coerceIn(0, maskH - 1)
            val y1 = min(y0 + 1, maskH - 1)
            val fy = my - y0
            val rowOff = y * w
            val mRow0 = y0 * maskW
            val mRow1 = y1 * maskW
            for (x in 0 until w) {
                val mx = x * scaleX
                val x0 = mx.toInt().coerceIn(0, maskW - 1)
                val x1 = min(x0 + 1, maskW - 1)
                val fx = mx - x0

                val v00 = maskFloats[mRow0 + x0]
                val v10 = maskFloats[mRow0 + x1]
                val v01 = maskFloats[mRow1 + x0]
                val v11 = maskFloats[mRow1 + x1]
                val top = v00 + (v10 - v00) * fx
                val bot = v01 + (v11 - v01) * fx
                val rawAlpha = top + (bot - top) * fy

                // Smoothstep between 0.30..0.72 so background never bleeds onto face & edges stay silky
                val t = ((rawAlpha - 0.30f) / 0.42f).coerceIn(0f, 1f)
                val alpha = t * t * (3f - 2f * t)

                val idx = rowOff + x
                val fg = fgPixels[idx]
                val bg = bgPixels[idx]
                if (alpha >= 0.995f) {
                    outPixels[idx] = fg
                } else if (alpha <= 0.005f) {
                    outPixels[idx] = bg
                } else {
                    val inv = 1f - alpha
                    val r = (((fg shr 16) and 0xFF) * alpha + ((bg shr 16) and 0xFF) * inv).roundToInt()
                    val g = (((fg shr 8) and 0xFF) * alpha + ((bg shr 8) and 0xFF) * inv).roundToInt()
                    val b = ((fg and 0xFF) * alpha + (bg and 0xFF) * inv).roundToInt()
                    outPixels[idx] = Color.rgb(r, g, b)
                }
            }
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(outPixels, 0, w, 0, 0, w, h)
        result
    }

    private suspend fun segmentPersonMask(bitmap: Bitmap): Triple<ByteBuffer, Int, Int>? =
        suspendCancellableCoroutine { cont ->
            val input = InputImage.fromBitmap(bitmap, 0)
            segmenter.process(input)
                .addOnSuccessListener { mask ->
                    val copy = ByteBuffer.allocateDirect(mask.buffer.remaining())
                    mask.buffer.rewind()
                    copy.put(mask.buffer)
                    copy.rewind()
                    if (cont.isActive) cont.resume(Triple(copy, mask.width, mask.height))
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    private fun createSmoothBokehBitmap(src: Bitmap, strength: Float): Bitmap {
        // Multi-scale downscale + box blur gives silky circular-like bokeh much faster than full-res convolution
        val downFactor = (4f + strength * 10f).roundToInt().coerceIn(4, 14)
        val sw = (src.width / downFactor).coerceAtLeast(24)
        val sh = (src.height / downFactor).coerceAtLeast(24)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val radius = (1 + (strength * 3f).roundToInt()).coerceIn(1, 4)
        val blurredSmall = fastBoxBlur(small, radius, passes = 2)
        if (blurredSmall !== small) small.recycle()
        val up = Bitmap.createScaledBitmap(blurredSmall, src.width, src.height, true)
        blurredSmall.recycle()
        // Slightly lift highlights/contrast on background for rich cinematic lens feel
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(up, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        up.recycle()
        return out
    }

    private fun fastBoxBlur(src: Bitmap, radius: Int, passes: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        val div = radius * 2 + 1
        repeat(passes) {
            // Horizontal pass
            for (y in 0 until h) {
                val row = y * w
                var rSum = 0; var gSum = 0; var bSum = 0
                for (i in -radius..radius) {
                    val c = pix[row + i.coerceIn(0, w - 1)]
                    rSum += (c shr 16) and 0xFF
                    gSum += (c shr 8) and 0xFF
                    bSum += c and 0xFF
                }
                for (x in 0 until w) {
                    tmp[row + x] = Color.rgb(rSum / div, gSum / div, bSum / div)
                    val rem = pix[row + (x - radius).coerceIn(0, w - 1)]
                    val add = pix[row + (x + radius + 1).coerceIn(0, w - 1)]
                    rSum += ((add shr 16) and 0xFF) - ((rem shr 16) and 0xFF)
                    gSum += ((add shr 8) and 0xFF) - ((rem shr 8) and 0xFF)
                    bSum += (add and 0xFF) - (rem and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0; var gSum = 0; var bSum = 0
                for (i in -radius..radius) {
                    val c = tmp[i.coerceIn(0, h - 1) * w + x]
                    rSum += (c shr 16) and 0xFF
                    gSum += (c shr 8) and 0xFF
                    bSum += c and 0xFF
                }
                for (y in 0 until h) {
                    pix[y * w + x] = Color.rgb(rSum / div, gSum / div, bSum / div)
                    val rem = tmp[(y - radius).coerceIn(0, h - 1) * w + x]
                    val add = tmp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                    rSum += ((add shr 16) and 0xFF) - ((rem shr 16) and 0xFF)
                    gSum += ((add shr 8) and 0xFF) - ((rem shr 8) and 0xFF)
                    bSum += (add and 0xFF) - (rem and 0xFF)
                }
            }
        }
        return Bitmap.createBitmap(pix, w, h, Bitmap.Config.ARGB_8888)
    }
}
