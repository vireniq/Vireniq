package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

enum class StudioTab {
    HOME, MEDIA_HUB, VIDEO, CAMERA, PHOTO, MUSIC, PLAYER, AUDIO_PLAYER, CONVERTER, AI, CLOUD
}

enum class ProjectKind(val label: String) {
    VIDEO("Video"),
    PHOTO("Photo"),
    AUDIO("Music")
}

enum class AspectRatioPreset(val id: String, val label: String, val ratio: Float, val platform: String) {
    VERTICAL_9_16("9:16", "9:16", 9f / 16f, "Reels / Shorts"),
    LANDSCAPE_16_9("16:9", "16:9", 16f / 9f, "YouTube"),
    SQUARE_1_1("1:1", "1:1", 1f, "Post"),
    PORTRAIT_4_5("4:5", "4:5", 4f / 5f, "Feed"),
    CLASSIC_4_3("4:3", "4:3", 4f / 3f, "Classic"),
    PHOTO_2_3("2:3", "2:3", 2f / 3f, "Print"),
    CINEMA_21_9("21:9", "21:9", 21f / 9f, "Cinema")
}

enum class CanvasStyle(val label: String) {
    NONE("None"),
    BLUR("Blur"),
    SOLID("Solid"),
    GRADIENT("Gradient")
}

val canvasGradientPalettes: List<Pair<String, List<String>>> = listOf(
    "Aurora" to listOf("#1F1135", "#0A3240", "#471C17"),
    "Sunset" to listOf("#FF512F", "#DD2476", "#3E1E68"),
    "Ocean" to listOf("#0F2027", "#203A43", "#2C5364"),
    "Gold" to listOf("#232526", "#7A5B14", "#D4AF37"),
    "Cotton" to listOf("#3B1C32", "#6A1E55", "#A64D79"),
    "Slate" to listOf("#0C0C10", "#1C2541", "#3A506B")
)

enum class VideoFitMode(val label: String) {
    FIT("Fit"),
    FILL("Fill / Crop"),
    STRETCH("Stretch")
}

enum class TransitionType(val label: String, val category: String = "Basic") {
    NONE("None", "Basic"),
    DISSOLVE("Dissolve", "Basic"),
    CROSSFADE("Blend", "Basic"),
    FADE_BLACK("Fade Black", "Basic"),
    FADE_WHITE("Fade White", "Basic"),
    CIRCLE("Circle", "Basic"),
    SLIDE_RIGHT("Slide R", "Basic"),
    SLIDE_LEFT("Slide L", "Basic"),
    SLIDE_DOWN("Slide D", "Basic"),
    SLIDE_UP("Slide U", "Basic"),
    WIPE_RIGHT("Wipe R", "Basic"),
    WIPE_LEFT("Wipe L", "Basic"),
    WIPE_DOWN("Wipe D", "Basic"),
    WIPE_UP("Wipe U", "Basic"),
    ZOOM_IN("Zoom In", "Super"),
    ZOOM_OUT("Zoom Out", "Super"),
    WARP("Warp", "Super"),
    SWING("Swing", "Super"),
    SPIN("Spin", "Super"),
    WHIP("Whip Blur", "Super"),
    FLASH("Flash", "Film"),
    APERTURE("Aperture", "Film"),
    GLITCH("Glitch", "Glitch"),
    RGB_GLITCH("RGB", "Glitch"),
    STATIC_GLITCH("Static", "Glitch"),
    FLIP_3D("Flip 3D", "3D"),
    CUBE_3D("Cube 3D", "3D"),
    ZOOM_BLUR("Zoom Blur", "Blur"),
    RADIAL_BLUR("Radial", "Blur"),
    FOLD("Fold", "Slice"),
    SLICE("Slice", "Slice")
}

enum class EqPreset(val label: String, val bassDb: Float, val midDb: Float, val trebleDb: Float) {
    FLAT("Flat", 0f, 0f, 0f),
    BASS_BOOST("Bass+", 6f, 0f, 1f),
    VOCAL_CLEAR("Vocal", -1f, 4f, 3f),
    PODCAST("Podcast", 2f, 5f, 1f),
    TREBLE("Crisp", -1f, 1f, 6f),
    WARM("Warm", 4f, 2f, -2f)
}

enum class SyncState(val label: String) {
    LOCAL_ONLY("Local"),
    PENDING_SYNC("Pending"),
    SYNCED("Synced")
}

enum class MaskShape(val label: String) {
    NONE("None"),
    CIRCLE("Circle"),
    RECT("Rounded"),
    LINEAR("Split")
}

