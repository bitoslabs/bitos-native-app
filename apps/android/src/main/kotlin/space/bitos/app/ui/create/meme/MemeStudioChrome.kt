package space.bitos.app.ui.create.meme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.bitos.app.ui.theme.AppIcons
import space.bitos.app.ui.theme.BitOSColors
import space.bitos.core.studio.MemeMode

/** Dedicated dark neutral studio surface tokens — applied end-to-end even in Light Mode. */
internal val StudioCanvasBackdrop = Color(0xFF0B0B0F)
internal val StudioChromeSurface = Color(0xFF121218)
internal val StudioSurfaceElevated = Color(0xFF1C1C24)
internal val StudioBorder = Color(0xFF2B2B36)
internal val StudioTextPrimary = Color(0xFFF4F4F8)
internal val StudioTextSecondary = Color(0xFFA0A0B0)
internal val StudioDisabledFill = Color(0xFF23232D)
internal val StudioDisabledText = Color(0xFF7C7C8A)

/**
 * Single 48 dp Meme Studio top bar (always dark studio chrome).
 *
 * - Left: Close (`✕`) with silent draft auto-save + subtle `Saved ✓` status pill/dot.
 * - Center: Compact `[Video · GIF · Image]` segmented pill + compact Undo / Redo buttons.
 * - Right: Single primary BitOS accent pill (`Next` / `Export`).
 */
@Composable
internal fun MemeStudioTopBar(
    activeMode: MemeMode,
    canUndo: Boolean,
    canRedo: Boolean,
    draftSaveState: DraftSaveState,
    primaryLabel: String,
    primaryEnabled: Boolean,
    onClose: () -> Unit,
    onDraftStatusClick: () -> Unit,
    onPickMode: (MemeMode) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioChromeSurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Left: Close + subtle draft saved pill/dot
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    AppIcons.Close,
                    contentDescription = "Close editor",
                    tint = StudioTextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            DraftStatusPill(
                state = draftSaveState,
                onClick = onDraftStatusClick,
            )

            Spacer(Modifier.weight(1f))

            // Center: Compact [Video · GIF · Image] segmented pill
            CompactModeSegment(
                activeMode = activeMode,
                onPickMode = onPickMode,
            )

            // Compact Undo / Redo (always visible when history exists)
            if (canUndo || canRedo) {
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        AppIcons.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) StudioTextPrimary else StudioDisabledText,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        AppIcons.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) StudioTextPrimary else StudioDisabledText,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Right: ONE primary BitOS accent pill (Next / Export)
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        if (primaryEnabled) BitOSColors.primary else StudioDisabledFill,
                    )
                    .clickable(enabled = primaryEnabled, onClick = onPrimaryAction)
                    .padding(horizontal = 14.dp)
                    .semantics { contentDescription = "$primaryLabel — review and export or publish" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.W700,
                    color = if (primaryEnabled) Color.White else StudioDisabledText,
                    maxLines = 1,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = StudioBorder)
    }
}

@Composable
private fun DraftStatusPill(
    state: DraftSaveState,
    onClick: () -> Unit,
) {
    when (state) {
        DraftSaveState.IDLE -> Unit
        DraftSaveState.SAVING -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(StudioSurfaceElevated)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .semantics { contentDescription = "Saving draft" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CircularProgressIndicator(
                    strokeWidth = 1.5.dp,
                    modifier = Modifier.size(10.dp),
                    color = BitOSColors.primary,
                )
            }
        }
        DraftSaveState.SAVED -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(BitOSColors.success.copy(alpha = 0.16f))
                    .border(0.5.dp, BitOSColors.success.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
                    .semantics { contentDescription = "Draft saved" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(BitOSColors.success),
                )
                Text(
                    "Saved ✓",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.W600,
                    color = BitOSColors.success,
                    maxLines = 1,
                )
            }
        }
        DraftSaveState.FAILED -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(BitOSColors.warning.copy(alpha = 0.16f))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
                    .semantics { contentDescription = "Draft save failed" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(BitOSColors.warning),
                )
                Text(
                    "Retry",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.W600,
                    color = BitOSColors.warning,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CompactModeSegment(
    activeMode: MemeMode,
    onPickMode: (MemeMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(99.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            MemeMode.VIDEO to "Video",
            MemeMode.GIF to "GIF",
            MemeMode.IMAGE to "Image",
        ).forEach { (mode, label) ->
            val active = activeMode == mode
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (active) BitOSColors.primary else Color.Transparent)
                    .clickable { onPickMode(mode) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.W700 else FontWeight.W500,
                    color = if (active) Color.White else StudioTextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
