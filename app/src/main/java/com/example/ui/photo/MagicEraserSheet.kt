package com.example.ui.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.media.ColorGradingEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagicEraserSheet(
    photoUri: Uri,
    onDismiss: () -> Unit,
    onApplied: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var workingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var brushSize by remember { mutableFloatStateOf(0.055f) }
    var processing by remember { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    var activeStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    LaunchedEffect(photoUri) {
        workingBitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(photoUri)?.use { inp ->
                    BitmapFactory.decodeStream(inp)
                }
            }.getOrNull()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Magic Object Eraser", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Brush over wires, blemishes, or objects to remove offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Magic Eraser")
                }
            }

            val bmp = workingBitmap
            if (bmp == null) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val imgAspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.6f, 1.8f)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = Color.Black,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(imgAspect)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Brush over objects to erase",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            activeStroke = listOf(nx to ny)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            activeStroke = activeStroke + (nx to ny)
                                        },
                                        onDragEnd = {
                                            if (activeStroke.isNotEmpty()) {
                                                strokes += activeStroke
                                                activeStroke = emptyList()
                                            }
                                        },
                                        onDragCancel = { activeStroke = emptyList() }
                                    )
                                }
                                .testTag("magic_eraser_canvas")
                        ) {
                            val rPx = minOf(size.width, size.height) * brushSize
                            val paintCol = Color(0xFFFF4D6D).copy(alpha = 0.45f)
                            (strokes + listOf(activeStroke)).forEach { pts ->
                                pts.forEach { (nx, ny) ->
                                    drawCircle(
                                        color = paintCol,
                                        radius = rPx,
                                        center = Offset(nx * size.width, ny * size.height)
                                    )
                                }
                            }
                        }
                        if (processing) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(color = Color.White)
                                    Text("Erasing object…", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Brush", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = brushSize,
                    onValueChange = { brushSize = it },
                    valueRange = 0.025f..0.11f,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                    enabled = strokes.isNotEmpty() && !processing
                ) {
                    Icon(Icons.Rounded.Undo, contentDescription = "Undo last stroke")
                }
                IconButton(
                    onClick = { strokes.clear() },
                    enabled = strokes.isNotEmpty() && !processing
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear mask")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val src = workingBitmap ?: return@Button
                        val allPts = strokes.flatten()
                        if (allPts.isEmpty()) {
                            Toast.makeText(context, "Brush over an area first", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        processing = true
                        scope.launch {
                            val savedUri = withContext(Dispatchers.IO) {
                                runCatching {
                                    val resultBmp = ColorGradingEngine.inpaintRegion(src, allPts, brushSize)
                                    val dir = File(context.filesDir, "captures").apply { mkdirs() }
                                    val file = File(dir, "Vreniq_Erase_${System.currentTimeMillis()}.jpg")
                                    FileOutputStream(file).use { resultBmp.compress(Bitmap.CompressFormat.JPEG, 94, it) }
                                    Uri.fromFile(file)
                                }.getOrNull()
                            }
                            processing = false
                            if (savedUri != null) {
                                Toast.makeText(context, "Object erased!", Toast.LENGTH_SHORT).show()
                                onApplied(savedUri)
                            } else {
                                Toast.makeText(context, "Erase failed — try a smaller brush area", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !processing && strokes.isNotEmpty(),
                    modifier = Modifier.weight(1f).testTag("magic_eraser_apply_btn")
                ) {
                    Text("Erase Object")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
