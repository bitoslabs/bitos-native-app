package space.bitos.app.ui.create.meme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.bitos.app.ui.components.HexShape
import space.bitos.app.ui.theme.AppIcons
import space.bitos.app.ui.theme.BitOSColors
import space.bitos.app.ui.theme.BitOSSpacing
import space.bitos.core.studio.MemeTemplates

/**
 * 1-Tap Meme Starter Templates empty state framed on the dark `#0B0B0F` studio backdrop.
 *
 * Offers 4 quick starter cards:
 * 1. Classic Meme (top + bottom bold outlined Impact text)
 * 2. Caption Bar (top caption bar layout)
 * 3. Short Video / Bitz (switches to 9:16 video mode)
 * 4. Resume Draft (when a draft exists) or Pick Media
 */
@Composable
internal fun MemeStudioEmptyState(
    title: String,
    subtitle: String = "Choose a starter layout or pick your own media",
    hasSavedDraft: Boolean,
    savedDraftLabel: String?,
    onClassicMeme: () -> Unit,
    onCaptionBar: () -> Unit,
    onShortVideo: () -> Unit,
    onPickMedia: () -> Unit,
    onResumeDraft: (() -> Unit)? = null,
    onBrowseGifs: (() -> Unit)? = null,
    onTemplate: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = BitOSSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.W700,
                color = StudioTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary,
            )
        }

        // 2×2 Quick Starter Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StarterTemplateCard(
                    icon = AppIcons.Captions,
                    accent = BitOSColors.primary,
                    title = "Classic Meme",
                    subtitle = "Top + bottom Impact text",
                    onClick = onClassicMeme,
                    modifier = Modifier.weight(1f),
                )
                StarterTemplateCard(
                    icon = AppIcons.TextGlyph,
                    accent = Color(0xFF5AC8FA),
                    title = "Caption Bar",
                    subtitle = "Top banner caption layout",
                    onClick = onCaptionBar,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StarterTemplateCard(
                    icon = AppIcons.Bitz,
                    accent = Color(0xFFBF5AF2),
                    title = "Short Video / Bitz",
                    subtitle = "Vertical 9:16 video",
                    onClick = onShortVideo,
                    modifier = Modifier.weight(1f),
                )
                if (hasSavedDraft && onResumeDraft != null) {
                    StarterTemplateCard(
                        icon = AppIcons.SaveDraft,
                        accent = Color(0xFF34C759),
                        title = "Resume Draft",
                        subtitle = savedDraftLabel?.takeIf { it.isNotBlank() } ?: "Continue last edit",
                        onClick = onResumeDraft,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    StarterTemplateCard(
                        icon = AppIcons.Photo,
                        accent = Color(0xFF34C759),
                        title = "Pick Media",
                        subtitle = "Photo, video, or GIF",
                        onClick = onPickMedia,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Secondary quick actions (dark studio pills)
        if ((hasSavedDraft && onResumeDraft != null) || onBrowseGifs != null) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasSavedDraft && onResumeDraft != null) {
                    StudioDarkChip(
                        text = "Pick Media",
                        leadingIcon = AppIcons.Photo,
                        onClick = onPickMedia,
                    )
                }
                if (onBrowseGifs != null) {
                    StudioDarkChip(
                        text = "Browse GIFs",
                        leadingIcon = AppIcons.Gif,
                        onClick = onBrowseGifs,
                    )
                }
            }
        }

        // Dark studio preset template pills with balanced horizontal padding
        if (onTemplate != null) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(MemeTemplates.PACK, key = { it.id }) { tpl ->
                    StudioDarkChip(
                        text = tpl.label,
                        leadingIcon = templateVectorIcon(tpl.id),
                        onClick = { onTemplate(tpl.id) },
                    )
                }
            }
        }
    }
}

private fun templateVectorIcon(templateId: String): ImageVector = when (templateId) {
    "classic" -> AppIcons.Captions
    "zap-receipt" -> AppIcons.Zap
    "fee-market" -> AppIcons.Flame
    "hold" -> AppIcons.Sparkles
    "number-go-up" -> AppIcons.Algorithm
    "sticker-btc" -> AppIcons.StickerEmoji
    else -> AppIcons.Looks
}

@Composable
private fun StarterTemplateCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioBorder, shape)
            .clickable(onClick = onClick)
            .padding(12.dp)
            .semantics { contentDescription = "$title — $subtitle" },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(HexShape())
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.42f), HexShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.W700,
                color = StudioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = StudioTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
