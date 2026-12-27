package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.AiEnhancerRepository
import com.example.data.AspectRatioPreset
import com.example.data.AudioTrackItem
import com.example.data.BeautyRetouch
import com.example.data.CanvasStyle
import com.example.data.ChromaKeyConfig
import com.example.data.CollageLayout
import com.example.data.ColorAdjustments
import com.example.data.CopiedGradePreset
import com.example.data.CreativePacks
import com.example.data.DoodleStroke
import com.example.data.EditTemplate
import com.example.data.EqPreset
import com.example.data.ExportConfig
import com.example.data.ExportHistoryItem
import com.example.data.ExportHistoryStore
import com.example.data.HslAdjustment
import com.example.data.KeyframePoint
import com.example.data.MaskShape
import com.example.data.PipMaskShape
import com.example.data.PipOverlayItem
import com.example.data.ProjectKind
import com.example.data.ProjectRepository
import com.example.data.SpeedCurvePreset
import com.example.data.StickerKind
import com.example.data.StickerOverlay
import com.example.data.StudioDatabase
import com.example.data.StudioProject
import com.example.data.StudioTab
import com.example.data.SyncState
import com.example.data.TextOverlay
import com.example.data.ThemePreferencesRepository
import com.example.data.TransitionType
import com.example.data.TtsVoiceStyle
import com.example.data.UserPrefs
import com.example.data.VideoClip
import com.example.data.VideoFitMode
import com.example.data.VideoFxPreset
import com.example.data.VoiceEffectPreset
import com.example.media.AdvancedVideoEngine
import com.example.media.AudioMixPlayer
import com.example.media.AudioProcessorEngine
import com.example.media.CanvasRenderEngine
import com.example.media.ColorGradingEngine
import com.example.media.DeviceEncoderCaps
import com.example.media.GifAndTtsEngine
import com.example.media.MediaExportEngine
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class StreamingCaption(val text: String) : AiUiState
    data class Success(val summary: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progress: Float, val status: String) : ExportUiState
    data class Done(val uri: Uri, val mimeType: String, val label: String) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = ThemePreferencesRepository(application)
    private val projectRepo = ProjectRepository(StudioDatabase.getInstance(application).projectDao())
    private val historyStore = ExportHistoryStore(application)
    private val aiRepo = AiEnhancerRepository()

    val exportHistory: StateFlow<List<ExportHistoryItem>> = historyStore.items

    private val _copiedGrade = MutableStateFlow<CopiedGradePreset?>(null)
    val copiedGrade: StateFlow<CopiedGradePreset?> = _copiedGrade.asStateFlow()

    val userPrefs: StateFlow<UserPrefs> = prefsRepo.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

    val savedProjects: StateFlow<List<StudioProject>> = projectRepo.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val encoderCaps: DeviceEncoderCaps = MediaExportEngine.inspectHardwareCaps()

    private val _activeTab = MutableStateFlow(StudioTab.HOME)
    val activeTab: StateFlow<StudioTab> = _activeTab.asStateFlow()

    private val _currentProject = MutableStateFlow(defaultProject(ProjectKind.VIDEO))
    val currentProject: StateFlow<StudioProject> = _currentProject.asStateFlow()

    private val undoStack = ArrayDeque<StudioProject>()
    private val redoStack = ArrayDeque<StudioProject>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _extractingAudio = MutableStateFlow(false)
    val extractingAudio: StateFlow<Boolean> = _extractingAudio.asStateFlow()

    private val _isAudioPlaying = MutableStateFlow(false)
    val isAudioPlaying: StateFlow<Boolean> = _isAudioPlaying.asStateFlow()

    private val audioMixPlayer = AudioMixPlayer(application)

    private var playJob: Job? = null

    fun selectTab(tab: StudioTab) {
        _activeTab.value = tab
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun cycleThemeMode() {
        viewModelScope.launch {
            prefsRepo.setThemeMode(userPrefs.value.themeMode.next())
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setDefaultExport(resolution: String, fps: Int, bitrateMbps: Int) {
        viewModelScope.launch {
            prefsRepo.setDefaultExport(resolution, fps, bitrateMbps)
            _currentProject.value = _currentProject.value.copy(
                exportConfig = _currentProject.value.exportConfig.copy(
                    resolution = resolution,
                    fps = fps,
                    bitrateMbps = bitrateMbps
                )
            )
            persistCurrent()
        }
    }

    fun setCameraWatermark(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setCameraWatermark(enabled) }
    }

    fun setIncludeWatermark(enabled: Boolean) {
        mutate(recordHistory = false) {
            it.copy(exportConfig = it.exportConfig.copy(includeWatermark = enabled))
        }
        viewModelScope.launch { prefsRepo.setCameraWatermark(enabled) }
    }

    fun markOnboardingSeen() {
        viewModelScope.launch { prefsRepo.setOnboardingSeen(true) }
    }

    fun createNewProject(
        kind: ProjectKind,
        ratio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
        mediaUri: Uri? = null,
        title: String? = null
    ) {
        val proj = defaultProject(kind, ratio, mediaUri, title)
        undoStack.clear()
        redoStack.clear()
        syncUndoFlags()
        activeDraftDeleted = false
        activeDraftDirty = true
        _currentProject.value = proj
        _playheadMs.value = 0L
        _isPlaying.value = false
        _aiState.value = AiUiState.Idle
        _exportState.value = ExportUiState.Idle
        persistCurrent()
        _activeTab.value = when (kind) {
            ProjectKind.VIDEO -> StudioTab.VIDEO
            ProjectKind.PHOTO -> StudioTab.PHOTO
            ProjectKind.AUDIO -> StudioTab.MUSIC
        }
        if (kind == ProjectKind.VIDEO && mediaUri != null) {
            val firstClipId = proj.clips.firstOrNull()?.id
            if (firstClipId != null) {
                resolveAndApplyVideoDuration(proj.id, firstClipId, mediaUri)
            }
        }
    }

    private fun resolveAndApplyVideoDuration(projectId: String, clipId: String, uri: Uri) {
        viewModelScope.launch {
            val durMs = withContext(Dispatchers.IO) {
                val mmr = android.media.MediaMetadataRetriever()
                try {
                    mmr.setDataSource(getApplication(), uri)
                    mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()
                        ?.coerceIn(500L, 600_000L)
                } catch (_: Exception) {
                    null
                } finally {
                    runCatching { mmr.release() }
                }
            } ?: return@launch
            if (_currentProject.value.id != projectId) return@launch
            mutate(recordHistory = false) { p ->
                p.copy(clips = p.clips.map { if (it.id == clipId) it.copy(startMs = 0L, endMs = durMs) else it })
            }
        }
    }

    private var activeDraftDeleted = false
    private var activeDraftDirty = false

    fun openProject(project: StudioProject) {
        activeDraftDeleted = false
        activeDraftDirty = true
        undoStack.clear()
        redoStack.clear()
        syncUndoFlags()
        _currentProject.value = project
        _playheadMs.value = 0L
        _isPlaying.value = false
        _aiState.value = AiUiState.Idle
        _activeTab.value = when (project.kind) {
            ProjectKind.VIDEO -> StudioTab.VIDEO
            ProjectKind.PHOTO -> StudioTab.PHOTO
            ProjectKind.AUDIO -> StudioTab.MUSIC
        }
    }

    fun deleteLocalProject(id: String) {
        if (_currentProject.value.id == id) {
            activeDraftDeleted = true
            activeDraftDirty = false
            undoStack.clear()
            redoStack.clear()
            syncUndoFlags()
            val fallback = savedProjects.value.firstOrNull { it.id != id }
            _currentProject.value = fallback ?: defaultProject(ProjectKind.VIDEO, title = "Untitled Edit")
            _playheadMs.value = 0L
            _isPlaying.value = false
        }
        viewModelScope.launch {
            projectRepo.deleteProject(id)
            showMessage("Draft deleted permanently")
        }
    }

    fun flushCurrentDraftNow() {
        if (activeDraftDeleted) return
        val snap = _currentProject.value
        val hasContent = snap.clips.isNotEmpty() ||
            snap.photoUriString != null ||
            snap.audioTracks.isNotEmpty() ||
            snap.textOverlays.isNotEmpty() ||
            snap.stickers.isNotEmpty() ||
            activeDraftDirty
        if (!hasContent) return
        viewModelScope.launch {
            projectRepo.saveProject(snap.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun markProjectSyncState(id: String, syncState: SyncState) {
        viewModelScope.launch {
            projectRepo.updateSyncState(id, syncState)
            if (_currentProject.value.id == id) {
                _currentProject.value = _currentProject.value.copy(syncState = syncState)
            }
        }
    }

    fun upsertRestoredProject(project: StudioProject) {
        viewModelScope.launch {
            projectRepo.saveProject(project)
            showMessage("Restored \"${project.title}\" from cloud")
        }
    }

    private fun mutate(recordHistory: Boolean = true, transform: (StudioProject) -> StudioProject) {
        val old = _currentProject.value
        val updated = transform(old).copy(
            updatedAtMs = System.currentTimeMillis(),
            syncState = if (old.syncState == SyncState.SYNCED) SyncState.PENDING_SYNC else old.syncState
        )
        activeDraftDeleted = false
        activeDraftDirty = true
        if (recordHistory) {
            undoStack.addLast(old)
            if (undoStack.size > 30) undoStack.removeFirst()
            redoStack.clear()
            syncUndoFlags()
        }
        _currentProject.value = updated
        persistCurrent()
    }

    private fun persistCurrent() {
        if (activeDraftDeleted) return
        activeDraftDirty = true
        val snap = _currentProject.value
        viewModelScope.launch { projectRepo.saveProject(snap) }
    }

    private fun syncUndoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_currentProject.value)
        _currentProject.value = prev
        syncUndoFlags()
        persistCurrent()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_currentProject.value)
        _currentProject.value = next
        syncUndoFlags()
        persistCurrent()
    }

    fun renameProject(title: String) = mutate { it.copy(title = title.take(80)) }

    fun setAspectRatio(ratio: AspectRatioPreset) = mutate { it.copy(aspectRatio = ratio) }

    fun setCanvasStyle(style: CanvasStyle) = mutate { it.copy(canvasStyle = style) }

    fun setCanvasColor(hex: String) = mutate { it.copy(canvasColorHex = hex, canvasStyle = CanvasStyle.SOLID) }

    fun setCanvasBlur(amount: Float) = mutate(recordHistory = false) {
        it.copy(canvasBlurAmount = amount.coerceIn(0f, 1f), canvasStyle = CanvasStyle.BLUR)
    }

    fun setCanvasGradient(index: Int) = mutate {
        it.copy(canvasGradientIndex = index.coerceIn(0, 5), canvasStyle = CanvasStyle.GRADIENT)
    }

    fun setTopFadeMask(amount: Float) = mutate(recordHistory = false) {
        it.copy(topFadeMask = amount.coerceIn(0f, 1f))
    }

    fun setBottomFadeMask(amount: Float) = mutate(recordHistory = false) {
        it.copy(bottomFadeMask = amount.coerceIn(0f, 1f))
    }

    fun setFadeMaskColor(hex: String) = mutate {
        it.copy(fadeMaskColorHex = hex)
    }

    fun setCanvasPadding(dp: Float) = mutate(recordHistory = false) { it.copy(canvasPaddingDp = dp.coerceIn(0f, 36f)) }

    fun setCanvasCorner(dp: Float) = mutate(recordHistory = false) { it.copy(canvasCornerDp = dp.coerceIn(0f, 36f)) }

    fun removeCanvas() = mutate {
        it.copy(
            canvasStyle = CanvasStyle.NONE,
            canvasColorHex = "#000000",
            canvasBlurAmount = 0f,
            canvasPaddingDp = 0f,
            canvasCornerDp = 0f,
            topFadeMask = 0f,
            bottomFadeMask = 0f,
            bgReplaceUriString = null,
            bgRemoved = false,
            videoFitMode = VideoFitMode.FILL,
            videoZoom = 1f,
            videoPanX = 0f,
            videoPanY = 0f,
            rotationDeg = 0f
        )
    }

    fun setVideoFitMode(mode: VideoFitMode) = mutate {
        it.copy(
            videoFitMode = mode,
            canvasPaddingDp = 0f,
            canvasCornerDp = if (mode == VideoFitMode.FILL || mode == VideoFitMode.STRETCH) 0f else it.canvasCornerDp
        )
    }

    fun setVideoZoom(zoom: Float) = mutate(recordHistory = false) {
        it.copy(videoZoom = zoom.coerceIn(0.35f, 4.0f))
    }

    fun setVideoPan(panX: Float, panY: Float) = mutate(recordHistory = false) {
        it.copy(videoPanX = panX.coerceIn(-1.5f, 1.5f), videoPanY = panY.coerceIn(-1.5f, 1.5f))
    }

    fun setVideoRotation(deg: Float) = mutate(recordHistory = false) {
        val norm = ((deg + 180f) % 360f + 360f) % 360f - 180f
        it.copy(rotationDeg = norm)
    }

    fun setVideoTransform(zoom: Float, panX: Float, panY: Float, rotationDeg: Float) = mutate(recordHistory = false) {
        val norm = ((rotationDeg + 180f) % 360f + 360f) % 360f - 180f
        it.copy(
            videoZoom = zoom.coerceIn(0.35f, 4.0f),
            videoPanX = panX.coerceIn(-1.5f, 1.5f),
            videoPanY = panY.coerceIn(-1.5f, 1.5f),
            rotationDeg = norm
        )
    }

    fun resetVideoTransform() = mutate {
        it.copy(
            videoFitMode = VideoFitMode.FIT,
            videoZoom = 1f,
            videoPanX = 0f,
            videoPanY = 0f,
            rotationDeg = 0f
        )
    }

    fun setFilter(filterId: String, strength: Float = _currentProject.value.filterStrength) =
        mutate { it.copy(filterId = filterId, filterStrength = strength.coerceIn(0f, 1f)) }

    fun updateAdjustments(adjustments: ColorAdjustments) =
        mutate(recordHistory = false) { it.copy(adjustments = adjustments) }

    fun resetAdjustments() = mutate { it.copy(filterId = "normal", filterStrength = 1f, adjustments = ColorAdjustments()) }

    fun updateChromaKey(config: ChromaKeyConfig) = mutate { it.copy(chromaKey = config) }

    fun setStabilizeLevel(level: Int) = mutate { it.copy(stabilizeLevel = level.coerceIn(0, 3)) }

    fun rotate90() = mutate { it.copy(rotationDeg = (it.rotationDeg + 90f) % 360f) }

    fun toggleFlipH() = mutate { it.copy(flipH = !it.flipH) }

    fun toggleFlipV() = mutate { it.copy(flipV = !it.flipV) }

    fun setMaskShape(shape: MaskShape) = mutate { it.copy(maskShape = shape) }

    fun toggleBgRemoved() = mutate { it.copy(bgRemoved = !it.bgRemoved) }

    fun addSticker(emoji: String) {
        addStickerItem(StickerOverlay(emoji = emoji))
    }

    fun addStickerItem(sticker: StickerOverlay) {
        mutate { p ->
            p.copy(stickers = p.stickers + sticker)
        }
    }

    // --- PIP (Picture-in-Picture) + Mask ---
    fun addPipOverlay(uri: Uri, isVideo: Boolean) {
        mutate { p ->
            p.copy(
                pips = p.pips + PipOverlayItem(
                    label = if (isVideo) "Video PiP" else "Photo PiP",
                    uriString = uri.toString(),
                    isVideo = isVideo,
                    maskShape = PipMaskShape.CIRCLE
                )
            )
        }
        showMessage(if (isVideo) "Video PiP added! Tap mask to shape it." else "Photo PiP added! Drag or mask it.")
    }

    fun updatePipOverlay(id: String, transform: (PipOverlayItem) -> PipOverlayItem) {
        mutate(recordHistory = false) { p ->
            p.copy(pips = p.pips.map { if (it.id == id) transform(it) else it })
        }
    }

    fun removePipOverlay(id: String) = mutate { p ->
        p.copy(pips = p.pips.filterNot { it.id == id })
    }

    // --- Doodle & Mosaic Blur Brush ---
    fun addDoodleStroke(stroke: DoodleStroke) = mutate { p ->
        p.copy(doodles = p.doodles + stroke)
    }

    fun undoLastDoodle() = mutate { p ->
        p.copy(doodles = p.doodles.dropLast(1))
    }

    fun clearDoodles() = mutate { p ->
        p.copy(doodles = emptyList())
    }

    // --- Speed Curve, Video FX, Beat Sync ---
    fun setSpeedCurve(curve: SpeedCurvePreset) = mutate { it.copy(speedCurve = curve) }

    fun setVideoFx(fx: VideoFxPreset) = mutate {
        if (fx == VideoFxPreset.NONE) {
            it.copy(videoFx = fx, videoFxStartMs = 0L, videoFxEndMs = 0L)
        } else {
            it.copy(videoFx = fx)
        }
    }

    fun setVideoFxTiming(startMs: Long, endMs: Long) = mutate(recordHistory = false) {
        val total = it.totalDurationMs.coerceAtLeast(1000L)
        val s = startMs.coerceIn(0L, (total - 300L).coerceAtLeast(0L))
        val e = endMs.coerceIn(s + 300L, total)
        it.copy(videoFxStartMs = s, videoFxEndMs = e)
    }

    fun setVideoFxIntensity(value: Float) = mutate(recordHistory = false) {
        it.copy(videoFxIntensity = value.coerceIn(0.15f, 1f))
    }

    fun setFilterStrength(strength: Float) = mutate(recordHistory = false) {
        it.copy(filterStrength = strength.coerceIn(0f, 1f))
    }

    fun updateClipAnimation(
        clipId: String,
        inAnim: com.example.data.ClipAnimationPreset? = null,
        outAnim: com.example.data.ClipAnimationPreset? = null,
        comboAnim: com.example.data.ClipAnimationPreset? = null,
        loopAnim: com.example.data.ClipAnimationPreset? = null,
        durationMs: Long? = null
    ) = mutate { proj ->
        proj.copy(
            clips = proj.clips.map { c ->
                if (c.id == clipId) {
                    c.copy(
                        inAnimation = inAnim ?: c.inAnimation,
                        outAnimation = outAnim ?: c.outAnimation,
                        comboAnimation = comboAnim ?: c.comboAnimation,
                        loopAnimation = loopAnim ?: c.loopAnimation,
                        animDurationMs = durationMs?.coerceIn(200L, 3000L) ?: c.animDurationMs
                    )
                } else c
            }
        )
    }

    fun autoDetectBeats() {
        val proj = _currentProject.value
        val peaks = proj.audioTracks.firstOrNull { it.waveformPeaks.isNotEmpty() }?.waveformPeaks.orEmpty()
        val beats = GifAndTtsEngine.detectBeatsFromPeaks(peaks, proj.totalDurationMs.coerceAtLeast(4000L))
        mutate { it.copy(beatMarkersMs = beats) }
        showMessage("${beats.size} beat markers synced on timeline!")
    }

    fun clearBeats() = mutate { it.copy(beatMarkersMs = emptyList()) }

    // --- HSL Mixer, Beauty Retouch, BG Replace, Freehand Crop ---
    fun updateHsl(hsl: HslAdjustment) = mutate(recordHistory = false) { it.copy(hsl = hsl) }

    fun updateRetouch(retouch: BeautyRetouch) = mutate(recordHistory = false) { it.copy(retouch = retouch) }

    fun setBgReplaceUri(uri: Uri?) = mutate {
        if (uri != null) {
            it.copy(
                bgReplaceUriString = uri.toString(),
                bgRemoved = true,
                canvasPaddingDp = if (it.canvasPaddingDp < 8f) 14f else it.canvasPaddingDp,
                canvasCornerDp = if (it.canvasCornerDp < 4f) 12f else it.canvasCornerDp
            )
        } else {
            it.copy(
                bgReplaceUriString = null,
                bgRemoved = false
            )
        }
    }

    fun setCropBounds(left: Float, top: Float, right: Float, bottom: Float) = mutate(recordHistory = false) {
        it.copy(
            cropLeft = left.coerceIn(0f, 0.4f),
            cropTop = top.coerceIn(0f, 0.4f),
            cropRight = right.coerceIn(0.6f, 1f),
            cropBottom = bottom.coerceIn(0.6f, 1f)
        )
    }

    // --- One-Tap Reel / Edit Templates ---
    fun applyEditTemplate(template: EditTemplate) {
        val preset = CreativePacks.textStylePresets.firstOrNull { it.id == template.textPresetId }
            ?: CreativePacks.textStylePresets.first()
        val badge = CreativePacks.socialBadges.firstOrNull { it.id == template.badgeId }
        val stickers = if (badge != null) {
            listOf(
                StickerOverlay(
                    emoji = badge.label,
                    kind = StickerKind.SOCIAL_BADGE,
                    badgeBgHex = badge.bgHex,
                    badgeTextHex = badge.textHex,
                    badgePlatform = badge.platform,
                    animation = badge.defaultAnimation,
                    posX = 0.5f,
                    posY = 0.22f
                )
            )
        } else emptyList()
        val headline = TextOverlay(
            text = template.headline,
            colorHex = preset.colorHex,
            bgColorHex = preset.bgColorHex,
            pillEnabled = preset.pillEnabled,
            fontStyle = preset.fontStyle,
            outlineEnabled = preset.outlineEnabled,
            shadowEnabled = preset.shadowEnabled,
            animation = preset.animation,
            posX = 0.5f,
            posY = 0.78f
        )
        val project = defaultProject(
            kind = if (template.id == "yt_thumbnail") ProjectKind.PHOTO else ProjectKind.VIDEO,
            ratio = template.aspectRatio,
            title = template.title
        ).copy(
            filterId = template.filterId,
            videoFx = template.fx,
            speedCurve = template.speedCurve,
            beatMarkersMs = template.beatMarkersMs,
            textOverlays = listOf(headline),
            stickers = stickers
        )
        _currentProject.value = project
        undoStack.clear()
        redoStack.clear()
        syncUndoFlags()
        persistCurrent()
        _activeTab.value = if (project.kind == ProjectKind.PHOTO) StudioTab.PHOTO else StudioTab.VIDEO
        showMessage("${template.title} template applied!")
    }

    // --- Real Android Text-to-Speech (TTS) Voiceover ---
    fun generateTtsVoiceover(
        script: String,
        preset: VoiceEffectPreset,
        style: TtsVoiceStyle? = null
    ) {
        viewModelScope.launch {
            _extractingAudio.value = true
            val res = GifAndTtsEngine.synthesizeSpeechToFile(getApplication(), script, preset, style)
            _extractingAudio.value = false
            res.fold(
                onSuccess = { file ->
                    val uri = Uri.fromFile(file)
                    val dur = AudioProcessorEngine.readAudioDurationMs(getApplication(), uri, 4000L)
                    val styleLabel = if (style != null) "${style.label} • ${preset.label}" else preset.label
                    addAudioTrack(
                        AudioTrackItem(
                            label = "TTS ($styleLabel)",
                            sourceKind = "VOICEOVER",
                            uriString = uri.toString(),
                            trimEndMs = dur,
                            voiceEffect = preset,
                            eqPreset = EqPreset.VOCAL_CLEAR,
                            waveformPeaks = ColorGradingEngine.generateWaveformSeed(script, 48)
                        )
                    )
                    showMessage("TTS voiceover ($styleLabel) added to mixer!")
                },
                onFailure = { err ->
                    showMessage(err.localizedMessage ?: "TTS unavailable on this device.")
                }
            )
        }
    }

    fun updateSticker(id: String, transform: (StickerOverlay) -> StickerOverlay) {
        mutate(recordHistory = false) { p ->
            p.copy(stickers = p.stickers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun removeSticker(id: String) = mutate { p ->
        p.copy(stickers = p.stickers.filterNot { it.id == id })
    }

    fun addKeyframeAtPlayhead(scale: Float = 1.2f, opacity: Float = 1f) {
        val t = _playheadMs.value
        mutate { p ->
            val filtered = p.keyframes.filterNot { kotlin.math.abs(it.timeMs - t) < 150L }
            p.copy(keyframes = (filtered + KeyframePoint(timeMs = t, scale = scale, opacity = opacity)).sortedBy { it.timeMs })
        }
        showMessage("Keyframe added at ${t / 1000f}s")
    }

    fun removeKeyframe(id: String) = mutate { p ->
        p.copy(keyframes = p.keyframes.filterNot { it.id == id })
    }

    fun addFreezeFrameFromClip(clipId: String) {
        val clip = _currentProject.value.clips.firstOrNull { it.id == clipId }
        val uriStr = clip?.uriString
        if (uriStr.isNullOrBlank()) {
            showMessage("Import a video clip first to extract a freeze frame.")
            return
        }
        viewModelScope.launch {
            val res = MediaExportEngine.extractFreezeFrame(getApplication(), Uri.parse(uriStr), _playheadMs.value)
            res.fold(
                onSuccess = { frameUri ->
                    mutate { p ->
                        p.copy(
                            clips = p.clips + VideoClip(
                                label = "Freeze",
                                uriString = frameUri.toString(),
                                startMs = 0L,
                                endMs = 2500L,
                                frozen = true,
                                layerTrack = 1
                            )
                        )
                    }
                    showMessage("Freeze frame added as overlay layer")
                },
                onFailure = { showMessage(it.localizedMessage ?: "Freeze frame failed.") }
            )
        }
    }

    fun setPhotoUri(uri: Uri) = mutate { it.copy(photoUriString = uri.toString(), kind = ProjectKind.PHOTO) }

    fun addVideoClip(uri: Uri, label: String = "Clip", layerTrack: Int = 0) {
        val newClipId = UUID.randomUUID().toString().take(8)
        val projectId = _currentProject.value.id
        mutate { p ->
            val newClip = VideoClip(
                id = newClipId,
                label = if (layerTrack == 1) "Overlay" else "$label ${p.clips.count { it.layerTrack == 0 } + 1}",
                uriString = uri.toString(),
                startMs = 0L,
                endMs = 6000L,
                layerTrack = layerTrack
            )
            p.copy(clips = p.clips + newClip)
        }
        resolveAndApplyVideoDuration(projectId, newClipId, uri)
        showMessage(if (layerTrack == 1) "Overlay layer added" else "Clip added to timeline")
    }

    fun splitClipAtPlayhead(clipId: String) {
        val playhead = _playheadMs.value
        mutate { p ->
            val idx = p.clips.indexOfFirst { it.id == clipId }
            if (idx == -1) return@mutate p
            val c = p.clips[idx]
            val mainClips = p.clips.filter { it.layerTrack == 0 }
            var clipTimelineStart = 0L
            for (mc in mainClips) {
                if (mc.id == c.id) break
                clipTimelineStart += mc.durationMs
            }
            val localOffset = (playhead - clipTimelineStart).coerceIn(0L, c.durationMs)
            val candidate = c.startMs + localOffset
            val mid = candidate
                .takeIf { it in (c.startMs + 400L)..(c.endMs - 400L) }
                ?: (c.startMs + c.endMs) / 2L
            if (mid <= c.startMs + 300L || mid >= c.endMs - 300L) return@mutate p
            val first = c.copy(endMs = mid)
            val second = c.copy(
                id = "c_${UUID.randomUUID().toString().take(8)}",
                label = "${c.label} B",
                startMs = mid
            )
            val newList = p.clips.toMutableList().apply {
                set(idx, first)
                add(idx + 1, second)
            }
            p.copy(clips = newList)
        }
        showMessage("Split at playhead")
    }

    fun trimClip(clipId: String, newStartMs: Long, newEndMs: Long) = mutate { p ->
        p.copy(clips = p.clips.map {
            if (it.id == clipId) it.copy(
                startMs = newStartMs.coerceAtLeast(0L),
                endMs = newEndMs.coerceAtLeast(newStartMs + 500L)
            ) else it
        })
    }

    fun updateClip(clipId: String, transform: (VideoClip) -> VideoClip) = mutate { p ->
        p.copy(clips = p.clips.map { if (it.id == clipId) transform(it) else it })
    }

    fun setClipTransition(clipId: String, type: TransitionType, durationMs: Long = 500L) =
        updateClip(clipId) { it.copy(transitionAfter = type, transitionDurationMs = durationMs.coerceIn(200L, 4000L)) }

    fun applyTransitionToAll(type: TransitionType, durationMs: Long = 500L) {
        val clamped = durationMs.coerceIn(200L, 4000L)
        mutate { p ->
            p.copy(clips = p.clips.map { it.copy(transitionAfter = type, transitionDurationMs = clamped) })
        }
        showMessage("Transition applied to all clips")
    }

    fun applySpeedToAll(speed: Float) {
        val clamped = speed.coerceIn(0.2f, 100f)
        mutate { p ->
            p.copy(clips = p.clips.map { if (it.layerTrack == 0) it.copy(speed = clamped) else it })
        }
        showMessage("Speed ${"%.1f".format(clamped)}× applied to all clips")
    }

    fun setClipVolume(clipId: String, volume: Float) = mutate(recordHistory = false) { p ->
        val clamped = volume.coerceIn(0f, 2f)
        p.copy(clips = p.clips.map { if (it.id == clipId) it.copy(volume = clamped, muted = clamped <= 0.005f) else it })
    }

    fun toggleClipMute(clipId: String) = mutate { p ->
        p.copy(clips = p.clips.map { if (it.id == clipId) it.copy(muted = !it.muted) else it })
    }

    fun toggleMuteAllClips() {
        val mainClips = _currentProject.value.clips.filter { it.layerTrack == 0 }
        val shouldMute = mainClips.any { !it.muted }
        mutate { p ->
            p.copy(clips = p.clips.map { if (it.layerTrack == 0) it.copy(muted = shouldMute) else it })
        }
        showMessage(if (shouldMute) "Clip audio muted" else "Clip audio unmuted")
    }

    fun setClipOpacity(clipId: String, opacity: Float) = mutate(recordHistory = false) { p ->
        val clamped = opacity.coerceIn(0f, 1f)
        p.copy(clips = p.clips.map { if (it.id == clipId) it.copy(opacity = clamped) else it })
    }

    fun replaceClipUri(clipId: String, uri: Uri) {
        val projectId = _currentProject.value.id
        mutate { p ->
            p.copy(clips = p.clips.map { if (it.id == clipId) it.copy(uriString = uri.toString()) else it })
        }
        resolveAndApplyVideoDuration(projectId, clipId, uri)
        showMessage("Clip replaced")
    }

    fun swapMainClip(clipId: String, direction: Int) {
        mutate { p ->
            val main = p.clips.filter { it.layerTrack == 0 }.toMutableList()
            val others = p.clips.filter { it.layerTrack != 0 }
            val idx = main.indexOfFirst { it.id == clipId }
            val targetIdx = idx + direction
            if (idx == -1 || targetIdx !in main.indices) return@mutate p
            val tmp = main[idx]
            main[idx] = main[targetIdx]
            main[targetIdx] = tmp
            p.copy(clips = main + others)
        }
        showMessage(if (direction < 0) "Clip moved left" else "Clip moved right")
    }

    fun switchClipToPip(clipId: String) {
        val proj = _currentProject.value
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        val mainCount = proj.clips.count { it.layerTrack == 0 }
        mutate { p ->
            val remainingClips = if (mainCount > 1 || clip.layerTrack != 0) {
                p.clips.filterNot { it.id == clipId }
            } else {
                p.clips
            }
            val newPip = PipOverlayItem(
                label = clip.label,
                uriString = clip.uriString,
                isVideo = true,
                maskShape = PipMaskShape.NONE,
                opacity = clip.opacity
            )
            p.copy(clips = remainingClips, pips = p.pips + newPip)
        }
        showMessage(if (mainCount > 1 || clip.layerTrack != 0) "Switched to PiP layer" else "Copied to PiP layer")
    }

    fun switchPipToMainClip(pipId: String) {
        val pip = _currentProject.value.pips.firstOrNull { it.id == pipId } ?: return
        mutate { p ->
            val newClip = VideoClip(
                label = pip.label.ifBlank { "Main Clip" },
                uriString = pip.uriString,
                startMs = 0L,
                endMs = 5000L,
                opacity = pip.opacity,
                layerTrack = 0
            )
            p.copy(
                clips = p.clips + newClip,
                pips = p.pips.filterNot { it.id == pipId }
            )
        }
        showMessage("Switched to main track")
    }

    fun duplicateClip(clipId: String) = mutate { p ->
        val c = p.clips.firstOrNull { it.id == clipId } ?: return@mutate p
        val idx = p.clips.indexOfFirst { it.id == clipId }
        val copy = c.copy(id = "${c.id}_${System.currentTimeMillis() % 10000}", label = "${c.label} Copy")
        val next = p.clips.toMutableList()
        if (idx >= 0) next.add(idx + 1, copy) else next.add(copy)
        p.copy(clips = next)
    }

    fun deleteClip(clipId: String) = mutate { p ->
        p.copy(clips = p.clips.filterNot { it.id == clipId })
    }

    fun addTextOverlay(text: String, colorHex: String = "#FFFFFF", animation: String = "Pop") {
        if (text.isBlank()) return
        addTextOverlayItem(
            TextOverlay(
                text = text.trim(),
                colorHex = colorHex,
                animation = animation
            )
        )
    }

    fun addTextOverlayItem(overlay: TextOverlay) {
        if (overlay.text.isBlank()) return
        mutate { p ->
            p.copy(
                textOverlays = p.textOverlays + overlay.copy(
                    text = overlay.text.trim(),
                    endMs = maxOf(4000L, p.totalDurationMs.coerceAtMost(8000L))
                )
            )
        }
    }

    fun removeTextOverlay(id: String) = mutate { p ->
        p.copy(textOverlays = p.textOverlays.filterNot { it.id == id })
    }

    fun updateTextOverlay(id: String, transform: (TextOverlay) -> TextOverlay) = mutate(recordHistory = false) { p ->
        p.copy(textOverlays = p.textOverlays.map { if (it.id == id) transform(it) else it })
    }

    fun addAudioTrack(track: AudioTrackItem) {
        mutate { p -> p.copy(audioTracks = p.audioTracks + track) }
    }

    fun updateAudioTrack(trackId: String, transform: (AudioTrackItem) -> AudioTrackItem) {
        mutate(recordHistory = false) { p ->
            val updated = p.audioTracks.map { if (it.id == trackId) transform(it) else it }
            updated.firstOrNull { it.id == trackId }?.let { audioMixPlayer.updateTrack(it) }
            p.copy(audioTracks = updated)
        }
    }

    fun splitAudioTrack(trackId: String) = mutate { p ->
        val idx = p.audioTracks.indexOfFirst { it.id == trackId }
        if (idx == -1) return@mutate p
        val t = p.audioTracks[idx]
        val mid = (t.trimStartMs + t.trimEndMs) / 2L
        if (mid <= t.trimStartMs + 300L) return@mutate p
        val peaks = t.waveformPeaks
        val splitPeakIdx = peaks.size / 2
        val a = t.copy(trimEndMs = mid, waveformPeaks = peaks.take(splitPeakIdx).ifEmpty { peaks })
        val b = t.copy(
            id = "a_${UUID.randomUUID().toString().take(8)}",
            label = "${t.label} B",
            startOffsetMs = t.startOffsetMs + (mid - t.trimStartMs),
            trimStartMs = mid,
            waveformPeaks = peaks.drop(splitPeakIdx).ifEmpty { peaks }
        )
        p.copy(audioTracks = p.audioTracks.toMutableList().apply { set(idx, a); add(idx + 1, b) })
    }

    fun deleteAudioTrack(trackId: String) = mutate { p ->
        p.copy(audioTracks = p.audioTracks.filterNot { it.id == trackId })
    }

    fun extractAudioFromVideoUri(videoUri: Uri, label: String = "Extracted Audio") {
        viewModelScope.launch {
            _extractingAudio.value = true
            val res = AudioProcessorEngine.extractAudioFromVideo(getApplication(), videoUri, label)
            _extractingAudio.value = false
            res.fold(
                onSuccess = { extracted ->
                    addAudioTrack(
                        AudioTrackItem(
                            label = label,
                            sourceKind = "EXTRACTED",
                            uriString = Uri.fromFile(extracted.outputFile).toString(),
                            trimStartMs = 0L,
                            trimEndMs = extracted.durationMs,
                            waveformPeaks = extracted.waveformPeaks
                        )
                    )
                    showMessage("Audio extracted (${extracted.durationMs / 1000}s)")
                },
                onFailure = { err ->
                    showMessage(err.message ?: "Could not extract audio from this video.")
                }
            )
        }
    }

    fun importAudioUri(uri: Uri, label: String = "Imported Track") {
        viewModelScope.launch {
            val realDurMs = AudioProcessorEngine.readAudioDurationMs(getApplication(), uri)
            val peaks = AudioProcessorEngine.extractWaveformPeaks(getApplication(), uri)
            addAudioTrack(
                AudioTrackItem(
                    label = label,
                    sourceKind = "MUSIC",
                    uriString = uri.toString(),
                    trimStartMs = 0L,
                    trimEndMs = realDurMs,
                    waveformPeaks = peaks
                )
            )
            showMessage("Music track added (${realDurMs / 1000}s)")
        }
    }

    fun toggleAudioMixPlayback() {
        if (_isAudioPlaying.value) {
            audioMixPlayer.stop()
            _isAudioPlaying.value = false
        } else {
            val hasPlayable = _currentProject.value.audioTracks.any { !it.muted && !it.uriString.isNullOrBlank() }
            if (!hasPlayable) {
                showMessage("Import or extract an audio file first to preview mix.")
                return
            }
            _isAudioPlaying.value = true
            audioMixPlayer.start(
                tracks = _currentProject.value.audioTracks,
                projectDucking = _currentProject.value.audioDucking
            ) {
                _isAudioPlaying.value = false
            }
        }
    }

    fun toggleProjectAudioDucking() {
        val next = !_currentProject.value.audioDucking
        mutate { it.copy(audioDucking = next) }
        audioMixPlayer.setGlobalDucking(next)
        showMessage(if (next) "Audio ducking ON — music lowers under voiceover" else "Audio ducking OFF")
    }

    fun logBatchExports(uris: List<Uri>) {
        uris.forEachIndexed { idx, uri ->
            historyStore.add(
                ExportHistoryItem(
                    title = "Batch Photo ${idx + 1}",
                    uriString = uri.toString(),
                    mimeType = "image/jpeg",
                    formatLabel = "Batch JPEG"
                )
            )
        }
        showMessage("Saved ${uris.size} photos to Pictures/Vreniq!")
    }

    fun exportReversedClipMp4(clipId: String) {
        val clip = _currentProject.value.clips.firstOrNull { it.id == clipId }
        val uriStr = clip?.uriString
        if (uriStr.isNullOrBlank()) {
            showMessage("Import a video clip first to export reversed MP4.")
            return
        }
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0.05f, "Reversing clip frames…")
            val res = AdvancedVideoEngine.exportReversedVideo(
                context = getApplication(),
                sourceUri = Uri.parse(uriStr),
                ratio = _currentProject.value.aspectRatio,
                onProgress = { p -> _exportState.value = ExportUiState.Exporting(p, "Reversing & encoding MP4…") }
            )
            res.fold(
                onSuccess = { uri ->
                    historyStore.add(
                        ExportHistoryItem(
                            title = "${_currentProject.value.title} (Reversed)",
                            uriString = uri.toString(),
                            mimeType = "video/mp4",
                            formatLabel = "Reversed MP4"
                        )
                    )
                    _exportState.value = ExportUiState.Done(uri, "video/mp4", "Reversed MP4 saved to Movies/Vreniq")
                    showMessage("Reversed MP4 saved to Movies/Vreniq!")
                },
                onFailure = { err ->
                    _exportState.value = ExportUiState.Error(err.localizedMessage ?: "Reverse export failed")
                    showMessage(err.localizedMessage ?: "Reverse export failed")
                }
            )
        }
    }

    fun exportSmoothSlowMoClipMp4(clipId: String) {
        val clip = _currentProject.value.clips.firstOrNull { it.id == clipId }
        val uriStr = clip?.uriString
        if (uriStr.isNullOrBlank()) {
            showMessage("Import a video clip first to export slow-mo MP4.")
            return
        }
        val targetSpeed = clip.speed.coerceIn(0.2f, 0.85f).let { if (clip.speed >= 0.9f) 0.5f else it }
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0.05f, "Interpolating smooth slow-mo frames…")
            val res = AdvancedVideoEngine.exportSmoothSlowMoVideo(
                context = getApplication(),
                sourceUri = Uri.parse(uriStr),
                speed = targetSpeed,
                ratio = _currentProject.value.aspectRatio,
                onProgress = { p -> _exportState.value = ExportUiState.Exporting(p, "Encoding smooth slow-mo MP4…") }
            )
            res.fold(
                onSuccess = { uri ->
                    historyStore.add(
                        ExportHistoryItem(
                            title = "${_currentProject.value.title} (Slow-Mo ${"%.2f".format(targetSpeed)}×)",
                            uriString = uri.toString(),
                            mimeType = "video/mp4",
                            formatLabel = "Smooth Slow-Mo"
                        )
                    )
                    _exportState.value = ExportUiState.Done(uri, "video/mp4", "Smooth Slow-Mo MP4 saved to Movies/Vreniq")
                    showMessage("Smooth Slow-Mo MP4 saved to Movies/Vreniq!")
                },
                onFailure = { err ->
                    _exportState.value = ExportUiState.Error(err.localizedMessage ?: "Slow-mo export failed")
                    showMessage(err.localizedMessage ?: "Slow-mo export failed")
                }
            )
        }
    }

    fun exportMixedAudio() {
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0.4f, "Mixing & saving M4A audio...")
            val res = AudioProcessorEngine.exportMixedAudioToMediaStore(
                getApplication(),
                _currentProject.value.audioTracks
            )
            res.fold(
                onSuccess = { uri ->
                    _exportState.value = ExportUiState.Done(uri, "audio/mp4", "Mixed M4A saved to Music/Vreniq")
                    showMessage("Mixed M4A saved to Music/Vreniq!")
                    MediaExportEngine.launchShareSheet(getApplication(), uri, "audio/mp4")
                },
                onFailure = { err ->
                    _exportState.value = ExportUiState.Error(err.localizedMessage ?: "Audio export failed.")
                    showMessage(err.localizedMessage ?: "Audio export failed.")
                }
            )
        }
    }

    fun exportCollage(
        uris: List<Uri>,
        layout: CollageLayout,
        gapPx: Float,
        cornerPx: Float,
        bgColorHex: String,
        ratio: Float,
        includeWatermark: Boolean,
        onDone: (Result<Uri>) -> Unit
    ) {
        viewModelScope.launch {
            val bmp = CanvasRenderEngine.renderCollage(
                context = getApplication(),
                uris = uris,
                layout = layout,
                gapPx = gapPx,
                cornerPx = cornerPx,
                bgColorHex = bgColorHex,
                ratio = ratio,
                includeWatermark = includeWatermark,
                fallbackResIds = listOf(R.drawable.img_sample_portrait, R.drawable.img_sample_cinema, R.drawable.img_hero_studio)
            )
            val res = MediaExportEngine.saveBitmapToMediaStore(getApplication(), bmp, "JPEG", 94)
            res.onSuccess { uri ->
                historyStore.add(
                    ExportHistoryItem(
                        title = "Collage (${layout.label})",
                        uriString = uri.toString(),
                        mimeType = "image/jpeg",
                        formatLabel = "JPEG Collage"
                    )
                )
                showMessage("Collage saved to Pictures/Vreniq!")
            }
            onDone(res)
        }
    }

    fun recordExport(title: String, uri: Uri, mimeType: String, formatLabel: String) {
        historyStore.add(
            ExportHistoryItem(
                title = title,
                uriString = uri.toString(),
                mimeType = mimeType,
                formatLabel = formatLabel
            )
        )
    }

    fun removeExportHistory(id: String) = historyStore.remove(id)
    fun clearExportHistory() = historyStore.clearAll()

    fun toggleSmoothSlowMo(clipId: String) = mutate { p ->
        p.copy(clips = p.clips.map { if (it.id == clipId) it.copy(smoothSlowMo = !it.smoothSlowMo) else it })
    }

    fun applySubtitles(overlays: List<TextOverlay>) = mutate { p ->
        if (overlays.isEmpty()) p else p.copy(textOverlays = p.textOverlays + overlays)
    }

    fun copyGradePreset() {
        val p = _currentProject.value
        _copiedGrade.value = CopiedGradePreset(
            filterId = p.filterId,
            filterStrength = p.filterStrength,
            adjustments = p.adjustments,
            hsl = p.hsl,
            retouch = p.retouch,
            canvasStyle = p.canvasStyle,
            canvasColorHex = p.canvasColorHex
        )
        showMessage("Edit look copied — paste on any photo or video!")
    }

    fun pasteGradePreset() {
        val g = _copiedGrade.value ?: run {
            showMessage("Copy a look from any edit first.")
            return
        }
        mutate { p ->
            p.copy(
                filterId = g.filterId,
                filterStrength = g.filterStrength,
                adjustments = g.adjustments,
                hsl = g.hsl,
                retouch = g.retouch,
                canvasStyle = g.canvasStyle,
                canvasColorHex = g.canvasColorHex
            )
        }
        showMessage("Copied look pasted!")
    }

    fun exportSlideshow(
        uris: List<Uri>,
        secondsPerSlide: Float,
        ratio: AspectRatioPreset,
        filterId: String,
        includeWatermark: Boolean,
        customWatermarkText: String
    ) {
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0.08f, "Building MP4 slideshow from ${uris.size} photos...")
            val res = MediaExportEngine.exportSlideshowVideo(
                context = getApplication(),
                photoUris = uris,
                secondsPerSlide = secondsPerSlide,
                ratio = ratio,
                filterId = filterId,
                includeWatermark = includeWatermark,
                customWatermarkText = customWatermarkText,
                onProgress = { progress ->
                    _exportState.value = ExportUiState.Exporting(progress, "Rendering slideshow ${(progress * 100).toInt()}%")
                }
            )
            res.fold(
                onSuccess = { uri ->
                    historyStore.add(
                        ExportHistoryItem(
                            title = "Slideshow (${uris.size} photos)",
                            uriString = uri.toString(),
                            mimeType = "video/mp4",
                            formatLabel = "1080p MP4"
                        )
                    )
                    _exportState.value = ExportUiState.Done(uri, "video/mp4", "Slideshow saved to Movies/Vreniq")
                    showMessage("Slideshow MP4 saved to Movies/Vreniq!")
                },
                onFailure = { err ->
                    _exportState.value = ExportUiState.Error(err.localizedMessage ?: "Slideshow export failed.")
                    showMessage(err.localizedMessage ?: "Slideshow export failed.")
                }
            )
        }
    }

    fun addProceduralSfx(kind: String, label: String) {
        viewModelScope.launch {
            addAudioTrack(
                AudioTrackItem(
                    label = label,
                    sourceKind = "SFX",
                    trimEndMs = 3000L,
                    fadeInMs = 120L,
                    fadeOutMs = 400L,
                    eqPreset = EqPreset.BASS_BOOST,
                    waveformPeaks = ColorGradingEngine.generateWaveformSeed(label, 40)
                )
            )
            AudioProcessorEngine.playPreviewTone(kind)
            showMessage("$label added")
        }
    }

    fun setPlayhead(ms: Long) {
        _playheadMs.value = ms.coerceIn(0L, _currentProject.value.totalDurationMs.coerceAtLeast(1000L))
    }

    fun togglePlayback() {
        if (_isPlaying.value) {
            _isPlaying.value = false
            playJob?.cancel()
        } else {
            _isPlaying.value = true
            playJob = viewModelScope.launch {
                val total = _currentProject.value.totalDurationMs.coerceAtLeast(5000L)
                while (_isPlaying.value) {
                    delay(50L)
                    val next = _playheadMs.value + 50L
                    _playheadMs.value = if (next >= total) 0L else next
                }
            }
        }
    }

    fun runAiQualityEnhance(contextHint: String = "photo or video frame") {
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            val proj = _currentProject.value
            val fallbackRes = if (proj.kind == ProjectKind.PHOTO) R.drawable.img_sample_portrait else R.drawable.img_sample_cinema
            val frame = MediaExportEngine.loadBitmapFromUri(
                getApplication(),
                proj.photoUriString,
                fallbackRes
            )
            val result = aiRepo.analyzeAndEnhance(frame, contextHint)
            result.fold(
                onSuccess = { recipe ->
                    mutate { p ->
                        p.copy(
                            filterId = recipe.recommendedFilterId,
                            filterStrength = 0.85f,
                            adjustments = ColorAdjustments(
                                brightness = recipe.brightness,
                                contrast = recipe.contrast,
                                saturation = recipe.saturation,
                                warmth = recipe.warmth,
                                tint = recipe.tint,
                                exposure = recipe.exposure,
                                sharpness = recipe.sharpness,
                                vignette = recipe.vignette,
                                denoise = recipe.denoise
                            ),
                            stabilizeLevel = maxOf(p.stabilizeLevel, recipe.stabilizeLevel),
                            aiSummary = recipe.summary
                        )
                    }
                    _aiState.value = AiUiState.Success(recipe.summary)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage
                        ?.replace("Firebase", "cloud service", ignoreCase = true)
                        ?.replace("Gemini", "Vreniq AI", ignoreCase = true)
                        ?: "Vreniq AI Enhance failed. Please check your internet connection and try again."
                    _aiState.value = AiUiState.Error(msg)
                }
            )
        }
    }

    fun generateAiCaption(topic: String) {
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            val res = aiRepo.generateHookCaption(topic) { partial ->
                _aiState.value = AiUiState.StreamingCaption(partial)
            }
            res.fold(
                onSuccess = { caption ->
                    addTextOverlay(caption, "#FFFFFF", "Pop")
                    _aiState.value = AiUiState.Success("Added caption: \"$caption\"")
                },
                onFailure = { err ->
                    _aiState.value = AiUiState.Error(err.localizedMessage ?: "Caption generation failed.")
                }
            )
        }
    }

    fun clearAiState() {
        _aiState.value = AiUiState.Idle
    }

    fun updateExportConfig(config: ExportConfig) {
        _currentProject.value = _currentProject.value.copy(exportConfig = config)
        persistCurrent()
    }

    fun startExport(config: ExportConfig) {
        viewModelScope.launch {
            val proj = _currentProject.value.copy(exportConfig = config)
            _currentProject.value = proj
            persistCurrent()

            val firstClipUri = proj.clips.firstOrNull { !it.uriString.isNullOrBlank() }?.uriString
            val isGif = config.imageFormat.equals("GIF", ignoreCase = true)

            if (isGif && proj.kind == ProjectKind.VIDEO && firstClipUri != null) {
                _exportState.value = ExportUiState.Exporting(0.35f, "Sampling video frames into looping GIF89a...")
                val res = GifAndTtsEngine.exportVideoToGifToMediaStore(
                    context = getApplication(),
                    videoUri = Uri.parse(firstClipUri),
                    includeWatermark = config.includeWatermark,
                    watermarkText = config.customWatermarkText.ifBlank { "VRENIQ" }
                )
                _exportState.value = res.fold(
                    onSuccess = { uri ->
                        historyStore.add(
                            ExportHistoryItem(
                                title = proj.title,
                                uriString = uri.toString(),
                                mimeType = "image/gif",
                                formatLabel = "Video GIF"
                            )
                        )
                        ExportUiState.Done(uri, "image/gif", "Animated GIF saved to Pictures/Vreniq")
                    },
                    onFailure = { err ->
                        ExportUiState.Error(err.localizedMessage ?: "GIF export failed.")
                    }
                )
            } else if (isGif || proj.kind == ProjectKind.PHOTO || firstClipUri == null) {
                _exportState.value = ExportUiState.Exporting(
                    0.35f,
                    if (isGif) "Encoding animated GIF89a..." else "Rendering graded frame..."
                )
                val bmp = MediaExportEngine.loadBitmapFromUri(
                    getApplication(),
                    proj.photoUriString,
                    if (proj.kind == ProjectKind.PHOTO) R.drawable.img_sample_portrait else R.drawable.img_sample_cinema
                )
                if (bmp == null) {
                    _exportState.value = ExportUiState.Error("No image source available to export.")
                    return@launch
                }
                val res = MediaExportEngine.exportPhoto(getApplication(), bmp, proj, config)
                _exportState.value = res.fold(
                    onSuccess = { uri ->
                        val mimeOut = if (isGif) "image/gif" else "image/*"
                        historyStore.add(
                            ExportHistoryItem(
                                title = proj.title,
                                uriString = uri.toString(),
                                mimeType = mimeOut,
                                formatLabel = config.imageFormat
                            )
                        )
                        ExportUiState.Done(uri, mimeOut, "${config.imageFormat} saved to Pictures/Vreniq")
                    },
                    onFailure = { err ->
                        ExportUiState.Error(err.localizedMessage ?: "Export failed.")
                    }
                )
            } else {
                _exportState.value = ExportUiState.Exporting(0.05f, "Encoding ${config.resolution} ${config.fps}fps ${config.codec}...")
                val res = MediaExportEngine.exportVideo(
                    getApplication(),
                    proj,
                    config,
                    onProgress = { progress ->
                        _exportState.value = ExportUiState.Exporting(
                            progress,
                            "Encoding ${(progress * 100).toInt()}% • ${config.bitrateMbps} Mbps"
                        )
                    }
                )
                _exportState.value = res.fold(
                    onSuccess = { uri ->
                        historyStore.add(
                            ExportHistoryItem(
                                title = proj.title,
                                uriString = uri.toString(),
                                mimeType = "video/mp4",
                                formatLabel = "${config.resolution} ${config.fps}fps"
                            )
                        )
                        ExportUiState.Done(uri, "video/mp4", "${config.resolution} MP4 saved to Movies/Vreniq")
                    },
                    onFailure = { err ->
                        ExportUiState.Error(err.localizedMessage ?: "Video export failed.")
                    }
                )
            }
        }
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
    }

    private fun defaultProject(
        kind: ProjectKind,
        ratio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
        mediaUri: Uri? = null,
        title: String? = null
    ): StudioProject {
        val defaultTitle = title ?: when (kind) {
            ProjectKind.VIDEO -> "New Reel Cut"
            ProjectKind.PHOTO -> "Studio Grade"
            ProjectKind.AUDIO -> "Sound Mix"
        }
        return StudioProject(
            title = defaultTitle,
            kind = kind,
            aspectRatio = ratio,
            photoUriString = if (kind == ProjectKind.PHOTO) mediaUri?.toString() else null,
            clips = if (kind == ProjectKind.VIDEO) {
                listOf(
                    VideoClip(
                        label = if (mediaUri != null) "Clip 1" else "Intro Scene",
                        uriString = mediaUri?.toString(),
                        startMs = 0L,
                        endMs = 6000L,
                        transitionAfter = TransitionType.CROSSFADE
                    )
                )
            } else emptyList(),
            audioTracks = listOf(
                AudioTrackItem(
                    label = if (kind == ProjectKind.AUDIO) "Main Track" else "Studio Bed",
                    sourceKind = "MUSIC",
                    trimEndMs = 12000L,
                    fadeInMs = 600L,
                    fadeOutMs = 1000L,
                    volume = 0.85f,
                    waveformPeaks = ColorGradingEngine.generateWaveformSeed(defaultTitle, 64)
                )
            ),
            exportConfig = ExportConfig(
                resolution = userPrefs.value.defaultResolution,
                fps = userPrefs.value.defaultFps,
                bitrateMbps = userPrefs.value.defaultBitrateMbps
            )
        )
    }

    override fun onCleared() {
        playJob?.cancel()
        audioMixPlayer.stop()
        super.onCleared()
    }
}
