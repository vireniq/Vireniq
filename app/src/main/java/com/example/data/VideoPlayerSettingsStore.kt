package com.example.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class VideoPlayerAccent(val label: String, val colorHex: Long) {
    CYAN("Cyan", 0xFF00C2FF),
    BLUE("Ocean", 0xFF2196F3),
    PURPLE("Royal", 0xFF9C27B0),
    PINK("Coral", 0xFFFF3D6E),
    EMERALD("Emerald", 0xFF26D07C),
    AMBER("Amber", 0xFFFFB300),
    ORANGE("Sunset", 0xFFFF6D00),
    CRIMSON("Ruby", 0xFFE53935),
    INDIGO("Indigo", 0xFF5C6BC0),
    TEAL("Teal", 0xFF00BFA5),
    LIME("Lime", 0xFF8BC34A),
    SLATE("Ice", 0xFF90CAF9);

    val color: Color get() = Color(colorHex)
}

enum class PlayerShortcut(val label: String) {
    SPEED("Playback Speed"),
    LOOP("Loop Mode"),
    BG_PLAY("Background Play"),
    MUTE("Mute"),
    ROTATE("Screen Rotation"),
    NIGHT_MODE("Night Mode"),
    SNAPSHOT("Screenshot"),
    EQUALIZER("Equalizer"),
    AB_REPEAT("A–B Repeat"),
    SLEEP_TIMER("Sleep Timer"),
    MIRROR_H("Mirror Mode"),
    FLIP_V("Vertical Flip"),
    SHUFFLE("Shuffle"),
    PIP("Pop-up / PiP")
}

enum class PlayerLoopMode(val label: String) {
    NONE("Off"),
    ONE("Loop One"),
    ALL("Loop All")
}

enum class StereoAudioMode(val label: String) {
    STEREO("Stereo"),
    MONO("Mono"),
    LEFT("Left"),
    RIGHT("Right")
}

data class VideoPlayerSettings(
    // App Theme
    val accent: VideoPlayerAccent = VideoPlayerAccent.CYAN,
    // List
    val showLocalHistory: Boolean = true,
    val showNewBadge: Boolean = true,
    val newBadgeDays: Int = 3,
    val showFloatingPlayBtn: Boolean = true,
    val showLastPlayedBadge: Boolean = true,
    val showHiddenFiles: Boolean = false,
    // Player
    val defaultPlaybackSpeed: Float = 1f,
    val doubleTapSeekSec: Int = 10,
    val autoBackToListOnEnd: Boolean = false,
    val backgroundPlayEnabled: Boolean = false,
    val pipEnabled: Boolean = true,
    val showShortcutsBar: Boolean = true,
    val fastSeeking: Boolean = false,
    // Decoder
    val autoFallbackHwPlus: Boolean = true,
    // Audio
    val volumeBoostEnabled: Boolean = true,
    val pauseOnHeadsetDisconnect: Boolean = true,
    val fadeOnStart: Boolean = true,
    val defaultAudioDelayMs: Long = 0L,
    val stereoMode: StereoAudioMode = StereoAudioMode.STEREO,
    // Subtitle
    val subtitleSizeSp: Float = 18f,
    val subtitleBgEnabled: Boolean = true,
    val subtitleColorHex: Long = 0xFFFFFFFF,
    val subtitleDelayMs: Long = 0L,
    // Shortcuts
    val enabledShortcuts: Set<PlayerShortcut> = setOf(
        PlayerShortcut.SPEED,
        PlayerShortcut.BG_PLAY,
        PlayerShortcut.LOOP,
        PlayerShortcut.MUTE,
        PlayerShortcut.NIGHT_MODE,
        PlayerShortcut.SNAPSHOT,
        PlayerShortcut.EQUALIZER,
        PlayerShortcut.PIP,
        PlayerShortcut.MIRROR_H,
        PlayerShortcut.SLEEP_TIMER,
        PlayerShortcut.AB_REPEAT,
        PlayerShortcut.FLIP_V,
        PlayerShortcut.SHUFFLE,
        PlayerShortcut.ROTATE
    ),
    // Per-video bookmarks (uri -> sorted timestamps in ms)
    val bookmarksByUri: Map<String, List<Long>> = emptyMap(),
    // Equalizer
    val eqEnabled: Boolean = false,
    val eqPresetName: String = "Flat",
    val eqBandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0)
) {
    fun bookmarksFor(uriString: String): List<Long> = bookmarksByUri[uriString].orEmpty()
}

class VideoPlayerSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<VideoPlayerSettings> = _settings.asStateFlow()

    fun update(transform: (VideoPlayerSettings) -> VideoPlayerSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        save(next)
    }

    fun toggleShortcut(shortcut: PlayerShortcut) {
        update { cur ->
            val nextSet = if (cur.enabledShortcuts.contains(shortcut)) {
                cur.enabledShortcuts - shortcut
            } else {
                cur.enabledShortcuts + shortcut
            }
            cur.copy(enabledShortcuts = nextSet)
        }
    }

    fun toggleBookmark(uriString: String, positionMs: Long) {
        val rounded = (positionMs / 1000L) * 1000L
        update { cur ->
            val existing = cur.bookmarksByUri[uriString].orEmpty().toMutableList()
            val nearIdx = existing.indexOfFirst { kotlin.math.abs(it - rounded) < 2500L }
            if (nearIdx >= 0) existing.removeAt(nearIdx) else existing.add(rounded)
            existing.sort()
            val nextMap = cur.bookmarksByUri.toMutableMap()
            if (existing.isEmpty()) nextMap.remove(uriString) else nextMap[uriString] = existing.take(25)
            cur.copy(bookmarksByUri = nextMap)
        }
    }

    fun clearBookmarks() {
        update { it.copy(bookmarksByUri = emptyMap()) }
    }

    fun resetAll() {
        val defaults = VideoPlayerSettings()
        _settings.value = defaults
        save(defaults)
    }

    private fun save(s: VideoPlayerSettings) {
        val shortcutsArr = JSONArray().apply { s.enabledShortcuts.forEach { put(it.name) } }
        val bmObj = JSONObject().apply {
            s.bookmarksByUri.forEach { (k, list) ->
                put(k, JSONArray().apply { list.forEach { put(it) } })
            }
        }
        val eqArr = JSONArray().apply { s.eqBandLevelsMb.forEach { put(it) } }
        prefs.edit()
            .putString(KEY_ACCENT, s.accent.name)
            .putBoolean(KEY_SHOW_HISTORY, s.showLocalHistory)
            .putBoolean(KEY_SHOW_NEW, s.showNewBadge)
            .putInt(KEY_NEW_DAYS, s.newBadgeDays)
            .putBoolean(KEY_SHOW_FAB, s.showFloatingPlayBtn)
            .putBoolean(KEY_SHOW_LAST, s.showLastPlayedBadge)
            .putBoolean(KEY_SHOW_HIDDEN, s.showHiddenFiles)
            .putFloat(KEY_DEFAULT_SPEED, s.defaultPlaybackSpeed)
            .putInt(KEY_DOUBLE_TAP_SEC, s.doubleTapSeekSec)
            .putBoolean(KEY_AUTO_BACK, s.autoBackToListOnEnd)
            .putBoolean(KEY_BG_PLAY, s.backgroundPlayEnabled)
            .putBoolean(KEY_PIP_ENABLED, s.pipEnabled)
            .putBoolean(KEY_SHOW_SHORTCUTS, s.showShortcutsBar)
            .putBoolean(KEY_FAST_SEEK, s.fastSeeking)
            .putBoolean(KEY_AUTO_HW_PLUS, s.autoFallbackHwPlus)
            .putBoolean(KEY_VOL_BOOST, s.volumeBoostEnabled)
            .putBoolean(KEY_HEADSET_PAUSE, s.pauseOnHeadsetDisconnect)
            .putBoolean(KEY_FADE_START, s.fadeOnStart)
            .putLong(KEY_AUDIO_DELAY, s.defaultAudioDelayMs)
            .putString(KEY_STEREO_MODE, s.stereoMode.name)
            .putFloat(KEY_SUB_SIZE, s.subtitleSizeSp)
            .putBoolean(KEY_SUB_BG, s.subtitleBgEnabled)
            .putLong(KEY_SUB_COLOR, s.subtitleColorHex)
            .putLong(KEY_SUB_DELAY, s.subtitleDelayMs)
            .putString(KEY_SHORTCUTS, shortcutsArr.toString())
            .putString(KEY_BOOKMARKS, bmObj.toString())
            .putBoolean(KEY_EQ_ENABLED, s.eqEnabled)
            .putString(KEY_EQ_PRESET, s.eqPresetName)
            .putString(KEY_EQ_BANDS, eqArr.toString())
            .apply()
    }

    private fun load(): VideoPlayerSettings {
        val d = VideoPlayerSettings()
        val accent = runCatching {
            VideoPlayerAccent.valueOf(prefs.getString(KEY_ACCENT, d.accent.name) ?: d.accent.name)
        }.getOrDefault(d.accent)
        val stereo = runCatching {
            StereoAudioMode.valueOf(prefs.getString(KEY_STEREO_MODE, d.stereoMode.name) ?: d.stereoMode.name)
        }.getOrDefault(d.stereoMode)
        val shortcuts = runCatching {
            val raw = prefs.getString(KEY_SHORTCUTS, null) ?: return@runCatching d.enabledShortcuts
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    runCatching { PlayerShortcut.valueOf(arr.getString(i)) }.getOrNull()?.let(::add)
                }
            }
        }.getOrDefault(d.enabledShortcuts)
        val bookmarks = runCatching {
            val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return@runCatching emptyMap()
            val obj = JSONObject(raw)
            buildMap<String, List<Long>> {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val arr = obj.optJSONArray(k) ?: continue
                    val list = MutableList(arr.length()) { idx -> arr.optLong(idx, 0L) }
                    put(k, list)
                }
            }
        }.getOrDefault(emptyMap())
        val eqBands = runCatching {
            val raw = prefs.getString(KEY_EQ_BANDS, null) ?: return@runCatching d.eqBandLevelsMb
            val arr = JSONArray(raw)
            List(arr.length()) { i -> arr.optInt(i, 0) }.ifEmpty { d.eqBandLevelsMb }
        }.getOrDefault(d.eqBandLevelsMb)

        return VideoPlayerSettings(
            accent = accent,
            showLocalHistory = prefs.getBoolean(KEY_SHOW_HISTORY, d.showLocalHistory),
            showNewBadge = prefs.getBoolean(KEY_SHOW_NEW, d.showNewBadge),
            newBadgeDays = prefs.getInt(KEY_NEW_DAYS, d.newBadgeDays),
            showFloatingPlayBtn = prefs.getBoolean(KEY_SHOW_FAB, d.showFloatingPlayBtn),
            showLastPlayedBadge = prefs.getBoolean(KEY_SHOW_LAST, d.showLastPlayedBadge),
            showHiddenFiles = prefs.getBoolean(KEY_SHOW_HIDDEN, d.showHiddenFiles),
            defaultPlaybackSpeed = prefs.getFloat(KEY_DEFAULT_SPEED, d.defaultPlaybackSpeed),
            doubleTapSeekSec = prefs.getInt(KEY_DOUBLE_TAP_SEC, d.doubleTapSeekSec),
            autoBackToListOnEnd = prefs.getBoolean(KEY_AUTO_BACK, d.autoBackToListOnEnd),
            backgroundPlayEnabled = prefs.getBoolean(KEY_BG_PLAY, d.backgroundPlayEnabled),
            pipEnabled = prefs.getBoolean(KEY_PIP_ENABLED, d.pipEnabled),
            showShortcutsBar = prefs.getBoolean(KEY_SHOW_SHORTCUTS, d.showShortcutsBar),
            fastSeeking = prefs.getBoolean(KEY_FAST_SEEK, d.fastSeeking),
            autoFallbackHwPlus = prefs.getBoolean(KEY_AUTO_HW_PLUS, d.autoFallbackHwPlus),
            volumeBoostEnabled = prefs.getBoolean(KEY_VOL_BOOST, d.volumeBoostEnabled),
            pauseOnHeadsetDisconnect = prefs.getBoolean(KEY_HEADSET_PAUSE, d.pauseOnHeadsetDisconnect),
            fadeOnStart = prefs.getBoolean(KEY_FADE_START, d.fadeOnStart),
            defaultAudioDelayMs = prefs.getLong(KEY_AUDIO_DELAY, d.defaultAudioDelayMs),
            stereoMode = stereo,
            subtitleSizeSp = prefs.getFloat(KEY_SUB_SIZE, d.subtitleSizeSp),
            subtitleBgEnabled = prefs.getBoolean(KEY_SUB_BG, d.subtitleBgEnabled),
            subtitleColorHex = prefs.getLong(KEY_SUB_COLOR, d.subtitleColorHex),
            subtitleDelayMs = prefs.getLong(KEY_SUB_DELAY, d.subtitleDelayMs),
            enabledShortcuts = shortcuts,
            bookmarksByUri = bookmarks,
            eqEnabled = prefs.getBoolean(KEY_EQ_ENABLED, d.eqEnabled),
            eqPresetName = prefs.getString(KEY_EQ_PRESET, d.eqPresetName) ?: d.eqPresetName,
            eqBandLevelsMb = eqBands
        )
    }

    companion object {
        private const val PREFS_NAME = "vreniq_mx_player_settings"
        private const val KEY_ACCENT = "accent"
        private const val KEY_SHOW_HISTORY = "show_history"
        private const val KEY_SHOW_NEW = "show_new"
        private const val KEY_NEW_DAYS = "new_days"
        private const val KEY_SHOW_FAB = "show_fab"
        private const val KEY_SHOW_LAST = "show_last"
        private const val KEY_SHOW_HIDDEN = "show_hidden"
        private const val KEY_DEFAULT_SPEED = "default_speed"
        private const val KEY_DOUBLE_TAP_SEC = "double_tap_sec"
        private const val KEY_AUTO_BACK = "auto_back"
        private const val KEY_BG_PLAY = "bg_play"
        private const val KEY_PIP_ENABLED = "pip_enabled"
        private const val KEY_SHOW_SHORTCUTS = "show_shortcuts"
        private const val KEY_FAST_SEEK = "fast_seek"
        private const val KEY_AUTO_HW_PLUS = "auto_hw_plus"
        private const val KEY_VOL_BOOST = "vol_boost"
        private const val KEY_HEADSET_PAUSE = "headset_pause"
        private const val KEY_FADE_START = "fade_start"
        private const val KEY_AUDIO_DELAY = "audio_delay"
        private const val KEY_STEREO_MODE = "stereo_mode"
        private const val KEY_SUB_SIZE = "sub_size"
        private const val KEY_SUB_BG = "sub_bg"
        private const val KEY_SUB_COLOR = "sub_color"
        private const val KEY_SUB_DELAY = "sub_delay"
        private const val KEY_SHORTCUTS = "shortcuts"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_EQ_BANDS = "eq_bands"
    }
}