enum class CollageLayout(val label: String, val slotCount: Int) {
    NONE("None", 0),
    TWO_H("2 Side", 2),
    TWO_V("2 Stack", 2),
    THREE_TOP("3 Grid", 3),
    FOUR_GRID("4 Grid", 4),
    SIX_GRID("6 Grid", 6)
}

enum class TextFontStyle(val label: String) {
    SANS("Clean"),
    BOLD("Impact"),
    SERIF("Serif"),
    MONO("Mono"),
    CURSIVE("Script"),
    CONDENSED("Poster")
}

enum class StickerKind {
    EMOJI,
    SOCIAL_BADGE
}

enum class StickerAnimation(val label: String) {
    NONE("Static"),
    PULSE("Pulse"),
    BOUNCE("Bounce"),
    FLOAT("Float"),
    WIGGLE("Wiggle"),
    POP("Pop"),
    SPIN("Spin"),
    BLINK("Blink")
}

enum class PipMaskShape(val label: String) {
    NONE("Full"),
    CIRCLE("Circle"),
    OVAL("Oval"),
    ROUNDED("Rounded"),
    HEART("Heart"),
    DIAMOND("Diamond"),
    STAR("Star"),
    SPLIT_H("Split H"),
    SPLIT_V("Split V")
}

enum class PipBlendMode(val label: String) {
    NORMAL("Normal"),
    SCREEN("Screen"),
    MULTIPLY("Multiply"),
    OVERLAY("Overlay")
}

enum class ClipAnimationPreset(val label: String, val group: String) {
    NONE("None", "ALL"),
    FADE("Fade", "IN_OUT"),
    ZOOM_IN("Zoom In", "IN_OUT"),
    ZOOM_OUT("Zoom Out", "IN_OUT"),
    SHAKE_IN("Shake", "IN_OUT"),
    RISE("Rise", "IN_OUT"),
    FALL("Fall", "IN_OUT"),
    SLIDE_LEFT("Slide L", "IN_OUT"),
    SLIDE_RIGHT("Slide R", "IN_OUT"),
    SLIDE_UP("Slide U", "IN_OUT"),
    SLIDE_DOWN("Slide D", "IN_OUT"),
    SWING("Swing", "COMBO"),
    BOUNCE("Bounce", "COMBO"),
    SPIN("Spin", "COMBO"),
    ZOOM_SWAY("Zoom Sway", "COMBO"),
    WHIP_IN("Whip", "COMBO"),
    PULSE("Pulse", "LOOP"),
    SWAY("Sway", "LOOP"),
    WAVY("Wavy", "LOOP"),
    FLOAT("Float", "LOOP"),
    SLOW_ROTATE("Rotate", "LOOP")
}

data class PipOverlayItem(
    val id: String = UUID.randomUUID().toString().take(8),
    val label: String = "PiP",
    val uriString: String? = null,
    val isVideo: Boolean = false,
    val posX: Float = 0.68f,
    val posY: Float = 0.28f,
    val scale: Float = 0.42f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val maskShape: PipMaskShape = PipMaskShape.ROUNDED,
    val maskFeather: Float = 0f,
    val maskCornerRadius: Float = 0.2f,
    val maskInvert: Boolean = false,
    val borderWidthDp: Float = 2f,
    val borderColorHex: String = "#FFFFFF",
    val blendMode: PipBlendMode = PipBlendMode.NORMAL,
    val chromaEnabled: Boolean = false,
    val inAnimation: ClipAnimationPreset = ClipAnimationPreset.NONE,
    val outAnimation: ClipAnimationPreset = ClipAnimationPreset.NONE,
    val animDurationMs: Long = 500L
)

enum class SpeedCurvePreset(val label: String, val points: List<Float>) {
    NORMAL("Normal", listOf(1f, 1f, 1f, 1f, 1f)),
    MONTAGE("Montage", listOf(0.8f, 2.2f, 0.5f, 2.0f, 1f)),
    HERO("Hero", listOf(2.0f, 0.4f, 0.4f, 2.2f, 1f)),
    BULLET("Bullet", listOf(2.5f, 2.0f, 0.35f, 0.5f, 2.4f)),
    JUMP_CUT("Jump Cut", listOf(1f, 3.0f, 0.6f, 3.0f, 1f)),
    FLASH_IN("Flash In", listOf(3.0f, 1.8f, 0.8f, 0.8f, 1f)),
    FLASH_OUT("Flash Out", listOf(1f, 0.8f, 0.8f, 1.8f, 3.0f))
}

