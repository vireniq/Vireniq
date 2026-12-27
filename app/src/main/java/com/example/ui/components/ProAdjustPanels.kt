package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BeautyRetouch
import com.example.data.HslAdjustment
import com.example.data.VideoFxPreset
import kotlin.math.roundToInt

@Composable
fun HslColorMixerPanel(
    hsl: HslAdjustment,
    onChange: (HslAdjustment) -> Unit
) {
    var channel by remember { mutableStateOf("reds") }
    val channels = listOf(
        Triple("reds", "Red", Color(0xFFE53935)),
        Triple("yellows", "Yellow", Color(0xFFFDD835)),
        Triple("greens", "Green", Color(0xFF43A047)),
        Triple("blues", "Blue", Color(0xFF1E88E5)),
        Triple("magentas", "Pink", Color(0xFFD81B60))
    )
    val currentVal = when (channel) {
        "reds" -> hsl.reds
        "yellows" -> hsl.yellows
        "greens" -> hsl.greens
        "blues" -> hsl.blues
        else -> hsl.magentas
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("HSL Selective Color Mixer", style = MaterialTheme.typography.titleSmall)
            FilterChip(
                selected = false,
                onClick = { onChange(HslAdjustment()) },
                label = { Text("Reset") },
                leadingIcon = { Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp)) }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            channels.forEach { (id, label, color) ->
                FilterChip(
                    selected = channel == id,
                    onClick = { channel = id },
                    label = { Text(label) },
                    leadingIcon = {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                    }
                )
            }
        }
        StudioSliderRow(
            label = "${channels.first { it.first == channel }.second} Vibrance",
            value = currentVal,
            valueRange = -1f..1f,
            valueLabel = "%+d%%".format((currentVal * 100).roundToInt()),
            onValueChange = { v ->
                onChange(
                    when (channel) {
                        "reds" -> hsl.copy(reds = v)
                        "yellows" -> hsl.copy(yellows = v)
                        "greens" -> hsl.copy(greens = v)
                        "blues" -> hsl.copy(blues = v)
                        else -> hsl.copy(magentas = v)
                    }
                )
            }
        )
    }
}

@Composable
fun BeautyRetouchPanel(
    retouch: BeautyRetouch,
    onChange: (BeautyRetouch) -> Unit,
    bgReplaceUri: String?,
    onPickBgReplace: (Uri?) -> Unit
) {
    val bgPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickBgReplace(uri) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14161C))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Skin Retouch & BG Replace",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xFF20232C),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onChange(BeautyRetouch()) }
            ) {
                Text(
                    "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0E0F13)
                ),
                modifier = Modifier.testTag("pick_bg_replace_btn")
            ) {
                Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (bgReplaceUri == null) "Replace BG Photo" else "Change BG Photo",
                    fontWeight = FontWeight.Bold
                )
            }
            if (bgReplaceUri != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFF3B5C).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(0xFFFF3B5C).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPickBgReplace(null) }
                ) {
                    Text(
                        "Clear BG",
                        color = Color(0xFFFF8FA3),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
        StudioSliderRow("Skin Smooth", retouch.smooth, 0f..1f, "${(retouch.smooth * 100).roundToInt()}%", { onChange(retouch.copy(smooth = it)) })
        StudioSliderRow("Face Brighten", retouch.brighten, 0f..1f, "${(retouch.brighten * 100).roundToInt()}%", { onChange(retouch.copy(brighten = it)) })
        StudioSliderRow("Clarity", retouch.clarity, 0f..1f, "${(retouch.clarity * 100).roundToInt()}%", { onChange(retouch.copy(clarity = it)) })
        StudioSliderRow("Warm Glow", retouch.warmSkin, 0f..1f, "${(retouch.warmSkin * 100).roundToInt()}%", { onChange(retouch.copy(warmSkin = it)) })
    }
}

@Composable
fun FreehandCropPanel(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    onChange: (Float, Float, Float, Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Custom Crop Framing", style = MaterialTheme.typography.titleSmall)
            FilterChip(selected = false, onClick = { onChange(0f, 0f, 1f, 1f) }, label = { Text("Reset") })
        }
        StudioSliderRow("Left", left, 0f..0.4f, "${(left * 100).roundToInt()}%", { onChange(it, top, right, bottom) })
        StudioSliderRow("Top", top, 0f..0.4f, "${(top * 100).roundToInt()}%", { onChange(left, it, right, bottom) })
        StudioSliderRow("Right", 1f - right, 0f..0.4f, "${((1f - right) * 100).roundToInt()}%", { onChange(left, top, 1f - it, bottom) })
        StudioSliderRow("Bottom", 1f - bottom, 0f..0.4f, "${((1f - bottom) * 100).roundToInt()}%", { onChange(left, top, right, 1f - it) })
    }
}

@Composable
fun FxPickerPanel(
    activeFx: VideoFxPreset,
    intensity: Float,
    onSelectFx: (VideoFxPreset) -> Unit,
    onIntensityChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Live Video FX Pack", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VideoFxPreset.entries) { fx ->
                FilterChip(
                    selected = activeFx == fx,
                    onClick = { onSelectFx(fx) },
                    label = { Text(fx.label) },
                    modifier = Modifier.testTag("vfx_${fx.name.lowercase()}")
                )
            }
        }
        if (activeFx != VideoFxPreset.NONE) {
            StudioSliderRow("FX Intensity", intensity, 0.2f..1f, "${(intensity * 100).roundToInt()}%", onIntensityChange)
        }
    }
}

@Composable
fun DoodleToolPanel(
    isMosaic: Boolean,
    colorHex: String,
    widthDp: Float,
    strokeCount: Int,
    onModeChange: (Boolean) -> Unit,
    onColorChange: (String) -> Unit,
    onWidthChange: (Float) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit
) {
    val swatches = listOf("#FF5A3D", "#FFD600", "#00F5FF", "#00E676", "#E1306C", "#FFFFFF", "#111116")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = !isMosaic,
                onClick = { onModeChange(false) },
                label = { Text("Draw Brush") },
                leadingIcon = { Icon(Icons.Rounded.Brush, null, modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = isMosaic,
                onClick = { onModeChange(true) },
                label = { Text("Mosaic Blur") },
                leadingIcon = { Icon(Icons.Rounded.GridOn, null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("mosaic_brush_chip")
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = onUndo, enabled = strokeCount > 0) {
                Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = onClear, enabled = strokeCount > 0) {
                Icon(Icons.Rounded.Clear, null, modifier = Modifier.size(16.dp))
            }
        }
        if (!isMosaic) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(swatches) { hex ->
                    val c = try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { Color.Red }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                if (colorHex == hex) 2.5.dp else 1.dp,
                                if (colorHex == hex) MaterialTheme.colorScheme.primary else Color.Gray,
                                CircleShape
                            )
                            .clickable { onColorChange(hex) }
                    )
                }
            }
        } else {
            Text(
                "Drag directly over any face, number plate, or text on the preview to blur/pixelate it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StudioSliderRow("Brush Size", widthDp, 3f..22f, "${widthDp.roundToInt()} dp", onWidthChange)
    }
}
