package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerLoopMode
import com.example.data.PlayerShortcut
import com.example.data.StereoAudioMode
import com.example.data.VideoPlayerSettings
import com.example.ui.components.formatPlayerTimecode
import com.example.ui.theme.MonoTimecodeStyle
import kotlin.math.roundToInt

/**
 * MX Player-style compact horizontal inline speed slider bar (00:41–00:46 in reference video).
 */
@Composable
fun InlineSpeedSliderBar(
    speed: Float,
    accent: Color,
    onSpeedChange: (Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xD910141C),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Speed  ${"%.2f".format(speed)}×",
                    color = accent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(0.5f, 1f, 1.5f, 2f, 3f, 4f).forEach { tick ->
                        val active = kotlin.math.abs(speed - tick) < 0.05f
                        Text(
                            text = "${if (tick % 1f == 0f) tick.toInt() else tick}×",
                            color = if (active) accent else Color.White.copy(alpha = 0.6f),
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSpeedChange(tick) }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, "Close speed bar", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { onSpeedChange(((speed - 0.1f) * 10f).roundToInt() / 10f) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Rounded.Remove, "Slower", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Slider(
                    value = speed.coerceIn(0.25f, 4f),
                    onValueChange = { v -> onSpeedChange((v * 20f).roundToInt() / 20f) },
                    valueRange = 0.25f..4f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.weight(1f).height(24.dp)
                )
                IconButton(
                    onClick = { onSpeedChange(((speed + 0.1f) * 10f).roundToInt() / 10f) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Rounded.Add, "Faster", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/**
 * MX Player-style right-side Audio Track / Stereo Mode / Volume Boost / Sync drawer (00:53–00:57).
 */
@Composable
fun AudioTrackSidePanel(
    audioTracks: List<Pair<String, String>>,
    selectedIndex: Int,
    audioDisabled: Boolean,
    audioBoostDb: Float,
    stereoMode: StereoAudioMode,
    audioDelayMs: Long,
    accent: Color,
    onSelectTrack: (Int) -> Unit,
    onToggleDisable: (Boolean) -> Unit,
    onOpenExternal: () -> Unit,
    onBoostChange: (Float) -> Unit,
    onStereoModeChange: (StereoAudioMode) -> Unit,
    onAudioDelayChange: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            color = Color(0xF010141C),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(300.dp)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Audio Track", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                    }
                }

                if (audioTracks.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = !audioDisabled,
                            onClick = { onToggleDisable(false) },
                            colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color.White.copy(alpha = 0.6f))
                        )
                        Text("Audio track #1 (Default)", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    audioTracks.forEachIndexed { idx, (label, details) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectTrack(idx) }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = !audioDisabled && selectedIndex == idx,
                                onClick = { onSelectTrack(idx) },
                                colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color.White.copy(alpha = 0.6f))
                            )
                            Column {
                                Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (details.isNotBlank()) {
                                    Text(details, color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleDisable(true) }
                ) {
                    RadioButton(
                        selected = audioDisabled,
                        onClick = { onToggleDisable(true) },
                        colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color.White.copy(alpha = 0.6f))
                    )
                    Text("Disable", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                }

                OutlinedButton(
                    onClick = onOpenExternal,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Audio File", color = Color.White)
                }

                // Volume Boost 100% -> 200%
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Volume Boost", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        Text("${100 + (audioBoostDb * 8.33f).roundToInt()}%", color = accent, style = MonoTimecodeStyle)
                    }
                    Slider(
                        value = audioBoostDb,
                        onValueChange = onBoostChange,
                        valueRange = 0f..12f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.25f))
                    )
                }

                // Stereo mode
                Text("Stereo Mode", color = Color.White, style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StereoAudioMode.entries.forEach { mode ->
                        FilterChip(
                            selected = stereoMode == mode,
                            onClick = { onStereoModeChange(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent,
                                selectedLabelColor = Color.Black,
                                labelColor = Color.White.copy(alpha = 0.85f)
                            )
                        )
                    }
                }

                // Synchronization (Audio Delay)
                Text("Synchronization", color = Color.White, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { onAudioDelayChange(audioDelayMs - 50L) }, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))) {
                        Text("−", color = Color.White, fontSize = 18.sp)
                    }
                    Text(
                        text = "${"%.2f".format(audioDelayMs / 1000f)}s",
                        style = MonoTimecodeStyle,
                        color = accent
                    )
                    OutlinedButton(onClick = { onAudioDelayChange(audioDelayMs + 50L) }, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))) {
                        Text("+", color = Color.White, fontSize = 18.sp)
                    }
                }
            }
        }
    }
}

/**
 * MX Player-style right-side Subtitles drawer with size, background, and .SRT/.VTT loader.
 */