enum class VideoFxPreset(val label: String, val category: String = "Basic") {
    NONE("Original", "Basic"),
    // Basic
    SLOW_ZOOM("Slow Zoom", "Basic"),
    JUMP_ZOOM("Jump Zoom", "Basic"),
    ZOOM_OUT("Zoom Out", "Basic"),
    TREMBLE("Tremble", "Basic"),
    THRILL("Thrill", "Basic"),
    // Glitch
    GLITCH("Glitch", "Glitch"),
    RGB_SPLIT("RGB", "Glitch"),
    TV_NOISE("TV Noise", "Glitch"),
    VHS("VHS", "Glitch"),
    // Vibrate
    FLASH_BEAT("Flash", "Vibrate"),
    STROBE("Strobe", "Vibrate"),
    FLICKER("Flicker", "Vibrate"),
    FLIP_FX("Flip", "Vibrate"),
    // Shake
    SHAKE("Shake", "Shake"),
    ZOOM_BEAT("Zoom Beat", "Shake"),
    BASS_SHAKE("Bass", "Shake"),
    WHIRL("Whirl", "Shake"),
    // Twist
    WARP("Warp", "Twist"),
    SOUL("Soul", "Twist"),
    TILT_X("Tilt X", "Twist"),
    TILT_Y("Tilt Y", "Twist"),
    // Fade
    FADE_WHITE("White", "Fade"),
    FADE_BLACK("Black", "Fade"),
    MOSAIC_BLUR("Mosaic", "Fade"),
    BW_POP("B&W", "Fade"),
    // Atmosphere
    FILM_GRAIN("Grain", "Atmos"),
    LIGHT_LEAK("Light Leak", "Atmos"),
    SNOW("Snow", "Atmos"),
    CONFETTI("Confetti", "Atmos"),
    PRISM_BLUR("Prism", "Atmos")
}

enum class VoiceEffectPreset(
    val label: String,
    val pitchMul: Float,
    val speedMul: Float,
    val bassBoostMb: Short = 0,
    val trebleBoostMb: Short = 0
) {
    NORMAL("Natural", 1.0f, 1.0f),
    DEEP("Deep", 0.72f, 0.94f, 450, -250),
    CHIPMUNK("Chipmunk", 1.55f, 1.15f, -350, 450),
    ROBOT("Robot", 0.86f, 0.98f, 300, 300),
    ECHO("Echo", 0.95f, 0.92f, 150, 200),
    HELIUM("Helium", 1.75f, 1.08f, -450, 500),
    STUDIO("Studio", 1.0f, 1.0f, 250, 300)
}

enum class TtsGender(val label: String) {
    ALL("All"),
    MALE("Male"),
    FEMALE("Female")
}

enum class TtsVoiceStyle(
    val label: String,
    val gender: TtsGender,
    val pitchMul: Float,
    val speedMul: Float,
    val voiceHints: List<String>
) {
    // 5 Male Styles
    MALE_DEEP("Male Deep", TtsGender.MALE, 0.74f, 0.93f, listOf("male", "iom", "iol", "tpd", "rjs", "sfb", "man", "en-gb-x-rjs")),
    MALE_CLEAR("Male Clear", TtsGender.MALE, 0.87f, 1.00f, listOf("male", "iol", "iom", "tpd", "man", "en-us-x-iol")),
    MALE_STORY("Male Storyteller", TtsGender.MALE, 0.81f, 0.88f, listOf("male", "tpd", "iom", "rjs", "man")),
    MALE_ENERGETIC("Male Energetic", TtsGender.MALE, 0.94f, 1.13f, listOf("male", "iom", "tpd", "iol", "man")),
    MALE_RADIO("Male Radio", TtsGender.MALE, 0.78f, 0.97f, listOf("male", "rjs", "iom", "sfb", "man")),

    // 5 Female Styles
    FEMALE_SOFT("Female Soft", TtsGender.FEMALE, 1.16f, 0.92f, listOf("female", "fema", "sfg", "tpf", "iob", "iod", "woman", "en-us-x-sfg")),
    FEMALE_WARM("Female Warm", TtsGender.FEMALE, 1.07f, 0.95f, listOf("female", "fema", "iob", "tpf", "sfg", "woman")),
    FEMALE_NEWS("Female News", TtsGender.FEMALE, 1.04f, 1.06f, listOf("female", "fema", "iod", "sfg", "tpf", "woman")),
    FEMALE_BRIGHT("Female Bright", TtsGender.FEMALE, 1.24f, 1.07f, listOf("female", "fema", "tpf", "sfg", "iob", "woman")),
    FEMALE_STORY("Female Storyteller", TtsGender.FEMALE, 1.12f, 0.89f, listOf("female", "fema", "iob", "iod", "sfg", "woman"))
}

