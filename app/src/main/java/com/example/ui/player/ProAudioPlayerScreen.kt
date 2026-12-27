package com.example.ui.player

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.media.ColorGradingEngine
import com.example.ui.components.formatTimecode
import com.example.ui.theme.MonoTimecodeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class PowerTrack(
    val id: String = UUID.randomUUID().toString().take(8),
    val title: String,
    val artist: String,
    val uri: Uri,
    val formatBadge: String = "AUDIO",
    val isStream: Boolean = false
)

private enum class PowerTab(val label: String) {
    LIBRARY("Library"),
    PLAYING("Player"),
    EQUALIZER("EQ"),
    QUEUE("Queue")
}

private data class EqPreset10(val name: String, val bandsDb: List<Float>, val bass: Float, val treble: Float)

private val eqBandLabels = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

private val powerampPresets = listOf(
    EqPreset10("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f, 0f),
    EqPreset10("Bass+", listOf(8f, 7f, 5.5f, 3f, 0f, -1f, 0f, 1.5f, 2f, 2f), 0.78f, 0.25f),
    EqPreset10("Rock", listOf(5f, 4f, 2.5f, -1f, -2f, 1f, 3.5f, 5f, 5.5f, 4f), 0.45f, 0.55f),
    EqPreset10("Pop", listOf(-1f, 2f, 4f, 4.5f, 2f, 0f, 1.5f, 3f, 3.5f, 2f), 0.35f, 0.40f),
    EqPreset10("Vocal", listOf(-2f, -1.5f, 0f, 3f, 5.5f, 6f, 4.5f, 2f, 0.5f, 0f), 0.15f, 0.35f),
    EqPreset10("Electronic", listOf(7f, 6f, 3f, 0f, -1.5f, 2f, 1f, 4f, 6f, 7f), 0.72f, 0.68f),
    EqPreset10("Hip-Hop", listOf(7.5f, 6.5f, 4f, 1f, -1f, -1f, 1.5f, 3f, 4f, 4f), 0.80f, 0.38f),
    EqPreset10("Classical", listOf(4f, 3.5f, 2f, 1f, -1f, -1f, 0f, 2f, 3.5f, 4f), 0.25f, 0.45f),
    EqPreset10("Soft Bass", listOf(5f, 4.5f, 3f, 1.5f, 0f, 0f, 0.5f, 1f, 1.5f, 1f), 0.55f, 0.18f),
    EqPreset10("Cinema", listOf(6f, 5f, 2.5f, 0f, 1f, 2.5f, 3.5f, 4.5f, 5f, 3.5f), 0.62f, 0.52f)
)

@Composable
fun ProAudioPlayerScreen(
    onBack: () -> Unit,
    onSendToMusicMixer: (Uri) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = Color(0xFFFF8A00) // Classic Poweramp amber-orange accent
    val accentCyan = Color(0xFF00E5FF)

    var hasAudioPerm by remember { mutableStateOf(hasAudioReadPermission(context)) }
    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPerm = granted
    }
    val powerTabSaver = remember {
        Saver<PowerTab, String>(
            save = { it.name },
            restore = { runCatching { PowerTab.valueOf(it) }.getOrDefault(PowerTab.LIBRARY) }
        )
    }
    var activeTab by rememberSaveable(stateSaver = powerTabSaver) { mutableStateOf(PowerTab.LIBRARY) }
    val queue = remember { mutableStateListOf<PowerTrack>() }
    var currentIndex by remember { mutableIntStateOf(-1) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var shuffleEnabled by rememberSaveable { mutableStateOf(false) }
    var repeatMode by rememberSaveable { mutableIntStateOf(Player.REPEAT_MODE_ALL) }
    var playbackSpeed by rememberSaveable { mutableFloatStateOf(1f) }
    var sleepTimerMins by remember { mutableIntStateOf(0) }
    var sleepDeadlineMs by remember { mutableLongStateOf(0L) }
    var currentArt by remember { mutableStateOf<Bitmap?>(null) }

    // Poweramp EQ & Tone Controls
    var eqEnabled by rememberSaveable { mutableStateOf(true) }
    var selectedPresetName by rememberSaveable { mutableStateOf("Bass+") }
    val bandValues = remember { mutableStateListOf(8f, 7f, 5.5f, 3f, 0f, -1f, 0f, 1.5f, 2f, 2f) }
    var bassKnob by remember { mutableFloatStateOf(0.70f) }      // 0..1
    var trebleKnob by remember { mutableFloatStateOf(0.35f) }    // 0..1
    var virtualKnob by remember { mutableFloatStateOf(0.45f) }   // 0..1
    var preampDb by remember { mutableFloatStateOf(2f) }         // 0..12 dB

    // Dialogs
    var showStreamDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()
    }

    // Real Android AudioFX attached safely to ExoPlayer's audioSessionId
    val eqFx = remember(exoPlayer) {
        runCatching {
            val sid = exoPlayer.audioSessionId
            if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) Equalizer(0, sid).apply { enabled = true } else null
        }.getOrNull()
    }
    val bassFx = remember(exoPlayer) {
        runCatching {
            val sid = exoPlayer.audioSessionId
            if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) BassBoost(0, sid).apply { enabled = true } else null
        }.getOrNull()
    }
    val virtFx = remember(exoPlayer) {
        runCatching {
            val sid = exoPlayer.audioSessionId
            if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) Virtualizer(0, sid).apply { enabled = true } else null
        }.getOrNull()
    }
    val preampFx = remember(exoPlayer) {
        runCatching {
            val sid = exoPlayer.audioSessionId
            if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) LoudnessEnhancer(sid).apply { enabled = true } else null
        }.getOrNull()
    }

    // Sync EQ + Rotary Knobs to hardware AudioFX
    LaunchedEffect(eqEnabled, bandValues.toList(), bassKnob, trebleKnob, virtualKnob, preampDb, eqFx, bassFx, virtFx, preampFx) {
        runCatching {
            eqFx?.let { eq ->
                eq.enabled = eqEnabled
                val range = eq.bandLevelRange
                val minMb = range[0].toFloat()
                val maxMb = range[1].toFloat()
                val numBands = eq.numberOfBands.toInt()
                for (b in 0 until numBands) {
                    val mappedIdx = ((b.toFloat() / numBands.coerceAtLeast(1)) * bandValues.size).toInt().coerceIn(0, bandValues.lastIndex)
                    val trebleLift = if (b >= numBands - 2) trebleKnob * 6f else 0f
                    val db = (bandValues[mappedIdx] + trebleLift).coerceIn(-12f, 12f)
                    val levelMb = ((db + 12f) / 24f * (maxMb - minMb) + minMb).toInt().coerceIn(range[0].toInt(), range[1].toInt())
                    eq.setBandLevel(b.toShort(), levelMb.toShort())
                }
            }
            bassFx?.let { bb ->
                bb.enabled = eqEnabled && bassKnob > 0.02f
                bb.setStrength((bassKnob * 1000f).toInt().coerceIn(0, 1000).toShort())
            }
            virtFx?.let { v ->
                v.enabled = eqEnabled && virtualKnob > 0.02f
                v.setStrength((virtualKnob * 1000f).toInt().coerceIn(0, 1000).toShort())
            }
            preampFx?.let { p ->
                p.enabled = eqEnabled && preampDb > 0.1f
                p.setTargetGain((preampDb * 100f).toInt().coerceIn(0, 1200))
            }
        }
    }

    val currentTrack = queue.getOrNull(currentIndex)

    fun playTrackAt(index: Int) {
        val item = queue.getOrNull(index) ?: return
        currentIndex = index
        exoPlayer.setMediaItem(MediaItem.fromUri(item.uri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
    }

    // Load metadata & embedded album art when track changes
    LaunchedEffect(currentTrack?.id) {
        val tr = currentTrack
        if (tr == null || tr.isStream) {
            currentArt = null
            return@LaunchedEffect
        }
        val art = withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, tr.uri)
                val bytes = mmr.embeddedPicture
                if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
            } catch (_: Exception) {
                null
            } finally {
                runCatching { mmr.release() }
            }
        }
        currentArt = art
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED && queue.isNotEmpty()) {
                    when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> {
                            exoPlayer.seekTo(0L)
                            exoPlayer.play()
                        }
                        else -> {
                            val nextIdx = if (shuffleEnabled && queue.size > 1) {
                                ((0 until queue.size).filter { it != currentIndex }).random()
                            } else {
                                currentIndex + 1
                            }
                            if (nextIdx < queue.size) playTrackAt(nextIdx)
                            else if (repeatMode == Player.REPEAT_MODE_ALL) playTrackAt(0)
                        }
                    }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Toast.makeText(context, "Stream/audio error: ${error.localizedMessage ?: "Unsupported source"}", Toast.LENGTH_LONG).show()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            runCatching { eqFx?.release() }
            runCatching { bassFx?.release() }
            runCatching { virtFx?.release() }
            runCatching { preampFx?.release() }
            exoPlayer.release()
        }
    }

    LaunchedEffect(playbackSpeed, exoPlayer) {
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
    }

    LaunchedEffect(exoPlayer, sleepDeadlineMs) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            if (sleepDeadlineMs > 0L && System.currentTimeMillis() >= sleepDeadlineMs) {
                exoPlayer.pause()
                sleepDeadlineMs = 0L
                sleepTimerMins = 0
                Toast.makeText(context, "Sleep timer finished — paused.", Toast.LENGTH_SHORT).show()
            }
            delay(200L)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val startAt = queue.size
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val name = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { "Track" } ?: "Track"
                val ext = uri.lastPathSegment?.substringAfterLast('.', "")?.uppercase(Locale.US)?.takeIf { it.length in 2..5 } ?: "AUDIO"
                queue.add(PowerTrack(title = name, artist = "Local Library", uri = uri, formatBadge = ext))
            }
            if (currentIndex < 0) playTrackAt(startAt)
            else Toast.makeText(context, "Added ${uris.size} song(s) to queue!", Toast.LENGTH_SHORT).show()
        }
    }

    // Smooth disc rotation while playing
    val infinite = rememberInfiniteTransition(label = "powerDisc")
    var spinDeg by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dtSec = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    spinDeg = (spinDeg + dtSec * 20f) % 360f
                }
                lastNs = ns
            }
        }
    }
    val visPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "visPhase"
    )

    val waveform = remember(currentTrack?.id) {
        ColorGradingEngine.generateWaveformSeed(currentTrack?.title ?: "poweramp", 48)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1A1410),
                        Color(0xFF0E0E12),
                        Color(0xFF070709)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("power_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("PowerAudio Hi-Res", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(
                        if (eqEnabled) "10-Band EQ • $selectedPresetName" else "EQ Bypassed",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                IconButton(onClick = { showStreamDialog = true }, modifier = Modifier.testTag("power_stream_btn")) {
                    Icon(Icons.Rounded.Radio, "Play online stream URL", tint = accentCyan)
                }
                IconButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.testTag("power_add_songs_btn")) {
                    Icon(Icons.Rounded.Add, "Add songs", tint = Color.White)
                }
            }

            // Segmented Poweramp Tabs (Player / Equalizer / Queue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PowerTab.entries.forEach { tab ->
                    val sel = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (sel) accent else Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { activeTab = tab }
                            .testTag("power_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val icon = when (tab) {
                                PowerTab.LIBRARY -> Icons.Rounded.LibraryMusic
                                PowerTab.PLAYING -> Icons.Rounded.Album
                                PowerTab.EQUALIZER -> Icons.Rounded.Equalizer
                                PowerTab.QUEUE -> Icons.AutoMirrored.Rounded.QueueMusic
                            }
                            Icon(icon, null, tint = if (sel) Color.Black else Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                tab.label,
                                color = if (sel) Color.Black else Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Body Content
            when (activeTab) {
                PowerTab.LIBRARY -> {
                    DeviceAudioBrowserContent(
                        hasPermission = hasAudioPerm,
                        accent = accent,
                        accentCyan = accentCyan,
                        onRequestPermission = { audioPermLauncher.launch(requiredAudioPermission()) },
                        onOpenFilesPicker = { audioPicker.launch(arrayOf("audio/*")) },
                        onOpenStreamDialog = { showStreamDialog = true },
                        onPlayFromList = { list, startIdx ->
                            queue.clear()
                            list.forEach { entry ->
                                queue.add(
                                    PowerTrack(
                                        id = "ms_${entry.id}",
                                        title = entry.title,
                                        artist = entry.artist,
                                        uri = entry.uri,
                                        formatBadge = entry.formatBadge
                                    )
                                )
                            }
                            playTrackAt(startIdx.coerceIn(0, (queue.size - 1).coerceAtLeast(0)))
                            activeTab = PowerTab.PLAYING
                        },
                        currentPlayingUri = currentTrack?.uri,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                PowerTab.PLAYING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Spinning Album Art / Hi-Res Vinyl Stage
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(236.dp)
                                .padding(top = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(226.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(accent.copy(alpha = if (isPlaying) 0.36f else 0.16f), Color.Transparent)
                                        )
                                    )
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E1A18),
                                border = BorderStroke(3.dp, if (isPlaying) accent else Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .size(196.dp)
                                    .rotate(spinDeg)
                            ) {
                                if (currentArt != null) {
                                    Image(
                                        bitmap = currentArt!!.asImageBitmap(),
                                        contentDescription = "Album artwork",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.sweepGradient(listOf(Color(0xFF282018), Color(0xFF141418), Color(0xFF312419), Color(0xFF141418))))
                                    ) {
                                        Icon(Icons.Rounded.Album, null, tint = accent.copy(alpha = 0.85f), modifier = Modifier.size(84.dp))
                                    }
                                }
                            }
                            // Format Badge
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = Color.Black.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) {
                                Text(
                                    currentTrack?.formatBadge ?: "HI-RES",
                                    color = accent,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Title & Artist
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                currentTrack?.title ?: "Add Local Music or Radio URL",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                currentTrack?.artist ?: "MP3 • FLAC • WAV • M4A • Online Streams",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Live Visualizer Bars (animated while playing)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                        ) {
                            val bars = 32
                            val gap = 4f
                            val bw = (size.width - gap * (bars - 1)) / bars
                            for (i in 0 until bars) {
                                val amp = if (isPlaying) {
                                    (0.28f + 0.7f * abs(sin(visPhase + i * 0.42f) * cos(visPhase * 0.7f + i * 0.19f))).coerceIn(0.18f, 1f)
                                } else {
                                    0.14f
                                }
                                val bh = size.height * amp
                                drawRoundRect(
                                    color = if (i % 3 == 0) accentCyan.copy(alpha = 0.85f) else accent.copy(alpha = 0.88f),
                                    topLeft = Offset(i * (bw + gap), size.height - bh),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                        }

                        // Poweramp Interactive Waveform Seekbar
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val frac = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .pointerInput(durationMs) {
                                        detectTapGestures { offset ->
                                            if (durationMs > 0L) {
                                                val target = ((offset.x / size.width).coerceIn(0f, 1f) * durationMs).toLong()
                                                exoPlayer.seekTo(target)
                                                positionMs = target
                                            }
                                        }
                                    }
                            ) {
                                val step = size.width / waveform.size
                                waveform.forEachIndexed { idx, wAmp ->
                                    val xFrac = idx.toFloat() / waveform.size
                                    val played = xFrac <= frac
                                    val bh = (wAmp * size.height * 0.84f).coerceAtLeast(4f)
                                    drawRoundRect(
                                        color = if (played) accent else Color.White.copy(alpha = 0.24f),
                                        topLeft = Offset(idx * step + 1.5f, (size.height - bh) / 2f),
                                        size = Size((step - 3f).coerceAtLeast(2f), bh),
                                        cornerRadius = CornerRadius(3f, 3f)
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatTimecode(positionMs), style = MonoTimecodeStyle, color = Color.White)
                                Text(
                                    if (currentTrack?.isStream == true && durationMs <= 0L) "LIVE" else formatTimecode(durationMs),
                                    style = MonoTimecodeStyle,
                                    color = if (currentTrack?.isStream == true) accentCyan else Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }

                        // Main Transport Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { shuffleEnabled = !shuffleEnabled }) {
                                Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (shuffleEnabled) accent else Color.White.copy(alpha = 0.55f))
                            }
                            IconButton(onClick = {
                                if (queue.isNotEmpty()) {
                                    val prev = if (currentIndex > 0) currentIndex - 1 else queue.lastIndex
                                    playTrackAt(prev)
                                }
                            }) {
                                Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            IconButton(onClick = { exoPlayer.seekBack() }) {
                                Icon(Icons.Rounded.Replay10, "Rewind 10s", tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Surface(
                                shape = CircleShape,
                                color = accent,
                                modifier = Modifier.size(64.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (queue.isEmpty()) {
                                            audioPicker.launch(arrayOf("audio/*"))
                                        } else if (exoPlayer.isPlaying) {
                                            exoPlayer.pause()
                                        } else {
                                            if (currentIndex < 0) playTrackAt(0) else exoPlayer.play()
                                        }
                                    },
                                    modifier = Modifier.testTag("power_play_btn")
                                ) {
                                    Icon(
                                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        if (isPlaying) "Pause" else "Play",
                                        tint = Color.Black,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { exoPlayer.seekForward() }) {
                                Icon(Icons.Rounded.Forward10, "Forward 10s", tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            IconButton(onClick = {
                                if (queue.isNotEmpty()) {
                                    val next = (currentIndex + 1) % queue.size
                                    playTrackAt(next)
                                }
                            }) {
                                Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            IconButton(onClick = {
                                repeatMode = when (repeatMode) {
                                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                    Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_OFF
                                    else -> Player.REPEAT_MODE_ALL
                                }
                            }) {
                                Icon(
                                    if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    "Repeat mode",
                                    tint = if (repeatMode == Player.REPEAT_MODE_OFF) Color.White.copy(alpha = 0.5f) else accent
                                )
                            }
                        }

                        // Quick Action Pills Row (Add Music / Speed / Sleep / EQ / Mix)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            item {
                                ActionPill(Icons.Rounded.LibraryMusic, "Add Songs", accent) { audioPicker.launch(arrayOf("audio/*")) }
                            }
                            item {
                                ActionPill(Icons.Rounded.Speed, "${"%.2f".format(playbackSpeed)}×", accentCyan) { showSpeedDialog = true }
                            }
                            item {
                                ActionPill(
                                    Icons.Rounded.Timer,
                                    if (sleepTimerMins > 0) "Sleep ${sleepTimerMins}m" else "Sleep",
                                    Color(0xFFB388FF)
                                ) { showSleepDialog = true }
                            }
                            item {
                                ActionPill(Icons.Rounded.Equalizer, "EQ Knobs", accent) { activeTab = PowerTab.EQUALIZER }
                            }
                            currentTrack?.takeIf { !it.isStream }?.let { tr ->
                                item {
                                    ActionPill(Icons.Rounded.GraphicEq, "Open Mixer", accentCyan) { onSendToMusicMixer(tr.uri) }
                                }
                            }
                        }
                    }
                }

                PowerTab.EQUALIZER -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("PowerAudio 10-Band DSP", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text("Real-time Bass, Treble, Virtualizer & Preamp", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
                                    }
                                    Switch(checked = eqEnabled, onCheckedChange = { eqEnabled = it })
                                }
                            }
                        }

                        // Iconic Rotary Knobs (Drag up/down!)
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF151419),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    RotaryKnob("BASS", bassKnob, accent) { bassKnob = it; selectedPresetName = "Custom" }
                                    RotaryKnob("TREBLE", trebleKnob, accentCyan) { trebleKnob = it; selectedPresetName = "Custom" }
                                    RotaryKnob("3D", virtualKnob, Color(0xFF69F0AE)) { virtualKnob = it }
                                    RotaryKnob("PREAMP", (preampDb / 12f).coerceIn(0f, 1f), Color(0xFFFF5252)) { preampDb = it * 12f }
                                }
                            }
                        }

                        // Presets Strip
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(powerampPresets, key = { it.name }) { p ->
                                    val sel = selectedPresetName == p.name
                                    FilterChip(
                                        selected = sel,
                                        onClick = {
                                            selectedPresetName = p.name
                                            p.bandsDb.forEachIndexed { idx, v -> bandValues[idx] = v }
                                            bassKnob = p.bass
                                            trebleKnob = p.treble
                                            eqEnabled = true
                                        },
                                        label = { Text(p.name) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent,
                                            selectedLabelColor = Color.Black,
                                            labelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        // 10-Band Horizontal/Vertical Graphic Equalizer Sliders
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF151419),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    eqBandLabels.forEachIndexed { idx, freq ->
                                        val valDb = bandValues[idx]
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                "${freq}Hz",
                                                style = MonoTimecodeStyle,
                                                color = Color.White.copy(alpha = 0.8f),
                                                modifier = Modifier.width(48.dp)
                                            )
                                            Slider(
                                                value = valDb,
                                                onValueChange = {
                                                    bandValues[idx] = it
                                                    selectedPresetName = "Custom"
                                                },
                                                valueRange = -12f..12f,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = accent,
                                                    activeTrackColor = accent,
                                                    inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                "%+.0f dB".format(valDb),
                                                style = MonoTimecodeStyle,
                                                color = if (abs(valDb) > 0.5f) accent else Color.White.copy(alpha = 0.6f),
                                                modifier = Modifier.width(50.dp),
                                                textAlign = TextAlign.End
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PowerTab.QUEUE -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Songs", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showStreamDialog = true },
                                border = BorderStroke(1.dp, accentCyan),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Radio, null, tint = accentCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stream URL", color = accentCyan)
                            }
                        }

                        // Clear honest note about online streaming
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            Text(
                                "Note: Plays your local MP3/FLAC/WAV/M4A library plus public direct audio/radio URLs (.mp3/.aac/.m3u8). Copyrighted Spotify/YouTube catalogs require their official apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        if (queue.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Queue is empty — tap Add Songs or Stream URL!", color = Color.White.copy(alpha = 0.55f))
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(queue, key = { _, t -> t.id }) { idx, tr ->
                                    val isCur = idx == currentIndex
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isCur) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
                                        border = BorderStroke(1.dp, if (isCur) accent else Color.White.copy(alpha = 0.1f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                playTrackAt(idx)
                                                activeTab = PowerTab.PLAYING
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                if (tr.isStream) Icons.Rounded.Radio else Icons.Rounded.Album,
                                                null,
                                                tint = if (isCur) accent else Color.White.copy(alpha = 0.65f)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tr.title, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${tr.artist} • ${tr.formatBadge}", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                                            }
                                            IconButton(onClick = {
                                                queue.removeAt(idx)
                                                if (queue.isEmpty()) {
                                                    exoPlayer.stop()
                                                    currentIndex = -1
                                                } else if (idx == currentIndex) {
                                                    playTrackAt(0)
                                                } else if (idx < currentIndex) {
                                                    currentIndex--
                                                }
                                            }) {
                                                Icon(Icons.Rounded.DeleteOutline, "Remove track", tint = Color.White.copy(alpha = 0.6f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Online Audio / Live Radio Stream URL Dialog
    if (showStreamDialog) {
        var urlText by remember { mutableStateOf("") }
        var labelText by remember { mutableStateOf("Live Stream") }
        AlertDialog(
            onDismissRequest = { showStreamDialog = false },
            title = { Text("Play Online Audio / Radio URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste any direct public .mp3, .aac, podcast, or .m3u8 radio stream URL to listen live with PowerAudio EQ.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(value = labelText, onValueChange = { labelText = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        label = { Text("Stream URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.testTag("power_stream_url_input")
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = urlText.trim()
                    if (clean.startsWith("http://") || clean.startsWith("https://")) {
                        val tr = PowerTrack(
                            title = labelText.ifBlank { "Online Stream" },
                            artist = "Internet Radio / Stream",
                            uri = Uri.parse(clean),
                            formatBadge = "LIVE",
                            isStream = true
                        )
                        queue.add(tr)
                        playTrackAt(queue.lastIndex)
                        activeTab = PowerTab.PLAYING
                        showStreamDialog = false
                    } else {
                        Toast.makeText(context, "Enter a valid https:// audio stream URL.", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Stream Now") }
            },
            dismissButton = { TextButton(onClick = { showStreamDialog = false }) { Text("Cancel") } }
        )
    }

    // Speed Dialog
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Tempo / Playback Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${"%.2f".format(playbackSpeed)}×", style = MaterialTheme.typography.titleLarge)
                    Slider(value = playbackSpeed, onValueChange = { playbackSpeed = (kotlin.math.round(it * 20f) / 20f).coerceIn(0.5f, 2f) }, valueRange = 0.5f..2f)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0.75f, 1f, 1.25f, 1.5f, 2f)) { spd ->
                            FilterChip(selected = abs(playbackSpeed - spd) < 0.03f, onClick = { playbackSpeed = spd }, label = { Text("${spd}×") })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Done") } }
        )
    }

    // Sleep Timer Dialog
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0, 15, 30, 45, 60)) { mins ->
                        FilterChip(
                            selected = sleepTimerMins == mins,
                            onClick = {
                                sleepTimerMins = mins
                                sleepDeadlineMs = if (mins > 0) System.currentTimeMillis() + mins * 60_000L else 0L
                                showSleepDialog = false
                            },
                            label = { Text(if (mins == 0) "Off" else "${mins}m") }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun RotaryKnob(
    label: String,
    value: Float,
    color: Color,
    onChange: (Float) -> Unit
) {
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onChange)
    var dragAccum by remember { mutableFloatStateOf(value) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(68.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragAccum = currentValue },
                        onVerticalDrag = { change, drag ->
                            change.consume()
                            dragAccum = (dragAccum - drag / 240f).coerceIn(0f, 1f)
                            currentOnChange(dragAccum)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 7f, cap = StrokeCap.Round)
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = stroke,
                    topLeft = Offset(8f, 8f),
                    size = Size(size.width - 16f, size.height - 16f)
                )
                drawArc(
                    color = color,
                    startAngle = 135f,
                    sweepAngle = 270f * value.coerceIn(0f, 1f),
                    useCenter = false,
                    style = stroke,
                    topLeft = Offset(8f, 8f),
                    size = Size(size.width - 16f, size.height - 16f)
                )
                drawCircle(
                    color = Color(0xFF23222A),
                    radius = size.minDimension * 0.34f
                )
                val angleRad = Math.toRadians((135f + 270f * value.coerceIn(0f, 1f)).toDouble())
                val r = size.minDimension * 0.25f
                drawLine(
                    color = color,
                    start = Offset(size.width / 2f, size.height / 2f),
                    end = Offset(
                        (size.width / 2f + cos(angleRad) * r).toFloat(),
                        (size.height / 2f + sin(angleRad) * r).toFloat()
                    ),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }
        Text("$label ${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}
