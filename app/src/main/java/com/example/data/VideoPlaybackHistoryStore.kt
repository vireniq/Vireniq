package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class VideoResumeMode(val label: String, val desc: String) {
    INLINE_BANNER("Continue Bar", "Auto-resume with inline Start Over bar"),
    ASK("Ask", "Prompt to Resume or Start Over"),
    ALWAYS_RESUME("Auto Resume", "Continue right where you left off"),
    START_OVER("Start Over", "Always begin from 00:00")
}

data class VideoWatchRecord(
    val uriString: String,
    val title: String,
    val folderName: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastPlayedAtMs: Long = System.currentTimeMillis(),
    val completed: Boolean = false
) {
    val uri: Uri get() = Uri.parse(uriString)

    val progressFraction: Float
        get() = when {
            completed -> 1f
            durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val isResumable: Boolean
        get() = !completed &&
            positionMs >= MIN_RESUME_MS &&
            (durationMs <= 0L || positionMs < durationMs - END_THRESHOLD_MS)

    val remainingMs: Long
        get() = if (durationMs > 0L) (durationMs - positionMs).coerceAtLeast(0L) else 0L

    companion object {
        const val MIN_RESUME_MS = 3_000L
        const val END_THRESHOLD_MS = 3_000L
        const val COMPLETE_RATIO = 0.95f
    }
}

data class VideoHistoryState(
    val records: Map<String, VideoWatchRecord> = emptyMap(),
    val lastPlayedUri: String? = null,
    val resumeMode: VideoResumeMode = VideoResumeMode.INLINE_BANNER
) {
    val lastPlayedRecord: VideoWatchRecord?
        get() = lastPlayedUri?.let { records[it] }
            ?: records.values.maxByOrNull { it.lastPlayedAtMs }

    fun recordFor(uri: Uri): VideoWatchRecord? = records[uri.toString()]

    fun resumableRecordFor(uri: Uri): VideoWatchRecord? =
        records[uri.toString()]?.takeIf { it.isResumable }
}

/**
 * Persistent MX Player-style watch history store tracking per-video playback position,
 * completion state, last-played video, and user resume preference across app restarts.
 */
class VideoPlaybackHistoryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<VideoHistoryState> = _state.asStateFlow()

    fun markVideoStarted(uri: Uri, title: String = "", folderName: String = "", durationMs: Long = 0L) {
        val key = uri.toString()
        val current = _state.value
        val existing = current.records[key]
        val updatedRecord = VideoWatchRecord(
            uriString = key,
            title = title.ifBlank { existing?.title ?: "Video" },
            folderName = folderName.ifBlank { existing?.folderName ?: "" },
            positionMs = existing?.positionMs ?: 0L,
            durationMs = if (durationMs > 0L) durationMs else (existing?.durationMs ?: 0L),
            lastPlayedAtMs = System.currentTimeMillis(),
            completed = existing?.completed ?: false
        )
        val nextMap = LinkedHashMap(current.records)
        nextMap[key] = updatedRecord
        val trimmed = trimRecords(nextMap)
        val next = current.copy(records = trimmed, lastPlayedUri = key)
        _state.value = next
        saveState(next)
    }

    fun saveProgress(
        uri: Uri,
        positionMs: Long,
        durationMs: Long,
        title: String = "",
        folderName: String = "",
        forceCompleted: Boolean = false
    ) {
        val key = uri.toString()
        val current = _state.value
        val existing = current.records[key]
        val safePos = positionMs.coerceAtLeast(0L)
        val safeDur = if (durationMs > 0L) durationMs else (existing?.durationMs ?: 0L)
        val isDone = forceCompleted || (
            safeDur > 0L && (
                safePos >= safeDur - VideoWatchRecord.END_THRESHOLD_MS ||
                    safePos.toFloat() / safeDur.toFloat() >= VideoWatchRecord.COMPLETE_RATIO
                )
            )
        val updatedRecord = VideoWatchRecord(
            uriString = key,
            title = title.ifBlank { existing?.title ?: "Video" },
            folderName = folderName.ifBlank { existing?.folderName ?: "" },
            positionMs = if (isDone && safeDur > 0L) safeDur else safePos,
            durationMs = safeDur,
            lastPlayedAtMs = System.currentTimeMillis(),
            completed = isDone
        )
        val nextMap = LinkedHashMap(current.records)
        nextMap[key] = updatedRecord
        val trimmed = trimRecords(nextMap)
        val next = current.copy(records = trimmed, lastPlayedUri = key)
        _state.value = next
        saveState(next)
    }

    fun resetProgress(uri: Uri) {
        val key = uri.toString()
        val current = _state.value
        val existing = current.records[key] ?: return
        val nextMap = LinkedHashMap(current.records)
        nextMap[key] = existing.copy(
            positionMs = 0L,
            completed = false,
            lastPlayedAtMs = System.currentTimeMillis()
        )
        val next = current.copy(records = nextMap, lastPlayedUri = key)
        _state.value = next
        saveState(next)
    }

    fun setResumeMode(mode: VideoResumeMode) {
        val next = _state.value.copy(resumeMode = mode)
        _state.value = next
        prefs.edit().putString(KEY_RESUME_MODE, mode.name).apply()
    }

    fun removeRecord(uriString: String) {
        val current = _state.value
        val nextMap = LinkedHashMap(current.records)
        nextMap.remove(uriString)
        val nextLast = if (current.lastPlayedUri == uriString) {
            nextMap.values.maxByOrNull { it.lastPlayedAtMs }?.uriString
        } else {
            current.lastPlayedUri
        }
        val next = current.copy(records = nextMap, lastPlayedUri = nextLast)
        _state.value = next
        saveState(next)
    }

    fun clearHistory() {
        val next = VideoHistoryState(resumeMode = _state.value.resumeMode)
        _state.value = next
        prefs.edit()
            .remove(KEY_RECORDS_JSON)
            .remove(KEY_LAST_URI)
            .apply()
    }

    private fun trimRecords(map: Map<String, VideoWatchRecord>): Map<String, VideoWatchRecord> {
        if (map.size <= MAX_RECORDS) return map
        return map.values
            .sortedByDescending { it.lastPlayedAtMs }
            .take(MAX_RECORDS)
            .associateBy { it.uriString }
    }

    private fun saveState(state: VideoHistoryState) {
        val arr = JSONArray()
        state.records.values
            .sortedByDescending { it.lastPlayedAtMs }
            .forEach { rec ->
                arr.put(
                    JSONObject().apply {
                        put("uri", rec.uriString)
                        put("title", rec.title)
                        put("folder", rec.folderName)
                        put("pos", rec.positionMs)
                        put("dur", rec.durationMs)
                        put("ts", rec.lastPlayedAtMs)
                        put("done", rec.completed)
                    }
                )
            }
        prefs.edit()
            .putString(KEY_RECORDS_JSON, arr.toString())
            .putString(KEY_LAST_URI, state.lastPlayedUri)
            .putString(KEY_RESUME_MODE, state.resumeMode.name)
            .apply()
    }

    private fun loadState(): VideoHistoryState {
        val modeRaw = prefs.getString(KEY_RESUME_MODE, VideoResumeMode.INLINE_BANNER.name)
        val mode = runCatching { VideoResumeMode.valueOf(modeRaw ?: VideoResumeMode.INLINE_BANNER.name) }
            .getOrDefault(VideoResumeMode.INLINE_BANNER)
        val lastUri = prefs.getString(KEY_LAST_URI, null)?.takeIf { it.isNotBlank() }
        val raw = prefs.getString(KEY_RECORDS_JSON, null)
            ?: return VideoHistoryState(lastPlayedUri = lastUri, resumeMode = mode)
        val map = LinkedHashMap<String, VideoWatchRecord>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uri = o.optString("uri").takeIf { it.isNotBlank() } ?: continue
                map[uri] = VideoWatchRecord(
                    uriString = uri,
                    title = o.optString("title", "Video"),
                    folderName = o.optString("folder", ""),
                    positionMs = o.optLong("pos", 0L).coerceAtLeast(0L),
                    durationMs = o.optLong("dur", 0L).coerceAtLeast(0L),
                    lastPlayedAtMs = o.optLong("ts", 0L),
                    completed = o.optBoolean("done", false)
                )
            }
        }
        return VideoHistoryState(
            records = map,
            lastPlayedUri = lastUri?.takeIf { map.containsKey(it) }
                ?: map.values.maxByOrNull { it.lastPlayedAtMs }?.uriString,
            resumeMode = mode
        )
    }

    companion object {
        private const val PREFS_NAME = "vreniq_video_watch_history"
        private const val KEY_RECORDS_JSON = "records_json"
        private const val KEY_LAST_URI = "last_played_uri"
        private const val KEY_RESUME_MODE = "resume_mode"
        private const val MAX_RECORDS = 300
    }
}
