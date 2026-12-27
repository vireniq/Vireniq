package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.ModeComment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.example.data.CustomFontManager
import com.example.data.ImportedFont
import com.example.data.CreativePacks
import com.example.data.SocialBadgeTemplate
import com.example.data.StickerAnimation
import com.example.data.StickerKind
import com.example.data.StickerOverlay
import com.example.data.TextFontStyle
import com.example.data.TextOverlay
import com.example.data.TextStylePreset
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun parseColorSafe(hex: String, fallback: Color = Color.White): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}

private fun fontStyleToCompose(style: TextFontStyle): Pair<FontFamily, FontWeight> = when (style) {
    TextFontStyle.SANS -> FontFamily.SansSerif to FontWeight.Medium
    TextFontStyle.BOLD -> FontFamily.SansSerif to FontWeight.ExtraBold
    TextFontStyle.SERIF -> FontFamily.Serif to FontWeight.Bold
    TextFontStyle.MONO -> FontFamily.Monospace to FontWeight.Bold
    TextFontStyle.CURSIVE -> FontFamily.Cursive to FontWeight.Bold
    TextFontStyle.CONDENSED -> FontFamily.SansSerif to FontWeight.Black
}

private fun badgeIconFor(label: String, platform: String): ImageVector = when {
    label.contains("BELL", ignoreCase = true) -> Icons.Rounded.NotificationsActive
    label.contains("SUBSCRIBED", ignoreCase = true) -> Icons.Rounded.CheckCircle
    label.contains("SUBSCRIBE", ignoreCase = true) -> Icons.Rounded.SmartDisplay
    label.contains("LIKE", ignoreCase = true) -> Icons.Rounded.ThumbUp
    label.contains("LOVE", ignoreCase = true) -> Icons.Rounded.Favorite
    label.contains("SHARE", ignoreCase = true) -> Icons.Rounded.Share
    label.contains("COMMENT", ignoreCase = true) -> Icons.Rounded.ModeComment
    label.contains("FOLLOW", ignoreCase = true) -> Icons.Rounded.PersonAdd
    label.contains("SAVE", ignoreCase = true) -> Icons.Rounded.Bookmark
    label.contains("LIVE", ignoreCase = true) -> Icons.Rounded.LiveTv
    label.contains("CHAT", ignoreCase = true) -> Icons.Rounded.Chat
    label.contains("DM", ignoreCase = true) || label.contains("JOIN", ignoreCase = true) -> Icons.Rounded.Send
    label.contains("GIVEAWAY", ignoreCase = true) -> Icons.Rounded.CardGiftcard
    label.contains("PIN", ignoreCase = true) -> Icons.Rounded.PushPin
    platform == "YT" -> Icons.Rounded.PlayArrow
    else -> Icons.Rounded.AutoAwesome
}

@Composable
private fun rememberAnimFactors(animName: String): Triple<Float, Float, Float> {
    // returns Triple(scaleMul, rotationDelta, offsetYDp)
    val inf = rememberInfiniteTransition(label = "overlay_$animName")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (animName.uppercase()) {
                    "SPIN" -> 2600
                    "BOUNCE", "WIGGLE", "POP" -> 900
                    "BLINK" -> 700
                    else -> 1250
                },
                easing = if (animName.uppercase() == "SPIN") LinearEasing else FastOutSlowInEasing
            ),
            repeatMode = if (animName.uppercase() == "SPIN") RepeatMode.Restart else RepeatMode.Reverse
        ),
        label = "phase"
    )
    return when (animName.uppercase()) {
        "PULSE", "GLOW" -> Triple(1f + phase * 0.14f, 0f, 0f)
        "BOUNCE" -> Triple(1f + phase * 0.05f, 0f, -phase * 10f)
        "FLOAT" -> Triple(1f, 0f, (phase - 0.5f) * 14f)
        "WIGGLE" -> Triple(1f, (phase - 0.5f) * 14f, 0f)
        "POP" -> Triple(0.92f + phase * 0.2f, 0f, 0f)
        "SPIN" -> Triple(1f, phase * 360f, 0f)
        else -> Triple(1f, 0f, 0f)
    }
}

@Composable
private fun rememberBlinkAlpha(animName: String): Float {
    if (!animName.equals("BLINK", ignoreCase = true)) return 1f
    val inf = rememberInfiniteTransition(label = "blink")
    val a by inf.animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "alpha"
    )
    return a
}

