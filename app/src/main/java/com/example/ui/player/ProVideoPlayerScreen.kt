package com.example.ui.player

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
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
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.VideoResumeMode
import com.example.ui.components.formatTimecode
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
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx) else null
            } else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Video" }
        ?: "Video"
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

    // Gesture feedback HUD
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudProgress by remember { mutableFloatStateOf(-1f) }
    var gestureHudKind by remember { mutableStateOf("") }
    var doubleTapSide by remember { mutableStateOf<String?>(null) }

    // Sheets
    var showDecoderSheet by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }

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

    LaunchedEffect(audioBoostDb, loudnessEnhancer) {
        runCatching {
            loudnessEnhancer?.apply {
                enabled = audioBoostDb > 0.1f
                setTargetGain((audioBoostDb * 100f).toInt().coerceIn(0, 1200))
            }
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
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                refreshTrackLists(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (decoderMode == PlayerDecoderMode.HW) {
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
                showHud("Resumed from ${formatTimecode(initialTargetPos)}", kind = "seek")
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
    LaunchedEffect(controlsVisible, isPlaying, isLocked, pendingResumePrompt, showAudioSheet, showSubtitleSheet, showDecoderSheet, showMoreSheet, showSpeedSheet) {
        val anySheet = showAudioSheet || showSubtitleSheet || showDecoderSheet || showMoreSheet || showSpeedSheet
        if (controlsVisible && isPlaying && !isLocked && pendingResumePrompt == null && !anySheet) {
            delay(4200L)
            controlsVisible = false
        }
    }

    fun cycleResizeMode() {
        val nextIdx = (PlayerResizeMode.entries.indexOf(resizeMode) + 1) % PlayerResizeMode.entries.size
        val next = PlayerResizeMode.entries[nextIdx]
        sessionVm.setResizeMode(next)
        showHud("Screen: ${next.label}", kind = "resize")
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

    val titleText = session.videoTitle.ifBlank {
        videoUri?.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Video" } ?: "Vreniq Player"
    }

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
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    }
            )

            // Gesture surface overlay (disabled while locked or resume prompt is active)
            if (!isLocked && pendingResumePrompt == null) {
                var horizAccum by remember { mutableFloatStateOf(0f) }
                var startSeekPos by remember { mutableLongStateOf(0L) }
                var brightnessAccum by remember { mutableFloatStateOf(0.5f) }
                var volumeAccum by remember { mutableFloatStateOf(0.5f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { controlsVisible = !controlsVisible },
                                onDoubleTap = { offset ->
                                    if (offset.x < size.width / 2f) {
                                        exoPlayer.seekBack()
                                        doubleTapSide = "LEFT"
                                        showHud("-10s", kind = "seek")
                                    } else {
                                        exoPlayer.seekForward()
                                        doubleTapSide = "RIGHT"
                                        showHud("+10s", kind = "seek")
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
                                        showHud("${formatTimecode(target)}  ($sign${absSec}s)", target.toFloat() / durationMs, "seek")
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
                        Icon(Icons.Rounded.Replay10, null, tint = Color(0xFF00C2FF), modifier = Modifier.size(34.dp))
                        Text("-10s", color = Color.White, style = MaterialTheme.typography.labelLarge)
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
                        Icon(Icons.Rounded.Forward10, null, tint = Color(0xFF00C2FF), modifier = Modifier.size(34.dp))
                        Text("+10s", color = Color.White, style = MaterialTheme.typography.labelLarge)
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
                    accentColor = Color(0xFF00C2FF)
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
                        Icon(icon, null, tint = Color(0xFF00C2FF), modifier = Modifier.size(26.dp))
                        Text(gestureHudText.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleMedium)
                        if (gestureHudProgress in 0f..1f) {
                            LinearProgressIndicator(
                                progress = { gestureHudProgress },
                                color = Color(0xFF00C2FF),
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
                    border = BorderStroke(1.dp, Color(0xFF00C2FF)),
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
                        color = Color(0xFF80F0FF),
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
                        border = BorderStroke(1.5.dp, Color(0xFF00C2FF))
                    ) {
                        IconButton(onClick = { isLocked = false; controlsVisible = true }) {
                            Icon(Icons.Rounded.LockOpen, "Unlock screen", tint = Color(0xFF00C2FF))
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
                        // Top bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)))
                                .statusBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .align(Alignment.TopCenter),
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
                            if (onOpenMediaHub != null) {
                                IconButton(
                                    onClick = {
                                        saveNow()
                                        onOpenMediaHub()
                                    },
                                    modifier = Modifier.testTag("mx_open_gallery_hub_btn")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, "Open Gallery & Media Hub", tint = Color(0xFF00E5FF))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF00C2FF).copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(0xFF00C2FF)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showDecoderSheet = true }
                                    .testTag("mx_decoder_pill")
                            ) {
                                Text(
                                    decoderMode.badge,
                                    color = Color(0xFF00E5FF),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(onClick = { showAudioSheet = true }, modifier = Modifier.testTag("mx_audio_track_btn")) {
                                Icon(Icons.Rounded.Audiotrack, "Audio tracks", tint = Color.White)
                            }
                            IconButton(onClick = { showSubtitleSheet = true }, modifier = Modifier.testTag("mx_subtitle_btn")) {
                                Icon(Icons.Rounded.Subtitles, "Subtitles", tint = Color.White)
                            }
                            IconButton(onClick = { showSpeedSheet = true }, modifier = Modifier.testTag("mx_speed_btn")) {
                                Icon(Icons.Rounded.Speed, "Playback speed", tint = Color.White)
                            }
                            IconButton(onClick = { showMoreSheet = true }, modifier = Modifier.testTag("mx_more_btn")) {
                                Icon(Icons.Rounded.MoreVert, "More options", tint = Color.White)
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(formatTimecode(positionMs), color = Color.White, style = MonoTimecodeStyle)
                                Slider(
                                    value = if (durationMs > 0L) positionMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f,
                                    onValueChange = { v ->
                                        positionMs = v.toLong()
                                        exoPlayer.seekTo(v.toLong())
                                    },
                                    valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color(0xFF00C2FF),
                                        activeTrackColor = Color(0xFF00C2FF),
                                        inactiveTrackColor = Color.White.copy(alpha = 0.30f)
                                    ),
                                    modifier = Modifier.weight(1f).testTag("mx_seek_slider")
                                )
                                Text(formatTimecode(durationMs), color = Color.White.copy(alpha = 0.85f), style = MonoTimecodeStyle)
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
                                    onClick = { exoPlayer.seekBack(); showHud("-10s", kind = "seek") },
                                    modifier = Modifier.testTag("mx_rewind_10_btn")
                                ) {
                                    Icon(Icons.Rounded.Replay10, "Back 10 seconds", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF00C2FF),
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
                                    onClick = { exoPlayer.seekForward(); showHud("+10s", kind = "seek") },
                                    modifier = Modifier.testTag("mx_forward_10_btn")
                                ) {
                                    Icon(Icons.Rounded.Forward10, "Forward 10 seconds", tint = Color.White, modifier = Modifier.size(30.dp))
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
                                        color = if (resizeMode == PlayerResizeMode.STRETCH) Color(0xFF00C2FF).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, if (resizeMode == PlayerResizeMode.STRETCH) Color(0xFF00C2FF) else Color.White.copy(alpha = 0.3f)),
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
                                    if (playbackSpeed != 1f) StatusBadge("${"%.2f".format(playbackSpeed)}×")
                                    if (audioBoostDb > 0.1f) StatusBadge("Boost +${audioBoostDb.toInt()}dB")
                                    if (loopAMs >= 0L) StatusBadge(if (loopBMs > loopAMs) "Loop A–B" else "A: ${formatTimecode(loopAMs)}")
                                    if (sleepDeadlineMs > 0L) {
                                        val remMin = ((sleepDeadlineMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
                                        StatusBadge("Sleep ${remMin}m")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // MX Player-style "Continue Watching / Start Over" Prompt Overlay
            pendingResumePrompt?.let { prompt ->
                VideoResumePromptOverlay(
                    prompt = prompt,
                    onResume = {
                        sessionVm.resolveResumeChoice(resumeFromSaved = true)
                        exoPlayer.seekTo(prompt.positionMs)
                        positionMs = prompt.positionMs
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                        showHud("Resumed from ${formatTimecode(prompt.positionMs)}", kind = "seek")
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

    // --- Decoder Selection Sheet ---
    if (showDecoderSheet) {
        ModalBottomSheet(onDismissRequest = { showDecoderSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Decoder Mode", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Switching preserves your exact playback timestamp automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PlayerDecoderMode.entries.forEach { mode ->
                    val selected = decoderMode == mode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (decoderMode != mode) {
                                    sessionVm.setDecoderMode(
                                        mode = mode,
                                        currentPosMs = exoPlayer.currentPosition.coerceAtLeast(positionMs),
                                        playWhenReady = exoPlayer.playWhenReady
                                    )
                                }
                                showDecoderSheet = false
                            }
                            .testTag("mx_decoder_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary) {
                                Text(
                                    mode.badge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.title, style = MaterialTheme.typography.titleMedium)
                                Text(mode.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // --- Audio Tracks & Boost Sheet ---
    if (showAudioSheet) {
        ModalBottomSheet(onDismissRequest = { showAudioSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Audio Tracks & Volume Boost", style = MaterialTheme.typography.headlineSmall)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Volume Boost", style = MaterialTheme.typography.titleSmall)
                            Text("${100 + (audioBoostDb * 8.3f).toInt()}% (+${audioBoostDb.toInt()} dB)", style = MonoTimecodeStyle)
                        }
                        Slider(
                            value = audioBoostDb,
                            onValueChange = { sessionVm.setAudioBoostDb(it) },
                            valueRange = 0f..12f,
                            modifier = Modifier.testTag("mx_audio_boost_slider")
                        )
                    }
                }
                Text("Available Audio Tracks", style = MaterialTheme.typography.titleSmall)
                if (audioTracks.isEmpty()) {
                    Text("Default single audio track active (open an MKV/multi-dub video to switch languages).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height((audioTracks.size * 58).coerceAtMost(200).dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(audioTracks) { tr ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (tr.selected && !audioDisabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        sessionVm.setAudioDisabled(false)
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                            .setOverrideForType(TrackSelectionOverride(tr.trackGroup, listOf(tr.trackIndex)))
                                            .build()
                                        refreshTrackLists(exoPlayer.currentTracks)
                                        showAudioSheet = false
                                    }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr.label, style = MaterialTheme.typography.titleSmall)
                                        Text(tr.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (tr.selected && !audioDisabled) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val next = !audioDisabled
                            sessionVm.setAudioDisabled(next)
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, next)
                                .build()
                            showAudioSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (audioDisabled) "Enable Audio" else "Mute / Disable")
                    }
                    Button(
                        onClick = {
                            showAudioSheet = false
                            extAudioPicker.launch(arrayOf("audio/*"))
                        },
                        modifier = Modifier.weight(1f).testTag("mx_load_ext_audio_btn")
                    ) {
                        Text("Load Audio File")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // --- Subtitle Sheet ---
    if (showSubtitleSheet) {
        ModalBottomSheet(onDismissRequest = { showSubtitleSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Subtitles", style = MaterialTheme.typography.headlineSmall)
                if (subtitleTracks.isEmpty()) {
                    Text("No embedded subtitles found. Load a .srt or .vtt file below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    subtitleTracks.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (st.selected && !subtitlesDisabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    sessionVm.setSubtitlesDisabled(false)
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(TrackSelectionOverride(st.trackGroup, listOf(st.trackIndex)))
                                        .build()
                                    refreshTrackLists(exoPlayer.currentTracks)
                                    showSubtitleSheet = false
                                }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.label, style = MaterialTheme.typography.titleSmall)
                                    Text(st.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (st.selected && !subtitlesDisabled) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val next = !subtitlesDisabled
                            sessionVm.setSubtitlesDisabled(next)
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, next)
                                .build()
                            showSubtitleSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (subtitlesDisabled) "Show Subtitles" else "Hide Subtitles")
                    }
                    Button(
                        onClick = {
                            showSubtitleSheet = false
                            extSubPicker.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.weight(1f).testTag("mx_load_ext_sub_btn")
                    ) {
                        Icon(Icons.Rounded.ClosedCaption, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open .SRT/.VTT")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // --- Playback Speed Sheet ---
    if (showSpeedSheet) {
        ModalBottomSheet(onDismissRequest = { showSpeedSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Playback Speed", style = MaterialTheme.typography.headlineSmall)
                    Text("${"%.2f".format(playbackSpeed)}×", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = playbackSpeed,
                    onValueChange = { sessionVm.setPlaybackSpeed((kotlin.math.round(it * 20f) / 20f).coerceIn(0.25f, 4f)) },
                    valueRange = 0.25f..4f,
                    modifier = Modifier.testTag("mx_speed_slider")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f, 4f)) { spd ->
                        FilterChip(
                            selected = kotlin.math.abs(playbackSpeed - spd) < 0.03f,
                            onClick = { sessionVm.setPlaybackSpeed(spd) },
                            label = { Text("${if (spd % 1f == 0f) spd.toInt().toString() else spd.toString()}×") }
                        )
                    }
                }
                Text("Tip: Press & hold anywhere on the video for instant 2× fast-forward!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // --- More Options Sheet ---
    if (showMoreSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Screen & Pro Tools", style = MaterialTheme.typography.headlineSmall)

                Text("Screen Aspect Mode", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlayerResizeMode.entries) { mode ->
                        FilterChip(
                            selected = resizeMode == mode,
                            onClick = { sessionVm.setResizeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("mx_resize_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                Text("Screen Rotation", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlayerOrientationMode.entries) { mode ->
                        FilterChip(
                            selected = orientationMode == mode,
                            onClick = {
                                saveNow()
                                sessionVm.setOrientationMode(mode)
                                activity?.requestedOrientation = mode.activityInfo
                            },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("mx_orient_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                Text("Resume Playback", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VideoResumeMode.entries) { mode ->
                        FilterChip(
                            selected = historyState.resumeMode == mode,
                            onClick = { sessionVm.setResumeMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Text("A–B Repeat Loop", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { sessionVm.setLoopPoints(positionMs, loopBMs) }, modifier = Modifier.weight(1f)) {
                        Text(if (loopAMs >= 0L) "A: ${formatTimecode(loopAMs)}" else "Set A")
                    }
                    OutlinedButton(onClick = { if (loopAMs >= 0L && positionMs > loopAMs) sessionVm.setLoopPoints(loopAMs, positionMs) }, modifier = Modifier.weight(1f)) {
                        Text(if (loopBMs > 0L) "B: ${formatTimecode(loopBMs)}" else "Set B")
                    }
                    TextButton(onClick = { sessionVm.setLoopPoints(-1L, -1L) }) {
                        Text("Clear")
                    }
                }

                Text("Sleep Timer", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0, 15, 30, 60)) { mins ->
                        FilterChip(
                            selected = sleepTimerMinutes == mins,
                            onClick = {
                                sessionVm.setSleepTimer(
                                    minutes = mins,
                                    deadlineMs = if (mins > 0) System.currentTimeMillis() + mins * 60_000L else 0L
                                )
                            },
                            label = { Text(if (mins == 0) "Off" else "${mins}m") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            showMoreSheet = false
                            takeSnapshot()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Snapshot")
                    }
                    OutlinedButton(
                        onClick = {
                            val u = videoUri
                            saveNow()
                            showMoreSheet = false
                            if (u != null) onEditInVideoStudio(u)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Video")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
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
private fun StatusBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = Color(0xFF00C2FF).copy(alpha = 0.2f),
        border = BorderStroke(1.dp, Color(0xFF00C2FF).copy(alpha = 0.6f))
    ) {
        Text(
            text = text,
            color = Color(0xFF80F0FF),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
