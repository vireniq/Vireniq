package com.example.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.ColorFilter
import com.example.data.ChromaKeyConfig
import com.example.data.ColorAdjustments
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class FilterPreset(
    val id: String,
    val name: String,
    val adjustments: ColorAdjustments,
    val category: String = "Feature"
)

object ColorGradingEngine {

    val filterCategories: List<String> = listOf(
        "Feature", "Film", "Moody", "Warm", "Cool", "Bright", "Retro", "Cinema", "Neon", "Mono"
    )

    val presets: List<FilterPreset> = listOf(
        FilterPreset("normal", "Original", ColorAdjustments(), "Feature"),
        FilterPreset("crisp_hd", "Crisp HD", ColorAdjustments(contrast = 1.14f, saturation = 1.08f, sharpness = 0.45f, exposure = 0.1f), "Feature"),
        FilterPreset("teal_orange", "Teal & O", ColorAdjustments(contrast = 1.22f, saturation = 1.16f, warmth = 0.16f, tint = -0.14f, vignette = 0.2f), "Feature"),
        FilterPreset("cinema_warm", "Cinema 1", ColorAdjustments(contrast = 1.18f, saturation = 0.94f, warmth = 0.22f, vignette = 0.24f), "Cinema"),
        FilterPreset("cinema_teal", "Cinema 2", ColorAdjustments(contrast = 1.2f, saturation = 0.96f, warmth = -0.18f, tint = -0.08f, shadow = -0.12f, vignette = 0.3f), "Cinema"),
        FilterPreset("cinema_amber", "Amber", ColorAdjustments(contrast = 1.15f, saturation = 1.1f, warmth = 0.35f, highlight = 0.1f, fade = 0.12f), "Cinema"),
        FilterPreset("golden_hour", "Golden", ColorAdjustments(brightness = 0.05f, contrast = 1.08f, saturation = 1.24f, warmth = 0.38f, exposure = 0.15f), "Warm"),
        FilterPreset("sunset", "Sunset", ColorAdjustments(contrast = 1.12f, saturation = 1.28f, warmth = 0.42f, tint = 0.14f), "Warm"),
        FilterPreset("latte", "Latte", ColorAdjustments(brightness = 0.06f, contrast = 0.94f, saturation = 0.86f, warmth = 0.26f, fade = 0.18f), "Warm"),
        FilterPreset("foodie", "Foodie", ColorAdjustments(contrast = 1.16f, saturation = 1.32f, warmth = 0.22f, sharpness = 0.35f), "Warm"),
        FilterPreset("vivid_pop", "Vivid", ColorAdjustments(contrast = 1.16f, saturation = 1.42f, sharpness = 0.25f), "Bright"),
        FilterPreset("clear_day", "Clear", ColorAdjustments(brightness = 0.07f, contrast = 1.1f, saturation = 1.14f, highlight = 0.18f, sharpness = 0.2f), "Bright"),
        FilterPreset("cream", "Cream", ColorAdjustments(brightness = 0.1f, contrast = 0.9f, saturation = 0.88f, warmth = 0.14f, fade = 0.15f), "Bright"),
        FilterPreset("pastel", "Pastel", ColorAdjustments(brightness = 0.1f, contrast = 0.88f, saturation = 0.92f, tint = 0.12f), "Bright"),
        FilterPreset("dreamy", "Dreamy", ColorAdjustments(brightness = 0.09f, contrast = 0.86f, saturation = 1.05f, warmth = 0.12f, tint = 0.18f, fade = 0.28f), "Bright"),
        FilterPreset("moody_fade", "Moody 1", ColorAdjustments(brightness = -0.06f, contrast = 0.92f, saturation = 0.72f, warmth = -0.12f, vignette = 0.36f, fade = 0.22f), "Moody"),
        FilterPreset("matte_soft", "Matte", ColorAdjustments(brightness = 0.08f, contrast = 0.86f, saturation = 0.85f, warmth = 0.08f, fade = 0.32f), "Moody"),
        FilterPreset("espresso", "Espresso", ColorAdjustments(brightness = -0.08f, contrast = 1.16f, saturation = 0.78f, warmth = 0.3f, vignette = 0.3f), "Moody"),
        FilterPreset("cocoa", "Cocoa", ColorAdjustments(brightness = -0.05f, contrast = 1.05f, saturation = 0.76f, warmth = 0.24f, fade = 0.18f), "Moody"),
        FilterPreset("vintage_film", "Film 98", ColorAdjustments(contrast = 0.96f, saturation = 0.82f, warmth = 0.28f, tint = 0.06f, grain = 0.35f, vignette = 0.28f, fade = 0.2f), "Film"),
        FilterPreset("kodak_gold", "Kodak", ColorAdjustments(contrast = 1.08f, saturation = 1.14f, warmth = 0.24f, grain = 0.22f, shadow = 0.08f), "Film"),
        FilterPreset("film_04", "Portra", ColorAdjustments(brightness = 0.05f, contrast = 0.94f, saturation = 0.96f, warmth = 0.16f, tint = 0.08f, fade = 0.14f), "Film"),
        FilterPreset("retro_barn", "Barn", ColorAdjustments(contrast = 1.04f, saturation = 0.78f, warmth = 0.34f, vignette = 0.32f, grain = 0.3f), "Retro"),
        FilterPreset("festive", "Festive", ColorAdjustments(contrast = 1.18f, saturation = 1.32f, warmth = 0.3f, tint = 0.06f), "Retro"),
        FilterPreset("arctic", "Arctic", ColorAdjustments(contrast = 1.06f, saturation = 0.9f, warmth = -0.32f, exposure = 0.18f), "Cool"),
        FilterPreset("jade", "Jade", ColorAdjustments(contrast = 1.08f, saturation = 0.96f, warmth = -0.18f, tint = -0.2f), "Cool"),
        FilterPreset("mint", "Mint", ColorAdjustments(brightness = 0.06f, contrast = 0.98f, saturation = 0.94f, warmth = -0.22f, tint = -0.14f), "Cool"),
        FilterPreset("moss", "Moss", ColorAdjustments(contrast = 1.12f, saturation = 0.88f, warmth = -0.1f, tint = -0.24f), "Cool"),
        FilterPreset("forest", "Forest", ColorAdjustments(contrast = 1.1f, saturation = 0.95f, warmth = -0.08f, tint = -0.22f), "Cool"),
        FilterPreset("cyber_neon", "Neon 1", ColorAdjustments(contrast = 1.28f, saturation = 1.38f, warmth = -0.26f, tint = 0.24f), "Neon"),
        FilterPreset("tokyo", "Tokyo", ColorAdjustments(contrast = 1.2f, saturation = 1.18f, warmth = -0.2f, tint = 0.16f, hue = 0.12f), "Neon"),
        FilterPreset("duo_aura", "Aura", ColorAdjustments(contrast = 1.24f, saturation = 1.3f, warmth = 0.18f, tint = 0.32f, hue = -0.18f), "Neon"),
        FilterPreset("noir", "Noir", ColorAdjustments(contrast = 1.38f, saturation = 0f, brightness = -0.04f, vignette = 0.35f), "Mono"),
        FilterPreset("bw_clean", "Mono", ColorAdjustments(contrast = 1.12f, saturation = 0f, exposure = 0.1f), "Mono"),
        FilterPreset("bw_fade", "Lunar", ColorAdjustments(contrast = 0.95f, saturation = 0f, fade = 0.3f, grain = 0.25f), "Mono")
    )

