package com.example.ui.video

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.AudioTrackItem
import com.example.data.StudioProject
import com.example.data.VideoClip
import com.example.ui.theme.LocalTrackColors
import kotlin.math.roundToInt

/**
 * Interactive multi-layer timeline with pinch-to-zoom time ruler, playhead scrubbing,
 * Main Video track, Overlay/PiP layer track, Text track, Audio waveform track,
 * and clickable Transition pills between adjacent clips.
 */
@Composable
fun VideoTimelineBar(
    project: StudioProject,
    selectedClipId: String?,
    playheadMs: Long,
    onSelectClip: (String) -> Unit,
    onTrimClip: (String, Long, Long) -> Unit = { _, _, _ -> },
    onTransitionClick: (String) -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColors = LocalTrackColors.current
    var zoomScale by remember { mutableFloatStateOf(1f) }
    val pxPerSecDp = (58f * zoomScale).coerceIn(32f, 140f)
    val density = LocalDensity.current
    val totalMs = project.totalDurationMs.coerceAtLeast(6000L)
    val timelineWidthDp = ((totalMs / 1000f) * pxPerSecDp).dp.coerceAtLeast(320.dp)
    val scrollState = rememberScrollState()

    val transformState = rememberTransformableState { zoomChange, _, _ ->
        zoomScale = (zoomScale * zoomChange).coerceIn(0.6f, 2.4f)
    }

    val mainClips = project.clips.filter { it.layerTrack == 0 }
    val overlayClips = project.clips.filter { it.layerTrack == 1 }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .transformable(state = transformState)
            .padding(vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier.width(timelineWidthDp + 64.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Time Ruler
                Canvas(
                    modifier = Modifier
                        .width(timelineWidthDp)
                        .height(20.dp)
                        .pointerInput(totalMs, pxPerSecDp) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSeek((ratio * totalMs).toLong())
                            }
                        }
                ) {
                    val secCount = (totalMs / 1000L).toInt() + 1
                    val pxPerSec = size.width / secCount.coerceAtLeast(1)
                    val tickColor = Color(0xFF7B7D8C)
                    for (s in 0..secCount) {
                        val x = s * pxPerSec
                        drawLine(tickColor, Offset(x, 6f), Offset(x, size.height), strokeWidth = 2f)
                        if (s < secCount) {
                            drawLine(tickColor.copy(alpha = 0.4f), Offset(x + pxPerSec / 2f, 12f), Offset(x + pxPerSec / 2f, size.height), strokeWidth = 1.5f)
                        }
                    }
                }

                // Main Video Track + Transition pills between clips
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    mainClips.forEachIndexed { idx, clip ->
                        val widthDp = ((clip.durationMs / 1000f) * pxPerSecDp).dp.coerceAtLeast(72.dp)
                        val selected = clip.id == selectedClipId
                        ClipBlock(
                            clip = clip,
                            selected = selected,
                            accent = MaterialTheme.colorScheme.primary,
                            pxPerSec = with(density) { pxPerSecDp.dp.toPx() }.coerceAtLeast(1f),
                            onClick = { onSelectClip(clip.id) },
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
                            Surface(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onTransitionClick(clip.id) }
                                    .testTag("transition_pill_${clip.id}"),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = "Edit transition ${clip.transitionAfter.label}",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Overlay / PiP Layer Track
                if (overlayClips.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.height(28.dp)) {
                        overlayClips.forEach { clip ->
                            val w = ((clip.durationMs / 1000f) * pxPerSecDp).dp.coerceAtLeast(80.dp)
                            Surface(
                                modifier = Modifier
                                    .width(w)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectClip(clip.id) },
                                shape = RoundedCornerShape(8.dp),
                                color = trackColors.overlayTrack.copy(alpha = 0.28f),
                                border = BorderStroke(
                                    if (clip.id == selectedClipId) 2.dp else 1.dp,
                                    trackColors.overlayTrack
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = trackColors.overlayTrack, modifier = Modifier.size(13.dp))
                                    Text(clip.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Text Overlay Track
                if (project.textOverlays.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(24.dp)) {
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
                                    Icon(Icons.Rounded.TextFields, contentDescription = null, tint = trackColors.fxTrack, modifier = Modifier.size(12.dp))
                                    Text(overlay.text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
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
                        .offset { IntOffset(beatX - with(density) { 4.dp.roundToPx() }, with(density) { 2.dp.roundToPx() }) }
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFD600))
                )
            }

            // Playhead vertical needle
            val playheadX = with(density) { ((playheadMs / 1000f) * pxPerSecDp).dp.toPx() }.roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(playheadX - with(density) { 1.dp.roundToPx() }, 0) }
                    .width(2.dp)
                    .height(if (overlayClips.isNotEmpty()) 140.dp else 112.dp)
                    .background(MaterialTheme.colorScheme.onSurface)
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(playheadX - with(density) { 5.dp.roundToPx() }, 0) }
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun ClipBlock(
    clip: VideoClip,
    selected: Boolean,
    accent: Color,
    pxPerSec: Float,
    onClick: () -> Unit,
    onTrimDelta: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("clip_block_${clip.id}"),
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = if (selected) 0.34f else 0.18f),
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) accent else accent.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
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
                    Box(Modifier.width(2.dp).height(18.dp).background(Color.White))
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    text = clip.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "${"%.1f".format(clip.durationMs / 1000f)}s • ${clip.speed}×",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (selected) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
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
                    Box(Modifier.width(2.dp).height(18.dp).background(Color.White))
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
            .height(28.dp),
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = if (track.muted) 0.08f else 0.2f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (track.muted) 0.3f else 0.7f))
    ) {
        Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
            Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                val peaks = track.waveformPeaks.ifEmpty { List(24) { 0.4f } }
                val step = size.width / peaks.size
                peaks.forEachIndexed { i, amp ->
                    val h = (amp * size.height).coerceAtLeast(3f)
                    drawRoundRect(
                        color = accent.copy(alpha = if (track.muted) 0.25f else 0.65f),
                        topLeft = Offset(i * step + 1f, (size.height - h) / 2f),
                        size = Size((step - 2f).coerceAtLeast(2f), h),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                Text(track.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
        }
    }
}
