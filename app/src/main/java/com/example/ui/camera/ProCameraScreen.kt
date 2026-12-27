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
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ConcurrentCamera
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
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
import androidx.compose.material.icons.rounded.BlurOn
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
import androidx.compose.material.icons.rounded.LocalFlorist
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import com.example.media.CameraAiEngine
import com.example.media.RealSubjectTrackerAnalyzer
import com.example.media.SubjectKind
import com.example.media.TrackedSubject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.hypot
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
    val physicalLenses = cameraSpecs.physicalLenses
    var selectedLensIndex by remember {
        mutableIntStateOf(physicalLenses.indexOfFirst { it.option == CameraLensOption.WIDE }.coerceAtLeast(0))
    }
    val activePhysicalLens = physicalLenses.getOrElse(selectedLensIndex) {
        physicalLenses.first()
    }
    val activeLens = activePhysicalLens.option
    val activeLensCameraId = if (!useFrontCamera && mode != CameraMode.DUAL) activePhysicalLens.cameraId else null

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

    // Cinematic Focus & Real On-Device Face + Body Tracking (ML Kit)
    var focusModeEnabled by remember { mutableStateOf(false) }
    var autoSubjectTracking by remember { mutableStateOf(true) }
    var showBodySkeleton by remember { mutableStateOf(false) }
    var stabilizationEnabled by remember { mutableStateOf(true) }
    var portraitBlur by remember { mutableFloatStateOf(0.55f) } // 0=f/16 sharp .. 1=f/1.4 creamy bokeh
    var showBlurSlider by remember { mutableStateOf(true) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var focusNormX by remember { mutableFloatStateOf(0.5f) }
    var focusNormY by remember { mutableFloatStateOf(0.45f) }
    var focusLocked by remember { mutableStateOf(false) }
    var lockedSubjectId by remember { mutableStateOf<String?>(null) }
    var trackedSubjects by remember { mutableStateOf<List<TrackedSubject>>(emptyList()) }
    var lastAutoFocusMs by remember { mutableStateOf(0L) }
    var lastAutoFocusPt by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var hardwareBokehActive by remember { mutableStateOf(false) }
    var cachedExtManager by remember { mutableStateOf<ExtensionsManager?>(null) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val isFocusActive = mode == CameraMode.PORTRAIT || mode == CameraMode.CINEMATIC || focusModeEnabled

    // 50x Hybrid Super Zoom (smooth animated lens ramp + pinch/slider)
    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var hwMinZoom by remember { mutableFloatStateOf(cameraSpecs.minZoomRatio) }
    var hwMaxZoom by remember { mutableFloatStateOf(cameraSpecs.maxZoomRatio) }
    var showZoomSlider by remember { mutableStateOf(false) }
    var zoomAnimJob by remember { mutableStateOf<Job?>(null) }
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

    // iOS 27 Frosted Glass UI State
    var showIosControlsMenu by remember { mutableStateOf(false) }
    var showIosTopCustomizer by remember { mutableStateOf(false) }
    var pinnedTopControls by remember { mutableStateOf(DefaultTopPinnedControls) }
    var livePhotoEnabled by remember { mutableStateOf(false) }
    var macroModeEnabled by remember { mutableStateOf(false) }
    var photoFormat by remember { mutableStateOf(PhotoCaptureFormat.HEIF) }
    var photoResolutionMp by remember { mutableIntStateOf(24) }
    var activeStyleName by remember { mutableStateOf("Standard") }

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
    var dualHardwareActive by remember { mutableStateOf(false) }
    var cameraErrorMessage by remember { mutableStateOf<String?>(null) }
    var cameraStreamReady by remember { mutableStateOf(false) }
    var cameraRetryTick by remember { mutableIntStateOf(0) }

    val primaryPreviewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val secondaryPreviewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val subjectAnalyzer = remember {
        RealSubjectTrackerAnalyzer(
            isFrontCamera = { useFrontCamera || (mode == CameraMode.DUAL && dualSwapFrontPrimary) },
            onSubjectsUpdated = { list ->
                trackedSubjects = list
            }
        )
    }

    // Automatically track & drive real CameraX AF/AE metering onto the detected Face/Body
    LaunchedEffect(trackedSubjects, autoSubjectTracking, focusLocked, mode, lockedSubjectId) {
        if ((!autoSubjectTracking && mode != CameraMode.CINEMATIC) || focusLocked || mode == CameraMode.DUAL) return@LaunchedEffect
        val cam = activeCamera ?: return@LaunchedEffect
        if (primaryPreviewView.width <= 0 || primaryPreviewView.height <= 0) return@LaunchedEffect

        // Priority: user-locked subject -> largest face -> primary full body
        val primary = lockedSubjectId?.let { id -> trackedSubjects.firstOrNull { it.id == id } }
            ?: trackedSubjects.firstOrNull { it.kind == SubjectKind.FACE }
            ?: trackedSubjects.firstOrNull { it.kind == SubjectKind.BODY }
            ?: return@LaunchedEffect

        val cx = primary.centerX.coerceIn(0.08f, 0.92f)
        val cy = primary.centerY.coerceIn(0.08f, 0.92f)
        focusNormX = cx
        focusNormY = cy

        val now = System.currentTimeMillis()
        val moved = hypot(cx - lastAutoFocusPt.x, cy - lastAutoFocusPt.y)
        if (now - lastAutoFocusMs >= 720L && moved > 0.045f) {
            lastAutoFocusMs = now
            lastAutoFocusPt = Offset(cx, cy)
            runCatching {
                val pt = primaryPreviewView.meteringPointFactory.createPoint(
                    cx * primaryPreviewView.width,
                    cy * primaryPreviewView.height
                )
                cam.cameraControl.startFocusAndMetering(
                    FocusMeteringAction.Builder(pt).setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS).build()
                )
            }
        }
    }

    LaunchedEffect(useFrontCamera, mode) {
        trackedSubjects = emptyList()
        lockedSubjectId = null
        if (mode == CameraMode.CINEMATIC) {
            autoSubjectTracking = true
            stabilizationEnabled = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            zoomAnimJob?.cancel()
            subjectAnalyzer.close()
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

    // Auto-hide transient tap-to-focus ring & exposure slider after idle (unless AE/AF locked)
    LaunchedEffect(focusTapOffset, lastTapInteractionMs, exposureLocked, focusLocked) {
        if (focusTapOffset != null && !exposureLocked && !focusLocked) {
            delay(2200L)
            if (System.currentTimeMillis() - lastTapInteractionMs >= 2100L) {
                focusTapOffset = null
            }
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
        zoomAnimJob?.cancel()
        val clamped = targetZoom.coerceIn(hwMinZoom.coerceAtLeast(0.5f), 50f)
        zoomRatio = clamped
        activeCamera?.cameraControl?.setZoomRatio(clamped.coerceIn(hwMinZoom, hwMaxZoom))
    }

    fun smoothZoomTo(targetZoom: Float) {
        val start = zoomRatio
        val end = targetZoom.coerceIn(hwMinZoom.coerceAtLeast(0.5f), 50f)
        if (abs(end - start) < 0.03f) {
            applyZoomToCamera(end)
            return
        }
        zoomAnimJob?.cancel()
        zoomAnimJob = scope.launch {
            val steps = 14
            val frameMs = 15L
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val eased = 1f - (1f - t) * (1f - t) * (1f - t) // smooth ease-out cubic
                val z = start + (end - start) * eased
                zoomRatio = z
                activeCamera?.cameraControl?.setZoomRatio(z.coerceIn(hwMinZoom, hwMaxZoom))
                delay(frameMs)
            }
            zoomRatio = end
            activeCamera?.cameraControl?.setZoomRatio(end.coerceIn(hwMinZoom, hwMaxZoom))
        }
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
            } else if (mode == CameraMode.VIDEO || mode == CameraMode.CINEMATIC || mode == CameraMode.SLOMO || (mode == CameraMode.DUAL && isRecording)) {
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
                                    mode == CameraMode.CINEMATIC ||
                                    mode == CameraMode.NIGHT ||
                                    (focusModeEnabled && portraitBlur > 0.06f) ||
                                    (zoomRatio > hwMaxZoom * 1.04f) ||
                                    (useFrontCamera && mirrorSelfie) ||
                                    watermarkEnabled
                                if (!needsPost) {
                                    lastCapturedUri = Uri.fromFile(savedFile)
                                    lastCapturedIsVideo = false
                                    Toast.makeText(context, "Photo captured!", Toast.LENGTH_SHORT).show()
                                    return
                                }
                                val snapBlur = portraitBlur
                                val snapFocusX = if (useFrontCamera && mirrorSelfie) 1f - focusNormX else focusNormX
                                val snapFocusY = focusNormY
                                val snapFilter = selectedFilterId
                                val snapHwBokeh = hardwareBokehActive
                                val snapMode = mode
                                val snapMirror = useFrontCamera && mirrorSelfie
                                val snapZoom = zoomRatio
                                val snapHwMax = hwMaxZoom
                                val snapWatermark = watermarkEnabled
                                scope.launch(Dispatchers.IO) {
                                    try {
                                        val bmp = BitmapFactory.decodeFile(savedFile.absolutePath)
                                        if (bmp != null) {
                                            var processed = bmp
                                            if (snapMirror) {
                                                processed = CanvasRenderEngine.transformBitmap(processed, flipH = true)
                                            }
                                            if (snapMode == CameraMode.NIGHT) {
                                                processed = ColorGradingEngine.enhanceNightPhoto(processed)
                                            }
                                            // Apply hybrid digital zoom crop when zoomed above hardware lens max (up to 50x)
                                            val extraZoom = (snapZoom / snapHwMax.coerceAtLeast(1f)).coerceAtLeast(1f)
                                            if (extraZoom > 1.04f) {
                                                val cw = (processed.width / extraZoom).toInt().coerceAtLeast(24)
                                                val ch = (processed.height / extraZoom).toInt().coerceAtLeast(24)
                                                val cx = ((processed.width - cw) / 2).coerceAtLeast(0)
                                                val cy = ((processed.height - ch) / 2).coerceAtLeast(0)
                                                val cropped = Bitmap.createBitmap(processed, cx, cy, cw, ch)
                                                processed = Bitmap.createScaledBitmap(cropped, processed.width, processed.height, true)
                                            }
                                            // Real ML Kit person-segmentation background blur scaled by adjustable Depth slider!
                                            if (!snapHwBokeh && (snapMode == CameraMode.PORTRAIT || snapMode == CameraMode.CINEMATIC || focusModeEnabled) && snapBlur > 0.06f) {
                                                processed = CameraAiEngine.applyRealPersonPortraitBlur(
                                                    source = processed,
                                                    blurAmount = snapBlur,
                                                    focusX = snapFocusX,
                                                    focusY = snapFocusY
                                                )
                                            }
                                            if (snapFilter != "normal") {
                                                processed = ColorGradingEngine.applyToBitmap(
                                                    processed,
                                                    snapFilter,
                                                    1f,
                                                    ColorAdjustments()
                                                )
                                            }
                                            if (snapWatermark) {
                                                processed = CanvasRenderEngine.stampWatermark(processed)
                                            }
                                            FileOutputStream(savedFile).use { fos ->
                                                processed.compress(Bitmap.CompressFormat.JPEG, 94, fos)
                                            }
                                        }
                                    } catch (_: Exception) {}
                                    withContext(Dispatchers.Main) {
                                        lastCapturedUri = Uri.fromFile(savedFile)
                                        lastCapturedIsVideo = false
                                        val msg = if (!snapHwBokeh && (snapMode == CameraMode.PORTRAIT || snapMode == CameraMode.CINEMATIC)) {
                                            "Saved with Depth f/${"%.1f".format(1.4f + (1f - snapBlur) * 14f)}!"
                                        } else {
                                            "Photo captured!"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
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

    // Observe live PreviewView stream state so we never stay stuck on a silent black screen
    DisposableEffect(primaryPreviewView, lifecycleOwner) {
        val obs = androidx.lifecycle.Observer<PreviewView.StreamState> { state ->
            cameraStreamReady = (state == PreviewView.StreamState.STREAMING)
            if (cameraStreamReady) {
                cameraErrorMessage = null
            }
        }
        primaryPreviewView.previewStreamState.observe(lifecycleOwner, obs)
        onDispose {
            primaryPreviewView.previewStreamState.removeObserver(obs)
        }
    }

    // Keep hardware min/max zoom bounds live-synced even if zoomState was null right after bind
    DisposableEffect(activeCamera, lifecycleOwner) {
        val cam = activeCamera ?: return@DisposableEffect onDispose {}
        val obs = androidx.lifecycle.Observer<androidx.camera.core.ZoomState> { zs ->
            hwMinZoom = zs.minZoomRatio.coerceAtLeast(0.4f)
            hwMaxZoom = zs.maxZoomRatio.coerceAtLeast(1.5f)
        }
        cam.cameraInfo.zoomState.observe(lifecycleOwner, obs)
        onDispose {
            cam.cameraInfo.zoomState.removeObserver(obs)
        }
    }

    // Release CameraX & ML Kit analyzers cleanly when leaving Camera tab
    DisposableEffect(Unit) {
        onDispose {
            runCatching { subjectAnalyzer.close() }
            runCatching { analysisExecutor.shutdown() }
            runCatching {
                val p = ProcessCameraProvider.getInstance(context).get()
                if (!isRecording) p.unbindAll()
            }
        }
    }

    // Load ExtensionsManager lazily ONCE without triggering a double unbind/rebind race on startup
    LaunchedEffect(hasCameraPerm) {
        if (!hasCameraPerm || cachedExtManager != null) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val p = providerFuture.get()
                val extFuture = ExtensionsManager.getInstanceAsync(context, p)
                extFuture.addListener({
                    runCatching { cachedExtManager = extFuture.get() }
                }, ContextCompat.getMainExecutor(context))
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // If camera permission is granted but no frame arrives within 4s, switch COMPATIBLE <-> retry cleanly once
    LaunchedEffect(hasCameraPerm, cameraRetryTick, useFrontCamera, mode) {
        if (!hasCameraPerm) return@LaunchedEffect
        delay(4200L)
        if (!cameraStreamReady && cameraErrorMessage == null) {
            if (primaryPreviewView.implementationMode == PreviewView.ImplementationMode.PERFORMANCE) {
                primaryPreviewView.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                cameraRetryTick++
            } else {
                cameraErrorMessage = "Camera preview took too long to start. Tap Retry to re-open the lens."
            }
        }
    }

    // Bind CameraX whenever config or physical lens changes with a 5-tier hardware-safe fallback ladder
    LaunchedEffect(
        hasCameraPerm, mode, useFrontCamera, activeLensCameraId, selectedFps, selectedRes, stabilizationEnabled,
        autoSubjectTracking, handGestureEnabled, dualSwapFrontPrimary, proShutterIdx, proIso, proEv, proWb, proFocusDist, cameraRetryTick
    ) {
        if (!hasCameraPerm) return@LaunchedEffect
        cameraErrorMessage = null
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                provider.unbindAll()
                dualStatusNote = null
                dualHardwareActive = false
                hardwareBokehActive = false

                val wantFront = useFrontCamera || (mode == CameraMode.DUAL && dualSwapFrontPrimary)
                val targetPhysId = if (!wantFront && mode != CameraMode.DUAL) activeLensCameraId else null
                val hasPhysicalMatch = targetPhysId != null && runCatching {
                    provider.availableCameraInfos.any {
                        Camera2CameraInfo.from(it).cameraId == targetPhysId
                    }
                }.getOrDefault(false)

                val primarySelector = when {
                    wantFront && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    hasPhysicalMatch && targetPhysId != null -> CameraSelector.Builder()
                        .addCameraFilter { infos ->
                            infos.filter {
                                runCatching { Camera2CameraInfo.from(it).cameraId == targetPhysId }.getOrDefault(false)
                            }.ifEmpty { infos }
                        }
                        .build()
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> {
                        cameraErrorMessage = "No camera hardware detected on this device."
                        return@addListener
                    }
                }
                val resolvedFront = wantFront && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)

                // Query device-supported AE FPS ranges so we NEVER force an unsupported Range that blacks out the sensor
                val supportedFpsRanges: List<Range<Int>> = runCatching {
                    val cm = context.getSystemService(android.content.Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
                    val targetFacing = if (resolvedFront) android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT
                    else android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
                    val id = cm.cameraIdList.firstOrNull { cid ->
                        cm.getCameraCharacteristics(cid).get(android.hardware.camera2.CameraCharacteristics.LENS_FACING) == targetFacing
                    }
                    if (id != null) {
                        cm.getCameraCharacteristics(id)
                            .get(android.hardware.camera2.CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                            ?.toList()
                            .orEmpty()
                    } else emptyList()
                }.getOrDefault(emptyList())

                fun buildPreview(withInteropOptions: Boolean): Preview {
                    val pb = Preview.Builder()
                    if (withInteropOptions) {
                        val ext = Camera2Interop.Extender(pb)
                        val targetFps = if (mode == CameraMode.SLOMO) {
                            if (cameraSpecs.supports120FpsSlowMo) 120 else 60
                        } else selectedFps
                        if (targetFps >= 60) {
                            val best60 = supportedFpsRanges.firstOrNull { it.upper >= 60 && it.lower <= 30 }
                                ?: supportedFpsRanges.firstOrNull { it.upper >= 60 }
                            if (best60 != null) {
                                ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, best60)
                            }
                        }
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
                    }
                    return pb.build().also {
                        it.setSurfaceProvider(primaryPreviewView.surfaceProvider)
                    }
                }

                val ic = ImageCapture.Builder()
                    .setFlashMode(if (flashTorchMode == FlashTorchMode.AUTO) ImageCapture.FLASH_MODE_AUTO else ImageCapture.FLASH_MODE_OFF)
                    .setCaptureMode(
                        if (mode == CameraMode.PHOTO || mode == CameraMode.NIGHT || mode == CameraMode.PORTRAIT) {
                            ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                        } else {
                            ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                        }
                    )
                    .build()
                activeImageCapture = ic

                val needsVideoCapture = mode == CameraMode.VIDEO || mode == CameraMode.CINEMATIC || mode == CameraMode.SLOMO || mode == CameraMode.DUAL || isRecording
                val vc: VideoCapture<Recorder>? = if (isRecording && activeVideoCapture != null) {
                    activeVideoCapture
                } else if (needsVideoCapture) {
                    try {
                        val profileSupport = CameraCapabilities.detectVideoProfileSupport(context, resolvedFront)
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

                val wantSubjectTracking = (autoSubjectTracking || mode == CameraMode.CINEMATIC) && mode != CameraMode.DUAL
                val wantPalmGesture = handGestureEnabled && mode != CameraMode.DUAL
                val analysis: ImageAnalysis? = if (wantSubjectTracking || wantPalmGesture) {
                    val palmAnalyzer = if (wantPalmGesture) {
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
                    } else null
                    ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build().also { ia ->
                            if (wantSubjectTracking && palmAnalyzer != null) {
                                ia.setAnalyzer(analysisExecutor) { image ->
                                    palmAnalyzer.detectNonClosing(image)
                                    subjectAnalyzer.analyze(image)
                                }
                            } else if (wantSubjectTracking) {
                                ia.setAnalyzer(analysisExecutor, subjectAnalyzer)
                            } else if (palmAnalyzer != null) {
                                ia.setAnalyzer(analysisExecutor, palmAnalyzer)
                            }
                        }
                } else null

                val extSelector = if (mode == CameraMode.PORTRAIT || mode == CameraMode.NIGHT) {
                    val extMgr = cachedExtManager
                    if (extMgr != null) {
                        try {
                            val extMode = if (mode == CameraMode.PORTRAIT) ExtensionMode.BOKEH else ExtensionMode.NIGHT
                            if (extMgr.isExtensionAvailable(primarySelector, extMode)) {
                                if (mode == CameraMode.PORTRAIT) hardwareBokehActive = true
                                extMgr.getExtensionEnabledCameraSelector(primarySelector, extMode)
                            } else primarySelector
                        } catch (_: Exception) {
                            primarySelector
                        }
                    } else primarySelector
                } else primarySelector

                fun tryBindGroup(selector: CameraSelector, previewUc: Preview, useVc: Boolean, useAnalysis: Boolean): Camera? {
                    return try {
                        provider.unbindAll()
                        val gb = UseCaseGroup.Builder().addUseCase(previewUc).addUseCase(ic)
                        if (useVc && vc != null) gb.addUseCase(vc)
                        if (useAnalysis && analysis != null) gb.addUseCase(analysis)
                        provider.bindToLifecycle(lifecycleOwner, selector, gb.build())
                    } catch (_: Exception) {
                        null
                    }
                }

                // Dual Concurrent Front + Back camera binding
                var boundCam: Camera? = null
                if (mode == CameraMode.DUAL) {
                    try {
                        val pair = provider.availableConcurrentCameraInfos.firstOrNull { infos ->
                            infos.any { it.lensFacing == CameraSelector.LENS_FACING_BACK } &&
                                infos.any { it.lensFacing == CameraSelector.LENS_FACING_FRONT }
                        }
                        if (pair != null) {
                            val backInfo = pair.first { it.lensFacing == CameraSelector.LENS_FACING_BACK }
                            val frontInfo = pair.first { it.lensFacing == CameraSelector.LENS_FACING_FRONT }
                            fun selectorFor(target: CameraInfo): CameraSelector =
                                CameraSelector.Builder()
                                    .addCameraFilter { list -> list.filter { it == target } }
                                    .build()
                            val firstSel = selectorFor(if (dualSwapFrontPrimary) frontInfo else backInfo)
                            val secondSel = selectorFor(if (dualSwapFrontPrimary) backInfo else frontInfo)
                            val p1 = buildPreview(withInteropOptions = false)
                            val p2 = Preview.Builder().build().also {
                                it.setSurfaceProvider(secondaryPreviewView.surfaceProvider)
                            }
                            val pg = UseCaseGroup.Builder().addUseCase(p1).apply { if (vc != null) addUseCase(vc) }.build()
                            val singleCfg = ConcurrentCamera.SingleCameraConfig(firstSel, pg, lifecycleOwner)
                            val secondCfg = ConcurrentCamera.SingleCameraConfig(
                                secondSel,
                                UseCaseGroup.Builder().addUseCase(p2).build(),
                                lifecycleOwner
                            )
                            val cc = provider.bindToLifecycle(listOf(singleCfg, secondCfg))
                            boundCam = cc.cameras.firstOrNull()
                            dualHardwareActive = boundCam != null
                        }
                    } catch (_: Exception) {
                        dualHardwareActive = false
                    }
                    if (boundCam == null) {
                        dualStatusNote = "Dual stream isn't supported on this device; showing single camera."
                    }
                }

                // 4-tier hardware-safe binding ladder so the screen is NEVER silently black
                if (boundCam == null) {
                    val pFull = buildPreview(withInteropOptions = true)
                    // Tier 1: Full requested use cases with optional extension
                    boundCam = tryBindGroup(extSelector, pFull, useVc = needsVideoCapture, useAnalysis = analysis != null)
                }
                if (boundCam == null) {
                    // Tier 2: Drop OEM Extension selector (BOKEH/NIGHT often crash on Xiaomi/Redmi/Realme)
                    hardwareBokehActive = false
                    boundCam = tryBindGroup(primarySelector, buildPreview(withInteropOptions = true), useVc = needsVideoCapture, useAnalysis = analysis != null)
                }
                if (boundCam == null) {
                    // Tier 3: Drop ImageAnalysis (prevents 4-stream crash on LEVEL_LIMITED / LEGACY devices)
                    boundCam = tryBindGroup(primarySelector, buildPreview(withInteropOptions = false), useVc = needsVideoCapture, useAnalysis = false)
                }
                if (boundCam == null) {
                    // Tier 4: Bare guaranteed Preview + ImageCapture only (works on virtually 100% of Android phones)
                    activeVideoCapture = null
                    boundCam = tryBindGroup(primarySelector, buildPreview(withInteropOptions = false), useVc = false, useAnalysis = false)
                }
                if (boundCam == null) {
                    // Tier 5: Ultra-minimal bare Preview only
                    try {
                        provider.unbindAll()
                        val barePreview = Preview.Builder().build().also {
                            it.setSurfaceProvider(primaryPreviewView.surfaceProvider)
                        }
                        boundCam = provider.bindToLifecycle(lifecycleOwner, primarySelector, barePreview)
                    } catch (e: Exception) {
                        cameraErrorMessage = "Could not open camera: ${e.localizedMessage ?: "hardware busy or unavailable"}"
                        return@addListener
                    }
                }

                activeCamera = boundCam

                // Sync device hardware zoom & exposure limits safely
                boundCam.cameraInfo.zoomState.value?.let { zs ->
                    hwMinZoom = zs.minZoomRatio.coerceAtLeast(0.4f)
                    hwMaxZoom = zs.maxZoomRatio.coerceAtLeast(1.5f)
                }
                boundCam.cameraInfo.exposureState.let { es ->
                    if (es.isExposureCompensationSupported) {
                        exposureMinIdx = es.exposureCompensationRange.lower
                        exposureMaxIdx = es.exposureCompensationRange.upper
                        exposureStepEv = es.exposureCompensationStep.toFloat().coerceAtLeast(0.1f)
                        exposureIndex = exposureIndex.coerceIn(exposureMinIdx, exposureMaxIdx)
                        runCatching { boundCam.cameraControl.setExposureCompensationIndex(exposureIndex) }
                    }
                }
                if (boundCam.cameraInfo.hasFlashUnit()) {
                    runCatching { boundCam.cameraControl.enableTorch(flashTorchMode == FlashTorchMode.TORCH) }
                }
                if (hasPhysicalMatch && targetPhysId != null) {
                    zoomRatio = 1.0f
                    runCatching { boundCam.cameraControl.setZoomRatio(1.0f.coerceIn(hwMinZoom, hwMaxZoom)) }
                } else if (targetPhysId != null) {
                    // Sub-camera is managed inside logical multi-cam; switch via real hardware zoom ratio
                    val mainFl = physicalLenses.firstOrNull { it.option == CameraLensOption.WIDE }?.focalLengthMm ?: 4.7f
                    val fallbackRatio = (activePhysicalLens.focalLengthMm / mainFl.coerceAtLeast(0.5f))
                        .coerceIn(hwMinZoom, hwMaxZoom)
                    zoomRatio = fallbackRatio
                    runCatching { boundCam.cameraControl.setZoomRatio(fallbackRatio) }
                } else if (abs(zoomRatio - 1f) > 0.05f) {
                    runCatching { boundCam.cameraControl.setZoomRatio(zoomRatio.coerceIn(hwMinZoom, hwMaxZoom)) }
                }
            } catch (e: Exception) {
                cameraErrorMessage = "Camera error: ${e.localizedMessage ?: "failed to start preview"}"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Smoothly zoom on logical multi-cam lens tap; skip zooming when switching to a separate physical sensor
    LaunchedEffect(activePhysicalLens) {
        if (activeCamera == null) return@LaunchedEffect
        if (activePhysicalLens.cameraId != null) {
            zoomRatio = 1.0f
        } else {
            val hint = activePhysicalLens.zoomRatioTarget.coerceIn(hwMinZoom.coerceAtLeast(0.5f), 50f)
            smoothZoomTo(hint)
        }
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
            if (mode == CameraMode.DUAL && dualHardwareActive) {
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
                        (primaryPreviewView.parent as? ViewGroup)?.removeView(primaryPreviewView)
                        primaryPreviewView.apply {
                            setOnTouchListener { v, event ->
                                pinchDetector.onTouchEvent(event)
                                if (event.action == MotionEvent.ACTION_UP && !pinchDetector.isInProgress) {
                                    focusTapOffset = Offset(event.x, event.y)
                                    val vw = v.width.coerceAtLeast(1).toFloat()
                                    val vh = v.height.coerceAtLeast(1).toFloat()
                                    val tapNx = (event.x / vw).coerceIn(0.05f, 0.95f)
                                    val tapNy = (event.y / vh).coerceIn(0.05f, 0.95f)
                                    val hitSubject = trackedSubjects.firstOrNull { s ->
                                        tapNx in (s.normLeft - 0.04f)..(s.normRight + 0.04f) &&
                                            tapNy in (s.normTop - 0.04f)..(s.normBottom + 0.04f)
                                    }
                                    lockedSubjectId = hitSubject?.id
                                    focusNormX = (hitSubject?.centerX ?: tapNx).coerceIn(0.08f, 0.92f)
                                    focusNormY = (hitSubject?.centerY ?: tapNy).coerceIn(0.08f, 0.92f)
                                    showExposureSlider = true
                                    lastTapInteractionMs = System.currentTimeMillis()
                                    val point = meteringPointFactory.createPoint(
                                        focusNormX * vw,
                                        focusNormY * vh
                                    )
                                    val builder = FocusMeteringAction.Builder(point)
                                    if (focusLocked || exposureLocked || hitSubject != null) {
                                        builder.disableAutoCancel()
                                    }
                                    activeCamera?.cameraControl?.startFocusAndMetering(builder.build())
                                    v.performClick()
                                }
                                true
                            }
                        }
                    },
                    update = { view ->
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            if (selectedFilterId != "normal" && view.implementationMode == PreviewView.ImplementationMode.COMPATIBLE) {
                                val adj = ColorGradingEngine.presetById(selectedFilterId).adjustments
                                val cm = ColorGradingEngine.buildAndroidColorMatrix(adj)
                                view.setRenderEffect(
                                    android.graphics.RenderEffect.createColorFilterEffect(
                                        android.graphics.ColorMatrixColorFilter(cm)
                                    )
                                )
                            } else {
                                view.setRenderEffect(null)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .let { mod ->
                            if (digitalScale > 1.02f) {
                                mod.graphicsLayer {
                                    scaleX = digitalScale
                                    scaleY = digitalScale
                                }
                            } else mod
                        }
                )
            }

            // Clear camera startup / error fallback UI so user NEVER stares at a silent black box
            if (cameraErrorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E0F13).copy(alpha = 0.92f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = cameraErrorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = {
                                cameraErrorMessage = null
                                primaryPreviewView.implementationMode =
                                    if (primaryPreviewView.implementationMode == PreviewView.ImplementationMode.PERFORMANCE) {
                                        PreviewView.ImplementationMode.COMPATIBLE
                                    } else {
                                        PreviewView.ImplementationMode.PERFORMANCE
                                    }
                                cameraRetryTick++
                            },
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier.testTag("camera_retry_btn")
                        ) {
                            Text("Retry Camera")
                        }
                    }
                }
            } else if (!cameraStreamReady) {
                Box(
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "Starting camera...",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Live Gridlines Overlay
            if (gridEnabled) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val col = Color.White.copy(alpha = 0.22f)
                    drawLine(col, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.2f)
                    drawLine(col, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.2f)
                    drawLine(col, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.2f)
                    drawLine(col, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.2f)
                }
            }

            // Real ML Kit Face + Full-Body Tracking Corner Brackets (ONLY shown when a real person is detected!)
            if ((autoSubjectTracking || mode == CameraMode.CINEMATIC) && mode != CameraMode.DUAL && trackedSubjects.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val faces = trackedSubjects.filter { it.kind == SubjectKind.FACE }
                    val bodies = trackedSubjects.filter { it.kind == SubjectKind.BODY }
                    val primaryId = lockedSubjectId
                        ?: faces.firstOrNull()?.id
                        ?: bodies.firstOrNull()?.id

                    // Subtle optional body skeleton lines when enabled in Settings
                    if (showBodySkeleton) {
                        bodies.forEach { b ->
                            b.skeletonSegments.forEach { (p1, p2) ->
                                drawLine(
                                    color = Color(0xFF26D0E3).copy(alpha = 0.72f),
                                    start = Offset(p1.x * w, p1.y * h),
                                    end = Offset(p2.x * w, p2.y * h),
                                    strokeWidth = 3f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    // Razor-thin iPhone-style corner brackets around real detected faces & bodies
                    trackedSubjects.forEach { subj ->
                        if (subj.kind == SubjectKind.BODY && faces.isNotEmpty() && !showBodySkeleton && lockedSubjectId != subj.id) {
                            return@forEach // Keep UI ultra-clean when face bracket already tracks the person
                        }
                        val isPrimary = subj.id == primaryId
                        val l = subj.normLeft * w
                        val t = subj.normTop * h
                        val r = subj.normRight * w
                        val b = subj.normBottom * h
                        val bw = (r - l).coerceAtLeast(36f)
                        val bh = (b - t).coerceAtLeast(36f)
                        val corner = (minOf(bw, bh) * 0.22f).coerceIn(14f, 36f)
                        val strokeCol = when {
                            lockedSubjectId == subj.id -> Color(0xFFFFD60A)
                            isPrimary -> Color(0xFFFFD60A).copy(alpha = 0.92f)
                            else -> Color.White.copy(alpha = 0.65f)
                        }
                        val sw = if (isPrimary) 3.4f else 2.0f
                        // Top-left
                        drawLine(strokeCol, Offset(l, t), Offset(l + corner, t), sw, StrokeCap.Round)
                        drawLine(strokeCol, Offset(l, t), Offset(l, t + corner), sw, StrokeCap.Round)
                        // Top-right
                        drawLine(strokeCol, Offset(r, t), Offset(r - corner, t), sw, StrokeCap.Round)
                        drawLine(strokeCol, Offset(r, t), Offset(r, t + corner), sw, StrokeCap.Round)
                        // Bottom-left
                        drawLine(strokeCol, Offset(l, b), Offset(l + corner, b), sw, StrokeCap.Round)
                        drawLine(strokeCol, Offset(l, b), Offset(l, b - corner), sw, StrokeCap.Round)
                        // Bottom-right
                        drawLine(strokeCol, Offset(r, b), Offset(r - corner, b), sw, StrokeCap.Round)
                        drawLine(strokeCol, Offset(r, b), Offset(r, b - corner), sw, StrokeCap.Round)
                    }
                }
            }

            // Level Horizon Line
            if (levelEnabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(120.dp)
                        .height(1.5.dp)
                        .background(Color(0xFFFFD60A))
                )
            }

            // Live Cinematic / Portrait depth-of-field cue centered on subject/focus point
            if ((mode == CameraMode.CINEMATIC || (mode == CameraMode.PORTRAIT && !hardwareBokehActive)) && portraitBlur > 0.06f && mode != CameraMode.DUAL) {
                val primarySubject = trackedSubjects.firstOrNull { it.id == lockedSubjectId }
                    ?: trackedSubjects.firstOrNull { it.kind == SubjectKind.FACE }
                val cx = primarySubject?.centerX ?: focusNormX
                val cy = primarySubject?.centerY ?: focusNormY
                val strength = (portraitBlur * 0.48f).coerceIn(0f, 0.48f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(cx * size.width, cy * size.height)
                    val radius = (minOf(size.width, size.height) * (0.62f - portraitBlur * 0.22f)).coerceAtLeast(90f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color(0xFF0A0A0E).copy(alpha = strength * 0.55f),
                                Color(0xFF0A0A0E).copy(alpha = strength)
                            ),
                            center = center,
                            radius = radius * 1.45f
                        )
                    )
                    if (showBlurSlider) {
                        drawCircle(
                            color = Color(0xFFFFD60A).copy(alpha = 0.28f),
                            radius = radius * 0.68f,
                            center = center,
                            style = Stroke(width = 1.4f)
                        )
                    }
                }
            }

            // Clean iPhone-style transient Tap-to-Focus reticle + inline AE/AF Lock chip
            focusTapOffset?.let { pt ->
                Column(
                    modifier = Modifier.offset { IntOffset(pt.x.roundToInt() - 40, pt.y.roundToInt() - 32) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .border(
                                width = 1.6.dp,
                                color = if (focusLocked || exposureLocked) Color(0xFFFFD60A) else Color(0xFFFFC857),
                                shape = RoundedCornerShape(6.dp)
                            )
                    )
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (focusLocked) Color(0xFFFFD60A) else Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                focusLocked = !focusLocked
                                exposureLocked = focusLocked
                                lastTapInteractionMs = System.currentTimeMillis()
                                if (!focusLocked) {
                                    activeCamera?.cameraControl?.cancelFocusAndMetering()
                                } else if (primaryPreviewView.width > 0) {
                                    val mp = primaryPreviewView.meteringPointFactory.createPoint(
                                        focusNormX * primaryPreviewView.width,
                                        focusNormY * primaryPreviewView.height
                                    )
                                    activeCamera?.cameraControl?.startFocusAndMetering(
                                        FocusMeteringAction.Builder(mp).disableAutoCancel().build()
                                    )
                                }
                            }
                            .testTag("cam_reticle_lock_btn")
                    ) {
                        Text(
                            text = if (focusLocked) "AE/AF LOCKED" else "TAP LOCK",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (focusLocked) Color.Black else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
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

            // Filter live preview cue overlay (uses real RenderEffect in TextureView mode on API 31+, tint cue otherwise)
            if (selectedFilterId != "normal") {
                val usingHardwareMatrix = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                    primaryPreviewView.implementationMode == PreviewView.ImplementationMode.COMPATIBLE
                if (!usingHardwareMatrix) {
                    val preset = ColorGradingEngine.presetById(selectedFilterId).adjustments
                    val tintColor = when {
                        preset.saturation < 0.12f -> Color(0xFF141418).copy(alpha = 0.42f)
                        preset.warmth > 0.12f -> Color(0xFFFFA94D).copy(alpha = 0.18f)
                        preset.warmth < -0.12f -> Color(0xFF4DABF7).copy(alpha = 0.18f)
                        preset.tint > 0.08f -> Color(0xFFE599F7).copy(alpha = 0.14f)
                        preset.contrast > 1.15f -> Color(0xFF18141E).copy(alpha = 0.18f)
                        else -> Color(0xFFFFD60A).copy(alpha = 0.10f)
                    }
                    Box(modifier = Modifier.fillMaxSize().background(tintColor))
                }
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(0.6.dp, IosAmber.copy(alpha = 0.45f))
                ) {
                    Text(
                        "Filter: ${ColorGradingEngine.presetById(selectedFilterId).name}${if (!usingHardwareMatrix) " · tint" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IosAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

        // Minimal iOS 27-style Top Control Bar (Long-press pill to pin up to 7 controls!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val evCurrentVal = exposureIndex * exposureStepEv
            val toggleFlashAction: () -> Unit = {
                flashTorchMode = when (flashTorchMode) {
                    FlashTorchMode.OFF -> FlashTorchMode.AUTO
                    FlashTorchMode.AUTO -> FlashTorchMode.TORCH
                    FlashTorchMode.TORCH -> FlashTorchMode.OFF
                }
            }
            val cycleAspectAction: () -> Unit = {
                ratioIdx = (ratioIdx + 1) % frameRatios.size
            }
            val cycleTimerAction: () -> Unit = {
                timerSec = when (timerSec) {
                    0 -> 3
                    3 -> 5
                    5 -> 10
                    else -> 0
                }
            }
            IosTopPinnedBar(
                pinnedControls = pinnedTopControls,
                flashStateLabel = flashTorchMode.name,
                flashActive = flashTorchMode != FlashTorchMode.OFF,
                liveEnabled = livePhotoEnabled,
                aspectLabel = ratioLabel,
                timerSec = timerSec,
                evVal = evCurrentVal,
                styleName = activeStyleName,
                depthActive = isFocusActive,
                nightActive = mode == CameraMode.NIGHT,
                format = photoFormat,
                resolutionMp = photoResolutionMp,
                levelEnabled = levelEnabled,
                gridEnabled = gridEnabled,
                autoTrackEnabled = autoSubjectTracking,
                onControlTap = { ctrl ->
                    when (ctrl) {
                        CamQuickControl.FLASH -> toggleFlashAction()
                        CamQuickControl.LIVE -> livePhotoEnabled = !livePhotoEnabled
                        CamQuickControl.ASPECT -> cycleAspectAction()
                        CamQuickControl.TIMER -> cycleTimerAction()
                        CamQuickControl.EXPOSURE -> {
                            showExposureSlider = !showExposureSlider
                            lastTapInteractionMs = System.currentTimeMillis()
                        }
                        CamQuickControl.STYLES -> showIosControlsMenu = true
                        CamQuickControl.DEPTH -> {
                            focusModeEnabled = !focusModeEnabled
                            if (focusModeEnabled && mode != CameraMode.PORTRAIT && mode != CameraMode.CINEMATIC) {
                                mode = CameraMode.PORTRAIT
                            }
                        }
                        CamQuickControl.NIGHT -> mode = if (mode == CameraMode.NIGHT) CameraMode.PHOTO else CameraMode.NIGHT
                        CamQuickControl.FORMAT -> showIosControlsMenu = true
                        CamQuickControl.LEVEL -> levelEnabled = !levelEnabled
                        CamQuickControl.GRID -> gridEnabled = !gridEnabled
                        CamQuickControl.CENTER_STAGE -> autoSubjectTracking = !autoSubjectTracking
                    }
                },
                onLongPressCustomize = {
                    showIosControlsMenu = false
                    showIosTopCustomizer = !showIosTopCustomizer
                },
                onOpenSettings = { showSettingsSheet = true }
            )

            // Video resolution/FPS mini pills ONLY shown in video modes so Photo stays razor-clean
            if (mode == CameraMode.VIDEO || mode == CameraMode.CINEMATIC || mode == CameraMode.SLOMO || mode == CameraMode.TIMELAPSE) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CamPill(
                            text = if (mode == CameraMode.SLOMO) (if (cameraSpecs.supports120FpsSlowMo) "120 FPS" else "60 FPS") else "$selectedFps FPS",
                            active = selectedFps >= 60 || mode == CameraMode.SLOMO,
                            testTag = "cam_fps_pill"
                        ) {
                            selectedFps = when (selectedFps) { 24 -> 30; 30 -> 60; else -> 24 }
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
                            text = if (stabilizationEnabled) "Action ON" else "Std",
                            active = stabilizationEnabled,
                            testTag = "cam_stable_pill"
                        ) {
                            stabilizationEnabled = !stabilizationEnabled
                        }
                    }
                }
            }

            // Long-press Top Bar Customizer panel
            IosTopBarCustomizer(
                visible = showIosTopCustomizer,
                pinned = pinnedTopControls,
                onTogglePin = { ctrl ->
                    pinnedTopControls = if (ctrl in pinnedTopControls) {
                        if (pinnedTopControls.size > 1) pinnedTopControls - ctrl else pinnedTopControls
                    } else {
                        if (pinnedTopControls.size < 7) pinnedTopControls + ctrl else {
                            Toast.makeText(context, "Up to 7 top controls pinned", Toast.LENGTH_SHORT).show()
                            pinnedTopControls
                        }
                    }
                },
                onResetDefaults = { pinnedTopControls = DefaultTopPinnedControls },
                onDone = { showIosTopCustomizer = false }
            )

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
                if (activePhysicalLens.cameraId != null || zoomRatio > 1.05f || zoomRatio < 0.95f) {
                    val isPhysical = activePhysicalLens.isPhysicalSensor && zoomRatio <= hwMaxZoom
                    val badgeText = when {
                        zoomRatio > hwMaxZoom -> "${"%.1f".format(zoomRatio)}× HYBRID"
                        activePhysicalLens.option == CameraLensOption.ULTRA_WIDE && isPhysical -> "${activePhysicalLens.zoomLabel} ULTRA"
                        (activePhysicalLens.option == CameraLensOption.TELEPHOTO || activePhysicalLens.option == CameraLensOption.TELEPHOTO_3X) && activePhysicalLens.cameraId != null -> "${activePhysicalLens.zoomLabel} TELE"
                        else -> "${"%.1f".format(zoomRatio)}× ZOOM"
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, if (zoomRatio > hwMaxZoom) Color(0xFF26D0E3) else Color(0xFFFFC857)),
                        modifier = Modifier.clickable { showZoomSlider = !showZoomSlider }
                    ) {
                        Text(
                            badgeText,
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
                    val modeTag = if (mode == CameraMode.CINEMATIC) "CINEMATIC" else "PORTRAIT"
                    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFFFFC857).copy(alpha = 0.22f), border = BorderStroke(1.dp, Color(0xFFFFC857))) {
                        Text(
                            text = if (hardwareBokehActive && mode == CameraMode.PORTRAIT) {
                                "$modeTag • HW BOKEH"
                            } else {
                                "$modeTag • f/${"%.1f".format(1.4f + (1f - portraitBlur) * 14f)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFC857),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if ((autoSubjectTracking || mode == CameraMode.CINEMATIC) && mode != CameraMode.DUAL && trackedSubjects.isNotEmpty()) {
                    val hasFace = trackedSubjects.any { it.kind == SubjectKind.FACE }
                    val hasBody = trackedSubjects.any { it.kind == SubjectKind.BODY }
                    val label = when {
                        lockedSubjectId != null -> "FOCUS LOCKED"
                        hasFace && hasBody -> "FACE + BODY"
                        hasFace -> "FACE TRACK"
                        else -> "BODY TRACK"
                    }
                    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFFFFD60A).copy(alpha = 0.20f), border = BorderStroke(1.dp, Color(0xFFFFD60A))) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD60A),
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color(0xFFFFC857).copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            note,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color(0xFFFFC857),
                            modifier = Modifier.clip(RoundedCornerShape(99.dp)).clickable { useFrontCamera = !useFrontCamera }
                        ) {
                            Text(
                                "Flip",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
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

        // Bottom iOS 27 Studio Camera Deck
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.92f))
                    )
                )
                .padding(bottom = 14.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating 3x3 Frosted Glass Controls Menu right above Shutter Deck
            IosGlassControlsGrid(
                visible = showIosControlsMenu,
                flashLabel = flashTorchMode.name,
                flashActive = flashTorchMode != FlashTorchMode.OFF,
                liveEnabled = livePhotoEnabled,
                aspectLabel = ratioLabel,
                timerSec = timerSec,
                evVal = exposureIndex * exposureStepEv,
                styleName = activeStyleName,
                depthActive = isFocusActive,
                nightActive = mode == CameraMode.NIGHT,
                format = photoFormat,
                resolutionMp = photoResolutionMp,
                onFlashClick = {
                    flashTorchMode = when (flashTorchMode) {
                        FlashTorchMode.OFF -> FlashTorchMode.AUTO
                        FlashTorchMode.AUTO -> FlashTorchMode.TORCH
                        FlashTorchMode.TORCH -> FlashTorchMode.OFF
                    }
                },
                onLiveToggle = { livePhotoEnabled = !livePhotoEnabled },
                onAspectCycle = { ratioIdx = (ratioIdx + 1) % frameRatios.size },
                onTimerCycle = { timerSec = when (timerSec) { 0 -> 3; 3 -> 5; 5 -> 10; else -> 0 } },
                onExposureToggle = {
                    showIosControlsMenu = false
                    showExposureSlider = true
                    lastTapInteractionMs = System.currentTimeMillis()
                },
                onSelectStyle = { styleName, filterId ->
                    activeStyleName = styleName
                    selectedFilterId = filterId
                },
                onDepthToggle = {
                    focusModeEnabled = !focusModeEnabled
                    if (focusModeEnabled && mode != CameraMode.PORTRAIT && mode != CameraMode.CINEMATIC) {
                        mode = CameraMode.PORTRAIT
                    }
                },
                onNightToggle = {
                    mode = if (mode == CameraMode.NIGHT) CameraMode.PHOTO else CameraMode.NIGHT
                },
                onFormatChange = { photoFormat = it },
                onResolutionChange = { photoResolutionMp = it },
                onOpenCustomizeTopBar = { showIosTopCustomizer = true },
                onDismiss = { showIosControlsMenu = false }
            )

            // Macro Mode Flower Button row (iOS-style amber highlight when active!)
            if (!useFrontCamera && !isRecording && !showIosControlsMenu) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (macroModeEnabled) IosAmber.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (macroModeEnabled) IosAmber else Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                macroModeEnabled = !macroModeEnabled
                                val uwIdx = physicalLenses.indexOfFirst { it.option == CameraLensOption.ULTRA_WIDE }
                                val wideIdx = physicalLenses.indexOfFirst { it.option == CameraLensOption.WIDE }.coerceAtLeast(0)
                                if (macroModeEnabled) {
                                    if (uwIdx >= 0) {
                                        selectedLensIndex = uwIdx
                                        if (physicalLenses[uwIdx].cameraId == null) {
                                            smoothZoomTo(physicalLenses[uwIdx].zoomRatioTarget)
                                        }
                                    } else {
                                        smoothZoomTo(hwMinZoom.coerceAtLeast(0.5f))
                                    }
                                    Toast.makeText(context, "Macro close-up mode ON", Toast.LENGTH_SHORT).show()
                                } else {
                                    selectedLensIndex = wideIdx
                                    smoothZoomTo(1.0f)
                                }
                            }
                            .testTag("cam_macro_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.LocalFlorist,
                                contentDescription = "Toggle Macro mode",
                                tint = if (macroModeEnabled) IosAmber else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Clean iPhone-style Aperture / Blur Control in Portrait & Cinematic modes
            AnimatedVisibility(visible = showBlurSlider && ((mode == CameraMode.PORTRAIT && !hardwareBokehActive) || mode == CameraMode.CINEMATIC)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (mode == CameraMode.CINEMATIC) "Bg Blur" else "Depth",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Slider(
                        value = portraitBlur,
                        onValueChange = { portraitBlur = it },
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFFFD60A), activeTrackColor = Color(0xFFFFD60A)),
                        modifier = Modifier.weight(1f).testTag("cam_focus_blur_slider")
                    )
                    Text("f/${"%.1f".format(1.4f + (1f - portraitBlur) * 14f)}", style = MonoTimecodeStyle, color = Color(0xFFFFD60A))
                }
            }

            AnimatedVisibility(visible = mode == CameraMode.DUAL && dualHardwareActive) {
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

            // Real Physical Multi-Lens Selector (Ultra-Wide, Wide/Main, Telephoto + quick zoom stops)
            if (!useFrontCamera) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    physicalLenses.forEachIndexed { index, lens ->
                        val selected = if (lens.cameraId != null) {
                            index == selectedLensIndex
                        } else {
                            index == selectedLensIndex && kotlin.math.abs(zoomRatio - lens.zoomRatioTarget) < 0.4f
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (selected) Color(0xFFFFC857) else Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, if (selected) Color(0xFFFFC857) else Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    selectedLensIndex = index
                                    if (lens.cameraId != null) {
                                        Toast.makeText(context, "Switching to ${lens.zoomLabel} ${lens.friendlyName} lens", Toast.LENGTH_SHORT).show()
                                    } else {
                                        smoothZoomTo(lens.zoomRatioTarget)
                                    }
                                }
                                .testTag("lens_${lens.option.id}")
                        ) {
                            Text(
                                text = "${lens.zoomLabel} ${lens.friendlyName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.Black else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    listOf(5f, 10f, 20f).forEach { z ->
                        val active = activePhysicalLens.cameraId == null && abs(zoomRatio - z) < (if (z >= 20f) 2.5f else 0.7f)
                        CamPill(
                            text = "${z.toInt()}×",
                            active = active,
                            testTag = "cam_zoom_${z.toInt()}x"
                        ) {
                            val wideIdx = physicalLenses.indexOfFirst { it.option == CameraLensOption.WIDE }.coerceAtLeast(0)
                            if (activePhysicalLens.cameraId != null) {
                                selectedLensIndex = wideIdx
                            }
                            smoothZoomTo(z)
                            showZoomSlider = true
                        }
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

                // Slot 2: Clear context-aware control — Blur (f/x.x) in Cinematic/Portrait, labeled AE/AF Lock otherwise
                if (mode == CameraMode.CINEMATIC || mode == CameraMode.PORTRAIT) {
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showBlurSlider = !showBlurSlider }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("cam_focus_btn"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BlurOn,
                            contentDescription = "Toggle background blur slider",
                            tint = if (showBlurSlider) Color(0xFFFFD60A) else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "f/${"%.1f".format(1.4f + (1f - portraitBlur) * 14f)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showBlurSlider) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.85f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                focusLocked = !focusLocked
                                exposureLocked = focusLocked
                                if (!focusLocked) {
                                    activeCamera?.cameraControl?.cancelFocusAndMetering()
                                } else if (primaryPreviewView.width > 0) {
                                    val pt = primaryPreviewView.meteringPointFactory.createPoint(
                                        focusNormX * primaryPreviewView.width,
                                        focusNormY * primaryPreviewView.height
                                    )
                                    activeCamera?.cameraControl?.startFocusAndMetering(
                                        FocusMeteringAction.Builder(pt).disableAutoCancel().build()
                                    )
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("cam_focus_btn"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (focusLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (focusLocked) "Unlock autofocus and exposure" else "Lock autofocus and exposure",
                            tint = if (focusLocked) Color(0xFFFFD60A) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (focusLocked) "LOCKED" else "AE/AF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (focusLocked) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.78f)
                        )
                    }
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
                                mode == CameraMode.VIDEO || mode == CameraMode.CINEMATIC || mode == CameraMode.SLOMO || mode == CameraMode.TIMELAPSE -> Color(0xFFFF4D35)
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

                // Right Slot: While Recording -> Snap Photo button! Otherwise iOS 27 Glowing 4-Dot Controls Menu button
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
                    val hasAnyExtraActive = flashTorchMode != FlashTorchMode.OFF ||
                        livePhotoEnabled ||
                        ratioIdx != 0 ||
                        timerSec > 0 ||
                        exposureIndex != 0 ||
                        activeStyleName != "Standard" ||
                        photoFormat == PhotoCaptureFormat.RAW ||
                        photoResolutionMp == 48 ||
                        macroModeEnabled ||
                        mode == CameraMode.NIGHT
                    IosGridMenuButton(
                        hasActiveFeature = hasAnyExtraActive,
                        isOpen = showIosControlsMenu,
                        onClick = {
                            showIosTopCustomizer = false
                            showIosControlsMenu = !showIosControlsMenu
                        }
                    )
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
                    icon = Icons.Rounded.VerifiedUser,
                    title = "Video Stabilization (EIS + OIS)",
                    subtitle = "Smooth steady video & preview while walking or zooming",
                    checked = stabilizationEnabled,
                    onCheckedChange = { stabilizationEnabled = it }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Auto Face & Body Tracking AF",
                    subtitle = "Real-time subject tracking & automatic Cinematic rack-focus",
                    checked = autoSubjectTracking,
                    onCheckedChange = {
                        autoSubjectTracking = it
                        if (!it) {
                            trackedSubjects = emptyList()
                            lockedSubjectId = null
                        }
                    }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "Show Body Tracking Skeleton",
                    subtitle = "Display live pose joints & body frame overlay on detected people",
                    checked = showBodySkeleton,
                    onCheckedChange = { showBodySkeleton = it }
                )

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
                    title = "Horizon Level Line",
                    subtitle = "Show horizontal alignment line inside viewfinder",
                    checked = levelEnabled,
                    onCheckedChange = { levelEnabled = it }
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
    fun detach(view: PreviewView): PreviewView {
        (view.parent as? ViewGroup)?.removeView(view)
        return view
    }
    when (layout) {
        DualCameraLayout.SPLIT_TOP_BOTTOM -> Column(Modifier.fillMaxSize()) {
            AndroidView({ detach(primaryView) }, modifier = Modifier.weight(1f).fillMaxWidth())
            Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White))
            AndroidView({ detach(secondaryView) }, modifier = Modifier.weight(1f).fillMaxWidth())
        }

        DualCameraLayout.SPLIT_LEFT_RIGHT -> Row(Modifier.fillMaxSize()) {
            AndroidView({ detach(primaryView) }, modifier = Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.width(2.dp).fillMaxHeight().background(Color.White))
            AndroidView({ detach(secondaryView) }, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        DualCameraLayout.FULL_ROUND_PIP -> Box(Modifier.fillMaxSize()) {
            AndroidView({ detach(primaryView) }, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 72.dp, end = 16.dp)
                    .size(122.dp)
                    .clip(CircleShape)
                    .border(3.dp, Color.White, CircleShape)
            ) {
                AndroidView({ detach(secondaryView) }, modifier = Modifier.fillMaxSize())
            }
        }

        DualCameraLayout.FULL_RECT_PIP -> Box(Modifier.fillMaxSize()) {
            AndroidView({ detach(primaryView) }, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 72.dp, start = 16.dp)
                    .size(width = 112.dp, height = 152.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.5.dp, Color.White, RoundedCornerShape(18.dp))
            ) {
                AndroidView({ detach(secondaryView) }, modifier = Modifier.fillMaxSize())
            }
        }

        DualCameraLayout.STACKED_FRAME -> Box(Modifier.fillMaxSize().background(Color(0xFF0C0C10)).padding(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                AndroidView({ detach(primaryView) }, modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)))
                AndroidView({ detach(secondaryView) }, modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)))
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