    fun presetById(id: String): FilterPreset =
        presets.firstOrNull { it.id == id } ?: presets.first()

    fun combine(filterId: String, strength: Float, manual: ColorAdjustments): ColorAdjustments {
        val f = presetById(filterId).adjustments
        val s = strength.coerceIn(0f, 1f)
        return ColorAdjustments(
            brightness = (f.brightness * s + manual.brightness).coerceIn(-1f, 1f),
            contrast = (1f + (f.contrast - 1f) * s) * manual.contrast,
            saturation = (1f + (f.saturation - 1f) * s) * manual.saturation,
            warmth = (f.warmth * s + manual.warmth).coerceIn(-1f, 1f),
            tint = (f.tint * s + manual.tint).coerceIn(-1f, 1f),
            exposure = (f.exposure * s + manual.exposure).coerceIn(-2f, 2f),
            sharpness = maxOf(f.sharpness * s, manual.sharpness).coerceIn(0f, 1f),
            vignette = (f.vignette * s + manual.vignette).coerceIn(0f, 1f),
            denoise = maxOf(f.denoise * s, manual.denoise).coerceIn(0f, 1f),
            grain = (f.grain * s + manual.grain).coerceIn(0f, 1f),
            fade = (f.fade * s + manual.fade).coerceIn(0f, 1f),
            highlight = (f.highlight * s + manual.highlight).coerceIn(-1f, 1f),
            shadow = (f.shadow * s + manual.shadow).coerceIn(-1f, 1f),
            hue = (f.hue * s + manual.hue).coerceIn(-1f, 1f)
        )
    }

