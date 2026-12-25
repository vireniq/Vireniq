package com.example.viewmodel

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TtsVoiceStyle
import com.example.data.VoiceEffectPreset
import com.example.media.GifAndTtsEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.UUID

private const val TAG = "AiStudioVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

private val IMAGE_INTENT_REGEX = Regex(
    "\\b(generate|create|make|draw|paint|design|render|banao|banado|bna do|bana do)\\b.{0,28}\\b(image|photo|pic|picture|art|artwork|poster|wallpaper|logo|thumbnail|portrait|illustration|tasveer|dp)\\b" +
        "|\\b(image|photo|picture|wallpaper|logo)\\s+(generate|banao|banado|bana do|bna do)\\b" +
        "|^\\s*(draw|paint|imagine)\\s+",
    RegexOption.IGNORE_CASE
)

private val MUSIC_INTENT_REGEX = Regex(
    "\\b(music|song|lyrics|rap|melody|beat|beats|track|bgm|chords|gaana|gana|shayari|voiceover|compose|jingle)\\b",
    RegexOption.IGNORE_CASE
)

enum class AiChatMode(val label: String) {
    AUTO("Auto"),
    CHAT("Chat"),
    IMAGE("Image"),
    MUSIC("Music / Voice")
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString().take(8),
    val role: String, // "user" or "model"
    val text: String = "",
    val imageBitmap: Bitmap? = null,
    val savedImageUri: Uri? = null,
    val isMusicReply: Boolean = false,
    val audioFilePath: String? = null,
    val isSynthesizingAudio: Boolean = false,
    val isGeneratingImage: Boolean = false,
    val isError: Boolean = false,
    val hasAttachment: Boolean = false
)