@Composable
fun SubtitleSidePanel(
    subtitleTracks: List<Pair<String, String>>,
    selectedIndex: Int,
    subtitlesDisabled: Boolean,
    settings: VideoPlayerSettings,
    accent: Color,
    onSelectTrack: (Int) -> Unit,
    onToggleDisable: (Boolean) -> Unit,
    onOpenExternal: () -> Unit,
    onUpdateSettings: ((VideoPlayerSettings) -> VideoPlayerSettings) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            color = Color(0xF010141C),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(300.dp)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Subtitles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                    }
                }
                if (subtitleTracks.isEmpty()) {
                    Text("No embedded subtitles. Load an external .SRT or .VTT file below.", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
                } else {
                    subtitleTracks.forEachIndexed { idx, (label, details) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onSelectTrack(idx) }
                        ) {
                            RadioButton(
                                selected = !subtitlesDisabled && selectedIndex == idx,
                                onClick = { onSelectTrack(idx) },
                                colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color.White.copy(alpha = 0.6f))
                            )
                            Column {
                                Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (details.isNotBlank()) Text(details, color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onToggleDisable(true) }
                ) {
                    RadioButton(
                        selected = subtitlesDisabled,
                        onClick = { onToggleDisable(true) },
                        colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color.White.copy(alpha = 0.6f))
                    )
                    Text("Disable / Hide", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = onOpenExternal,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ClosedCaption, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open .SRT / .VTT", fontWeight = FontWeight.Bold)
                }
                Text("Text Size (${settings.subtitleSizeSp.toInt()} sp)", color = Color.White, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(14f to "S", 18f to "M", 22f to "L", 26f to "XL").forEach { (sz, lbl) ->
                        FilterChip(
                            selected = settings.subtitleSizeSp == sz,
                            onClick = { onUpdateSettings { it.copy(subtitleSizeSp = sz) } },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.Black, labelColor = Color.White)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Background Box", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = settings.subtitleBgEnabled,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(subtitleBgEnabled = checked) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
                    )
                }
            }
        }
    }
}

/**
 * MX Player-style 5-Band Equalizer Sheet (00:13 in reference video).
 */
val VideoEqPresets: Map<String, List<Int>> = linkedMapOf(
    "Flat" to listOf(0, 0, 0, 0, 0),
    "Classical" to listOf(400, 200, -100, 300, 450),
    "Dance" to listOf(600, 100, 250, 0, 500),
    "Bass" to listOf(900, 550, 0, -100, -100),
    "Rock" to listOf(500, 250, -150, 350, 600),
    "Vocal" to listOf(-250, 100, 600, 500, 100)
)

