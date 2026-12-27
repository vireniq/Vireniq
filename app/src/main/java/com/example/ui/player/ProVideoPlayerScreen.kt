package com.example.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Rational
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.PlayerLoopMode
import com.example.data.PlayerShortcut
import com.example.data.VideoResumeMode
import com.example.ui.components.formatPlayerTimecode
import com.example.ui.theme.MonoTimecodeStyle
import com.example.viewmodel.VideoPlayerSessionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class PlayerDecoderMode(val badge: String, val title: String, val desc: String) {
    HW("HW", "HW Decoder", "Hardware accelerated decoding — lowest battery & crispest 4K playback."),
    HW_PLUS("HW+", "HW+ Decoder", "Hybrid hardware primary with seamless automatic fallback for tough codecs."),
    SW("SW", "SW Decoder", "Software decoder priority for rare MKV/AVI/audio formats when hardware stalls.")
}

enum class PlayerResizeMode(val label: String, val media3Mode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    STRETCH("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    CROP("Crop", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    RATIO_16_9("16:9", AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH),
    ORIGINAL("100%", AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT)
}

enum class PlayerOrientationMode(val label: String, val activityInfo: Int) {
    AUTO("Auto", ActivityInfo.SCREEN_ORIENTATION_SENSOR),
    LANDSCAPE("Landscape", ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE),
    PORTRAIT("Portrait", ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT)
}

private data class EmbeddedTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val trackGroup: TrackGroup,
    val label: String,
    val details: String,
    val selected: Boolean
)