@Composable
private fun rememberMotionTrackPhase(enabled: Boolean): Float {
    if (!enabled) return 0f
    val inf = rememberInfiniteTransition(label = "motion_track")
    val p by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "mt_phase"
    )
    return p
}

@Composable
fun AnimatedStickerStageItem(
    sticker: StickerOverlay,
    selected: Boolean,
    stageW: Float,
    stageH: Float,
    onSelect: () -> Unit,
    onUpdate: ((StickerOverlay) -> StickerOverlay) -> Unit
) {
    val (scaleAnim, rotAnim, yAnim) = rememberAnimFactors(sticker.animation.name)
    val blinkAlpha = rememberBlinkAlpha(sticker.animation.name)
    val trackPhase = rememberMotionTrackPhase(sticker.motionTrackEnabled)
    val trackDx = if (sticker.motionTrackEnabled) sin(trackPhase * 2f * Math.PI.toFloat()) * stageW * 0.045f else 0f
    val trackDy = if (sticker.motionTrackEnabled) cos(trackPhase * 2f * Math.PI.toFloat() * 1.5f) * stageH * 0.025f else 0f
    val isBadge = sticker.kind == StickerKind.SOCIAL_BADGE
    val xOff = (sticker.posX * stageW + trackDx - if (isBadge) 70f else 30f).roundToInt()
    val yOff = (sticker.posY * stageH + trackDy - if (isBadge) 22f else 30f).roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(xOff, yOff) }
            .graphicsLayer {
                scaleX = sticker.scale * scaleAnim
                scaleY = sticker.scale * scaleAnim
                rotationZ = sticker.rotationDeg + rotAnim
                translationY = yAnim
                alpha = (sticker.opacity * blinkAlpha).coerceIn(0f, 1f)
            }
            .pointerInput(sticker.id, stageW, stageH) {
                detectTransformGestures { _, pan, zoom, rotate ->
                    onSelect()
                    onUpdate { cur ->
                        cur.copy(
                            posX = (cur.posX + pan.x / stageW).coerceIn(0.06f, 0.94f),
                            posY = (cur.posY + pan.y / stageH).coerceIn(0.06f, 0.94f),
                            scale = (cur.scale * zoom).coerceIn(0.45f, 2.8f),
                            rotationDeg = cur.rotationDeg + rotate
                        )
                    }
                }
            }
            .clickable { onSelect() }
            .then(
                if (selected) Modifier.border(1.5.dp, Color(0xFF00F5FF), RoundedCornerShape(99.dp))
                else Modifier
            )
    ) {
        if (isBadge) {
            val bg = parseColorSafe(sticker.badgeBgHex, Color(0xFFE50914))
            val fg = parseColorSafe(sticker.badgeTextHex, Color.White)
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = bg,
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.7f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = badgeIconFor(sticker.emoji, sticker.badgePlatform),
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = sticker.emoji,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = fg
                    )
                }
            }
        } else {
            Text(
                text = sticker.emoji,
                fontSize = 38.sp,
                modifier = Modifier.padding(4.dp)
            )
        }
    }
}

