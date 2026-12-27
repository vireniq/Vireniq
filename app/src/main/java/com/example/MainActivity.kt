package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.HubMediaHelper
import com.example.data.HubMediaSource
import com.example.data.PinnedMediaStore
import com.example.data.ProjectKind
import com.example.data.StudioTab
import com.example.ui.ai.AiStudioScreen
import com.example.ui.camera.ProCameraScreen
import com.example.ui.cloud.CloudSettingsScreen
import com.example.ui.cloud.WelcomeOnboardingDialog
import com.example.ui.components.VreniqTopBar
import com.example.ui.converter.MediaConverterScreen
import com.example.ui.export.ExportHistorySheet
import com.example.ui.export.ExportSheet
import com.example.ui.home.StudioHomeScreen
import com.example.ui.hub.MediaHubScreen
import com.example.ui.music.MusicEditorScreen
import com.example.ui.photo.BatchExportSheet
import com.example.ui.photo.CollageMakerSheet
import com.example.ui.photo.MagicEraserSheet
import com.example.ui.photo.PhotoStudioScreen
import com.example.ui.photo.SlideshowMakerSheet
import com.example.ui.player.ProAudioPlayerScreen
import com.example.ui.player.ProVideoPlayerScreen
import com.example.ui.theme.VreniqTheme
import com.example.ui.video.SubtitleSheet
import com.example.ui.video.VideoEditorScreen
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.VideoPlayerSessionViewModel

