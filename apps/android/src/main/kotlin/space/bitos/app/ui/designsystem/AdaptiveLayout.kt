package space.bitos.app.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import space.bitos.app.ui.theme.BitOSColors

/**
 * Width-based layout breakpoint shared with iOS (`BitOSLayoutClass`):
 * - [COMPACT]: width < 600 dp (phones in portrait, flip cover screens, narrow split-screen)
 * - [MEDIUM]: 600..839 dp (foldables unfolded, flip/phone landscape, small tablets, 50% split-screen)
 * - [EXPANDED]: width >= 840 dp (tablets, S-Note, large unfolded displays, desktop/DeX)
 */
enum class BitOSLayoutClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

/**
 * Shell navigation chrome chosen by [BitOSLayoutClass].
 */
enum class BitOSNavigationStyle {
    BOTTOM_BAR,
    NAV_RAIL,
    NAV_SIDEBAR,
}

/**
 * Device posture hint derived from window dimensions.
 */
enum class BitOSPosture {
    NORMAL,
    LANDSCAPE_PHONE,
    DUAL_PANE,
}

/**
 * Deterministic responsive layout metrics for the active window.
 */
@Immutable
data class BitOSLayoutMetrics(
    val widthDp: Int,
    val heightDp: Int,
    val layoutClass: BitOSLayoutClass,
    val posture: BitOSPosture,
    val navigationStyle: BitOSNavigationStyle,
    val contentMaxWidthDp: Int,
    val gridColumns: Int,
    val isDualPane: Boolean,
    val isShortHeight: Boolean,
    val isLandscape: Boolean,
) {
    /**
     * Vertical 9:16 Bitz video uses centered theater framing on foldables,
     * tablets, and landscape viewports so content never stretches or crops awkwardly.
     */
    val useVideoTheaterFraming: Boolean
        get() = layoutClass != BitOSLayoutClass.COMPACT || isLandscape
}

object AdaptiveLayoutDefaults {
    const val MEDIUM_MIN_WIDTH_DP = 600
    const val EXPANDED_MIN_WIDTH_DP = 840
    const val SHORT_HEIGHT_MAX_DP = 500
    const val READABLE_CONTENT_MAX_WIDTH_DP = 680

    val ReadableContentMaxWidth: Dp = READABLE_CONTENT_MAX_WIDTH_DP.dp
    val NavRailWidth: Dp = 76.dp
    val NavSidebarWidth: Dp = 220.dp
    val MasterPaneWidth: Dp = 320.dp
}

/**
 * Pure deterministic layout classifier — safe to invoke from unit tests without Android runtime.
 */
fun classifyBitOSLayout(widthDp: Int, heightDp: Int): BitOSLayoutMetrics {
    val safeWidth = widthDp.coerceAtLeast(0)
    val safeHeight = heightDp.coerceAtLeast(0)

    val layoutClass = when {
        safeWidth >= AdaptiveLayoutDefaults.EXPANDED_MIN_WIDTH_DP -> BitOSLayoutClass.EXPANDED
        safeWidth >= AdaptiveLayoutDefaults.MEDIUM_MIN_WIDTH_DP -> BitOSLayoutClass.MEDIUM
        else -> BitOSLayoutClass.COMPACT
    }

    val navigationStyle = when (layoutClass) {
        BitOSLayoutClass.COMPACT -> BitOSNavigationStyle.BOTTOM_BAR
        BitOSLayoutClass.MEDIUM -> BitOSNavigationStyle.NAV_RAIL
        BitOSLayoutClass.EXPANDED -> BitOSNavigationStyle.NAV_SIDEBAR
    }

    val isDualPane = safeWidth >= AdaptiveLayoutDefaults.EXPANDED_MIN_WIDTH_DP
    val isShortHeight = safeHeight in 1 until AdaptiveLayoutDefaults.SHORT_HEIGHT_MAX_DP
    val isLandscape = safeWidth > safeHeight

    val posture = when {
        isDualPane -> BitOSPosture.DUAL_PANE
        isShortHeight && isLandscape -> BitOSPosture.LANDSCAPE_PHONE
        else -> BitOSPosture.NORMAL
    }

    val gridColumns = when {
        safeWidth >= AdaptiveLayoutDefaults.EXPANDED_MIN_WIDTH_DP -> 5
        safeWidth >= AdaptiveLayoutDefaults.MEDIUM_MIN_WIDTH_DP -> 4
        safeWidth in 1 until 320 -> 2
        else -> 3
    }

    val contentMaxWidthDp = when (layoutClass) {
        BitOSLayoutClass.COMPACT -> safeWidth
        BitOSLayoutClass.MEDIUM, BitOSLayoutClass.EXPANDED -> AdaptiveLayoutDefaults.READABLE_CONTENT_MAX_WIDTH_DP
    }

    return BitOSLayoutMetrics(
        widthDp = safeWidth,
        heightDp = safeHeight,
        layoutClass = layoutClass,
        posture = posture,
        navigationStyle = navigationStyle,
        contentMaxWidthDp = contentMaxWidthDp,
        gridColumns = gridColumns,
        isDualPane = isDualPane,
        isShortHeight = isShortHeight,
        isLandscape = isLandscape,
    )
}

