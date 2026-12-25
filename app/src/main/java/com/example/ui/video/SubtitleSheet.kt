package com.example.ui.video

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.TextFontStyle
import com.example.data.TextOverlay
import java.util.Locale
import java.util.UUID

private data class TimedCaptionStyle(
    val id: String,
    val label: String,
    val textHex: String,
    val bgHex: String,
    val pill: Boolean,
    val font: TextFontStyle
)

private val captionStyles = listOf(
    TimedCaptionStyle("bold_yellow", "Reels Gold", "#FFD600", "#111116", true, TextFontStyle.BOLD),
    TimedCaptionStyle("clean_white", "Clean Pill", "#FFFFFF", "#000000", true, TextFontStyle.SANS),
    TimedCaptionStyle("neon_cyan", "Neon Cyan", "#00F5FF", "#0A1424", true, TextFontStyle.CONDENSED),
    TimedCaptionStyle("minimal", "Minimal Outline", "#FFFFFF", "#000000", false, TextFontStyle.BOLD)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleSheet(
    totalDurationMs: Long,
    onDismiss: () -> Unit,
    onApplySubtitles: (List<TextOverlay>) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var listening by remember { mutableStateOf(false) }
    var partialText by remember { mutableStateOf("") }
    var draftLine by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(captionStyles.first()) }
    var langTag by remember { mutableStateOf("en-IN") }
    val lines = remember { mutableStateListOf<String>() }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(recognizer) {
        onDispose {
            try { recognizer?.destroy() } catch (_: Exception) {}
        }
    }

    fun startListening() {
        val sr = recognizer ?: run {
            onMessage("Speech recognition is not available on this device — type lines below.")
            return
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(error: Int) {
                listening = false
                partialText = ""
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    spoken.split(Regex("\\s+")).chunked(4).forEach { chunk ->
                        val phrase = chunk.joinToString(" ").trim()
                        if (phrase.isNotEmpty()) lines += phrase
                    }
                }
                partialText = ""
            }
            override fun onPartialResults(partialResults: Bundle?) {
                partialText = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        sr.startListening(intent)
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening() else onMessage("Microphone permission denied.")
    }

    fun buildSrt(): String {
        val perLineMs = (totalDurationMs.coerceAtLeast(3000L) / lines.size.coerceAtLeast(1)).coerceIn(1500L, 4500L)
        return lines.mapIndexed { idx, txt ->
            val st = idx * perLineMs
            val en = st + perLineMs
            "${idx + 1}\n${toSrtTime(st)} --> ${toSrtTime(en)}\n$txt\n"
        }.joinToString("\n")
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
                    Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Auto Subtitles & SRT", style = MaterialTheme.typography.headlineMedium)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("en-IN" to "English/Hinglish", "hi-IN" to "Hindi", "en-US" to "English US")) { (tag, label) ->
                    FilterChip(selected = langTag == tag, onClick = { langTag = tag }, label = { Text(label) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (listening) {
                            recognizer?.stopListening()
                            listening = false
                        } else {
                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (ok) startListening() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (listening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.weight(1f).testTag("subtitle_mic_btn")
                ) {
                    Icon(if (listening) Icons.Rounded.Stop else Icons.Rounded.Mic, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (listening) "Stop Listening" else "Speak to Caption")
                }
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Vreniq SRT", buildSrt()))
                        onMessage("SRT subtitles copied to clipboard")
                    },
                    enabled = lines.isNotEmpty(),
                    modifier = Modifier.testTag("subtitle_copy_srt_btn")
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SRT")
                }
            }

            if (partialText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Listening: $partialText",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draftLine,
                    onValueChange = { draftLine = it },
                    label = { Text("Add caption line manually") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("subtitle_manual_input")
                )
                OutlinedButton(
                    onClick = {
                        if (draftLine.isNotBlank()) {
                            lines += draftLine.trim()
                            draftLine = ""
                        }
                    }
                ) { Text("Add") }
            }

            Text("Caption Style", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(captionStyles, key = { it.id }) { st ->
                    FilterChip(
                        selected = selectedStyle.id == st.id,
                        onClick = { selectedStyle = st },
                        label = { Text(st.label) }
                    )
                }
            }

            if (lines.isNotEmpty()) {
                val perLineMs = (totalDurationMs.coerceAtLeast(3000L) / lines.size.coerceAtLeast(1)).coerceIn(1500L, 4500L)
                lines.forEachIndexed { idx, txt ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${toSrtTime(idx * perLineMs).take(8)} – ${toSrtTime((idx + 1) * perLineMs).take(8)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(txt, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { lines.removeAt(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove line", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val perLineMs = (totalDurationMs.coerceAtLeast(3000L) / lines.size.coerceAtLeast(1)).coerceIn(1500L, 4500L)
                    val overlays = lines.mapIndexed { idx, txt ->
                        TextOverlay(
                            id = "sub_${UUID.randomUUID().toString().take(6)}",
                            text = txt,
                            colorHex = selectedStyle.textHex,
                            bgColorHex = selectedStyle.bgHex,
                            pillEnabled = selectedStyle.pill,
                            fontSizeSp = 24f,
                            fontStyle = selectedStyle.font,
                            outlineEnabled = true,
                            shadowEnabled = true,
                            posX = 0.5f,
                            posY = 0.80f,
                            startMs = idx * perLineMs,
                            endMs = (idx + 1) * perLineMs,
                            animation = "Pop"
                        )
                    }
                    onApplySubtitles(overlays)
                    onDismiss()
                },
                enabled = lines.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("subtitle_apply_btn")
            ) {
                Text("Add ${lines.size} Timed Captions to Video")
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

private fun toSrtTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val hrs = safe / 3_600_000L
    val mins = (safe % 3_600_000L) / 60_000L
    val secs = (safe % 60_000L) / 1000L
    val millis = safe % 1000L
    return String.format(Locale.US, "%02d:%02d:%02d,%03d", hrs, mins, secs, millis)
}