@Composable
fun AnimatedTextStageItem(
    overlay: TextOverlay,
    selected: Boolean,
    stageW: Float,
    stageH: Float,
    onSelect: () -> Unit,
    onUpdate: ((TextOverlay) -> TextOverlay) -> Unit
) {
    val (scaleAnim, rotAnim, yAnim) = rememberAnimFactors(overlay.animation)
    val blinkAlpha = rememberBlinkAlpha(overlay.animation)
    val trackPhase = rememberMotionTrackPhase(overlay.motionTrackEnabled)
    val trackDx = if (overlay.motionTrackEnabled) sin(trackPhase * 2f * Math.PI.toFloat()) * stageW * 0.045f else 0f
    val trackDy = if (overlay.motionTrackEnabled) cos(trackPhase * 2f * Math.PI.toFloat() * 1.5f) * stageH * 0.025f else 0f
    val (baseFamily, weight) = fontStyleToCompose(overlay.fontStyle)
    val customFam = remember(overlay.customFontPath) { CustomFontManager.resolveFontFamily(overlay.customFontPath) }
    val family = customFam ?: baseFamily
    val textColor = parseColorSafe(overlay.colorHex, Color.White)
    val bgColor = parseColorSafe(overlay.bgColorHex, Color.Black)
    val borderColor = parseColorSafe(overlay.borderColorHex, Color.Black)
    val shadowColor = parseColorSafe(overlay.shadowColorHex, Color.Black)
    val glowColor = parseColorSafe(overlay.glowColorHex, textColor)
    val glowActive = overlay.glowIntensity > 0.05f || overlay.animation.equals("Glow", ignoreCase = true)
    val labelShape = when (overlay.labelShape.uppercase()) {
        "SHARP" -> RoundedCornerShape(2.dp)
        "PILL" -> RoundedCornerShape(99.dp)
        else -> RoundedCornerShape(10.dp)
    }

    Surface(
        modifier = Modifier
            .offset {
                IntOffset(
                    ((overlay.posX - 0.24f) * stageW + trackDx).roundToInt(),
                    ((overlay.posY - 0.06f) * stageH + trackDy).roundToInt()
                )
            }
            .graphicsLayer {
                scaleX = overlay.scale * scaleAnim
                scaleY = overlay.scale * scaleAnim
                rotationZ = overlay.rotationDeg + rotAnim
                translationY = yAnim
                alpha = (overlay.opacity * blinkAlpha).coerceIn(0f, 1f)
            }
            .pointerInput(overlay.id, stageW, stageH) {
                detectTransformGestures { _, pan, zoom, rotate ->
                    onSelect()
                    onUpdate { cur ->
                        cur.copy(
                            posX = (cur.posX + pan.x / stageW).coerceIn(0.08f, 0.92f),
                            posY = (cur.posY + pan.y / stageH).coerceIn(0.08f, 0.92f),
                            scale = (cur.scale * zoom).coerceIn(0.55f, 2.8f),
                            rotationDeg = cur.rotationDeg + rotate
                        )
                    }
                }
            }
            .clickable { onSelect() },
        shape = labelShape,
        color = if (overlay.pillEnabled && overlay.labelShape.uppercase() != "NONE") bgColor.copy(alpha = 0.88f) else Color.Transparent,
        border = when {
            selected -> BorderStroke(1.5.dp, Color(0xFF00F5FF))
            overlay.borderWidthDp > 0.4f -> BorderStroke(overlay.borderWidthDp.dp, borderColor)
            overlay.outlineEnabled && overlay.pillEnabled -> BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
            else -> null
        }
    ) {
        Text(
            text = overlay.text,
            color = textColor,
            style = TextStyle(
                fontFamily = family,
                fontWeight = weight,
                fontSize = (overlay.fontSizeSp * 0.78f).coerceIn(13f, 34f).sp,
                letterSpacing = if (overlay.fontStyle == TextFontStyle.CONDENSED) 1.2.sp else 0.sp,
                shadow = when {
                    glowActive -> Shadow(
                        color = glowColor.copy(alpha = (0.55f + overlay.glowIntensity * 0.45f).coerceIn(0f, 1f)),
                        offset = Offset.Zero,
                        blurRadius = (14f + overlay.glowIntensity * 20f).coerceIn(10f, 34f)
                    )
                    overlay.shadowEnabled || overlay.outlineEnabled -> Shadow(
                        color = shadowColor.copy(alpha = 0.9f),
                        offset = Offset(overlay.shadowOffsetX, overlay.shadowOffsetY),
                        blurRadius = if (overlay.outlineEnabled && overlay.shadowBlur < 4f) 6f else overlay.shadowBlur.coerceAtLeast(1f)
                    )
                    else -> null
                }
            ),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun StickerPickerPanel(
    stickers: List<StickerOverlay>,
    selectedStickerId: String?,
    onSelectSticker: (String?) -> Unit,
    onAddSticker: (StickerOverlay) -> Unit,
    onUpdateSticker: (String, (StickerOverlay) -> StickerOverlay) -> Unit,
    onRemoveSticker: (String) -> Unit
) {
    var activeCategory by remember { mutableStateOf("social") }
    val selected = stickers.firstOrNull { it.id == selectedStickerId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Category chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = activeCategory == "social",
                    onClick = { activeCategory = "social" },
                    label = { Text("Social CTA") },
                    modifier = Modifier.testTag("sticker_cat_social")
                )
            }
            items(CreativePacks.emojiCategories) { cat ->
                FilterChip(
                    selected = activeCategory == cat.id,
                    onClick = { activeCategory = cat.id },
                    label = { Text(cat.label) }
                )
            }
        }

        // Picker strip
        if (activeCategory == "social") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CreativePacks.socialBadges, key = { it.id }) { tpl ->
                    SocialBadgePreviewChip(tpl) {
                        val item = StickerOverlay(
                            emoji = tpl.label,
                            kind = StickerKind.SOCIAL_BADGE,
                            badgeBgHex = tpl.bgHex,
                            badgeTextHex = tpl.textHex,
                            badgePlatform = tpl.platform,
                            animation = tpl.defaultAnimation
                        )
                        onAddSticker(item)
                        onSelectSticker(item.id)
                    }
                }
            }
        } else {
            val cat = CreativePacks.emojiCategories.firstOrNull { it.id == activeCategory }
                ?: CreativePacks.emojiCategories.first()
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cat.emojis) { em ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val item = StickerOverlay(
                                    emoji = em,
                                    kind = StickerKind.EMOJI,
                                    animation = StickerAnimation.POP
                                )
                                onAddSticker(item)
                                onSelectSticker(item.id)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(em, fontSize = 24.sp)
                        }
                    }
                }
            }
        }

        // Active stickers strip
        if (stickers.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(stickers, key = { it.id }) { st ->
                    FilterChip(
                        selected = st.id == selectedStickerId,
                        onClick = { onSelectSticker(st.id) },
                        label = { Text(if (st.kind == StickerKind.SOCIAL_BADGE) st.emoji else "${st.emoji} Sticker") },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove sticker",
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(18.dp)
                                    .clickable {
                                        onRemoveSticker(st.id)
                                        if (selectedStickerId == st.id) onSelectSticker(null)
                                    }
                            )
                        }
                    )
                }
            }
        }

        // Selected sticker animation & transform controls
        if (selected != null) {
            Text("Animation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(StickerAnimation.entries) { anim ->
                    FilterChip(
                        selected = selected.animation == anim,
                        onClick = { onUpdateSticker(selected.id) { it.copy(animation = anim) } },
                        label = { Text(anim.label) }
                    )
                }
            }
            StudioSliderRow(
                label = "Size",
                value = selected.scale,
                valueRange = 0.5f..2.4f,
                valueLabel = "%.1f×".format(selected.scale),
                onValueChange = { v -> onUpdateSticker(selected.id) { it.copy(scale = v) } }
            )
            FilterChip(
                selected = selected.motionTrackEnabled,
                onClick = { onUpdateSticker(selected.id) { it.copy(motionTrackEnabled = !it.motionTrackEnabled) } },
                label = { Text(if (selected.motionTrackEnabled) "Motion Track ON" else "Motion Track Subject") },
                modifier = Modifier.testTag("sticker_motion_track_chip")
            )
            StudioSliderRow(
                label = "Rotate",
                value = selected.rotationDeg,
                valueRange = -45f..45f,
                valueLabel = "${selected.rotationDeg.roundToInt()}°",
                onValueChange = { v -> onUpdateSticker(selected.id) { it.copy(rotationDeg = v) } }
            )
        }
    }
}