/**
 * Ambient window layout metrics provided by `BitOSApp` and consumed by screens.
 */
val LocalBitOSLayoutMetrics = staticCompositionLocalOf {
    classifyBitOSLayout(widthDp = 412, heightDp = 915)
}

/**
 * Computes and remembers [BitOSLayoutMetrics] from the current window configuration.
 */
@Composable
fun rememberBitOSLayoutMetrics(): BitOSLayoutMetrics {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val heightDp = configuration.screenHeightDp
    return remember(widthDp, heightDp) {
        classifyBitOSLayout(widthDp = widthDp, heightDp = heightDp)
    }
}

/**
 * Applies safe-drawing horizontal insets (display cutouts, rounded corners, and
 * hinge/fold safe areas) without clobbering vertical scroll areas.
 */
@Composable
fun Modifier.adaptiveHorizontalSafeInsets(): Modifier =
    this.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))

/**
 * Centers readable content up to [maxWidth] on [BitOSLayoutClass.MEDIUM] and
 * [BitOSLayoutClass.EXPANDED] windows while remaining full-width on compact phones.
 */
@Composable
fun AdaptiveContentFrame(
    modifier: Modifier = Modifier,
    maxWidth: Dp = AdaptiveLayoutDefaults.ReadableContentMaxWidth,
    metrics: BitOSLayoutMetrics = LocalBitOSLayoutMetrics.current,
    content: @Composable BoxScope.() -> Unit,
) {
    if (metrics.layoutClass == BitOSLayoutClass.COMPACT) {
        Box(modifier = modifier.fillMaxWidth(), content = content)
    } else {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxWidth),
                content = content,
            )
        }
    }
}

/**
 * Frames vertical 9:16 short-form Bitz video cleanly on tablets, foldables, and
 * landscape phones with a subtle dark theater backdrop instead of stretching or
 * cropping edge-to-edge. On compact portrait phones it passes through full-bleed.
 */
@Composable
fun AdaptiveVideoTheaterFrame(
    modifier: Modifier = Modifier,
    metrics: BitOSLayoutMetrics = LocalBitOSLayoutMetrics.current,
    content: @Composable BoxScope.() -> Unit,
) {
    if (!metrics.useVideoTheaterFraming) {
        Box(modifier = modifier.fillMaxSize(), content = content)
        return
    }

    val verticalPadding = if (metrics.isShortHeight) 4.dp else 12.dp
    val stageShape = RoundedCornerShape(16.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060608))
            .padding(vertical = verticalPadding, horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        val aspect = 9f / 16f
        val idealWidth = maxHeight * aspect
        val stageModifier = if (idealWidth <= maxWidth) {
            Modifier
                .fillMaxHeight()
                .aspectRatio(aspect, matchHeightConstraintsFirst = true)
        } else {
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
        }

        Box(
            modifier = stageModifier
                .clip(stageShape)
                .background(BitOSColors.background)
                .border(1.dp, BitOSColors.border.copy(alpha = 0.25f), stageShape),
            content = content,
        )
    }
}
