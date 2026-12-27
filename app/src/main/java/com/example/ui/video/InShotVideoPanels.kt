package com.example.ui.video

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.ClipAnimationPreset
import com.example.data.ColorAdjustments
import com.example.data.ExportConfig
import com.example.data.SpeedCurvePreset
import com.example.data.TransitionType
import com.example.data.VideoClip
import com.example.data.VideoFxPreset
import com.example.media.ColorGradingEngine
import com.example.ui.components.SpeedCurveGraph
import com.example.ui.components.StudioSliderRow
import kotlin.math.roundToInt

// Unified sleek matte-dark + crisp white Video Editor palette (no loud yellow)
val InShotYellow = Color(0xFFFFFFFF)
val InShotAmber = Color(0xFFD0D4DE)
val InShotCoral = Color(0xFFFF3B5C)
val InShotDarkBg = Color(0xFF0E0F13)
val InShotPanelBg = Color(0xFF14161C)
val InShotCardBg = Color(0xFF20232C)

@Composable
fun InShotEffectPickerPanel(
    activeFx: VideoFxPreset,
    intensity: Float,
    isPlaying: Boolean = false,
    onSelectFx: (VideoFxPreset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onReplayFx: () -> Unit = {}
) {
    val categories = remember { listOf("Basic", "Glitch", "Vibrate", "Shake", "Twist", "Fade", "Atmos") }
    var activeCat by remember {
        mutableStateOf(if (activeFx == VideoFxPreset.NONE) "Basic" else activeFx.category)
    }
    val fxInCat = remember(activeCat) {
        val list = VideoFxPreset.entries.filter { it != VideoFxPreset.NONE && it.category == activeCat }
        listOf(VideoFxPreset.NONE) + list
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InShotPanelBg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
            items(categories) { cat ->
                val selected = activeCat == cat
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (selected) InShotYellow else InShotCardBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { activeCat = cat }
                ) {
                    Text(
                        text = cat,
                        color = if (selected) Color.Black else Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                }
            }
            if (activeFx != VideoFxPreset.NONE) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color(0xFF9C4DFF).copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, Color(0xFFC084FC)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onReplayFx)
                        .testTag("fx_replay_btn")
                ) {
                    Text(
                        text = if (isPlaying) "● Live" else "↻ Replay",
                        color = Color(0xFFE9D5FF),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(fxInCat, key = { it.name }) { fx ->
                val isSelected = activeFx == fx
                val grad = fxCardGradient(fx)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .width(62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectFx(fx) }
                        .testTag("inshot_fx_${fx.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(grad))
                            .border(
                                if (isSelected) 2.5.dp else 1.dp,
                                if (isSelected) InShotYellow else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (fx == VideoFxPreset.NONE) {
                            Icon(Icons.Rounded.Block, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(22.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(20.dp))
                        }
                    }
                    Text(
                        text = fx.label,
                        color = if (isSelected) InShotYellow else Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (activeFx != VideoFxPreset.NONE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "VALUE",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = intensity,
                    onValueChange = onIntensityChange,
                    valueRange = 0.15f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = InShotYellow,
                        activeTrackColor = InShotYellow,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${(intensity * 100).roundToInt()}%",
                    color = InShotYellow,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun fxCardGradient(fx: VideoFxPreset): List<Color> = when (fx) {
    VideoFxPreset.NONE -> listOf(Color(0xFF23262E), Color(0xFF181A20))
    VideoFxPreset.GLITCH, VideoFxPreset.RGB_SPLIT -> listOf(Color(0xFF00D4FF), Color(0xFFFF006E))
    VideoFxPreset.VHS, VideoFxPreset.TV_NOISE -> listOf(Color(0xFF424752), Color(0xFF1C1F26))
    VideoFxPreset.FLASH_BEAT, VideoFxPreset.STROBE -> listOf(Color(0xFFFFD600), Color(0xFFFF6D00))
    VideoFxPreset.FLICKER, VideoFxPreset.FLIP_FX -> listOf(Color(0xFF5C6BC0), Color(0xFF283593))
    VideoFxPreset.SHAKE, VideoFxPreset.BASS_SHAKE -> listOf(Color(0xFFE91E63), Color(0xFF880E4F))
    VideoFxPreset.ZOOM_BEAT, VideoFxPreset.SLOW_ZOOM, VideoFxPreset.JUMP_ZOOM, VideoFxPreset.ZOOM_OUT ->
        listOf(Color(0xFF00BFA5), Color(0xFF004D40))
    VideoFxPreset.TREMBLE, VideoFxPreset.THRILL, VideoFxPreset.WHIRL -> listOf(Color(0xFFFF5722), Color(0xFF3E2723))
    VideoFxPreset.WARP, VideoFxPreset.SOUL, VideoFxPreset.TILT_X, VideoFxPreset.TILT_Y ->
        listOf(Color(0xFF7E57C2), Color(0xFF311B92))
    VideoFxPreset.FADE_WHITE -> listOf(Color(0xFFE0E0E0), Color(0xFF9E9E9E))
    VideoFxPreset.FADE_BLACK -> listOf(Color(0xFF2B2B2B), Color(0xFF050505))
    VideoFxPreset.MOSAIC_BLUR, VideoFxPreset.PRISM_BLUR -> listOf(Color(0xFF26C6DA), Color(0xFFAB47BC))
    VideoFxPreset.BW_POP -> listOf(Color(0xFF757575), Color(0xFF212121))
    VideoFxPreset.FILM_GRAIN, VideoFxPreset.LIGHT_LEAK -> listOf(Color(0xFFFF8F00), Color(0xFF5D4037))
    VideoFxPreset.SNOW -> listOf(Color(0xFF64B5F6), Color(0xFF1E3A5F))
    VideoFxPreset.CONFETTI -> listOf(Color(0xFFFF4081), Color(0xFFFFD600))
}

@Composable
fun InShotAnimationPanel(
    clip: VideoClip?,
    onUpdateClipAnimation: (String, ClipAnimationPreset?, ClipAnimationPreset?, ClipAnimationPreset?, ClipAnimationPreset?, Long?) -> Unit
) {
    var modeTab by remember { mutableStateOf("IN") }
    val tabs = listOf("IN", "OUT", "COMBO", "LOOP")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InShotPanelBg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (clip == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Select a video clip on the timeline to animate it", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
            }
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { t ->
                val selected = modeTab == t
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (selected) InShotYellow else InShotCardBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { modeTab = t }
                ) {
                    Text(
                        text = t,
                        color = if (selected) Color.Black else Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        val options = remember(modeTab) {
            when (modeTab) {
                "IN", "OUT" -> listOf(ClipAnimationPreset.NONE) + ClipAnimationPreset.entries.filter { it.group == "IN_OUT" }
                "COMBO" -> listOf(ClipAnimationPreset.NONE) + ClipAnimationPreset.entries.filter { it.group == "COMBO" }
                else -> listOf(ClipAnimationPreset.NONE) + ClipAnimationPreset.entries.filter { it.group == "LOOP" }
            }
        }
        val activePreset = when (modeTab) {
            "IN" -> clip.inAnimation
            "OUT" -> clip.outAnimation
            "COMBO" -> clip.comboAnimation
            else -> clip.loopAnimation
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options, key = { it.name }) { preset ->
                val isSelected = activePreset == preset
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) InShotYellow.copy(alpha = 0.16f) else InShotCardBg,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) InShotYellow else Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            when (modeTab) {
                                "IN" -> onUpdateClipAnimation(clip.id, preset, null, null, null, null)
                                "OUT" -> onUpdateClipAnimation(clip.id, null, preset, null, null, null)
                                "COMBO" -> onUpdateClipAnimation(clip.id, null, null, preset, null, null)
                                else -> onUpdateClipAnimation(clip.id, null, null, null, preset, null)
                            }
                        }
                        .testTag("inshot_anim_${modeTab.lowercase()}_${preset.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (preset == ClipAnimationPreset.NONE) {
                            Icon(Icons.Rounded.Block, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = if (isSelected) InShotYellow else Color.White.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = preset.label,
                            color = if (isSelected) InShotYellow else Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val durSec = clip.animDurationMs / 1000f
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Duration", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
            Slider(
                value = durSec.coerceIn(0.2f, 3f),
                onValueChange = { v ->
                    onUpdateClipAnimation(clip.id, null, null, null, null, (v * 1000f).toLong())
                },
                valueRange = 0.2f..3f,
                colors = SliderDefaults.colors(
                    thumbColor = InShotYellow,
                    activeTrackColor = InShotYellow,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier.weight(1f)
            )
            Text("${"%.1f".format(durSec)}s", color = InShotYellow, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun InShotTransitionPanel(
    clipId: String,
    initialType: TransitionType,
    initialDurationMs: Long,
    onApply: (String, TransitionType, Long) -> Unit,
    onApplyAll: (TransitionType, Long) -> Unit,
    onCancel: () -> Unit
) {
    var selectedType by remember(clipId, initialType) { mutableStateOf(initialType) }
    var durationSec by remember(clipId, initialDurationMs) {
        mutableFloatStateOf((initialDurationMs / 1000f).coerceIn(0.2f, 4.0f))
    }
    val categories = remember { listOf("All", "Basic", "Super", "Film", "Glitch", "3D", "Blur", "Slice") }
    var activeCat by remember { mutableStateOf("All") }

    val itemsInCat = remember(activeCat) {
        if (activeCat == "All") TransitionType.entries
        else listOf(TransitionType.NONE) + TransitionType.entries.filter { it != TransitionType.NONE && it.category == activeCat }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(InShotPanelBg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header bar: Cancel | Transition | Apply to all | Confirm
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onCancel, modifier = Modifier.testTag("transition_cancel_btn")) {
                Icon(Icons.Rounded.Close, "Cancel transition", tint = Color.White.copy(alpha = 0.8f))
            }
            Text(
                text = "Transition",
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onApplyAll(selectedType, (durationSec * 1000f).toLong()) },
                    modifier = Modifier.testTag("transition_apply_all_btn")
                ) {
                    Icon(Icons.Rounded.DoneAll, "Apply transition to all clips", tint = InShotYellow)
                }
                IconButton(
                    onClick = { onApply(clipId, selectedType, (durationSec * 1000f).toLong()) },
                    modifier = Modifier.testTag("transition_confirm_btn")
                ) {
                    Icon(Icons.Rounded.Check, "Apply transition", tint = InShotYellow)
                }
            }
        }

        // Duration slider 0.2s - 4.0s
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Duration", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
            Slider(
                value = durationSec,
                onValueChange = {
                    durationSec = it
                    onApply(clipId, selectedType, (it * 1000f).toLong())
                },
                valueRange = 0.2f..4.0f,
                colors = SliderDefaults.colors(
                    thumbColor = InShotYellow,
                    activeTrackColor = InShotYellow,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier.weight(1f).testTag("transition_duration_slider")
            )
            Text(
                "${"%.1f".format(durationSec)}s",
                color = InShotYellow,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Category pills
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories) { cat ->
                val isSel = activeCat == cat
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (isSel) InShotYellow else InShotCardBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { activeCat = cat }
                ) {
                    Text(
                        text = cat.uppercase(),
                        color = if (isSel) Color.Black else Color.White.copy(alpha = 0.76f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Transition grid cards
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(itemsInCat, key = { it.name }) { type ->
                val isSel = selectedType == type
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedType = type
                            onApply(clipId, type, (durationSec * 1000f).toLong())
                        }
                        .testTag("transition_chip_${type.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) InShotYellow.copy(alpha = 0.2f) else InShotCardBg)
                            .border(
                                if (isSel) 2.5.dp else 1.dp,
                                if (isSel) InShotYellow else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = transitionIcon(type),
                            contentDescription = type.label,
                            tint = if (isSel) InShotYellow else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = type.label,
                        color = if (isSel) InShotYellow else Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun transitionIcon(type: TransitionType): ImageVector = when (type) {
    TransitionType.NONE -> Icons.Rounded.Block
    TransitionType.FLASH, TransitionType.APERTURE -> Icons.Rounded.FlashOn
    TransitionType.ZOOM_IN, TransitionType.ZOOM_OUT, TransitionType.ZOOM_BLUR -> Icons.Rounded.ZoomIn
    TransitionType.FLIP_3D, TransitionType.CUBE_3D -> Icons.Rounded.ViewInAr
    TransitionType.GLITCH, TransitionType.RGB_GLITCH, TransitionType.STATIC_GLITCH -> Icons.Rounded.MovieFilter
    TransitionType.RADIAL_BLUR, TransitionType.WHIP -> Icons.Rounded.BlurOn
    TransitionType.FOLD, TransitionType.SLICE -> Icons.Rounded.Flip
    else -> Icons.Rounded.SwapHoriz
}

@Composable
fun InShotSpeedPanel(
    clip: VideoClip?,
    totalProjectDurationMs: Long,
    speedCurve: SpeedCurvePreset,
    audioDucking: Boolean,
    onClipSpeed: (String, Float) -> Unit,
    onApplySpeedAll: (Float) -> Unit,
    onToggleSmoothSlowMo: (String) -> Unit,
    onReverseToggle: (String) -> Unit,
    onSpeedCurve: (SpeedCurvePreset) -> Unit,
    onToggleDucking: () -> Unit,
    onExportReversedMp4: (String) -> Unit,
    onExportSmoothSlowMoMp4: (String) -> Unit
) {
    var mode by remember { mutableStateOf("Standard") } // Standard | Curve
    val spd = clip?.speed ?: 1f
    val rawClipMs = ((clip?.endMs ?: 5000L) - (clip?.startMs ?: 0L)).coerceAtLeast(500L)
    val oldTotalSec = totalProjectDurationMs / 1000f
    val predictedTotalMs = remember(totalProjectDurationMs, clip?.durationMs, rawClipMs, spd) {
        val currentClipDur = clip?.durationMs ?: rawClipMs
        val newClipDur = (rawClipMs / spd.coerceAtLeast(0.1f)).toLong()
        (totalProjectDurationMs - currentClipDur + newClipDur).coerceAtLeast(500L)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InShotPanelBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row: Standard / Curve + Apply to all
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Standard", "Curve").forEach { tab ->
                    val sel = mode == tab
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (sel) InShotYellow else InShotCardBg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { mode = tab }
                    ) {
                        Text(
                            tab,
                            color = if (sel) Color.Black else Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            TextButton(
                onClick = { onApplySpeedAll(spd) },
                enabled = clip != null,
                modifier = Modifier.testTag("speed_apply_all_btn")
            ) {
                Icon(Icons.Rounded.DoneAll, null, tint = InShotYellow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Apply all", color = InShotYellow, style = MaterialTheme.typography.labelMedium)
            }
        }

        if (mode == "Standard") {
            // Readout + Total duration transformation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${"%.1f".format(spd)}×",
                    color = InShotYellow,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Total: ${formatShortDuration(totalProjectDurationMs)} → ${formatShortDuration(predictedTotalMs)}",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Slider(
                value = spd.coerceIn(0.2f, 10f),
                onValueChange = { clip?.let { c -> onClipSpeed(c.id, it) } },
                valueRange = 0.2f..10f,
                colors = SliderDefaults.colors(
                    thumbColor = InShotYellow,
                    activeTrackColor = InShotYellow,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick speed presets including 10x & 100x
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(0.2f, 0.5f, 1f, 1.5f, 2f, 4f, 10f, 100f)) { preset ->
                    val isSel = kotlin.math.abs(spd - preset) < 0.08f
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSel) InShotYellow else InShotCardBg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { clip?.let { c -> onClipSpeed(c.id, preset) } }
                    ) {
                        Text(
                            text = if (preset >= 10f) "${preset.toInt()}×" else "${preset}×",
                            color = if (isSel) Color.Black else Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Smooth slow-mo toggle chip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (clip?.smoothSlowMo == true) InShotYellow.copy(alpha = 0.16f) else InShotCardBg,
                border = BorderStroke(
                    1.dp,
                    if (clip?.smoothSlowMo == true) InShotYellow else Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.SlowMotionVideo, null, tint = InShotYellow, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Smooth Slow-Mo Flow", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text("Optical frame blending (works offline)", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Switch(
                        checked = clip?.smoothSlowMo == true,
                        onCheckedChange = { clip?.let { c -> onToggleSmoothSlowMo(c.id) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = InShotYellow),
                        modifier = Modifier.testTag("smooth_slow_mo_switch")
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = clip?.reversed == true,
                        onClick = { clip?.let { c -> onReverseToggle(c.id) } },
                        label = { Text("Reverse") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InShotYellow,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = audioDucking,
                        onClick = onToggleDucking,
                        label = { Text(if (audioDucking) "Ducking ON" else "Audio Ducking") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InShotYellow,
                            selectedLabelColor = Color.Black
                        ),
                        modifier = Modifier.testTag("video_ducking_chip")
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { clip?.let { c -> onExportReversedMp4(c.id) } },
                    enabled = clip?.uriString != null,
                    border = BorderStroke(1.dp, InShotYellow.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).testTag("export_reversed_mp4_btn")
                ) {
                    Text("Export Reversed", color = InShotYellow, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { clip?.let { c -> onExportSmoothSlowMoMp4(c.id) } },
                    enabled = clip?.uriString != null,
                    border = BorderStroke(1.dp, InShotYellow.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).testTag("export_smooth_slomo_mp4_btn")
                ) {
                    Text("Export Slow-Mo", color = InShotYellow, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        } else {
            SpeedCurveGraph(curve = speedCurve)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SpeedCurvePreset.entries) { preset ->
                    FilterChip(
                        selected = speedCurve == preset,
                        onClick = { onSpeedCurve(preset) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InShotYellow,
                            selectedLabelColor = Color.Black
                        ),
                        modifier = Modifier.testTag("speed_curve_${preset.name.lowercase()}")
                    )
                }
            }
        }
        // Keep oldTotalSec referenced safely
        if (oldTotalSec < 0f) Spacer(Modifier.height(0.dp))
    }
}

private fun formatShortDuration(ms: Long): String {
    val totalSec = (ms / 100f).roundToInt() / 10f
    val mins = (totalSec / 60).toInt()
    val secs = totalSec - mins * 60
    return "$mins:${"%04.1f".format(secs)}"
}

@Composable
fun InShotFilterPanel(
    selectedFilterId: String,
    filterStrength: Float,
    onSelectFilter: (String) -> Unit,
    onStrengthChange: (Float) -> Unit
) {
    var hiddenCats by remember { mutableStateOf(setOf<String>()) }
    var activeCat by remember { mutableStateOf("All") }
    var showManageDialog by remember { mutableStateOf(false) }

    val visibleCategories = remember(hiddenCats) {
        listOf("All") + ColorGradingEngine.filterCategories.filterNot { it in hiddenCats }
    }
    val visibleFilters = remember(activeCat, hiddenCats) {
        when (activeCat) {
            "All" -> ColorGradingEngine.presets.filterNot { it.category in hiddenCats }
            else -> ColorGradingEngine.presets.filter { it.category == activeCat }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InShotPanelBg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(visibleCategories) { cat ->
                    val selected = activeCat == cat
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (selected) InShotYellow else InShotCardBg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { activeCat = cat }
                    ) {
                        Text(
                            text = cat,
                            color = if (selected) Color.Black else Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            IconButton(onClick = { showManageDialog = true }, modifier = Modifier.testTag("inshot_filter_manage_btn")) {
                Icon(Icons.Rounded.Settings, "Filter manage", tint = InShotYellow, modifier = Modifier.size(18.dp))
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visibleFilters, key = { it.id }) { preset ->
                val selected = selectedFilterId == preset.id
                val swatchColor = filterPreviewColor(preset.category)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .width(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectFilter(preset.id) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(swatchColor, swatchColor.copy(alpha = 0.45f))))
                            .border(
                                if (selected) 2.5.dp else 1.dp,
                                if (selected) InShotYellow else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, null, tint = InShotYellow, modifier = Modifier.size(20.dp))
                        } else {
                            Text(
                                preset.name.take(2).uppercase(),
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        preset.name,
                        color = if (selected) InShotYellow else Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (selectedFilterId != "normal") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Intensity", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = filterStrength,
                    onValueChange = onStrengthChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = InShotYellow,
                        activeTrackColor = InShotYellow,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text("${(filterStrength * 100).roundToInt()}", color = InShotYellow, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showManageDialog) {
        AlertDialog(
            onDismissRequest = { showManageDialog = false },
            containerColor = Color(0xFF1A1D24),
            title = { Text("Filter Manage", color = Color.White) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(ColorGradingEngine.filterCategories) { cat ->
                        val isHidden = cat in hiddenCats
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    hiddenCats = if (isHidden) hiddenCats - cat else hiddenCats + cat
                                    if (!isHidden && activeCat == cat) activeCat = "All"
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat, color = if (isHidden) Color.White.copy(alpha = 0.4f) else Color.White)
                            Icon(
                                if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                null,
                                tint = if (isHidden) Color.White.copy(alpha = 0.4f) else InShotYellow
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageDialog = false }) { Text("Done", color = InShotYellow) }
            }
        )
    }
}

private fun filterPreviewColor(category: String): Color = when (category) {
    "Feature" -> Color(0xFF00B8D4)
    "Cinema" -> Color(0xFF5D4037)
    "Warm" -> Color(0xFFFF8F00)
    "Bright" -> Color(0xFFEC407A)
    "Moody" -> Color(0xFF37474F)
    "Film" -> Color(0xFF8D6E63)
    "Retro" -> Color(0xFFD84315)
    "Cool" -> Color(0xFF0288D1)
    "Neon" -> Color(0xFF7C4DFF)
    "Mono" -> Color(0xFF424242)
    else -> Color(0xFF546E7A)
}

@Composable
fun InShotAdjustPanel(
    adjustments: ColorAdjustments,
    onChange: (ColorAdjustments) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InShotPanelBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Color Adjust", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { onChange(ColorAdjustments()) }) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp), tint = InShotYellow)
                Spacer(Modifier.width(4.dp))
                Text("Reset", color = InShotYellow)
            }
        }
        StudioSliderRow("Lightness", adjustments.brightness, -0.5f..0.5f, "%+.2f".format(adjustments.brightness), { onChange(adjustments.copy(brightness = it)) })
        StudioSliderRow("Contrast", adjustments.contrast, 0.5f..1.8f, "%.2f".format(adjustments.contrast), { onChange(adjustments.copy(contrast = it)) })
        StudioSliderRow("Warmth", adjustments.warmth, -0.5f..0.5f, "%+.2f".format(adjustments.warmth), { onChange(adjustments.copy(warmth = it)) })
        StudioSliderRow("Tint", adjustments.tint, -0.5f..0.5f, "%+.2f".format(adjustments.tint), { onChange(adjustments.copy(tint = it)) })
        StudioSliderRow("Saturation", adjustments.saturation, 0f..2f, "%.2f".format(adjustments.saturation), { onChange(adjustments.copy(saturation = it)) })
        StudioSliderRow("Fade", adjustments.fade, 0f..1f, "${(adjustments.fade * 100).roundToInt()}%", { onChange(adjustments.copy(fade = it)) })
        StudioSliderRow("Highlight", adjustments.highlight, -1f..1f, "%+.2f".format(adjustments.highlight), { onChange(adjustments.copy(highlight = it)) })
        StudioSliderRow("Shadow", adjustments.shadow, -1f..1f, "%+.2f".format(adjustments.shadow), { onChange(adjustments.copy(shadow = it)) })
        StudioSliderRow("Hue", adjustments.hue, -1f..1f, "%+.2f".format(adjustments.hue), { onChange(adjustments.copy(hue = it)) })
        StudioSliderRow("Vignette", adjustments.vignette, 0f..1f, "${(adjustments.vignette * 100).roundToInt()}%", { onChange(adjustments.copy(vignette = it)) })
        StudioSliderRow("Sharpen", adjustments.sharpness, 0f..1f, "${(adjustments.sharpness * 100).roundToInt()}%", { onChange(adjustments.copy(sharpness = it)) })
        StudioSliderRow("Grain", adjustments.grain, 0f..1f, "${(adjustments.grain * 100).roundToInt()}%", { onChange(adjustments.copy(grain = it)) })
    }
}

@Composable
fun InShotExportDialog(
    durationMs: Long,
    initialConfig: ExportConfig,
    onDismiss: () -> Unit,
    onExport: (ExportConfig) -> Unit
) {
    var resolution by remember { mutableStateOf(initialConfig.resolution) }
    var fps by remember { mutableStateOf(initialConfig.fps) }
    var format by remember { mutableStateOf(initialConfig.format) }

    val bitrateMbps = remember(resolution, fps) {
        val base = when (resolution) {
            "720p" -> 8
            "2K" -> 24
            "4K" -> 38
            else -> 16
        }
        if (fps >= 50) (base * 1.4f).roundToInt() else base
    }
    val estConfig = ExportConfig(
        resolution = resolution,
        fps = fps,
        bitrateMbps = bitrateMbps,
        format = format,
        codec = if (resolution == "4K") "HEVC" else "H.264"
    )
    val estMb = estConfig.estimateSizeMb(durationMs)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF171920),
            border = BorderStroke(1.dp, InShotYellow.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("EXPORT", color = InShotYellow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close export", tint = Color.White.copy(alpha = 0.7f))
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resolution", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720p", "1080p", "2K", "4K").forEach { res ->
                            val selected = resolution == res
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) InShotYellow else InShotCardBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { resolution = res }
                            ) {
                                Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        res,
                                        color = if (selected) Color.Black else Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Frame Rate", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(24, 25, 30, 50, 60).forEach { r ->
                            val selected = fps == r
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) InShotYellow else InShotCardBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { fps = r }
                            ) {
                                Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "$r",
                                        color = if (selected) Color.Black else Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Format", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("MP4", "MOV").forEach { fmt ->
                            FilterChip(
                                selected = format == fmt,
                                onClick = { format = fmt },
                                label = { Text(fmt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = InShotYellow,
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InShotCardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estimated size", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                        Text("${"%.1f".format(estMb)} MB", color = InShotYellow, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = { onExport(estConfig) },
                    colors = ButtonDefaults.buttonColors(containerColor = InShotYellow, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("inshot_confirm_export_btn")
                ) {
                    Text("Export Video", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun InShotExitDraftDialog(
    onSaveDraft: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF171920),
            border = BorderStroke(1.dp, InShotYellow.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Save changes before leaving?", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Button(
                    onClick = onSaveDraft,
                    colors = ButtonDefaults.buttonColors(containerColor = InShotYellow, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth().testTag("inshot_save_draft_btn")
                ) {
                    Icon(Icons.Rounded.Bookmark, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Draft", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDiscard,
                    border = BorderStroke(1.dp, InShotCoral.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().testTag("inshot_discard_btn")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = InShotCoral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Discard", color = InShotCoral)
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Keep Editing", color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
fun InShotEditorHelpDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF171920),
            border = BorderStroke(1.dp, InShotYellow.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Editor Quick Tips", color = InShotYellow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                HelpTipRow("◆ Keyframe", "Tap the diamond button below the preview to animate zoom & position smoothly.")
                HelpTipRow("⇄ Long Press Swap", "Long-press any clip on the timeline to reorder or swap it left / right.")
                HelpTipRow("□ Transitions", "Tap the white square between clips to add categorized 0.2s–4.0s transitions.")
                HelpTipRow("⇅ Switch Main ↔ PiP", "Use Switch to move a main clip into a floating PiP overlay (or back).")
                HelpTipRow("Pinch Canvas", "Pinch & rotate directly on the preview stage with two fingers.")
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = InShotYellow, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Text("Got it", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HelpTipRow(title: String, desc: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = InShotYellow, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(desc, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
    }
}
