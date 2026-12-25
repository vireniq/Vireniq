package com.example.ui.photo

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AspectRatioPreset
import com.example.data.CollageLayout
import com.example.ui.components.StudioSliderRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollageMakerSheet(
    initialWatermark: Boolean,
    onDismiss: () -> Unit,
    onSaveCollage: (
        uris: List<Uri>,
        layout: CollageLayout,
        gapPx: Float,
        cornerPx: Float,
        bgHex: String,
        ratio: Float,
        includeWatermark: Boolean
    ) -> Unit
) {
    val layouts = remember { CollageLayout.entries.filter { it != CollageLayout.NONE } }
    var selectedLayout by remember { mutableStateOf(CollageLayout.FOUR_GRID) }
    var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var gapDp by remember { mutableFloatStateOf(8f) }
    var cornerDp by remember { mutableFloatStateOf(12f) }
    var bgHex by remember { mutableStateOf("#FFFFFF") }
    var ratioPreset by remember { mutableStateOf(AspectRatioPreset.SQUARE_1_1) }
    var includeWatermark by remember { mutableStateOf(initialWatermark) }

    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) pickedUris = uris
    }

    val bgColor = try { Color(android.graphics.Color.parseColor(bgHex)) } catch (_: Exception) { Color.White }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Photo Collage Maker", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close collage maker")
                }
            }

            // Live Collage Preview Grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(ratioPreset.ratio.coerceIn(0.56f, 1.8f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .padding(gapDp.dp)
                ) {
                    val slotCount = selectedLayout.slotCount
                    val fallbacks = listOf(R.drawable.img_sample_portrait, R.drawable.img_sample_cinema, R.drawable.img_hero_studio)
                    @Composable
                    fun Slot(idx: Int, mod: Modifier) {
                        val uri = pickedUris.getOrNull(idx)
                        Box(modifier = mod.clip(RoundedCornerShape(cornerDp.dp))) {
                            if (uri != null) {
                                AsyncImage(model = uri, contentDescription = "Collage photo ${idx + 1}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Image(painter = painterResource(fallbacks[idx % fallbacks.size]), contentDescription = "Sample slot", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }

                    when (selectedLayout) {
                        CollageLayout.TWO_H -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                            Slot(0, Modifier.weight(1f).fillMaxHeight())
                            Slot(1, Modifier.weight(1f).fillMaxHeight())
                        }
                        CollageLayout.TWO_V -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                            Slot(0, Modifier.weight(1f).fillMaxWidth())
                            Slot(1, Modifier.weight(1f).fillMaxWidth())
                        }
                        CollageLayout.THREE_TOP -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                            Slot(0, Modifier.weight(1f).fillMaxWidth())
                            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                                Slot(1, Modifier.weight(1f).fillMaxHeight())
                                Slot(2, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                        CollageLayout.FOUR_GRID -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                                Slot(0, Modifier.weight(1f).fillMaxHeight())
                                Slot(1, Modifier.weight(1f).fillMaxHeight())
                            }
                            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                                Slot(2, Modifier.weight(1f).fillMaxHeight())
                                Slot(3, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                        else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                            repeat(3) { r ->
                                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapDp.dp)) {
                                    Slot(r * 2, Modifier.weight(1f).fillMaxHeight())
                                    Slot(r * 2 + 1, Modifier.weight(1f).fillMaxHeight())
                                }
                            }
                        }
                    }
                    if (slotCount == 0) Spacer(Modifier.fillMaxSize())
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(layouts) { layout ->
                    FilterChip(
                        selected = selectedLayout == layout,
                        onClick = { selectedLayout = layout },
                        label = { Text(layout.label) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(AspectRatioPreset.SQUARE_1_1, AspectRatioPreset.PORTRAIT_4_5, AspectRatioPreset.VERTICAL_9_16, AspectRatioPreset.LANDSCAPE_16_9).forEach { r ->
                    FilterChip(selected = ratioPreset == r, onClick = { ratioPreset = r }, label = { Text(r.label) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Frame Color", style = MaterialTheme.typography.labelLarge)
                listOf("#FFFFFF", "#0C0C10", "#FF5A3D", "#26D0E3", "#FFE5D9").forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(android.graphics.Color.parseColor(hex)))
                            .clickable { bgHex = hex }
                    )
                }
            }

            StudioSliderRow("Grid Gap", gapDp, 0f..20f, "${gapDp.toInt()} dp", { gapDp = it })
            StudioSliderRow("Corners", cornerDp, 0f..24f, "${cornerDp.toInt()} dp", { cornerDp = it })

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (includeWatermark) "Watermark ON" else "No Watermark (Clean)", style = MaterialTheme.typography.titleSmall)
                Switch(checked = includeWatermark, onCheckedChange = { includeWatermark = it })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("collage_pick_photos_btn")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedUris.isEmpty()) "Pick Photos" else "${pickedUris.size} Picked")
                }
                Button(
                    onClick = {
                        onSaveCollage(pickedUris, selectedLayout, gapDp * 2.5f, cornerDp * 2.5f, bgHex, ratioPreset.ratio, includeWatermark)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("collage_save_btn")
                ) {
                    Icon(Icons.Rounded.FileUpload, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Collage")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
