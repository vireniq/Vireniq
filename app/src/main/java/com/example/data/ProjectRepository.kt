package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class ProjectRepository(private val dao: ProjectDao) {

    fun observeProjects(): Flow<List<StudioProject>> =
        dao.observeAll().map { entities -> entities.mapNotNull { decodeEntity(it) } }

    suspend fun getProject(id: String): StudioProject? =
        dao.getById(id)?.let { decodeEntity(it) }

    suspend fun saveProject(project: StudioProject) {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        val previewUri = updated.photoUriString ?: updated.clips.firstOrNull()?.uriString
        dao.upsert(
            ProjectEntity(
                id = updated.id,
                title = updated.title,
                kind = updated.kind.name,
                aspectRatioId = updated.aspectRatio.id,
                filterId = updated.filterId,
                durationMs = updated.totalDurationMs,
                previewUri = previewUri,
                payloadJson = encodeProject(updated),
                syncState = updated.syncState.name,
                updatedAtMs = updated.updatedAtMs
            )
        )
    }

    suspend fun updateSyncState(id: String, syncState: SyncState) {
        dao.updateSyncState(id, syncState.name)
    }

    suspend fun deleteProject(id: String) {
        dao.deleteById(id)
    }

    private fun encodeProject(p: StudioProject): String = JSONObject().apply {
        put("id", p.id)
        put("title", p.title)
        put("kind", p.kind.name)
        put("aspectRatio", p.aspectRatio.id)
        put("canvasStyle", p.canvasStyle.name)
        put("canvasColorHex", p.canvasColorHex)
        put("canvasBlurAmount", p.canvasBlurAmount.toDouble())
        put("canvasGradientIndex", p.canvasGradientIndex)
        put("canvasPaddingDp", p.canvasPaddingDp.toDouble())
        put("canvasCornerDp", p.canvasCornerDp.toDouble())
        put("topFadeMask", p.topFadeMask.toDouble())
        put("bottomFadeMask", p.bottomFadeMask.toDouble())
        put("fadeMaskColorHex", p.fadeMaskColorHex)
        put("videoFitMode", p.videoFitMode.name)
        put("videoZoom", p.videoZoom.toDouble())
        put("videoPanX", p.videoPanX.toDouble())
        put("videoPanY", p.videoPanY.toDouble())
        put("rotationDeg", p.rotationDeg.toDouble())
        put("flipH", p.flipH)
        put("flipV", p.flipV)
        put("maskShape", p.maskShape.name)
        put("bgRemoved", p.bgRemoved)
        if (p.bgReplaceUriString != null) put("bgReplaceUriString", p.bgReplaceUriString)
        put("cropLeft", p.cropLeft.toDouble())
        put("cropTop", p.cropTop.toDouble())
        put("cropRight", p.cropRight.toDouble())
        put("cropBottom", p.cropBottom.toDouble())
        put("speedCurve", p.speedCurve.name)
        put("videoFx", p.videoFx.name)
        put("videoFxIntensity", p.videoFxIntensity.toDouble())
        put("videoFxStartMs", p.videoFxStartMs)
        put("videoFxEndMs", p.videoFxEndMs)
        put("beatMarkersMs", JSONArray(p.beatMarkersMs))
        put("hsl", JSONObject().apply {
            put("reds", p.hsl.reds.toDouble())
            put("yellows", p.hsl.yellows.toDouble())
            put("greens", p.hsl.greens.toDouble())
            put("blues", p.hsl.blues.toDouble())
            put("magentas", p.hsl.magentas.toDouble())
        })
        put("retouch", JSONObject().apply {
            put("smooth", p.retouch.smooth.toDouble())
            put("brighten", p.retouch.brighten.toDouble())
            put("clarity", p.retouch.clarity.toDouble())
            put("warmSkin", p.retouch.warmSkin.toDouble())
        })
        if (p.photoUriString != null) put("photoUriString", p.photoUriString)
        put("filterId", p.filterId)
        put("filterStrength", p.filterStrength.toDouble())
        put("stabilizeLevel", p.stabilizeLevel)
        put("audioDucking", p.audioDucking)
        if (p.aiSummary != null) put("aiSummary", p.aiSummary)
        put("syncState", p.syncState.name)
        put("updatedAtMs", p.updatedAtMs)
        put("adjustments", JSONObject().apply {
            put("brightness", p.adjustments.brightness.toDouble())
            put("contrast", p.adjustments.contrast.toDouble())
            put("saturation", p.adjustments.saturation.toDouble())
            put("warmth", p.adjustments.warmth.toDouble())
            put("tint", p.adjustments.tint.toDouble())
            put("exposure", p.adjustments.exposure.toDouble())
            put("sharpness", p.adjustments.sharpness.toDouble())
            put("vignette", p.adjustments.vignette.toDouble())
            put("denoise", p.adjustments.denoise.toDouble())
            put("grain", p.adjustments.grain.toDouble())
        })
        put("chromaKey", JSONObject().apply {
            put("chromaEnabled", p.chromaKey.chromaEnabled)
            put("keyColorHex", p.chromaKey.keyColorHex)
            put("similarity", p.chromaKey.similarity.toDouble())
            put("smoothness", p.chromaKey.smoothness.toDouble())
            put("spill", p.chromaKey.spill.toDouble())
        })
        put("exportConfig", JSONObject().apply {
            put("resolution", p.exportConfig.resolution)
            put("fps", p.exportConfig.fps)
            put("bitrateMbps", p.exportConfig.bitrateMbps)
            put("codec", p.exportConfig.codec)
            put("imageFormat", p.exportConfig.imageFormat)
            put("imageQuality", p.exportConfig.imageQuality)
            put("includeWatermark", p.exportConfig.includeWatermark)
            put("customWatermarkText", p.exportConfig.customWatermarkText)
        })
        put("clips", JSONArray().apply {
            p.clips.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("label", c.label)
                    if (c.uriString != null) put("uriString", c.uriString)
                    put("startMs", c.startMs)
                    put("endMs", c.endMs)
                    put("speed", c.speed.toDouble())
                    put("smoothSlowMo", c.smoothSlowMo)
                    put("reversed", c.reversed)
                    put("frozen", c.frozen)
                    put("volume", c.volume.toDouble())
                    put("muted", c.muted)
                    put("opacity", c.opacity.toDouble())
                    put("rotationDeg", c.rotationDeg.toDouble())
                    put("flipH", c.flipH)
                    put("flipV", c.flipV)
                    put("transitionAfter", c.transitionAfter.name)
                    put("transitionDurationMs", c.transitionDurationMs)
                    put("layerTrack", c.layerTrack)
                    put("inAnimation", c.inAnimation.name)
                    put("outAnimation", c.outAnimation.name)
                    put("comboAnimation", c.comboAnimation.name)
                    put("loopAnimation", c.loopAnimation.name)
                    put("animDurationMs", c.animDurationMs)
                })
            }
        })
        put("textOverlays", JSONArray().apply {
            p.textOverlays.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("text", t.text)
                    put("colorHex", t.colorHex)
                    put("bgColorHex", t.bgColorHex)
                    put("pillEnabled", t.pillEnabled)
                    put("fontSizeSp", t.fontSizeSp.toDouble())
                    put("fontStyle", t.fontStyle.name)
                    put("outlineEnabled", t.outlineEnabled)
                    put("shadowEnabled", t.shadowEnabled)
                    put("scale", t.scale.toDouble())
                    put("posX", t.posX.toDouble())
                    put("posY", t.posY.toDouble())
                    put("startMs", t.startMs)
                    put("endMs", t.endMs)
                    put("rotationDeg", t.rotationDeg.toDouble())
                    put("opacity", t.opacity.toDouble())
                    put("animation", t.animation)
                    put("motionTrackEnabled", t.motionTrackEnabled)
                    if (t.customFontPath != null) put("customFontPath", t.customFontPath)
                })
            }
        })
        put("stickers", JSONArray().apply {
            p.stickers.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("emoji", s.emoji)
                    put("kind", s.kind.name)
                    put("badgeBgHex", s.badgeBgHex)
                    put("badgeTextHex", s.badgeTextHex)
                    put("badgePlatform", s.badgePlatform)
                    put("animation", s.animation.name)
                    put("posX", s.posX.toDouble())
                    put("posY", s.posY.toDouble())
                    put("scale", s.scale.toDouble())
                    put("rotationDeg", s.rotationDeg.toDouble())
                    put("opacity", s.opacity.toDouble())
                    put("motionTrackEnabled", s.motionTrackEnabled)
                })
            }
        })
        put("keyframes", JSONArray().apply {
            p.keyframes.forEach { k ->
                put(JSONObject().apply {
                    put("id", k.id)
                    put("timeMs", k.timeMs)
                    put("scale", k.scale.toDouble())
                    put("posX", k.posX.toDouble())
                    put("posY", k.posY.toDouble())
                    put("rotationDeg", k.rotationDeg.toDouble())
                    put("opacity", k.opacity.toDouble())
                })
            }
        })
        put("pips", JSONArray().apply {
            p.pips.forEach { pip ->
                put(JSONObject().apply {
                    put("id", pip.id)
                    put("label", pip.label)
                    if (pip.uriString != null) put("uriString", pip.uriString)
                    put("isVideo", pip.isVideo)
                    put("posX", pip.posX.toDouble())
                    put("posY", pip.posY.toDouble())
                    put("scale", pip.scale.toDouble())
                    put("rotationDeg", pip.rotationDeg.toDouble())
                    put("opacity", pip.opacity.toDouble())
                    put("maskShape", pip.maskShape.name)
                    put("borderWidthDp", pip.borderWidthDp.toDouble())
                    put("borderColorHex", pip.borderColorHex)
                    put("blendMode", pip.blendMode.name)
                    put("chromaEnabled", pip.chromaEnabled)
                })
            }
        })
        put("doodles", JSONArray().apply {
            p.doodles.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("colorHex", d.colorHex)
                    put("widthDp", d.widthDp.toDouble())
                    put("isMosaic", d.isMosaic)
                    put("points", JSONArray().apply {
                        d.points.forEach { (x, y) -> put(JSONArray().put(x.toDouble()).put(y.toDouble())) }
                    })
                })
            }
        })
        put("audioTracks", JSONArray().apply {
            p.audioTracks.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("label", a.label)
                    put("sourceKind", a.sourceKind)
                    if (a.uriString != null) put("uriString", a.uriString)
                    put("startOffsetMs", a.startOffsetMs)
                    put("trimStartMs", a.trimStartMs)
                    put("trimEndMs", a.trimEndMs)
                    put("fadeInMs", a.fadeInMs)
                    put("fadeOutMs", a.fadeOutMs)
                    put("volume", a.volume.toDouble())
                    put("pan", a.pan.toDouble())
                    put("pitchSemitones", a.pitchSemitones.toDouble())
                    put("speed", a.speed.toDouble())
                    put("muted", a.muted)
                    put("solo", a.solo)
                    put("looped", a.looped)
                    put("duckingEnabled", a.duckingEnabled)
                    put("noiseReduceEnabled", a.noiseReduceEnabled)
                    put("enhancedQuality", a.enhancedQuality)
                    put("eqPreset", a.eqPreset.name)
                    put("voiceEffect", a.voiceEffect.name)
                    put("waveformPeaks", JSONArray(a.waveformPeaks.map { it.toDouble() }))
                })
            }
        })
    }.toString()

    private fun decodeEntity(entity: ProjectEntity): StudioProject? = try {
        val j = JSONObject(entity.payloadJson)
        val adjJ = j.optJSONObject("adjustments")
        val ckJ = j.optJSONObject("chromaKey")
        val expJ = j.optJSONObject("exportConfig")

        val clips = mutableListOf<VideoClip>()
        val clipsArr = j.optJSONArray("clips") ?: JSONArray()
        for (i in 0 until clipsArr.length()) {
            val c = clipsArr.getJSONObject(i)
            clips += VideoClip(
                id = c.optString("id", "clip_$i"),
                label = c.optString("label", "Clip ${i + 1}"),
                uriString = c.optString("uriString").takeIf { it.isNotBlank() },
                startMs = c.optLong("startMs", 0L),
                endMs = c.optLong("endMs", 5000L),
                speed = c.optDouble("speed", 1.0).toFloat(),
                smoothSlowMo = c.optBoolean("smoothSlowMo", false),
                reversed = c.optBoolean("reversed", false),
                frozen = c.optBoolean("frozen", false),
                volume = c.optDouble("volume", 1.0).toFloat(),
                muted = c.optBoolean("muted", false),
                opacity = c.optDouble("opacity", 1.0).toFloat(),
                rotationDeg = c.optDouble("rotationDeg", 0.0).toFloat(),
                flipH = c.optBoolean("flipH", false),
                flipV = c.optBoolean("flipV", false),
                transitionAfter = TransitionType.entries.firstOrNull {
                    it.name == c.optString("transitionAfter")
                } ?: TransitionType.CROSSFADE,
                transitionDurationMs = c.optLong("transitionDurationMs", 500L),
                layerTrack = c.optInt("layerTrack", 0),
                inAnimation = ClipAnimationPreset.entries.firstOrNull { it.name == c.optString("inAnimation") } ?: ClipAnimationPreset.NONE,
                outAnimation = ClipAnimationPreset.entries.firstOrNull { it.name == c.optString("outAnimation") } ?: ClipAnimationPreset.NONE,
                comboAnimation = ClipAnimationPreset.entries.firstOrNull { it.name == c.optString("comboAnimation") } ?: ClipAnimationPreset.NONE,
                loopAnimation = ClipAnimationPreset.entries.firstOrNull { it.name == c.optString("loopAnimation") } ?: ClipAnimationPreset.NONE,
                animDurationMs = c.optLong("animDurationMs", 600L)
            )
        }

        val overlays = mutableListOf<TextOverlay>()
        val ovArr = j.optJSONArray("textOverlays") ?: JSONArray()
        for (i in 0 until ovArr.length()) {
            val t = ovArr.getJSONObject(i)
            overlays += TextOverlay(
                id = t.optString("id", "txt_$i"),
                text = t.optString("text", ""),
                colorHex = t.optString("colorHex", "#FFFFFF"),
                bgColorHex = t.optString("bgColorHex", "#000000"),
                pillEnabled = t.optBoolean("pillEnabled", true),
                fontSizeSp = t.optDouble("fontSizeSp", 24.0).toFloat(),
                fontStyle = TextFontStyle.entries.firstOrNull { it.name == t.optString("fontStyle") } ?: TextFontStyle.BOLD,
                outlineEnabled = t.optBoolean("outlineEnabled", true),
                shadowEnabled = t.optBoolean("shadowEnabled", true),
                posX = t.optDouble("posX", 0.5).toFloat(),
                posY = t.optDouble("posY", 0.78).toFloat(),
                scale = t.optDouble("scale", 1.0).toFloat(),
                startMs = t.optLong("startMs", 0L),
                endMs = t.optLong("endMs", 4000L),
                rotationDeg = t.optDouble("rotationDeg", 0.0).toFloat(),
                opacity = t.optDouble("opacity", 1.0).toFloat(),
                animation = t.optString("animation", "Pop"),
                motionTrackEnabled = t.optBoolean("motionTrackEnabled", false),
                customFontPath = t.optString("customFontPath").takeIf { it.isNotBlank() }
            )
        }

        val stickers = mutableListOf<StickerOverlay>()
        val stArr = j.optJSONArray("stickers") ?: JSONArray()
        for (i in 0 until stArr.length()) {
            val s = stArr.getJSONObject(i)
            stickers += StickerOverlay(
                id = s.optString("id", "st_$i"),
                emoji = s.optString("emoji", "✨"),
                kind = StickerKind.entries.firstOrNull { it.name == s.optString("kind") } ?: StickerKind.EMOJI,
                badgeBgHex = s.optString("badgeBgHex", "#E53935"),
                badgeTextHex = s.optString("badgeTextHex", "#FFFFFF"),
                badgePlatform = s.optString("badgePlatform", ""),
                animation = StickerAnimation.entries.firstOrNull { it.name == s.optString("animation") } ?: StickerAnimation.NONE,
                posX = s.optDouble("posX", 0.5).toFloat(),
                posY = s.optDouble("posY", 0.42).toFloat(),
                scale = s.optDouble("scale", 1.0).toFloat(),
                rotationDeg = s.optDouble("rotationDeg", 0.0).toFloat(),
                opacity = s.optDouble("opacity", 1.0).toFloat(),
                motionTrackEnabled = s.optBoolean("motionTrackEnabled", false)
            )
        }

        val keyframes = mutableListOf<KeyframePoint>()
        val kfArr = j.optJSONArray("keyframes") ?: JSONArray()
        for (i in 0 until kfArr.length()) {
            val k = kfArr.getJSONObject(i)
            keyframes += KeyframePoint(
                id = k.optString("id", "kf_$i"),
                timeMs = k.optLong("timeMs", 0L),
                scale = k.optDouble("scale", 1.0).toFloat(),
                posX = k.optDouble("posX", 0.5).toFloat(),
                posY = k.optDouble("posY", 0.5).toFloat(),
                rotationDeg = k.optDouble("rotationDeg", 0.0).toFloat(),
                opacity = k.optDouble("opacity", 1.0).toFloat()
            )
        }

        val audioTracks = mutableListOf<AudioTrackItem>()
        val audArr = j.optJSONArray("audioTracks") ?: JSONArray()
        for (i in 0 until audArr.length()) {
            val a = audArr.getJSONObject(i)
            val peaksArr = a.optJSONArray("waveformPeaks") ?: JSONArray()
            val peaks = (0 until peaksArr.length()).map { peaksArr.optDouble(it, 0.2).toFloat() }
            audioTracks += AudioTrackItem(
                id = a.optString("id", "aud_$i"),
                label = a.optString("label", "Track ${i + 1}"),
                sourceKind = a.optString("sourceKind", "MUSIC"),
                uriString = a.optString("uriString").takeIf { it.isNotBlank() },
                startOffsetMs = a.optLong("startOffsetMs", 0L),
                trimStartMs = a.optLong("trimStartMs", 0L),
                trimEndMs = a.optLong("trimEndMs", 10000L),
                fadeInMs = a.optLong("fadeInMs", 500L),
                fadeOutMs = a.optLong("fadeOutMs", 800L),
                volume = a.optDouble("volume", 1.0).toFloat(),
                pan = a.optDouble("pan", 0.0).toFloat(),
                pitchSemitones = a.optDouble("pitchSemitones", 0.0).toFloat(),
                speed = a.optDouble("speed", 1.0).toFloat(),
                muted = a.optBoolean("muted", false),
                solo = a.optBoolean("solo", false),
                looped = a.optBoolean("looped", false),
                duckingEnabled = a.optBoolean("duckingEnabled", false),
                noiseReduceEnabled = a.optBoolean("noiseReduceEnabled", false),
                enhancedQuality = a.optBoolean("enhancedQuality", false),
                eqPreset = EqPreset.entries.firstOrNull {
                    it.name == a.optString("eqPreset")
                } ?: EqPreset.FLAT,
                voiceEffect = VoiceEffectPreset.entries.firstOrNull {
                    it.name == a.optString("voiceEffect")
                } ?: VoiceEffectPreset.NORMAL,
                waveformPeaks = peaks
            )
        }

        val pips = mutableListOf<PipOverlayItem>()
        val pipArr = j.optJSONArray("pips") ?: JSONArray()
        for (i in 0 until pipArr.length()) {
            val o = pipArr.getJSONObject(i)
            pips += PipOverlayItem(
                id = o.optString("id", "pip_$i"),
                label = o.optString("label", "PiP"),
                uriString = o.optString("uriString").takeIf { it.isNotBlank() },
                isVideo = o.optBoolean("isVideo", false),
                posX = o.optDouble("posX", 0.68).toFloat(),
                posY = o.optDouble("posY", 0.28).toFloat(),
                scale = o.optDouble("scale", 0.42).toFloat(),
                rotationDeg = o.optDouble("rotationDeg", 0.0).toFloat(),
                opacity = o.optDouble("opacity", 1.0).toFloat(),
                maskShape = PipMaskShape.entries.firstOrNull { it.name == o.optString("maskShape") } ?: PipMaskShape.ROUNDED,
                borderWidthDp = o.optDouble("borderWidthDp", 2.0).toFloat(),
                borderColorHex = o.optString("borderColorHex", "#FFFFFF"),
                blendMode = PipBlendMode.entries.firstOrNull { it.name == o.optString("blendMode") } ?: PipBlendMode.NORMAL,
                chromaEnabled = o.optBoolean("chromaEnabled", false)
            )
        }

        val doodles = mutableListOf<DoodleStroke>()
        val dArr = j.optJSONArray("doodles") ?: JSONArray()
        for (i in 0 until dArr.length()) {
            val o = dArr.getJSONObject(i)
            val ptsArr = o.optJSONArray("points") ?: JSONArray()
            val pts = mutableListOf<Pair<Float, Float>>()
            for (k in 0 until ptsArr.length()) {
                val p2 = ptsArr.optJSONArray(k) ?: continue
                if (p2.length() >= 2) pts += p2.optDouble(0).toFloat() to p2.optDouble(1).toFloat()
            }
            doodles += DoodleStroke(
                id = o.optString("id", "dr_$i"),
                points = pts,
                colorHex = o.optString("colorHex", "#FF5A3D"),
                widthDp = o.optDouble("widthDp", 6.0).toFloat(),
                isMosaic = o.optBoolean("isMosaic", false)
            )
        }

        val hslJ = j.optJSONObject("hsl")
        val retJ = j.optJSONObject("retouch")
        val bmArr = j.optJSONArray("beatMarkersMs") ?: JSONArray()
        val beats = (0 until bmArr.length()).map { bmArr.optLong(it, 0L) }

        StudioProject(
            id = entity.id,
            title = j.optString("title", entity.title),
            kind = ProjectKind.entries.firstOrNull { it.name == j.optString("kind") } ?: ProjectKind.VIDEO,
            aspectRatio = AspectRatioPreset.entries.firstOrNull {
                it.id == j.optString("aspectRatio")
            } ?: AspectRatioPreset.VERTICAL_9_16,
            canvasStyle = CanvasStyle.entries.firstOrNull {
                it.name == j.optString("canvasStyle")
            } ?: CanvasStyle.BLUR,
            canvasColorHex = j.optString("canvasColorHex", "#0C0C10"),
            canvasBlurAmount = j.optDouble("canvasBlurAmount", 0.65).toFloat().coerceIn(0f, 1f),
            canvasGradientIndex = j.optInt("canvasGradientIndex", 0),
            canvasPaddingDp = j.optDouble("canvasPaddingDp", 0.0).toFloat(),
            canvasCornerDp = j.optDouble("canvasCornerDp", 0.0).toFloat(),
            topFadeMask = j.optDouble("topFadeMask", 0.0).toFloat().coerceIn(0f, 1f),
            bottomFadeMask = j.optDouble("bottomFadeMask", 0.0).toFloat().coerceIn(0f, 1f),
            fadeMaskColorHex = j.optString("fadeMaskColorHex", "#000000"),
            videoFitMode = VideoFitMode.entries.firstOrNull { it.name == j.optString("videoFitMode") } ?: VideoFitMode.FIT,
            videoZoom = j.optDouble("videoZoom", 1.0).toFloat().coerceIn(0.35f, 4.0f),
            videoPanX = j.optDouble("videoPanX", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
            videoPanY = j.optDouble("videoPanY", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
            rotationDeg = j.optDouble("rotationDeg", 0.0).toFloat(),
            flipH = j.optBoolean("flipH", false),
            flipV = j.optBoolean("flipV", false),
            maskShape = MaskShape.entries.firstOrNull { it.name == j.optString("maskShape") } ?: MaskShape.NONE,
            bgRemoved = j.optBoolean("bgRemoved", false),
            bgReplaceUriString = j.optString("bgReplaceUriString").takeIf { it.isNotBlank() },
            photoUriString = j.optString("photoUriString").takeIf { it.isNotBlank() },
            filterId = j.optString("filterId", "normal"),
            filterStrength = j.optDouble("filterStrength", 1.0).toFloat(),
            hsl = HslAdjustment(
                reds = hslJ?.optDouble("reds", 0.0)?.toFloat() ?: 0f,
                yellows = hslJ?.optDouble("yellows", 0.0)?.toFloat() ?: 0f,
                greens = hslJ?.optDouble("greens", 0.0)?.toFloat() ?: 0f,
                blues = hslJ?.optDouble("blues", 0.0)?.toFloat() ?: 0f,
                magentas = hslJ?.optDouble("magentas", 0.0)?.toFloat() ?: 0f
            ),
            retouch = BeautyRetouch(
                smooth = retJ?.optDouble("smooth", 0.0)?.toFloat() ?: 0f,
                brighten = retJ?.optDouble("brighten", 0.0)?.toFloat() ?: 0f,
                clarity = retJ?.optDouble("clarity", 0.0)?.toFloat() ?: 0f,
                warmSkin = retJ?.optDouble("warmSkin", 0.0)?.toFloat() ?: 0f
            ),
            cropLeft = j.optDouble("cropLeft", 0.0).toFloat(),
            cropTop = j.optDouble("cropTop", 0.0).toFloat(),
            cropRight = j.optDouble("cropRight", 1.0).toFloat(),
            cropBottom = j.optDouble("cropBottom", 1.0).toFloat(),
            speedCurve = SpeedCurvePreset.entries.firstOrNull { it.name == j.optString("speedCurve") } ?: SpeedCurvePreset.NORMAL,
            videoFx = VideoFxPreset.entries.firstOrNull { it.name == j.optString("videoFx") } ?: VideoFxPreset.NONE,
            videoFxIntensity = j.optDouble("videoFxIntensity", 0.7).toFloat(),
            videoFxStartMs = j.optLong("videoFxStartMs", 0L).coerceAtLeast(0L),
            videoFxEndMs = j.optLong("videoFxEndMs", 0L).coerceAtLeast(0L),
            beatMarkersMs = beats,
            pips = pips,
            doodles = doodles,
            adjustments = ColorAdjustments(
                brightness = adjJ?.optDouble("brightness", 0.0)?.toFloat() ?: 0f,
                contrast = adjJ?.optDouble("contrast", 1.0)?.toFloat() ?: 1f,
                saturation = adjJ?.optDouble("saturation", 1.0)?.toFloat() ?: 1f,
                warmth = adjJ?.optDouble("warmth", 0.0)?.toFloat() ?: 0f,
                tint = adjJ?.optDouble("tint", 0.0)?.toFloat() ?: 0f,
                exposure = adjJ?.optDouble("exposure", 0.0)?.toFloat() ?: 0f,
                sharpness = adjJ?.optDouble("sharpness", 0.0)?.toFloat() ?: 0f,
                vignette = adjJ?.optDouble("vignette", 0.0)?.toFloat() ?: 0f,
                denoise = adjJ?.optDouble("denoise", 0.0)?.toFloat() ?: 0f,
                grain = adjJ?.optDouble("grain", 0.0)?.toFloat() ?: 0f
            ),
            chromaKey = ChromaKeyConfig(
                chromaEnabled = ckJ?.optBoolean("chromaEnabled", false) ?: false,
                keyColorHex = ckJ?.optString("keyColorHex", "#00D65C") ?: "#00D65C",
                similarity = ckJ?.optDouble("similarity", 0.35)?.toFloat() ?: 0.35f,
                smoothness = ckJ?.optDouble("smoothness", 0.15)?.toFloat() ?: 0.15f,
                spill = ckJ?.optDouble("spill", 0.2)?.toFloat() ?: 0.2f
            ),
            stabilizeLevel = j.optInt("stabilizeLevel", 0),
            clips = clips,
            textOverlays = overlays,
            stickers = stickers,
            keyframes = keyframes,
            audioTracks = audioTracks,
            audioDucking = j.optBoolean("audioDucking", false),
            exportConfig = ExportConfig(
                resolution = expJ?.optString("resolution", "1080p") ?: "1080p",
                fps = expJ?.optInt("fps", 30) ?: 30,
                bitrateMbps = expJ?.optInt("bitrateMbps", 16) ?: 16,
                codec = expJ?.optString("codec", "H.264") ?: "H.264",
                imageFormat = expJ?.optString("imageFormat", "JPEG") ?: "JPEG",
                imageQuality = expJ?.optInt("imageQuality", 92) ?: 92,
                includeWatermark = expJ?.optBoolean("includeWatermark", false) ?: false,
                customWatermarkText = expJ?.optString("customWatermarkText", "") ?: ""
            ),
            aiSummary = j.optString("aiSummary").takeIf { it.isNotBlank() },
            syncState = SyncState.entries.firstOrNull { it.name == entity.syncState } ?: SyncState.LOCAL_ONLY,
            updatedAtMs = entity.updatedAtMs
        )
    } catch (_: Exception) {
        null
    }
}
