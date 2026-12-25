package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiEnhanceRecipe
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiEnhancerRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

private val enhanceRecipeSchema = Schema.obj(
    properties = mapOf(
        "brightness" to Schema.double(description = "Brightness offset between -0.35 and 0.35"),
        "contrast" to Schema.double(description = "Contrast multiplier between 0.85 and 1.45"),
        "saturation" to Schema.double(description = "Saturation multiplier between 0.85 and 1.45"),
        "warmth" to Schema.double(description = "Warmth shift between -0.30 and 0.30"),
        "tint" to Schema.double(description = "Tint shift between -0.20 and 0.20"),
        "exposure" to Schema.double(description = "Exposure EV offset between -0.60 and 0.60"),
        "sharpness" to Schema.double(description = "Sharpness boost between 0.10 and 0.85"),
        "vignette" to Schema.double(description = "Subtle vignette between 0.0 and 0.45"),
        "denoise" to Schema.double(description = "Noise reduction between 0.05 and 0.65"),
        "stabilizeLevel" to Schema.integer(description = "Recommended video stabilization level 0..3"),
        "recommendedFilterId" to Schema.enumeration(
            values = listOf(
                "normal", "cinema_warm", "teal_orange", "vivid_pop",
                "golden_hour", "moody_fade", "crisp_hd", "noir", "vintage_film", "matte_soft"
            ),
            description = "Best matching color preset"
        ),
        "summary" to Schema.string(description = "Short 1-2 sentence explanation of the enhancement recipe")
    )
)

class AiEnhancerRepository {

    private fun recipeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = enhanceRecipeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryEnhanceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = recipeConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackEnhanceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = recipeConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryCaptionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackCaptionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun scaleBitmapForUpload(source: Bitmap, maxDim: Int = 768): Bitmap {
        val ratio = minOf(maxDim.toFloat() / source.width, maxDim.toFloat() / source.height, 1f)
        return if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * ratio).toInt().coerceAtLeast(1),
                (source.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }
    }

    suspend fun analyzeAndEnhance(frame: Bitmap?, contextHint: String): Result<AiEnhanceRecipe> {
        return try {
            val scaled = frame?.let { scaleBitmapForUpload(it) }
            val prompt = content {
                if (scaled != null) {
                    image(scaled)
                }
                text(
                    "You are Vreniq's color grading and video quality enhancement director. " +
                        "Inspect this ${contextHint} and return a balanced, natural pro enhancement recipe " +
                        "to boost clarity, dynamic range, sharpness, denoise, and color harmony without oversaturating."
                )
            }
            val rawJson = runWithFallback(primaryEnhanceModel, fallbackEnhanceModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI enhancer returned an empty recipe."))
            }
            val j = JSONObject(rawJson)
            val recipe = AiEnhanceRecipe(
                brightness = j.optDouble("brightness", 0.04).toFloat().coerceIn(-0.4f, 0.4f),
                contrast = j.optDouble("contrast", 1.12).toFloat().coerceIn(0.8f, 1.6f),
                saturation = j.optDouble("saturation", 1.10).toFloat().coerceIn(0.75f, 1.6f),
                warmth = j.optDouble("warmth", 0.05).toFloat().coerceIn(-0.35f, 0.35f),
                tint = j.optDouble("tint", 0.0).toFloat().coerceIn(-0.25f, 0.25f),
                exposure = j.optDouble("exposure", 0.1).toFloat().coerceIn(-0.8f, 0.8f),
                sharpness = j.optDouble("sharpness", 0.35).toFloat().coerceIn(0f, 1f),
                vignette = j.optDouble("vignette", 0.12).toFloat().coerceIn(0f, 0.6f),
                denoise = j.optDouble("denoise", 0.2).toFloat().coerceIn(0f, 0.8f),
                stabilizeLevel = j.optInt("stabilizeLevel", 1).coerceIn(0, 3),
                recommendedFilterId = j.optString("recommendedFilterId", "crisp_hd"),
                summary = j.optString("summary", "Balanced clarity, dynamic range, and gentle denoise applied.")
            )
            Result.success(recipe)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI enhance timed out", e)
            Result.failure(Exception("AI analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI enhance failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateHookCaption(
        topic: String,
        onPartial: (String) -> Unit
    ): Result<String> {
        return try {
            val prompt = "Write 1 punchy, short on-screen video hook caption (max 7 words, no quotes, no emojis) for a short-form reel about: $topic"
            val result = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onPartial(sb.toString().trim())
                    }
                }
                sb.toString().trim()
            }
            if (result.isBlank()) Result.failure(IllegalStateException("Empty caption response."))
            else Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Caption generation timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Caption generation failed", e)
            Result.failure(e)
        }
    }
}
