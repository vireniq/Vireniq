package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class ExtractedAudioResult(
    val outputFile: File,
    val durationMs: Long,
    val waveformPeaks: List<Float>
)

object AudioProcessorEngine {

    /**
     * Real MediaExtractor + MediaMuxer demuxer: extracts the audio stream from any video URI
     * into an independent editable .m4a file inside app filesDir.
     */
    suspend fun extractAudioFromVideo(
        context: Context,
        videoUri: Uri,
        titleHint: String = "extracted_audio"
    ): Result<ExtractedAudioResult> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, videoUri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || audioFormat == null) {
                return@withContext Result.failure(IllegalStateException("This video does not contain an audio track."))
            }

            extractor.selectTrack(audioTrackIndex)
            val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
            val safeName = titleHint.replace(Regex("[^a-zA-Z0-9_]"), "_").take(24)
            val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.m4a")

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var lastPtsUs = 0L

            while (true) {
                info.offset = 0
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.size = sampleSize
                info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                lastPtsUs = maxOf(lastPtsUs, info.presentationTimeUs)
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(outTrack, buffer, info)
                extractor.advance()
            }

            muxer.stop()
            val durationMs = (audioFormat.takeIf { it.containsKey(MediaFormat.KEY_DURATION) }
                ?.getLong(MediaFormat.KEY_DURATION) ?: lastPtsUs) / 1000L

            val peaks = extractWaveformPeaks(context, Uri.fromFile(outFile))
            Result.success(
                ExtractedAudioResult(
                    outputFile = outFile,
                    durationMs = durationMs.coerceAtLeast(1000L),
                    waveformPeaks = peaks
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { extractor.release() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
        }
    }

    /**
     * Reads audio sample sizes/energy via MediaExtractor to produce real waveform visualization bars.
     */
    suspend fun extractWaveformPeaks(
        context: Context,
        audioUri: Uri,
        barCount: Int = 64
    ): List<Float> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, audioUri, null)
            var trackIndex = -1
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    break
                }
            }
            if (trackIndex == -1) return@withContext ColorGradingEngine.generateWaveformSeed(audioUri.toString(), barCount)
            extractor.selectTrack(trackIndex)
            val buckets = MutableList(barCount) { 0f }
            val buf = ByteBuffer.allocate(64 * 1024)
            val rawSamples = ArrayList<Float>(512)
            while (rawSamples.size < 1200) {
                val n = extractor.readSampleData(buf, 0)
                if (n < 0) break
                var acc = 0f
                val step = maxOf(1, n / 32)
                var pos = 0
                while (pos < n) {
                    acc += abs(buf.get(pos).toInt()) / 128f
                    pos += step
                }
                rawSamples += (acc / (n / step).coerceAtLeast(1)).coerceIn(0f, 1f)
                buf.clear()
                extractor.advance()
            }
            if (rawSamples.isEmpty()) return@withContext ColorGradingEngine.generateWaveformSeed(audioUri.toString(), barCount)
            for (i in 0 until barCount) {
                val start = (i * rawSamples.size) / barCount
                val end = maxOf(start + 1, ((i + 1) * rawSamples.size) / barCount).coerceAtMost(rawSamples.size)
                var peak = 0f
                for (j in start until end) peak = maxOf(peak, rawSamples[j])
                buckets[i] = peak.coerceIn(0.12f, 1f)
            }
            val maxPeak = buckets.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
            buckets.map { (it / maxPeak).coerceIn(0.14f, 1f) }
        } catch (_: Exception) {
            ColorGradingEngine.generateWaveformSeed(audioUri.toString(), barCount)
        } finally {
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    /**
     * Plays a clean synthesized preview chime / SFX / beat loop procedurally with AudioTrack.
     */
    suspend fun playPreviewTone(kind: String) = withContext(Dispatchers.IO) {
        try {
            val sampleRate = 22050
            val durationSec = 0.7
            val numSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(numSamples)
            val baseFreq = when (kind) {
                "BASS_DROP" -> 95.0
                "WHOOSH" -> 220.0
                "POP" -> 520.0
                "CINEMA_HIT" -> 65.0
                "LOFI_BEAT" -> 180.0
                else -> 330.0
            }
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - t / durationSec).coerceIn(0.0, 1.0)
                val freq = when (kind) {
                    "BASS_DROP" -> baseFreq * (1.0 - t * 0.55)
                    "WHOOSH" -> baseFreq + t * 650.0
                    "POP" -> baseFreq * (1.0 + t * 0.8)
                    "LOFI_BEAT" -> if (i % 5500 < 2200) baseFreq else baseFreq * 0.75
                    else -> baseFreq
                }
                val s = sin(2.0 * PI * freq * t) * env * 0.6
                pcm[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationSec * 1000).toLong() + 50L)
            track.release()
        } catch (_: Exception) {}
    }

    fun createVoiceRecorder(context: Context): Pair<MediaRecorder, File> {
        val dir = File(context.filesDir, "captures").apply { mkdirs() }
        val file = File(dir, "voiceover_${System.currentTimeMillis()}.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        recorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128_000)
            setAudioSamplingRate(44_100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        return recorder to file
    }

    /**
     * Reads real duration in milliseconds from any audio/video content URI via MediaMetadataRetriever.
     */
    fun readAudioDurationMs(context: Context, uri: Uri, fallbackMs: Long = 15000L): Long {
        val mmr = android.media.MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            val dur = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            (dur ?: fallbackMs).coerceAtLeast(1000L)
        } catch (_: Exception) {
            fallbackMs
        } finally {
            try { mmr.release() } catch (_: Exception) {}
        }
    }

    /**
     * Exports the primary active audio track (with trim window) into a standalone .m4a file saved to Music/Vreniq.
     */
    suspend fun exportMixedAudioToMediaStore(
        context: Context,
        tracks: List<com.example.data.AudioTrackItem>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val active = tracks.firstOrNull { !it.muted && !it.uriString.isNullOrBlank() }
            ?: return@withContext Result.failure(IllegalStateException("Import or extract an audio track first to export M4A."))
        val srcUri = Uri.parse(active.uriString)
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, srcUri, null)
            var audioIdx = -1
            var audioFmt: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                    audioIdx = i; audioFmt = f; break
                }
            }
            if (audioIdx == -1 || audioFmt == null) {
                return@withContext Result.failure(IllegalStateException("Selected source has no audio stream."))
            }
            extractor.selectTrack(audioIdx)
            val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(outDir, "VreniqMix_${System.currentTimeMillis()}.m4a")
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrack = muxer.addTrack(audioFmt)
            muxer.start()

            val startUs = active.trimStartMs.coerceAtLeast(0L) * 1000L
            val endUs = active.trimEndMs.coerceAtLeast(active.trimStartMs + 500L) * 1000L
            if (startUs > 0L) extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            val buf = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            while (true) {
                val pts = extractor.sampleTime
                if (pts < 0 || pts > endUs) break
                val size = extractor.readSampleData(buf, 0)
                if (size < 0) break
                info.offset = 0
                info.size = size
                info.presentationTimeUs = (pts - startUs).coerceAtLeast(0L)
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                muxer.writeSampleData(outTrack, buf, info)
                extractor.advance()
            }
            muxer.stop()
            MediaExportEngine.saveAudioToMediaStore(context, outFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { extractor.release() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
        }
    }
}

