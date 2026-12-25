package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.TtsGender
import com.example.data.TtsVoiceStyle
import com.example.data.VoiceEffectPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * Pure Kotlin engines requiring zero extra dependencies:
 * 1. Animated GIF89a exporter (zoom/pan Ken-Burns frames for Photos or video frames!)
 * 2. Real Android Text-to-Speech (TTS) audio file synthesizer into app filesDir
 * 3. Peak-based automatic Beat Marker detector for timeline sync
 */
object GifAndTtsEngine {

    /**
     * Detects musical beats from normalized waveform peaks and returns millisecond timestamps.
     */
    fun detectBeatsFromPeaks(peaks: List<Float>, durationMs: Long): List<Long> {
        if (peaks.size < 4 || durationMs <= 0L) {
            // Default 120 BPM guide grid when no peaks exist
            val step = 500L
            return generateSequence(step) { it + step }.takeWhile { it < durationMs }.take(24).toList()
        }
        val avg = peaks.average().toFloat()
        val threshold = (avg * 1.22f).coerceIn(0.35f, 0.92f)
        val beats = mutableListOf<Long>()
        val minGapMs = 360L
        for (i in 1 until peaks.size - 1) {
            val cur = peaks[i]
            if (cur >= threshold && cur >= peaks[i - 1] && cur >= peaks[i + 1]) {
                val tMs = (i.toFloat() / peaks.size.toFloat() * durationMs).toLong()
                if (beats.isEmpty() || tMs - beats.last() >= minGapMs) {
                    beats += tMs
                }
            }
        }
        return if (beats.isNotEmpty()) beats else listOf(durationMs / 4, durationMs / 2, (durationMs * 3) / 4)
    }

