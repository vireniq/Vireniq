package com.example.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.util.Range
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ConcurrentCamera
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import android.view.ScaleGestureDetector
import androidx.camera.video.ExperimentalPersistentRecording
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AspectRatioPreset
import com.example.data.CameraLensOption
import com.example.data.CameraMode
import com.example.data.ColorAdjustments
import com.example.data.DualCameraLayout
import com.example.media.AdvancedVideoEngine
import com.example.media.CameraCapabilities
import com.example.media.CanvasRenderEngine
import com.example.media.CheeseVoiceTrigger
import com.example.media.ColorGradingEngine
import com.example.ui.theme.MonoTimecodeStyle
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.roundToInt

private val frameRatios = listOf("9:16" to (9f / 16f), "4:3" to (3f / 4f), "1:1" to 1f, "16:9" to (16f / 9f), "Full" to 0f)

private enum class FlashTorchMode(val label: String) {
    OFF("Flash Off"),
    AUTO("Auto Flash"),
    TORCH("Torch On")
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(ExperimentalCamera2Interop::class, ExperimentalPersistentRecording::class)
@Composable
fun ProCameraScreen(
    watermarkEnabled: Boolean,
    onWatermarkToggle: (Boolean) -> Unit,
    onCapturedPhotoToEditor: (Uri) -> Unit,
    onCapturedVideoToEditor: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val cameraSpecs = remember { CameraCapabilities.inspect(context) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPerm = result[Manifest.permission.CAMERA] ?: hasCameraPerm
        hasAudioPerm = result[Manifest.permission.RECORD_AUDIO] ?: hasAudioPerm
    }

    // Core Camera State
    var mode by remember { mutableStateOf(CameraMode.PHOTO) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var selectedLensIndex by remember { mutableIntStateOf(cameraSpecs.lenses.indexOfFirst { it == CameraLensOption.WIDE }.coerceAtLeast(0)) }
    val activeLens = cameraSpecs.lenses.getOrElse(selectedLensIndex) { CameraLensOption.WIDE }

    var selectedFps by remember { mutableIntStateOf(30) }
    var selectedRes by remember { mutableStateOf("1080p") }
    var ratioIdx by remember { mutableIntStateOf(0) }
    var flashTorchMode by remember { mutableStateOf(FlashTorchMode.OFF) }
    var selectedFilterId by remember { mutableStateOf("normal") }
    var showFiltersBar by remember { mutableStateOf(false) }

    // Tap-to-Focus Sun / Brightness (EV Exposure Compensation) + AE-L Lock
    var showExposureSlider by remember { mutableStateOf(false) }
    var exposureIndex by remember { mutableIntStateOf(0) }
    var exposureMinIdx by remember { mutableIntStateOf(-4) }
    var exposureMaxIdx by remember { mutableIntStateOf(4) }
    var exposureStepEv by remember { mutableFloatStateOf(0.5f) }
    var exposureLocked by remember { mutableStateOf(false) }
    var lastTapInteractionMs by remember { mutableStateOf(0L) }

    // Time-Lapse / Hyperlapse State
    var timelapseIntervalMs by remember { mutableStateOf(1000L) }
    var isTimelapseRunning by remember { mutableStateOf(false) }
    var timelapseFrames by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var timelapseCompiling by remember { mutableStateOf(false) }
    var timelapseTempDir by remember { mutableStateOf<File?>(null) }

    // Live Exposure Histogram State
    var histogramEnabled by remember { mutableStateOf(false) }
    var histogramBins by remember { mutableStateOf(FloatArray(24)) }

    // Cinematic Focus & Auto Subject Tracking (works in BOTH Photo and Video/Slo-Mo!)
    var focusModeEnabled by remember { mutableStateOf(false) }
    var autoSubjectFocus by remember { mutableStateOf(true) }
    var detectedSubjectLabel by remember { mutableStateOf("Subject") }
    var portraitBlur by remember { mutableFloatStateOf(0.55f) }
    var subjectTrackingBox by remember { mutableStateOf(true) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var focusNormX by remember { mutableFloatStateOf(0.5f) }
    var focusNormY by remember { mutableFloatStateOf(0.45f) }
    var focusZoneWidth by remember { mutableFloatStateOf(1.0f) } // 0.72=Tight, 1.0=Plane (iPhone-style), 1.38=Wide
    var focusLocked by remember { mutableStateOf(false) }
    var lastAutoFocusMs by remember { mutableStateOf(0L) }
    var lastAfTargetX by remember { mutableFloatStateOf(0.5f) }
    var lastAfTargetY by remember { mutableFloatStateOf(0.45f) }
    var blurredBgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val isFocusActive = mode == CameraMode.PORTRAIT || focusModeEnabled

    // 50x Hybrid Super Zoom (Hardware optical/sensor zoom + smooth digital crop up to 50x)
    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var hwMinZoom by remember { mutableFloatStateOf(cameraSpecs.minZoomRatio) }
    var hwMaxZoom by remember { mutableFloatStateOf(cameraSpecs.maxZoomRatio) }
    var showZoomSlider by remember { mutableStateOf(false) }
    var snapshotFlashVisible by remember { mutableStateOf(false) }
    var isRecordingPaused by remember { mutableStateOf(false) }

    // Dual Camera State
    var dualLayout by remember { mutableStateOf(DualCameraLayout.FULL_ROUND_PIP) }
    var dualSwapFrontPrimary by remember { mutableStateOf(false) }

    // Pro Mode State
    var proShutterIdx by remember { mutableIntStateOf(0) }
    var proIso by remember { mutableIntStateOf(200) }
    var proEv by remember { mutableIntStateOf(0) }
    var proWb by remember { mutableStateOf("Auto") }
    var proFocusDist by remember { mutableFloatStateOf(0f) }

    // Settings Drawer Toggles
    var showSettingsSheet by remember { mutableStateOf(false) }
    var handGestureEnabled by remember { mutableStateOf(false) }
    var cheeseVoiceEnabled by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("Voice trigger off") }
    var gridEnabled by remember { mutableStateOf(true) }
    var levelEnabled by remember { mutableStateOf(false) }
    var timerSec by remember { mutableIntStateOf(0) }
    var mirrorSelfie by remember { mutableStateOf(true) }
    var countdownValue by remember { mutableIntStateOf(0) }

    // Teleprompter State
    var teleprompterEnabled by remember { mutableStateOf(false) }
    var teleprompterPlaying by remember { mutableStateOf(false) }
    var teleprompterSpeed by remember { mutableFloatStateOf(1f) }
    var teleprompterText by remember {
        mutableStateOf(
            "Hey everyone! Welcome back to the channel.\n\nToday we're filming with Vreniq Studio — smooth slow motion, dual camera, and crisp audio.\n\nDon't forget to like, share, and subscribe!"
        )
    }
    var showTeleprompterDialog by remember { mutableStateOf(false) }
    val teleprompterScroll = rememberScrollState()
    LaunchedEffect(teleprompterEnabled, teleprompterPlaying, teleprompterSpeed) {
        if (teleprompterEnabled && teleprompterPlaying) {
            while (teleprompterScroll.value < teleprompterScroll.maxValue) {
                teleprompterScroll.scrollTo((teleprompterScroll.value + (teleprompterSpeed * 2f).roundToInt().coerceAtLeast(1)).coerceAtMost(teleprompterScroll.maxValue))
                delay(45L)
            }
            teleprompterPlaying = false
        }
    }

    // Capture State
    var isRecording by remember { mutableStateOf(false) }
    var recordElapsedSec by remember { mutableIntStateOf(0) }
    var lastCapturedUri by remember { mutableStateOf<Uri?>(null) }
    var lastCapturedIsVideo by remember { mutableStateOf(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var activeImageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var activeVideoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var currentRecording by remember { mutableStateOf<Recording?>(null) }
    var dualStatusNote by remember { mutableStateOf<String?>(null) }

    val primaryPreviewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val secondaryPreviewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
            currentRecording?.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordElapsedSec = 0
            while (isRecording) {
                delay(1000L)
                if (!isRecordingPaused) {
                    recordElapsedSec++
                }
            }
        } else {
            isRecordingPaused = false
        }
    }

    LaunchedEffect(snapshotFlashVisible) {
        if (snapshotFlashVisible) {
            delay(130L)
            snapshotFlashVisible = false
        }
    }

    // Lightweight live background-only bokeh frame sampler (Photo + Video/Slo-Mo preview)
    LaunchedEffect(isFocusActive, portraitBlur, mode, hasCameraPerm) {
        if (!hasCameraPerm || !isFocusActive || portraitBlur <= 0.08f || mode == CameraMode.DUAL) {
            blurredBgBitmap = null
            return@LaunchedEffect
        }
        while (true) {
            val frame = primaryPreviewView.bitmap
            if (frame != null && frame.width > 0 && frame.height > 0) {
                val scale = (0.09f + (1f - portraitBlur.coerceIn(0f, 1f)) * 0.16f).coerceIn(0.05f, 0.24f)
                val soft = withContext(Dispatchers.Default) {
                    runCatching {
                        val tw = (frame.width * scale).toInt().coerceAtLeast(10)
                        val th = (frame.height * scale).toInt().coerceAtLeast(10)
                        Bitmap.createScaledBitmap(frame, tw, th, true)
                    }.getOrNull()
                }
                if (soft != null) {
                    blurredBgBitmap = soft
                }
            }
            delay(115L)
        }
    }

    // Immediately sync Torch hardware state in BOTH Photo & Video (even during active recording!)
    LaunchedEffect(flashTorchMode, activeCamera, isRecording) {
        val cam = activeCamera ?: return@LaunchedEffect
        val wantTorch = flashTorchMode == FlashTorchMode.TORCH
        if (cam.cameraInfo.hasFlashUnit()) {
            runCatching { cam.cameraControl.enableTorch(wantTorch) }
        }
        val targetCaptureFlash = when (flashTorchMode) {
            FlashTorchMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashTorchMode.OFF, FlashTorchMode.TORCH -> ImageCapture.FLASH_MODE_OFF
        }
        activeImageCapture?.flashMode = targetCaptureFlash
    }

    // Auto-hide tap-to-focus brightness slider after idle (unless AE locked)
    LaunchedEffect(showExposureSlider, lastTapInteractionMs, exposureLocked) {
        if (showExposureSlider && !exposureLocked) {
            delay(4200L)
            if (System.currentTimeMillis() - lastTapInteractionMs >= 4100L) {
                showExposureSlider = false
            }
        }
    }

    // Live 24-bin Luma Exposure Histogram sampler (~5 fps when enabled)
    LaunchedEffect(histogramEnabled, hasCameraPerm, mode) {
        if (!histogramEnabled || !hasCameraPerm || mode == CameraMode.DUAL) return@LaunchedEffect
        while (true) {
            val frame = primaryPreviewView.bitmap
            if (frame != null && frame.width > 0 && frame.height > 0) {
                val bins = withContext(Dispatchers.Default) {
                    runCatching {
                        val tiny = Bitmap.createScaledBitmap(frame, 48, 36, false)
                        val px = IntArray(48 * 36)
                        tiny.getPixels(px, 0, 48, 0, 0, 48, 36)
                        tiny.recycle()
                        val counts = FloatArray(24)
                        for (c in px) {
                            val r = (c shr 16) and 0xFF
                            val g = (c shr 8) and 0xFF
                            val b = c and 0xFF
                            val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                            val bin = (luma * 23f).toInt().coerceIn(0, 23)
                            counts[bin] += 1f
                        }
                        val peak = counts.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                        FloatArray(24) { counts[it] / peak }
                    }.getOrNull()
                }
                if (bins != null) histogramBins = bins
            }
            delay(200L)
        }
    }

    // Real Time-Lapse interval capture loop
    LaunchedEffect(isTimelapseRunning, timelapseIntervalMs) {
        if (!isTimelapseRunning) return@LaunchedEffect
        val dir = File(context.cacheDir, "tl_${System.currentTimeMillis()}").apply { mkdirs() }
        timelapseTempDir = dir
        val collected = mutableListOf<Uri>()
        timelapseFrames = emptyList()
        while (isTimelapseRunning) {
            val frame = primaryPreviewView.bitmap
            if (frame != null && frame.width > 0 && frame.height > 0) {
                val f = File(dir, "tl_${"%04d".format(collected.size)}.jpg")
                withContext(Dispatchers.IO) {
                    runCatching {
                        FileOutputStream(f).use { frame.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                    }
                }
                if (f.exists()) {
                    collected += Uri.fromFile(f)
                    timelapseFrames = collected.toList()
                }
            }
            delay(timelapseIntervalMs.coerceIn(500L, 5000L))
        }
    }

    fun applyExposureIndex(newIdx: Int) {
        val clamped = newIdx.coerceIn(exposureMinIdx, exposureMaxIdx)
        exposureIndex = clamped
        lastTapInteractionMs = System.currentTimeMillis()
        activeCamera?.cameraControl?.setExposureCompensationIndex(clamped)
    }

    fun stopAndCompileTimelapse() {
        isTimelapseRunning = false
        val frames = timelapseFrames
        val tempDir = timelapseTempDir
        if (frames.size < 2) {
            Toast.makeText(context, "Capture at least 2 frames for Time-Lapse", Toast.LENGTH_SHORT).show()
            tempDir?.deleteRecursively()
            timelapseFrames = emptyList()
            return
        }
        timelapseCompiling = true
        scope.launch {
            val ratioPreset = when (frameRatios[ratioIdx].first) {
                "16:9" -> AspectRatioPreset.LANDSCAPE_16_9
                "1:1" -> AspectRatioPreset.SQUARE_1_1
                "4:3" -> AspectRatioPreset.CLASSIC_4_3
                else -> AspectRatioPreset.VERTICAL_9_16
            }
            val res = AdvancedVideoEngine.exportImageSequenceMp4(
                context = context,
                frameUris = frames,
                frameDurationMs = 95L,
                ratio = ratioPreset,
                fps = 24,
                outputPrefix = "Vreniq_TimeLapse"
            )
            timelapseCompiling = false
            runCatching { tempDir?.deleteRecursively() }
            timelapseFrames = emptyList()
            res.onSuccess { uri ->
                lastCapturedUri = uri
                lastCapturedIsVideo = true
                Toast.makeText(context, "Time-Lapse MP4 saved (${frames.size} frames)!", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, "Time-Lapse failed: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun applyZoomToCamera(targetZoom: Float) {
        val clamped = targetZoom.coerceIn(hwMinZoom.coerceAtLeast(0.5f), 50f)
        zoomRatio = clamped
        activeCamera?.cameraControl?.setZoomRatio(clamped.coerceIn(hwMinZoom, hwMaxZoom))
    }

    fun togglePauseRecording() {
        val rec = currentRecording ?: return
        if (isRecordingPaused) {
            rec.resume()
            isRecordingPaused = false
        } else {
            rec.pause()
            isRecordingPaused = true
        }
    }

    fun capturePhotoWhileRecording() {
        snapshotFlashVisible = true
        val dir = File(context.filesDir, "captures").apply { mkdirs() }
        val snapFile = File(dir, "Vreniq_Snap_${System.currentTimeMillis()}.jpg")
        val ic = activeImageCapture
        if (ic != null) {
            val outOpts = ImageCapture.OutputFileOptions.Builder(snapFile).build()
            ic.takePicture(
                outOpts,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        lastCapturedUri = Uri.fromFile(snapFile)
                        lastCapturedIsVideo = false
                        Toast.makeText(context, "Photo snapped!", Toast.LENGTH_SHORT).show()
                    }
                    override fun onError(exception: ImageCaptureException) {
                        // Graceful instant preview frame fallback while recording continues
                        val frame = primaryPreviewView.bitmap
                        if (frame != null) {
                            runCatching {
                                FileOutputStream(snapFile).use { frame.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                                lastCapturedUri = Uri.fromFile(snapFile)
                                lastCapturedIsVideo = false
                                Toast.makeText(context, "Photo snapped!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            )
        } else {
            val frame = primaryPreviewView.bitmap
            if (frame != null) {
                runCatching {
                    FileOutputStream(snapFile).use { frame.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                    lastCapturedUri = Uri.fromFile(snapFile)
                    lastCapturedIsVideo = false
                    Toast.makeText(context, "Photo snapped!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun triggerCapture() {
        val startAction: () -> Unit = {
            if (mode == CameraMode.TIMELAPSE) {
                if (isTimelapseRunning) {
                    stopAndCompileTimelapse()
                } else if (!timelapseCompiling) {
                    isTimelapseRunning = true
                    Toast.makeText(context, "Time-Lapse started (${timelapseIntervalMs / 1000f}s)", Toast.LENGTH_SHORT).show()
                }
            } else if (mode == CameraMode.VIDEO || mode == CameraMode.SLOMO || (mode == CameraMode.DUAL && isRecording)) {
                if (isRecording) {
                    currentRecording?.stop()
                    currentRecording = null
                    isRecording = false
                    isRecordingPaused = false
                } else {
                    val vc = activeVideoCapture
                    if (vc == null) {
                        Toast.makeText(context, "Video recording unavailable on this camera", Toast.LENGTH_SHORT).show()
                    } else {
                        val name = "Vreniq_Cam_${System.currentTimeMillis()}.mp4"
                        val contentValues = android.content.ContentValues().apply {
                            put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, name)
                            put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        }
                        val out = MediaStoreOutputOptions.Builder(
                            context.contentResolver,
                            android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        ).setContentValues(contentValues).build()

                        var pending = vc.output.prepareRecording(context, out)
                        if (hasAudioPerm) {
                            @SuppressLint("MissingPermission")
                            pending = pending.withAudioEnabled()
                        }
                        // Persistent recording lets user flip Front <-> Back camera seamlessly WITHOUT stopping video!
                        currentRecording = pending
                            .asPersistentRecording()
                            .start(ContextCompat.getMainExecutor(context)) { event ->
                                when (event) {
                                    is VideoRecordEvent.Start -> {
                                        isRecording = true
                                        isRecordingPaused = false
                                    }
                                    is VideoRecordEvent.Pause -> isRecordingPaused = true
                                    is VideoRecordEvent.Resume -> isRecordingPaused = false
                                    is VideoRecordEvent.Finalize -> {
                                        isRecording = false
                                        isRecordingPaused = false
                                        if (!event.hasError()) {
                                            lastCapturedUri = event.outputResults.outputUri
                                            lastCapturedIsVideo = true
                                            Toast.makeText(context, "Video saved!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Capture error: ${event.error}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                    }
                }
            } else if (mode == CameraMode.DUAL) {
                val pBmp = primaryPreviewView.bitmap
                val sBmp = secondaryPreviewView.bitmap ?: pBmp
                if (pBmp != null && sBmp != null) {
                    try {
                        val composited = CanvasRenderEngine.compositeDualPhoto(
                            primary = pBmp,
                            secondary = sBmp,
                            layout = dualLayout,
                            includeWatermark = watermarkEnabled
                        )
                        val dir = File(context.filesDir, "captures").apply { mkdirs() }
                        val outFile = File(dir, "Vreniq_Dual_${System.currentTimeMillis()}.jpg")
                        FileOutputStream(outFile).use { composited.compress(Bitmap.CompressFormat.JPEG, 94, it) }
                        lastCapturedUri = Uri.fromFile(outFile)
                        lastCapturedIsVideo = false
                        Toast.makeText(context, "Dual photo saved (${dualLayout.label})!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Dual snap failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Camera preview warming up...", Toast.LENGTH_SHORT).show()
                }
            } else {
                val ic = activeImageCapture
                if (ic == null) {
                    Toast.makeText(context, "Camera warming up...", Toast.LENGTH_SHORT).show()
                } else {
                    val dir = File(context.filesDir, "captures").apply { mkdirs() }
                    val rawFile = File(dir, "Vreniq_${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(rawFile).build()
                    ic.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                val savedFile = rawFile
                                    val needsPost = selectedFilterId != "normal" ||
                                        mode == CameraMode.PORTRAIT ||
                                        mode == CameraMode.NIGHT ||
                                        (focusModeEnabled && portraitBlur > 0.08f) ||
                                        (zoomRatio > hwMaxZoom * 1.04f) ||
                                        (useFrontCamera && mirrorSelfie) ||
                                        watermarkEnabled
                                    if (needsPost) {
                                        try {
                                            val bmp = BitmapFactory.decodeFile(rawFile.absolutePath)
                                            if (bmp != null) {
                                                var processed = bmp
                                                if (useFrontCamera && mirrorSelfie) {
                                                    processed = CanvasRenderEngine.transformBitmap(processed, flipH = true)
                                                }
                                                if (mode == CameraMode.NIGHT) {
                                                    processed = ColorGradingEngine.enhanceNightPhoto(processed)
                                                }
                                                // Apply hybrid digital zoom crop when zoomed above hardware lens max (up to 50x)
                                                val extraZoom = (zoomRatio / hwMaxZoom.coerceAtLeast(1f)).coerceAtLeast(1f)
                                                if (extraZoom > 1.04f) {
                                                    val cw = (processed.width / extraZoom).toInt().coerceAtLeast(24)
                                                    val ch = (processed.height / extraZoom).toInt().coerceAtLeast(24)
                                                    val cx = ((processed.width - cw) / 2).coerceAtLeast(0)
                                                    val cy = ((processed.height - ch) / 2).coerceAtLeast(0)
                                                    val cropped = Bitmap.createBitmap(processed, cx, cy, cw, ch)
                                                    processed = Bitmap.createScaledBitmap(cropped, processed.width, processed.height, true)
                                                }
                                                if ((mode == CameraMode.PORTRAIT || focusModeEnabled) && portraitBlur > 0.08f) {
                                                    processed = ColorGradingEngine.applyPortraitBokeh(
                                                        source = processed,
                                                        blurAmount = portraitBlur,
                                                        focusX = if (useFrontCamera && mirrorSelfie) 1f - focusNormX else focusNormX,
                                                        focusY = focusNormY,
                                                        subjectWidth = focusZoneWidth
                                                    )
                                                }
                                            if (selectedFilterId != "normal") {
                                                processed = ColorGradingEngine.applyToBitmap(
                                                    processed,
                                                    selectedFilterId,
                                                    1f,
                                                    ColorAdjustments()
                                                )
                                            }
                                            if (watermarkEnabled) {
                                                processed = CanvasRenderEngine.stampWatermark(processed)
                                            }
                                            FileOutputStream(rawFile).use { fos ->
                                                processed.compress(Bitmap.CompressFormat.JPEG, 94, fos)
                                            }
                                        }
                                    } catch (_: Exception) {}
                                }
                                lastCapturedUri = Uri.fromFile(savedFile)
                                lastCapturedIsVideo = false
                                Toast.makeText(context, "Photo captured!", Toast.LENGTH_SHORT).show()
                            }

                            override fun onError(exception: ImageCaptureException) {
                                Toast.makeText(context, "Photo failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }

        if (timerSec > 0 && !isRecording) {
            scope.launch {
                for (t in timerSec downTo 1) {
                    countdownValue = t
                    delay(1000L)
                }
                countdownValue = 0
                startAction()
            }
        } else {
            startAction()
        }
    }

    // Cheese Voice Trigger Lifecycle
    val voiceTrigger = remember {
        CheeseVoiceTrigger(
            context = context,
            onKeywordHeard = {
                scope.launch {
                    countdownValue = 1
                    delay(400)
                    countdownValue = 0
                    triggerCapture()
                }
            },
            onStatusChange = { voiceStatus = it }
        )
    }
    DisposableEffect(cheeseVoiceEnabled, hasAudioPerm) {
        if (cheeseVoiceEnabled && hasAudioPerm) {
            voiceTrigger.start()
        } else {
            voiceTrigger.stop()
        }
        onDispose { voiceTrigger.stop() }
    }

    // Bind CameraX whenever config changes (reuses activeVideoCapture when recording so Front<->Back flip is seamless!)
    LaunchedEffect(
        hasCameraPerm, mode, useFrontCamera, selectedFps, selectedRes,
        handGestureEnabled, isFocusActive, autoSubjectFocus, dualSwapFrontPrimary, proShutterIdx, proIso, proEv, proWb, proFocusDist
    ) {
        if (!hasCameraPerm) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                provider.unbindAll()
                dualStatusNote = null

                val targetFps = if (mode == CameraMode.SLOMO) {
                    if (cameraSpecs.supports120FpsSlowMo) 120 else 60
                } else selectedFps

                val previewBuilder = Preview.Builder()
                val ext = Camera2Interop.Extender(previewBuilder)
                ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, Range(targetFps.coerceAtMost(60), targetFps.coerceAtMost(60)))
                if (mode == CameraMode.NIGHT) {
                    ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, 2)
                }
                if (mode == CameraMode.PRO) {
                    val shutterNs = cameraSpecs.shutterSpeedOptionsNs.getOrNull(proShutterIdx)?.second ?: 0L
                    if (shutterNs > 0L) {
                        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                        ext.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, shutterNs)
                        ext.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, proIso)
                    } else {
                        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, proEv)
                    }
                    val awbMode = when (proWb) {
                        "Day" -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
                        "Cloud" -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
                        "Tungsten" -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
                        else -> CaptureRequest.CONTROL_AWB_MODE_AUTO
                    }
                    ext.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, awbMode)
                    if (proFocusDist > 0.05f) {
                        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                        ext.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, proFocusDist * 8f)
                    }
                }
                val preview = previewBuilder.build().also {
                    it.setSurfaceProvider(primaryPreviewView.surfaceProvider)
                }

                val ic = ImageCapture.Builder()
                    .setFlashMode(if (flashTorchMode == FlashTorchMode.AUTO) ImageCapture.FLASH_MODE_AUTO else ImageCapture.FLASH_MODE_OFF)
                    .setCaptureMode(
                        if (mode == CameraMode.NIGHT || mode == CameraMode.PORTRAIT) {
                            ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                        } else {
                            ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                        }
                    )
                    .build()
                activeImageCapture = ic

                val useFront = useFrontCamera || (mode == CameraMode.DUAL && dualSwapFrontPrimary)
                val primarySelector = if (useFront) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val needsVideoCapture = mode == CameraMode.VIDEO || mode == CameraMode.SLOMO || mode == CameraMode.DUAL || isRecording
                val vc: VideoCapture<Recorder>? = if (isRecording && activeVideoCapture != null) {
                    // Reuse live persistent VideoCapture so Front <-> Back switch doesn't stop recording!
                    activeVideoCapture
                } else if (needsVideoCapture && provider.hasCamera(primarySelector)) {
                    try {
                        val profileSupport = CameraCapabilities.detectVideoProfileSupport(context, useFront)
                        val orderedQualities = buildList {
                            if (selectedRes == "4K" && profileSupport.has4KProfile) add(Quality.UHD)
                            if (profileSupport.has1080pProfile) add(Quality.FHD)
                            if (profileSupport.has720pProfile) add(Quality.HD)
                            add(Quality.SD)
                        }
                        val qSelector = QualitySelector.fromOrderedList(
                            orderedQualities,
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                        )
                        // Always use CODEC_CAPABILITIES so CameraX inspects MediaCodecList directly
                        // instead of missing/incomplete CamcorderProfile EncoderProfiles tables.
                        val recorder = Recorder.Builder()
                            .setVideoCapabilitiesSource(Recorder.VIDEO_CAPABILITIES_SOURCE_CODEC_CAPABILITIES)
                            .setQualitySelector(qSelector)
                            .build()
                        VideoCapture.Builder(recorder)
                            .setDynamicRange(DynamicRange.SDR)
                            .build()
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
                activeVideoCapture = vc

                val groupBuilder = UseCaseGroup.Builder().addUseCase(preview).addUseCase(ic)
                if (needsVideoCapture && vc != null) {
                    groupBuilder.addUseCase(vc)
                }

                val trackSubjects = isFocusActive && autoSubjectFocus && !focusLocked && mode != CameraMode.DUAL
                if (handGestureEnabled || trackSubjects) {
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build().also {
                            val analyzer: ImageAnalysis.Analyzer = if (trackSubjects) {
                                CameraCapabilities.SubjectFocusAnalyzer { det ->
                                    val mx = if (useFront) 1f - det.centerX else det.centerX
                                    focusNormX = mx
                                    focusNormY = det.centerY
                                    focusZoneWidth = det.zoneWidth
                                    detectedSubjectLabel = det.label
                                    val now = System.currentTimeMillis()
                                    val moved = kotlin.math.abs(mx - lastAfTargetX) > 0.07f ||
                                        kotlin.math.abs(det.centerY - lastAfTargetY) > 0.07f
                                    if (moved && now - lastAutoFocusMs > 900L && primaryPreviewView.width > 0) {
                                        lastAutoFocusMs = now
                                        lastAfTargetX = mx
                                        lastAfTargetY = det.centerY
                                        val pt = primaryPreviewView.meteringPointFactory.createPoint(
                                            mx * primaryPreviewView.width,
                                            det.centerY * primaryPreviewView.height
                                        )
                                        activeCamera?.cameraControl?.startFocusAndMetering(
                                            FocusMeteringAction.Builder(pt).build()
                                        )
                                    }
                                }
                            } else {
                                CameraCapabilities.HandGestureAnalyzer {
                                    scope.launch {
                                        for (t in 3 downTo 1) {
                                            countdownValue = t
                                            delay(900L)
                                        }
                                        countdownValue = 0
                                        triggerCapture()
                                    }
                                }
                            }
                            it.setAnalyzer(analysisExecutor, analyzer)
                        }
                    groupBuilder.addUseCase(analysis)
                }

                // Dual Concurrent Front + Back camera binding when supported
                if (mode == CameraMode.DUAL && cameraSpecs.supportsDualConcurrent && provider.availableConcurrentCameraInfos.isNotEmpty()) {
                    try {
                        val backSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        val frontSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                        val secondaryPreview = Preview.Builder().build().also {
                            it.setSurfaceProvider(secondaryPreviewView.surfaceProvider)
                        }
                        val firstSel = if (dualSwapFrontPrimary) frontSelector else backSelector
                        val secondSel = if (dualSwapFrontPrimary) backSelector else frontSelector
                        val primaryGroupBuilder = UseCaseGroup.Builder().addUseCase(preview)
                        if (vc != null) {
                            primaryGroupBuilder.addUseCase(vc)
                        }
                        val singleCfg = ConcurrentCamera.SingleCameraConfig(
                            firstSel,
                            primaryGroupBuilder.build(),
                            lifecycleOwner
                        )
                        val secondCfg = ConcurrentCamera.SingleCameraConfig(
                            secondSel,
                            UseCaseGroup.Builder().addUseCase(secondaryPreview).build(),
                            lifecycleOwner
                        )
                        val cc = provider.bindToLifecycle(listOf(singleCfg, secondCfg))
                        activeCamera = cc.cameras.firstOrNull()
                    } catch (_: Exception) {
                        dualStatusNote = "Hardware dual preview unavailable — showing primary feed + layout preview"
                        activeCamera = provider.bindToLifecycle(lifecycleOwner, primarySelector, groupBuilder.build())
                    }
                } else {
                    if (mode == CameraMode.DUAL && !cameraSpecs.supportsDualConcurrent) {
                        dualStatusNote = "Single-stream device — layout ready, dual hardware requires supported phone"
                    }
                    activeCamera = provider.bindToLifecycle(lifecycleOwner, primarySelector, groupBuilder.build())
                }

                // Sync device hardware zoom limits & exposure compensation limits
                activeCamera?.cameraInfo?.zoomState?.value?.let { zs ->
                    hwMinZoom = zs.minZoomRatio.coerceAtLeast(0.4f)
                    hwMaxZoom = zs.maxZoomRatio.coerceAtLeast(1.5f)
                }
                activeCamera?.cameraInfo?.exposureState?.let { es ->
                    if (es.isExposureCompensationSupported) {
                        exposureMinIdx = es.exposureCompensationRange.lower
                        exposureMaxIdx = es.exposureCompensationRange.upper
                        exposureStepEv = es.exposureCompensationStep.toFloat().coerceAtLeast(0.1f)
                        exposureIndex = exposureIndex.coerceIn(exposureMinIdx, exposureMaxIdx)
                        activeCamera?.cameraControl?.setExposureCompensationIndex(exposureIndex)
                    }
                }
                if (activeCamera?.cameraInfo?.hasFlashUnit() == true) {
                    runCatching { activeCamera?.cameraControl?.enableTorch(flashTorchMode == FlashTorchMode.TORCH) }
                }
                activeCamera?.cameraControl?.setZoomRatio(
                    zoomRatio.coerceIn(hwMinZoom, hwMaxZoom)
                )
            } catch (_: Exception) {}
        }, ContextCompat.getMainExecutor(context))
    }

    // Apply zoom ratio immediately on lens tap
    LaunchedEffect(activeLens, activeCamera) {
        val hint = activeLens.zoomHint.coerceIn(hwMinZoom, 50f)
        zoomRatio = hint
        activeCamera?.cameraControl?.setZoomRatio(hint.coerceIn(hwMinZoom, hwMaxZoom))
    }

    if (!hasCameraPerm) {
        Box(
            modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(34.dp))
                }
                Text("Enable Pro Camera", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "Grant camera access for live 4K/60fps recording, portrait bokeh autofocus, dual front+back shooting, palm gesture shutter, and \"Cheese!\" voice capture.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("grant_camera_perm_btn")
                ) {
                    Text("Allow Camera & Mic")
                }
            }
        }
        return
    }

    val (ratioLabel, ratioVal) = frameRatios[ratioIdx]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Camera Viewport with optional Dual Layout
        val viewportMod = if (ratioVal > 0f) {
            Modifier.fillMaxWidth().aspectRatio(ratioVal.coerceIn(0.45f, 1.85f)).align(Alignment.Center)
        } else {
            Modifier.fillMaxSize()
        }

        Box(
            modifier = viewportMod
                .clip(RoundedCornerShape(if (ratioVal > 0f) 18.dp else 0.dp))
                .onSizeChanged { viewportSize = it }
        ) {
            if (mode == CameraMode.DUAL) {
                DualCameraViewport(
                    layout = dualLayout,
                    primaryView = primaryPreviewView,
                    secondaryView = secondaryPreviewView,
                    swapFrontPrimary = dualSwapFrontPrimary
                )
            } else {
                val digitalScale = (zoomRatio / hwMaxZoom.coerceAtLeast(1f)).coerceIn(1f, 12f)
                val pinchDetector = remember {
                    ScaleGestureDetector(
                        context,
                        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                            override fun onScale(detector: ScaleGestureDetector): Boolean {
                                applyZoomToCamera(zoomRatio * detector.scaleFactor)
                                showZoomSlider = true
                                return true
                            }
                        }
                    )
                }
                AndroidView(
                    factory = {
                        primaryPreviewView.apply {
                            setOnTouchListener { v, event ->
                                pinchDetector.onTouchEvent(event)
                                if (event.action == MotionEvent.ACTION_UP && !pinchDetector.isInProgress) {
                                    focusTapOffset = Offset(event.x, event.y)
                                    val vw = v.width.coerceAtLeast(1).toFloat()
                                    val vh = v.height.coerceAtLeast(1).toFloat()
                                    focusNormX = (event.x / vw).coerceIn(0.12f, 0.88f)
                                    focusNormY = (event.y / vh).coerceIn(0.12f, 0.88f)
                                    showExposureSlider = true
                                    lastTapInteractionMs = System.currentTimeMillis()
                                    if (isFocusActive) {
                                        autoSubjectFocus = false
                                        detectedSubjectLabel = "Manual"
                                    }
                                    val point = meteringPointFactory.createPoint(event.x, event.y)
                                    val builder = FocusMeteringAction.Builder(point)
                                    if (focusLocked || exposureLocked) {
                                        builder.disableAutoCancel()
                                    }
                                    activeCamera?.cameraControl?.startFocusAndMetering(builder.build())
                                    v.performClick()
                                }
                                true
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = digitalScale
                            scaleY = digitalScale
                        }
                )
            }

            // Live iPhone-style Cinematic Background-Only Bokeh Layer (keeps tapped subject + nearby same-depth plane sharp)
            val liveBlur = blurredBgBitmap
            if (isFocusActive && portraitBlur > 0.08f && mode != CameraMode.DUAL && liveBlur != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                ) {
                    drawImage(
                        image = liveBlur.asImageBitmap(),
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        alpha = (portraitBlur * 0.96f).coerceIn(0f, 0.96f)
                    )
                    val cx = size.width * focusNormX
                    val cy = size.height * focusNormY
                    val maskRadius = minOf(size.width, size.height) * (0.38f * focusZoneWidth)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black,
                                0.56f to Color.Black,
                                0.84f to Color.Black.copy(alpha = 0.45f),
                                1.0f to Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = maskRadius
                        ),
                        center = Offset(cx, cy),
                        radius = maskRadius,
                        blendMode = BlendMode.DstOut
                    )
                }
            }

            // Live Gridlines Overlay
            if (gridEnabled) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val col = Color.White.copy(alpha = 0.25f)
                    drawLine(col, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                    drawLine(col, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
                    drawLine(col, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
                    drawLine(col, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.5f)
                }
            }

            // Level Horizon Line
            if (levelEnabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(120.dp)
                        .height(1.5.dp)
                        .background(Color(0xFF26D0E3))
                )
            }

            // Subject-Tracking Focal Plane Bracket (works in Portrait + Focus Mode for Photo & Video)
            if (isFocusActive && subjectTrackingBox && mode != CameraMode.DUAL) {
                val boxW = (138f * focusZoneWidth).dp
                val boxH = (188f * (0.9f + focusZoneWidth * 0.1f)).dp
                val offsetX = if (viewportSize.width > 0) {
                    (viewportSize.width * (focusNormX - 0.5f)).roundToInt()
                } else 0
                val offsetY = if (viewportSize.height > 0) {
                    (viewportSize.height * (focusNormY - 0.5f)).roundToInt()
                } else 0
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(offsetX, offsetY) }
                        .size(width = boxW, height = boxH)
                        .border(
                            2.dp,
                            if (focusLocked) Color(0xFFFFD60A) else Color(0xFFFFC857).copy(alpha = 0.88f),
                            RoundedCornerShape(20.dp)
                        )
                ) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopCenter).offset(y = (-12).dp),
                        shape = RoundedCornerShape(6.dp),
                        color = if (focusLocked) Color(0xFFFFD60A) else Color(0xFFFFC857)
                    ) {
                        Text(
                            when {
                                focusLocked -> "AF LOCK • f/${"%.1f".format(1.4f + (1f - portraitBlur) * 14f)}"
                                autoSubjectFocus -> "AUTO • $detectedSubjectLabel • f/${"%.1f".format(1.4f + (1f - portraitBlur) * 14f)}"
                                else -> "MANUAL • f/${"%.1f".format(1.4f + (1f - portraitBlur) * 14f)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Tap-to-focus Ring (when not using the full Cinematic bracket)
            if (!isFocusActive) {
                focusTapOffset?.let { pt ->
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(pt.x.roundToInt() - 28, pt.y.roundToInt() - 28) }
                            .size(56.dp)
                            .border(2.dp, if (exposureLocked) Color(0xFFFFD60A) else Color(0xFF26D0E3), CircleShape)
                    )
                }
            }

            // iPhone-style Vertical Sun / Brightness (EV Exposure) Slider next to Tap-to-Focus Point
            if (showExposureSlider && mode != CameraMode.DUAL) {
                val rangeCount = (exposureMaxIdx - exposureMinIdx).coerceAtLeast(1).toFloat()
                val normEv = ((exposureIndex - exposureMinIdx) / rangeCount).coerceIn(0f, 1f)
                val evVal = exposureIndex * exposureStepEv
                val placeLeft = focusNormX > 0.72f
                val baseX = if (viewportSize.width > 0) {
                    val anchor = viewportSize.width * focusNormX
                    (if (placeLeft) anchor - 108f else anchor + 54f).coerceIn(14f, (viewportSize.width - 68f).coerceAtLeast(14f))
                } else 24f
                val baseY = if (viewportSize.height > 0) {
                    (viewportSize.height * focusNormY - 120f).coerceIn(110f, (viewportSize.height - 260f).coerceAtLeast(110f))
                } else 220f

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Black.copy(alpha = 0.60f),
                    border = BorderStroke(1.dp, Color(0xFFFFD60A).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .offset { IntOffset(baseX.roundToInt(), baseY.roundToInt()) }
                        .pointerInput(exposureMinIdx, exposureMaxIdx) {
                            detectVerticalDragGestures { _, dragAmount ->
                                val deltaFrac = -dragAmount / 160f
                                val cur = ((exposureIndex - exposureMinIdx) / rangeCount).coerceIn(0f, 1f)
                                val nextIdx = (exposureMinIdx + (cur + deltaFrac).coerceIn(0f, 1f) * rangeCount).roundToInt()
                                if (nextIdx != exposureIndex) {
                                    applyExposureIndex(nextIdx)
                                } else {
                                    lastTapInteractionMs = System.currentTimeMillis()
                                }
                            }
                        }
                        .testTag("cam_ev_sun_slider")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${if (evVal >= 0f) "+" else ""}${"%.1f".format(evVal)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD60A)
                        )
                        // Visual vertical brightness track + movable sun icon
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(Color.White.copy(alpha = 0.35f), RoundedCornerShape(2.dp))
                            )
                            val yOff = ((0.5f - normEv) * 86f).roundToInt()
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(0, yOff) }
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFD60A))
                                    .clickable {
                                        applyExposureIndex(0)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.BrightnessHigh,
                                    contentDescription = "Adjust exposure brightness, tap sun to reset",
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        // Quick AE-L (Exposure Lock) mini toggle inside slider pill
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(if (exposureLocked) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.18f))
                                .clickable {
                                    exposureLocked = !exposureLocked
                                    lastTapInteractionMs = System.currentTimeMillis()
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("cam_ae_lock_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (exposureLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (exposureLocked) "Unlock exposure" else "Lock exposure",
                                tint = if (exposureLocked) Color.Black else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Live 24-bin Exposure Histogram Overlay (when enabled)
            if (histogramEnabled && mode != CameraMode.DUAL) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 112.dp, end = 12.dp)
                        .size(width = 104.dp, height = 52.dp)
                        .testTag("cam_histogram_overlay")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val barW = size.width / histogramBins.size.coerceAtLeast(1)
                        histogramBins.forEachIndexed { idx, v ->
                            val bh = (v.coerceIn(0f, 1f) * size.height)
                            val col = when {
                                idx >= histogramBins.size - 2 -> Color(0xFFFFD60A)
                                idx <= 1 -> Color(0xFF4DABF7)
                                else -> Color.White.copy(alpha = 0.85f)
                            }
                            drawRect(
                                color = col,
                                topLeft = Offset(idx * barW + 0.5f, size.height - bh),
                                size = androidx.compose.ui.geometry.Size((barW - 1f).coerceAtLeast(1f), bh)
                            )
                        }
                    }
                }
            }

            // Filter live tint cue overlay
            if (selectedFilterId != "normal") {
                val preset = ColorGradingEngine.presetById(selectedFilterId).adjustments
                val tintColor = when {
                    preset.saturation < 0.1f -> Color.Black.copy(alpha = 0.25f)
                    preset.warmth > 0.15f -> Color(0xFFFFA94D).copy(alpha = 0.14f)
                    preset.warmth < -0.15f -> Color(0xFF4DABF7).copy(alpha = 0.14f)
                    preset.tint > 0.1f -> Color(0xFFE599F7).copy(alpha = 0.12f)
                    else -> Color(0xFF26D0E3).copy(alpha = 0.09f)
                }
                Box(modifier = Modifier.fillMaxSize().background(tintColor))
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Text(
                        "LUT: ${ColorGradingEngine.presetById(selectedFilterId).name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF26D0E3),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Fallback soft optical edge falloff if preview frame bitmap is not yet ready
            if (isFocusActive && portraitBlur > 0.1f && liveBlur == null && mode != CameraMode.DUAL) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = (portraitBlur * 0.28f).coerceIn(0f, 0.30f))),
                            center = Offset(size.width * focusNormX, size.height * focusNormY),
                            radius = minOf(size.width, size.height) * (0.58f * focusZoneWidth)
                        )
                    )
                }
            }

            // Brief shutter flash when snapping photo during active video recording
            if (snapshotFlashVisible) {
                Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.65f)))
            }

            // Countdown Overlay (Timer / Palm Gesture / Cheese)
            if (countdownValue > 0) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$countdownValue",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                }
            }
        }

        // Top Control Bar: Tap-to-cycle FPS, Res, Ratio, Flash & Settings Gear
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tap-to-cycle pills
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CamPill(
                        text = if (mode == CameraMode.SLOMO) (if (cameraSpecs.supports120FpsSlowMo) "120 FPS" else "60 FPS") else "$selectedFps FPS",
                        active = selectedFps >= 60 || mode == CameraMode.SLOMO,
                        testTag = "cam_fps_pill"
                    ) {
                        selectedFps = when (selectedFps) {
                            24 -> 30
                            30 -> 60
                            else -> 24
                        }
                    }
                    CamPill(
                        text = selectedRes,
                        active = selectedRes == "4K",
                        testTag = "cam_res_pill"
                    ) {
                        selectedRes = if (selectedRes == "1080p") {
                            if (cameraSpecs.supports4K) "4K" else {
                                Toast.makeText(context, "Device caps video at 1080p", Toast.LENGTH_SHORT).show()
                                "1080p"
                            }
                        } else "1080p"
                    }
                    CamPill(
                        text = ratioLabel,
                        active = false,
                        testTag = "cam_ratio_pill"
                    ) {
                        ratioIdx = (ratioIdx + 1) % frameRatios.size
                    }
                    IconButton(
                        onClick = {
                            flashTorchMode = when (flashTorchMode) {
                                FlashTorchMode.OFF -> FlashTorchMode.AUTO
                                FlashTorchMode.AUTO -> FlashTorchMode.TORCH
                                FlashTorchMode.TORCH -> FlashTorchMode.OFF
                            }
                        },
                        modifier = Modifier.testTag("cam_flash_btn")
                    ) {
                        Icon(
                            imageVector = when (flashTorchMode) {
                                FlashTorchMode.TORCH -> Icons.Rounded.FlashOn
                                FlashTorchMode.AUTO -> Icons.Rounded.FlashAuto
                                FlashTorchMode.OFF -> Icons.Rounded.FlashOff
                            },
                            contentDescription = "Cycle flash: Off, Auto Flash, Manual Torch On",
                            tint = when (flashTorchMode) {
                                FlashTorchMode.TORCH -> Color(0xFFFFD60A)
                                FlashTorchMode.AUTO -> Color(0xFF26D0E3)
                                FlashTorchMode.OFF -> Color.White
                            },
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    CamPill(
                        text = if (exposureLocked) "AE-L" else "EV",
                        active = showExposureSlider || exposureLocked || exposureIndex != 0,
                        testTag = "cam_ev_pill"
                    ) {
                        showExposureSlider = !showExposureSlider
                        lastTapInteractionMs = System.currentTimeMillis()
                    }
                }
                IconButton(
                    onClick = { showSettingsSheet = true },
                    modifier = Modifier.testTag("cam_settings_btn")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Camera settings", tint = Color.White)
                }
            }

            // Status pills (Recording timer, Zoom badge, Hand Gesture, Cheese Voice, Dual note)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRecording) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isRecordingPaused) Color(0xFFFFB703) else Color(0xFFE03131)
                    ) {
                        Text(
                            "${if (isRecordingPaused) "PAUSED" else "REC"} %02d:%02d".format(recordElapsedSec / 60, recordElapsedSec % 60),
                            style = MonoTimecodeStyle,
                            color = if (isRecordingPaused) Color.Black else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (zoomRatio > 1.05f || zoomRatio < 0.95f) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, if (zoomRatio > hwMaxZoom) Color(0xFF26D0E3) else Color(0xFFFFC857)),
                        modifier = Modifier.clickable { showZoomSlider = !showZoomSlider }
                    ) {
                        Text(
                            "${"%.1f".format(zoomRatio)}× ${if (zoomRatio > hwMaxZoom) "HYBRID" else "OPTICAL"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (zoomRatio > hwMaxZoom) Color(0xFF26D0E3) else Color(0xFFFFC857),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (handGestureEnabled) {
                    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFF26D0E3).copy(alpha = 0.25f), border = BorderStroke(1.dp, Color(0xFF26D0E3))) {
                        Text("Palm Track ON", style = MaterialTheme.typography.labelSmall, color = Color(0xFF26D0E3), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                if (cheeseVoiceEnabled) {
                    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFF2FD68B).copy(alpha = 0.25f), border = BorderStroke(1.dp, Color(0xFF2FD68B))) {
                        Text(voiceStatus, style = MaterialTheme.typography.labelSmall, color = Color(0xFF2FD68B), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                if (isFocusActive && mode != CameraMode.DUAL) {
                    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFFFFC857).copy(alpha = 0.25f), border = BorderStroke(1.dp, Color(0xFFFFC857))) {
                        Text(
                            "${if (mode == CameraMode.VIDEO || mode == CameraMode.SLOMO) "CINEMATIC" else "DEPTH"} • f/${"%.1f".format(1.4f + (1f - portraitBlur) * 14f)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFC857),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (flashTorchMode != FlashTorchMode.OFF) {
                    val col = if (flashTorchMode == FlashTorchMode.TORCH) Color(0xFFFFD60A) else Color(0xFF26D0E3)
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = col.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, col),
                        modifier = Modifier.clickable {
                            flashTorchMode = FlashTorchMode.OFF
                        }
                    ) {
                        Text(
                            text = if (flashTorchMode == FlashTorchMode.TORCH) "TORCH ON • TAP OFF" else "AUTO FLASH",
                            style = MaterialTheme.typography.labelSmall,
                            color = col,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (isTimelapseRunning || timelapseCompiling) {
                    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFFFFB703)) {
                        Text(
                            text = if (timelapseCompiling) "Compiling MP4…" else "TL • ${timelapseFrames.size} frames",
                            style = MonoTimecodeStyle,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (mode == CameraMode.NIGHT) {
                    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFF5C7CFA).copy(alpha = 0.28f), border = BorderStroke(1.dp, Color(0xFF91A7FF))) {
                        Text("NIGHT • EV+2 • DENOISE", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                if (teleprompterEnabled) {
                    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFFFFC857).copy(alpha = 0.25f), border = BorderStroke(1.dp, Color(0xFFFFC857))) {
                        Text("Prompter ON", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFC857), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
            dualStatusNote?.let { note ->
                Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.65f)) {
                    Text(note, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF7B955), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            // Teleprompter Overlay Card
            if (teleprompterEnabled) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.66f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("camera_teleprompter_overlay")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .verticalScroll(teleprompterScroll)
                        ) {
                            Text(
                                text = teleprompterText,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 32.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (!teleprompterPlaying && teleprompterScroll.value >= teleprompterScroll.maxValue) {
                                        scope.launch { teleprompterScroll.scrollTo(0) }
                                    }
                                    teleprompterPlaying = !teleprompterPlaying
                                },
                                modifier = Modifier.testTag("teleprompter_play_btn")
                            ) {
                                Icon(
                                    imageVector = if (teleprompterPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (teleprompterPlaying) "Pause script" else "Scroll script",
                                    tint = Color(0xFFFFC857)
                                )
                            }
                            Text("${"%.1f".format(teleprompterSpeed)}×", style = MonoTimecodeStyle, color = Color.White)
                            Slider(
                                value = teleprompterSpeed,
                                onValueChange = { teleprompterSpeed = it },
                                valueRange = 0.5f..3.0f,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { showTeleprompterDialog = true },
                                modifier = Modifier.testTag("teleprompter_edit_btn")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit script", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Studio Camera Deck
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.58f))
                .padding(bottom = 14.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Cinematic Focus / Background Blur Panel (Photo, Portrait, Video, Slo-Mo, Pro)
            AnimatedVisibility(visible = isFocusActive && mode != CameraMode.DUAL) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, tint = Color(0xFFFFC857), modifier = Modifier.size(18.dp))
                        Text("Blur", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Slider(
                            value = portraitBlur,
                            onValueChange = { portraitBlur = it },
                            colors = SliderDefaults.colors(thumbColor = Color(0xFFFFC857), activeTrackColor = Color(0xFFFFC857)),
                            modifier = Modifier.weight(1f).testTag("cam_focus_blur_slider")
                        )
                        Text("f/${"%.1f".format(1.4f + (1f - portraitBlur) * 14f)}", style = MonoTimecodeStyle, color = Color(0xFFFFC857))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CamPill(
                            if (autoSubjectFocus) "Auto: $detectedSubjectLabel" else "Auto Track",
                            autoSubjectFocus && !focusLocked,
                            testTag = "cam_auto_focus_pill"
                        ) {
                            autoSubjectFocus = true
                            focusLocked = false
                            activeCamera?.cameraControl?.cancelFocusAndMetering()
                        }
                        CamPill("Tight", kotlin.math.abs(focusZoneWidth - 0.72f) < 0.08f) {
                            autoSubjectFocus = false
                            focusZoneWidth = 0.72f
                        }
                        CamPill("Plane", kotlin.math.abs(focusZoneWidth - 1.0f) < 0.08f) {
                            autoSubjectFocus = false
                            focusZoneWidth = 1.0f
                        }
                        CamPill("Wide", kotlin.math.abs(focusZoneWidth - 1.38f) < 0.08f) {
                            autoSubjectFocus = false
                            focusZoneWidth = 1.38f
                        }
                        CamPill(if (focusLocked) "AF Locked" else "AF Lock", focusLocked, testTag = "cam_af_lock_pill") {
                            focusLocked = !focusLocked
                            if (!focusLocked) {
                                activeCamera?.cameraControl?.cancelFocusAndMetering()
                            } else {
                                val vw = primaryPreviewView.width.coerceAtLeast(1).toFloat()
                                val vh = primaryPreviewView.height.coerceAtLeast(1).toFloat()
                                val pt = primaryPreviewView.meteringPointFactory.createPoint(focusNormX * vw, focusNormY * vh)
                                activeCamera?.cameraControl?.startFocusAndMetering(
                                    FocusMeteringAction.Builder(pt).disableAutoCancel().build()
                                )
                            }
                        }
                        CamPill("Center", false) {
                            focusNormX = 0.5f
                            focusNormY = 0.45f
                        }
                    }
                }
            }

            AnimatedVisibility(visible = mode == CameraMode.DUAL) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DualCameraLayout.entries.forEach { layout ->
                        CamPill(text = layout.label, active = dualLayout == layout) { dualLayout = layout }
                    }
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(99.dp)).clickable { dualSwapFrontPrimary = !dualSwapFrontPrimary }.testTag("dual_swap_btn"),
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "Swap front and back position", tint = Color.White, modifier = Modifier.size(15.dp))
                            Text("Swap", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = mode == CameraMode.PRO) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CamPill("S: ${cameraSpecs.shutterSpeedOptionsNs[proShutterIdx].first}", proShutterIdx != 0) {
                            proShutterIdx = (proShutterIdx + 1) % cameraSpecs.shutterSpeedOptionsNs.size
                        }
                        CamPill("ISO $proIso", proIso != 200) {
                            proIso = when (proIso) { 100 -> 200; 200 -> 400; 400 -> 800; 800 -> 1600; 1600 -> 3200; else -> 100 }
                        }
                        CamPill("EV ${if (proEv >= 0) "+$proEv" else "$proEv"}", proEv != 0) {
                            proEv = if (proEv >= 3) -3 else proEv + 1
                        }
                        CamPill("WB: $proWb", proWb != "Auto") {
                            proWb = when (proWb) { "Auto" -> "Day"; "Day" -> "Cloud"; "Cloud" -> "Tungsten"; else -> "Auto" }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("MF", style = MonoTimecodeStyle, color = Color(0xFF26D0E3))
                        Slider(value = proFocusDist, onValueChange = { proFocusDist = it }, modifier = Modifier.weight(1f))
                        Text(if (proFocusDist < 0.05f) "Auto" else "${(proFocusDist * 100).toInt()}%", style = MonoTimecodeStyle, color = Color.White)
                    }
                }
            }

            AnimatedVisibility(visible = mode == CameraMode.TIMELAPSE) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Timelapse, contentDescription = null, tint = Color(0xFFFFC857), modifier = Modifier.size(18.dp))
                    Text("Interval:", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    listOf(500L to "0.5s", 1000L to "1s", 2000L to "2s", 5000L to "5s").forEach { (ms, lbl) ->
                        CamPill(lbl, timelapseIntervalMs == ms, testTag = "tl_interval_$lbl") {
                            timelapseIntervalMs = ms
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showFiltersBar) {
                LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ColorGradingEngine.presets) { preset ->
                        CamPill(preset.name, selectedFilterId == preset.id) { selectedFilterId = preset.id }
                    }
                }
            }

            // Super Zoom Slider (smooth continuous zoom up to 50x Hybrid)
            AnimatedVisibility(visible = showZoomSlider) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${"%.1f".format(zoomRatio)}×", style = MonoTimecodeStyle, color = if (zoomRatio > hwMaxZoom) Color(0xFF26D0E3) else Color(0xFFFFC857))
                    Slider(
                        value = zoomRatio,
                        onValueChange = { applyZoomToCamera(it) },
                        valueRange = hwMinZoom.coerceAtLeast(0.5f)..50f,
                        colors = SliderDefaults.colors(
                            thumbColor = if (zoomRatio > hwMaxZoom) Color(0xFF26D0E3) else Color(0xFFFFC857),
                            activeTrackColor = if (zoomRatio > hwMaxZoom) Color(0xFF26D0E3) else Color(0xFFFFC857)
                        ),
                        modifier = Modifier.weight(1f).testTag("cam_zoom_slider")
                    )
                    CamPill("1×", false) { applyZoomToCamera(1f) }
                }
            }

            // Lens & Super Zoom Preset Row (0.5x -> 1x -> 2x -> 5x -> 10x -> 20x -> 50x)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                cameraSpecs.lenses.forEachIndexed { index, lens ->
                    val selected = index == selectedLensIndex && kotlin.math.abs(zoomRatio - lens.zoomHint) < 0.35f
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(if (selected) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color(0xFFFFC857) else Color.White.copy(alpha = 0.2f))
                            .clickable {
                                selectedLensIndex = index
                                applyZoomToCamera(lens.zoomHint)
                            }
                            .testTag("lens_${lens.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            lens.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.Black else Color.White
                        )
                    }
                }
                listOf(5f, 10f, 20f, 50f).forEach { z ->
                    val active = kotlin.math.abs(zoomRatio - z) < 0.6f
                    CamPill(
                        text = "${z.toInt()}×",
                        active = active,
                        testTag = "cam_zoom_${z.toInt()}x"
                    ) {
                        applyZoomToCamera(z)
                        showZoomSlider = true
                    }
                }
            }

            // Mode Carousel
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CameraMode.entries.forEach { m ->
                    val sel = m == mode
                    Text(
                        text = m.label.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sel) Color(0xFFFFC857) else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clickable { mode = m }
                            .padding(vertical = 4.dp)
                            .testTag("cam_mode_${m.name.lowercase()}")
                    )
                }
            }

            // Shutter Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Slot 1: While Recording -> Pause/Resume button! Otherwise Last capture thumbnail / Live Filters
                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isRecordingPaused) Color(0xFFFFB703) else Color.White.copy(alpha = 0.20f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            .clickable { togglePauseRecording() }
                            .testTag("cam_pause_rec_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecordingPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (isRecordingPaused) "Resume video recording" else "Pause video recording",
                            tint = if (isRecordingPaused) Color.Black else Color.White
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (lastCapturedUri == null && showFiltersBar) Color(0xFF26D0E3).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.16f))
                            .border(
                                1.5.dp,
                                if (lastCapturedUri == null && showFiltersBar) Color(0xFF26D0E3) else Color.White.copy(alpha = 0.6f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                val uri = lastCapturedUri
                                if (uri != null) {
                                    if (lastCapturedIsVideo) onCapturedVideoToEditor(uri)
                                    else onCapturedPhotoToEditor(uri)
                                } else {
                                    showFiltersBar = !showFiltersBar
                                }
                            }
                            .testTag("cam_last_capture_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (lastCapturedUri != null) {
                            if (!lastCapturedIsVideo) {
                                AsyncImage(
                                    model = lastCapturedUri,
                                    contentDescription = "Open last captured photo in editor",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Videocam,
                                    contentDescription = "Open last video in editor",
                                    tint = Color(0xFF26D0E3)
                                )
                            }
                        } else {
                            Icon(
                                Icons.Rounded.FilterVintage,
                                contentDescription = "Live camera filters",
                                tint = if (showFiltersBar) Color(0xFF26D0E3) else Color.White
                            )
                        }
                    }
                }

                // Slot 2: Dedicated Auto Focus / Cinematic Depth Mode (works in Photo + Video!)
                IconButton(
                    onClick = {
                        focusModeEnabled = !focusModeEnabled
                        if (focusModeEnabled) {
                            autoSubjectFocus = true
                            focusLocked = false
                            showFiltersBar = false
                        }
                    },
                    modifier = Modifier.testTag("cam_focus_btn")
                ) {
                    Icon(
                        Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Cinematic auto focus and background blur",
                        tint = if (isFocusActive) Color(0xFFFFC857) else Color.White
                    )
                }

                // Main Shutter Button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(if (isRecording || isTimelapseRunning) RoundedCornerShape(10.dp) else CircleShape)
                        .background(
                            when {
                                isRecording || isTimelapseRunning -> Color(0xFFE03131)
                                mode == CameraMode.VIDEO || mode == CameraMode.SLOMO || mode == CameraMode.TIMELAPSE -> Color(0xFFFF4D35)
                                mode == CameraMode.NIGHT -> Color(0xFF748FFC)
                                else -> Color.White
                            }
                        )
                        .clickable { triggerCapture() }
                        .testTag("cam_shutter_btn")
                )

                // Flip Front / Back Camera (works seamlessly EVEN while recording video!)
                IconButton(onClick = { useFrontCamera = !useFrontCamera }, modifier = Modifier.testTag("cam_flip_btn")) {
                    Icon(
                        Icons.Rounded.Cameraswitch,
                        contentDescription = if (isRecording) "Switch camera seamlessly while recording" else "Switch front and back camera",
                        tint = if (isRecording) Color(0xFFFFC857) else Color.White
                    )
                }

                // Right Slot: While Recording -> Snap Photo button! Otherwise quick zoom/lens cycle
                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { capturePhotoWhileRecording() }
                            .testTag("cam_snap_while_rec_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PhotoCamera,
                            contentDescription = "Snap photo while recording video",
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable {
                                showZoomSlider = !showZoomSlider
                            }
                            .testTag("cam_zoom_toggle_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (zoomRatio >= 10f) "${zoomRatio.toInt()}×" else "${"%.1f".format(zoomRatio)}×",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (zoomRatio > hwMaxZoom) Color(0xFF26D0E3) else Color.White
                        )
                    }
                }
            }
        }
    }

    // Camera Settings Sheet (Hand Track, Cheese Voice, Grid, Level, Timer, Watermark)
    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Camera Settings", style = MaterialTheme.typography.headlineMedium)
                    IconButton(onClick = { showSettingsSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                SettingSwitchRow(
                    icon = Icons.Rounded.PanTool,
                    title = "Hand Palm Gesture Trigger",
                    subtitle = "Show open hand to camera to auto-start 3s capture countdown",
                    checked = handGestureEnabled,
                    onCheckedChange = { handGestureEnabled = it }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.Mic,
                    title = "\"Cheese!\" Voice Shutter",
                    subtitle = "Say \"Cheese\", \"Click\", or \"Action\" to shoot hands-free",
                    checked = cheeseVoiceEnabled,
                    onCheckedChange = { enable ->
                        if (enable && !hasAudioPerm) {
                            permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                        }
                        cheeseVoiceEnabled = enable
                    }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.GridOn,
                    title = "Rule-of-Thirds Grid",
                    subtitle = "Show alignment grid lines inside viewfinder",
                    checked = gridEnabled,
                    onCheckedChange = { gridEnabled = it }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.CenterFocusStrong,
                    title = "Horizon Level & Subject Box",
                    subtitle = "Keep training subjects & horizon balanced",
                    checked = levelEnabled,
                    onCheckedChange = { levelEnabled = it; subjectTrackingBox = it }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.Cameraswitch,
                    title = "Mirror Front Selfie",
                    subtitle = "Save front-camera photos flipped like the preview",
                    checked = mirrorSelfie,
                    onCheckedChange = { mirrorSelfie = it }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.Subtitles,
                    title = "Teleprompter Script Overlay",
                    subtitle = "Floating auto-scrolling script so you can read while recording",
                    checked = teleprompterEnabled,
                    onCheckedChange = { teleprompterEnabled = it }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.BarChart,
                    title = "Live Exposure Histogram",
                    subtitle = "Real-time luma balance graph in viewfinder",
                    checked = histogramEnabled,
                    onCheckedChange = { histogramEnabled = it }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.PhotoCamera,
                    title = "Vreniq Watermark Stamp",
                    subtitle = "Off by default — turn off anytime to remove watermark",
                    checked = watermarkEnabled,
                    onCheckedChange = onWatermarkToggle
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null)
                    Text("Timer", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    listOf(0, 3, 5, 10).forEach { sec ->
                        FilterChip(
                            selected = timerSec == sec,
                            onClick = { timerSec = sec },
                            label = { Text(if (sec == 0) "Off" else "${sec}s") }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showTeleprompterDialog) {
        var draft by remember(teleprompterText) { mutableStateOf(teleprompterText) }
        AlertDialog(
            onDismissRequest = { showTeleprompterDialog = false },
            title = { Text("Teleprompter Script") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 5,
                    maxLines = 9,
                    label = { Text("Type or paste your script") },
                    modifier = Modifier.fillMaxWidth().testTag("teleprompter_script_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        teleprompterText = draft.trim().ifBlank { teleprompterText }
                        scope.launch { teleprompterScroll.scrollTo(0) }
                        showTeleprompterDialog = false
                    },
                    modifier = Modifier.testTag("teleprompter_save_btn")
                ) { Text("Save Script") }
            },
            dismissButton = {
                TextButton(onClick = { showTeleprompterDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DualCameraViewport(
    layout: DualCameraLayout,
    primaryView: PreviewView,
    secondaryView: PreviewView,
    swapFrontPrimary: Boolean
) {
    when (layout) {
        DualCameraLayout.SPLIT_TOP_BOTTOM -> Column(Modifier.fillMaxSize()) {
            AndroidView({ primaryView }, modifier = Modifier.weight(1f).fillMaxWidth())
            Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White))
            AndroidView({ secondaryView }, modifier = Modifier.weight(1f).fillMaxWidth())
        }

        DualCameraLayout.SPLIT_LEFT_RIGHT -> Row(Modifier.fillMaxSize()) {
            AndroidView({ primaryView }, modifier = Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.width(2.dp).fillMaxHeight().background(Color.White))
            AndroidView({ secondaryView }, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        DualCameraLayout.FULL_ROUND_PIP -> Box(Modifier.fillMaxSize()) {
            AndroidView({ primaryView }, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 72.dp, end = 16.dp)
                    .size(122.dp)
                    .clip(CircleShape)
                    .border(3.dp, Color.White, CircleShape)
            ) {
                AndroidView({ secondaryView }, modifier = Modifier.fillMaxSize())
            }
        }

        DualCameraLayout.FULL_RECT_PIP -> Box(Modifier.fillMaxSize()) {
            AndroidView({ primaryView }, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 72.dp, start = 16.dp)
                    .size(width = 112.dp, height = 152.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.5.dp, Color.White, RoundedCornerShape(18.dp))
            ) {
                AndroidView({ secondaryView }, modifier = Modifier.fillMaxSize())
            }
        }

        DualCameraLayout.STACKED_FRAME -> Box(Modifier.fillMaxSize().background(Color(0xFF0C0C10)).padding(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                AndroidView({ primaryView }, modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)))
                AndroidView({ secondaryView }, modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)))
            }
        }
    }
}

@Composable
private fun CamPill(
    text: String,
    active: Boolean,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it },
        shape = RoundedCornerShape(99.dp),
        color = if (active) Color(0xFFFFC857) else Color.Black.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, if (active) Color(0xFFFFC857) else Color.White.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) Color.Black else Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