@Composable
fun VideoEqBottomPanel(
    enabled: Boolean,
    presetName: String,
    bandLevelsMb: List<Int>,
    accent: Color,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (String, List<Int>) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val freqLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    val safeBands = if (bandLevelsMb.size >= 5) bandLevelsMb.take(5) else listOf(0, 0, 0, 0, 0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = Color(0xF5121620),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Equalizer, null, tint = accent)
                        Text("Equalizer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(
                            checked = enabled,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Close, "Close EQ", tint = Color.White)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VideoEqPresets.forEach { (name, bands) ->
                        FilterChip(
                            selected = presetName == name,
                            onClick = { onSelectPreset(name, bands) },
                            label = { Text(name, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent,
                                selectedLabelColor = Color.Black,
                                labelColor = Color.White.copy(alpha = 0.85f)
                            )
                        )
                    }
                }
                safeBands.forEachIndexed { idx, levelMb ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(freqLabels[idx], color = Color.White.copy(alpha = 0.8f), style = MonoTimecodeStyle, modifier = Modifier.width(48.dp))
                        Slider(
                            value = levelMb.toFloat(),
                            onValueChange = { onBandChange(idx, it.roundToInt()) },
                            valueRange = -1200f..1200f,
                            enabled = enabled,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                        Text(
                            "${if (levelMb >= 0) "+" else ""}${levelMb / 100}dB",
                            color = if (enabled) accent else Color.White.copy(alpha = 0.4f),
                            style = MonoTimecodeStyle,
                            modifier = Modifier.width(44.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

/**
 * MX Player-style clean Decoder Radio Dialog (00:51 in reference video).
 */
@Composable
fun DecoderSelectDialog(
    current: PlayerDecoderMode,
    accent: Color,
    onSelect: (PlayerDecoderMode) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF151A24),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .width(310.dp)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Select decoder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 6.dp))
                PlayerDecoderMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(mode) }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = current == mode,
                            onClick = { onSelect(mode) },
                            colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color.White.copy(alpha = 0.6f))
                        )
                        Column {
                            Text("${mode.badge} decoder", color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(mode.desc, color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

private data class GridToolItem(
    val label: String,
    val icon: ImageVector,
    val active: Boolean = false,
    val onClick: () -> Unit
)

/**
 * MX Player-style right-side Grid Menu (00:59), Customize Shortcuts (01:01), and More submenu (01:04).
 */
@Composable
fun MoreOptionsSideGrid(
    settings: VideoPlayerSettings,
    nightMode: Boolean,
    mirrorH: Boolean,
    flipV: Boolean,
    hasBookmarkHere: Boolean,
    accent: Color,
    onOpenQueue: () -> Unit,
    onCycleResize: () -> Unit,
    onToggleBookmark: () -> Unit,
    onEditVideo: () -> Unit,
    onToggleNightMode: () -> Unit,
    onOpenEq: () -> Unit,
    onShowInfo: () -> Unit,
    onEnterPip: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleFlipV: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenSettings: () -> Unit,
    onResetAll: () -> Unit,
    onToggleShortcutsBar: (Boolean) -> Unit,
    onToggleShortcutItem: (PlayerShortcut) -> Unit,
    onDismiss: () -> Unit
) {
    var subPage by remember { mutableStateOf("ROOT") } // ROOT, SHORTCUTS, MORE

    val gridItems = listOf(
        GridToolItem("Queue", Icons.AutoMirrored.Rounded.PlaylistPlay, onClick = onOpenQueue),
        GridToolItem("Aspect", Icons.Rounded.AspectRatio, onClick = onCycleResize),
        GridToolItem("Bookmark", if (hasBookmarkHere) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd, active = hasBookmarkHere, onClick = onToggleBookmark),
        GridToolItem("Edit", Icons.Rounded.Edit, onClick = onEditVideo),
        GridToolItem("Night", Icons.Rounded.DarkMode, active = nightMode, onClick = onToggleNightMode),
        GridToolItem("Equalizer", Icons.Rounded.Equalizer, active = settings.eqEnabled, onClick = onOpenEq),
        GridToolItem("PiP Mode", Icons.Rounded.PictureInPictureAlt, onClick = onEnterPip),
        GridToolItem("Sleep", Icons.Rounded.Bedtime, onClick = onCycleSleepTimer),
        GridToolItem("Mirror", Icons.Rounded.Flip, active = mirrorH, onClick = onToggleMirror),
        GridToolItem("Flip V", Icons.Rounded.ScreenRotation, active = flipV, onClick = onToggleFlipV),
        GridToolItem("Info", Icons.Rounded.Info, onClick = onShowInfo),
        GridToolItem("More", Icons.Rounded.MoreHoriz, onClick = { subPage = "MORE" })
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            color = Color(0xF210141C),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(310.dp)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (subPage) {
                    "ROOT" -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(gridItems) { item ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = item.onClick)
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = if (item.active) accent else Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = item.label,
                                        color = if (item.active) accent else Color.White.copy(alpha = 0.85f),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.06f)) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Shortcuts Row", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = settings.showShortcutsBar,
                                        onCheckedChange = onToggleShortcutsBar,
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { subPage = "SHORTCUTS" }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Customize Shortcuts", color = accent, style = MaterialTheme.typography.labelLarge)
                                    Icon(Icons.Rounded.ChevronRight, null, tint = accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    "SHORTCUTS" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { subPage = "ROOT" }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                            }
                            Text("Shortcuts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            PlayerShortcut.entries.forEach { sc ->
                                val checked = settings.enabledShortcuts.contains(sc)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleShortcutItem(sc) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleShortcutItem(sc) },
                                        colors = CheckboxDefaults.colors(checkedColor = accent, checkmarkColor = Color.Black, uncheckedColor = Color.White.copy(alpha = 0.6f))
                                    )
                                    Text(sc.label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    "MORE" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { subPage = "ROOT" }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                            }
                            Text("More", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        MoreMenuRow(Icons.Rounded.Settings, "Player Settings", onClick = onOpenSettings)
                        MoreMenuRow(Icons.Rounded.Lock, "Lock Screen Controls", onClick = onToggleLock)
                        MoreMenuRow(Icons.Rounded.RestartAlt, "Reset Display / Speed / Audio", onClick = onResetAll)
                        MoreMenuRow(Icons.Rounded.CameraAlt, "Customize Shortcuts", onClick = { subPage = "SHORTCUTS" })
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreMenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * MX Player-style Playing Queue Side Drawer.
 */
@Composable
fun PlayingQueueSidePanel(
    queueTitles: List<String>,
    currentIndex: Int,
    accent: Color,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            color = Color(0xF210141C),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(300.dp)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Playing Queue (${queueTitles.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(queueTitles) { idx, title ->
                        val active = idx == currentIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onSelectIndex(idx) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (active) Icon(Icons.Rounded.PlayArrow, null, tint = accent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = title,
                                    color = if (active) accent else Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * MX Player-style Bookmark Strip shown inside More/Info or quick jumps.
 */
@Composable
fun InlineBookmarkJumpRow(
    bookmarksMs: List<Long>,
    accent: Color,
    onJump: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (bookmarksMs.isEmpty()) return
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        bookmarksMs.forEach { ms ->
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = accent.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                modifier = Modifier.clip(RoundedCornerShape(99.dp)).clickable { onJump(ms) }
            ) {
                Text(
                    "★ ${formatPlayerTimecode(ms)}",
                    color = Color.White,
                    style = MonoTimecodeStyle,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