data class DoodleStroke(
    val id: String = UUID.randomUUID().toString().take(8),
    val points: List<Pair<Float, Float>> = emptyList(),
    val colorHex: String = "#FF5A3D",
    val widthDp: Float = 6f,
    val isMosaic: Boolean = false
)

data class HslAdjustment(
    val reds: Float = 0f,
    val yellows: Float = 0f,
    val greens: Float = 0f,
    val blues: Float = 0f,
    val magentas: Float = 0f
) {
    val isNeutral: Boolean
        get() = reds == 0f && yellows == 0f && greens == 0f && blues == 0f && magentas == 0f
}

data class BeautyRetouch(
    val smooth: Float = 0f,
    val brighten: Float = 0f,
    val clarity: Float = 0f,
    val warmSkin: Float = 0f
) {
    val isNeutral: Boolean
        get() = smooth == 0f && brighten == 0f && clarity == 0f && warmSkin == 0f
}

data class StickerOverlay(
    val id: String = UUID.randomUUID().toString().take(8),
    val emoji: String,
    val kind: StickerKind = StickerKind.EMOJI,
    val badgeBgHex: String = "#E53935",
    val badgeTextHex: String = "#FFFFFF",
    val badgePlatform: String = "",
    val animation: StickerAnimation = StickerAnimation.NONE,
    val posX: Float = 0.5f,
    val posY: Float = 0.42f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val motionTrackEnabled: Boolean = false
)

data class KeyframePoint(
    val id: String = UUID.randomUUID().toString().take(8),
    val timeMs: Long,
    val scale: Float = 1f,
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f
)

data class ColorAdjustments(
    val brightness: Float = 0f,      // -1..1
    val contrast: Float = 1f,        // 0..2.5
    val saturation: Float = 1f,      // 0..2.5
    val warmth: Float = 0f,          // -1..1
    val tint: Float = 0f,            // -1..1
    val exposure: Float = 0f,        // -2..2
    val sharpness: Float = 0f,       // 0..1
    val vignette: Float = 0f,        // 0..1
    val denoise: Float = 0f,         // 0..1
    val grain: Float = 0f,           // 0..1
    val fade: Float = 0f,            // 0..1
    val highlight: Float = 0f,       // -1..1
    val shadow: Float = 0f,          // -1..1
    val hue: Float = 0f              // -1..1
) {
    fun toFirestoreMap(
        fadeInMs: Long,
        fadeOutMs: Long,
        stabilizeLevel: Int,
        chromaEnabled: Boolean
    ): Map<String, Any> = mapOf(
        "brightness" to brightness.toDouble().coerceIn(-1.0, 1.0),
        "contrast" to contrast.toDouble().coerceIn(0.0, 2.5),
        "saturation" to saturation.toDouble().coerceIn(0.0, 2.5),
        "warmth" to warmth.toDouble().coerceIn(-1.0, 1.0),
        "tint" to tint.toDouble().coerceIn(-1.0, 1.0),
        "exposure" to exposure.toDouble().coerceIn(-2.0, 2.0),
        "sharpness" to sharpness.toDouble().coerceIn(0.0, 1.0),
        "vignette" to vignette.toDouble().coerceIn(0.0, 1.0),
        "denoise" to denoise.toDouble().coerceIn(0.0, 1.0),
        "fadeInMs" to fadeInMs.coerceIn(0L, 10000L),
        "fadeOutMs" to fadeOutMs.coerceIn(0L, 10000L),
        "stabilizeLevel" to stabilizeLevel.coerceIn(0, 3),
        "chromaEnabled" to chromaEnabled
    )
}

data class ChromaKeyConfig(
    val chromaEnabled: Boolean = false,
    val keyColorHex: String = "#00D65C",
    val similarity: Float = 0.35f,
    val smoothness: Float = 0.15f,
    val spill: Float = 0.2f
)

