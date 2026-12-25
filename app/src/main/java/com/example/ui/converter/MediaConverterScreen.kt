package com.example.ui.converter

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.AudioConvertConfig
import com.example.media.AudioOutFormat
import com.example.media.MediaConverterEngine
import com.example.media.MediaExportEngine
import com.example.media.MediaProbeInfo
import com.example.media.VideoConvertConfig
import com.example.media.VideoOutFormat
import com.example.ui.components.formatTimecode
import com.example.ui.theme.MonoTimecodeStyle
import kotlinx.coroutines.launch

private enum class ConverterTab(val label: String) {
    AUDIO("Audio Converter"),
    VIDEO("Video Converter")
}

@Composable
fun MediaConverterScreen(
    initialVideoUri: Uri? = null,
    onPlayConvertedVideo: (Uri) -> Unit = {},
    onOpenAudioPlayer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember(initialVideoUri) {
        mutableStateOf(if (initialVideoUri != null) ConverterTab.VIDEO else ConverterTab.AUDIO)
    }

    // Audio state
    var audioSourceUri by remember { mutableStateOf<Uri?>(null) }
    var audioProbe by remember { mutableStateOf<MediaProbeInfo?>(null) }
    var audioFormat by remember { mutableStateOf(AudioOutFormat.M4A) }
    var audioBitrate by remember { mutableIntStateOf(192) }
    var audioSampleRate by remember { mutableIntStateOf(44100) }
    var audioChannels by remember { mutableIntStateOf(2) } // 1=Mono, 2=Stereo

    // Video state
    var videoSourceUri by remember(initialVideoUri) { mutableStateOf(initialVideoUri) }
    var videoProbe by remember { mutableStateOf<MediaProbeInfo?>(null) }
    var videoFormat by remember { mutableStateOf(VideoOutFormat.MP4_H264) }
    var videoResHeight by remember { mutableIntStateOf(0) } // 0 = Original
    var videoBitrateMbps by remember { mutableIntStateOf(8) }
    var videoFps by remember { mutableIntStateOf(30) }
    var videoAudioCh by remember { mutableIntStateOf(2) } // 0=Mute, 1=Mono, 2=Stereo

    // Shared conversion status
    var isConverting by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var outputUri by remember { mutableStateOf<Uri?>(null) }
    var outputMime by remember { mutableStateOf("audio/mp4") }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            audioSourceUri = uri
            outputUri = null
            errorText = null
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            videoSourceUri = uri
            outputUri = null
            errorText = null
        }
    }

    LaunchedEffect(audioSourceUri) {
        audioProbe = audioSourceUri?.let { MediaConverterEngine.probeMedia(context, it) }
    }
    LaunchedEffect(videoSourceUri) {
        videoProbe = videoSourceUri?.let { MediaConverterEngine.probeMedia(context, it) }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "Unknown"
        val kb = bytes / 1024f
        val mb = kb / 1024f
        return if (mb >= 1f) "${"%.1f".format(mb)} MB" else "${kb.toInt()} KB"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tab switcher
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConverterTab.entries.forEach { tab ->
                    val sel = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(enabled = !isConverting) {
                                activeTab = tab
                                outputUri = null
                                errorText = null
                            }
                            .testTag("converter_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (tab == ConverterTab.AUDIO) Icons.Rounded.AudioFile else Icons.Rounded.VideoFile,
                                null,
                                tint = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        if (activeTab == ConverterTab.AUDIO) {
            item {
                SourceCard(
                    title = audioProbe?.name ?: "Select Audio or Video File",
                    subtitle = audioProbe?.let {
                        val chLabel = if (it.channels == 1) "Mono" else if (it.channels >= 2) "Stereo (${it.channels}ch)" else "Audio"
                        "${formatTimecode(it.durationMs)} • ${formatBytes(it.sizeBytes)} • ${it.sampleRateHz} Hz • $chLabel"
                    } ?: "Supports MP3, WAV, M4A, OGG, FLAC, Opus & extracts audio from MP4/MKV",
                    buttonLabel = if (audioSourceUri == null) "Pick Audio / Video" else "Change File",
                    onPick = { audioPicker.launch(arrayOf("audio/*", "video/*")) }
                )
            }

            item {
                SettingsCard("Output Format & Quality") {
                    Text("Format", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AudioOutFormat.entries) { fmt ->
                            FilterChip(
                                selected = audioFormat == fmt,
                                onClick = { audioFormat = fmt },
                                label = { Text(fmt.label) },
                                modifier = Modifier.testTag("audio_fmt_${fmt.name.lowercase()}")
                            )
                        }
                    }
                    Text(audioFormat.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (audioFormat != AudioOutFormat.WAV) {
                        Text("Audio Bitrate", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(64, 96, 128, 192, 256, 320)) { kbps ->
                                FilterChip(
                                    selected = audioBitrate == kbps,
                                    onClick = { audioBitrate = kbps },
                                    label = { Text("$kbps kbps") }
                                )
                            }
                        }
                    }

                    Text("Sample Rate", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(22050, 44100, 48000).forEach { sr ->
                            FilterChip(
                                selected = audioSampleRate == sr,
                                onClick = { audioSampleRate = sr },
                                label = { Text("${sr / 1000.0} kHz".replace(".0", "")) }
                            )
                        }
                    }

                    Text("Channels (Real PCM Mixing)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = audioChannels == 1,
                            onClick = { audioChannels = 1 },
                            label = { Text("Mono (1 ch)") },
                            modifier = Modifier.testTag("audio_ch_mono")
                        )
                        FilterChip(
                            selected = audioChannels == 2,
                            onClick = { audioChannels = 2 },
                            label = { Text("Stereo (2 ch)") },
                            modifier = Modifier.testTag("audio_ch_stereo")
                        )
                    }

                    Text(
                        "Honest codec note: Android decodes MP3 genuinely into M4A (AAC up to 320 kbps), lossless WAV, OGG Opus, or 3GP. Native Android lacks a built-in MP3 encoder, so we never fake-rename files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        val src = audioSourceUri ?: return@Button
                        isConverting = true
                        progress = 0f
                        outputUri = null
                        errorText = null
                        outputMime = audioFormat.mime
                        scope.launch {
                            val res = MediaConverterEngine.convertAudio(
                                context = context,
                                sourceUri = src,
                                config = AudioConvertConfig(audioFormat, audioBitrate, audioSampleRate, audioChannels),
                                onProgress = { p, msg ->
                                    progress = p
                                    statusText = msg
                                }
                            )
                            isConverting = false
                            res.fold(
                                onSuccess = { uri ->
                                    outputUri = uri
                                    Toast.makeText(context, "Saved to Music/Vreniq!", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { err ->
                                    errorText = err.localizedMessage ?: "Audio conversion failed."
                                }
                            )
                        }
                    },
                    enabled = audioSourceUri != null && !isConverting,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("convert_audio_start_btn")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Convert to ${audioFormat.label}", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            item {
                SourceCard(
                    title = videoProbe?.name ?: "Select Video File",
                    subtitle = videoProbe?.let {
                        val resLbl = if (it.width > 0 && it.height > 0) "${it.width}×${it.height}" else "Video"
                        "${formatTimecode(it.durationMs)} • ${formatBytes(it.sizeBytes)} • $resLbl"
                    } ?: "Supports MP4, MKV, MOV, WEBM, 3GP — genuine Media3 hardware/software re-encoding",
                    buttonLabel = if (videoSourceUri == null) "Pick Video" else "Change Video",
                    onPick = { videoPicker.launch(arrayOf("video/*")) }
                )
            }

            item {
                SettingsCard("Video Format, Bitrate & Audio") {
                    Text("Output Format", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VideoOutFormat.entries) { fmt ->
                            FilterChip(
                                selected = videoFormat == fmt,
                                onClick = { videoFormat = fmt },
                                label = { Text(fmt.label) },
                                modifier = Modifier.testTag("video_fmt_${fmt.name.lowercase()}")
                            )
                        }
                    }
                    Text(videoFormat.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Text("Resolution", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0 to "Original", 480 to "480p", 720 to "720p", 1080 to "1080p", 1440 to "2K", 2160 to "4K")) { (h, lbl) ->
                            FilterChip(selected = videoResHeight == h, onClick = { videoResHeight = h }, label = { Text(lbl) })
                        }
                    }

                    Text("Video Bitrate", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(2, 4, 8, 12, 16, 24, 35)) { mbps ->
                            FilterChip(selected = videoBitrateMbps == mbps, onClick = { videoBitrateMbps = mbps }, label = { Text("$mbps Mbps") })
                        }
                    }

                    Text("Frame Rate (FPS)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(24, 30, 60).forEach { fps ->
                            FilterChip(selected = videoFps == fps, onClick = { videoFps = fps }, label = { Text("$fps fps") })
                        }
                    }

                    Text("Audio Channels", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = videoAudioCh == 2, onClick = { videoAudioCh = 2 }, label = { Text("Stereo") })
                        FilterChip(selected = videoAudioCh == 1, onClick = { videoAudioCh = 1 }, label = { Text("Mono") })
                        FilterChip(selected = videoAudioCh == 0, onClick = { videoAudioCh = 0 }, label = { Text("Mute Audio") })
                    }

                    Text(
                        "Honest container note: MKV/MOV/WEBM inputs convert cleanly into genuine MP4 (H.264/HEVC) or 3GP. Android's built-in muxer does not write MKV natively, so we never fake-rename extensions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        val src = videoSourceUri ?: return@Button
                        isConverting = true
                        progress = 0f
                        outputUri = null
                        errorText = null
                        outputMime = videoFormat.mime
                        scope.launch {
                            val res = MediaConverterEngine.convertVideo(
                                context = context,
                                sourceUri = src,
                                config = VideoConvertConfig(videoFormat, videoResHeight, videoBitrateMbps, videoFps, videoAudioCh),
                                onProgress = { p, msg ->
                                    progress = p
                                    statusText = msg
                                }
                            )
                            isConverting = false
                            res.fold(
                                onSuccess = { uri ->
                                    outputUri = uri
                                    Toast.makeText(context, "Saved to Movies/Vreniq!", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { err ->
                                    errorText = err.localizedMessage ?: "Video conversion failed."
                                }
                            )
                        }
                    },
                    enabled = videoSourceUri != null && !isConverting,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("convert_video_start_btn")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Convert to ${videoFormat.label}", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Progress Card
        if (isConverting) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(statusText, style = MaterialTheme.typography.bodyMedium)
                            Text("${(progress * 100).toInt()}%", style = MonoTimecodeStyle)
                        }
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp))
                    }
                }
            }
        }

        // Error Card
        errorText?.let { err ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                }
            }
        }

        // Success Result Card
        outputUri?.let { uri ->
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                if (activeTab == ConverterTab.AUDIO) "Saved to Music/Vreniq!" else "Saved to Movies/Vreniq!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { MediaExportEngine.launchShareSheet(context, uri, outputMime) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (activeTab == ConverterTab.VIDEO) onPlayConvertedVideo(uri)
                                    else onOpenAudioPlayer()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (activeTab == ConverterTab.VIDEO) "Play Video" else "Open Player")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onPick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth().testTag("converter_pick_file_btn")) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