@Composable
private fun SocialBadgePreviewChip(tpl: SocialBadgeTemplate, onClick: () -> Unit) {
    val bg = parseColorSafe(tpl.bgHex, Color(0xFFE50914))
    val fg = parseColorSafe(tpl.textHex, Color.White)
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = bg,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = badgeIconFor(tpl.label, tpl.platform),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = tpl.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                ),
                color = fg
            )
        }
    }
}

@Composable
fun TextStylePickerPanel(
    overlays: List<TextOverlay>,
    selectedTextId: String?,
    onSelectText: (String?) -> Unit,
    onAddText: (TextOverlay) -> Unit,
    onUpdateText: (String, (TextOverlay) -> TextOverlay) -> Unit,
    onRemoveText: (String) -> Unit,
    showAutoCaption: Boolean = false,
    aiLoading: Boolean = false,
    onAutoCaptionClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var draftText by remember { mutableStateOf("") }
    var activePreset by remember { mutableStateOf(CreativePacks.textStylePresets.first()) }
    var importedFonts by remember { mutableStateOf(CustomFontManager.listFonts(context)) }
    val selected = overlays.firstOrNull { it.id == selectedTextId }

    val fontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            CustomFontManager.importFont(context, uri)
                .onSuccess { imported ->
                    importedFonts = CustomFontManager.listFonts(context)
                    selected?.let { cur ->
                        onUpdateText(cur.id) { it.copy(customFontPath = imported.path) }
                    }
                    Toast.makeText(context, "Imported font: ${imported.name}", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    Toast.makeText(context, "Font import failed (pick a .ttf or .otf file)", Toast.LENGTH_SHORT).show()
                }
        }
    }

    fun applyPreset(preset: TextStylePreset) {
        activePreset = preset
        val target = selected
        if (target != null) {
            onUpdateText(target.id) { cur ->
                cur.copy(
                    fontStyle = preset.fontStyle,
                    colorHex = preset.colorHex,
                    bgColorHex = preset.bgColorHex,
                    pillEnabled = preset.pillEnabled,
                    outlineEnabled = preset.outlineEnabled,
                    shadowEnabled = preset.shadowEnabled,
                    animation = preset.animation
                )
            }
        }
    }

    val panelInk = Color.White
    val panelMuted = Color.White.copy(alpha = 0.68f)
    val chipBg = Color(0xFF20232C)
    val chipBorder = Color.White.copy(alpha = 0.14f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14161C))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                placeholder = {
                    Text(
                        "Type title, quote, or caption...",
                        color = Color.White.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = chipBg,
                    unfocusedContainerColor = chipBg,
                    focusedBorderColor = Color.White.copy(alpha = 0.72f),
                    unfocusedBorderColor = chipBorder,
                    cursorColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("styled_text_input")
            )
            androidx.compose.material3.Button(
                onClick = {
                    if (draftText.isNotBlank()) {
                        val ov = TextOverlay(
                            text = draftText.trim(),
                            colorHex = activePreset.colorHex,
                            bgColorHex = activePreset.bgColorHex,
                            pillEnabled = activePreset.pillEnabled,
                            fontStyle = activePreset.fontStyle,
                            outlineEnabled = activePreset.outlineEnabled,
                            shadowEnabled = activePreset.shadowEnabled,
                            animation = activePreset.animation
                        )
                        onAddText(ov)
                        onSelectText(ov.id)
                        draftText = ""
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0E0F13)
                ),
                modifier = Modifier.testTag("styled_text_add_btn")
            ) {
                Text("Add", fontWeight = FontWeight.Bold)
            }
        }

        // One-tap Text Style Presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "TEXT STYLES",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = panelMuted
            )
            if (showAutoCaption) {
                AiBadgeChip(
                    label = "Auto Captions",
                    loading = aiLoading,
                    onClick = onAutoCaptionClick
                )
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(CreativePacks.textStylePresets, key = { it.id }) { preset ->
                val (fam, wt) = fontStyleToCompose(preset.fontStyle)
                val isSel = activePreset.id == preset.id
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (preset.pillEnabled) parseColorSafe(preset.bgColorHex, Color(0xFF1F222B)) else Color(0xFF20232C),
                    border = BorderStroke(
                        width = if (isSel) 2.dp else 1.dp,
                        color = if (isSel) Color.White else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { applyPreset(preset) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = preset.previewLabel,
                            color = parseColorSafe(preset.colorHex, Color.White),
                            style = TextStyle(fontFamily = fam, fontWeight = wt, fontSize = 15.sp)
                        )
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Active text chips
        if (overlays.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(overlays, key = { it.id }) { ov ->
                    val isSel = ov.id == selectedTextId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) Color.White else chipBg,
                        border = BorderStroke(1.dp, if (isSel) Color.White else chipBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectText(ov.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                ov.text.take(18),
                                color = if (isSel) Color(0xFF0E0F13) else panelInk,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove text",
                                tint = if (isSel) Color(0xFF0E0F13).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.68f),
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        onRemoveText(ov.id)
                                        if (selectedTextId == ov.id) onSelectText(null)
                                    }
                            )
                        }
                    }
                }
            }
        }

        // Detailed controls for selected text
        if (selected != null) {
            Text(
                "FONT & STYLE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = panelMuted
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TextFontStyle.entries) { fs ->
                    val isSel = selected.customFontPath == null && selected.fontStyle == fs
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) Color.White else chipBg,
                        border = BorderStroke(1.dp, if (isSel) Color.White else chipBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateText(selected.id) { it.copy(fontStyle = fs, customFontPath = null) } }
                    ) {
                        Text(
                            fs.label,
                            color = if (isSel) Color(0xFF0E0F13) else panelInk,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                items(importedFonts, key = { it.path }) { imp: ImportedFont ->
                    val isSel = selected.customFontPath == imp.path
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) Color.White else chipBg,
                        border = BorderStroke(1.dp, if (isSel) Color.White else chipBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateText(selected.id) { it.copy(customFontPath = imp.path) } }
                    ) {
                        Text(
                            imp.name,
                            color = if (isSel) Color(0xFF0E0F13) else panelInk,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = chipBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { fontPicker.launch(arrayOf("font/*", "application/octet-stream")) }
                            .testTag("import_font_btn")
                    ) {
                        Text(
                            "+ Import Font",
                            color = panelInk,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Triple("Box", selected.pillEnabled) { onUpdateText(selected.id) { it.copy(pillEnabled = !it.pillEnabled) } },
                    Triple("Outline", selected.outlineEnabled) { onUpdateText(selected.id) { it.copy(outlineEnabled = !it.outlineEnabled) } },
                    Triple("Shadow", selected.shadowEnabled) { onUpdateText(selected.id) { it.copy(shadowEnabled = !it.shadowEnabled) } }
                ).forEach { (label, active, action) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) Color.White else chipBg,
                        border = BorderStroke(1.dp, if (active) Color.White else chipBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = action)
                    ) {
                        Text(
                            label,
                            color = if (active) Color(0xFF0E0F13) else panelInk,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected.motionTrackEnabled) Color(0xFFFF3B5C) else chipBg,
                    border = BorderStroke(1.dp, if (selected.motionTrackEnabled) Color(0xFFFF3B5C) else chipBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onUpdateText(selected.id) { it.copy(motionTrackEnabled = !it.motionTrackEnabled) } }
                        .testTag("text_motion_track_chip")
                ) {
                    Text(
                        if (selected.motionTrackEnabled) "Track ON" else "Motion Track",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected.motionTrackEnabled) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            var styleTab by remember { mutableStateOf("TEXT") }
            val styleTabs = listOf("TEXT", "BORDER", "SHADOW", "GLOW", "LABEL", "OPACITY")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(styleTabs) { tab ->
                    val isSel = styleTab == tab
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isSel) Color.White else chipBg,
                        border = BorderStroke(1.dp, if (isSel) Color.White else chipBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { styleTab = tab }
                    ) {
                        Text(
                            tab,
                            color = if (isSel) Color(0xFF0E0F13) else panelMuted,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            when (styleTab) {
                "TEXT" -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CreativePacks.textColorSwatches) { hex ->
                            val c = parseColorSafe(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        if (selected.colorHex.equals(hex, true)) 2.5.dp else 1.dp,
                                        if (selected.colorHex.equals(hex, true)) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                        CircleShape
                                    )
                                    .clickable { onUpdateText(selected.id) { it.copy(colorHex = hex) } }
                            )
                        }
                    }
                    StudioSliderRow(
                        label = "Size",
                        value = selected.scale,
                        valueRange = 0.6f..2.2f,
                        valueLabel = "%.1f×".format(selected.scale),
                        onValueChange = { v -> onUpdateText(selected.id) { it.copy(scale = v) } }
                    )
                }
                "BORDER" -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CreativePacks.textColorSwatches) { hex ->
                            val c = parseColorSafe(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        if (selected.borderColorHex.equals(hex, true)) 2.5.dp else 1.dp,
                                        if (selected.borderColorHex.equals(hex, true)) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                        CircleShape
                                    )
                                    .clickable { onUpdateText(selected.id) { it.copy(borderColorHex = hex, borderWidthDp = maxOf(it.borderWidthDp, 1.5f)) } }
                            )
                        }
                    }
                    StudioSliderRow(
                        label = "Border Width",
                        value = selected.borderWidthDp,
                        valueRange = 0f..5f,
                        valueLabel = "%.1f dp".format(selected.borderWidthDp),
                        onValueChange = { v -> onUpdateText(selected.id) { it.copy(borderWidthDp = v) } }
                    )
                }
                "SHADOW" -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CreativePacks.textColorSwatches) { hex ->
                            val c = parseColorSafe(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        if (selected.shadowColorHex.equals(hex, true)) 2.5.dp else 1.dp,
                                        if (selected.shadowColorHex.equals(hex, true)) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                        CircleShape
                                    )
                                    .clickable { onUpdateText(selected.id) { it.copy(shadowColorHex = hex, shadowEnabled = true) } }
                            )
                        }
                    }
                    StudioSliderRow(
                        label = "Offset X",
                        value = selected.shadowOffsetX,
                        valueRange = -12f..12f,
                        valueLabel = "${selected.shadowOffsetX.roundToInt()}",
                        onValueChange = { v -> onUpdateText(selected.id) { it.copy(shadowOffsetX = v, shadowEnabled = true) } }
                    )
                    StudioSliderRow(
                        label = "Offset Y",
                        value = selected.shadowOffsetY,
                        valueRange = -12f..12f,
                        valueLabel = "${selected.shadowOffsetY.roundToInt()}",
                        onValueChange = { v -> onUpdateText(selected.id) { it.copy(shadowOffsetY = v, shadowEnabled = true) } }
                    )
                    StudioSliderRow(
                        label = "Blur",
                        value = selected.shadowBlur,
                        valueRange = 0f..24f,
                        valueLabel = "${selected.shadowBlur.roundToInt()}",
                        onValueChange = { v -> onUpdateText(selected.id) { it.copy(shadowBlur = v, shadowEnabled = true) } }
                    )
                }
                "GLOW" -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CreativePacks.textColorSwatches) { hex ->
                            val c = parseColorSafe(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        if (selected.glowColorHex.equals(hex, true)) 2.5.dp else 1.dp,
                                        if (selected.glowColorHex.equals(hex, true)) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                        CircleShape
                                    )
                                    .clickable { onUpdateText(selected.id) { it.copy(glowColorHex = hex, glowIntensity = maxOf(it.glowIntensity, 0.55f)) } }
                            )
                        }
                    }
                    StudioSliderRow(
                        label = "Glow Intensity",
                        value = selected.glowIntensity,
                        valueRange = 0f..1f,
                        valueLabel = "${(selected.glowIntensity * 100).roundToInt()}%",
                        onValueChange = { v -> onUpdateText(selected.id) { it.copy(glowIntensity = v) } }
                    )
                }
                "LABEL" -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("NONE", "SHARP", "ROUNDED", "PILL")) { shapeName ->
                            val isSel = selected.labelShape.equals(shapeName, true)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) Color.White else chipBg,
                                border = BorderStroke(1.dp, if (isSel) Color.White else chipBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onUpdateText(selected.id) {
                                            it.copy(labelShape = shapeName, pillEnabled = shapeName != "NONE")
                                        }
                                    }
                            ) {
                                Text(
                                    shapeName.lowercase().replaceFirstChar { ch -> ch.uppercase() },
                                    color = if (isSel) Color(0xFF0E0F13) else panelInk,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CreativePacks.textBgSwatches) { hex ->
                            val c = parseColorSafe(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(c)
                                    .border(
                                        if (selected.bgColorHex.equals(hex, true)) 2.5.dp else 1.dp,
                                        if (selected.bgColorHex.equals(hex, true)) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                        RoundedCornerShape(7.dp)
                                    )
                                    .clickable { onUpdateText(selected.id) { it.copy(bgColorHex = hex, pillEnabled = true, labelShape = if (it.labelShape == "NONE") "ROUNDED" else it.labelShape) } }
                            )
                        }
                    }
                }
                "OPACITY" -> {
                    StudioSliderRow(
                        label = "Opacity",
                        value = selected.opacity,
                        valueRange = 0.15f..1f,
                        valueLabel = "${(selected.opacity * 100).roundToInt()}%",
                        onValueChange = { v -> onUpdateText(selected.id) { it.copy(opacity = v) } }
                    )
                    StudioSliderRow(
                        label = "Rotate",
                        value = selected.rotationDeg,
                        valueRange = -45f..45f,
                        valueLabel = "${selected.rotationDeg.roundToInt()}°",
                        onValueChange = { v -> onUpdateText(selected.id) { it.copy(rotationDeg = v) } }
                    )
                }
            }

            Text(
                "ANIMATION",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = panelMuted
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CreativePacks.textAnimations) { anim ->
                    val isSel = selected.animation.equals(anim, true)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) Color.White else chipBg,
                        border = BorderStroke(1.dp, if (isSel) Color.White else chipBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateText(selected.id) { it.copy(animation = anim) } }
                    ) {
                        Text(
                            anim,
                            color = if (isSel) Color(0xFF0E0F13) else panelInk,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}