private data class NavDest(
    val tab: StudioTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryDests = listOf(
    NavDest(StudioTab.HOME, "Studio", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDest(StudioTab.PLAYER, "Player", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
    NavDest(StudioTab.CAMERA, "Camera", Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt),
    NavDest(StudioTab.AUDIO_PLAYER, "Audio", Icons.Rounded.Headphones, Icons.Outlined.Headphones),
    NavDest(StudioTab.AI, "AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI/ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable full edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            VreniqApp()
        }
    }
}

@Composable
private fun VreniqApp(
    studioVm: StudioViewModel = viewModel(),
    cloudVm: CloudSyncViewModel = viewModel(),
    playerSessionVm: VideoPlayerSessionViewModel = viewModel()
) {
    val userPrefs by studioVm.userPrefs.collectAsStateWithLifecycle()
    val activeTab by studioVm.activeTab.collectAsStateWithLifecycle()
    val projects by studioVm.savedProjects.collectAsStateWithLifecycle()
    val currentProject by studioVm.currentProject.collectAsStateWithLifecycle()
    val playheadMs by studioVm.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by studioVm.isPlaying.collectAsStateWithLifecycle()
    val isAudioPlaying by studioVm.isAudioPlaying.collectAsStateWithLifecycle()
    val canUndo by studioVm.canUndo.collectAsStateWithLifecycle()
    val canRedo by studioVm.canRedo.collectAsStateWithLifecycle()
    val aiState by studioVm.aiState.collectAsStateWithLifecycle()
    val exportState by studioVm.exportState.collectAsStateWithLifecycle()
    val extractingAudio by studioVm.extractingAudio.collectAsStateWithLifecycle()
    val exportHistory by studioVm.exportHistory.collectAsStateWithLifecycle()
    val copiedGrade by studioVm.copiedGrade.collectAsStateWithLifecycle()
    val snackbarMsg by studioVm.snackbarMessage.collectAsStateWithLifecycle()

    val currentUser by cloudVm.currentUser.collectAsStateWithLifecycle()
    val cloudState by cloudVm.cloudState.collectAsStateWithLifecycle()
    val isSyncing by cloudVm.isSyncing.collectAsStateWithLifecycle()
    val syncMessage by cloudVm.syncMessage.collectAsStateWithLifecycle()

    var showExportSheet by remember { mutableStateOf(false) }
    var showCollageSheet by remember { mutableStateOf(false) }
    var showMagicEraserSheet by remember { mutableStateOf(false) }
    var showBatchExportSheet by remember { mutableStateOf(false) }
    var showSlideshowSheet by remember { mutableStateOf(false) }
    var showExportHistorySheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    val playerSession by playerSessionVm.session.collectAsStateWithLifecycle()
    var converterInitialVideoUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val pinnedMediaStore = remember { PinnedMediaStore(context) }
    val pinnedItems by pinnedMediaStore.items.collectAsStateWithLifecycle()
    val hubItems = remember(pinnedItems, exportHistory, projects) {
        HubMediaHelper.buildUnifiedHubItems(pinnedItems, exportHistory, projects)
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            studioVm.clearSnackbar()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                studioVm.flushCurrentDraftNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back navigation returns secondary tabs to Studio Home cleanly (or Players back to caller tab)
    BackHandler(enabled = activeTab != StudioTab.HOME) {
        studioVm.flushCurrentDraftNow()
        val target = if (activeTab == StudioTab.PLAYER || activeTab == StudioTab.AUDIO_PLAYER) {
            playerSession.returnTab
        } else {
            StudioTab.HOME
        }
        studioVm.selectTab(target)
    }

    VreniqTheme(themeMode = userPrefs.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp
            val isImmersivePlayer = activeTab == StudioTab.PLAYER || activeTab == StudioTab.AUDIO_PLAYER
            val isFullScreenWorkspace = isImmersivePlayer || activeTab == StudioTab.VIDEO || activeTab == StudioTab.PHOTO
            val topTitle = when (activeTab) {
                StudioTab.HOME -> "Vreniq Studio"
                StudioTab.MEDIA_HUB -> "Media Hub"
                StudioTab.VIDEO -> currentProject.title
                StudioTab.CAMERA -> "Pro Camera"
                StudioTab.PHOTO -> "Photo Studio"
                StudioTab.MUSIC -> "Music & Mix"
                StudioTab.PLAYER -> "Vreniq Player"
                StudioTab.AUDIO_PLAYER -> "PowerAudio EQ"
                StudioTab.CONVERTER -> "Format Converter"
                StudioTab.AI -> "Vreniq AI"
                StudioTab.CLOUD -> "Cloud & Settings"
            }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (activeTab != StudioTab.CAMERA && !isFullScreenWorkspace) {
                        VreniqTopBar(
                            themeMode = userPrefs.themeMode,
                            isSignedIn = currentUser != null,
                            title = topTitle,
                            onThemeModeSelect = studioVm::setThemeMode,
                            onCloudClick = {
                                studioVm.selectTab(
                                    if (activeTab == StudioTab.CLOUD) StudioTab.HOME else StudioTab.CLOUD
                                )
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail && !isFullScreenWorkspace) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            primaryDests.forEach { dest ->
                                val selected = activeTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if ((dest.tab == StudioTab.PLAYER || dest.tab == StudioTab.AUDIO_PLAYER) &&
                                            activeTab != dest.tab
                                        ) {
                                            playerSessionVm.setReturnTab(
                                                if (activeTab != StudioTab.PLAYER && activeTab != StudioTab.AUDIO_PLAYER) activeTab else StudioTab.HOME
                                            )
                                        }
                                        studioVm.selectTab(dest.tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail && !isFullScreenWorkspace) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            primaryDests.forEach { dest ->
                                val selected = activeTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if ((dest.tab == StudioTab.PLAYER || dest.tab == StudioTab.AUDIO_PLAYER) &&
                                            activeTab != dest.tab
                                        ) {
                                            playerSessionVm.setReturnTab(
                                                if (activeTab != StudioTab.PLAYER && activeTab != StudioTab.AUDIO_PLAYER) activeTab else StudioTab.HOME
                                            )
                                        }
                                        studioVm.selectTab(dest.tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Crossfade(
                        targetState = activeTab,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        label = "tabFade"
                    ) { tab ->
                        when (tab) {
                            StudioTab.HOME -> StudioHomeScreen(
                                projects = projects,
                                onNewVideo = { uri, ratio ->
                                    studioVm.createNewProject(ProjectKind.VIDEO, ratio, uri)
                                },
                                onNewPhoto = { uri ->
                                    studioVm.createNewProject(ProjectKind.PHOTO, mediaUri = uri)
                                },
                                onOpenCamera = { studioVm.selectTab(StudioTab.CAMERA) },
                                onOpenMusic = { studioVm.createNewProject(ProjectKind.AUDIO) },
                                onOpenVideoPlayer = {
                                    playerSessionVm.openBrowser()
                                    playerSessionVm.setReturnTab(StudioTab.HOME)
                                    studioVm.selectTab(StudioTab.PLAYER)
                                },
                                onOpenMediaHub = { studioVm.selectTab(StudioTab.MEDIA_HUB) },
                                onOpenAudioPlayer = {
                                    playerSessionVm.setReturnTab(StudioTab.HOME)
                                    studioVm.selectTab(StudioTab.AUDIO_PLAYER)
                                },
                                onOpenConverter = {
                                    converterInitialVideoUri = null
                                    studioVm.selectTab(StudioTab.CONVERTER)
                                },
                                onOpenAiStudio = { studioVm.selectTab(StudioTab.AI) },
                                onExtractAudioFromVideo = { uri ->
                                    studioVm.createNewProject(ProjectKind.AUDIO)
                                    studioVm.extractAudioFromVideoUri(uri, "Video Sound")
                                },
                                onOpenCollage = { showCollageSheet = true },
                                onOpenSlideshow = { showSlideshowSheet = true },
                                onOpenExportHistory = { showExportHistorySheet = true },
                                exportHistoryCount = exportHistory.size,
                                onOpenProject = studioVm::openProject,
                                onDeleteProject = studioVm::deleteLocalProject,
                                onApplyTemplate = studioVm::applyEditTemplate
                            )

                            StudioTab.MEDIA_HUB -> MediaHubScreen(
                                items = hubItems,
                                onAddPinnedItems = pinnedMediaStore::addAll,
                                onRemoveItem = { item ->
                                    when (item.source) {
                                        HubMediaSource.DEVICE_PICKED -> pinnedMediaStore.remove(item.id)
                                        HubMediaSource.EXPORT -> studioVm.removeExportHistory(item.id.removePrefix("exp_"))
                                        HubMediaSource.DRAFT -> item.projectId?.let(studioVm::deleteLocalProject)
                                    }
                                    studioVm.showMessage(
                                        if (item.source == HubMediaSource.DRAFT) "Draft deleted." else "Removed from Media Hub."
                                    )
                                },
                                onPlayVideo = { uri, queue, index ->
                                    playerSessionVm.openVideo(
                                        uri = uri,
                                        queue = queue,
                                        queueIndex = index,
                                        openedFromBrowser = false,
                                        returnTab = StudioTab.MEDIA_HUB
                                    )
                                    studioVm.selectTab(StudioTab.PLAYER)
                                },
                                onEditVideo = { item ->
                                    val draft = item.projectId?.let { pid -> projects.firstOrNull { it.id == pid } }
                                    if (draft != null) {
                                        studioVm.openProject(draft)
                                    } else {
                                        studioVm.createNewProject(ProjectKind.VIDEO, mediaUri = item.uri, title = item.title.substringBeforeLast('.'))
                                    }
                                },
                                onEditPhoto = { item ->
                                    val draft = item.projectId?.let { pid -> projects.firstOrNull { it.id == pid } }
                                    if (draft != null) {
                                        studioVm.openProject(draft)
                                    } else {
                                        studioVm.createNewProject(ProjectKind.PHOTO, mediaUri = item.uri, title = item.title.substringBeforeLast('.'))
                                    }
                                },
                                onConvertVideo = { uri ->
                                    converterInitialVideoUri = uri
                                    studioVm.selectTab(StudioTab.CONVERTER)
                                },
                                onPhotoConverted = { uri, title, mime ->
                                    studioVm.recordExport(title, uri, mime, mime.substringAfter('/').uppercase())
                                },
                                onOpenEmptyPlayer = {
                                    playerSessionVm.openBrowser()
                                    playerSessionVm.setReturnTab(StudioTab.MEDIA_HUB)
                                    studioVm.selectTab(StudioTab.PLAYER)
                                }
                            )

                            StudioTab.VIDEO -> VideoEditorScreen(
                                project = currentProject,
                                playheadMs = playheadMs,
                                isPlaying = isPlaying,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                aiState = aiState,
                                extractingAudio = extractingAudio,
                                onTogglePlay = studioVm::togglePlayback,
                                onSeek = studioVm::setPlayhead,
                                onUndo = studioVm::undo,
                                onRedo = studioVm::redo,
                                onAddClip = { uri, layer -> studioVm.addVideoClip(uri, layerTrack = layer) },
                                onSplitClip = studioVm::splitClipAtPlayhead,
                                onDuplicateClip = studioVm::duplicateClip,
                                onDeleteClip = studioVm::deleteClip,
                                onClipSpeed = { id, spd -> studioVm.updateClip(id) { it.copy(speed = spd) } },
                                onClipReverseToggle = { id -> studioVm.updateClip(id) { it.copy(reversed = !it.reversed) } },
                                onClipTransition = { id, t -> studioVm.setClipTransition(id, t) },
                                onClipTransitionWithDuration = { id, t, dur -> studioVm.setClipTransition(id, t, dur) },
                                onApplyTransitionAll = studioVm::applyTransitionToAll,
                                onApplySpeedAll = studioVm::applySpeedToAll,
                                onClipVolume = studioVm::setClipVolume,
                                onToggleClipMute = studioVm::toggleClipMute,
                                onToggleMuteAllClips = studioVm::toggleMuteAllClips,
                                onClipOpacity = studioVm::setClipOpacity,
                                onReplaceClipUri = studioVm::replaceClipUri,
                                onSwapClip = studioVm::swapMainClip,
                                onSwitchClipToPip = studioVm::switchClipToPip,
                                onSwitchPipToMain = studioVm::switchPipToMainClip,
                                onFilterSelect = { studioVm.setFilter(it) },
                                onFilterStrength = studioVm::setFilterStrength,
                                onAdjustChange = studioVm::updateAdjustments,
                                onChromaChange = studioVm::updateChromaKey,
                                onAspectRatio = studioVm::setAspectRatio,
                                onCanvasStyle = studioVm::setCanvasStyle,
                                onCanvasColor = studioVm::setCanvasColor,
                                onCanvasBlur = studioVm::setCanvasBlur,
                                onCanvasGradient = studioVm::setCanvasGradient,
                                onTopFadeMask = studioVm::setTopFadeMask,
                                onBottomFadeMask = studioVm::setBottomFadeMask,
                                onFadeMaskColor = studioVm::setFadeMaskColor,
                                onCanvasPadding = studioVm::setCanvasPadding,
                                onRemoveCanvas = studioVm::removeCanvas,
                                onVideoFitMode = studioVm::setVideoFitMode,
                                onVideoZoom = studioVm::setVideoZoom,
                                onVideoPan = studioVm::setVideoPan,
                                onVideoRotation = studioVm::setVideoRotation,
                                onVideoTransformGesture = studioVm::setVideoTransform,
                                onResetVideoTransform = studioVm::resetVideoTransform,
                                onStabilize = studioVm::setStabilizeLevel,
                                onAddText = { studioVm.addTextOverlay(it) },
                                onAddTextItem = studioVm::addTextOverlayItem,
                                onUpdateText = studioVm::updateTextOverlay,
                                onRemoveText = studioVm::removeTextOverlay,
                                onAddSticker = studioVm::addSticker,
                                onAddStickerItem = studioVm::addStickerItem,
                                onUpdateSticker = studioVm::updateSticker,
                                onRemoveSticker = studioVm::removeSticker,
                                onAddKeyframe = { studioVm.addKeyframeAtPlayhead() },
                                onRemoveKeyframe = studioVm::removeKeyframe,
                                onRenameProject = studioVm::renameProject,
                                onTrimClip = studioVm::trimClip,
                                onFreezeFrame = studioVm::addFreezeFrameFromClip,
                                onRotate90 = studioVm::rotate90,
                                onFlipH = studioVm::toggleFlipH,
                                onFlipV = studioVm::toggleFlipV,
                                onMaskShape = studioVm::setMaskShape,
                                onAddPip = studioVm::addPipOverlay,
                                onUpdatePip = studioVm::updatePipOverlay,
                                onRemovePip = studioVm::removePipOverlay,
                                onAddDoodle = studioVm::addDoodleStroke,
                                onUndoDoodle = studioVm::undoLastDoodle,
                                onClearDoodles = studioVm::clearDoodles,
                                onSpeedCurve = studioVm::setSpeedCurve,
                                onVideoFx = studioVm::setVideoFx,
                                onVideoFxTiming = studioVm::setVideoFxTiming,
                                onVideoFxIntensity = studioVm::setVideoFxIntensity,
                                onUpdateClipAnimation = studioVm::updateClipAnimation,
                                onAutoBeats = studioVm::autoDetectBeats,
                                onClearBeats = studioVm::clearBeats,
                                onHslChange = studioVm::updateHsl,
                                onRetouchChange = studioVm::updateRetouch,
                                onBgReplace = studioVm::setBgReplaceUri,
                                onCropBounds = studioVm::setCropBounds,
                                onExtractAudio = { studioVm.extractAudioFromVideoUri(it) },
                                onImportAudioFile = { studioVm.importAudioUri(it, "Audio File") },
                                onToggleSmoothSlowMo = studioVm::toggleSmoothSlowMo,
                                onExportReversedMp4 = { clipId ->
                                    showExportSheet = true
                                    studioVm.exportReversedClipMp4(clipId)
                                },
                                onExportSmoothSlowMoMp4 = { clipId ->
                                    showExportSheet = true
                                    studioVm.exportSmoothSlowMoClipMp4(clipId)
                                },
                                onToggleProjectDucking = studioVm::toggleProjectAudioDucking,
                                onOpenSubtitles = { showSubtitleSheet = true },
                                onCopyGrade = studioVm::copyGradePreset,
                                onPasteGrade = studioVm::pasteGradePreset,
                                hasCopiedGrade = copiedGrade != null,
                                onOpenMusicTab = { studioVm.selectTab(StudioTab.MUSIC) },
                                onRunAiEnhance = { studioVm.runAiQualityEnhance("video clip frame") },
                                onGenerateAiCaption = studioVm::generateAiCaption,
                                onUpdateExportConfig = studioVm::updateExportConfig,
                                onSaveDraft = { studioVm.flushCurrentDraftNow() },
                                onExportClick = { showExportSheet = true },
                                onBack = {
                                    studioVm.selectTab(StudioTab.HOME)
                                }
                            )

                            StudioTab.CAMERA -> ProCameraScreen(
                                watermarkEnabled = userPrefs.cameraWatermark,
                                onWatermarkToggle = studioVm::setIncludeWatermark,
                                onCapturedPhotoToEditor = { uri ->
                                    studioVm.createNewProject(ProjectKind.PHOTO, mediaUri = uri, title = "Camera Photo")
                                },
                                onCapturedVideoToEditor = { uri ->
                                    studioVm.createNewProject(ProjectKind.VIDEO, mediaUri = uri, title = "Camera Reel")
                                }
                            )

                            StudioTab.PHOTO -> PhotoStudioScreen(
                                project = currentProject,
                                aiState = aiState,
                                onPickPhoto = studioVm::setPhotoUri,
                                onFilterSelect = { studioVm.setFilter(it) },
                                onFilterStrength = { studioVm.setFilter(currentProject.filterId, it) },
                                onAdjustChange = studioVm::updateAdjustments,
                                onResetAdjust = studioVm::resetAdjustments,
                                onAspectRatio = studioVm::setAspectRatio,
                                onCanvasStyle = studioVm::setCanvasStyle,
                                onCanvasColor = studioVm::setCanvasColor,
                                onCanvasBlur = studioVm::setCanvasBlur,
                                onCanvasGradient = studioVm::setCanvasGradient,
                                onTopFadeMask = studioVm::setTopFadeMask,
                                onBottomFadeMask = studioVm::setBottomFadeMask,
                                onFadeMaskColor = studioVm::setFadeMaskColor,
                                onCanvasPadding = studioVm::setCanvasPadding,
                                onCanvasCorner = studioVm::setCanvasCorner,
                                onAddText = { studioVm.addTextOverlay(it) },
                                onAddTextItem = studioVm::addTextOverlayItem,
                                onUpdateText = studioVm::updateTextOverlay,
                                onRemoveText = studioVm::removeTextOverlay,
                                onAddSticker = studioVm::addSticker,
                                onAddStickerItem = studioVm::addStickerItem,
                                onUpdateSticker = studioVm::updateSticker,
                                onRemoveSticker = studioVm::removeSticker,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                onUndo = studioVm::undo,
                                onRedo = studioVm::redo,
                                onRotate90 = studioVm::rotate90,
                                onFlipH = studioVm::toggleFlipH,
                                onFlipV = studioVm::toggleFlipV,
                                onFitMode = studioVm::setVideoFitMode,
                                onZoom = studioVm::setVideoZoom,
                                onPan = studioVm::setVideoPan,
                                onRotation = studioVm::setVideoRotation,
                                onTransformGesture = studioVm::setVideoTransform,
                                onResetTransform = studioVm::resetVideoTransform,
                                onMaskShape = studioVm::setMaskShape,
                                onToggleBgRemoved = studioVm::toggleBgRemoved,
                                onAddDoodle = studioVm::addDoodleStroke,
                                onUndoDoodle = studioVm::undoLastDoodle,
                                onClearDoodles = studioVm::clearDoodles,
                                onHslChange = studioVm::updateHsl,
                                onRetouchChange = studioVm::updateRetouch,
                                onBgReplace = studioVm::setBgReplaceUri,
                                onCropBounds = studioVm::setCropBounds,
                                onOpenCollage = { showCollageSheet = true },
                                onOpenMagicEraser = {
                                    if (!currentProject.photoUriString.isNullOrBlank()) {
                                        showMagicEraserSheet = true
                                    } else {
                                        studioVm.showMessage("Pick or capture a photo first to use Magic Eraser.")
                                    }
                                },
                                onOpenBatchExport = { showBatchExportSheet = true },
                                onCopyGrade = studioVm::copyGradePreset,
                                onPasteGrade = studioVm::pasteGradePreset,
                                hasCopiedGrade = copiedGrade != null,
                                onRunAiEnhance = { studioVm.runAiQualityEnhance("portrait or studio photo") },
                                onExportClick = { showExportSheet = true },
                                onBack = {
                                    studioVm.flushCurrentDraftNow()
                                    studioVm.selectTab(StudioTab.HOME)
                                }
                            )

                            StudioTab.MUSIC -> MusicEditorScreen(
                                project = currentProject,
                                extractingAudio = extractingAudio,
                                isAudioPlaying = isAudioPlaying,
                                onToggleMixPlay = studioVm::toggleAudioMixPlayback,
                                onExportAudio = studioVm::exportMixedAudio,
                                onExtractFromVideo = { studioVm.extractAudioFromVideoUri(it, "Extracted Audio") },
                                onImportAudio = { studioVm.importAudioUri(it, "Imported Music") },
                                onAddVoiceoverTrack = studioVm::addAudioTrack,
                                onUpdateTrack = studioVm::updateAudioTrack,
                                onSplitTrack = studioVm::splitAudioTrack,
                                onDeleteTrack = studioVm::deleteAudioTrack,
                                onAddSfx = studioVm::addProceduralSfx,
                                onGenerateTts = studioVm::generateTtsVoiceover,
                                onAutoDetectBeats = studioVm::autoDetectBeats
                            )

                            StudioTab.PLAYER -> ProVideoPlayerScreen(
                                sessionVm = playerSessionVm,
                                onBack = { studioVm.selectTab(playerSession.returnTab) },
                                onOpenMediaHub = { studioVm.selectTab(StudioTab.MEDIA_HUB) },
                                onEditInVideoStudio = { uri ->
                                    studioVm.createNewProject(ProjectKind.VIDEO, mediaUri = uri, title = "Edited Video")
                                }
                            )

                            StudioTab.AUDIO_PLAYER -> ProAudioPlayerScreen(
                                onBack = { studioVm.selectTab(playerSession.returnTab) },
                                onSendToMusicMixer = { uri ->
                                    studioVm.createNewProject(ProjectKind.AUDIO)
                                    studioVm.importAudioUri(uri, "Player Track")
                                }
                            )

                            StudioTab.CONVERTER -> MediaConverterScreen(
                                initialVideoUri = converterInitialVideoUri,
                                onPlayConvertedVideo = { uri ->
                                    playerSessionVm.openVideo(
                                        uri = uri,
                                        queue = listOf(uri),
                                        queueIndex = 0,
                                        openedFromBrowser = false,
                                        returnTab = StudioTab.MEDIA_HUB
                                    )
                                    studioVm.selectTab(StudioTab.PLAYER)
                                },
                                onOpenAudioPlayer = {
                                    playerSessionVm.setReturnTab(StudioTab.CONVERTER)
                                    studioVm.selectTab(StudioTab.AUDIO_PLAYER)
                                }
                            )

                            StudioTab.AI -> AiStudioScreen(
                                onOpenInPhotoEditor = { uri ->
                                    studioVm.createNewProject(ProjectKind.PHOTO, mediaUri = uri, title = "Vreniq Artwork")
                                }
                            )

                            StudioTab.CLOUD -> CloudSettingsScreen(
                                user = currentUser,
                                cloudState = cloudState,
                                isSyncing = isSyncing,
                                syncMessage = syncMessage,
                                localCount = projects.size,
                                userPrefs = userPrefs,
                                onThemeSelect = studioVm::setThemeMode,
                                onDefaultExportChange = studioVm::setDefaultExport,
                                onWatermarkToggle = studioVm::setIncludeWatermark,
                                onDeleteAccount = {
                                    cloudVm.deleteAccountAndCloudData { studioVm.showMessage(it) }
                                },
                                onSyncNow = {
                                    cloudVm.syncAllLocalProjects(projects, studioVm::markProjectSyncState)
                                },
                                onRestoreProject = { cp ->
                                    cloudVm.restoreProject(cp, studioVm::upsertRestoredProject)
                                },
                                onDeleteBackup = cloudVm::deleteBackup,
                                onMessage = studioVm::showMessage
                            )
                        }
                    }
                }
            }

            if (showExportSheet) {
                ExportSheet(
                    project = currentProject,
                    encoderCaps = studioVm.encoderCaps,
                    exportState = exportState,
                    onDismiss = { showExportSheet = false },
                    onStartExport = studioVm::startExport,
                    onResetState = studioVm::resetExportState
                )
            }

            if (showCollageSheet) {
                CollageMakerSheet(
                    initialWatermark = userPrefs.cameraWatermark,
                    onDismiss = { showCollageSheet = false },
                    onSaveCollage = { uris, layout, gapPx, cornerPx, bgHex, ratio, includeWm ->
                        studioVm.exportCollage(
                            uris = uris,
                            layout = layout,
                            gapPx = gapPx,
                            cornerPx = cornerPx,
                            bgColorHex = bgHex,
                            ratio = ratio,
                            includeWatermark = includeWm,
                            onDone = { res ->
                                if (res.isSuccess) showCollageSheet = false
                            }
                        )
                    }
                )
            }

            if (showSlideshowSheet) {
                SlideshowMakerSheet(
                    initialWatermark = userPrefs.cameraWatermark,
                    onDismiss = { showSlideshowSheet = false },
                    onCreateSlideshow = { uris, secPerSlide, ratio, filterId, includeWm, customWm ->
                        showSlideshowSheet = false
                        showExportSheet = true
                        studioVm.exportSlideshow(
                            uris = uris,
                            secondsPerSlide = secPerSlide,
                            ratio = ratio,
                            filterId = filterId,
                            includeWatermark = includeWm,
                            customWatermarkText = customWm
                        )
                    }
                )
            }

            if (showExportHistorySheet) {
                ExportHistorySheet(
                    items = exportHistory,
                    onDismiss = { showExportHistorySheet = false },
                    onRemove = studioVm::removeExportHistory,
                    onClearAll = studioVm::clearExportHistory,
                    onPlayVideo = { uri ->
                        showExportHistorySheet = false
                        playerSessionVm.openVideo(
                            uri = uri,
                            queue = listOf(uri),
                            queueIndex = 0,
                            openedFromBrowser = false,
                            returnTab = StudioTab.HOME
                        )
                        studioVm.selectTab(StudioTab.PLAYER)
                    }
                )
            }

            if (showSubtitleSheet) {
                SubtitleSheet(
                    totalDurationMs = currentProject.totalDurationMs,
                    onDismiss = { showSubtitleSheet = false },
                    onApplySubtitles = { overlays ->
                        studioVm.applySubtitles(overlays)
                        showSubtitleSheet = false
                    },
                    onMessage = studioVm::showMessage
                )
            }

            if (showMagicEraserSheet) {
                val uriStr = currentProject.photoUriString
                if (!uriStr.isNullOrBlank()) {
                    MagicEraserSheet(
                        photoUri = android.net.Uri.parse(uriStr),
                        onDismiss = { showMagicEraserSheet = false },
                        onApplied = { newUri ->
                            studioVm.setPhotoUri(newUri)
                            showMagicEraserSheet = false
                        }
                    )
                } else {
                    showMagicEraserSheet = false
                }
            }

            if (showBatchExportSheet) {
                BatchExportSheet(
                    project = currentProject,
                    onDismiss = { showBatchExportSheet = false },
                    onExportedBatch = { uris ->
                        studioVm.logBatchExports(uris)
                        showBatchExportSheet = false
                    }
                )
            }

            if (!userPrefs.onboardingSeen) {
                WelcomeOnboardingDialog(onGetStarted = studioVm::markOnboardingSeen)
            }
        }
    }
}
