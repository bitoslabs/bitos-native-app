package space.bitos.app.ui.create.meme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import space.bitos.app.ui.theme.AppIcons
import space.bitos.app.ui.theme.BitOSColors
import kotlin.math.abs

/**
 * Result of center-snap evaluation in normalized 0..1 stage coordinates.
 */
data class CenterSnapResult(
    val x: Float,
    val y: Float,
    val snapX: Boolean,
    val snapY: Boolean,
)

/**
 * Pure deterministic center-snap helper: snaps normalized overlay coordinates
 * to `0.5f` when within [threshold] of the horizontal or vertical center axis.
 */
fun computeCenterSnap(
    x: Float,
    y: Float,
    threshold: Float = 0.025f,
): CenterSnapResult {
    val snapX = abs(x - 0.5f) <= threshold
    val snapY = abs(y - 0.5f) <= threshold
    return CenterSnapResult(
        x = if (snapX) 0.5f else x,
        y = if (snapY) 0.5f else y,
        snapX = snapX,
        snapY = snapY,
    )
}

/**
 * Crisp 1 dp hairline alignment guides drawn over the dark studio canvas
 * whenever a dragged overlay snaps to the horizontal or vertical center axis.
 */
@Composable
internal fun StageAlignmentGuides(
    snapX: Boolean,
    snapY: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!snapX && !snapY) return
    val guideColor = BitOSColors.primary
    Canvas(modifier = modifier.fillMaxSize()) {
        val stroke = 1.dp.toPx()
        if (snapX) {
            val cx = size.width * 0.5f
            drawLine(
                color = guideColor,
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = stroke,
            )
        }
        if (snapY) {
            val cy = size.height * 0.5f
            drawLine(
                color = guideColor,
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = stroke,
            )
        }
    }
}

/**
 * Floating Selection Context Bar displayed right above the tool dock when an
 * overlay is selected (and not inline text-editing).
 *
 * Actions: `Edit` (for text), `Duplicate`, `Layer ↑`, `Layer ↓`, `Timing` (in video mode), `Delete`.
 * Every action keeps a >= 40 dp hit target and recedes smoothly during active drag gestures.
 */
@Composable
internal fun MemeSelectionContextBar(
    visible: Boolean,
    isText: Boolean,
    showTiming: Boolean,
    dimmed: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onLayerUp: () -> Unit,
    onLayerDown: () -> Unit,
    onTiming: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .alpha(if (dimmed) 0.3f else 1f)
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0xFF17171E).copy(alpha = 0.94f))
                .border(1.dp, BitOSColors.border.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (isText) {
                ContextBarButton(
                    icon = AppIcons.Pen,
                    label = "Edit",
                    contentDesc = "Edit text",
                    tint = BitOSColors.primary,
                    onClick = onEdit,
                )
            }
            ContextBarButton(
                icon = AppIcons.Copy,
                label = "Duplicate",
                contentDesc = "Duplicate overlay",
                onClick = onDuplicate,
            )
            ContextBarButton(
                icon = AppIcons.FlipToFront,
                label = "↑",
                contentDesc = "Bring layer forward",
                onClick = onLayerUp,
            )
            ContextBarButton(
                icon = AppIcons.FlipToBack,
                label = "↓",
                contentDesc = "Send layer backward",
                onClick = onLayerDown,
            )
            if (showTiming) {
                ContextBarButton(
                    icon = AppIcons.Schedule,
                    label = "Timing",
                    contentDesc = "Timing window",
                    onClick = onTiming,
                )
            }
            ContextBarButton(
                icon = AppIcons.Delete,
                label = null,
                contentDesc = "Delete overlay",
                tint = BitOSColors.error,
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun ContextBarButton(
    icon: ImageVector,
    label: String?,
    contentDesc: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .sizeIn(minWidth = 42.dp, minHeight = 40.dp)
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics { contentDescription = contentDesc },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.W600,
                color = tint,
                maxLines = 1,
            )
        }
    }
}
