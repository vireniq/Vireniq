package com.example.ui.photo

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.StudioProject
import com.example.media.CanvasRenderEngine
import com.example.media.ColorGradingEngine
import com.example.media.MediaExportEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchExportSheet(
    project: StudioProject,
    onDismiss: () -> Unit,
    onExportedBatch: (List<Uri>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var includeWatermark by remember { mutableStateOf(false) } // OFF by default & removable!
    var exporting by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var doneCount by remember { mutableIntStateOf(0) }

    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(12)
    ) { uris ->
        if (uris.isNotEmpty()) pickedUris = uris
    }

    val activeFilterName = remember(project.filterId) {
        ColorGradingEngine.presetById(project.filterId).name
    }

    ModalBottomSheet(onDismissRequest = { if (!exporting) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Batch Photo Export", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Apply current look ($activeFilterName + Adjust/HSL/Retouch) to up to 12 photos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, enabled = !exporting) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Batch Export")
                }
            }

            OutlinedButton(
                onClick = {
                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !exporting,
                modifier = Modifier.fillMaxWidth().testTag("batch_pick_photos_btn")
            ) {
                Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    if (pickedUris.isEmpty()) "  Select 2–12 Photos" else "  Change Selection (${pickedUris.size} photos)"
                )
            }

            if (pickedUris.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pickedUris) { uri ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Selected photo for batch export",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Add Vreniq Watermark", style = MaterialTheme.typography.titleSmall)
                    Text("Off by default — leave off for clean exports", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = includeWatermark,
                    onCheckedChange = { includeWatermark = it },
                    enabled = !exporting
                )
            }

            if (exporting) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text(
                    "Exporting $doneCount / ${pickedUris.size}…",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = {
                    if (pickedUris.isEmpty()) {
                        Toast.makeText(context, "Pick at least 1 photo first", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    exporting = true
                    doneCount = 0
                    progress = 0f
                    scope.launch {
                        val savedUris = mutableListOf<Uri>()
                        withContext(Dispatchers.IO) {
                            pickedUris.forEachIndexed { idx, uri ->
                                runCatching {
                                    val src = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                                        ?: return@runCatching
                                    val combinedAdj = project.adjustments.copy(
                                        brightness = (project.adjustments.brightness + project.retouch.brighten * 0.25f).coerceIn(-1f, 1f),
                                        warmth = (project.adjustments.warmth + project.retouch.warmSkin * 0.22f + (project.hsl.reds + project.hsl.yellows) * 0.12f - project.hsl.blues * 0.12f).coerceIn(-1f, 1f),
                                        sharpness = (project.adjustments.sharpness + project.retouch.clarity * 0.35f - project.retouch.smooth * 0.25f).coerceIn(0f, 1f),
                                        saturation = (project.adjustments.saturation + (project.hsl.reds + project.hsl.greens + project.hsl.blues + project.hsl.magentas) * 0.12f).coerceIn(0f, 2.5f)
                                    )
                                    var bmp = ColorGradingEngine.applyToBitmap(
                                        src,
                                        project.filterId,
                                        project.filterStrength,
                                        combinedAdj
                                    )
                                    if (includeWatermark) {
                                        val wmText = project.exportConfig.customWatermarkText.ifBlank { "VRENIQ" }
                                        bmp = CanvasRenderEngine.stampWatermark(bmp, wmText)
                                    }
                                    val res = MediaExportEngine.saveBitmapToMediaStore(context, bmp, "JPEG", 94)
                                    res.getOrNull()?.let { savedUris += it }
                                }
                                doneCount = idx + 1
                                progress = doneCount.toFloat() / pickedUris.size
                            }
                        }
                        exporting = false
                        if (savedUris.isNotEmpty()) {
                            Toast.makeText(context, "Saved ${savedUris.size} photos to Pictures/Vreniq!", Toast.LENGTH_LONG).show()
                            onExportedBatch(savedUris)
                        } else {
                            Toast.makeText(context, "Batch export failed", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = !exporting && pickedUris.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().testTag("batch_export_start_btn")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Export ${pickedUris.size} Photo${if (pickedUris.size == 1) "" else "s"}")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