class AiStudioViewModel(application: Application) : AndroidViewModel(application) {

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are Vreniq AI — the built-in intelligent assistant inside the Vreniq creative studio app. " +
                        "NEVER mention Gemini, Google, Vertex, Firebase, or any underlying model or API name; always speak naturally as Vreniq AI. " +
                        "Help with chat, photo analysis, video/reel scripts, captions, hashtags, lyrics, song/beat blueprints, " +
                        "camera/editing tips, study notes, and coding. Reply concisely in the user's language (Hindi, Hinglish, or English)."
                )
            },
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val fallbackImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite-image",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val chatHistory = mutableListOf<Content>()
    private var mediaPlayer: MediaPlayer? = null

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _activeMode = MutableStateFlow(AiChatMode.AUTO)
    val activeMode: StateFlow<AiChatMode> = _activeMode.asStateFlow()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    fun setMode(mode: AiChatMode) {
        _activeMode.value = mode
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryChatModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary chat timed out; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary chat transient failure; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackChatModel) }
    }

    private suspend fun loadScaledBitmap(uri: Uri, maxDim: Int = 1024): Bitmap? = withContext(Dispatchers.IO) {
        try {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return@withContext null
                val scale = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height, 1f)
                if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * scale).toInt().coerceAtLeast(1),
                        (raw.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else raw
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun sanitizeError(raw: String?, isImage: Boolean): String {
        val cleaned = raw.orEmpty()
            .replace("Gemini", "Vreniq AI", ignoreCase = true)
            .replace("Firebase", "cloud service", ignoreCase = true)
            .replace("Google", "cloud", ignoreCase = true)
            .trim()
        val low = raw.orEmpty().lowercase()
        return when {
            isImage && (low.contains("403") || low.contains("billing") || low.contains("quota") || low.contains("not enabled") || low.contains("permission")) ->
                "Image generation needs active cloud billing/quota enabled on the connected project. Chat & Music/Voice scripts work right away."
            cleaned.isNotBlank() -> cleaned
            isImage -> "Could not generate an image right now. Please try again."
            else -> "Request failed. Please try again."
        }
    }

    fun send(promptText: String, attachmentUri: Uri? = null) {
        val clean = promptText.trim()
        if (clean.isEmpty() && attachmentUri == null) return
        if (_isBusy.value) return

        val resolvedMode = when (_activeMode.value) {
            AiChatMode.AUTO -> when {
                IMAGE_INTENT_REGEX.containsMatchIn(clean) -> AiChatMode.IMAGE
                MUSIC_INTENT_REGEX.containsMatchIn(clean) -> AiChatMode.MUSIC
                else -> AiChatMode.CHAT
            }
            else -> _activeMode.value
        }

        when (resolvedMode) {
            AiChatMode.IMAGE -> generateImageInChat(clean, attachmentUri)
            AiChatMode.MUSIC -> sendChatInternal(clean, attachmentUri, musicMode = true)
            else -> sendChatInternal(clean, attachmentUri, musicMode = false)
        }
    }

    private fun sendChatInternal(clean: String, attachmentUri: Uri?, musicMode: Boolean) {
        val userMsg = AiChatMessage(
            role = "user",
            text = clean.ifBlank { "Analyze this photo." },
            hasAttachment = attachmentUri != null
        )
        val placeholderId = UUID.randomUUID().toString().take(8)
        _messages.value = _messages.value + userMsg + AiChatMessage(
            id = placeholderId,
            role = "model",
            text = "",
            isMusicReply = musicMode
        )
        _isBusy.value = true

        viewModelScope.launch {
            try {
                val bmp = attachmentUri?.let { loadScaledBitmap(it, 896) }
                val effectivePrompt = if (musicMode) {
                    "Create a complete, ready-to-use song/music blueprint for: \"${clean.ifBlank { "upbeat reel music" }}\". " +
                        "Include: Title, Mood & BPM, Key/Chord Progression, Suggested Instruments, and full Lyrics / Spoken Voiceover Script. " +
                        "Format cleanly without mentioning any external AI provider."
                } else {
                    clean.ifBlank { "Describe and analyze this image clearly." }
                }

                val userContent = content("user") {
                    if (bmp != null) image(bmp)
                    text(effectivePrompt)
                }
                val historySnapshot = chatHistory.toList()
                val fullReply = runWithFallback { model ->
                    val chat = model.startChat(history = historySnapshot)
                    val sb = StringBuilder()
                    chat.sendMessageStream(userContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            val soFar = sb.toString()
                            _messages.value = _messages.value.map {
                                if (it.id == placeholderId) it.copy(text = soFar) else it
                            }
                        }
                    }
                    sb.toString()
                }
                if (fullReply.isNotBlank()) {
                    chatHistory.add(content("user") { text(clean.ifBlank { "Analyzed attached image." }) })
                    chatHistory.add(content("model") { text(fullReply) })
                    while (chatHistory.size > 24) chatHistory.removeAt(0)
                } else {
                    _messages.value = _messages.value.map {
                        if (it.id == placeholderId) it.copy(text = "Empty response returned. Please try again.", isError = true) else it
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _messages.value = _messages.value.map {
                    if (it.id == placeholderId) it.copy(text = "Request timed out. Please try again.", isError = true) else it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _messages.value = _messages.value.map {
                    if (it.id == placeholderId) it.copy(text = sanitizeError(e.localizedMessage, isImage = false), isError = true) else it
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun generateImageInChat(clean: String, refUri: Uri?) {
        val prompt = clean.ifBlank { "Enhance and stylize this photo beautifully." }
        val userMsg = AiChatMessage(
            role = "user",
            text = prompt,
            hasAttachment = refUri != null
        )
        val placeholderId = UUID.randomUUID().toString().take(8)
        _messages.value = _messages.value + userMsg + AiChatMessage(
            id = placeholderId,
            role = "model",
            text = "Creating your image (30–60s)…",
            isGeneratingImage = true
        )
        _isBusy.value = true

        viewModelScope.launch {
            try {
                val refBmp = refUri?.let { loadScaledBitmap(it, 1024) }
                suspend fun callImg(model: GenerativeModel): Bitmap? {
                    val response = if (refBmp != null) {
                        model.generateContent(
                            content {
                                image(refBmp)
                                text(prompt)
                            }
                        )
                    } else {
                        model.generateContent(prompt)
                    }
                    return response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }

                val bmp = try {
                    withTimeout(IMAGE_TIMEOUT_MS) { callImg(primaryImageModel) }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Primary image model timed out; trying fallback", e)
                    withTimeout(IMAGE_TIMEOUT_MS) { callImg(fallbackImageModel) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientFailure(e)) throw e
                    Log.w(TAG, "Primary image model transient error; trying fallback", e)
                    withTimeout(IMAGE_TIMEOUT_MS) { callImg(fallbackImageModel) }
                }

                if (bmp != null) {
                    _messages.value = _messages.value.map {
                        if (it.id == placeholderId) {
                            it.copy(
                                text = "",
                                imageBitmap = bmp,
                                isGeneratingImage = false
                            )
                        } else it
                    }
                } else {
                    _messages.value = _messages.value.map {
                        if (it.id == placeholderId) {
                            it.copy(
                                text = sanitizeError("No image returned. Cloud billing/quota may be required.", isImage = true),
                                isGeneratingImage = false,
                                isError = true
                            )
                        } else it
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _messages.value = _messages.value.map {
                    if (it.id == placeholderId) {
                        it.copy(text = "Image generation timed out after 60 seconds. Please try again.", isGeneratingImage = false, isError = true)
                    } else it
                }
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image generation quota exceeded", e)
                _messages.value = _messages.value.map {
                    if (it.id == placeholderId) {
                        it.copy(text = sanitizeError("quota billing", isImage = true), isGeneratingImage = false, isError = true)
                    } else it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _messages.value = _messages.value.map {
                    if (it.id == placeholderId) {
                        it.copy(text = sanitizeError(e.localizedMessage, isImage = true), isGeneratingImage = false, isError = true)
                    } else it
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveMessageImage(messageId: String, onDone: (Uri?) -> Unit) {
        val msg = _messages.value.firstOrNull { it.id == messageId } ?: return
        val bmp = msg.imageBitmap ?: return
        msg.savedImageUri?.let {
            onDone(it)
            return
        }
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "Vreniq_AI_${System.currentTimeMillis()}.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Vreniq")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                    }
                    val uri = getApplication<Application>().contentResolver.insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
                    ) ?: return@withContext null
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        getApplication<Application>().contentResolver.update(uri, values, null, null)
                    }
                    uri
                } catch (_: Exception) {
                    null
                }
            }
            if (saved != null) {
                _messages.value = _messages.value.map {
                    if (it.id == messageId) it.copy(savedImageUri = saved) else it
                }
            }
            onDone(saved)
        }
    }

    fun toggleSpeakMessage(messageId: String, onError: (String) -> Unit) {
        val msg = _messages.value.firstOrNull { it.id == messageId } ?: return
        if (_playingMessageId.value == messageId) {
            stopAudio()
            return
        }
        stopAudio()

        val existing = msg.audioFilePath?.let { File(it) }?.takeIf { it.exists() }
        if (existing != null) {
            playAudioFile(messageId, existing, onError)
            return
        }

        val cleanScript = msg.text
            .replace(Regex("[*_#`]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(800)
        if (cleanScript.isBlank()) return

        _messages.value = _messages.value.map {
            if (it.id == messageId) it.copy(isSynthesizingAudio = true) else it
        }
        viewModelScope.launch {
            val res = GifAndTtsEngine.synthesizeSpeechToFile(
                context = getApplication(),
                script = cleanScript,
                voicePreset = VoiceEffectPreset.NORMAL,
                voiceStyle = TtsVoiceStyle.FEMALE_SOFT
            )
            _messages.value = _messages.value.map {
                if (it.id == messageId) it.copy(isSynthesizingAudio = false) else it
            }
            res.fold(
                onSuccess = { file ->
                    _messages.value = _messages.value.map {
                        if (it.id == messageId) it.copy(audioFilePath = file.absolutePath) else it
                    }
                    playAudioFile(messageId, file, onError)
                },
                onFailure = { err ->
                    onError(err.localizedMessage ?: "Voice playback unavailable on this device.")
                }
            )
        }
    }

    private fun playAudioFile(messageId: String, file: File, onError: (String) -> Unit) {
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener { stopAudio() }
                setOnErrorListener { _, _, _ ->
                    stopAudio()
                    true
                }
                prepare()
                start()
            }
            _playingMessageId.value = messageId
        } catch (e: Exception) {
            stopAudio()
            onError(e.localizedMessage ?: "Could not play audio.")
        }
    }

    private fun stopAudio() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _playingMessageId.value = null
    }

    fun clearChat() {
        stopAudio()
        chatHistory.clear()
        _messages.value = emptyList()
    }

    override fun onCleared() {
        stopAudio()
        super.onCleared()
    }
}
