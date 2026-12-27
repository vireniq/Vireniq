package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.example.data.StudioTab
import com.example.data.VideoHistoryState
import com.example.data.VideoPlaybackHistoryStore
import com.example.data.VideoResumeMode
import com.example.data.VideoWatchRecord
import com.example.ui.player.PlayerDecoderMode
import com.example.ui.player.PlayerOrientationMode
import com.example.ui.player.PlayerResizeMode
import com.example.ui.player.VideoBrowserView
import com.example.ui.player.VideoSortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PendingResumePrompt(
    val uri: Uri,
    val title: String,
    val positionMs: Long,
    val durationMs: Long
)

data class VideoPlayerSessionState(
    val videoUri: Uri? = null,
    val videoTitle: String = "",
    val videoFolder: String = "",
    val activeQueue: List<Uri> = emptyList(),
    val activeQueueIdx: Int = -1,
    val openedFromBrowser: Boolean = false,
    val returnTab: StudioTab = StudioTab.HOME,
    val resumePosMs: Long = 0L,
    val resumePlay: Boolean = true,
    val decoderMode: PlayerDecoderMode = PlayerDecoderMode.HW_PLUS,
    val resizeMode: PlayerResizeMode = PlayerResizeMode.FIT,
    val orientationMode: PlayerOrientationMode = PlayerOrientationMode.AUTO,
    val playbackSpeed: Float = 1f,
    val audioBoostDb: Float = 0f,
    val audioDisabled: Boolean = false,
    val subtitlesDisabled: Boolean = false,
    val loopAMs: Long = -1L,
    val loopBMs: Long = -1L,
    val sleepTimerMinutes: Int = 0,
    val sleepDeadlineMs: Long = 0L,
    val externalAudioUri: Uri? = null,
    val externalSubtitleUri: Uri? = null,
    val selectedFolderId: String? = null,
    val browserView: VideoBrowserView = VideoBrowserView.FOLDERS,
    val sortOption: VideoSortOption = VideoSortOption.NEWEST,
    val pendingResumePrompt: PendingResumePrompt? = null,
    val loadRequestId: Long = 0L
)

/**
 * Activity-scoped ViewModel keeping all live Video Player & Browser state out of Bundle limits
 * so screen rotation, auto-rotate, split-screen, or MIUI/HyperOS configuration changes never
 * bounce the user back to the folder list or lose playback timestamp.
 */
class VideoPlayerSessionViewModel(application: Application) : AndroidViewModel(application) {

    val historyStore = VideoPlaybackHistoryStore(application)
    val historyState: StateFlow<VideoHistoryState> = historyStore.state

    private val _session = MutableStateFlow(VideoPlayerSessionState())
    val session: StateFlow<VideoPlayerSessionState> = _session.asStateFlow()

    fun setReturnTab(tab: StudioTab) {
        _session.update { it.copy(returnTab = tab) }
    }

    fun openBrowser() {
        _session.update {
            it.copy(
                videoUri = null,
                videoTitle = "",
                videoFolder = "",
                activeQueue = emptyList(),
                activeQueueIdx = -1,
                openedFromBrowser = false,
                pendingResumePrompt = null,
                resumePosMs = 0L,
                resumePlay = true,
                externalAudioUri = null,
                externalSubtitleUri = null,
                loopAMs = -1L,
                loopBMs = -1L
            )
        }
    }

    fun openVideo(
        uri: Uri,
        queue: List<Uri> = listOf(uri),
        queueIndex: Int = 0,
        openedFromBrowser: Boolean,
        title: String = "",
        folderName: String = "",
        returnTab: StudioTab? = null
    ) {
        val hist = historyStore.state.value
        val resolvedTitle = title.ifBlank { hist.recordFor(uri)?.title ?: "" }
        val resolvedFolder = folderName.ifBlank { hist.recordFor(uri)?.folderName ?: "" }
        val resumable: VideoWatchRecord? = hist.resumableRecordFor(uri)

        val (startPos, shouldAutoPlay, prompt) = when {
            resumable == null -> Triple(0L, true, null)
            hist.resumeMode == VideoResumeMode.ALWAYS_RESUME -> Triple(resumable.positionMs, true, null)
            hist.resumeMode == VideoResumeMode.START_OVER -> Triple(0L, true, null)
            else -> Triple(
                resumable.positionMs,
                false,
                PendingResumePrompt(
                    uri = uri,
                    title = resolvedTitle.ifBlank { uri.lastPathSegment?.substringAfterLast('/') ?: "Video" },
                    positionMs = resumable.positionMs,
                    durationMs = resumable.durationMs
                )
            )
        }

        historyStore.markVideoStarted(
            uri = uri,
            title = resolvedTitle,
            folderName = resolvedFolder,
            durationMs = resumable?.durationMs ?: 0L
        )

        _session.update { cur ->
            cur.copy(
                videoUri = uri,
                videoTitle = resolvedTitle,
                videoFolder = resolvedFolder,
                activeQueue = queue,
                activeQueueIdx = queueIndex,
                openedFromBrowser = openedFromBrowser,
                returnTab = returnTab ?: cur.returnTab,
                resumePosMs = startPos,
                resumePlay = shouldAutoPlay,
                externalAudioUri = null,
                externalSubtitleUri = null,
                loopAMs = -1L,
                loopBMs = -1L,
                pendingResumePrompt = prompt,
                loadRequestId = cur.loadRequestId + 1L
            )
        }
    }

    fun resolveResumeChoice(resumeFromSaved: Boolean) {
        val cur = _session.value
        val prompt = cur.pendingResumePrompt ?: return
        val targetPos = if (resumeFromSaved) prompt.positionMs else 0L
        if (!resumeFromSaved) {
            historyStore.resetProgress(prompt.uri)
        }
        _session.update {
            it.copy(
                resumePosMs = targetPos,
                resumePlay = true,
                pendingResumePrompt = null
            )
        }
    }