    /**
     * Real Android Text-to-Speech voiceover generator saving an actual playable .wav file.
     */
    suspend fun synthesizeSpeechToFile(
        context: Context,
        script: String,
        voicePreset: VoiceEffectPreset = VoiceEffectPreset.NORMAL,
        voiceStyle: TtsVoiceStyle? = null
    ): Result<File> = withContext(Dispatchers.Main) {
        if (script.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter text to speak first."))
        }
        val dir = File(context.filesDir, "captures").apply { mkdirs() }
        val outFile = File(dir, "tts_${System.currentTimeMillis()}.wav")
        var ttsRef: TextToSpeech? = null
        try {
            val result = suspendCancellableCoroutine<Result<File>> { cont ->
                var ready = false
                ttsRef = TextToSpeech(context.applicationContext) { status ->
                    val tts = ttsRef
                    if (status != TextToSpeech.SUCCESS || tts == null) {
                        if (cont.isActive) cont.resume(Result.failure(IllegalStateException("Text-to-Speech engine unavailable on this device.")))
                        return@TextToSpeech
                    }
                    ready = true
                    val targetLocale = Locale.getDefault()
                    tts.language = targetLocale

                    // Pick best matching Male/Female voice from installed device TTS voices if available
                    if (voiceStyle != null) {
                        runCatching {
                            val voices = tts.voices?.toList().orEmpty()
                            val localeMatches = voices.filter { v ->
                                v.locale.language.equals(targetLocale.language, ignoreCase = true)
                            }.ifEmpty { voices }
                            val genderWord = if (voiceStyle.gender == TtsGender.MALE) "male" else "female"
                            val oppositeWord = if (voiceStyle.gender == TtsGender.MALE) "female" else "male"
                            val matched = localeMatches.firstOrNull { v ->
                                val lower = v.name.lowercase(Locale.US)
                                voiceStyle.voiceHints.any { hint -> lower.contains(hint) } &&
                                    !(voiceStyle.gender == TtsGender.MALE && lower.contains("female"))
                            } ?: localeMatches.firstOrNull { v ->
                                val lower = v.name.lowercase(Locale.US)
                                lower.contains(genderWord) && !(voiceStyle.gender == TtsGender.MALE && lower.contains(oppositeWord))
                            } ?: if (localeMatches.size >= 2) {
                                // Fallback: deterministically choose distinct voices for male vs female
                                val sorted = localeMatches.sortedBy { it.name }
                                if (voiceStyle.gender == TtsGender.MALE) sorted.first() else sorted.last()
                            } else {
                                null
                            }
                            if (matched != null) {
                                tts.voice = matched
                            }
                        }
                    }

                    val effectivePitch = ((voiceStyle?.pitchMul ?: 1f) * voicePreset.pitchMul).coerceIn(0.5f, 2.0f)
                    val effectiveSpeed = ((voiceStyle?.speedMul ?: 1f) * voicePreset.speedMul).coerceIn(0.5f, 2.0f)
                    tts.setPitch(effectivePitch)
                    tts.setSpeechRate(effectiveSpeed)
                    val uttId = "vreniq_${UUID.randomUUID()}"
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == uttId && cont.isActive) {
                                cont.resume(Result.success(outFile))
                            }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (cont.isActive) cont.resume(Result.failure(IllegalStateException("TTS synthesis failed.")))
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (cont.isActive) cont.resume(Result.failure(IllegalStateException("TTS error ($errorCode).")))
                        }
                    })
                    val r = tts.synthesizeToFile(script.take(360), null, outFile, uttId)
                    if (r != TextToSpeech.SUCCESS && cont.isActive) {
                        cont.resume(Result.failure(IllegalStateException("Could not start TTS synthesis.")))
                    }
                }
                cont.invokeOnCancellation {
                    if (ready) {
                        try { ttsRef?.stop() } catch (_: Exception) {}
                    }
                }
            }
            result
        } finally {
            try { ttsRef?.shutdown() } catch (_: Exception) {}
        }
    }

    /**
     * Generates a looping animated GIF89a from a list of frames (scaled cleanly to <= 360px wide)
     * and saves it to Pictures/Vreniq via MediaStore (zero broad storage permissions!).
     */
    suspend fun exportAnimatedGifToMediaStore(
        context: Context,
        sourceBitmap: Bitmap,
        delayCs: Int = 18
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val targetW = 320
            val targetH = ((sourceBitmap.height.toFloat() / sourceBitmap.width.coerceAtLeast(1)) * targetW)
                .toInt().coerceIn(180, 480)
            // Build 6 smooth zoom/pulse animation frames for instant Reels/WhatsApp GIF sharing
            val scales = listOf(1.00f, 1.04f, 1.08f, 1.10f, 1.07f, 1.03f)
            val frames = scales.map { sc ->
                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val m = Matrix().apply {
                    val baseScale = maxOf(
                        targetW.toFloat() / sourceBitmap.width.coerceAtLeast(1),
                        targetH.toFloat() / sourceBitmap.height.coerceAtLeast(1)
                    ) * sc
                    postScale(baseScale, baseScale)
                    postTranslate(
                        (targetW - sourceBitmap.width * baseScale) / 2f,
                        (targetH - sourceBitmap.height * baseScale) / 2f
                    )
                }
                canvas.drawBitmap(sourceBitmap, m, null)
                bmp
            }
            val gifBytes = encodeGif89a(frames, targetW, targetH, delayCs)
            frames.forEach { it.recycle() }

            val name = "Vreniq_${System.currentTimeMillis()}.gif"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/gif")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Vreniq")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(IllegalStateException("Unable to create MediaStore GIF entry."))
            context.contentResolver.openOutputStream(uri)?.use { it.write(gifBytes) }
                ?: return@withContext Result.failure(IllegalStateException("Unable to write GIF bytes."))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Real multi-frame Video-to-GIF exporter: samples 8 evenly spaced actual frames from the video URI
     * and encodes them into a looping GIF89a saved to Pictures/Vreniq.
     */
    suspend fun exportVideoToGifToMediaStore(
        context: Context,
        videoUri: Uri,
        includeWatermark: Boolean = false,
        watermarkText: String = "VRENIQ",
        delayCs: Int = 22
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val mmr = android.media.MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        try {
            mmr.setDataSource(context, videoUri)
            val durMs = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(1000L) ?: 4000L
            val targetW = 320
            val count = 8
            var targetH = 180
            for (i in 0 until count) {
                val timeUs = ((durMs * i) / count.coerceAtLeast(1)) * 1000L
                val raw = mmr.getFrameAtTime(timeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
                if (frames.isEmpty()) {
                    targetH = ((raw.height.toFloat() / raw.width.coerceAtLeast(1)) * targetW)
                        .toInt().coerceIn(180, 480)
                }
                val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                raw.recycle()
                frames += if (includeWatermark) {
                    val stamped = CanvasRenderEngine.stampWatermark(scaled, watermarkText)
                    scaled.recycle()
                    stamped
                } else scaled
            }
            if (frames.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Could not decode frames from video for GIF."))
            }
            val gifBytes = encodeGif89a(frames, targetW, targetH, delayCs)
            val name = "Vreniq_Video_${System.currentTimeMillis()}.gif"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/gif")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Vreniq")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(IllegalStateException("Unable to create MediaStore GIF entry."))
            context.contentResolver.openOutputStream(uri)?.use { it.write(gifBytes) }
                ?: return@withContext Result.failure(IllegalStateException("Unable to write GIF bytes."))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            frames.forEach { if (!it.isRecycled) it.recycle() }
            try { mmr.release() } catch (_: Exception) {}
        }
    }

    /**
     * Compact GIF89a encoder with a crisp 216-color web-safe palette (6x6x6 RGB cube) + looping NETSCAPE2.0 extension.
     */
    private fun encodeGif89a(frames: List<Bitmap>, w: Int, h: Int, delayCs: Int): ByteArray {
        val out = ByteArrayOutputStream()
        // Header
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShortLE(out, w)
        writeShortLE(out, h)
        // Global Color Table Flag (1) + Color Res (7) + Sort (0) + Size (7 => 256 entries)
        out.write(0xF7)
        out.write(0x00) // bg index
        out.write(0x00) // pixel aspect ratio

        // 256-entry palette: 0..215 = 6x6x6 web-safe cube, 216..255 = grayscale ramp
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    out.write(r * 51)
                    out.write(g * 51)
                    out.write(b * 51)
                }
            }
        }
        for (i in 0 until 40) {
            val v = (i * 255) / 39
            out.write(v); out.write(v); out.write(v)
        }

        // NETSCAPE2.0 infinite loop block
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))

        val pixels = IntArray(w * h)
        val indexed = ByteArray(w * h)
        for (bmp in frames) {
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            for (i in pixels.indices) {
                val c = pixels[i]
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                if (abs(r - g) < 8 && abs(g - b) < 8) {
                    indexed[i] = (216 + (r * 39) / 255).toByte()
                } else {
                    val ri = (r + 25) / 51
                    val gi = (g + 25) / 51
                    val bi = (b + 25) / 51
                    indexed[i] = (ri * 36 + gi * 6 + bi).coerceIn(0, 215).toByte()
                }
            }
            // Graphic Control Extension
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x04))
            writeShortLE(out, delayCs)
            out.write(0x00) // transparent index
            out.write(0x00) // terminator
            // Image Descriptor
            out.write(0x2C)
            writeShortLE(out, 0); writeShortLE(out, 0)
            writeShortLE(out, w); writeShortLE(out, h)
            out.write(0x00) // no local table
            // Uncompressed-style LZW (minCodeSize = 8, clear codes every 120 bytes => universal decoder support!)
            writeUncompressedLzw(out, indexed, 8)
        }
        out.write(0x3B) // Trailer
        return out.toByteArray()
    }

    private fun writeShortLE(out: OutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    private fun writeUncompressedLzw(out: OutputStream, data: ByteArray, minCodeSize: Int) {
        out.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        val codeSize = minCodeSize + 1 // 9 bits
        var bitBuf = 0
        var bitCount = 0
        val sub = ByteArrayOutputStream()

        fun flushBits(force: Boolean = false) {
            while (bitCount >= 8 || (force && bitCount > 0)) {
                sub.write(bitBuf and 0xFF)
                bitBuf = bitBuf ushr 8
                bitCount -= 8
                if (sub.size() >= 254) {
                    val bytes = sub.toByteArray()
                    out.write(bytes.size)
                    out.write(bytes)
                    sub.reset()
                }
            }
        }

        fun emit(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            flushBits()
        }

        emit(clearCode)
        var sinceClear = 0
        for (b in data) {
            emit(b.toInt() and 0xFF)
            sinceClear++
            if (sinceClear >= 240) {
                emit(clearCode)
                sinceClear = 0
            }
        }
        emit(eoiCode)
        flushBits(force = true)
        if (sub.size() > 0) {
            val bytes = sub.toByteArray()
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00) // block terminator
    }
}
