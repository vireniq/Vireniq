package com.example.ui.photo

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AspectRatioPreset
import com.example.ui.components.StudioSliderRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlideshowMakerSheet(
    initialWatermark: Boolean = false,
    onDismiss: () -> Unit,
    onCreateSlideshow: (
        uris: List<Uri>,
        secondsPerSlide: Float,
        ratio: AspectRatioPreset,
        filterId: String,
        includeWatermark: Boolean,
        customWatermarkText: String
    ) -> Unit
) {
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var secondsPerSlide by remember { mutableFloatStateOf(2.5f) }
    var ratio by remember { mutableStateOf(AspectRatioPreset.VERTICAL_9_16) }
    var filterId by remember { mutableStateOf("cinematic") }
    var includeWatermark by remember { mutableStateOf(initialWatermark) }
    var customWatermarkText by remember { mutableStateOf("") }

    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        uris.forEach { u ->
            if (selectedUris.size < 8 && selectedUris.none { it == u }) {
                selectedUris += u
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Photo Slideshow Video", style = MaterialTheme.typography.headlineMedium)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            OutlinedButton(
                onClick = {
                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().testTag("slideshow_pick_photos_btn")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (selectedUris.isEmpty()) "Pick 2–8 Photos" else "Add More Photos (${selectedUris.size}/8)")
            }

            if (selectedUris.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectedUris, key = { it.toString() }) { uri ->
                        Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Slide photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = { selectedUris.remove(uri) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            StudioSliderRow(
                label = "Seconds Per Photo",
                value = secondsPerSlide,
                valueRange = 1.5f..6.0f,
                valueLabel = "%.1fs".format(secondsPerSlide),
                onValueChange = { secondsPerSlide = it }
            )

            Text("Frame Ratio", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        AspectRatioPreset.VERTICAL_9_16,
                        AspectRatioPreset.SQUARE_1_1,
                        AspectRatioPreset.PORTRAIT_4_5,
                        AspectRatioPreset.LANDSCAPE_16_9
                    )
                ) { r ->
                    FilterChip(selected = ratio == r, onClick = { ratio = r }, label = { Text(r.label) })
                }
            }

            Text("Look / Filter", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "normal" to "Natural",
                        "cinematic" to "Cinema",
                        "teal_orange" to "Teal & Gold",
                        "golden" to "Warm",
                        "bw_noir" to "Noir"
                    )
                ) { (id, label) ->
                    FilterChip(selected = filterId == id, onClick = { filterId = id }, label = { Text(label) })
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (includeWatermark) "Watermark ON" else "No Watermark (Clean MP4)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text("Off by default — removable anytime", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = includeWatermark, onCheckedChange = { includeWatermark = it })
                    }
                    if (includeWatermark) {
                        OutlinedTextField(
                            value = customWatermarkText,
                            onValueChange = { customWatermarkText = it.take(28) },
                            label = { Text("Custom @Channel Name (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onCreateSlideshow(
                        selectedUris.toList(),
                        secondsPerSlide,
                        ratio,
                        filterId,
                        includeWatermark,
                        customWatermarkText.trim()
                    )
                    onDismiss()
                },
                enabled = selectedUris.size >= 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("slideshow_export_btn")
            ) {
                Text("Export MP4 Slideshow (${selectedUris.size} photos)")
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
