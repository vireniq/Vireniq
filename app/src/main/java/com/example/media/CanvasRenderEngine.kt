package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.text.TextPaint
import com.example.data.CanvasStyle
import com.example.data.CollageLayout
import com.example.data.DoodleStroke
import com.example.data.KeyframePoint
import com.example.data.MaskShape
import com.example.data.PipBlendMode
import com.example.data.PipMaskShape
import com.example.data.PipOverlayItem
import com.example.data.StickerOverlay
import com.example.data.StudioProject
import com.example.data.TextFontStyle
import com.example.data.TextOverlay
import com.example.data.VideoFxPreset
import com.example.data.canvasGradientPalettes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renders full framed photos (blur/solid/gradient background, padding, corner radius,
 * crop/rotate/flip, mask, smart foreground cutout, text overlays, emoji stickers,
 * optional removable watermark), video overlay bitmaps, dual-camera composites,
 * and multi-photo collages.
 */
object CanvasRenderEngine {

    fun transformBitmap(
        source: Bitmap,
        rotationDeg: Float = 0f,
        flipH: Boolean = false,
        flipV: Boolean = false
    ): Bitmap {
        if (rotationDeg == 0f && !flipH && !flipV) return source
        val m = Matrix().apply {
            if (rotationDeg != 0f) postRotate(rotationDeg)
            if (flipH || flipV) {
                postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
            }
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
    }

    /**
     * Border-sampled smart foreground cutout that isolates a central subject against
     * uniform or contrasting backdrops (works offline without a cloud roundtrip).
     */
    fun removeBackgroundSmart(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // Average border pixels to estimate backdrop color
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
        val stepX = max(1, w / 24)
        val stepY = max(1, h / 24)
        for (x in 0 until w step stepX) {
            for (y in listOf(0, h - 1)) {
                val p = pixels[y * w + x]
                rSum += Color.red(p); gSum += Color.green(p); bSum += Color.blue(p); count++
            }
        }
        for (y in 0 until h step stepY) {
            for (x in listOf(0, w - 1)) {
                val p = pixels[y * w + x]
                rSum += Color.red(p); gSum += Color.green(p); bSum += Color.blue(p); count++
            }
        }
        val br = (rSum / count.coerceAtLeast(1L)).toFloat() / 255f
        val bg = (gSum / count.coerceAtLeast(1L)).toFloat() / 255f
        val bb = (bSum / count.coerceAtLeast(1L)).toFloat() / 255f

        val cx = w * 0.5f
        val cy = h * 0.48f
        for (y in 0 until h) {
            val dy = (y - cy) / (h * 0.48f)
            val row = y * w
            for (x in 0 until w) {
                val dx = (x - cx) / (w * 0.42f)
                val radial = sqrt(dx * dx + dy * dy)
                val px = pixels[row + x]
                val r = Color.red(px) / 255f
                val g = Color.green(px) / 255f
                val b = Color.blue(px) / 255f
                val colorDist = sqrt((r - br) * (r - br) + (g - bg) * (g - bg) + (b - bb) * (b - bb)) / 1.732f

                // Preserve subject in center ellipse and anywhere color diverges from border
                val score = colorDist * 1.65f + (1f - radial).coerceIn(0f, 1f) * 0.55f
                val alpha = when {
                    score < 0.28f -> 0f
                    score > 0.46f -> 1f
                    else -> (score - 0.28f) / 0.18f
                }
                val a = (Color.alpha(px) * alpha).toInt().coerceIn(0, 255)
                pixels[row + x] = Color.argb(a, Color.red(px), Color.green(px), Color.blue(px))
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun applyMask(source: Bitmap, mask: MaskShape): Bitmap {
        if (mask == MaskShape.NONE) return source
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, source.width.toFloat(), source.height.toFloat())
        val path = Path()
        when (mask) {
            MaskShape.CIRCLE -> {
                val r = min(source.width, source.height) * 0.47f
                path.addCircle(source.width / 2f, source.height / 2f, r, Path.Direction.CW)
            }
            MaskShape.RECT -> {
                val corner = min(source.width, source.height) * 0.12f
                path.addRoundRect(rect, corner, corner, Path.Direction.CW)
            }
            MaskShape.LINEAR -> {
                path.addRect(0f, 0f, source.width.toFloat(), source.height * 0.62f, Path.Direction.CW)
            }
            MaskShape.NONE -> Unit
        }
        canvas.drawPath(path, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    fun renderFramedPhoto(
        source: Bitmap,
        project: StudioProject,
        includeWatermark: Boolean,
        context: Context? = null
    ): Bitmap {
        // Target output dimension honoring project aspect ratio (max side 1600px for crisp fast save)
        val maxSide = 1600
        val ratio = project.aspectRatio.ratio.coerceIn(0.42f, 2.4f)
        val (outW, outH) = if (ratio >= 1f) {
            maxSide to (maxSide / ratio).toInt().coerceAtLeast(320)
        } else {
            (maxSide * ratio).toInt().coerceAtLeast(320) to maxSide
        }

        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // 1. Background (Custom Replace Photo, Blur of actual source, Gradient, or Solid)
        val replaceBmp = if (context != null && !project.bgReplaceUriString.isNullOrBlank()) {
            try {
                context.contentResolver.openInputStream(Uri.parse(project.bgReplaceUriString))?.use {
                    BitmapFactory.decodeStream(it)
                }
            } catch (_: Exception) { null }
        } else null
        if (replaceBmp != null) {
            drawCenterCrop(canvas, replaceBmp, RectF(0f, 0f, outW.toFloat(), outH.toFloat()))
            replaceBmp.recycle()
        } else {
            when (project.canvasStyle) {
                CanvasStyle.BLUR -> {
                    val amt = project.canvasBlurAmount.coerceIn(0f, 1f)
                    if (amt < 0.04f) {
                        drawCenterCrop(canvas, source, RectF(0f, 0f, outW.toFloat(), outH.toFloat()))
                    } else {
                        val targetDim = (140 - amt * 116f).toInt().coerceIn(22, 140)
                        val tiny = Bitmap.createScaledBitmap(source, targetDim, targetDim, true)
                        val blurredBg = Bitmap.createScaledBitmap(tiny, outW, outH, true)
                        tiny.recycle()
                        canvas.drawBitmap(blurredBg, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                        blurredBg.recycle()
                        canvas.drawColor(Color.argb((20 + amt * 45).toInt(), 0, 0, 0))
                    }
                }
                CanvasStyle.GRADIENT -> {
                    val hexes = canvasGradientPalettes.getOrElse(project.canvasGradientIndex) { canvasGradientPalettes.first() }.second
                    val gp = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, outW.toFloat(), outH.toFloat(),
                            hexes.map { Color.parseColor(it) }.toIntArray(),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), gp)
                }
                CanvasStyle.NONE -> {
                    canvas.drawColor(Color.BLACK)
                }
                CanvasStyle.SOLID -> {
                    val bg = try { Color.parseColor(project.canvasColorHex) } catch (_: Exception) { Color.BLACK }
                    canvas.drawColor(bg)
                }
            }
        }

        // 2. Apply freehand crop, transform, grade + retouch/HSL boost, cutout, chroma key, and mask
        val cl = (project.cropLeft.coerceIn(0f, 0.4f) * source.width).toInt()
        val ct = (project.cropTop.coerceIn(0f, 0.4f) * source.height).toInt()
        val cr = (project.cropRight.coerceIn(0.6f, 1f) * source.width).toInt()
        val cb = (project.cropBottom.coerceIn(0.6f, 1f) * source.height).toInt()
        val cropped = if (cl > 2 || ct > 2 || cr < source.width - 2 || cb < source.height - 2) {
            Bitmap.createBitmap(source, cl, ct, (cr - cl).coerceAtLeast(32), (cb - ct).coerceAtLeast(32))
        } else source

        var fg = cropped
        val mergedAdj = project.adjustments.copy(
            brightness = (project.adjustments.brightness + project.retouch.brighten * 0.25f).coerceIn(-1f, 1f),
            warmth = (project.adjustments.warmth + project.retouch.warmSkin * 0.22f + (project.hsl.reds + project.hsl.yellows) * 0.12f - project.hsl.blues * 0.12f).coerceIn(-1f, 1f),
            sharpness = (project.adjustments.sharpness + project.retouch.clarity * 0.35f - project.retouch.smooth * 0.25f).coerceIn(0f, 1f),
            saturation = (project.adjustments.saturation + (project.hsl.reds + project.hsl.greens + project.hsl.blues + project.hsl.magentas) * 0.12f).coerceIn(0f, 2.5f)
        )
        fg = ColorGradingEngine.applyToBitmap(fg, project.filterId, project.filterStrength, mergedAdj)
        if (project.bgRemoved || project.bgReplaceUriString != null) {
            fg = removeBackgroundSmart(fg)
        }
        if (project.chromaKey.chromaEnabled) {
            fg = ColorGradingEngine.applyChromaKey(fg, project.chromaKey)
        }
        if (project.maskShape != MaskShape.NONE) {
            fg = applyMask(fg, project.maskShape)
        }

        // 3. Draw fitted inside padding & corner radius with exact WYSIWYG Fit/Fill/Stretch, zoom, rotate, flip & pan
        val padPx = (project.canvasPaddingDp / 180f) * min(outW, outH)
        val innerRect = RectF(padPx, padPx, outW - padPx, outH - padPx)
        val cornerPx = (project.canvasCornerDp / 180f) * min(outW, outH)

        canvas.save()
        if (cornerPx > 1f) {
            val clipPath = Path().apply { addRoundRect(innerRect, cornerPx, cornerPx, Path.Direction.CW) }
            canvas.clipPath(clipPath)
        }
        val bw = fg.width.toFloat().coerceAtLeast(1f)
        val bh = fg.height.toFloat().coerceAtLeast(1f)
        val rw = innerRect.width().coerceAtLeast(1f)
        val rh = innerRect.height().coerceAtLeast(1f)
        val (baseSx, baseSy) = when (project.videoFitMode) {
            com.example.data.VideoFitMode.FIT -> {
                val s = min(rw / bw, rh / bh)
                s to s
            }
            com.example.data.VideoFitMode.FILL -> {
                val s = max(rw / bw, rh / bh)
                s to s
            }
            com.example.data.VideoFitMode.STRETCH -> (rw / bw) to (rh / bh)
        }
        val zoom = project.videoZoom.coerceIn(0.35f, 4.0f)
        val drawMatrix = Matrix().apply {
            postTranslate(-bw / 2f, -bh / 2f)
            postScale(
                baseSx * zoom * (if (project.flipH) -1f else 1f),
                baseSy * zoom * (if (project.flipV) -1f else 1f)
            )
            if (abs(project.rotationDeg) > 0.05f) {
                postRotate(project.rotationDeg)
            }
            postTranslate(
                innerRect.centerX() + project.videoPanX * rw * 0.45f,
                innerRect.centerY() + project.videoPanY * rh * 0.45f
            )
        }
        canvas.drawBitmap(fg, drawMatrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        drawSoftFadeMasks(canvas, innerRect, project.topFadeMask, project.bottomFadeMask, project.fadeMaskColorHex)
        canvas.restore()

        // 4. Burn Doodles / REAL pixel-sampled Mosaic Privacy Blur strokes
        drawDoodleStrokes(canvas, outW, outH, project.doodles, underlyingBitmap = result)

        // 5. Burn Text Overlays, Emoji/Social Stickers, and optional removable / custom Watermark
        val wmLabel = project.exportConfig.customWatermarkText.trim().ifBlank { "VRENIQ" }
        drawOverlays(
            canvas,
            outW,
            outH,
            project.textOverlays,
            project.stickers,
            includeWatermark = includeWatermark,
            watermarkLabel = wmLabel
        )
        return result
    }

    private fun drawDoodleStrokes(
        canvas: Canvas,
        w: Int,
        h: Int,
        strokes: List<DoodleStroke>,
        underlyingBitmap: Bitmap? = null
    ) {
        strokes.forEach { st ->
            if (st.points.size < 2) return@forEach
            if (st.isMosaic) {
                val block = (st.widthDp / 360f * min(w, h) * 2.2f).coerceIn(18f, 96f)
                val half = block / 2f
                val sub = (block / 2f).coerceAtLeast(8f)
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                st.points.forEach { (nx, ny) ->
                    val cx = nx * w
                    val cy = ny * h
                    if (underlyingBitmap != null) {
                        val sx = cx.toInt().coerceIn(0, underlyingBitmap.width - 1)
                        val sy = cy.toInt().coerceIn(0, underlyingBitmap.height - 1)
                        val cellOffsets = listOf(-sub / 2f to -sub / 2f, sub / 2f to -sub / 2f, -sub / 2f to sub / 2f, sub / 2f to sub / 2f)
                        cellOffsets.forEach { (ox, oy) ->
                            val px = (sx + ox.toInt()).coerceIn(0, underlyingBitmap.width - 1)
                            val py = (sy + oy.toInt()).coerceIn(0, underlyingBitmap.height - 1)
                            val c = underlyingBitmap.getPixel(px, py)
                            p.color = Color.argb(245, Color.red(c), Color.green(c), Color.blue(c))
                            canvas.drawRect(
                                cx + ox - sub / 2f,
                                cy + oy - sub / 2f,
                                cx + ox + sub / 2f,
                                cy + oy + sub / 2f,
                                p
                            )
                        }
                    } else {
                        p.color = Color.argb(210, 96, 104, 120)
                        canvas.drawRect(cx - half, cy - half, cx + half, cy + half, p)
                        p.color = Color.argb(165, 48, 54, 68)
                        canvas.drawRect(cx, cy, cx + half, cy + half, p)
                    }
                }
            } else {
                val col = try { Color.parseColor(st.colorHex) } catch (_: Exception) { Color.RED }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = col
                    style = Paint.Style.STROKE
                    strokeWidth = (st.widthDp / 360f * min(w, h)).coerceIn(4f, 48f)
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val path = Path().apply {
                    moveTo(st.points.first().first * w, st.points.first().second * h)
                    for (i in 1 until st.points.size) {
                        lineTo(st.points[i].first * w, st.points[i].second * h)
                    }
                }
                canvas.drawPath(path, paint)
            }
        }
    }

    /**
     * Generates a transparent overlay bitmap for Media3 video export containing:
     * - Atmospheric Video FX overlay (VHS/Grain/Light Leak/Glitch/Snow/Confetti)
     * - Picture-in-Picture (PiP) Photo/Video layers clipped to exact PipMaskShape + border + rotation
     * - Doodles / Mosaic blur strokes
     * - Styled Text Overlays & Emoji/Social CTA stickers
     * - Optional removable Vreniq or custom creator watermark
     */
    fun buildOverlayBitmap(
        width: Int,
        height: Int,
        textOverlays: List<TextOverlay>,
        stickers: List<StickerOverlay>,
        includeWatermark: Boolean,
        doodles: List<DoodleStroke> = emptyList(),
        context: Context? = null,
        pips: List<PipOverlayItem> = emptyList(),
        videoFx: VideoFxPreset = VideoFxPreset.NONE,
        videoFxIntensity: Float = 0.7f,
        customWatermarkText: String = "",
        topFadeMask: Float = 0f,
        bottomFadeMask: Float = 0f,
        fadeMaskColorHex: String = "#000000",
        canvasCutoutRect: RectF? = null,
        canvasStyle: CanvasStyle = CanvasStyle.SOLID,
        canvasColorHex: String = "#0C0C10",
        canvasGradientIndex: Int = 0,
        canvasBlurAmount: Float = 0.65f,
        canvasBlurSource: Bitmap? = null,
        bgReplaceUriString: String? = null,
        canvasCornerDp: Float = 0f,
        maskShape: MaskShape = MaskShape.NONE,
        vignette: Float = 0f
    ): Bitmap? {
        val hasCanvasBorder = canvasCutoutRect != null && (
            canvasCutoutRect.left > 2f || canvasCutoutRect.top > 2f ||
                canvasCutoutRect.right < width - 2f || canvasCutoutRect.bottom < height - 2f ||
                canvasCornerDp > 0.5f || maskShape != MaskShape.NONE
            )
        if (
            !hasCanvasBorder &&
            textOverlays.isEmpty() &&
            stickers.isEmpty() &&
            doodles.isEmpty() &&
            pips.isEmpty() &&
            videoFx == VideoFxPreset.NONE &&
            topFadeMask <= 0.01f &&
            bottomFadeMask <= 0.01f &&
            vignette <= 0.02f &&
            !includeWatermark
        ) return null
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(64), height.coerceAtLeast(64), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (hasCanvasBorder && canvasCutoutRect != null) {
            val outW = bmp.width
            val outH = bmp.height
            val bgPhoto = if (context != null && !bgReplaceUriString.isNullOrBlank()) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(bgReplaceUriString))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                } catch (_: Exception) { null }
            } else null
            if (bgPhoto != null) {
                drawCenterCrop(canvas, bgPhoto, RectF(0f, 0f, outW.toFloat(), outH.toFloat()))
                bgPhoto.recycle()
            } else when (canvasStyle) {
                CanvasStyle.BLUR -> {
                    val src = canvasBlurSource
                    if (src != null) {
                        val amt = canvasBlurAmount.coerceIn(0f, 1f)
                        if (amt < 0.04f) {
                            drawCenterCrop(canvas, src, RectF(0f, 0f, outW.toFloat(), outH.toFloat()))
                        } else {
                            val targetDim = (140 - amt * 116f).toInt().coerceIn(22, 140)
                            val tiny = Bitmap.createScaledBitmap(src, targetDim, targetDim, true)
                            val blurredBg = Bitmap.createScaledBitmap(tiny, outW, outH, true)
                            tiny.recycle()
                            canvas.drawBitmap(blurredBg, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                            blurredBg.recycle()
                            canvas.drawColor(Color.argb((20 + amt * 45).toInt(), 0, 0, 0))
                        }
                    } else {
                        val bg = try { Color.parseColor(canvasColorHex) } catch (_: Exception) { Color.BLACK }
                        canvas.drawColor(bg)
                    }
                }
                CanvasStyle.GRADIENT -> {
                    val hexes = canvasGradientPalettes.getOrElse(canvasGradientIndex) { canvasGradientPalettes.first() }.second
                    val gp = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, outW.toFloat(), outH.toFloat(),
                            hexes.map { Color.parseColor(it) }.toIntArray(),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), gp)
                }
                CanvasStyle.NONE -> {
                    canvas.drawColor(Color.TRANSPARENT)
                }
                CanvasStyle.SOLID -> {
                    val bg = try { Color.parseColor(canvasColorHex) } catch (_: Exception) { Color.BLACK }
                    canvas.drawColor(bg)
                }
            }
            val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
            val cutoutPath = Path()
            when (maskShape) {
                MaskShape.CIRCLE -> {
                    val rad = min(canvasCutoutRect.width(), canvasCutoutRect.height()) * 0.48f
                    cutoutPath.addCircle(canvasCutoutRect.centerX(), canvasCutoutRect.centerY(), rad, Path.Direction.CW)
                }
                MaskShape.RECT -> {
                    val cr = min(canvasCutoutRect.width(), canvasCutoutRect.height()) * 0.12f
                    cutoutPath.addRoundRect(canvasCutoutRect, cr, cr, Path.Direction.CW)
                }
                MaskShape.LINEAR -> {
                    val cr = min(canvasCutoutRect.width(), canvasCutoutRect.height()) * 0.18f
                    cutoutPath.addRoundRect(canvasCutoutRect, floatArrayOf(8f, 8f, cr, cr, 8f, 8f, cr, cr), Path.Direction.CW)
                }
                MaskShape.NONE -> {
                    val cornerPx = (canvasCornerDp.coerceAtLeast(0f) / 180f) * min(outW, outH)
                    if (cornerPx > 1f) {
                        cutoutPath.addRoundRect(canvasCutoutRect, cornerPx, cornerPx, Path.Direction.CW)
                    } else {
                        cutoutPath.addRect(canvasCutoutRect, Path.Direction.CW)
                    }
                }
            }
            canvas.drawPath(cutoutPath, clearPaint)
        }
        if (vignette > 0.02f) {
            val radius = max(bmp.width, bmp.height) * 0.72f
            val alpha = (vignette.coerceIn(0f, 1f) * 190).toInt()
            val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.RadialGradient(
                    bmp.width / 2f,
                    bmp.height / 2f,
                    radius,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 0, 0, 0)),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(), vPaint)
        }
        if (videoFx != VideoFxPreset.NONE) {
            drawVideoFxStatic(canvas, bmp.width, bmp.height, videoFx, videoFxIntensity)
        }
        drawSoftFadeMasks(canvas, RectF(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat()), topFadeMask, bottomFadeMask, fadeMaskColorHex)
        if (context != null && pips.isNotEmpty()) {
            drawPipOverlays(canvas, bmp.width, bmp.height, context, pips)
        }
        drawDoodleStrokes(canvas, bmp.width, bmp.height, doodles)
        val wmLabel = customWatermarkText.trim().ifBlank { "VRENIQ" }
        drawOverlays(canvas, bmp.width, bmp.height, textOverlays, stickers, includeWatermark, wmLabel)
        return bmp
    }

    private fun drawSoftFadeMasks(
        canvas: Canvas,
        bounds: RectF,
        topFade: Float,
        bottomFade: Float,
        colorHex: String
    ) {
        if (topFade <= 0.01f && bottomFade <= 0.01f) return
        val baseColor = try { Color.parseColor(colorHex) } catch (_: Exception) { Color.BLACK }
        val r = Color.red(baseColor)
        val g = Color.green(baseColor)
        val b = Color.blue(baseColor)
        val h = bounds.height().coerceAtLeast(1f)
        if (topFade > 0.01f) {
            val stopH = h * (topFade * 0.55f).coerceIn(0.05f, 0.55f)
            val alpha = ((0.35f + topFade * 0.65f).coerceIn(0f, 1f) * 255f).toInt()
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    bounds.left, bounds.top,
                    bounds.left, bounds.top + stopH,
                    Color.argb(alpha, r, g, b),
                    Color.argb(0, r, g, b),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(bounds.left, bounds.top, bounds.right, bounds.top + stopH, p)
        }
        if (bottomFade > 0.01f) {
            val stopH = h * (bottomFade * 0.55f).coerceIn(0.05f, 0.55f)
            val alpha = ((0.35f + bottomFade * 0.65f).coerceIn(0f, 1f) * 255f).toInt()
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    bounds.left, bounds.bottom - stopH,
                    bounds.left, bounds.bottom,
                    Color.argb(0, r, g, b),
                    Color.argb(alpha, r, g, b),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(bounds.left, bounds.bottom - stopH, bounds.right, bounds.bottom, p)
        }
    }

    private fun drawVideoFxStatic(canvas: Canvas, w: Int, h: Int, fx: VideoFxPreset, intensity: Float) {
        val a = intensity.coerceIn(0.15f, 1f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (fx) {
            VideoFxPreset.GLITCH -> {
                p.color = Color.argb((36 * a).toInt(), 0, 245, 255)
                canvas.drawRect(0f, h * 0.18f, w.toFloat(), h * 0.25f, p)
                p.color = Color.argb((42 * a).toInt(), 255, 0, 110)
                canvas.drawRect(0f, h * 0.62f, w.toFloat(), h * 0.68f, p)
            }
            VideoFxPreset.VHS -> {
                p.color = Color.argb((46 * a).toInt(), 0, 0, 0)
                var y = 0f
                while (y < h) {
                    canvas.drawRect(0f, y, w.toFloat(), y + 2.5f, p)
                    y += 12f
                }
                p.color = Color.argb((32 * a).toInt(), 255, 255, 255)
                canvas.drawRect(0f, h * 0.42f, w.toFloat(), h * 0.432f, p)
            }
            VideoFxPreset.FILM_GRAIN -> {
                p.color = Color.argb((42 * a).toInt(), 255, 255, 255)
                for (i in 0 until 120) {
                    val x = ((i * 73) % 100) / 100f * w
                    val y = ((i * 41) % 100) / 100f * h
                    canvas.drawCircle(x, y, 2.2f, p)
                }
            }
            VideoFxPreset.LIGHT_LEAK -> {
                p.shader = android.graphics.RadialGradient(
                    w * 0.2f,
                    h * 0.22f,
                    w * 0.8f,
                    Color.argb((105 * a).toInt(), 255, 143, 0),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            VideoFxPreset.SNOW -> {
                p.color = Color.argb((185 * a).toInt(), 255, 255, 255)
                for (i in 0 until 45) {
                    val x = ((i * 37) % 100) / 100f * w
                    val y = ((i * 23) % 100) / 100f * h
                    canvas.drawCircle(x, y, (3f + (i % 5)) * (min(w, h) / 720f).coerceAtLeast(1f), p)
                }
            }
            VideoFxPreset.CONFETTI -> {
                val cols = intArrayOf(
                    Color.parseColor("#FF5A3D"),
                    Color.parseColor("#FFD600"),
                    Color.parseColor("#00F5FF"),
                    Color.parseColor("#E1306C"),
                    Color.parseColor("#00E676")
                )
                for (i in 0 until 38) {
                    p.color = Color.argb((215 * a).toInt(), Color.red(cols[i % cols.size]), Color.green(cols[i % cols.size]), Color.blue(cols[i % cols.size]))
                    val x = ((i * 29 + 11) % 100) / 100f * w
                    val y = ((i * 19 + 7) % 100) / 100f * h
                    val sz = (min(w, h) * 0.015f).coerceAtLeast(8f)
                    canvas.drawRect(x, y, x + sz, y + sz * 0.55f, p)
                }
            }
            VideoFxPreset.RGB_SPLIT -> {
                p.color = Color.argb((45 * a).toInt(), 255, 0, 90)
                canvas.drawRect(0f, 0f, w * 0.08f, h.toFloat(), p)
                p.color = Color.argb((45 * a).toInt(), 0, 235, 255)
                canvas.drawRect(w * 0.92f, 0f, w.toFloat(), h.toFloat(), p)
            }
            VideoFxPreset.TV_NOISE -> {
                p.color = Color.argb((55 * a).toInt(), 240, 240, 240)
                for (i in 0 until 150) {
                    val x = ((i * 53) % 100) / 100f * w
                    val y = ((i * 31) % 100) / 100f * h
                    canvas.drawRect(x, y, x + 6f, y + 3f, p)
                }
            }
            VideoFxPreset.FADE_WHITE -> {
                p.color = Color.argb((120 * a).toInt(), 255, 255, 255)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            VideoFxPreset.FADE_BLACK -> {
                p.color = Color.argb((130 * a).toInt(), 0, 0, 0)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            VideoFxPreset.PRISM_BLUR -> {
                p.shader = android.graphics.LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.argb((55 * a).toInt(), 0, 245, 255),
                        Color.TRANSPARENT,
                        Color.argb((55 * a).toInt(), 255, 64, 129)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            else -> Unit
        }
    }

    private fun drawPipOverlays(canvas: Canvas, w: Int, h: Int, context: Context, pips: List<PipOverlayItem>) {
        val base = min(w, h).toFloat()
        pips.forEach { pip ->
            val uriStr = pip.uriString ?: return@forEach
            val uri = Uri.parse(uriStr)
            val src = if (pip.isVideo) {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(context, uri)
                    mmr.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Exception) { null } finally {
                    try { mmr.release() } catch (_: Exception) {}
                }
            } else {
                try {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                } catch (_: Exception) { null }
            } ?: return@forEach

            val boxSize = (base * 0.42f * (pip.scale.coerceIn(0.22f, 0.95f) / 0.42f)).coerceIn(base * 0.2f, base * 0.85f)
            val cx = pip.posX.coerceIn(0.08f, 0.92f) * w
            val cy = pip.posY.coerceIn(0.08f, 0.92f) * h
            val rect = RectF(cx - boxSize / 2f, cy - boxSize / 2f, cx + boxSize / 2f, cy + boxSize / 2f)
            val path = buildPipMaskPath(pip.maskShape, rect)

            val alphaMul = when (pip.blendMode) {
                PipBlendMode.SCREEN -> 0.82f
                PipBlendMode.MULTIPLY -> 0.88f
                PipBlendMode.OVERLAY -> 0.78f
                PipBlendMode.NORMAL -> 1f
            }
            val alphaInt = (pip.opacity * alphaMul * 255).toInt().coerceIn(25, 255)

            canvas.save()
            canvas.rotate(pip.rotationDeg, cx, cy)
            val layer = canvas.saveLayerAlpha(rect, alphaInt)
            canvas.clipPath(path)
            drawCenterCrop(canvas, src, rect)
            canvas.restoreToCount(layer)
            if (pip.borderWidthDp > 0.2f) {
                val bColor = try { Color.parseColor(pip.borderColorHex) } catch (_: Exception) { Color.WHITE }
                val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = bColor
                    strokeWidth = (pip.borderWidthDp / 360f * base).coerceIn(2f, 22f)
                }
                canvas.drawPath(path, bp)
            }
            canvas.restore()
            src.recycle()
        }
    }

    private fun buildPipMaskPath(mask: PipMaskShape, r: RectF): Path = Path().apply {
        val w = r.width(); val h = r.height()
        when (mask) {
            PipMaskShape.NONE -> addRect(r, Path.Direction.CW)
            PipMaskShape.CIRCLE -> addOval(r, Path.Direction.CW)
            PipMaskShape.ROUNDED -> addRoundRect(r, w * 0.16f, w * 0.16f, Path.Direction.CW)
            PipMaskShape.OVAL -> addOval(RectF(r.left + w * 0.06f, r.top, r.right - w * 0.06f, r.bottom), Path.Direction.CW)
            PipMaskShape.HEART -> {
                moveTo(r.left + w * 0.5f, r.top + h * 0.92f)
                cubicTo(r.left + w * 0.12f, r.top + h * 0.65f, r.left, r.top + h * 0.34f, r.left + w * 0.25f, r.top + h * 0.16f)
                cubicTo(r.left + w * 0.39f, r.top + h * 0.06f, r.left + w * 0.5f, r.top + h * 0.18f, r.left + w * 0.5f, r.top + h * 0.28f)
                cubicTo(r.left + w * 0.5f, r.top + h * 0.18f, r.left + w * 0.61f, r.top + h * 0.06f, r.left + w * 0.75f, r.top + h * 0.16f)
                cubicTo(r.right, r.top + h * 0.34f, r.left + w * 0.88f, r.top + h * 0.65f, r.left + w * 0.5f, r.top + h * 0.92f)
                close()
            }
            PipMaskShape.DIAMOND -> {
                moveTo(r.centerX(), r.top)
                lineTo(r.right, r.centerY())
                lineTo(r.centerX(), r.bottom)
                lineTo(r.left, r.centerY())
                close()
            }
            PipMaskShape.STAR -> {
                val outerR = min(w, h) / 2f
                val innerR = outerR * 0.48f
                for (i in 0 until 10) {
                    val angle = (-PI / 2.0) + i * (PI / 5.0)
                    val rad = if (i % 2 == 0) outerR else innerR
                    val x = r.centerX() + (cos(angle) * rad).toFloat()
                    val y = r.centerY() + (sin(angle) * rad).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            PipMaskShape.SPLIT_H -> addRect(r.left, r.top, r.right, r.top + h * 0.55f, Path.Direction.CW)
            PipMaskShape.SPLIT_V -> addRect(r.left, r.top, r.left + w * 0.55f, r.bottom, Path.Direction.CW)
        }
    }

    fun stampWatermark(source: Bitmap, label: String = "VRENIQ"): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        drawWatermark(canvas, out.width, out.height, label.trim().ifBlank { "VRENIQ" })
        return out
    }

    private fun drawWatermark(canvas: Canvas, w: Int, h: Int, label: String = "VRENIQ") {
        val clean = label.trim().ifBlank { "VRENIQ" }.take(28)
        val size = (min(w, h) * 0.036f).coerceIn(22f, 64f)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 255, 255)
            textSize = size
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.12f
            setShadowLayer(6f, 0f, 2f, Color.argb(160, 0, 0, 0))
        }
        val textW = paint.measureText(clean)
        val pad = size * 0.75f
        val x = w - textW - pad
        val y = h - pad
        val pill = RectF(x - pad * 0.45f, y - size * 1.05f, x + textW + pad * 0.45f, y + size * 0.35f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(105, 12, 12, 16)
        }
        canvas.drawRoundRect(pill, size * 0.4f, size * 0.4f, bgPaint)
        canvas.drawText(clean, x, y, paint)
    }

    private fun drawOverlays(
        canvas: Canvas,
        w: Int,
        h: Int,
        texts: List<TextOverlay>,
        stickers: List<StickerOverlay>,
        includeWatermark: Boolean,
        watermarkLabel: String = "VRENIQ"
    ) {
        val base = min(w, h).toFloat()
        // Stickers (Emoji + Social CTA Badges)
        stickers.forEach { st ->
            val cx = st.posX.coerceIn(0.05f, 0.95f) * w
            val cy = st.posY.coerceIn(0.05f, 0.95f) * h
            val alphaInt = (st.opacity.coerceIn(0f, 1f) * 255).toInt()
            canvas.save()
            canvas.rotate(st.rotationDeg, cx, cy)
            if (st.kind == com.example.data.StickerKind.SOCIAL_BADGE) {
                val bgColor = try { Color.parseColor(st.badgeBgHex) } catch (_: Exception) { Color.parseColor("#E50914") }
                val fgColor = try { Color.parseColor(st.badgeTextHex) } catch (_: Exception) { Color.WHITE }
                val textSize = (base * 0.045f * st.scale).coerceIn(22f, base * 0.14f)
                val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fgColor
                    this.textSize = textSize
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    letterSpacing = 0.08f
                    alpha = alphaInt
                }
                val prefix = when (st.badgePlatform) {
                    "YT" -> "▶ "
                    "IG" -> "◎ "
                    "FB" -> "f "
                    "WA" -> "● "
                    "TG" -> "➤ "
                    else -> "★ "
                }
                val fullText = prefix + st.emoji
                val tw = labelPaint.measureText(fullText)
                val padX = textSize * 0.72f
                val padY = textSize * 0.45f
                val rect = RectF(cx - tw / 2f - padX, cy - textSize * 0.65f - padY * 0.5f, cx + tw / 2f + padX, cy + textSize * 0.35f + padY * 0.5f)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    alpha = alphaInt
                    setShadowLayer(12f, 0f, 4f, Color.argb(140, 0, 0, 0))
                }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (textSize * 0.08f).coerceAtLeast(2f)
                    color = Color.argb((alphaInt * 0.65f).toInt(), 255, 255, 255)
                }
                canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, bgPaint)
                canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, borderPaint)
                canvas.drawText(fullText, cx - tw / 2f, cy + textSize * 0.25f, labelPaint)
            } else {
                val sp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = (base * 0.11f * st.scale).coerceIn(24f, base * 0.5f)
                    alpha = alphaInt
                }
                val tw = sp.measureText(st.emoji)
                canvas.drawText(st.emoji, cx - tw / 2f, cy + sp.textSize * 0.34f, sp)
            }
            canvas.restore()
        }

        // Styled Texts (honoring imported custom .ttf/.otf fonts when available)
        texts.forEach { ov ->
            val customTf = ov.customFontPath?.let { path ->
                runCatching {
                    val f = java.io.File(path)
                    if (f.exists()) Typeface.createFromFile(f) else null
                }.getOrNull()
            }
            val tf = customTf ?: when (ov.fontStyle) {
                TextFontStyle.BOLD -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                TextFontStyle.SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                TextFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                TextFontStyle.CURSIVE -> Typeface.create("cursive", Typeface.BOLD)
                TextFontStyle.CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
                TextFontStyle.SANS -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val textColor = try { Color.parseColor(ov.colorHex) } catch (_: Exception) { Color.WHITE }
            val bgParsed = try { Color.parseColor(ov.bgColorHex) } catch (_: Exception) { Color.BLACK }
            val alphaInt = (ov.opacity.coerceIn(0f, 1f) * 255).toInt()
            val textSize = (base * (ov.fontSizeSp / 360f) * ov.scale).coerceIn(20f, base * 0.18f)
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                this.textSize = textSize
                typeface = tf
                alpha = alphaInt
                if (ov.shadowEnabled) setShadowLayer(10f, 0f, 3f, Color.argb(190, 0, 0, 0))
            }
            val tw = paint.measureText(ov.text)
            val cx = ov.posX.coerceIn(0.08f, 0.92f) * w
            val cy = ov.posY.coerceIn(0.08f, 0.92f) * h
            canvas.save()
            canvas.rotate(ov.rotationDeg, cx, cy)
            if (ov.pillEnabled) {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((alphaInt * 0.85f).toInt(), Color.red(bgParsed), Color.green(bgParsed), Color.blue(bgParsed))
                }
                val padX = (textSize * 0.52f).coerceAtLeast(18f)
                val rect = RectF(cx - tw / 2f - padX, cy - textSize * 0.95f, cx + tw / 2f + padX, cy + textSize * 0.36f)
                canvas.drawRoundRect(rect, 18f, 18f, bg)
            }
            if (ov.outlineEnabled) {
                val stroke = TextPaint(paint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (textSize * 0.09f).coerceAtLeast(3f)
                    color = Color.argb((alphaInt * 0.85f).toInt(), 0, 0, 0)
                }
                canvas.drawText(ov.text, cx - tw / 2f, cy, stroke)
            }
            canvas.drawText(ov.text, cx - tw / 2f, cy, paint)
            canvas.restore()
        }

        if (includeWatermark) {
            drawWatermark(canvas, w, h, watermarkLabel)
        }
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dst: RectF) {
        val srcRatio = src.width.toFloat() / src.height.coerceAtLeast(1)
        val dstRatio = dst.width() / dst.height().coerceAtLeast(1f)
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt()
            val x0 = (src.width - cropW) / 2
            android.graphics.Rect(x0, 0, x0 + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt()
            val y0 = (src.height - cropH) / 2
            android.graphics.Rect(0, y0, src.width, y0 + cropH)
        }
        canvas.drawBitmap(src, srcRect, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    /**
     * Composites dual-camera preview snapshots into a single saved JPEG honoring the chosen layout.
     */
    fun compositeDualPhoto(
        primary: Bitmap,
        secondary: Bitmap,
        layout: com.example.data.DualCameraLayout,
        includeWatermark: Boolean
    ): Bitmap {
        val w = 1080
        val h = 1920
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#0C0C10"))
        val whiteBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
        when (layout) {
            com.example.data.DualCameraLayout.SPLIT_TOP_BOTTOM -> {
                drawCenterCrop(canvas, primary, RectF(0f, 0f, w.toFloat(), h / 2f - 3f))
                drawCenterCrop(canvas, secondary, RectF(0f, h / 2f + 3f, w.toFloat(), h.toFloat()))
                canvas.drawLine(0f, h / 2f, w.toFloat(), h / 2f, whiteBorder)
            }
            com.example.data.DualCameraLayout.SPLIT_LEFT_RIGHT -> {
                drawCenterCrop(canvas, primary, RectF(0f, 0f, w / 2f - 3f, h.toFloat()))
                drawCenterCrop(canvas, secondary, RectF(w / 2f + 3f, 0f, w.toFloat(), h.toFloat()))
                canvas.drawLine(w / 2f, 0f, w / 2f, h.toFloat(), whiteBorder)
            }
            com.example.data.DualCameraLayout.FULL_ROUND_PIP -> {
                drawCenterCrop(canvas, primary, RectF(0f, 0f, w.toFloat(), h.toFloat()))
                val cx = w - 210f; val cy = 280f; val r = 155f
                canvas.save()
                val p = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
                canvas.clipPath(p)
                drawCenterCrop(canvas, secondary, RectF(cx - r, cy - r, cx + r, cy + r))
                canvas.restore()
                canvas.drawCircle(cx, cy, r, whiteBorder)
            }
            com.example.data.DualCameraLayout.FULL_RECT_PIP -> {
                drawCenterCrop(canvas, primary, RectF(0f, 0f, w.toFloat(), h.toFloat()))
                val box = RectF(48f, 120f, 360f, 540f)
                canvas.save()
                val p = Path().apply { addRoundRect(box, 36f, 36f, Path.Direction.CW) }
                canvas.clipPath(p)
                drawCenterCrop(canvas, secondary, box)
                canvas.restore()
                canvas.drawRoundRect(box, 36f, 36f, whiteBorder)
            }
            com.example.data.DualCameraLayout.STACKED_FRAME -> {
                val top = RectF(36f, 48f, w - 36f, h / 2f - 18f)
                val bot = RectF(36f, h / 2f + 18f, w - 36f, h - 48f)
                canvas.save()
                canvas.clipPath(Path().apply { addRoundRect(top, 42f, 42f, Path.Direction.CW) })
                drawCenterCrop(canvas, primary, top)
                canvas.restore()
                canvas.save()
                canvas.clipPath(Path().apply { addRoundRect(bot, 42f, 42f, Path.Direction.CW) })
                drawCenterCrop(canvas, secondary, bot)
                canvas.restore()
            }
        }
        if (includeWatermark) drawWatermark(canvas, w, h)
        return out
    }

    /**
     * Renders an InShot-style multi-photo collage bitmap with adjustable gap, corners, and background color.
     */
    fun renderCollage(
        context: Context,
        uris: List<Uri>,
        layout: CollageLayout,
        gapPx: Float,
        cornerPx: Float,
        bgColorHex: String,
        ratio: Float,
        includeWatermark: Boolean,
        fallbackResIds: List<Int>
    ): Bitmap {
        val maxSide = 1440
        val (w, h) = if (ratio >= 1f) maxSide to (maxSide / ratio).toInt() else (maxSide * ratio).toInt() to maxSide
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val bg = try { Color.parseColor(bgColorHex) } catch (_: Exception) { Color.WHITE }
        canvas.drawColor(bg)

        val cells = buildCollageCells(layout, w.toFloat(), h.toFloat(), gapPx)
        cells.forEachIndexed { idx, rect ->
            val uriStr = uris.getOrNull(idx)?.toString()
            val fb = fallbackResIds.getOrElse(idx % fallbackResIds.size) { fallbackResIds.first() }
            val bmp = MediaExportEngine.loadBitmapFromUri(context, uriStr, fb) ?: return@forEachIndexed
            canvas.save()
            val path = Path().apply { addRoundRect(rect, cornerPx, cornerPx, Path.Direction.CW) }
            canvas.clipPath(path)
            drawCenterCrop(canvas, bmp, rect)
            canvas.restore()
        }
        if (includeWatermark) drawWatermark(canvas, w, h)
        return out
    }

    private fun buildCollageCells(layout: CollageLayout, w: Float, h: Float, g: Float): List<RectF> =
        when (layout) {
            CollageLayout.TWO_H -> listOf(
                RectF(g, g, w / 2f - g / 2f, h - g),
                RectF(w / 2f + g / 2f, g, w - g, h - g)
            )
            CollageLayout.TWO_V -> listOf(
                RectF(g, g, w - g, h / 2f - g / 2f),
                RectF(g, h / 2f + g / 2f, w - g, h - g)
            )
            CollageLayout.THREE_TOP -> listOf(
                RectF(g, g, w - g, h / 2f - g / 2f),
                RectF(g, h / 2f + g / 2f, w / 2f - g / 2f, h - g),
                RectF(w / 2f + g / 2f, h / 2f + g / 2f, w - g, h - g)
            )
            CollageLayout.FOUR_GRID -> listOf(
                RectF(g, g, w / 2f - g / 2f, h / 2f - g / 2f),
                RectF(w / 2f + g / 2f, g, w - g, h / 2f - g / 2f),
                RectF(g, h / 2f + g / 2f, w / 2f - g / 2f, h - g),
                RectF(w / 2f + g / 2f, h / 2f + g / 2f, w - g, h - g)
            )
            CollageLayout.SIX_GRID -> {
                val cw = (w - g * 3f) / 2f
                val ch = (h - g * 4f) / 3f
                (0 until 6).map { i ->
                    val col = i % 2; val row = i / 2
                    val x = g + col * (cw + g)
                    val y = g + row * (ch + g)
                    RectF(x, y, x + cw, y + ch)
                }
            }
            CollageLayout.NONE -> listOf(RectF(g, g, w - g, h - g))
        }

    /**
     * Interpolates keyframe transform (scale/opacity/rotation/pos) at any playhead timestamp.
     */
    fun interpolateKeyframe(keyframes: List<KeyframePoint>, timeMs: Long): KeyframePoint {
        if (keyframes.isEmpty()) return KeyframePoint(timeMs = timeMs)
        val sorted = keyframes.sortedBy { it.timeMs }
        if (timeMs <= sorted.first().timeMs) return sorted.first()
        if (timeMs >= sorted.last().timeMs) return sorted.last()
        val nextIdx = sorted.indexOfFirst { it.timeMs >= timeMs }.coerceAtLeast(1)
        val a = sorted[nextIdx - 1]
        val b = sorted[nextIdx]
        val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
        val t = ((timeMs - a.timeMs) / span).coerceIn(0f, 1f)
        fun lerp(x: Float, y: Float) = x + (y - x) * t
        return KeyframePoint(
            timeMs = timeMs,
            scale = lerp(a.scale, b.scale),
            posX = lerp(a.posX, b.posX),
            posY = lerp(a.posY, b.posY),
            rotationDeg = lerp(a.rotationDeg, b.rotationDeg),
            opacity = lerp(a.opacity, b.opacity)
        )
    }
}
