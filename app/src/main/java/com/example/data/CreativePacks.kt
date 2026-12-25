package com.example.data

data class TextStylePreset(
    val id: String,
    val name: String,
    val previewLabel: String,
    val fontStyle: TextFontStyle,
    val colorHex: String,
    val bgColorHex: String,
    val pillEnabled: Boolean,
    val outlineEnabled: Boolean,
    val shadowEnabled: Boolean,
    val animation: String = "Pop"
)

data class SocialBadgeTemplate(
    val id: String,
    val label: String,
    val platform: String,      // "YT", "IG", "FB", "WA", "TG", "CREATOR"
    val bgHex: String,
    val textHex: String = "#FFFFFF",
    val defaultAnimation: StickerAnimation = StickerAnimation.PULSE
)

data class EmojiCategory(
    val id: String,
    val label: String,
    val emojis: List<String>
)

object CreativePacks {

    val textStylePresets: List<TextStylePreset> = listOf(
        TextStylePreset("yt_title", "YouTube", "TITLE", TextFontStyle.CONDENSED, "#FFFFFF", "#E50914", true, true, true, "Pop"),
        TextStylePreset("neon_cyan", "Neon", "GLOW", TextFontStyle.BOLD, "#00F5FF", "#0A1A26", true, false, true, "Glow"),
        TextStylePreset("bold_stroke", "Punch", "BOLD", TextFontStyle.BOLD, "#FFD600", "#000000", false, true, true, "Bounce"),
        TextStylePreset("story_pill", "Story", "Vlog", TextFontStyle.SANS, "#111116", "#FFFFFF", true, false, false, "Pop"),
        TextStylePreset("cinema_serif", "Cinema", "Film", TextFontStyle.SERIF, "#F5E6C8", "#121212", false, false, true, "Float"),
        TextStylePreset("fire_pop", "Fire", "HOT!", TextFontStyle.CONDENSED, "#FFFFFF", "#FF5A1F", true, true, true, "Wiggle"),
        TextStylePreset("ig_coral", "Reel", "LIVE", TextFontStyle.BOLD, "#FFFFFF", "#E1306C", true, false, true, "Pulse"),
        TextStylePreset("highlighter", "Marker", "NOTE", TextFontStyle.BOLD, "#111116", "#C6FF00", true, false, false, "Pop"),
        TextStylePreset("retro_mono", "Code", "REC●", TextFontStyle.MONO, "#00E676", "#0D1B12", true, false, true, "Blink"),
        TextStylePreset("script_vlog", "Script", "Vibe", TextFontStyle.CURSIVE, "#FFFFFF", "#3B1E54", false, true, true, "Float"),
        TextStylePreset("glass_dark", "Subtitle", "Text", TextFontStyle.SANS, "#FFFFFF", "#121218", true, false, false, "None"),
        TextStylePreset("gold_lux", "Luxury", "VIP", TextFontStyle.SERIF, "#FFD54F", "#1A1405", true, true, true, "Glow")
    )

    val textColorSwatches: List<String> = listOf(
        "#FFFFFF", "#111116", "#FF5A3D", "#FFD600", "#00F5FF",
        "#00E676", "#E1306C", "#7C4DFF", "#FFAB40", "#F5E6C8"
    )

    val textBgSwatches: List<String> = listOf(
        "#0C0C12", "#FFFFFF", "#E50914", "#E1306C",
        "#1877F2", "#25D366", "#FF5A1F", "#C6FF00"
    )

    val textAnimations: List<String> = listOf(
        "None", "Pop", "Bounce", "Pulse", "Float", "Glow", "Wiggle", "Blink"
    )

