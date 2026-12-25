package com.example.ui.music

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AudioTrackItem
import com.example.data.EqPreset
import com.example.data.StudioProject
import com.example.data.TtsGender
import com.example.data.TtsVoiceStyle
import com.example.data.VoiceEffectPreset
import com.example.media.AudioProcessorEngine
import com.example.media.ColorGradingEngine
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.formatTimecode
import com.example.ui.theme.LocalTrackColors
import com.example.ui.theme.MonoTimecodeStyle
import androidx.compose.material3.OutlinedTextField
import java.io.File

@Composable
fun MusicEditorScreen(
    project: StudioProject,
    extractingAudio: Boolean,
    isAudioPlaying: Boolean = false,
    onToggleMixPlay: () -> Unit = {},
    onExportAudio: () -> Unit = {},
    onGenerateTts: (String, VoiceEffectPreset, TtsVoiceStyle?) -> Unit = { _, _, _ -> },
    onAutoDetectBeats: () -> Unit = {},
    onExtractFromVideo: (Uri) -> Unit,
    onImportAudio: (Uri) -> Unit,
    onAddVoiceoverTrack: (AudioTrackItem) -> Unit,
    onUpdateTrack: (String, (AudioTrackItem) -> AudioTrackItem) -> Unit,
    onSplitTrack: (String) -> Unit,
    onDeleteTrack: (String) -> Unit,
    onAddSfx: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val trackColors = LocalTrackColors.current
    var selectedTrackId by remember(project.audioTracks.size) {
        mutableStateOf(project.audioTracks.firstOrNull()?.id)
    }
    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeRecFile by remember { mutableStateOf<File?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }

    val videoExtractorPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onExtractFromVideo(uri) }

    val audioFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportAudio(uri) }

    fun toggleVoiceRecord() {
        if (isRecordingVoice) {
            try {
                activeRecorder?.stop()
                activeRecorder?.release()
            } catch (_: Exception) {}
            activeRecorder = null
            isRecordingVoice = false
            activeRecFile?.let { file ->
                onAddVoiceoverTrack(
                    AudioTrackItem(
                        label = "Voiceover",
                        sourceKind = "VOICEOVER",
                        uriString = Uri.fromFile(file).toString(),
                        trimEndMs = 8000L,
                        fadeInMs = 200L,
                        fadeOutMs = 300L,
                        noiseReduceEnabled = true,
                        eqPreset = EqPreset.VOCAL_CLEAR,
                        waveformPeaks = ColorGradingEngine.generateWaveformSeed(file.name, 56)
                    )
                )
                Toast.makeText(context, "Voiceover saved to mixer!", Toast.LENGTH_SHORT).show()
            }
            activeRecFile = null
        } else {
            try {
                val (rec, file) = AudioProcessorEngine.createVoiceRecorder(context)
                activeRecorder = rec
                activeRecFile = file
                isRecordingVoice = true
            } catch (e: Exception) {
                Toast.makeText(context, "Mic error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) toggleVoiceRecord()
        else Toast.makeText(context, "Microphone permission is required for voiceover.", Toast.LENGTH_SHORT).show()
    }

    DisposableEffect(Unit) {
        onDispose {
            try { activeRecorder?.release() } catch (_: Exception) {}
        }
    }

    val selectedTrack = project.audioTracks.firstOrNull { it.id == selectedTrackId } ?: project.audioTracks.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Music & Audio Mixer", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Extract, fade, EQ, pitch, mix & export M4A.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onToggleMixPlay,
                        modifier = Modifier.testTag("music_play_mix_btn")
                    ) {
                        Icon(
                            imageVector = if (isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isAudioPlaying) "Stop mix preview" else "Play mix preview",
                            tint = trackColors.audioTrack
                        )
                    }
                    IconButton(
                        onClick = onExportAudio,
                        modifier = Modifier.testTag("music_export_m4a_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Export mixed M4A audio",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Action Buttons Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        videoExtractorPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).testTag("music_extract_btn")
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Gallery", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).testTag("music_import_btn")
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Files", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (ok) toggleVoiceRecord() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecordingVoice) Color(0xFFE03131) else trackColors.audioTrack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).testTag("music_voiceover_btn")
                ) {
                    Icon(if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isRecordingVoice) "Stop" else "Voice", style = MaterialTheme.typography.labelLarge)
                }
            }
            if (extractingAudio) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        // AI Text-to-Speech (TTS) Voiceover & Auto Beat Sync
        item {
            var ttsScript by remember { mutableStateOf("") }
            var ttsGender by remember { mutableStateOf(TtsGender.ALL) }
            var ttsStyle by remember { mutableStateOf(TtsVoiceStyle.MALE_CLEAR) }
            var ttsVoice by remember { mutableStateOf(VoiceEffectPreset.NORMAL) }
            val visibleStyles = remember(ttsGender) {
                if (ttsGender == TtsGender.ALL) TtsVoiceStyle.entries
                else TtsVoiceStyle.entries.filter { it.gender == ttsGender }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Text-to-Speech Voiceover", style = MaterialTheme.typography.titleMedium)
                        FilterChip(
                            selected = project.beatMarkersMs.isNotEmpty(),
                            onClick = onAutoDetectBeats,
                            label = { Text(if (project.beatMarkersMs.isEmpty()) "Auto Beats" else "${project.beatMarkersMs.size} Beats") },
                            modifier = Modifier.testTag("music_auto_beats_btn")
                        )
                    }
                    OutlinedTextField(
                        value = ttsScript,
                        onValueChange = { ttsScript = it },
                        placeholder = { Text("Type narration to generate voiceover...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("music_tts_input")
                    )

                    // Gender selector: All / Male (5 styles) / Female (5 styles)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Voice:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TtsGender.entries.forEach { g ->
                            FilterChip(
                                selected = ttsGender == g,
                                onClick = {
                                    ttsGender = g
                                    if (g != TtsGender.ALL && ttsStyle.gender != g) {
                                        ttsStyle = TtsVoiceStyle.entries.first { it.gender == g }
                                    }
                                },
                                label = { Text(g.label) },
                                modifier = Modifier.testTag("tts_gender_${g.name.lowercase()}")
                            )
                        }
                    }

                    // 5 Male & 5 Female voice styles
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(visibleStyles, key = { it.name }) { st ->
                            FilterChip(
                                selected = ttsStyle == st,
                                onClick = { ttsStyle = st },
                                label = { Text(st.label) },
                                modifier = Modifier.testTag("tts_style_${st.name.lowercase()}")
                            )
                        }
                    }

                    Text("Effect FX:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(VoiceEffectPreset.entries) { vp ->
                            FilterChip(
                                selected = ttsVoice == vp,
                                onClick = { ttsVoice = vp },
                                label = { Text(vp.label) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (ttsScript.isNotBlank()) {
                                onGenerateTts(ttsScript.trim(), ttsVoice, ttsStyle)
                                ttsScript = ""
                            }
                        },
                        enabled = !extractingAudio,
                        modifier = Modifier.fillMaxWidth().testTag("music_tts_generate_btn")
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate ${ttsStyle.label} (${ttsVoice.label})")
                    }
                }
            }
        }

        // Synthesized SFX & Beats Shelf
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Beats & Sound Effects", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            "LOFI_BEAT" to "Lo-Fi Beat",
                            "BASS_DROP" to "Bass Drop",
                            "WHOOSH" to "Whoosh",
                            "POP" to "UI Pop",
                            "CINEMA_HIT" to "Cinema Hit"
                        )
                    ) { (kind, label) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAddSfx(kind, label) }
                                .testTag("sfx_$kind"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = trackColors.audioTrack, modifier = Modifier.size(16.dp))
                                Text(label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Multi-Track Waveform Cards
        items(project.audioTracks, key = { it.id }) { track ->
            val selected = track.id == selectedTrack?.id
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { selectedTrackId = track.id }
                    .testTag("audio_track_${track.id}"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) trackColors.audioTrack else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${track.sourceKind} • ${formatTimecode(track.durationMs)} • Vol ${(track.volume * 100).toInt()}%",
                                style = MonoTimecodeStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onUpdateTrack(track.id) { it.copy(muted = !it.muted) } }) {
                            Icon(
                                if (track.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Toggle mute",
                                tint = if (track.muted) MaterialTheme.colorScheme.error else trackColors.audioTrack
                            )
                        }
                        IconButton(onClick = { onSplitTrack(track.id) }) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = "Split audio track")
                        }
                        IconButton(onClick = { onDeleteTrack(track.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete audio track")
                        }
                    }

                    // Waveform with visible Fade In & Fade Out curve lines!
                    WaveformFadeView(
                        track = track,
                        color = trackColors.audioTrack,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    )
                }
            }
        }

        // Selected Track Mixer Console
        selectedTrack?.let { tr ->
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Mixer Console — ${tr.label}", style = MaterialTheme.typography.titleLarge)

                        StudioSliderRow("Volume", tr.volume, 0f..2f, "${(tr.volume * 100).toInt()}%", { v ->
                            onUpdateTrack(tr.id) { it.copy(volume = v) }
                        })
                        StudioSliderRow("Fade In", tr.fadeInMs.toFloat(), 0f..5000f, "${"%.1f".format(tr.fadeInMs / 1000f)}s", { v ->
                            onUpdateTrack(tr.id) { it.copy(fadeInMs = v.toLong()) }
                        })
                        StudioSliderRow("Fade Out", tr.fadeOutMs.toFloat(), 0f..5000f, "${"%.1f".format(tr.fadeOutMs / 1000f)}s", { v ->
                            onUpdateTrack(tr.id) { it.copy(fadeOutMs = v.toLong()) }
                        })
                        StudioSliderRow("Pan (L / R)", tr.pan, -1f..1f, if (tr.pan < -0.05f) "L ${(-tr.pan * 100).toInt()}" else if (tr.pan > 0.05f) "R ${(tr.pan * 100).toInt()}" else "Center", { v ->
                            onUpdateTrack(tr.id) { it.copy(pan = v) }
                        })
                        StudioSliderRow("Pitch", tr.pitchSemitones, -12f..12f, "%+.0f st".format(tr.pitchSemitones), { v ->
                            onUpdateTrack(tr.id) { it.copy(pitchSemitones = v) }
                        })
                        StudioSliderRow("Speed", tr.speed, 0.5f..2f, "%.2f×".format(tr.speed), { v ->
                            onUpdateTrack(tr.id) { it.copy(speed = v) }
                        })

                        Text("Voice Changer Preset", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VoiceEffectPreset.entries) { vp ->
                                FilterChip(
                                    selected = tr.voiceEffect == vp,
                                    onClick = { onUpdateTrack(tr.id) { it.copy(voiceEffect = vp) } },
                                    label = { Text(vp.label) },
                                    modifier = Modifier.testTag("voice_fx_${vp.name.lowercase()}")
                                )
                            }
                        }

                        Text("EQ Preset", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(EqPreset.entries) { eq ->
                                FilterChip(
                                    selected = tr.eqPreset == eq,
                                    onClick = { onUpdateTrack(tr.id) { it.copy(eqPreset = eq) } },
                                    label = { Text(eq.label) }
                                )
                            }
                        }

                        val maxTrim = maxOf(tr.trimEndMs, 15000L).toFloat()
                        StudioSliderRow("Trim Start", tr.trimStartMs.toFloat(), 0f..(tr.trimEndMs - 500L).coerceAtLeast(500L).toFloat(), formatTimecode(tr.trimStartMs), { v ->
                            onUpdateTrack(tr.id) { it.copy(trimStartMs = v.toLong()) }
                        })
                        StudioSliderRow("Trim End", tr.trimEndMs.toFloat(), (tr.trimStartMs + 500L).toFloat()..maxTrim, formatTimecode(tr.trimEndMs), { v ->
                            onUpdateTrack(tr.id) { it.copy(trimEndMs = v.toLong()) }
                        })

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (tr.enhancedQuality) trackColors.audioTrack.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (tr.enhancedQuality) trackColors.audioTrack else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Studio Audio Quality Enhancer", style = MaterialTheme.typography.titleSmall)
                                    Text("Boosts vocal clarity, warmth, presence & clean loudness", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = tr.enhancedQuality,
                                    onCheckedChange = { on -> onUpdateTrack(tr.id) { it.copy(enhancedQuality = on, noiseReduceEnabled = on || it.noiseReduceEnabled) } },
                                    modifier = Modifier.testTag("audio_enhancer_switch")
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Duck under Voiceover", style = MaterialTheme.typography.titleSmall)
                                Text("Lowers music to ~32% whenever voiceover or TTS plays", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = tr.duckingEnabled,
                                onCheckedChange = { on -> onUpdateTrack(tr.id) { it.copy(duckingEnabled = on) } },
                                modifier = Modifier.testTag("audio_ducking_switch")
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Vocal Isolation & Noise Reducer", style = MaterialTheme.typography.titleSmall)
                                Text("Cuts low rumble & hiss, lifts speech clarity (1–4 kHz)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = tr.noiseReduceEnabled,
                                onCheckedChange = { on -> onUpdateTrack(tr.id) { it.copy(noiseReduceEnabled = on) } },
                                modifier = Modifier.testTag("audio_noise_reduce_switch")
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Loop Track", style = MaterialTheme.typography.titleSmall)
                            Switch(checked = tr.looped, onCheckedChange = { on -> onUpdateTrack(tr.id) { it.copy(looped = on) } })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveformFadeView(
    track: AudioTrackItem,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.08f))) {
        val peaks = track.waveformPeaks.ifEmpty { List(48) { 0.45f } }
        val step = size.width / peaks.size
        val dur = track.durationMs.coerceAtLeast(1000L).toFloat()
        val fadeInFrac = (track.fadeInMs / dur).coerceIn(0f, 0.45f)
        val fadeOutFrac = (track.fadeOutMs / dur).coerceIn(0f, 0.45f)

        peaks.forEachIndexed { idx, amp ->
            val xFrac = idx.toFloat() / peaks.size
            val env = when {
                fadeInFrac > 0f && xFrac < fadeInFrac -> xFrac / fadeInFrac
                fadeOutFrac > 0f && xFrac > (1f - fadeOutFrac) -> (1f - xFrac) / fadeOutFrac
                else -> 1f
            }.coerceIn(0.08f, 1f)
            val barH = (amp * env * size.height * 0.82f).coerceAtLeast(3f)
            drawRoundRect(
                color = color.copy(alpha = if (track.muted) 0.22f else 0.78f),
                topLeft = Offset(idx * step + 1.5f, (size.height - barH) / 2f),
                size = Size((step - 3f).coerceAtLeast(2f), barH),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }

        // Draw smooth Fade-In & Fade-Out overlay curves
        val path = Path().apply {
            moveTo(0f, size.height)
            lineTo(size.width * fadeInFrac, size.height * 0.08f)
            lineTo(size.width * (1f - fadeOutFrac), size.height * 0.08f)
            lineTo(size.width, size.height)
        }
        drawPath(path, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 2.5f))
    }
}
