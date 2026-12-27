package com.example.ui.camera

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.MotionPhotosOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RawOn
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val IosAmber = Color(0xFFFFD60A)
val IosGlassFill = Color(0xCC16181E)
val IosGlassStrong = Color(0xE814161B)
val IosGlassBorder = Color.White.copy(alpha = 0.22f)

/**
 * Available camera controls that can appear in the 3x3 frosted glass menu
 * and can be pinned (up to 7) to the top status bar via long-press.
 */
enum class CamQuickControl(val label: String) {
    FLASH("FLASH"),
    LIVE("LIVE"),
    ASPECT("ASPECT"),
    TIMER("TIMER"),
    EXPOSURE("EXPOSURE"),
    STYLES("STYLES"),
    DEPTH("DEPTH"),
    NIGHT("NIGHT"),
    FORMAT("FORMAT"),
    LEVEL("LEVEL"),
    GRID("GRID"),
    CENTER_STAGE("FRAME")
}

val DefaultTopPinnedControls: List<CamQuickControl> = listOf(
    CamQuickControl.FLASH,
    CamQuickControl.LIVE,
    CamQuickControl.NIGHT
)

enum class PhotoCaptureFormat(val label: String) {
    HEIF("HEIF"),
    RAW("RAW")
}

val PhotographicStylePresets: List<Pair<String, String>> = listOf(
    "Standard" to "normal",
    "Rich" to "moody",
    "Vibrant" to "vivid",
    "Warm" to "warm",
    "Cool" to "cool",
    "B&W" to "bw"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosTopPinnedBar(
    pinnedControls: List<CamQuickControl>,
    flashStateLabel: String,
    flashActive: Boolean,
    liveEnabled: Boolean,
    aspectLabel: String,
    timerSec: Int,
    evVal: Float,
    styleName: String,
    depthActive: Boolean,
    nightActive: Boolean,
    format: PhotoCaptureFormat,
    resolutionMp: Int,
    levelEnabled: Boolean,
    gridEnabled: Boolean,
    autoTrackEnabled: Boolean,
    onControlTap: (CamQuickControl) -> Unit,
    onLongPressCustomize: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(36.dp))

        // Frosted pill holding pinned icons (long-press to customize up to 7!)
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = IosGlassFill,
            border = BorderStroke(0.8.dp, IosGlassBorder),
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = onLongPressCustomize
                )
                .testTag("cam_ios_top_bar")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pinnedControls.take(7).forEach { ctrl ->
                    val isActive = when (ctrl) {
                        CamQuickControl.FLASH -> flashActive
                        CamQuickControl.LIVE -> liveEnabled
                        CamQuickControl.ASPECT -> aspectLabel != "9:16"
                        CamQuickControl.TIMER -> timerSec > 0
                        CamQuickControl.EXPOSURE -> kotlin.math.abs(evVal) > 0.05f
                        CamQuickControl.STYLES -> styleName != "Standard"
                        CamQuickControl.DEPTH -> depthActive
                        CamQuickControl.NIGHT -> nightActive
                        CamQuickControl.FORMAT -> format == PhotoCaptureFormat.RAW || resolutionMp == 48
                        CamQuickControl.LEVEL -> levelEnabled
                        CamQuickControl.GRID -> gridEnabled
                        CamQuickControl.CENTER_STAGE -> autoTrackEnabled
                    }
                    val icon = controlIconFor(ctrl, flashStateLabel)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onControlTap(ctrl) }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ctrl == CamQuickControl.FORMAT) {
                            Text(
                                text = "${format.label}\n$resolutionMp",
                                color = if (isActive) IosAmber else Color.White,
                                fontSize = 8.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        } else if (ctrl == CamQuickControl.ASPECT) {
                            Text(
                                text = aspectLabel,
                                color = if (isActive) IosAmber else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (ctrl == CamQuickControl.EXPOSURE && kotlin.math.abs(evVal) > 0.05f) {
                            Text(
                                text = "${if (evVal > 0f) "+" else ""}${"%.1f".format(evVal)}",
                                color = IosAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = ctrl.label,
                                tint = if (isActive) IosAmber else Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // Clean settings gear on far right (48dp touch target around 36dp visual)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onOpenSettings)
                .testTag("cam_settings_btn"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = IosGlassFill,
                border = BorderStroke(0.8.dp, IosGlassBorder),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Tune, "Camera settings", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/**
 * 3x3 iOS 27-style frosted glass quick controls menu opened from the 4-dot button
 * right next to the Shutter button. Includes inline Format (HEIF/RAW + 12/24/48MP)
 * and Photographic Styles sub-pickers.
 */
@Composable
fun IosGlassControlsGrid(
    visible: Boolean,
    flashLabel: String,
    flashActive: Boolean,
    liveEnabled: Boolean,
    aspectLabel: String,
    timerSec: Int,
    evVal: Float,
    styleName: String,
    depthActive: Boolean,
    nightActive: Boolean,
    format: PhotoCaptureFormat,
    resolutionMp: Int,
    onFlashClick: () -> Unit,
    onLiveToggle: () -> Unit,
    onAspectCycle: () -> Unit,
    onTimerCycle: () -> Unit,
    onExposureToggle: () -> Unit,
    onSelectStyle: (String, String) -> Unit,
    onDepthToggle: () -> Unit,
    onNightToggle: () -> Unit,
    onFormatChange: (PhotoCaptureFormat) -> Unit,
    onResolutionChange: (Int) -> Unit,
    onOpenCustomizeTopBar: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subPage by remember { mutableStateOf("GRID") } // GRID | FORMAT | STYLES

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = IosGlassStrong,
            border = BorderStroke(1.dp, IosGlassBorder),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("cam_ios_controls_menu")
        ) {
            when (subPage) {
                "FORMAT" -> Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { subPage = "GRID" }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                        }
                        Text("Format & Resolution", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("FORMAT", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PhotoCaptureFormat.entries.forEach { fmt ->
                                val sel = format == fmt
                                Text(
                                    text = if (sel) "• ${fmt.label}" else fmt.label,
                                    color = if (sel) IosAmber else Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onFormatChange(fmt) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("RESOLUTION", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(12, 24, 48).forEach { mp ->
                                val sel = resolutionMp == mp
                                Text(
                                    text = if (sel) "• ${mp}MP" else "${mp}MP",
                                    color = if (sel) IosAmber else Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onResolutionChange(mp) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Note: Saves high-quality JPEG with selected profile. True DNG RAW & 48MP output depend on device sensor support.",
                        color = Color.White.copy(alpha = 0.56f),
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 15.sp
                    )
                }

                "STYLES" -> Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { subPage = "GRID" }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                        }
                        Text("Photographic Styles", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PhotographicStylePresets) { (name, filterId) ->
                            val sel = styleName == name
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (sel) IosAmber.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, if (sel) IosAmber else Color.White.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectStyle(name, filterId) }
                            ) {
                                Text(
                                    name,
                                    color = if (sel) IosAmber else Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                else -> Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Drag / handle pill
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color.White.copy(alpha = 0.3f))
                            .clickable(onClick = onDismiss)
                    )
                    // Row 1: Flash, Live, Aspect
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        IosMenuTile(controlIconFor(CamQuickControl.FLASH, flashLabel), "FLASH", flashActive, onFlashClick)
                        IosMenuTile(Icons.Rounded.MotionPhotosOn, "LIVE", liveEnabled, onLiveToggle)
                        IosMenuTile(Icons.Rounded.AspectRatio, aspectLabel, aspectLabel != "9:16", onAspectCycle)
                    }
                    // Row 2: Timer, Exposure, Styles
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        IosMenuTile(Icons.Rounded.Timer, if (timerSec > 0) "${timerSec}S" else "TIMER", timerSec > 0, onTimerCycle)
                        IosMenuTile(
                            Icons.Rounded.Exposure,
                            if (kotlin.math.abs(evVal) > 0.05f) "${if (evVal > 0f) "+" else ""}${"%.1f".format(evVal)}" else "EXPOSURE",
                            kotlin.math.abs(evVal) > 0.05f,
                            onExposureToggle
                        )
                        IosMenuTile(Icons.Rounded.Palette, styleName.uppercase(), styleName != "Standard") {
                            subPage = "STYLES"
                        }
                    }
                    // Row 3: Depth, Night Mode, Format
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        IosMenuTile(Icons.Rounded.BlurOn, "DEPTH", depthActive, onDepthToggle)
                        IosMenuTile(Icons.Rounded.NightsStay, "NIGHT MODE", nightActive, onNightToggle)
                        IosMenuTile(
                            if (format == PhotoCaptureFormat.RAW) Icons.Rounded.RawOn else Icons.Rounded.HdrOn,
                            "${format.label} $resolutionMp",
                            format == PhotoCaptureFormat.RAW || resolutionMp == 48
                        ) {
                            subPage = "FORMAT"
                        }
                    }
                    // Subtle customize top-bar link
                    Text(
                        text = "Customize Top Bar Controls (up to 7)",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onDismiss()
                                onOpenCustomizeTopBar()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "Live / Format / Depth apply software capture profiles on JPEG.",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun IosMenuTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (active) IosAmber.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.1f))
                .border(1.dp, if (active) IosAmber else Color.White.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) IosAmber else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            color = if (active) IosAmber else Color.White.copy(alpha = 0.88f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Long-press top bar editor allowing users to pin up to 7 favorite controls
 * (matching the iOS 27 Camera video).
 */
@Composable
fun IosTopBarCustomizer(
    visible: Boolean,
    pinned: List<CamQuickControl>,
    onTogglePin: (CamQuickControl) -> Unit,
    onResetDefaults: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = IosGlassStrong,
            border = BorderStroke(1.dp, IosGlassBorder),
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("cam_ios_top_customizer")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ADD PHOTO CONTROLS (${pinned.size}/7)",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(onClick = onDone)
                    ) {
                        Text(
                            "Done",
                            color = Color.Black,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                val rows = CamQuickControl.entries.chunked(4)
                rows.forEach { chunk ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        chunk.forEach { ctrl ->
                            val isPinned = ctrl in pinned
                            Column(
                                modifier = Modifier
                                    .width(68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onTogglePin(ctrl) }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(if (isPinned) IosAmber.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, if (isPinned) IosAmber else Color.White.copy(alpha = 0.16f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = controlIconFor(ctrl, "OFF"),
                                        contentDescription = ctrl.label,
                                        tint = if (isPinned) IosAmber else Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    ctrl.label,
                                    color = if (isPinned) IosAmber else Color.White.copy(alpha = 0.72f),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Reset to Essentials",
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onResetDefaults)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * 4-dot frosted grid trigger right beside the Shutter button — glows amber-white
 * whenever any extra camera option is active (just like iOS 27 Camera!).
 */
@Composable
fun IosGridMenuButton(
    hasActiveFeature: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .then(
                if (hasActiveFeature) {
                    Modifier.shadow(14.dp, CircleShape, ambientColor = IosAmber, spotColor = IosAmber)
                } else Modifier
            )
            .clip(CircleShape)
            .background(
                when {
                    isOpen -> Brush.radialGradient(listOf(Color.White.copy(alpha = 0.3f), Color.White.copy(alpha = 0.16f)))
                    hasActiveFeature -> Brush.radialGradient(listOf(IosAmber.copy(alpha = 0.38f), Color.Black.copy(alpha = 0.55f)))
                    else -> Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.45f)))
                }
            )
            .border(
                width = if (hasActiveFeature) 1.5.dp else 1.dp,
                color = if (hasActiveFeature) IosAmber else Color.White.copy(alpha = 0.3f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag("cam_ios_grid_btn"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = "Camera quick controls menu",
            tint = if (hasActiveFeature) IosAmber else Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun controlIconFor(ctrl: CamQuickControl, flashStateLabel: String): ImageVector = when (ctrl) {
    CamQuickControl.FLASH -> when {
        flashStateLabel.contains("ON", true) || flashStateLabel.contains("TORCH", true) -> Icons.Rounded.FlashOn
        flashStateLabel.contains("AUTO", true) -> Icons.Rounded.FlashAuto
        else -> Icons.Rounded.FlashOff
    }
    CamQuickControl.LIVE -> Icons.Rounded.MotionPhotosOn
    CamQuickControl.ASPECT -> Icons.Rounded.AspectRatio
    CamQuickControl.TIMER -> Icons.Rounded.Timer
    CamQuickControl.EXPOSURE -> Icons.Rounded.Exposure
    CamQuickControl.STYLES -> Icons.Rounded.Palette
    CamQuickControl.DEPTH -> Icons.Rounded.BlurOn
    CamQuickControl.NIGHT -> Icons.Rounded.NightsStay
    CamQuickControl.FORMAT -> Icons.Rounded.HdrOn
    CamQuickControl.LEVEL -> Icons.Rounded.Straighten
    CamQuickControl.GRID -> Icons.Rounded.GridOn
    CamQuickControl.CENTER_STAGE -> Icons.Rounded.CenterFocusStrong
}