data class TextOverlay(
    val id: String = UUID.randomUUID().toString().take(8),
    val text: String,
    val colorHex: String = "#FFFFFF",
    val bgColorHex: String = "#000000",
    val pillEnabled: Boolean = true,
    val fontSizeSp: Float = 24f,
    val fontStyle: TextFontStyle = TextFontStyle.BOLD,
    val outlineEnabled: Boolean = true,
    val borderColorHex: String = "#000000",
    val borderWidthDp: Float = 0f,
    val shadowEnabled: Boolean = true,
    val shadowColorHex: String = "#000000",
    val shadowOffsetX: Float = 0f,
    val shadowOffsetY: Float = 2f,
    val shadowBlur: Float = 4f,
    val glowColorHex: String = "#00F5FF",
    val glowIntensity: Float = 0f,
    val labelShape: String = "ROUNDED", // "NONE", "SHARP", "ROUNDED", "PILL"
    val posX: Float = 0.5f,          // 0..1 normalized
    val posY: Float = 0.78f,
    val scale: Float = 1f,
    val startMs: Long = 0L,
    val endMs: Long = 4000L,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val animation: String = "Pop",
    val motionTrackEnabled: Boolean = false,
    val customFontPath: String? = null
)

data class VideoClip(
    val id: String = UUID.randomUUID().toString().take(8),
    val label: String,
    val uriString: String? = null,
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val speed: Float = 1f,
    val smoothSlowMo: Boolean = false,
    val reversed: Boolean = false,
    val frozen: Boolean = false,
    val volume: Float = 1f,
    val muted: Boolean = false,
    val opacity: Float = 1f,
    val rotationDeg: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val transitionAfter: TransitionType = TransitionType.CROSSFADE,
    val transitionDurationMs: Long = 500L,
    val inAnimation: ClipAnimationPreset = ClipAnimationPreset.NONE,
    val outAnimation: ClipAnimationPreset = ClipAnimationPreset.NONE,
    val comboAnimation: ClipAnimationPreset = ClipAnimationPreset.NONE,
    val loopAnimation: ClipAnimationPreset = ClipAnimationPreset.NONE,
    val animDurationMs: Long = 600L,
    val layerTrack: Int = 0          // 0 = Main Video, 1 = Overlay/PiP
) {
    val durationMs: Long get() = ((endMs - startMs).coerceAtLeast(300L) / speed.coerceAtLeast(0.1f)).toLong()
}

data class AudioTrackItem(
    val id: String = UUID.randomUUID().toString().take(8),
    val label: String,
    val sourceKind: String = "MUSIC", // "ORIGINAL", "EXTRACTED", "MUSIC", "VOICEOVER", "SFX"
    val uriString: String? = null,
    val startOffsetMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 10000L,
    val fadeInMs: Long = 500L,
    val fadeOutMs: Long = 800L,
    val volume: Float = 1f,           // 0..2
    val pan: Float = 0f,              // -1..1
    val pitchSemitones: Float = 0f,   // -12..12
    val speed: Float = 1f,            // 0.5..2.0
    val muted: Boolean = false,
    val solo: Boolean = false,
    val looped: Boolean = false,
    val duckingEnabled: Boolean = false,
    val noiseReduceEnabled: Boolean = false,
    val enhancedQuality: Boolean = false,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val voiceEffect: VoiceEffectPreset = VoiceEffectPreset.NORMAL,
    val waveformPeaks: List<Float> = emptyList()
) {
    val durationMs: Long get() = (trimEndMs - trimStartMs).coerceAtLeast(500L)
}

data class ExportConfig(
    val resolution: String = "1080p",
    val fps: Int = 30,
    val bitrateMbps: Int = 16,
    val codec: String = "H.264",     // "H.264" or "HEVC"
    val format: String = "MP4",      // "MP4" or "MOV"
    val imageFormat: String = "JPEG",
    val imageQuality: Int = 92,
    val includeWatermark: Boolean = false,
    val customWatermarkText: String = ""
) {
    fun estimateSizeMb(durationMs: Long): Float {
        val seconds = (durationMs / 1000f).coerceAtLeast(1f)
        val audioMbps = 0.192f
        return ((bitrateMbps + audioMbps) * seconds) / 8f
    }
}