    fun switchQueueIndex(newIdx: Int) {
        val cur = _session.value
        val targetUri = cur.activeQueue.getOrNull(newIdx) ?: return
        openVideo(
            uri = targetUri,
            queue = cur.activeQueue,
            queueIndex = newIdx,
            openedFromBrowser = cur.openedFromBrowser
        )
    }

    fun updatePlaybackCheckpoint(positionMs: Long, durationMs: Long, isPlayingOrReady: Boolean) {
        val cur = _session.value
        val uri = cur.videoUri ?: return
        if (cur.pendingResumePrompt != null) return
        if (isPlayingOrReady) {
            _session.update {
                it.copy(
                    resumePosMs = positionMs.coerceAtLeast(0L)
                )
            }
            if (positionMs > 1_000L || durationMs > 0L) {
                historyStore.saveProgress(
                    uri = uri,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    title = cur.videoTitle,
                    folderName = cur.videoFolder
                )
            }
        }
    }

    fun onVideoEnded(durationMs: Long) {
        val cur = _session.value
        val uri = cur.videoUri ?: return
        historyStore.saveProgress(
            uri = uri,
            positionMs = durationMs,
            durationMs = durationMs,
            title = cur.videoTitle,
            folderName = cur.videoFolder,
            forceCompleted = true
        )
    }

    fun saveBeforeDispose(positionMs: Long, durationMs: Long, playWhenReady: Boolean, saveToHistory: Boolean) {
        val cur = _session.value
        val uri = cur.videoUri ?: return
        val safePos = if (cur.pendingResumePrompt != null) cur.pendingResumePrompt.positionMs else positionMs.coerceAtLeast(0L)
        _session.update {
            it.copy(
                resumePosMs = if (safePos > 0L) safePos else it.resumePosMs,
                resumePlay = if (cur.pendingResumePrompt != null) false else playWhenReady
            )
        }
        if (saveToHistory && cur.pendingResumePrompt == null && (safePos > 1_000L || durationMs > 0L)) {
            historyStore.saveProgress(
                uri = uri,
                positionMs = safePos,
                durationMs = durationMs,
                title = cur.videoTitle,
                folderName = cur.videoFolder
            )
        }
    }

    fun updateVideoTitle(uri: Uri, title: String) {
        if (title.isBlank()) return
        val cur = _session.value
        if (cur.videoUri != uri) return
        _session.update { it.copy(videoTitle = title) }
        val existing = historyStore.state.value.recordFor(uri)
        if (existing != null && existing.title != title) {
            historyStore.saveProgress(
                uri = uri,
                positionMs = existing.positionMs,
                durationMs = existing.durationMs,
                title = title,
                folderName = existing.folderName,
                forceCompleted = existing.completed
            )
        }
    }

    fun returnToBrowser() {
        _session.update {
            it.copy(
                videoUri = null,
                videoTitle = "",
                videoFolder = "",
                openedFromBrowser = false,
                pendingResumePrompt = null,
                externalAudioUri = null,
                externalSubtitleUri = null,
                loopAMs = -1L,
                loopBMs = -1L,
                resumePosMs = 0L,
                resumePlay = true
            )
        }
    }

    fun setDecoderMode(mode: PlayerDecoderMode, currentPosMs: Long? = null, playWhenReady: Boolean? = null) {
        _session.update {
            it.copy(
                decoderMode = mode,
                resumePosMs = currentPosMs ?: it.resumePosMs,
                resumePlay = playWhenReady ?: it.resumePlay
            )
        }
    }

    fun setResizeMode(mode: PlayerResizeMode) {
        _session.update { it.copy(resizeMode = mode) }
    }

    fun setOrientationMode(mode: PlayerOrientationMode) {
        _session.update { it.copy(orientationMode = mode) }
    }

    fun setPlaybackSpeed(speed: Float) {
        _session.update { it.copy(playbackSpeed = speed) }
    }

    fun setAudioBoostDb(db: Float) {
        _session.update { it.copy(audioBoostDb = db) }
    }

    fun setAudioDisabled(disabled: Boolean) {
        _session.update { it.copy(audioDisabled = disabled) }
    }

    fun setSubtitlesDisabled(disabled: Boolean) {
        _session.update { it.copy(subtitlesDisabled = disabled) }
    }

    fun setLoopPoints(aMs: Long, bMs: Long) {
        _session.update { it.copy(loopAMs = aMs, loopBMs = bMs) }
    }

    fun setSleepTimer(minutes: Int, deadlineMs: Long) {
        _session.update { it.copy(sleepTimerMinutes = minutes, sleepDeadlineMs = deadlineMs) }
    }

    fun setExternalAudioUri(uri: Uri?) {
        _session.update { it.copy(externalAudioUri = uri, audioDisabled = false) }
    }

    fun setExternalSubtitleUri(uri: Uri?) {
        _session.update { it.copy(externalSubtitleUri = uri, subtitlesDisabled = false) }
    }

    fun setSelectedFolderId(folderId: String?) {
        _session.update { it.copy(selectedFolderId = folderId) }
    }

    fun setBrowserView(view: VideoBrowserView) {
        _session.update { it.copy(browserView = view) }
    }

    fun setSortOption(sort: VideoSortOption) {
        _session.update { it.copy(sortOption = sort) }
    }

    fun setResumeMode(mode: VideoResumeMode) {
        historyStore.setResumeMode(mode)
    }

    fun clearWatchHistory() {
        historyStore.clearHistory()
    }
}