private suspend fun resolveDisplayTitle(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val candidates = mutableListOf<String>()
    val queryCols = arrayOf(
        OpenableColumns.DISPLAY_NAME,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.TITLE
    )
    runCatching {
        context.contentResolver.query(uri, queryCols, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                queryCols.forEach { col ->
                    val idx = c.getColumnIndex(col)
                    if (idx >= 0) {
                        val v = c.getString(idx)?.trim()
                        if (!v.isNullOrBlank()) candidates.add(v)
                    }
                }
            }
        }
    }
    uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')?.trim()
        ?.takeIf { it.isNotBlank() }?.let { candidates.add(it) }
    // Prefer any human-readable filename over bare numeric MediaStore IDs like "3694"
    val best = candidates.firstOrNull { !it.all(Char::isDigit) && it.length > 1 }
        ?: candidates.firstOrNull { !it.all(Char::isDigit) }
        ?: candidates.firstOrNull()
    best?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) } ?: "Video"
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProVideoPlayerScreen(
    sessionVm: VideoPlayerSessionViewModel,
    onBack: () -> Unit,
    onEditInVideoStudio: (Uri) -> Unit = {},
    onOpenMediaHub: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val configuration = LocalConfiguration.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val scope = rememberCoroutineScope()

    val session by sessionVm.session.collectAsStateWithLifecycle()
    val historyState by sessionVm.historyState.collectAsStateWithLifecycle()
    val settings by sessionVm.playerSettings.collectAsStateWithLifecycle()
    val accent = settings.accent.color
    val latestSettings by rememberUpdatedState(settings)
    val latestOnBack by rememberUpdatedState(onBack)

    val videoUri = session.videoUri
    val activeQueue = session.activeQueue
    val activeQueueIdx = session.activeQueueIdx
    val openedFromBrowser = session.openedFromBrowser
    val decoderMode = session.decoderMode
    val resizeMode = session.resizeMode
    val orientationMode = session.orientationMode
    val playbackSpeed = session.playbackSpeed
    val audioBoostDb = session.audioBoostDb
    val audioDisabled = session.audioDisabled
    val subtitlesDisabled = session.subtitlesDisabled
    val loopAMs = session.loopAMs
    val loopBMs = session.loopBMs
    val sleepTimerMinutes = session.sleepTimerMinutes
    val sleepDeadlineMs = session.sleepDeadlineMs
    val externalAudioUri = session.externalAudioUri
    val externalSubtitleUri = session.externalSubtitleUri
    val pendingResumePrompt = session.pendingResumePrompt
    val inlineContinueBannerMs = session.inlineContinueBannerMs
    val nightModeEnabled = session.nightModeEnabled
    val mirrorH = session.mirrorH
    val flipV = session.flipV
    val loopMode = session.loopMode
    val shuffleEnabled = session.shuffleEnabled
    val backgroundPlayActive = session.backgroundPlayActive
    val audioDelayMs = session.audioDelayMs

    var hasVideoPerm by remember { mutableStateOf(hasVideoReadPermission(context)) }
    val videoPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasVideoPerm = granted
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(session.resumePosMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var longPressBoost by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var hasPreparedCurrentLoad by remember(session.loadRequestId, decoderMode) { mutableStateOf(false) }
    var lastHistoryWriteMs by remember { mutableLongStateOf(0L) }
    var shortcutsExpanded by remember { mutableStateOf(false) }
    var centerResizeFlash by remember { mutableStateOf<String?>(null) }

    // Gesture feedback HUD
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudProgress by remember { mutableFloatStateOf(-1f) }
    var gestureHudKind by remember { mutableStateOf("") }
    var doubleTapSide by remember { mutableStateOf<String?>(null) }

    // Panels & Full Settings
    var showDecoderSheet by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showEqPanel by remember { mutableStateOf(false) }
    var showQueuePanel by remember { mutableStateOf(false) }
    var showFullSettings by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    var audioTracks by remember { mutableStateOf<List<EmbeddedTrackInfo>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<EmbeddedTrackInfo>>(emptyList()) }

    fun showHud(text: String, progress: Float = -1f, kind: String = "") {
        gestureHudText = text
        gestureHudProgress = progress
        gestureHudKind = kind
    }

    // Apply Auto-Rotate (sensor) vs manual Landscape/Portrait whenever a video is active
    LaunchedEffect(videoUri, orientationMode, activity) {
        val act = activity ?: return@LaunchedEffect
        act.requestedOrientation = if (videoUri != null) {
            orientationMode.activityInfo
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Resolve human-readable title (fixes raw MediaStore numeric IDs)
    LaunchedEffect(videoUri) {
        val uri = videoUri ?: return@LaunchedEffect
        if (session.videoTitle.isBlank() || session.videoTitle.all { it.isDigit() }) {
            val resolved = resolveDisplayTitle(context, uri)
            sessionVm.updateVideoTitle(uri, resolved)
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            sessionVm.openVideo(
                uri = uri,
                queue = listOf(uri),
                queueIndex = 0,
                openedFromBrowser = true
            )
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            sessionVm.openVideo(
                uri = uri,
                queue = listOf(uri),
                queueIndex = 0,
                openedFromBrowser = true
            )
        }
    }

    val extAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            sessionVm.setExternalAudioUri(uri)
            Toast.makeText(context, "External audio track loaded!", Toast.LENGTH_SHORT).show()
        }
    }

    val extSubPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            sessionVm.setExternalSubtitleUri(uri)
            Toast.makeText(context, "Subtitle file loaded!", Toast.LENGTH_SHORT).show()
        }
    }

    // Build ExoPlayer tuned to HW / HW+ / SW decoder mode
    val exoPlayer = remember(decoderMode) {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            when (decoderMode) {
                PlayerDecoderMode.HW -> {
                    setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
                    setEnableDecoderFallback(false)
                }
                PlayerDecoderMode.HW_PLUS -> {
                    setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
                    setEnableDecoderFallback(true)
                }
                PlayerDecoderMode.SW -> {
                    setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                    setEnableDecoderFallback(true)
                    setMediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                        val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                        all.sortedByDescending { info ->
                            val n = info.name.lowercase(Locale.US)
                            n.startsWith("c2.android") || n.startsWith("omx.google") || n.contains("ffmpeg") || n.contains(".sw.")
                        }
                    }
                }
            }
        }
        ExoPlayer.Builder(context, renderersFactory)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()
    }

    // Safe LoudnessEnhancer for MX-style Audio Boost (0..+12 dB)
    val loudnessEnhancer = remember(exoPlayer) {
        var le: LoudnessEnhancer? = null
        try {
            if (exoPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET && exoPlayer.audioSessionId != 0) {
                le = LoudnessEnhancer(exoPlayer.audioSessionId)
                le.enabled = audioBoostDb > 0.1f
                le.setTargetGain((audioBoostDb * 100f).toInt())
            }
        } catch (_: Exception) {
            le = null
        }
        le
    }

    LaunchedEffect(audioBoostDb, loudnessEnhancer, settings.volumeBoostEnabled) {
        runCatching {
            loudnessEnhancer?.apply {
                enabled = settings.volumeBoostEnabled && audioBoostDb > 0.1f
                setTargetGain((audioBoostDb * 100f).toInt().coerceIn(0, 1200))
            }
        }
    }

    // Real Android 5-band Equalizer bound to ExoPlayer's audio session
    val videoEqualizer = remember(exoPlayer) {
        runCatching {
            if (exoPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET && exoPlayer.audioSessionId != 0) {
                Equalizer(0, exoPlayer.audioSessionId)
            } else null
        }.getOrNull()
    }
    DisposableEffect(videoEqualizer) {
        onDispose { runCatching { videoEqualizer?.release() } }
    }
    LaunchedEffect(videoEqualizer, settings.eqEnabled, settings.eqBandLevelsMb) {
        runCatching {
            videoEqualizer?.let { eq ->
                eq.enabled = settings.eqEnabled
                val maxBands = eq.numberOfBands.toInt()
                val minMb = eq.bandLevelRange[0].toInt()
                val maxMb = eq.bandLevelRange[1].toInt()
                settings.eqBandLevelsMb.take(maxBands).forEachIndexed { idx, mb ->
                    eq.setBandLevel(idx.toShort(), mb.coerceIn(minMb, maxMb).toShort())
                }
            }
        }
    }

    // Pause automatically when headphones / Bluetooth disconnect
    DisposableEffect(exoPlayer, settings.pauseOnHeadsetDisconnect) {
        if (!settings.pauseOnHeadsetDisconnect) return@DisposableEffect onDispose {}
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && exoPlayer.isPlaying) {
                    exoPlayer.pause()
                    Toast.makeText(context, "Paused — audio device disconnected", Toast.LENGTH_SHORT).show()
                }
            }
        }
        runCatching {
            context.registerReceiver(receiver, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Apply Loop mode directly to ExoPlayer
    LaunchedEffect(exoPlayer, loopMode) {
        exoPlayer.repeatMode = when (loopMode) {
            PlayerLoopMode.NONE -> Player.REPEAT_MODE_OFF
            PlayerLoopMode.ONE -> Player.REPEAT_MODE_ONE
            PlayerLoopMode.ALL -> Player.REPEAT_MODE_ALL
        }
    }

    // Auto-dismiss inline MX Continue / START OVER banner after 6.5s
    LaunchedEffect(inlineContinueBannerMs) {
        if (inlineContinueBannerMs != null) {
            delay(6500L)
            sessionVm.dismissInlineContinueBanner()
        }
    }

    // Auto-clear bold center Resize mode text ("STRETCH", "CROP", "FIT TO SCREEN")
    LaunchedEffect(centerResizeFlash) {
        if (centerResizeFlash != null) {
            delay(950L)
            centerResizeFlash = null
        }
    }

    fun refreshTrackLists(tracks: Tracks) {
        val aList = mutableListOf<EmbeddedTrackInfo>()
        val sList = mutableListOf<EmbeddedTrackInfo>()
        tracks.groups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                val fmt = group.getTrackFormat(tIdx)
                val lang = fmt.language?.let { Locale.forLanguageTag(it).displayLanguage }?.takeIf { it.isNotBlank() } ?: "Track ${tIdx + 1}"
                val title = fmt.label?.takeIf { it.isNotBlank() } ?: lang
                val selected = group.isTrackSelected(tIdx)
                if (group.type == C.TRACK_TYPE_AUDIO) {
                    val ch = if (fmt.channelCount > 0) "${fmt.channelCount}ch" else ""
                    val mime = fmt.sampleMimeType?.substringAfter("/")?.uppercase(Locale.US).orEmpty()
                    aList += EmbeddedTrackInfo(
                        groupIndex = gIdx,
                        trackIndex = tIdx,
                        trackGroup = group.mediaTrackGroup,
                        label = title,
                        details = listOf(lang, ch, mime).filter { it.isNotBlank() }.distinct().joinToString(" • "),
                        selected = selected
                    )
                } else if (group.type == C.TRACK_TYPE_TEXT) {
                    val mime = fmt.sampleMimeType?.substringAfter("/")?.uppercase(Locale.US).orEmpty()
                    sList += EmbeddedTrackInfo(
                        groupIndex = gIdx,
                        trackIndex = tIdx,
                        trackGroup = group.mediaTrackGroup,
                        label = title,
                        details = listOf(lang, mime).filter { it.isNotBlank() }.distinct().joinToString(" • "),
                        selected = selected
                    )
                }
            }
        }
        audioTracks = aList
        subtitleTracks = sList
    }

    fun saveNow() {
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        sessionVm.saveBeforeDispose(
            positionMs = pos,
            durationMs = dur,
            playWhenReady = exoPlayer.playWhenReady,
            saveToHistory = hasPreparedCurrentLoad
        )
    }

    fun handleBackFromVideo() {
        saveNow()
        if (openedFromBrowser) {
            sessionVm.returnToBrowser()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            onBack()
        }
    }

    BackHandler(enabled = videoUri != null && openedFromBrowser) {
        handleBackFromVideo()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing && hasPreparedCurrentLoad) {
                    saveNow()
                }
                activity?.window?.let { win ->
                    if (playing) win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    hasPreparedCurrentLoad = true
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                } else if (playbackState == Player.STATE_ENDED) {
                    val dur = exoPlayer.duration.coerceAtLeast(durationMs)
                    sessionVm.onVideoEnded(dur)
                    if (latestSettings.autoBackToListOnEnd && sessionVm.session.value.loopMode == PlayerLoopMode.NONE) {
                        latestOnBack()
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                refreshTrackLists(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (decoderMode == PlayerDecoderMode.HW && latestSettings.autoFallbackHwPlus) {
                    Toast.makeText(context, "HW decode stalled — switching to HW+ fallback!", Toast.LENGTH_SHORT).show()
                    sessionVm.setDecoderMode(
                        mode = PlayerDecoderMode.HW_PLUS,
                        currentPosMs = exoPlayer.currentPosition.coerceAtLeast(session.resumePosMs),
                        playWhenReady = true
                    )
                } else {
                    Toast.makeText(context, "Playback error: ${error.localizedMessage ?: "Unsupported format"}", Toast.LENGTH_LONG).show()
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            saveNow()
            exoPlayer.removeListener(listener)
            runCatching { loudnessEnhancer?.release() }
            exoPlayer.release()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Reset brightness & orientation ONLY when actually leaving player (NEVER during rotation!)
    DisposableEffect(Unit) {
        onDispose {
            if (activity?.isChangingConfigurations != true) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                activity?.window?.let { win ->
                    val lp = win.attributes
                    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    win.attributes = lp
                }
            }
        }
    }

    // Load media source whenever videoUri, externalAudioUri, externalSubtitleUri, decoderMode, or loadRequestId changes
    LaunchedEffect(exoPlayer, videoUri, externalAudioUri, externalSubtitleUri, session.loadRequestId) {
        val vUri = videoUri ?: return@LaunchedEffect
        val initialTargetPos = session.resumePosMs
        val initialAutoPlay = session.resumePlay && session.pendingResumePrompt == null
        val itemBuilder = MediaItem.Builder().setUri(vUri)
        externalSubtitleUri?.let { sUri ->
            val resolvedType = runCatching { context.contentResolver.getType(sUri) }.getOrNull().orEmpty().lowercase(Locale.US)
            val isVtt = sUri.toString().lowercase(Locale.US).endsWith(".vtt") || resolvedType.contains("vtt")
            val mime = if (isVtt) MimeTypes.TEXT_VTT else MimeTypes.APPLICATION_SUBRIP
            itemBuilder.setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(sUri)
                        .setMimeType(mime)
                        .setLanguage("en")
                        .setLabel("External Subtitle")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            )
        }
        val mainItem = itemBuilder.build()
        val extA = externalAudioUri
        if (extA != null) {
            val msFactory = DefaultMediaSourceFactory(context)
            val merged = MergingMediaSource(
                msFactory.createMediaSource(mainItem),
                msFactory.createMediaSource(MediaItem.fromUri(extA))
            )
            exoPlayer.setMediaSource(merged)
        } else {
            exoPlayer.setMediaItem(mainItem)
        }
        exoPlayer.prepare()
        if (initialTargetPos > 0L) {
            exoPlayer.seekTo(initialTargetPos)
            positionMs = initialTargetPos
            if (initialAutoPlay && historyState.resumeMode == VideoResumeMode.ALWAYS_RESUME && initialTargetPos >= 3_000L) {
                showHud("Resumed from ${formatPlayerTimecode(initialTargetPos)}", kind = "seek")
            }
        }
        exoPlayer.playWhenReady = initialAutoPlay
        exoPlayer.playbackParameters = PlaybackParameters(if (longPressBoost) 2f else playbackSpeed)
    }

    // Speed updates
    LaunchedEffect(playbackSpeed, longPressBoost, exoPlayer) {
        val eff = if (longPressBoost) 2f else playbackSpeed
        exoPlayer.playbackParameters = PlaybackParameters(eff)
    }

    // Poll position, enforce A-B repeat & sleep timer, persist progress every ~1.5s
    LaunchedEffect(exoPlayer, loopAMs, loopBMs, sleepDeadlineMs, videoUri, pendingResumePrompt) {
        while (true) {
            val curPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val curDur = exoPlayer.duration.coerceAtLeast(0L)
            val ready = exoPlayer.playbackState == Player.STATE_READY || exoPlayer.playbackState == Player.STATE_BUFFERING
            if (pendingResumePrompt == null) {
                if (hasPreparedCurrentLoad || curPos > 0L) {
                    positionMs = curPos
                }
                if (curDur > 0L) durationMs = curDur

                val now = System.currentTimeMillis()
                if (ready && hasPreparedCurrentLoad && videoUri != null && (now - lastHistoryWriteMs >= 1500L)) {
                    lastHistoryWriteMs = now
                    sessionVm.updatePlaybackCheckpoint(curPos, curDur, isPlayingOrReady = true)
                }
            }
            if (loopAMs >= 0L && loopBMs > loopAMs + 300L && curPos >= loopBMs) {
                exoPlayer.seekTo(loopAMs)
            }
            if (sleepDeadlineMs > 0L && System.currentTimeMillis() >= sleepDeadlineMs) {
                exoPlayer.pause()
                sessionVm.setSleepTimer(0, 0L)
                Toast.makeText(context, "Sleep timer finished — paused.", Toast.LENGTH_SHORT).show()
            }
            delay(250L)
        }
    }

    // Auto-clear gesture HUD pills
    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null && !longPressBoost) {
            delay(1300L)
            gestureHudText = null
            gestureHudProgress = -1f
        }
    }

    LaunchedEffect(doubleTapSide) {
        if (doubleTapSide != null) {
            delay(650L)
            doubleTapSide = null
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, isPlaying, isLocked, pendingResumePrompt, showAudioSheet, showSubtitleSheet, showDecoderSheet, showMoreSheet, showSpeedSheet, showEqPanel, showQueuePanel, showFullSettings) {
        val anySheet = showAudioSheet || showSubtitleSheet || showDecoderSheet || showMoreSheet || showSpeedSheet || showEqPanel || showQueuePanel || showFullSettings
        if (controlsVisible && isPlaying && !isLocked && pendingResumePrompt == null && !anySheet) {
            delay(4200L)
            controlsVisible = false
        }
    }

    fun cycleResizeMode() {
        val nextIdx = (PlayerResizeMode.entries.indexOf(resizeMode) + 1) % PlayerResizeMode.entries.size
        val next = PlayerResizeMode.entries[nextIdx]
        sessionVm.setResizeMode(next)
        centerResizeFlash = when (next) {
            PlayerResizeMode.FIT -> "FIT TO SCREEN"
            PlayerResizeMode.STRETCH -> "STRETCH"
            PlayerResizeMode.CROP -> "CROP"
            PlayerResizeMode.RATIO_16_9 -> "16 : 9"
            PlayerResizeMode.ORIGINAL -> "100%"
        }
    }

    fun enterPipModeNow() {
        val act = activity ?: return
        if (!settings.pipEnabled) {
            Toast.makeText(context, "Enable PiP in Player Settings first", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val fmt = exoPlayer.videoFormat
                val w = (fmt?.width ?: 16).coerceAtLeast(1)
                val h = (fmt?.height ?: 9).coerceAtLeast(1)
                val safeRatio = (w.toFloat() / h.toFloat()).coerceIn(0.45f, 2.3f)
                val rat = if (safeRatio >= 1f) Rational((safeRatio * 100).toInt(), 100) else Rational(100, ((1f / safeRatio) * 100).toInt())
                val params = PictureInPictureParams.Builder().setAspectRatio(rat).build()
                controlsVisible = false
                act.enterPictureInPictureMode(params)
            }.onFailure {
                Toast.makeText(context, "PiP mode unavailable on this device", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "PiP requires Android 8.0+", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleOrientation() {
        saveNow()
        val currentlyLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val nextMode = if (currentlyLandscape) {
            PlayerOrientationMode.PORTRAIT
        } else {
            PlayerOrientationMode.LANDSCAPE
        }
        sessionVm.setOrientationMode(nextMode)
        activity?.requestedOrientation = nextMode.activityInfo
        showHud("Rotation: ${nextMode.label}", kind = "resize")
    }

    fun takeSnapshot() {
        val vUri = videoUri ?: return
        val atMs = positionMs
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(context, vUri)
                    val frame = mmr.getFrameAtTime(atMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                        ?: return@withContext false
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "Vreniq_Snap_${System.currentTimeMillis()}.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Vreniq")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                    }
                    val outUri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext false
                    context.contentResolver.openOutputStream(outUri)?.use { out ->
                        frame.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        context.contentResolver.update(outUri, values, null, null)
                    }
                    frame.recycle()
                    true
                } catch (_: Exception) {
                    false
                } finally {
                    runCatching { mmr.release() }
                }
            }
            Toast.makeText(
                context,
                if (saved) "Snapshot saved to Pictures/Vreniq!" else "Could not capture frame.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val titleText = session.videoTitle
        .takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
        ?: videoUri?.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
            ?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
        ?: if (videoUri != null) "Video" else "Vreniq Player"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (videoUri == null) {
            DeviceVideoBrowserScreen(
                hasPermission = hasVideoPerm,
                decoderMode = decoderMode,
                resizeMode = resizeMode,
                historyState = historyState,
                browserView = session.browserView,
                sortOption = session.sortOption,
                selectedFolderId = session.selectedFolderId,
                onBrowserViewChange = sessionVm::setBrowserView,
                onSortOptionChange = sessionVm::setSortOption,
                onSelectedFolderChange = sessionVm::setSelectedFolderId,
                onResumeModeChange = sessionVm::setResumeMode,
                onClearHistory = {
                    sessionVm.clearWatchHistory()
                    Toast.makeText(context, "Watch history cleared", Toast.LENGTH_SHORT).show()
                },
                onRequestPermission = { videoPermLauncher.launch(requiredVideoPermission()) },
                onOpenGalleryPicker = {
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                onOpenFilesPicker = { filePicker.launch(arrayOf("video/*")) },
                onDecoderChange = { sessionVm.setDecoderMode(it) },
                onResizeChange = sessionVm::setResizeMode,
                onPlayVideo = { uri, queue, idx, title, folder ->
                    sessionVm.openVideo(
                        uri = uri,
                        queue = queue,
                        queueIndex = idx,
                        openedFromBrowser = true,
                        title = title,
                        folderName = folder
                    )
                },
                onPlayVideoFromStart = { uri, queue, idx, title, folder ->
                    sessionVm.openVideoFromStart(
                        uri = uri,
                        queue = queue,
                        queueIndex = idx,
                        openedFromBrowser = true,
                        title = title,
                        folderName = folder
                    )
                },
                onEditInVideoStudio = onEditInVideoStudio,
                onRemoveFromHistory = { uriStr ->
                    sessionVm.removeFromHistory(uriStr)
                    Toast.makeText(context, "Removed from watch history", Toast.LENGTH_SHORT).show()
                },
                settings = settings,
                onOpenSettings = { showFullSettings = true },
                onBack = onBack
            )
        } else {
            // Video Surface
            AndroidView(
                factory = { ctx ->
                    val pv = LayoutInflater.from(ctx).inflate(
                        R.layout.video_editor_player_view,
                        null,
                        false
                    ) as PlayerView
                    pv.apply {
                        useController = false
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                        player = exoPlayer
                        this.resizeMode = resizeMode.media3Mode
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                    view.resizeMode = resizeMode.media3Mode
                    view.subtitleView?.let { sv ->
                        sv.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, settings.subtitleSizeSp)
                        val fgColor = (settings.subtitleColorHex or 0xFF000000L).toInt()
                        val bgColor = if (settings.subtitleBgEnabled) android.graphics.Color.argb(175, 0, 0, 0) else android.graphics.Color.TRANSPARENT
                        val edgeType = if (settings.subtitleBgEnabled) CaptionStyleCompat.EDGE_TYPE_NONE else CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
                        sv.setStyle(
                            CaptionStyleCompat(
                                fgColor,
                                bgColor,
                                android.graphics.Color.TRANSPARENT,
                                edgeType,
                                android.graphics.Color.BLACK,
                                null
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale * (if (mirrorH) -1f else 1f)
                        scaleY = zoomScale * (if (flipV) -1f else 1f)
                    }
            )

            // Night Mode Warm Dimmed Filter Overlay
            if (nightModeEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x7A140B00))
                )
            }

            // Gesture surface overlay (disabled while locked or resume prompt is active)
            if (!isLocked && pendingResumePrompt == null) {
                var horizAccum by remember { mutableFloatStateOf(0f) }
                var startSeekPos by remember { mutableLongStateOf(0L) }
                var brightnessAccum by remember { mutableFloatStateOf(0.5f) }
                var volumeAccum by remember { mutableFloatStateOf(0.5f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(settings.doubleTapSeekSec) {
                            detectTapGestures(
                                onTap = { controlsVisible = !controlsVisible },
                                onDoubleTap = { offset ->
                                    val seekMs = settings.doubleTapSeekSec * 1000L
                                    if (offset.x < size.width / 2f) {
                                        exoPlayer.seekTo((exoPlayer.currentPosition - seekMs).coerceAtLeast(0L))
                                        doubleTapSide = "LEFT"
                                        showHud("-${settings.doubleTapSeekSec}s", kind = "seek")
                                    } else {
                                        val target = if (durationMs > 0L) (exoPlayer.currentPosition + seekMs).coerceAtMost(durationMs) else exoPlayer.currentPosition + seekMs
                                        exoPlayer.seekTo(target)
                                        doubleTapSide = "RIGHT"
                                        showHud("+${settings.doubleTapSeekSec}s", kind = "seek")
                                    }
                                },
                                onLongPress = {
                                    longPressBoost = true
                                    showHud("2.0× Speed", kind = "speed")
                                },
                                onPress = {
                                    tryAwaitRelease()
                                    if (longPressBoost) {
                                        longPressBoost = false
                                        gestureHudText = null
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    horizAccum = 0f
                                    startSeekPos = exoPlayer.currentPosition
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    if (durationMs > 0L) {
                                        horizAccum += dragAmount
                                        val deltaMs = (horizAccum * 120f).toLong()
                                        val target = (startSeekPos + deltaMs).coerceIn(0L, durationMs)
                                        val sign = if (deltaMs >= 0) "+" else "-"
                                        val absSec = kotlin.math.abs(deltaMs) / 1000L
                                        showHud("${formatPlayerTimecode(target)}  ($sign${absSec}s)", target.toFloat() / durationMs, "seek")
                                    }
                                },
                                onDragEnd = {
                                    if (durationMs > 0L) {
                                        val deltaMs = (horizAccum * 120f).toLong()
                                        exoPlayer.seekTo((startSeekPos + deltaMs).coerceIn(0L, durationMs))
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                if (kotlin.math.abs(zoom - 1f) > 0.015f) {
                                    zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                    showHud("Zoom ${"%.1f".format(zoomScale)}×", kind = "resize")
                                }
                            }
                        }
                ) {
                    // Left side vertical swipe = Brightness
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight(0.86f)
                            .fillMaxWidth(0.42f)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        val win = activity?.window
                                        val currentAttr = win?.attributes?.screenBrightness ?: -1f
                                        brightnessAccum = if (currentAttr in 0f..1f) {
                                            currentAttr
                                        } else {
                                            val sysBri = runCatching {
                                                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
                                            }.getOrDefault(128)
                                            (sysBri / 255f).coerceIn(0.02f, 1f)
                                        }
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        val win = activity?.window ?: return@detectVerticalDragGestures
                                        val sensitivity = (size.height * 0.72f).coerceAtLeast(220f)
                                        brightnessAccum = (brightnessAccum - dragAmount / sensitivity).coerceIn(0.02f, 1f)
                                        val lp = win.attributes
                                        lp.screenBrightness = brightnessAccum
                                        win.attributes = lp
                                        showHud("Brightness ${(brightnessAccum * 100).toInt()}%", brightnessAccum, "brightness")
                                    }
                                )
                            }
                    )
                    // Right side vertical swipe = Volume
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight(0.86f)
                            .fillMaxWidth(0.42f)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        volumeAccum = curVol.toFloat() / maxVol.toFloat()
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        val sensitivity = (size.height * 0.72f).coerceAtLeast(220f)
                                        volumeAccum = (volumeAccum - dragAmount / sensitivity).coerceIn(0f, 1f)
                                        val targetVol = kotlin.math.round(volumeAccum * maxVol).toInt().coerceIn(0, maxVol)
                                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        if (targetVol != curVol) {
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                        }
                                        showHud("Volume ${(volumeAccum * 100).toInt()}%", volumeAccum, "volume")
                                    }
                                )
                            }
                    )
                }
            } else if (isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) { detectTapGestures { controlsVisible = !controlsVisible } }
                )
            }

            // Double-tap ripple feedback badges
            AnimatedVisibility(
                visible = doubleTapSide == "LEFT",
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 42.dp)
            ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Replay10, null, tint = accent, modifier = Modifier.size(34.dp))
                        Text("-${settings.doubleTapSeekSec}s", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            AnimatedVisibility(
                visible = doubleTapSide == "RIGHT",
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 42.dp)
            ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Forward10, null, tint = accent, modifier = Modifier.size(34.dp))
                        Text("+${settings.doubleTapSeekSec}s", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Vertical gesture bars
            AnimatedVisibility(
                visible = gestureHudText != null && gestureHudKind == "brightness",
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp)
            ) {
                VerticalGestureBar(
                    icon = Icons.Rounded.BrightnessHigh,
                    progress = gestureHudProgress.coerceIn(0f, 1f),
                    percentText = "${(gestureHudProgress.coerceIn(0f, 1f) * 100).toInt()}%",
                    accentColor = Color(0xFFFFD54F)
                )
            }
            AnimatedVisibility(
                visible = gestureHudText != null && gestureHudKind == "volume",
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 28.dp)
            ) {
                VerticalGestureBar(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    progress = gestureHudProgress.coerceIn(0f, 1f),
                    percentText = "${(gestureHudProgress.coerceIn(0f, 1f) * 100).toInt()}%",
                    accentColor = accent
                )
            }

            // Floating Center HUD Pill
            AnimatedVisibility(
                visible = gestureHudText != null && gestureHudKind != "brightness" && gestureHudKind != "volume",
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val icon = when (gestureHudKind) {
                            "speed" -> Icons.Rounded.Speed
                            "resize" -> Icons.Rounded.AspectRatio
                            else -> Icons.Rounded.PlayArrow
                        }
                        Icon(icon, null, tint = accent, modifier = Modifier.size(26.dp))
                        Text(gestureHudText.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleMedium)
                        if (gestureHudProgress in 0f..1f) {
                            LinearProgressIndicator(
                                progress = { gestureHudProgress },
                                color = accent,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.width(130.dp).height(4.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            // Quick Zoom Reset chip
            if (!isLocked && pendingResumePrompt == null && zoomScale > 1.02f && controlsVisible) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 62.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable {
                            zoomScale = 1f
                            showHud("Zoom Reset 1.0×", kind = "resize")
                        }
                        .testTag("mx_zoom_reset_btn")
                ) {
                    Text(
                        "${"%.1f".format(zoomScale)}× • Reset",
                        color = accent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Lock button when locked
            if (isLocked) {
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(), exit = fadeOut(),
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 20.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.5.dp, accent)
                    ) {
                        IconButton(onClick = { isLocked = false; controlsVisible = true }) {
                            Icon(Icons.Rounded.LockOpen, "Unlock screen", tint = accent)
                        }
                    }
                }
            } else if (pendingResumePrompt == null) {
                // Top & Bottom Controls Overlay
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(), exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Top bar + Floating MX Quick Shortcuts Row
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent)))
                                .statusBarsPadding()
                                .align(Alignment.TopCenter)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = ::handleBackFromVideo,
                                    modifier = Modifier.testTag("mx_back_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                                }
                                Text(
                                    titleText,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, accent),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showDecoderSheet = true }
                                        .testTag("mx_decoder_pill")
                                ) {
                                    Text(
                                        decoderMode.badge,
                                        color = accent,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                IconButton(onClick = { showAudioSheet = true }, modifier = Modifier.testTag("mx_audio_track_btn")) {
                                    Icon(Icons.Rounded.Audiotrack, "Audio tracks", tint = Color.White)
                                }
                                IconButton(onClick = { showSubtitleSheet = true }, modifier = Modifier.testTag("mx_subtitle_btn")) {
                                    Icon(Icons.Rounded.Subtitles, "Subtitles", tint = Color.White)
                                }
                                IconButton(onClick = { showMoreSheet = true }, modifier = Modifier.testTag("mx_more_btn")) {
                                    Icon(Icons.Rounded.MoreVert, "More options", tint = Color.White)
                                }
                            }

                            // MX Player Floating Quick Shortcuts Bar (00:06, 00:27, 00:58)
                            if (settings.showShortcutsBar) {
                                val orderedShortcuts = PlayerShortcut.entries.filter { settings.enabledShortcuts.contains(it) }
                                val visibleList = if (shortcutsExpanded) orderedShortcuts else orderedShortcuts.take(6)
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(visibleList) { sc ->
                                        val (icon, active, onTap) = when (sc) {
                                            PlayerShortcut.SPEED -> Triple(Icons.Rounded.Speed, showSpeedSheet || playbackSpeed != 1f) { showSpeedSheet = !showSpeedSheet }
                                            PlayerShortcut.BG_PLAY -> Triple(Icons.Rounded.Headphones, backgroundPlayActive) {
                                                sessionVm.toggleBackgroundPlay()
                                                Toast.makeText(
                                                    context,
                                                    if (!backgroundPlayActive) "Background playback enabled" else "Background playback off",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            PlayerShortcut.LOOP -> Triple(
                                                if (loopMode == PlayerLoopMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                                loopMode != PlayerLoopMode.NONE
                                            ) {
                                                sessionVm.cycleLoopMode()
                                                showHud("Loop: ${when (loopMode) { PlayerLoopMode.NONE -> "One"; PlayerLoopMode.ONE -> "All"; PlayerLoopMode.ALL -> "Off" }}", kind = "resize")
                                            }
                                            PlayerShortcut.MUTE -> Triple(
                                                if (audioDisabled) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                                audioDisabled
                                            ) {
                                                val next = !audioDisabled
                                                sessionVm.setAudioDisabled(next)
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, next).build()
                                                showHud(if (next) "Muted" else "Unmuted", kind = "volume")
                                            }
                                            PlayerShortcut.ROTATE -> Triple(Icons.Rounded.ScreenRotation, false) { toggleOrientation() }
                                            PlayerShortcut.NIGHT_MODE -> Triple(Icons.Rounded.DarkMode, nightModeEnabled) {
                                                sessionVm.toggleNightMode()
                                                showHud(if (!nightModeEnabled) "Night Mode ON" else "Night Mode OFF", kind = "brightness")
                                            }
                                            PlayerShortcut.SNAPSHOT -> Triple(Icons.Rounded.CameraAlt, false) { takeSnapshot() }
                                            PlayerShortcut.EQUALIZER -> Triple(Icons.Rounded.Equalizer, settings.eqEnabled) { showEqPanel = true }
                                            PlayerShortcut.AB_REPEAT -> Triple(Icons.Rounded.Repeat, loopAMs >= 0L) {
                                                when {
                                                    loopAMs < 0L -> {
                                                        sessionVm.setLoopPoints(positionMs, -1L)
                                                        showHud("Loop A: ${formatPlayerTimecode(positionMs)}", kind = "seek")
                                                    }
                                                    loopBMs < 0L && positionMs > loopAMs -> {
                                                        sessionVm.setLoopPoints(loopAMs, positionMs)
                                                        showHud("Loop A–B Set", kind = "seek")
                                                    }
                                                    else -> {
                                                        sessionVm.setLoopPoints(-1L, -1L)
                                                        showHud("Loop A–B Cleared", kind = "seek")
                                                    }
                                                }
                                            }
                                            PlayerShortcut.SLEEP_TIMER -> Triple(Icons.Rounded.Bedtime, sleepDeadlineMs > 0L) {
                                                val nextMin = when (sleepTimerMinutes) { 0 -> 15; 15 -> 30; 30 -> 60; else -> 0 }
                                                sessionVm.setSleepTimer(nextMin, if (nextMin > 0) System.currentTimeMillis() + nextMin * 60_000L else 0L)
                                                showHud(if (nextMin == 0) "Sleep Timer Off" else "Sleep: ${nextMin}m", kind = "speed")
                                            }
                                            PlayerShortcut.MIRROR_H -> Triple(Icons.Rounded.Flip, mirrorH) {
                                                sessionVm.toggleMirrorH()
                                                showHud(if (!mirrorH) "Mirror ON" else "Mirror OFF", kind = "resize")
                                            }
                                            PlayerShortcut.FLIP_V -> Triple(Icons.Rounded.ScreenRotation, flipV) {
                                                sessionVm.toggleFlipV()
                                                showHud(if (!flipV) "Flip V ON" else "Flip V OFF", kind = "resize")
                                            }
                                            PlayerShortcut.SHUFFLE -> Triple(Icons.Rounded.Shuffle, shuffleEnabled) {
                                                sessionVm.toggleShuffle()
                                                showHud(if (!shuffleEnabled) "Shuffle ON" else "Shuffle OFF", kind = "speed")
                                            }
                                            PlayerShortcut.PIP -> Triple(Icons.Rounded.PictureInPictureAlt, false) { enterPipModeNow() }
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = if (active) accent.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.48f),
                                            border = BorderStroke(1.dp, if (active) accent else Color.White.copy(alpha = 0.2f)),
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .clickable(onClick = onTap)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(icon, sc.label, tint = if (active) accent else Color.White, modifier = Modifier.size(17.dp))
                                            }
                                        }
                                    }
                                    if (orderedShortcuts.size > 6) {
                                        item {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.48f),
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .clickable { shortcutsExpanded = !shortcutsExpanded }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (shortcutsExpanded) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                                                        contentDescription = "Expand shortcuts",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Inline Speed Slider Bar right beneath shortcuts (00:41–00:46)
                            AnimatedVisibility(visible = showSpeedSheet) {
                                InlineSpeedSliderBar(
                                    speed = playbackSpeed,
                                    accent = accent,
                                    onSpeedChange = { sessionVm.setPlaybackSpeed(it.coerceIn(0.25f, 4f)) },
                                    onClose = { showSpeedSheet = false },
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }

                        // Bottom bar
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .align(Alignment.BottomCenter),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = formatPlayerTimecode(positionMs),
                                    color = Color.White,
                                    style = MonoTimecodeStyle,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                val sliderValue = if (durationMs > 0L) positionMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f
                                val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                                Slider(
                                    value = sliderValue,
                                    onValueChange = { v ->
                                        positionMs = v.toLong()
                                        exoPlayer.seekTo(v.toLong())
                                    },
                                    valueRange = 0f..sliderMax,
                                    thumb = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    },
                                    track = { sliderState ->
                                        val frac = ((sliderState.value - sliderState.valueRange.start) /
                                            (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(1f))
                                            .coerceIn(0f, 1f)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(Color.White.copy(alpha = 0.28f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(frac)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(accent)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .testTag("mx_seek_slider")
                                )
                                Text(
                                    text = formatPlayerTimecode(durationMs),
                                    color = Color.White.copy(alpha = 0.88f),
                                    style = MonoTimecodeStyle,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (activeQueue.size > 1 && activeQueueIdx >= 0) {
                                    IconButton(
                                        enabled = activeQueueIdx > 0,
                                        onClick = {
                                            saveNow()
                                            sessionVm.switchQueueIndex((activeQueueIdx - 1).coerceAtLeast(0))
                                        },
                                        modifier = Modifier.testTag("mx_prev_video_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.SkipPrevious,
                                            "Previous video",
                                            tint = if (activeQueueIdx > 0) Color.White else Color.White.copy(alpha = 0.3f),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val seekMs = settings.doubleTapSeekSec * 1000L
                                        exoPlayer.seekTo((exoPlayer.currentPosition - seekMs).coerceAtLeast(0L))
                                        showHud("-${settings.doubleTapSeekSec}s", kind = "seek")
                                    },
                                    modifier = Modifier.testTag("mx_rewind_10_btn")
                                ) {
                                    Icon(Icons.Rounded.Replay10, "Back ${settings.doubleTapSeekSec} seconds", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = accent,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    IconButton(
                                        onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                                        modifier = Modifier.testTag("mx_play_pause_btn")
                                    ) {
                                        Icon(
                                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            if (isPlaying) "Pause" else "Play",
                                            tint = Color.Black,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                IconButton(
                                    onClick = {
                                        val seekMs = settings.doubleTapSeekSec * 1000L
                                        val target = if (durationMs > 0L) (exoPlayer.currentPosition + seekMs).coerceAtMost(durationMs) else exoPlayer.currentPosition + seekMs
                                        exoPlayer.seekTo(target)
                                        showHud("+${settings.doubleTapSeekSec}s", kind = "seek")
                                    },
                                    modifier = Modifier.testTag("mx_forward_10_btn")
                                ) {
                                    Icon(Icons.Rounded.Forward10, "Forward ${settings.doubleTapSeekSec} seconds", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                                if (activeQueue.size > 1 && activeQueueIdx >= 0) {
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(
                                        enabled = activeQueueIdx < activeQueue.lastIndex,
                                        onClick = {
                                            saveNow()
                                            sessionVm.switchQueueIndex((activeQueueIdx + 1).coerceAtMost(activeQueue.lastIndex))
                                        },
                                        modifier = Modifier.testTag("mx_next_video_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.SkipNext,
                                            "Next video",
                                            tint = if (activeQueueIdx < activeQueue.lastIndex) Color.White else Color.White.copy(alpha = 0.3f),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { isLocked = true }, modifier = Modifier.testTag("mx_lock_btn")) {
                                        Icon(Icons.Rounded.Lock, "Lock controls", tint = Color.White)
                                    }
                                    IconButton(onClick = ::toggleOrientation, modifier = Modifier.testTag("mx_rotate_btn")) {
                                        Icon(Icons.Rounded.ScreenRotation, "Rotate screen", tint = Color.White)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (resizeMode == PlayerResizeMode.STRETCH) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, if (resizeMode == PlayerResizeMode.STRETCH) accent else Color.White.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { cycleResizeMode() }
                                            .testTag("mx_resize_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.AspectRatio, "Change screen fit or stretch", tint = Color.White, modifier = Modifier.size(16.dp))
                                            Text(resizeMode.label, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    IconButton(
                                        onClick = { filePicker.launch(arrayOf("video/*")) },
                                        modifier = Modifier.testTag("mx_open_another_btn")
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, "Open another video", tint = Color.White)
                                    }
                                }
                            }

                            val showBadges = playbackSpeed != 1f || loopAMs >= 0L || audioBoostDb > 0.1f || sleepDeadlineMs > 0L
                            if (showBadges) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (playbackSpeed != 1f) StatusBadge("${"%.2f".format(playbackSpeed)}×", accent)
                                    if (audioBoostDb > 0.1f) StatusBadge("Boost +${audioBoostDb.toInt()}dB", accent)
                                    if (loopAMs >= 0L) StatusBadge(if (loopBMs > loopAMs) "Loop A–B" else "A: ${formatPlayerTimecode(loopAMs)}", accent)
                                    if (sleepDeadlineMs > 0L) {
                                        val remMin = ((sleepDeadlineMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
                                        StatusBadge("Sleep ${remMin}m", accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bold MX Center Resize Mode Label ("STRETCH", "CROP", "FIT TO SCREEN", "100%")
            AnimatedVisibility(
                visible = centerResizeFlash != null,
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = centerResizeFlash.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // MX Player Inline "Continue from where you stopped.  START OVER" Banner (00:05)
            AnimatedVisibility(
                visible = inlineContinueBannerMs != null && pendingResumePrompt == null,
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, bottom = if (controlsVisible) 118.dp else 22.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xE010141C),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { sessionVm.dismissInlineContinueBanner() }
                        )
                        Text(
                            text = "Continue from where you stopped.",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "START OVER",
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    sessionVm.dismissInlineContinueBanner()
                                    exoPlayer.seekTo(0L)
                                    positionMs = 0L
                                    videoUri?.let { sessionVm.historyStore.resetProgress(it) }
                                    showHud("Starting from 00:00", kind = "seek")
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // MX Player-style "Continue Watching / Start Over" Prompt Overlay (for ASK mode)
            pendingResumePrompt?.let { prompt ->
                VideoResumePromptOverlay(
                    prompt = prompt,
                    onResume = {
                        sessionVm.resolveResumeChoice(resumeFromSaved = true)
                        exoPlayer.seekTo(prompt.positionMs)
                        positionMs = prompt.positionMs
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                        showHud("Resumed from ${formatPlayerTimecode(prompt.positionMs)}", kind = "seek")
                    },
                    onStartOver = {
                        sessionVm.resolveResumeChoice(resumeFromSaved = false)
                        exoPlayer.seekTo(0L)
                        positionMs = 0L
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                        showHud("Starting from 00:00", kind = "seek")
                    }
                )
            }
        }
    }

    // --- Decoder Selection Dialog (00:51) ---
    if (showDecoderSheet) {
        DecoderSelectDialog(
            current = decoderMode,
            accent = accent,
            onSelect = { mode ->
                if (decoderMode != mode) {
                    sessionVm.setDecoderMode(
                        mode = mode,
                        currentPosMs = exoPlayer.currentPosition.coerceAtLeast(positionMs),
                        playWhenReady = exoPlayer.playWhenReady
                    )
                }
                showDecoderSheet = false
            },
            onDismiss = { showDecoderSheet = false }
        )
    }

    // --- Right-Side Audio Track Panel (00:53–00:57) ---
    if (showAudioSheet) {
        val selIdx = audioTracks.indexOfFirst { it.selected }
        AudioTrackSidePanel(
            audioTracks = audioTracks.map { it.label to it.details },
            selectedIndex = selIdx,
            audioDisabled = audioDisabled,
            audioBoostDb = audioBoostDb,
            stereoMode = settings.stereoMode,
            audioDelayMs = audioDelayMs,
            accent = accent,
            onSelectTrack = { idx ->
                val tr = audioTracks.getOrNull(idx) ?: return@AudioTrackSidePanel
                sessionVm.setAudioDisabled(false)
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                    .setOverrideForType(TrackSelectionOverride(tr.trackGroup, listOf(tr.trackIndex)))
                    .build()
                refreshTrackLists(exoPlayer.currentTracks)
                showAudioSheet = false
            },
            onToggleDisable = { disable ->
                sessionVm.setAudioDisabled(disable)
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, disable)
                    .build()
                showAudioSheet = false
            },
            onOpenExternal = {
                showAudioSheet = false
                extAudioPicker.launch(arrayOf("audio/*"))
            },
            onBoostChange = { sessionVm.setAudioBoostDb(it) },
            onStereoModeChange = { mode -> sessionVm.updateSettings { it.copy(stereoMode = mode) } },
            onAudioDelayChange = { sessionVm.setAudioDelayMs(it) },
            onDismiss = { showAudioSheet = false }
        )
    }

    // --- Right-Side Subtitle Panel ---
    if (showSubtitleSheet) {
        val selIdx = subtitleTracks.indexOfFirst { it.selected }
        SubtitleSidePanel(
            subtitleTracks = subtitleTracks.map { it.label to it.details },
            selectedIndex = selIdx,
            subtitlesDisabled = subtitlesDisabled,
            settings = settings,
            accent = accent,
            onSelectTrack = { idx ->
                val st = subtitleTracks.getOrNull(idx) ?: return@SubtitleSidePanel
                sessionVm.setSubtitlesDisabled(false)
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setOverrideForType(TrackSelectionOverride(st.trackGroup, listOf(st.trackIndex)))
                    .build()
                refreshTrackLists(exoPlayer.currentTracks)
                showSubtitleSheet = false
            },
            onToggleDisable = { disable ->
                sessionVm.setSubtitlesDisabled(disable)
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, disable)
                    .build()
                showSubtitleSheet = false
            },
            onOpenExternal = {
                showSubtitleSheet = false
                extSubPicker.launch(arrayOf("*/*"))
            },
            onUpdateSettings = sessionVm::updateSettings,
            onDismiss = { showSubtitleSheet = false }
        )
    }

    // --- Real 5-Band Equalizer Sheet (00:13) ---
    if (showEqPanel) {
        VideoEqBottomPanel(
            enabled = settings.eqEnabled,
            presetName = settings.eqPresetName,
            bandLevelsMb = settings.eqBandLevelsMb,
            accent = accent,
            onToggleEnabled = { on -> sessionVm.updateSettings { it.copy(eqEnabled = on) } },
            onSelectPreset = { name, bands -> sessionVm.updateSettings { it.copy(eqEnabled = true, eqPresetName = name, eqBandLevelsMb = bands) } },
            onBandChange = { idx, mb ->
                sessionVm.updateSettings { cur ->
                    val next = cur.eqBandLevelsMb.toMutableList()
                    while (next.size < 5) next.add(0)
                    next[idx] = mb
                    cur.copy(eqPresetName = "Custom", eqBandLevelsMb = next)
                }
            },
            onDismiss = { showEqPanel = false }
        )
    }

    // --- Right-Side More Options Grid (00:59–01:05) ---
    if (showMoreSheet) {
        val currentBookmarks = videoUri?.let { settings.bookmarksFor(it.toString()) }.orEmpty()
        val hasBookmarkHere = currentBookmarks.any { kotlin.math.abs(it - positionMs) < 3000L }
        MoreOptionsSideGrid(
            settings = settings,
            nightMode = nightModeEnabled,
            mirrorH = mirrorH,
            flipV = flipV,
            hasBookmarkHere = hasBookmarkHere,
            accent = accent,
            onOpenQueue = { showMoreSheet = false; showQueuePanel = true },
            onCycleResize = { cycleResizeMode() },
            onToggleBookmark = {
                videoUri?.let {
                    sessionVm.toggleBookmark(it, positionMs)
                    Toast.makeText(context, if (hasBookmarkHere) "Bookmark removed" else "Bookmarked ${formatPlayerTimecode(positionMs)}", Toast.LENGTH_SHORT).show()
                }
            },
            onEditVideo = {
                val u = videoUri
                saveNow()
                showMoreSheet = false
                if (u != null) onEditInVideoStudio(u)
            },
            onToggleNightMode = { sessionVm.toggleNightMode() },
            onOpenEq = { showMoreSheet = false; showEqPanel = true },
            onShowInfo = { showMoreSheet = false; showInfoDialog = true },
            onEnterPip = { showMoreSheet = false; enterPipModeNow() },
            onCycleSleepTimer = {
                val nextMin = when (sleepTimerMinutes) { 0 -> 15; 15 -> 30; 30 -> 60; else -> 0 }
                sessionVm.setSleepTimer(nextMin, if (nextMin > 0) System.currentTimeMillis() + nextMin * 60_000L else 0L)
                Toast.makeText(context, if (nextMin == 0) "Sleep timer off" else "Sleep timer: ${nextMin}m", Toast.LENGTH_SHORT).show()
            },
            onToggleMirror = { sessionVm.toggleMirrorH() },
            onToggleFlipV = { sessionVm.toggleFlipV() },
            onToggleLock = { showMoreSheet = false; isLocked = true },
            onOpenSettings = { showMoreSheet = false; showFullSettings = true },
            onResetAll = {
                sessionVm.resetVideoTransformAndDisplay()
                zoomScale = 1f
                showMoreSheet = false
                showHud("Display & Audio Reset", kind = "resize")
            },
            onToggleShortcutsBar = { on -> sessionVm.updateSettings { it.copy(showShortcutsBar = on) } },
            onToggleShortcutItem = sessionVm::toggleShortcut,
            onDismiss = { showMoreSheet = false }
        )
    }

    // --- Playing Queue Side Drawer ---
    if (showQueuePanel) {
        val queueTitles = remember(activeQueue) {
            activeQueue.mapIndexed { idx, uri ->
                historyState.recordFor(uri)?.title?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
                    ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { !it.all(Char::isDigit) }
                    ?: "Video #${idx + 1}"
            }
        }
        PlayingQueueSidePanel(
            queueTitles = queueTitles,
            currentIndex = activeQueueIdx,
            accent = accent,
            onSelectIndex = { idx ->
                saveNow()
                sessionVm.switchQueueIndex(idx)
                showQueuePanel = false
            },
            onDismiss = { showQueuePanel = false }
        )
    }

    // --- Video Info & Bookmarks Dialog ---
    if (showInfoDialog && videoUri != null) {
        val bm = settings.bookmarksFor(videoUri.toString())
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("Video Info", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(titleText, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text("Decoder: ${decoderMode.badge} • Aspect: ${resizeMode.label}", style = MaterialTheme.typography.bodySmall)
                    Text("Duration: ${formatPlayerTimecode(durationMs)} • Position: ${formatPlayerTimecode(positionMs)}", style = MaterialTheme.typography.bodySmall)
                    if (bm.isNotEmpty()) {
                        Text("Bookmarks (tap to jump):", style = MaterialTheme.typography.labelLarge)
                        InlineBookmarkJumpRow(
                            bookmarksMs = bm,
                            accent = accent,
                            onJump = { ms ->
                                exoPlayer.seekTo(ms)
                                positionMs = ms
                                showInfoDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) { Text("Close") }
            }
        )
    }

    // --- Full-Screen MX Player Settings Hierarchy (01:06–01:45) ---
    if (showFullSettings) {
        VideoPlayerSettingsScreen(
            settings = settings,
            historyState = historyState,
            decoderMode = decoderMode,
            resizeMode = resizeMode,
            onUpdateSettings = sessionVm::updateSettings,
            onResumeModeChange = sessionVm::setResumeMode,
            onDecoderChange = { mode -> sessionVm.setDecoderMode(mode) },
            onResizeChange = sessionVm::setResizeMode,
            onClearHistory = {
                sessionVm.clearWatchHistory()
                Toast.makeText(context, "Watch history cleared", Toast.LENGTH_SHORT).show()
            },
            onClearBookmarks = {
                sessionVm.settingsStore.clearBookmarks()
                Toast.makeText(context, "Bookmarks cleared", Toast.LENGTH_SHORT).show()
            },
            onResetAllSettings = {
                sessionVm.settingsStore.resetAll()
                Toast.makeText(context, "Settings reset to defaults", Toast.LENGTH_SHORT).show()
            },
            onBack = { showFullSettings = false }
        )
    }
}

@Composable
private fun VerticalGestureBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    progress: Float,
    percentText: String,
    accentColor: Color
) {
    val clamped = progress.coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Black.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = accentColor, modifier = Modifier.size(22.dp))
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(128.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(clamped)
                        .clip(RoundedCornerShape(99.dp))
                        .background(accentColor)
                )
            }
            Text(
                text = percentText,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatusBadge(text: String, accent: Color = Color(0xFF00C2FF)) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = accent.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
    ) {
        Text(
            text = text,
            color = accent,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
