package com.example.ui.video

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AudioTrackItem
import com.example.data.StudioProject
import com.example.data.TransitionType
import com.example.data.VideoClip
import com.example.ui.theme.LocalTrackColors
import kotlin.math.roundToInt

/**
 * InShot-style matte-dark + yellow multi-layer timeline featuring:
 * - Fixed left rail with iconic coral-red circular '+' Add Clip button & 'Mute Clip' toggle
 * - Timecode ruler with pinch-to-zoom & scrubbing
 * - Yellow playhead needle & gold beat sync markers
 * - White square Transition pills between adjacent clips
 * - Long-press to swap / reorder clips left or right
 * - Overlay/PiP track, Text track, Audio waveform track, and trim drag handles
 */
@Composable
fun VideoTimelineBar(
    project: StudioProject,
    selectedClipId: String?,
    activeTransitionClipId: String? = null,
    playheadMs: Long,
    effectStartMs: Long? = null,
    effectEndMs: Long? = null,
    onSelectClip: (String) -> Unit,
    onAddClipClick: () -> Unit = {},
    onToggleMuteAllClips: () -> Unit = {},
    onSwapClip: (String, Int) -> Unit = { _, _ -> },
    onTrimClip: (String, Long, Long) -> Unit = { _, _, _ -> },
    onTransitionClick: (String) -> Unit,
    onFxTrimEnd: (Long) -> Unit = {},
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColors = LocalTrackColors.current
    val haptic = LocalHapticFeedback.current
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var swapModeClipId by remember { mutableStateOf<String?>(null) }
    val pxPerSecDp = (58f * zoomScale).coerceIn(34f, 140f)
    val density = LocalDensity.current
    val totalMs = project.totalDurationMs.coerceAtLeast(6000L)
    val timelineWidthDp = ((totalMs / 1000f) * pxPerSecDp).dp.coerceAtLeast(300.dp)
    val scrollState = rememberScrollState()

    val transformState = rememberTransformableState { zoomChange, _, _ ->
        zoomScale = (zoomScale * zoomChange).coerceIn(0.6f, 2.4f)
    }

    val mainClips = project.clips.filter { it.layerTrack == 0 }
    val overlayClips = project.clips.filter { it.layerTrack == 1 }
    val allMainMuted = mainClips.isNotEmpty() && mainClips.all { it.muted }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(InShotDarkBg)
            .transformable(state = transformState)
            .padding(top = 4.dp, bottom = 6.dp)
    ) {
        // Inline Long-Press Swap Bar (appears when user long-presses a clip)
        val swapClip = swapModeClipId?.let { id -> mainClips.firstOrNull { it.id == id } }
        val swapIdx = if (swapClip != null) mainClips.indexOfFirst { it.id == swapClip.id } else -1
        if (swapClip != null && swapIdx >= 0) {
            Surface(
                color = InShotYellow.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, InShotYellow.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.SwapHoriz, null, tint = InShotYellow, modifier = Modifier.size(16.dp))
                        Text(
                            "Reorder: ${swapClip.label}",
                            color = InShotYellow,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (swapIdx > 0) InShotYellow else InShotCardBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = swapIdx > 0) { onSwapClip(swapClip.id, -1) }
                                .testTag("timeline_swap_left_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                "Move clip left",
                                tint = if (swapIdx > 0) Color.Black else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.padding(6.dp).size(16.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (swapIdx < mainClips.lastIndex) InShotYellow else InShotCardBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = swapIdx < mainClips.lastIndex) { onSwapClip(swapClip.id, 1) }
                                .testTag("timeline_swap_right_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                "Move clip right",
                                tint = if (swapIdx < mainClips.lastIndex) Color.Black else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.padding(6.dp).size(16.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = InShotCardBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { swapModeClipId = null }
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                "Close reorder",
                                tint = Color.White,
                                modifier = Modifier.padding(6.dp).size(16.dp)
                            )
                        }
                    }
                }
            }
        } else if (mainClips.size >= 2) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Long press clip to swap ⇄",
                    color = InShotYellow.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Fixed left rail (+ coral button & Mute Clip) + scrollable timeline tracks
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Fixed Left Rail
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .padding(top = 18.dp, start = 6.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Iconic coral-red circular '+' button
                Surface(
                    shape = CircleShape,
                    color = InShotCoral,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAddClipClick)
                        .testTag("timeline_add_clip_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, "Add clip", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                // Mute Clip toggle button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleMuteAllClips)
                        .padding(horizontal = 2.dp, vertical = 3.dp)
                        .testTag("timeline_mute_clip_btn")
                ) {
                    Icon(
                        imageVector = if (allMainMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (allMainMuted) "Unmute clip audio" else "Mute clip audio",
                        tint = if (allMainMuted) InShotYellow else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (allMainMuted) "Muted" else "Mute",
                        color = if (allMainMuted) InShotYellow else Color.White.copy(alpha = 0.62f),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }

            // Scrollable Timeline Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState)
                    .padding(end = 24.dp)
            ) {
                Column(
                    modifier = Modifier.width(timelineWidthDp + 64.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Time Ruler with timecode labels
                    Box(
                        modifier = Modifier
                            .width(timelineWidthDp)
                            .height(18.dp)
                            .pointerInput(totalMs, pxPerSecDp) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onSeek((ratio * totalMs).toLong())
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val secCount = (totalMs / 1000L).toInt() + 1
                            val pxPerSec = size.width / secCount.coerceAtLeast(1)
                            val tickColor = Color.White.copy(alpha = 0.35f)
                            for (s in 0..secCount) {
                                val x = s * pxPerSec
                                drawLine(tickColor, Offset(x, 8f), Offset(x, size.height), strokeWidth = 2f)
                                if (s < secCount) {
                                    drawLine(tickColor.copy(alpha = 0.4f), Offset(x + pxPerSec / 2f, 13f), Offset(x + pxPerSec / 2f, size.height), strokeWidth = 1.5f)
                                }
                            }
                        }
                        val secTotal = (totalMs / 1000L).toInt()
                        val step = if (pxPerSecDp < 45f) 4 else 2
                        for (s in 0..secTotal step step) {
                            val xPx = with(density) { (s * pxPerSecDp).dp.toPx() }.roundToInt()
                            val mm = s / 60
                            val ss = s % 60
                            Text(
                                text = "%02d:%02d".format(mm, ss),
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 8.sp,
                                modifier = Modifier.offset { IntOffset(xPx + 2, 0) }
                            )
                        }
                    }

                    // Main Video Track + White square Transition pills between clips
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        mainClips.forEachIndexed { idx, clip ->
                            val widthDp = ((clip.durationMs / 1000f) * pxPerSecDp).dp.coerceAtLeast(72.dp)
                            val selected = clip.id == selectedClipId
                            val isSwapTarget = clip.id == swapModeClipId
                            ClipBlock(
                                clip = clip,
                                selected = selected || isSwapTarget,
                                accent = if (isSwapTarget) InShotAmber else InShotYellow,
                                pxPerSec = with(density) { pxPerSecDp.dp.toPx() }.coerceAtLeast(1f),
                                onClick = {
                                    onSelectClip(clip.id)
                                    if (swapModeClipId != null && swapModeClipId != clip.id) {
                                        swapModeClipId = clip.id
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectClip(clip.id)
                                    swapModeClipId = if (swapModeClipId == clip.id) null else clip.id
                                },
                                onTrimDelta = { startDeltaMs, endDeltaMs ->
                                    val newStart = (clip.startMs + startDeltaMs).coerceAtLeast(0L)
                                    val newEnd = (clip.endMs + endDeltaMs).coerceAtLeast(newStart + 500L)
                                    onTrimClip(clip.id, newStart, newEnd)
                                },
                                modifier = Modifier
                                    .width(widthDp)
                                    .fillMaxHeight()
                            )
                            if (idx < mainClips.lastIndex) {
                                val isEditingTransition = activeTransitionClipId == clip.id
                                val hasTransition = clip.transitionAfter != TransitionType.NONE
                                // Classic crisp white square InShot transition pill (yellow when editing)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (isEditingTransition) InShotYellow else Color.White)
                                        .clickable { onTransitionClick(clip.id) }
                                        .testTag("transition_pill_${clip.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(12.dp)) {
                                        val ink = Color(0xFF15171C)
                                        if (hasTransition) {
                                            drawLine(ink, Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = 3f)
                                            drawLine(ink, Offset(size.width * 0.25f, 0f), Offset(size.width * 0.75f, size.height), strokeWidth = 1.6f)
                                        } else {
                                            drawLine(ink, Offset(size.width / 2f, 1f), Offset(size.width / 2f, size.height - 1f), strokeWidth = 2.6f)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Overlay / PiP Layer Track
                    if (overlayClips.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.height(26.dp)) {
                            overlayClips.forEach { clip ->
                                val w = ((clip.durationMs / 1000f) * pxPerSecDp).dp.coerceAtLeast(80.dp)
                                Surface(
                                    modifier = Modifier
                                        .width(w)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(7.dp))
                                        .clickable { onSelectClip(clip.id) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = InShotYellow.copy(alpha = 0.2f),
                                    border = BorderStroke(
                                        if (clip.id == selectedClipId) 2.dp else 1.dp,
                                        InShotYellow
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = InShotYellow, modifier = Modifier.size(12.dp))
                                        Text(clip.label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    // Live Effect (FX) Track Bar — grows from effectStartMs, tappable & right-edge trimmable
                    if (project.videoFx != com.example.data.VideoFxPreset.NONE) {
                        val fxStart = (effectStartMs ?: project.videoFxStartMs).coerceIn(0L, totalMs)
                        val rawEnd = effectEndMs ?: project.videoFxEndMs.takeIf { it > fxStart } ?: maxOf(fxStart + 1800L, playheadMs)
                        val fxEnd = rawEnd.coerceIn((fxStart + 400L).coerceAtMost(totalMs), totalMs)
                        val startOffsetPx = with(density) { ((fxStart / 1000f) * pxPerSecDp).dp.toPx() }.roundToInt()
                        val widthDp = (((fxEnd - fxStart) / 1000f) * pxPerSecDp).dp.coerceAtLeast(64.dp)
                        val pxPerSecFloat = with(density) { pxPerSecDp.dp.toPx() }.coerceAtLeast(1f)
                        Box(modifier = Modifier.height(24.dp).fillMaxWidth()) {
                            Surface(
                                modifier = Modifier
                                    .offset { IntOffset(startOffsetPx, 0) }
                                    .width(widthDp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onSeek(fxStart) },
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF9C4DFF).copy(alpha = 0.36f),
                                border = BorderStroke(1.dp, Color(0xFFC084FC))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "FX · ${project.videoFx.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFF3E8FF),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(start = 7.dp, end = 4.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(12.dp)
                                            .fillMaxHeight()
                                            .background(Color(0xFFC084FC).copy(alpha = 0.72f))
                                            .pointerInput(fxStart, fxEnd, pxPerSecFloat, totalMs) {
                                                var dragAccumPx = 0f
                                                detectHorizontalDragGestures(
                                                    onDragStart = { dragAccumPx = 0f },
                                                    onHorizontalDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragAccumPx += dragAmount
                                                        val deltaMs = ((dragAccumPx / pxPerSecFloat) * 1000f).toLong()
                                                        if (kotlin.math.abs(deltaMs) >= 60L) {
                                                            dragAccumPx = 0f
                                                            val nextEnd = (fxEnd + deltaMs).coerceIn((fxStart + 400L).coerceAtMost(totalMs), totalMs)
                                                            onFxTrimEnd(nextEnd)
                                                        }
                                                    }
                                                )
                                            }
                                    )
                                }
                            }
                        }
                    }

                    // Text Overlay Track
                    if (project.textOverlays.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(22.dp)) {
                            project.textOverlays.forEach { overlay ->
                                val w = (((overlay.endMs - overlay.startMs).coerceAtLeast(1500L) / 1000f) * pxPerSecDp).dp.coerceAtLeast(88.dp)
                                Surface(
                                    modifier = Modifier.width(w).fillMaxHeight(),
                                    shape = RoundedCornerShape(6.dp),
                                    color = trackColors.fxTrack.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, trackColors.fxTrack)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.TextFields, contentDescription = null, tint = trackColors.fxTrack, modifier = Modifier.size(11.dp))
                                        Text(overlay.text, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    // Audio Waveform Track
                    if (project.audioTracks.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            project.audioTracks.take(3).forEach { audio ->
                                AudioTimelineLane(
                                    track = audio,
                                    pxPerSecDp = pxPerSecDp,
                                    accent = trackColors.audioTrack
                                )
                            }
                        }
                    }
                }

                // Auto-detected Beat Markers along the timeline ruler
                project.beatMarkersMs.forEach { beatMs ->
                    val beatX = with(density) { ((beatMs / 1000f) * pxPerSecDp).dp.toPx() }.roundToInt()
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(beatX - with(density) { 4.dp.roundToPx() }, with(density) { 3.dp.roundToPx() }) }
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(InShotYellow)
                    )
                }

                // Yellow Playhead vertical needle
                val playheadX = with(density) { ((playheadMs / 1000f) * pxPerSecDp).dp.toPx() }.roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(playheadX - with(density) { 1.dp.roundToPx() }, 0) }
                        .width(2.5.dp)
                        .height(if (overlayClips.isNotEmpty() || project.audioTracks.isNotEmpty()) 128.dp else 88.dp)
                        .background(InShotYellow)
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(playheadX - with(density) { 5.dp.roundToPx() }, 0) }
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(InShotYellow)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClipBlock(
    clip: VideoClip,
    selected: Boolean,
    accent: Color,
    pxPerSec: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTrimDelta: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("clip_block_${clip.id}"),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent.copy(alpha = 0.24f) else InShotCardBg,
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f))
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                        .background(accent)
                        .pointerInput(clip.id, pxPerSec) {
                            detectHorizontalDragGestures { change, dragPx ->
                                change.consume()
                                val deltaMs = ((dragPx / pxPerSec) * 1000f).roundToInt().toLong()
                                onTrimDelta(deltaMs, 0L)
                            }
                        }
                        .testTag("clip_trim_start_${clip.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(2.dp).height(18.dp).background(Color.Black))
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 3.dp), verticalArrangement = Arrangement.Center) {
                Text(
                    text = clip.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("${"%.1f".format(clip.durationMs / 1000f)}s")
                        if (kotlin.math.abs(clip.speed - 1f) > 0.05f) append(" • ${"%.1f".format(clip.speed)}×")
                        if (clip.muted) append(" • M")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) InShotYellow else Color.White.copy(alpha = 0.65f),
                    maxLines = 1
                )
            }
            if (selected) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                        .background(accent)
                        .pointerInput(clip.id, pxPerSec) {
                            detectHorizontalDragGestures { change, dragPx ->
                                change.consume()
                                val deltaMs = ((dragPx / pxPerSec) * 1000f).roundToInt().toLong()
                                onTrimDelta(0L, deltaMs)
                            }
                        }
                        .testTag("clip_trim_end_${clip.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(2.dp).height(18.dp).background(Color.Black))
                }
            }
        }
    }
}

@Composable
private fun AudioTimelineLane(
    track: AudioTrackItem,
    pxPerSecDp: Float,
    accent: Color
) {
    val w = ((track.durationMs / 1000f) * pxPerSecDp).dp.coerceAtLeast(100.dp)
    Surface(
        modifier = Modifier
            .width(w)
            .height(26.dp),
        shape = RoundedCornerShape(7.dp),
        color = accent.copy(alpha = if (track.muted) 0.08f else 0.2f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (track.muted) 0.3f else 0.7f))
    ) {
        Box(modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)) {
            Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                val peaks = track.waveformPeaks.ifEmpty { List(24) { 0.4f } }
                val step = size.width / peaks.size
                peaks.forEachIndexed { i, amp ->
                    val h = (amp * size.height).coerceAtLeast(3f)
                    drawRoundRect(
                        color = accent.copy(alpha = if (track.muted) 0.25f else 0.72f),
                        topLeft = Offset(i * step + 1f, (size.height - h) / 2f),
                        size = Size((step - 2f).coerceAtLeast(2f), h),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(11.dp))
                    Text(
                        track.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
