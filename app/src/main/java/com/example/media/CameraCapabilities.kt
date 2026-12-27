package com.example.media

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.CamcorderProfile
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Size
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.data.CameraLensOption
import kotlin.math.abs

data class DeviceCameraSpecs(
    val lenses: List<CameraLensOption>,
    val supports4K: Boolean,
    val supports60Fps: Boolean,
    val supports120FpsSlowMo: Boolean,
    val supportsDualConcurrent: Boolean,
    val minZoomRatio: Float,
    val maxZoomRatio: Float,
    val isoRange: IntRange,
    val shutterSpeedOptionsNs: List<Pair<String, Long>>
)

object CameraCapabilities {

    private val defaultShutterOptions = listOf(
        "Auto" to 0L,
        "1/4000" to 250_000L,
        "1/1000" to 1_000_000L,
        "1/500" to 2_000_000L,
        "1/250" to 4_000_000L,
        "1/125" to 8_000_000L,
        "1/60" to 16_666_666L,
        "1/30" to 33_333_333L,
        "1/15" to 66_666_666L,
        "1/4" to 250_000_000L
    )

    fun inspect(context: Context): DeviceCameraSpecs {
        val pm = context.packageManager
        val hasConcurrent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_CONCURRENT)
        } else {
            false
        }

        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return fallbackSpecs(hasConcurrent)

        return try {
            var minZoom = 1.0f
            var maxZoom = 4.0f
            var supports4K = false
            var supports60 = false
            var supports120 = false
            var minIso = 100
            var maxIso = 3200
            var hasUltraWide = false
            var hasTelephoto = false

            for (cameraId in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(cameraId)
                val facing = chars.get(CameraCharacteristics.LENS_FACING) ?: continue
                if (facing != CameraCharacteristics.LENS_FACING_BACK) continue

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val zoomRange = chars.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
                    if (zoomRange != null) {
                        minZoom = minOf(minZoom, zoomRange.lower)
                        maxZoom = maxOf(maxZoom, zoomRange.upper)
                        if (zoomRange.lower <= 0.65f) hasUltraWide = true
                        if (zoomRange.upper >= 2.0f) hasTelephoto = true
                    }
                } else {
                    val digital = chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f
                    maxZoom = maxOf(maxZoom, digital)
                }

                // Check physical camera focal lengths for ultra-wide / telephoto lenses
                val focals = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                focals?.forEach { fl ->
                    if (fl < 3.0f) hasUltraWide = true
                    if (fl > 6.5f) hasTelephoto = true
                }

                val iso = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                if (iso != null) {
                    minIso = minOf(minIso, iso.lower)
                    maxIso = maxOf(maxIso, iso.upper)
                }

                val fpsRanges = chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                fpsRanges?.forEach { r ->
                    if (r.upper >= 60) supports60 = true
                }

                val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                if (map != null) {
                    val videoSizes: Array<Size>? = map.getOutputSizes(ImageFormat.PRIVATE)
                    if (videoSizes?.any { maxOf(it.width, it.height) >= 3840 } == true) {
                        supports4K = true
                    }
                    val hsRanges = map.highSpeedVideoFpsRanges
                    if (hsRanges?.any { it.upper >= 120 } == true) {
                        supports120 = true
                    }
                }
            }

            val lenses = buildList {
                if (hasUltraWide || minZoom < 0.85f) add(CameraLensOption.ULTRA_WIDE)
                add(CameraLensOption.WIDE)
                if (hasTelephoto || maxZoom >= 2f) add(CameraLensOption.TELEPHOTO)
                if (maxZoom >= 3f) add(CameraLensOption.TELEPHOTO_3X)
            }

            DeviceCameraSpecs(
                lenses = lenses,
                supports4K = supports4K,
                supports60Fps = supports60,
                supports120FpsSlowMo = supports120,
                supportsDualConcurrent = hasConcurrent,
                minZoomRatio = minZoom.coerceIn(0.4f, 1f),
                maxZoomRatio = maxZoom.coerceIn(2f, 20f),
                isoRange = minIso.coerceAtLeast(50)..maxIso.coerceAtLeast(800),
                shutterSpeedOptionsNs = defaultShutterOptions
            )
        } catch (_: Exception) {
            fallbackSpecs(hasConcurrent)
        }
    }

    data class VideoProfileSupport(
        val has4KProfile: Boolean,
        val has1080pProfile: Boolean,
        val has720pProfile: Boolean,
        val has480pProfile: Boolean
    ) {
        val hasAnyProfile: Boolean
            get() = has4KProfile || has1080pProfile || has720pProfile || has480pProfile
    }

    /**
     * Silently checks which CamcorderProfile qualities exist for a camera facing using
     * `CamcorderProfile.hasProfile` only (never `CamcorderProfile.getAll`, which logs
     * `E/MediaProfiles: The given camcorder profile ... is not found` on missing qualities).
     */
    fun detectVideoProfileSupport(context: Context, isFront: Boolean): VideoProfileSupport {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return VideoProfileSupport(false, false, false, false)
        val desiredFacing = if (isFront) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        return try {
            for (cameraId in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(cameraId)
                val facing = chars.get(CameraCharacteristics.LENS_FACING) ?: continue
                if (facing != desiredFacing) continue
                val idInt = cameraId.toIntOrNull() ?: continue
                val recorderSizes = chars
                    .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    ?.getOutputSizes(MediaRecorder::class.java)
                    .orEmpty()
                val supportsSize: (Int, Int) -> Boolean = { w, h ->
                    recorderSizes.any { (it.width >= w && it.height >= h) || (it.width >= h && it.height >= w) }
                }
                @Suppress("DEPRECATION")
                val has4K = CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_2160P) && supportsSize(3840, 2160)
                @Suppress("DEPRECATION")
                val has1080 = CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_1080P) && supportsSize(1920, 1080)
                @Suppress("DEPRECATION")
                val has720 = CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_720P) && supportsSize(1280, 720)
                @Suppress("DEPRECATION")
                val has480 = CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_480P)
                return VideoProfileSupport(has4K, has1080, has720, has480)
            }
            VideoProfileSupport(false, false, false, false)
        } catch (_: Exception) {
            VideoProfileSupport(false, false, false, false)
        }
    }

    private fun fallbackSpecs(hasConcurrent: Boolean) = DeviceCameraSpecs(
        lenses = listOf(CameraLensOption.ULTRA_WIDE, CameraLensOption.WIDE, CameraLensOption.TELEPHOTO),
        supports4K = true,
        supports60Fps = true,
        supports120FpsSlowMo = false,
        supportsDualConcurrent = hasConcurrent,
        minZoomRatio = 0.6f,
        maxZoomRatio = 8.0f,
        isoRange = 100..3200,
        shutterSpeedOptionsNs = defaultShutterOptions
    )

    /**
     * Lightweight on-device analyzer that detects a raised open hand wave inside the center ROI
     * (combining skin-tone luma/chroma ratio + strong sudden frame delta) to trigger the shutter.
     */
    class HandGestureAnalyzer(
        private val onHandDetected: () -> Unit
    ) : ImageAnalysis.Analyzer {
        private var prevLuma = 0f
        private var lastTriggerMs = 0L
        private var activeFrames = 0

        fun detectNonClosing(image: ImageProxy): Boolean {
            val now = System.currentTimeMillis()
            if (now - lastTriggerMs < 3500L) return false
            return runCatching {
                val planes = image.planes
                if (planes.size >= 3) {
                    val yBuf = planes[0].buffer
                    val uBuf = planes[1].buffer
                    val vBuf = planes[2].buffer
                    val yRowStride = planes[0].rowStride
                    val uvRowStride = planes[1].rowStride
                    val uvPixelStride = planes[1].pixelStride
                    val w = image.width
                    val h = image.height

                    var sumY = 0f
                    var skinHits = 0
                    var total = 0
                    val startX = w / 4
                    val endX = (w * 3) / 4
                    val startY = h / 4
                    val endY = (h * 3) / 4
                    val step = 12
                    var y = startY
                    while (y < endY) {
                        var x = startX
                        while (x < endX) {
                            val yi = y * yRowStride + x
                            val uvi = (y / 2) * uvRowStride + (x / 2) * uvPixelStride
                            if (yi < yBuf.limit() && uvi < uBuf.limit() && uvi < vBuf.limit()) {
                                val lv = yBuf.get(yi).toInt() and 0xFF
                                val cb = uBuf.get(uvi).toInt() and 0xFF
                                val cr = vBuf.get(uvi).toInt() and 0xFF
                                sumY += lv
                                if (lv > 60 && cb in 77..127 && cr in 133..173) {
                                    skinHits++
                                }
                                total++
                            }
                            x += step
                        }
                        y += step
                    }
                    if (total > 0) {
                        val avgY = sumY / total
                        val delta = abs(avgY - prevLuma)
                        val skinRatio = skinHits.toFloat() / total
                        prevLuma = avgY
                        if (skinRatio in 0.18f..0.75f && delta > 7.5f) {
                            activeFrames++
                            if (activeFrames >= 3) {
                                activeFrames = 0
                                lastTriggerMs = now
                                onHandDetected()
                                return@runCatching true
                            }
                        } else {
                            activeFrames = (activeFrames - 1).coerceAtLeast(0)
                        }
                    }
                }
                false
            }.getOrDefault(false)
        }

        override fun analyze(image: ImageProxy) {
            try {
                detectNonClosing(image)
            } finally {
                image.close()
            }
        }
    }

    data class SubjectDetectionResult(
        val centerX: Float,
        val centerY: Float,
        val zoneWidth: Float,
        val label: String,
        val confidence: Float
    )

    /**
     * Fast on-device salience tracker for persons, pets, and foreground objects.
     * Combines YCbCr skin-tone cues (person), warm-textured/high-contrast edge clusters
     * (pets & foreground objects), and gentle center weighting with exponential smoothing
     * so the focal plane glides smoothly and preserves adjacent same-plane items.
     */
    class SubjectFocusAnalyzer(
        private val onSubjectUpdated: (SubjectDetectionResult) -> Unit
    ) : ImageAnalysis.Analyzer {
        private var lastEmitMs = 0L
        private var smoothX = 0.5f
        private var smoothY = 0.45f
        private var smoothW = 1.0f

        override fun analyze(image: ImageProxy) {
            try {
                val now = System.currentTimeMillis()
                if (now - lastEmitMs < 130L) {
                    image.close()
                    return
                }
                val planes = image.planes
                if (planes.size >= 3) {
                    val yBuf = planes[0].buffer
                    val uBuf = planes[1].buffer
                    val vBuf = planes[2].buffer
                    val yRowStride = planes[0].rowStride
                    val uvRowStride = planes[1].rowStride
                    val uvPixelStride = planes[1].pixelStride
                    val w = image.width
                    val h = image.height
                    val step = maxOf(8, minOf(w, h) / 24)

                    var sumWeight = 0f
                    var sumX = 0f
                    var sumY = 0f
                    var skinCount = 0
                    var edgeCount = 0
                    var minHitX = 1f
                    var maxHitX = 0f
                    var totalSamples = 0

                    var y = step
                    while (y < h - step) {
                        var x = step
                        while (x < w - step) {
                            val yi = y * yRowStride + x
                            val yr = y * yRowStride + (x + step)
                            val yd = (y + step) * yRowStride + x
                            val uvi = (y / 2) * uvRowStride + (x / 2) * uvPixelStride
                            if (yi < yBuf.limit() && yr < yBuf.limit() && yd < yBuf.limit() &&
                                uvi < uBuf.limit() && uvi < vBuf.limit()
                            ) {
                                val lv = yBuf.get(yi).toInt() and 0xFF
                                val lvr = yBuf.get(yr).toInt() and 0xFF
                                val lvd = yBuf.get(yd).toInt() and 0xFF
                                val cb = uBuf.get(uvi).toInt() and 0xFF
                                val cr = vBuf.get(uvi).toInt() and 0xFF

                                val nx = x.toFloat() / w
                                val ny = y.toFloat() / h
                                val dx = nx - 0.5f
                                val dy = ny - 0.45f
                                val centerBias = (1f - (dx * dx + dy * dy) * 1.45f).coerceIn(0.15f, 1f)

                                val isSkin = lv in 55..245 && cb in 77..127 && cr in 133..175
                                val edge = (abs(lv - lvr) + abs(lv - lvd)).toFloat()
                                val isForegroundEdge = edge > 34f && lv > 35

                                var weight = 0f
                                if (isSkin) {
                                    weight += 3.2f * centerBias
                                    skinCount++
                                }
                                if (isForegroundEdge) {
                                    weight += (edge / 90f).coerceAtMost(2.2f) * centerBias
                                    edgeCount++
                                }
                                if (weight > 0.6f) {
                                    sumWeight += weight
                                    sumX += nx * weight
                                    sumY += ny * weight
                                    if (nx < minHitX) minHitX = nx
                                    if (nx > maxHitX) maxHitX = nx
                                }
                                totalSamples++
                            }
                            x += step
                        }
                        y += step
                    }

                    if (totalSamples > 0 && sumWeight > 4.5f) {
                        val rawX = (sumX / sumWeight).coerceIn(0.16f, 0.84f)
                        val rawY = (sumY / sumWeight).coerceIn(0.16f, 0.84f)
                        val spanX = (maxHitX - minHitX).coerceIn(0.24f, 0.82f)
                        // Expand slightly so persons/pets + nearby objects stay sharp together
                        val rawW = (0.72f + spanX * 0.78f).coerceIn(0.74f, 1.38f)

                        val alpha = 0.24f
                        smoothX += (rawX - smoothX) * alpha
                        smoothY += (rawY - smoothY) * alpha
                        smoothW += (rawW - smoothW) * 0.16f

                        val skinRatio = skinCount.toFloat() / totalSamples
                        val label = when {
                            skinRatio >= 0.055f -> "Person"
                            edgeCount.toFloat() / totalSamples >= 0.18f -> "Subject / Pet"
                            else -> "Object"
                        }
                        val conf = (sumWeight / (totalSamples * 0.45f)).coerceIn(0.35f, 0.99f)
                        lastEmitMs = now
                        onSubjectUpdated(
                            SubjectDetectionResult(
                                centerX = smoothX,
                                centerY = smoothY,
                                zoneWidth = smoothW,
                                label = label,
                                confidence = conf
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            } finally {
                image.close()
            }
        }
    }
}

class CheeseVoiceTrigger(
    private val context: Context,
    private val onKeywordHeard: (String) -> Unit,
    private val onStatusChange: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var active = false
    private val triggerWords = listOf("cheese", "click", "capture", "shoot", "photo", "action", "start")

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onStatusChange("Speech recognition unavailable on this device")
            return
        }
        active = true
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onStatusChange("Listening for \"Cheese!\"")
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        if (active) listenOnce()
                    }
                    override fun onResults(results: Bundle?) {
                        checkMatches(results)
                        if (active) listenOnce()
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        checkMatches(partialResults)
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        listenOnce()
    }

    private fun checkMatches(bundle: Bundle?) {
        val matches = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        for (phrase in matches) {
            val lower = phrase.lowercase()
            val hit = triggerWords.firstOrNull { lower.contains(it) }
            if (hit != null) {
                onKeywordHeard(hit)
                return
            }
        }
    }

    private fun listenOnce() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            onStatusChange("Voice trigger paused")
        }
    }

    fun stop() {
        active = false
        try {
            recognizer?.stopListening()
            recognizer?.destroy()
        } catch (_: Exception) {}
        recognizer = null
        onStatusChange("Voice trigger off")
    }
}
