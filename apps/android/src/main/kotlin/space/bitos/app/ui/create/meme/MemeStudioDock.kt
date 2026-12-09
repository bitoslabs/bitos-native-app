package space.bitos.app.ui.create.meme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.bitos.app.ui.theme.AppIcons
import space.bitos.app.ui.theme.BitOSColors
import space.bitos.core.studio.MemeMode

/**
 * Unified 6-category Meme Studio tool taxonomy:
 * Media · Text · Stickers · Audio · Style · Timeline (in Video/GIF modes; More overflow for secondary tools).
 */
internal enum class MemeStudioCategory(
    val label: String,
    val icon: ImageVector,
) {
    MEDIA("Media", AppIcons.Photo),
    TEXT("Text", AppIcons.TextGlyph),
    STICKERS("Stickers", AppIcons.StickerEmoji),
    AUDIO("Audio", AppIcons.MusicNote),
    STYLE("Style", AppIcons.Looks),
    TIMELINE("Timeline", AppIcons.Timeline),
    ;

    companion object {
        fun visibleFor(mode: MemeMode): List<MemeStudioCategory> = when (mode) {
            MemeMode.VIDEO -> listOf(MEDIA, TEXT, STICKERS, AUDIO, STYLE, TIMELINE)
            MemeMode.GIF -> listOf(MEDIA, TEXT, STICKERS, STYLE, TIMELINE)
            MemeMode.IMAGE -> listOf(MEDIA, TEXT, STICKERS, STYLE)
        }
    }
}

/**
 * Compact bottom 6-category tool dock + More overflow button (dark studio chrome).
 */
@Composable
internal fun MemeStudioDock(
    mode: MemeMode,
    activeCategory: MemeStudioCategory?,
    drawActive: Boolean,
    moreOpen: Boolean,
    isEnabled: (MemeStudioCategory) -> Boolean,
    onSelectCategory: (MemeStudioCategory) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = MemeStudioCategory.visibleFor(mode)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioChromeSurface),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = StudioBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            categories.forEach { category ->
                val active = activeCategory == category || (category == MemeStudioCategory.STYLE && drawActive)
                DockCategoryTile(
                    label = category.label,
                    icon = category.icon,
                    active = active,
                    enabled = isEnabled(category),
                    onClick = { onSelectCategory(category) },
                )
            }
            DockCategoryTile(
                label = "More",
                icon = AppIcons.More,
                active = moreOpen,
                enabled = true,
                onClick = onMore,
            )
        }
    }
}

/**
 * 68 dp Left Tool Rail for `EXPANDED` (tablets, S-Note, large unfolded foldables).
 */