    fun buildAndroidColorMatrix(adj: ColorAdjustments): ColorMatrix {
        val result = ColorMatrix()

        // Hue rotation (-1..1 => -180..180 deg subtle shift scaled to -45..45 deg for natural video grading)
        if (abs(adj.hue) > 0.005f) {
            val angle = adj.hue * 45.0 * Math.PI / 180.0
            val cosA = kotlin.math.cos(angle).toFloat()
            val sinA = kotlin.math.sin(angle).toFloat()
            val lumR = 0.213f
            val lumG = 0.715f
            val lumB = 0.072f
            val hueMat = ColorMatrix(
                floatArrayOf(
                    lumR + cosA * (1 - lumR) + sinA * (-lumR), lumG + cosA * (-lumG) + sinA * (-lumG), lumB + cosA * (-lumB) + sinA * (1 - lumB), 0f, 0f,
                    lumR + cosA * (-lumR) + sinA * 0.143f, lumG + cosA * (1 - lumG) + sinA * 0.140f, lumB + cosA * (-lumB) + sinA * (-0.283f), 0f, 0f,
                    lumR + cosA * (-lumR) + sinA * (-(1 - lumR)), lumG + cosA * (-lumG) + sinA * lumG, lumB + cosA * (1 - lumB) + sinA * lumB, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(hueMat)
        }

        // Saturation
        val sat = ColorMatrix().apply { setSaturation(adj.saturation.coerceIn(0f, 2.5f)) }
        result.postConcat(sat)

        // Contrast + Exposure + Brightness + Highlights/Shadows + Matte Fade
        val evGain = 2.0.pow((adj.exposure + adj.highlight * 0.25f).toDouble()).toFloat()
        val fadeLift = adj.fade.coerceIn(0f, 1f) * 42f
        val shadowLift = adj.shadow * 28f
        val c = adj.contrast.coerceIn(0.1f, 2.5f) * evGain * (1f - adj.fade.coerceIn(0f, 1f) * 0.25f)
        val translate = (0.5f * (1f - adj.contrast) + adj.brightness * 0.5f) * 255f + fadeLift + shadowLift
        val contrastMat = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate,
                0f, c, 0f, 0f, translate,
                0f, 0f, c, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(contrastMat)

        // Warmth (Red vs Blue) & Tint (Green vs Magenta)
        val rShift = adj.warmth * 32f
        val bShift = -adj.warmth * 32f
        val gShift = -adj.tint * 24f
        val wbMat = ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, rShift,
                0f, 1f, 0f, 0f, gShift,
                0f, 0f, 1f, 0f, bShift,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(wbMat)
        return result
    }

    fun buildComposeColorFilter(filterId: String, strength: Float, manual: ColorAdjustments): ColorFilter {
        val combined = combine(filterId, strength, manual)
        val mat = buildAndroidColorMatrix(combined)
        return ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(mat.array))
    }

    fun applyToBitmap(source: Bitmap, filterId: String, strength: Float, manual: ColorAdjustments): Bitmap {
        val combined = combine(filterId, strength, manual)
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(combined))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        if (combined.vignette > 0.01f) {
            val radius = maxOf(out.width, out.height) * 0.72f
            val alpha = (combined.vignette.coerceIn(0f, 1f) * 190).toInt()
            val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    out.width / 2f,
                    out.height / 2f,
                    radius,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 0, 0, 0)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), vPaint)
        }
        return out
    }

    /**
     * Real Chroma Key alpha-mask processor for overlay/photo cutouts.
     * Supports green screen, blue screen, or any custom hex target color with similarity/feather/spill.
     */
    fun applyChromaKey(source: Bitmap, config: ChromaKeyConfig): Bitmap {
        if (!config.chromaEnabled) return source
        val target = try {
            Color.parseColor(config.keyColorHex)
        } catch (_: Exception) {
            Color.GREEN
        }
        val tr = Color.red(target) / 255f
        val tg = Color.green(target) / 255f
        val tb = Color.blue(target) / 255f

        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val sim = config.similarity.coerceIn(0.05f, 0.9f)
        val smooth = config.smoothness.coerceIn(0.01f, 0.5f)
        val spill = config.spill.coerceIn(0f, 1f)

        for (i in pixels.indices) {
            val px = pixels[i]
            val r = Color.red(px) / 255f
            val g = Color.green(px) / 255f
            val b = Color.blue(px) / 255f
            val a = Color.alpha(px) / 255f

            val dist = sqrt((r - tr) * (r - tr) + (g - tg) * (g - tg) + (b - tb) * (b - tb)) / 1.732f
            val alphaFactor = when {
                dist <= sim -> 0f
                dist >= sim + smooth -> 1f
                else -> (dist - sim) / smooth
            }

            // Spill suppression desaturates key-color bleed along subject edges
            var nr = r
            var ng = g
            var nb = b
            if (alphaFactor < 1f && spill > 0f) {
                val avg = (r + g + b) / 3f
                val k = (1f - alphaFactor) * spill
                nr = r + (avg - r) * k
                ng = g + (avg - g) * k
                nb = b + (avg - b) * k
            }
            pixels[i] = Color.argb(
                (a * alphaFactor * 255f).toInt().coerceIn(0, 255),
                (nr * 255f).toInt().coerceIn(0, 255),
                (ng * 255f).toInt().coerceIn(0, 255),
                (nb * 255f).toInt().coerceIn(0, 255)
            )
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Generates a soft radial portrait bokeh image keeping the center subject & nearby plane crisp.
     */
    fun applyPortraitBokeh(
        source: Bitmap,
        blurAmount: Float,
        focusX: Float = 0.5f,
        focusY: Float = 0.45f,
        subjectWidth: Float = 1.0f
    ): Bitmap {
        if (blurAmount <= 0.05f) return source
        val clampedBlur = blurAmount.coerceIn(0f, 1f)
        val scale = (0.10f + (1f - clampedBlur) * 0.20f).coerceIn(0.06f, 0.30f)
        val tiny = Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(8),
            (source.height * scale).toInt().coerceAtLeast(8),
            true
        )
        val blurred = Bitmap.createScaledBitmap(tiny, source.width, source.height, true)
        tiny.recycle()

        // Smoothstep focal-plane blend keeps subject + nearby same-depth items crisp while blurring background
        val w = source.width
        val h = source.height
        val sharpPx = IntArray(w * h)
        val blurPx = IntArray(w * h)
        source.getPixels(sharpPx, 0, w, 0, 0, w, h)
        blurred.getPixels(blurPx, 0, w, 0, 0, w, h)
        val widthMul = subjectWidth.coerceIn(0.65f, 1.55f)
        val cx = w * focusX.coerceIn(0.1f, 0.9f)
        val cy = h * focusY.coerceIn(0.1f, 0.9f)
        val rx = w * (0.32f - clampedBlur * 0.04f) * widthMul
        val ry = h * (0.44f - clampedBlur * 0.04f) * (0.9f + widthMul * 0.1f)
        for (y in 0 until h) {
            val dy = (y - cy) / ry
            val row = y * w
            for (x in 0 until w) {
                val dx = (x - cx) / rx
                val d = sqrt(dx * dx + dy * dy)
                val t = when {
                    d <= 0.62f -> 1f
                    d >= 1.38f -> 0f
                    else -> {
                        val u = 1f - ((d - 0.62f) / 0.76f)
                        u * u * (3f - 2f * u) // cubic smoothstep
                    }
                }
                val sp = sharpPx[row + x]
                val bp = blurPx[row + x]
                val r = (Color.red(sp) * t + Color.red(bp) * (1f - t)).toInt()
                val g = (Color.green(sp) * t + Color.green(bp) * (1f - t)).toInt()
                val b = (Color.blue(sp) * t + Color.blue(bp) * (1f - t)).toInt()
                sharpPx[row + x] = Color.rgb(r, g, b)
            }
        }
        blurred.recycle()
        return Bitmap.createBitmap(sharpPx, w, h, Bitmap.Config.ARGB_8888)
    }

    fun generateWaveformSeed(label: String, bars: Int = 56): List<Float> {
        var seed = abs(label.hashCode().toLong()) + 1337L
        return List(bars) { idx ->
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val raw = ((seed ushr 33) % 1000L) / 1000f
            val env = kotlin.math.sin((idx.toDouble() / bars) * Math.PI).toFloat().coerceAtLeast(0.2f)
            (0.18f + raw * 0.78f) * (0.55f + env * 0.45f)
        }
    }

    /**
     * Low-light night enhancer: adaptive shadow gamma lift (protects highlights),
     * selective luminance denoise in dark areas, and subtle contrast/warmth polish.
     */
    fun enhanceNightPhoto(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)

        // Precompute shadow-lift LUT (gamma ~0.62 blended softly in shadows)
        val lut = IntArray(256) { v ->
            val n = v / 255f
            val lifted = n.toDouble().pow(0.62).toFloat()
            val highlightGuard = (1f - n * n)
            val blended = n + (lifted - n) * (0.45f + 0.55f * highlightGuard)
            (blended * 255f).toInt().coerceIn(0, 255)
        }

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val idx = row + x
                val px = pixels[idx]
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val luma = (0.299f * r + 0.587f * g + 0.114f * b)

                var nr = r.toFloat()
                var ng = g.toFloat()
                var nb = b.toFloat()

                // Selective 3x3 smoothing in dark noisy regions (luma < 85)
                if (luma < 85f && x in 1 until (w - 1) && y in 1 until (h - 1)) {
                    var sr = r
                    var sg = g
                    var sb = b
                    var count = 1
                    for (dy in -1..1) {
                        val nrow = (y + dy) * w
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue
                            val np = pixels[nrow + x + dx]
                            val nR = Color.red(np)
                            val nG = Color.green(np)
                            val nB = Color.blue(np)
                            if (abs(nR - r) + abs(nG - g) + abs(nB - b) < 90) {
                                sr += nR; sg += nG; sb += nB; count++
                            }
                        }
                    }
                    val denoiseMix = ((85f - luma) / 85f).coerceIn(0f, 0.72f)
                    nr = r * (1f - denoiseMix) + (sr.toFloat() / count) * denoiseMix
                    ng = g * (1f - denoiseMix) + (sg.toFloat() / count) * denoiseMix
                    nb = b * (1f - denoiseMix) + (sb.toFloat() / count) * denoiseMix
                }

                val lr = lut[nr.toInt().coerceIn(0, 255)]
                val lg = lut[ng.toInt().coerceIn(0, 255)]
                val lb = lut[nb.toInt().coerceIn(0, 255)]
                out[idx] = Color.rgb(
                    (lr + 4).coerceIn(0, 255),
                    (lg + 2).coerceIn(0, 255),
                    lb
                )
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Real offline Magic Object Eraser using iterative boundary-diffusion inpainting.
     * Takes normalized brush points (0..1, 0..1) and brush radius relative to min dimension.
     */
    fun inpaintRegion(
        source: Bitmap,
        maskPoints: List<Pair<Float, Float>>,
        brushRadiusNorm: Float = 0.055f
    ): Bitmap {
        if (maskPoints.isEmpty()) return source
        val maxEdge = 1280
        val workScale = minOf(1f, maxEdge.toFloat() / maxOf(source.width, source.height).coerceAtLeast(1))
        val w = (source.width * workScale).toInt().coerceAtLeast(32)
        val h = (source.height * workScale).toInt().coerceAtLeast(32)
        val workBmp = if (workScale < 0.999f) {
            Bitmap.createScaledBitmap(source, w, h, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }

        val pixels = IntArray(w * h)
        workBmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val mask = BooleanArray(w * h)
        val radiusPx = (minOf(w, h) * brushRadiusNorm.coerceIn(0.015f, 0.14f)).toInt().coerceAtLeast(4)
        val rSq = radiusPx * radiusPx

        for ((nx, ny) in maskPoints) {
            val cx = (nx.coerceIn(0f, 1f) * (w - 1)).toInt()
            val cy = (ny.coerceIn(0f, 1f) * (h - 1)).toInt()
            val y0 = (cy - radiusPx).coerceAtLeast(0)
            val y1 = (cy + radiusPx).coerceAtMost(h - 1)
            val x0 = (cx - radiusPx).coerceAtLeast(0)
            val x1 = (cx + radiusPx).coerceAtMost(w - 1)
            for (y in y0..y1) {
                val dy = y - cy
                val row = y * w
                for (x in x0..x1) {
                    val dx = x - cx
                    if (dx * dx + dy * dy <= rSq) {
                        mask[row + x] = true
                    }
                }
            }
        }

        // Work with float RGB arrays for smooth gradient propagation
        val rf = FloatArray(w * h) { Color.red(pixels[it]).toFloat() }
        val gf = FloatArray(w * h) { Color.green(pixels[it]).toFloat() }
        val bf = FloatArray(w * h) { Color.blue(pixels[it]).toFloat() }
        val remaining = mask.copyOf()

        // Step 1: Onion-peel inward diffusion filling masked pixels from known boundaries
        val maxPasses = (radiusPx * 2 + 12).coerceAtMost(120)
        val frontier = ArrayList<Int>(4096)
        repeat(maxPasses) {
            frontier.clear()
            for (y in 1 until (h - 1)) {
                val row = y * w
                for (x in 1 until (w - 1)) {
                    val idx = row + x
                    if (!remaining[idx]) continue
                    var sumR = 0f; var sumG = 0f; var sumB = 0f; var wt = 0f
                    for (dy in -1..1) {
                        val nrow = (y + dy) * w
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue
                            val nIdx = nrow + x + dx
                            if (!remaining[nIdx]) {
                                val weight = if (dx == 0 || dy == 0) 1.4f else 1.0f
                                sumR += rf[nIdx] * weight
                                sumG += gf[nIdx] * weight
                                sumB += bf[nIdx] * weight
                                wt += weight
                            }
                        }
                    }
                    if (wt > 0f) {
                        rf[idx] = sumR / wt
                        gf[idx] = sumG / wt
                        bf[idx] = sumB / wt
                        frontier.add(idx)
                    }
                }
            }
            if (frontier.isEmpty()) return@repeat
            for (idx in frontier) remaining[idx] = false
        }

        // Handle border masked pixels if any
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val idx = row + x
                if (remaining[idx]) {
                    val cx = x.coerceIn(1, w - 2)
                    val cy = y.coerceIn(1, h - 2)
                    val ref = cy * w + cx
                    rf[idx] = rf[ref]; gf[idx] = gf[ref]; bf[idx] = bf[ref]
                }
            }
        }

        // Step 2: Light 6-pass harmonic smoothing inside the filled region to erase seam lines
        val tr = rf.copyOf()
        val tg = gf.copyOf()
        val tb = bf.copyOf()
        repeat(6) {
            for (y in 1 until (h - 1)) {
                val row = y * w
                for (x in 1 until (w - 1)) {
                    val idx = row + x
                    if (!mask[idx]) continue
                    tr[idx] = (rf[idx - 1] + rf[idx + 1] + rf[idx - w] + rf[idx + w]) * 0.25f
                    tg[idx] = (gf[idx - 1] + gf[idx + 1] + gf[idx - w] + gf[idx + w]) * 0.25f
                    tb[idx] = (bf[idx - 1] + bf[idx + 1] + bf[idx - w] + bf[idx + w]) * 0.25f
                }
            }
            System.arraycopy(tr, 0, rf, 0, rf.size)
            System.arraycopy(tg, 0, gf, 0, gf.size)
            System.arraycopy(tb, 0, bf, 0, bf.size)
        }

        for (i in pixels.indices) {
            if (mask[i]) {
                pixels[i] = Color.rgb(
                    rf[i].toInt().coerceIn(0, 255),
                    gf[i].toInt().coerceIn(0, 255),
                    bf[i].toInt().coerceIn(0, 255)
                )
            }
        }
        val result = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        if (workBmp !== source) workBmp.recycle()
        return result
    }
}