    val socialBadges: List<SocialBadgeTemplate> = listOf(
        // YouTube-inspired creator CTAs
        SocialBadgeTemplate("yt_sub", "SUBSCRIBE", "YT", "#E50914", "#FFFFFF", StickerAnimation.PULSE),
        SocialBadgeTemplate("yt_subd", "SUBSCRIBED", "YT", "#2C2C34", "#FFFFFF", StickerAnimation.POP),
        SocialBadgeTemplate("yt_bell", "BELL ON", "YT", "#D32F2F", "#FFD54F", StickerAnimation.WIGGLE),
        SocialBadgeTemplate("yt_new", "NEW VIDEO", "YT", "#FF0033", "#FFFFFF", StickerAnimation.BLINK),
        SocialBadgeTemplate("yt_shorts", "SHORTS", "YT", "#E53935", "#FFFFFF", StickerAnimation.BOUNCE),
        SocialBadgeTemplate("yt_watch", "WATCH NOW", "YT", "#1E1E24", "#FF4444", StickerAnimation.PULSE),

        // Instagram-inspired creator CTAs
        SocialBadgeTemplate("ig_follow", "FOLLOW", "IG", "#E1306C", "#FFFFFF", StickerAnimation.PULSE),
        SocialBadgeTemplate("ig_reels", "REELS", "IG", "#C13584", "#FFFFFF", StickerAnimation.FLOAT),
        SocialBadgeTemplate("ig_love", "LOVE", "IG", "#F50057", "#FFFFFF", StickerAnimation.PULSE),
        SocialBadgeTemplate("ig_save", "SAVE POST", "IG", "#833AB4", "#FFFFFF", StickerAnimation.POP),
        SocialBadgeTemplate("ig_dm", "DM ME", "IG", "#FD1D1D", "#FFFFFF", StickerAnimation.BOUNCE),
        SocialBadgeTemplate("ig_bio", "LINK IN BIO", "IG", "#405DE6", "#FFFFFF", StickerAnimation.FLOAT),

        // Facebook-inspired creator CTAs
        SocialBadgeTemplate("fb_like", "LIKE", "FB", "#1877F2", "#FFFFFF", StickerAnimation.BOUNCE),
        SocialBadgeTemplate("fb_share", "SHARE", "FB", "#1565C0", "#FFFFFF", StickerAnimation.PULSE),
        SocialBadgeTemplate("fb_comment", "COMMENT", "FB", "#1E88E5", "#FFFFFF", StickerAnimation.POP),
        SocialBadgeTemplate("fb_tag", "TAG FRIEND", "FB", "#0D47A1", "#FFFFFF", StickerAnimation.WIGGLE),
        SocialBadgeTemplate("fb_live", "LIVE NOW", "FB", "#D50000", "#FFFFFF", StickerAnimation.BLINK),

        // WhatsApp / Telegram / Universal Creator CTAs
        SocialBadgeTemplate("wa_chat", "CHAT NOW", "WA", "#25D366", "#071E10", StickerAnimation.PULSE),
        SocialBadgeTemplate("tg_join", "JOIN US", "TG", "#0088CC", "#FFFFFF", StickerAnimation.POP),
        SocialBadgeTemplate("cr_must", "MUST WATCH", "CREATOR", "#FF6D00", "#FFFFFF", StickerAnimation.WIGGLE),
        SocialBadgeTemplate("cr_thanks", "THANK YOU", "CREATOR", "#6A1B9A", "#FFFFFF", StickerAnimation.FLOAT),
        SocialBadgeTemplate("cr_give", "GIVEAWAY", "CREATOR", "#FFB300", "#111116", StickerAnimation.BOUNCE),
        SocialBadgeTemplate("cr_pin", "PINNED", "CREATOR", "#00BFA5", "#04231E", StickerAnimation.POP),
        SocialBadgeTemplate("cr_swipe", "SWIPE UP", "CREATOR", "#212128", "#FFFFFF", StickerAnimation.BOUNCE)
    )

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "trending",
            label = "Trending",
            emojis = listOf("🔥", "✨", "💯", "🚀", "⚡", "👑", "💎", "🎯", "🏆", "🎬", "📸", "🎵", "💥", "🌟", "🎉", "🙌")
        ),
        EmojiCategory(
            id = "faces",
            label = "Faces",
            emojis = listOf("😍", "😎", "😂", "🥰", "🤩", "😱", "🥺", "😭", "🤔", "😏", "🥳", "🫡", "🤭", "😇", "🤯", "😴")
        ),
        EmojiCategory(
            id = "hands",
            label = "Love & Hands",
            emojis = listOf("❤️", "💖", "💕", "💔", "👍", "👎", "👏", "🙏", "🤝", "✌️", "🫶", "💪", "☝️", "👉", "🤙", "🤟")
        ),
        EmojiCategory(
            id = "vibes",
            label = "Vibes",
            emojis = listOf("☀️", "🌙", "🌈", "🌊", "🌴", "✈️", "🚗", "☕", "🍕", "🎂", "💐", "🦋", "🐶", "⚽", "🎮", "💰")
        )
    )

    val editTemplates: List<EditTemplate> = listOf(
        EditTemplate(
            id = "beat_drop",
            title = "Beat Drop Reel",
            subtitle = "9:16 • Zoom Beat • Montage",
            aspectRatio = AspectRatioPreset.VERTICAL_9_16,
            filterId = "teal_orange",
            fx = VideoFxPreset.ZOOM_BEAT,
            speedCurve = SpeedCurvePreset.MONTAGE,
            headline = "WAIT FOR IT 🔥",
            textPresetId = "fire_pop",
            badgeId = "ig_follow",
            beatMarkersMs = listOf(1000L, 2000L, 3000L, 4000L, 5000L)
        ),
        EditTemplate(
            id = "travel_vlog",
            title = "Travel Vlog",
            subtitle = "16:9 • Cinema • Hero Curve",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            filterId = "golden",
            fx = VideoFxPreset.LIGHT_LEAK,
            speedCurve = SpeedCurvePreset.HERO,
            headline = "WANDERLUST",
            textPresetId = "cinema_serif",
            badgeId = "yt_sub",
            beatMarkersMs = listOf(1500L, 3000L, 4500L)
        ),
        EditTemplate(
            id = "aesthetic_story",
            title = "Aesthetic Story",
            subtitle = "9:16 • Grain • Soft Float",
            aspectRatio = AspectRatioPreset.VERTICAL_9_16,
            filterId = "kodak",
            fx = VideoFxPreset.FILM_GRAIN,
            speedCurve = SpeedCurvePreset.NORMAL,
            headline = "Golden Hour ✨",
            textPresetId = "script_vlog",
            badgeId = "ig_save",
            beatMarkersMs = emptyList()
        ),
        EditTemplate(
            id = "birthday_pop",
            title = "Birthday Pop",
            subtitle = "1:1 • Confetti • Neon",
            aspectRatio = AspectRatioPreset.SQUARE_1_1,
            filterId = "vivid",
            fx = VideoFxPreset.CONFETTI,
            speedCurve = SpeedCurvePreset.JUMP_CUT,
            headline = "HAPPY BIRTHDAY 🎉",
            textPresetId = "neon_cyan",
            badgeId = "ig_love",
            beatMarkersMs = listOf(1200L, 2400L, 3600L)
        ),
        EditTemplate(
            id = "yt_thumbnail",
            title = "YT Thumbnail",
            subtitle = "16:9 • Impact • High Contrast",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            filterId = "vivid",
            fx = VideoFxPreset.NONE,
            speedCurve = SpeedCurvePreset.NORMAL,
            headline = "MUST WATCH!",
            textPresetId = "yt_title",
            badgeId = "yt_new",
            beatMarkersMs = emptyList()
        ),
        EditTemplate(
            id = "retro_vhs",
            title = "Retro VHS",
            subtitle = "4:5 • VHS • Bullet Curve",
            aspectRatio = AspectRatioPreset.PORTRAIT_4_5,
            filterId = "noir",
            fx = VideoFxPreset.VHS,
            speedCurve = SpeedCurvePreset.BULLET,
            headline = "REC ● 1998",
            textPresetId = "retro_mono",
            badgeId = "cr_must",
            beatMarkersMs = listOf(800L, 1600L, 2400L, 3200L)
        )
    )
}

data class EditTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val aspectRatio: AspectRatioPreset,
    val filterId: String,
    val fx: VideoFxPreset,
    val speedCurve: SpeedCurvePreset,
    val headline: String,
    val textPresetId: String,
    val badgeId: String,
    val beatMarkersMs: List<Long>
)
