package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.StereoAudioMode
import com.example.data.VideoHistoryState
import com.example.data.VideoPlayerAccent
import com.example.data.VideoPlayerSettings
import com.example.data.VideoResumeMode
import com.example.ui.theme.MonoTimecodeStyle

private enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    LIST("List"),
    PLAYER("Player"),
    DECODER("Decoder"),
    AUDIO("Audio"),
    SUBTITLE("Subtitle"),
    THEME("App Theme"),
    GENERAL("General")
}

/**
 * Full-screen dark MX Player-style Settings hierarchy (01:06–01:45 in reference video).
 */
@Composable
fun VideoPlayerSettingsScreen(
    settings: VideoPlayerSettings,
    historyState: VideoHistoryState,
    decoderMode: PlayerDecoderMode,
    resizeMode: PlayerResizeMode,
    onUpdateSettings: ((VideoPlayerSettings) -> VideoPlayerSettings) -> Unit,
    onResumeModeChange: (VideoResumeMode) -> Unit,
    onDecoderChange: (PlayerDecoderMode) -> Unit,
    onResizeChange: (PlayerResizeMode) -> Unit,
    onClearHistory: () -> Unit,
    onClearBookmarks: () -> Unit,
    onResetAllSettings: () -> Unit,
    onBack: () -> Unit
) {
    var page by remember { mutableStateOf(SettingsPage.ROOT) }
    val accent = settings.accent.color

    BackHandler {
        if (page != SettingsPage.ROOT) page = SettingsPage.ROOT else onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C10))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (page != SettingsPage.ROOT) page = SettingsPage.ROOT else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
            }
            Text(
                text = page.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        when (page) {
            SettingsPage.ROOT -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)
            ) {
                SettingsCategoryRow(Icons.AutoMirrored.Rounded.FormatListBulleted, "List", "Local history, NEW tag, folders & FAB", accent) { page = SettingsPage.LIST }
                SettingsCategoryRow(Icons.Rounded.PlayCircleOutline, "Player", "Resume mode, speed, background play & PiP", accent) { page = SettingsPage.PLAYER }
                SettingsCategoryRow(Icons.Rounded.Memory, "Decoder", "HW / HW+ / SW decoder & fallback", accent) { page = SettingsPage.DECODER }
                SettingsCategoryRow(Icons.Rounded.Audiotrack, "Audio", "Volume boost, stereo mode, delay & headset", accent) { page = SettingsPage.AUDIO }
                SettingsCategoryRow(Icons.Rounded.ClosedCaption, "Subtitle", "Text size, background box & color", accent) { page = SettingsPage.SUBTITLE }
                SettingsCategoryRow(Icons.Rounded.Palette, "App Theme", "Accent color: ${settings.accent.label}", accent) { page = SettingsPage.THEME }
                SettingsCategoryRow(Icons.Rounded.Tune, "General", "Clear watch history, bookmarks & reset", accent) { page = SettingsPage.GENERAL }
            }

            SettingsPage.LIST -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsToggleRow("Show local playback history", "Recent watched thumbnails strip at top", settings.showLocalHistory, accent) { v ->
                    onUpdateSettings { it.copy(showLocalHistory = v) }
                }
                SettingsToggleRow("Last media badge", "Highlight last played video & folder", settings.showLastPlayedBadge, accent) { v ->
                    onUpdateSettings { it.copy(showLastPlayedBadge = v) }
                }
                SettingsToggleRow("Floating play button", "Quick cyan play FAB on bottom-right", settings.showFloatingPlayBtn, accent) { v ->
                    onUpdateSettings { it.copy(showFloatingPlayBtn = v) }
                }
                SettingsToggleRow("Tag recent videos as NEW", "Show coral NEW pill on fresh videos", settings.showNewBadge, accent) { v ->
                    onUpdateSettings { it.copy(showNewBadge = v) }
                }
                Text("NEW badge period (days)", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 7, 14).forEach { days ->
                        FilterChip(
                            selected = settings.newBadgeDays == days,
                            onClick = { onUpdateSettings { it.copy(newBadgeDays = days) } },
                            label = { Text("${days}d") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.Black, labelColor = Color.White)
                        )
                    }
                }
                SettingsToggleRow("Show hidden folders/files", "Include dotfiles & hidden media", settings.showHiddenFiles, accent) { v ->
                    onUpdateSettings { it.copy(showHiddenFiles = v) }
                }
            }

            SettingsPage.PLAYER -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Resume playback", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoResumeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = historyState.resumeMode == mode,
                            onClick = { onResumeModeChange(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.Black, labelColor = Color.White)
                        )
                    }
                }
                Text(historyState.resumeMode.desc, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)

                Text("Default screen fit", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerResizeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = resizeMode == mode,
                            onClick = { onResizeChange(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.Black, labelColor = Color.White)
                        )
                    }
                }

                Text("Default playback speed (${"%.2f".format(settings.defaultPlaybackSpeed)}×)", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = settings.defaultPlaybackSpeed,
                    onValueChange = { v -> onUpdateSettings { it.copy(defaultPlaybackSpeed = kotlin.math.round(v * 20f) / 20f) } },
                    valueRange = 0.5f..2.5f,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.2f))
                )

                Text("Double-tap seek seconds", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { sec ->
                        FilterChip(
                            selected = settings.doubleTapSeekSec == sec,
                            onClick = { onUpdateSettings { it.copy(doubleTapSeekSec = sec) } },
                            label = { Text("${sec}s") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.Black, labelColor = Color.White)
                        )
                    }
                }

                SettingsToggleRow("Background play (audio)", "Keep playing audio when minimizing app", settings.backgroundPlayEnabled, accent) { v ->
                    onUpdateSettings { it.copy(backgroundPlayEnabled = v) }
                }
                SettingsToggleRow("Picture-in-Picture (PiP)", "Allow floating pop-up video window", settings.pipEnabled, accent) { v ->
                    onUpdateSettings { it.copy(pipEnabled = v) }
                }
                SettingsToggleRow("Back to list when finished", "Return to folder after movie ends", settings.autoBackToListOnEnd, accent) { v ->
                    onUpdateSettings { it.copy(autoBackToListOnEnd = v) }
                }
                SettingsToggleRow("Show shortcuts bar", "Quick floating icons row in player", settings.showShortcutsBar, accent) { v ->
                    onUpdateSettings { it.copy(showShortcutsBar = v) }
                }
            }

            SettingsPage.DECODER -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Default decoder", color = Color.White, style = MaterialTheme.typography.titleSmall)
                PlayerDecoderMode.entries.forEach { mode ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (decoderMode == mode) accent.copy(alpha = 0.16f) else Color(0xFF141820),
                        border = BorderStroke(1.dp, if (decoderMode == mode) accent else Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onDecoderChange(mode) }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${mode.badge} decoder", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(mode.desc, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                            }
                            if (decoderMode == mode) Icon(Icons.Rounded.Check, null, tint = accent)
                        }
                    }
                }
                SettingsToggleRow("Try HW+ if HW fails", "Automatically switch to HW+ on decode error", settings.autoFallbackHwPlus, accent) { v ->
                    onUpdateSettings { it.copy(autoFallbackHwPlus = v) }
                }
            }

            SettingsPage.AUDIO -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsToggleRow("Volume boost up to 200%", "Enable LoudnessEnhancer gain slider", settings.volumeBoostEnabled, accent) { v ->
                    onUpdateSettings { it.copy(volumeBoostEnabled = v) }
                }
                SettingsToggleRow("Pause on headset disconnect", "Auto-pause when Bluetooth/wired unplugged", settings.pauseOnHeadsetDisconnect, accent) { v ->
                    onUpdateSettings { it.copy(pauseOnHeadsetDisconnect = v) }
                }
                SettingsToggleRow("Fade in on start", "Smooth volume ramp when resuming playback", settings.fadeOnStart, accent) { v ->
                    onUpdateSettings { it.copy(fadeOnStart = v) }
                }
                Text("Default stereo mode", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StereoAudioMode.entries.forEach { m ->
                        FilterChip(
                            selected = settings.stereoMode == m,
                            onClick = { onUpdateSettings { it.copy(stereoMode = m) } },
                            label = { Text(m.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.Black, labelColor = Color.White)
                        )
                    }
                }
                Text("Default audio delay (${"%.2f".format(settings.defaultAudioDelayMs / 1000f)}s)", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { onUpdateSettings { it.copy(defaultAudioDelayMs = (it.defaultAudioDelayMs - 50L).coerceAtLeast(-2000L)) } }) { Text("−", color = Color.White) }
                    Text("${"%.2f".format(settings.defaultAudioDelayMs / 1000f)}s", style = MonoTimecodeStyle, color = accent)
                    OutlinedButton(onClick = { onUpdateSettings { it.copy(defaultAudioDelayMs = (it.defaultAudioDelayMs + 50L).coerceAtMost(2000L)) } }) { Text("+", color = Color.White) }
                }
            }

            SettingsPage.SUBTITLE -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Subtitle text size (${settings.subtitleSizeSp.toInt()} sp)", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(14f to "Small", 18f to "Medium", 22f to "Large", 26f to "XL").forEach { (sz, lbl) ->
                        FilterChip(
                            selected = settings.subtitleSizeSp == sz,
                            onClick = { onUpdateSettings { it.copy(subtitleSizeSp = sz) } },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.Black, labelColor = Color.White)
                        )
                    }
                }
                SettingsToggleRow("Background box", "Show translucent dark box behind subtitles", settings.subtitleBgEnabled, accent) { v ->
                    onUpdateSettings { it.copy(subtitleBgEnabled = v) }
                }
                Text("Subtitle text color", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(0xFFFFFFFFL, 0xFFFFEB3BL, 0xFF00E5FFL, 0xFF69F0AEL, 0xFFFF80ABL).forEach { colHex ->
                        val selected = settings.subtitleColorHex == colHex
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(colHex))
                                .border(if (selected) 3.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.3f), CircleShape)
                                .clickable { onUpdateSettings { it.copy(subtitleColorHex = colHex) } }
                        )
                    }
                }
            }

            SettingsPage.THEME -> Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Classic Accent Themes", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Pick your signature video player accent color — updates instantly across folders, badges, progress bars, and controls.", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(VideoPlayerAccent.entries) { item ->
                        val sel = settings.accent == item
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUpdateSettings { it.copy(accent = item) } }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(item.color)
                                    .border(if (sel) 3.dp else 0.dp, Color.White, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (sel) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(26.dp))
                            }
                            Text(item.label, color = if (sel) item.color else Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            SettingsPage.GENERAL -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onClearHistory,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Watch History (${historyState.records.size})", color = Color.White)
                }
                OutlinedButton(
                    onClick = onClearBookmarks,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Clear All Bookmarks", color = Color.White)
                }
                OutlinedButton(
                    onClick = onResetAllSettings,
                    border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.RestartAlt, null, tint = Color(0xFFFF5252), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Player Settings to Defaults", color = Color(0xFFFF5252))
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = Color.White.copy(alpha = 0.58f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, color = Color.White.copy(alpha = 0.56f), style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
        )
    }
}