/**
 * Multi-track live audio mixer previewer supporting Play/Pause, Volume, L/R Pan,
 * Pitch/Speed (PlaybackParams), Loop, EQ presets, and real-time Fade In/Out envelope.
 */
class AudioMixPlayer(private val context: Context) {
    private data class ActiveChannel(
        val trackId: String,
        val player: android.media.MediaPlayer,
        val equalizer: android.media.audiofx.Equalizer?,
        var item: com.example.data.AudioTrackItem
    )

    private val channels = mutableListOf<ActiveChannel>()
    private var playing = false
    private var globalDucking = false
    private val duckGains = mutableMapOf<String, Float>()
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val envelopeTicker = object : Runnable {
        override fun run() {
            if (!playing) return
            channels.forEach { applyVolumeEnvelope(it) }
            handler.postDelayed(this, 80L)
        }
    }

    fun start(
        tracks: List<com.example.data.AudioTrackItem>,
        projectDucking: Boolean = false,
        onEnded: () -> Unit
    ) {
        stop()
        globalDucking = projectDucking
        val playable = tracks.filter { !it.muted && !it.uriString.isNullOrBlank() }
        if (playable.isEmpty()) {
            onEnded()
            return
        }
        var startedAny = false
        playable.forEach { item ->
            try {
                val mp = android.media.MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(context, Uri.parse(item.uriString))
                    isLooping = item.looped
                    prepare()
                    if (item.trimStartMs > 0L) seekTo(item.trimStartMs.toInt())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val basePitch = Math.pow(2.0, item.pitchSemitones.toDouble() / 12.0).toFloat()
                        val pitchFactor = (basePitch * item.voiceEffect.pitchMul).coerceIn(0.5f, 2f)
                        val spdFactor = (item.speed * item.voiceEffect.speedMul).coerceIn(0.5f, 2f)
                        playbackParams = android.media.PlaybackParams()
                            .setSpeed(spdFactor)
                            .setPitch(pitchFactor)
                    }
                    setOnCompletionListener {
                        if (channels.all { ch -> !ch.player.isPlaying }) {
                            playing = false
                            onEnded()
                        }
                    }
                }
                val eq = try {
                    android.media.audiofx.Equalizer(0, mp.audioSessionId).apply {
                        enabled = item.enhancedQuality ||
                            item.noiseReduceEnabled ||
                            item.eqPreset != com.example.data.EqPreset.FLAT ||
                            item.voiceEffect != com.example.data.VoiceEffectPreset.NORMAL
                        applyEqPreset(this, item.eqPreset, item.voiceEffect, item.enhancedQuality, item.noiseReduceEnabled)
                    }
                } catch (_: Exception) { null }
                val ch = ActiveChannel(item.id, mp, eq, item)
                duckGains[item.id] = 1f
                applyVolumeEnvelope(ch)
                mp.start()
                channels += ch
                startedAny = true
            } catch (_: Exception) {}
        }
        if (startedAny) {
            playing = true
            handler.post(envelopeTicker)
        } else {
            onEnded()
        }
    }

    fun setGlobalDucking(enabled: Boolean) {
        globalDucking = enabled
        channels.forEach { applyVolumeEnvelope(it) }
    }

    fun updateTrack(item: com.example.data.AudioTrackItem) {
        val ch = channels.firstOrNull { it.trackId == item.id } ?: return
        ch.item = item
        ch.player.isLooping = item.looped
        ch.equalizer?.let {
            it.enabled = item.enhancedQuality ||
                item.noiseReduceEnabled ||
                item.eqPreset != com.example.data.EqPreset.FLAT ||
                item.voiceEffect != com.example.data.VoiceEffectPreset.NORMAL
            applyEqPreset(it, item.eqPreset, item.voiceEffect, item.enhancedQuality, item.noiseReduceEnabled)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val basePitch = Math.pow(2.0, item.pitchSemitones.toDouble() / 12.0).toFloat()
                val pitchFactor = (basePitch * item.voiceEffect.pitchMul).coerceIn(0.5f, 2f)
                val spdFactor = (item.speed * item.voiceEffect.speedMul).coerceIn(0.5f, 2f)
                ch.player.playbackParams = android.media.PlaybackParams()
                    .setSpeed(spdFactor)
                    .setPitch(pitchFactor)
            } catch (_: Exception) {}
        }
        applyVolumeEnvelope(ch)
    }

    fun stop() {
        playing = false
        handler.removeCallbacks(envelopeTicker)
        channels.forEach { ch ->
            try { ch.equalizer?.release() } catch (_: Exception) {}
            try { if (ch.player.isPlaying) ch.player.stop() } catch (_: Exception) {}
            try { ch.player.release() } catch (_: Exception) {}
        }
        channels.clear()
        duckGains.clear()
    }

    private fun applyEqPreset(
        eq: android.media.audiofx.Equalizer,
        preset: com.example.data.EqPreset,
        voice: com.example.data.VoiceEffectPreset,
        enhancedQuality: Boolean,
        noiseReduce: Boolean
    ) {
        try {
            val bands = eq.numberOfBands
            val range = eq.bandLevelRange
            val maxMb = range[1].toFloat()
            val enhanceBass = if (enhancedQuality) 2.2f else 0f
            val enhanceMid = if (enhancedQuality) 3.0f else 0f
            val enhanceTreble = if (enhancedQuality) 3.6f else 0f
            // Vocal Isolation / Noise Reduction cuts low rumble (<120Hz) & high hiss (>8kHz), boosts speech band (1-4kHz)
            val nrLow = if (noiseReduce) -4.5f else 0f
            val nrMid = if (noiseReduce) 4.0f else 0f
            val nrHigh = if (noiseReduce) -3.2f else 0f
            for (b in 0 until bands) {
                val frac = if (bands <= 1) 0.5f else b.toFloat() / (bands - 1)
                val db = when {
                    frac < 0.28f -> preset.bassDb + voice.bassBoostMb / 100f + enhanceBass + nrLow
                    frac < 0.72f -> preset.midDb + enhanceMid + nrMid
                    else -> preset.trebleDb + voice.trebleBoostMb / 100f + enhanceTreble + nrHigh
                }
                val level = ((db / 6f) * (maxMb * 0.72f)).toInt().coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                eq.setBandLevel(b.toShort(), level)
            }
        } catch (_: Exception) {}
    }

    private fun applyVolumeEnvelope(ch: ActiveChannel) {
        try {
            val item = ch.item
            if (item.muted) {
                ch.player.setVolume(0f, 0f); return
            }
            val pos = (ch.player.currentPosition - item.trimStartMs).coerceAtLeast(0L)
            val dur = item.durationMs.coerceAtLeast(500L)
            val fadeInGain = if (item.fadeInMs > 0L && pos < item.fadeInMs) {
                pos.toFloat() / item.fadeInMs
            } else 1f
            val rem = dur - pos
            val fadeOutGain = if (item.fadeOutMs > 0L && rem < item.fadeOutMs) {
                (rem.coerceAtLeast(0L).toFloat() / item.fadeOutMs)
            } else 1f

            // Smart Audio Ducking: smoothly lower background music to ~32% when voiceover/TTS track plays
            val isVoiceTrack = item.sourceKind == "VOICEOVER" || item.sourceKind == "TTS"
            val voiceActiveNow = channels.any { other ->
                other.trackId != item.id &&
                    !other.item.muted &&
                    (other.item.sourceKind == "VOICEOVER" || other.item.sourceKind == "TTS") &&
                    runCatching { other.player.isPlaying }.getOrDefault(false)
            }
            val shouldDuck = !isVoiceTrack && (item.duckingEnabled || globalDucking) && voiceActiveNow
            val targetDuck = if (shouldDuck) 0.32f else 1f
            val prevDuck = duckGains[item.id] ?: 1f
            val smoothDuck = prevDuck + (targetDuck - prevDuck) * 0.35f
            duckGains[item.id] = smoothDuck

            val enhanceBoost = if (item.enhancedQuality) 1.16f else 1f
            val gain = (item.volume * fadeInGain * fadeOutGain * smoothDuck * enhanceBoost).coerceIn(0f, 1.6f)
            val left = (gain * (1f - item.pan.coerceAtLeast(0f))).coerceIn(0f, 1f)
            val right = (gain * (1f + item.pan.coerceAtMost(0f))).coerceIn(0f, 1f)
            ch.player.setVolume(left, right)
        } catch (_: Exception) {}
    }
}

