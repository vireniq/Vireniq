package com.example.ui.export

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ExportConfig
import com.example.data.ProjectKind
import com.example.data.StudioProject
import com.example.media.DeviceEncoderCaps
import com.example.media.MediaExportEngine
import com.example.ui.components.StudioSliderRow
import com.example.ui.theme.MonoTimecodeStyle
import com.example.viewmodel.ExportUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    project: StudioProject,
    encoderCaps: DeviceEncoderCaps,
    exportState: ExportUiState,
    onDismiss: () -> Unit,
    onStartExport: (ExportConfig) -> Unit,
    onResetState: () -> Unit
) {
    val context = LocalContext.current
    var config by remember(project.id) { mutableStateOf(project.exportConfig) }
    val isPhoto = project.kind == ProjectKind.PHOTO || project.clips.none { !it.uriString.isNullOrBlank() }

    ModalBottomSheet(
        onDismissRequest = {
            if (exportState !is ExportUiState.Exporting) {
                onResetState()
                onDismiss()
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        if (isPhoto) "Save & Share Image" else "Export Video",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        "Device hardware max: ${encoderCaps.maxSupportedLabel}" +
                            if (encoderCaps.supportsHevc) " • HEVC ready" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onResetState(); onDismiss() }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close export sheet")
                }
            }

            when (exportState) {
                is ExportUiState.Exporting -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(exportState.status, style = MaterialTheme.typography.titleMedium)
                            LinearProgressIndicator(
                                progress = { exportState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                            Text(
                                "${(exportState.progress * 100).toInt()}%",
                                style = MonoTimecodeStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                is ExportUiState.Done -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(exportState.label, style = MaterialTheme.typography.titleMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { MediaExportEngine.launchShareSheet(context, exportState.uri, exportState.mimeType, "com.instagram.android") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Reels") }
                                OutlinedButton(
                                    onClick = { MediaExportEngine.launchShareSheet(context, exportState.uri, exportState.mimeType, "com.google.android.youtube") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Shorts") }
                                OutlinedButton(
                                    onClick = { MediaExportEngine.launchShareSheet(context, exportState.uri, exportState.mimeType, "com.whatsapp") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("WhatsApp") }
                            }
                            Button(
                                onClick = { MediaExportEngine.launchShareSheet(context, exportState.uri, exportState.mimeType) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Everywhere")
                            }
                        }
                    }
                }

                is ExportUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(exportState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    Button(onClick = { onStartExport(config) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Retry Export")
                    }
                }

                ExportUiState.Idle -> {
                    if (isPhoto) {
                        Text("Image Format", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("JPEG", "PNG", "WebP", "GIF").forEach { fmt ->
                                FilterChip(
                                    selected = config.imageFormat == fmt,
                                    onClick = { config = config.copy(imageFormat = fmt) },
                                    label = { Text(fmt) },
                                    modifier = Modifier.testTag("export_fmt_$fmt")
                                )
                            }
                        }
                        if (config.imageFormat != "GIF") {
                            StudioSliderRow(
                                label = "Compression Quality",
                                value = config.imageQuality.toFloat(),
                                valueRange = 60f..100f,
                                valueLabel = "${config.imageQuality}%",
                                onValueChange = { config = config.copy(imageQuality = it.toInt()) }
                            )
                        } else {
                            Text(
                                "Exports a smooth looping animated GIF89a straight to Pictures/Vreniq.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text("Resolution", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("720p", "1080p", "2K", "4K").forEach { res ->
                                FilterChip(
                                    selected = config.resolution == res,
                                    onClick = { config = config.copy(resolution = res) },
                                    label = { Text(res) },
                                    modifier = Modifier.testTag("export_res_$res")
                                )
                            }
                        }
                        Text("Frame Rate & Codec", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(24, 30, 60).forEach { fps ->
                                FilterChip(
                                    selected = config.fps == fps,
                                    onClick = { config = config.copy(fps = fps) },
                                    label = { Text("${fps} fps") }
                                )
                            }
                            listOf("H.264", "HEVC").forEach { codec ->
                                FilterChip(
                                    selected = config.codec == codec,
                                    enabled = codec != "HEVC" || encoderCaps.supportsHevc,
                                    onClick = { config = config.copy(codec = codec) },
                                    label = { Text(codec) }
                                )
                            }
                        }
                        StudioSliderRow(
                            label = "Video Bitrate",
                            value = config.bitrateMbps.toFloat(),
                            valueRange = 4f..80f,
                            valueLabel = "${config.bitrateMbps} Mbps",
                            onValueChange = { config = config.copy(bitrateMbps = it.toInt()) }
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Estimated file size", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "~${"%.1f".format(config.estimateSizeMb(project.totalDurationMs))} MB",
                                    style = MonoTimecodeStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onStartExport(config.copy(imageFormat = "GIF")) },
                            modifier = Modifier.fillMaxWidth().testTag("export_video_gif_btn")
                        ) {
                            Text("Save Quick Animated GIF")
                        }
                    }

                    // Watermark toggle — OFF by default & removable anytime, plus optional custom @Channel name
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (config.includeWatermark) "Watermark ON" else "No Watermark (Clean Export)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "Toggle off anytime to export completely watermark-free",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                androidx.compose.material3.Switch(
                                    checked = config.includeWatermark,
                                    onCheckedChange = { config = config.copy(includeWatermark = it) },
                                    modifier = Modifier.testTag("export_watermark_switch")
                                )
                            }
                            if (config.includeWatermark) {
                                androidx.compose.material3.OutlinedTextField(
                                    value = config.customWatermarkText,
                                    onValueChange = { config = config.copy(customWatermarkText = it.take(28)) },
                                    label = { Text("Custom @Channel Logo Text (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("export_custom_watermark_input")
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onStartExport(config) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_export_btn")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isPhoto) "Save to Gallery" else "Export ${config.resolution} • ${config.fps}fps")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
