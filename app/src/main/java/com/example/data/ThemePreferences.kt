package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vreniqDataStore: DataStore<Preferences> by preferencesDataStore(name = "vreniq_prefs")

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultResolution: String = "1080p",
    val defaultFps: Int = 30,
    val defaultBitrateMbps: Int = 16,
    val autoSyncWhenSignedIn: Boolean = true,
    val cameraWatermark: Boolean = false,
    val onboardingSeen: Boolean = false
)

class ThemePreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_RESOLUTION = stringPreferencesKey("default_resolution")
        val DEFAULT_FPS = intPreferencesKey("default_fps")
        val DEFAULT_BITRATE_MBPS = intPreferencesKey("default_bitrate_mbps")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val CAMERA_WATERMARK = booleanPreferencesKey("camera_watermark")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
    }

    val prefsFlow: Flow<UserPrefs> = context.vreniqDataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val mode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
        UserPrefs(
            themeMode = mode,
            defaultResolution = prefs[Keys.DEFAULT_RESOLUTION] ?: "1080p",
            defaultFps = prefs[Keys.DEFAULT_FPS] ?: 30,
            defaultBitrateMbps = prefs[Keys.DEFAULT_BITRATE_MBPS] ?: 16,
            autoSyncWhenSignedIn = prefs[Keys.AUTO_SYNC] ?: true,
            cameraWatermark = prefs[Keys.CAMERA_WATERMARK] ?: false,
            onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vreniqDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultExport(resolution: String, fps: Int, bitrateMbps: Int) {
        context.vreniqDataStore.edit {
            it[Keys.DEFAULT_RESOLUTION] = resolution
            it[Keys.DEFAULT_FPS] = fps
            it[Keys.DEFAULT_BITRATE_MBPS] = bitrateMbps
        }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        context.vreniqDataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun setCameraWatermark(enabled: Boolean) {
        context.vreniqDataStore.edit { it[Keys.CAMERA_WATERMARK] = enabled }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        context.vreniqDataStore.edit { it[Keys.ONBOARDING_SEEN] = seen }
    }
}