data class ExportHistoryItem(
    val id: String = UUID.randomUUID().toString().take(8),
    val title: String,
    val uriString: String,
    val mimeType: String,
    val formatLabel: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class CopiedGradePreset(
    val filterId: String,
    val filterStrength: Float,
    val adjustments: ColorAdjustments,
    val hsl: HslAdjustment,
    val retouch: BeautyRetouch,
    val canvasStyle: CanvasStyle,
    val canvasColorHex: String
)

data class StudioProject(
    val id: String = "proj_" + UUID.randomUUID().toString().replace("-", "").take(12),
    val title: String = "Untitled Edit",
    val kind: ProjectKind = ProjectKind.VIDEO,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
    val canvasStyle: CanvasStyle = CanvasStyle.BLUR,
    val canvasColorHex: String = "#0C0C10",
    val canvasBlurAmount: Float = 0.65f,
    val canvasGradientIndex: Int = 0,
    val canvasPaddingDp: Float = 0f,
    val canvasCornerDp: Float = 0f,
    val topFadeMask: Float = 0f,
    val bottomFadeMask: Float = 0f,
    val fadeMaskColorHex: String = "#000000",
    val videoFitMode: VideoFitMode = VideoFitMode.FIT,
    val videoZoom: Float = 1f,
    val videoPanX: Float = 0f,
    val videoPanY: Float = 0f,
    val rotationDeg: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val maskShape: MaskShape = MaskShape.NONE,
    val bgRemoved: Boolean = false,
    val bgReplaceUriString: String? = null,
    val photoUriString: String? = null,
    val filterId: String = "normal",
    val filterStrength: Float = 1f,
    val adjustments: ColorAdjustments = ColorAdjustments(),
    val hsl: HslAdjustment = HslAdjustment(),
    val retouch: BeautyRetouch = BeautyRetouch(),
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val chromaKey: ChromaKeyConfig = ChromaKeyConfig(),
    val stabilizeLevel: Int = 0,     // 0=Off, 1=Light, 2=Standard, 3=Strong
    val speedCurve: SpeedCurvePreset = SpeedCurvePreset.NORMAL,
    val videoFx: VideoFxPreset = VideoFxPreset.NONE,
    val videoFxIntensity: Float = 0.7f,
    val videoFxStartMs: Long = 0L,
    val videoFxEndMs: Long = 0L,
    val beatMarkersMs: List<Long> = emptyList(),
    val clips: List<VideoClip> = emptyList(),
    val pips: List<PipOverlayItem> = emptyList(),
    val doodles: List<DoodleStroke> = emptyList(),
    val textOverlays: List<TextOverlay> = emptyList(),
    val stickers: List<StickerOverlay> = emptyList(),
    val keyframes: List<KeyframePoint> = emptyList(),
    val audioTracks: List<AudioTrackItem> = emptyList(),
    val audioDucking: Boolean = false,
    val exportConfig: ExportConfig = ExportConfig(),
    val aiSummary: String? = null,
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() {
            val videoDur = clips.filter { it.layerTrack == 0 }.sumOf { it.durationMs }
            val audioDur = audioTracks.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 0L
            return maxOf(videoDur, audioDur, if (kind == ProjectKind.PHOTO) 5000L else 0L)
        }
}

@Keep
@IgnoreExtraProperties
data class CloudProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val kind: String = "VIDEO",
    val aspectRatio: String = "9:16",
    val canvasStyle: String = "BLUR",
    val canvasColorHex: String = "#0C0C10",
    val durationMs: Long = 0L,
    val clipCount: Long = 0L,
    val audioTrackCount: Long = 0L,
    val filterId: String = "normal",
    val exportResolution: String = "1080p",
    val exportFps: Long = 30L,
    val exportBitrateMbps: Long = 16L,
    val adjustments: Map<String, Any>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiEnhanceRecipe(
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val tint: Float,
    val exposure: Float,
    val sharpness: Float,
    val vignette: Float,
    val denoise: Float,
    val stabilizeLevel: Int,
    val recommendedFilterId: String,
    val summary: String
)

enum class DualCameraLayout(val label: String) {
    FULL_ROUND_PIP("Round PiP"),
    FULL_RECT_PIP("Card PiP"),
    SPLIT_TOP_BOTTOM("Split 50/50"),
    SPLIT_LEFT_RIGHT("Side by Side"),
    STACKED_FRAME("Framed Dual")
}

enum class CameraLensOption(val id: String, val label: String, val zoomHint: Float) {
    ULTRA_WIDE("uw", "0.5×", 0.5f),
    WIDE("w", "1×", 1.0f),
    TELEPHOTO("t", "2×", 2.0f),
    TELEPHOTO_3X("t3", "3×", 3.0f)
}

enum class CameraMode(val label: String) {
    PHOTO("Photo"),
    VIDEO("Video"),
    CINEMATIC("Cinematic"),
    PORTRAIT("Portrait"),
    NIGHT("Night"),
    TIMELAPSE("Time-Lapse"),
    DUAL("Dual"),
    SLOMO("Slo-Mo"),
    PRO("Pro")
}