@Composable
internal fun MemeStudioToolRail(
    mode: MemeMode,
    activeCategory: MemeStudioCategory,
    drawActive: Boolean,
    moreOpen: Boolean,
    isEnabled: (MemeStudioCategory) -> Boolean,
    onSelectCategory: (MemeStudioCategory) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = MemeStudioCategory.visibleFor(mode)
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(StudioChromeSurface),
    ) {
        Column(
            modifier = Modifier
                .width(68.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { category ->
                val active = activeCategory == category || (category == MemeStudioCategory.STYLE && drawActive)
                DockCategoryTile(
                    label = category.label,
                    icon = category.icon,
                    active = active,
                    enabled = isEnabled(category),
                    onClick = { onSelectCategory(category) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.weight(1f, fill = true))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = StudioBorder,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            DockCategoryTile(
                label = "More",
                icon = AppIcons.More,
                active = moreOpen,
                enabled = true,
                onClick = onMore,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(0.5.dp)
                .background(StudioBorder),
        )
    }
}

/**
 * Side Tool Panel / Live Inspector for `MEDIUM` (42% right pane) and `EXPANDED` (320 dp right pane).
 * Always uses dark studio tokens so it matches the dark canvas end-to-end.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemeStudioSideInspector(
    mode: MemeMode,
    activeCategory: MemeStudioCategory,
    showCategoryChips: Boolean,
    drawActive: Boolean,
    hasVideo: Boolean,
    hasMedia: Boolean,
    canAddOverlay: Boolean,
    onSelectCategory: (MemeStudioCategory) -> Unit,
    onPickMedia: () -> Unit,
    onAddImageLayer: () -> Unit,
    onOpenCrop: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenGifBrowse: () -> Unit,
    onAddText: () -> Unit,
    onOpenCaptions: () -> Unit,
    onOpenStickers: () -> Unit,
    onOpenSoundtrack: () -> Unit,
    onOpenSfx: () -> Unit,
    onOpenVolume: () -> Unit,
    onOpenLooks: () -> Unit,
    onToggleDraw: () -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenTrim: () -> Unit,
    onOpenSpeed: () -> Unit,
    onSplitClip: () -> Unit,
    onOpenExportCopy: () -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = MemeStudioCategory.visibleFor(mode)
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(StudioChromeSurface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(0.5.dp)
                .background(StudioBorder),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showCategoryChips) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        StudioDarkChip(
                            text = cat.label,
                            leadingIcon = cat.icon,
                            active = activeCategory == cat,
                            onClick = { onSelectCategory(cat) },
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = StudioBorder)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = activeCategory.icon,
                    contentDescription = null,
                    tint = BitOSColors.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = activeCategory.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.W700,
                    color = StudioTextPrimary,
                )
            }

            when (activeCategory) {
                MemeStudioCategory.MEDIA -> {
                    InspectorActionCard(
                        icon = if (mode == MemeMode.VIDEO) AppIcons.Video else AppIcons.Photo,
                        title = when (mode) {
                            MemeMode.VIDEO -> "Add video clip"
                            MemeMode.GIF -> "Add GIF frames"
                            MemeMode.IMAGE -> "Pick image"
                        },
                        subtitle = "Import from device library",
                        onClick = onPickMedia,
                    )
                    InspectorActionCard(
                        icon = AppIcons.Layer,
                        title = if (mode == MemeMode.VIDEO) "Add image layer" else "Manage layers",
                        subtitle = "Overlay stickers, photos, or logos",
                        onClick = if (mode == MemeMode.VIDEO) onAddImageLayer else onOpenLayers,
                    )
                    if (mode != MemeMode.VIDEO) {
                        InspectorActionCard(
                            icon = AppIcons.Ratio,
                            title = "Canvas & Crop",
                            subtitle = "Aspect ratio, rotation, background",
                            onClick = onOpenCrop,
                        )
                    }
                    if (mode == MemeMode.GIF) {
                        InspectorActionCard(
                            icon = AppIcons.Gif,
                            title = "Browse GIFs",
                            subtitle = "Search reaction GIFs to add frames",
                            onClick = onOpenGifBrowse,
                        )
                    }
                }

                MemeStudioCategory.TEXT -> {
                    InspectorActionCard(
                        icon = AppIcons.TextGlyph,
                        title = "Add text overlay",
                        subtitle = "Type directly on the canvas",
                        enabled = canAddOverlay,
                        onClick = onAddText,
                    )
                    InspectorActionCard(
                        icon = AppIcons.Captions,
                        title = "Meme captions",
                        subtitle = "Classic top/bottom or timed captions",
                        enabled = canAddOverlay,
                        onClick = onOpenCaptions,
                    )
                }

                MemeStudioCategory.STICKERS -> {
                    InspectorActionCard(
                        icon = AppIcons.StickerEmoji,
                        title = "Emoji & stickers",
                        subtitle = "Place scalable stickers on the stage",
                        enabled = canAddOverlay,
                        onClick = onOpenStickers,
                    )
                    InspectorActionCard(
                        icon = AppIcons.Gif,
                        title = "GIF stickers",
                        subtitle = "Browse animated reaction GIFs",
                        onClick = onOpenGifBrowse,
                    )
                }

                MemeStudioCategory.AUDIO -> {
                    InspectorActionCard(
                        icon = AppIcons.MusicNote,
                        title = "Soundtrack",
                        subtitle = "Trending sounds, library, or extract from video",
                        enabled = hasVideo,
                        onClick = onOpenSoundtrack,
                    )
                    InspectorActionCard(
                        icon = AppIcons.Soundwave,
                        title = "Sound effects (SFX)",
                        subtitle = "Drop punchy cues on the timeline",
                        enabled = hasVideo,
                        onClick = onOpenSfx,
                    )
                    InspectorActionCard(
                        icon = AppIcons.SoundOn,
                        title = "Volume & mix",
                        subtitle = "Balance clip audio and soundtrack",
                        enabled = hasVideo,
                        onClick = onOpenVolume,
                    )
                }

                MemeStudioCategory.STYLE -> {
                    InspectorActionCard(
                        icon = AppIcons.Looks,
                        title = "Looks & color grade",
                        subtitle = "Presets, exposure, contrast, saturation",
                        enabled = hasMedia,
                        onClick = onOpenLooks,
                    )
                    InspectorActionCard(
                        icon = AppIcons.Pen,
                        title = if (drawActive) "Drawing active (Tap to finish)" else "Freehand draw",
                        subtitle = "Sketch directly over the canvas",
                        accent = drawActive,
                        onClick = onToggleDraw,
                    )
                }

                MemeStudioCategory.TIMELINE -> {
                    if (mode == MemeMode.VIDEO) {
                        InspectorActionCard(
                            icon = AppIcons.Timeline,
                            title = "Full timeline workspace",
                            subtitle = "Multi-track layers, clips & SFX cues",
                            enabled = hasVideo,
                            onClick = onOpenTimeline,
                        )
                        InspectorActionCard(
                            icon = AppIcons.Scissors,
                            title = "Trim clip",
                            subtitle = "Adjust clip start and end bounds",
                            enabled = hasVideo,
                            onClick = onOpenTrim,
                        )
                        InspectorActionCard(
                            icon = AppIcons.CallSplit,
                            title = "Split at playhead",
                            subtitle = "Cut active clip into two segments",
                            enabled = hasVideo,
                            onClick = onSplitClip,
                        )
                        InspectorActionCard(
                            icon = AppIcons.Speed,
                            title = "Playback speed",
                            subtitle = "Slow-mo or speed ramp",
                            enabled = hasVideo,
                            onClick = onOpenSpeed,
                        )
                    } else {
                        InspectorActionCard(
                            icon = AppIcons.Gif,
                            title = "Browse GIF frames",
                            subtitle = "Add or replace animated frames",
                            onClick = onOpenGifBrowse,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            HorizontalDivider(thickness = 0.5.dp, color = StudioBorder)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioDarkChip(
                    text = "Save copy",
                    leadingIcon = AppIcons.Download,
                    enabled = hasMedia,
                    onClick = onOpenExportCopy,
                )
                StudioDarkChip(
                    text = "More tools",
                    leadingIcon = AppIcons.More,
                    onClick = onOpenMore,
                )
            }
        }
    }
}

/** Dark studio pill chip used inside Meme Studio so pills stay dark even in Light Mode. */
@Composable
internal fun StudioDarkChip(
    text: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bg = if (active) BitOSColors.primary else StudioSurfaceElevated
    val border = if (active) Color.Transparent else Color(0xFF2E2E3A)
    val content = if (active) Color.White else StudioTextPrimary

    Row(
        modifier = modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .then(if (border != Color.Transparent) Modifier.border(1.dp, border, CircleShape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.W700 else FontWeight.W500,
            color = content,
            maxLines = 1,
        )
    }
}

@Composable
private fun DockCategoryTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (active) BitOSColors.primary else StudioTextSecondary
    val bg = if (active) BitOSColors.primary.copy(alpha = 0.16f) else Color.Transparent

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.35f)
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .semantics { contentDescription = label },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.W700 else FontWeight.W600,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InspectorActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val bg = if (accent) BitOSColors.primary.copy(alpha = 0.16f) else StudioSurfaceElevated
    val border = if (accent) BitOSColors.primary.copy(alpha = 0.5f) else StudioBorder

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (accent) BitOSColors.primary else StudioTextPrimary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W600,
                color = if (accent) BitOSColors.primary else StudioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = StudioDisabledText,
            modifier = Modifier.size(16.dp),
        )
    }
}
