package space.bitos.app.ui.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveLayoutTest {

    @Test
    fun `phone portrait classifies as compact with bottom bar`() {
        val metrics = classifyBitOSLayout(widthDp = 412, heightDp = 915)

        assertEquals(BitOSLayoutClass.COMPACT, metrics.layoutClass)
        assertEquals(BitOSNavigationStyle.BOTTOM_BAR, metrics.navigationStyle)
        assertEquals(BitOSPosture.NORMAL, metrics.posture)
        assertEquals(412, metrics.contentMaxWidthDp)
        assertEquals(3, metrics.gridColumns)
        assertFalse(metrics.isDualPane)
        assertFalse(metrics.isShortHeight)
        assertFalse(metrics.isLandscape)
        assertFalse(metrics.useVideoTheaterFraming)
    }

    @Test
    fun `phone landscape classifies as medium landscape phone with nav rail and theater framing`() {
        val metrics = classifyBitOSLayout(widthDp = 800, heightDp = 360)

        assertEquals(BitOSLayoutClass.MEDIUM, metrics.layoutClass)
        assertEquals(BitOSNavigationStyle.NAV_RAIL, metrics.navigationStyle)
        assertEquals(BitOSPosture.LANDSCAPE_PHONE, metrics.posture)
        assertEquals(AdaptiveLayoutDefaults.READABLE_CONTENT_MAX_WIDTH_DP, metrics.contentMaxWidthDp)
        assertEquals(4, metrics.gridColumns)
        assertFalse(metrics.isDualPane)
        assertTrue(metrics.isShortHeight)
        assertTrue(metrics.isLandscape)
        assertTrue(metrics.useVideoTheaterFraming)
    }

    @Test
    fun `flip outer cover screen stays compact and trims ultra-narrow grid`() {
        val ultraNarrowCover = classifyBitOSLayout(widthDp = 300, heightDp = 340)
        assertEquals(BitOSLayoutClass.COMPACT, ultraNarrowCover.layoutClass)
        assertEquals(BitOSNavigationStyle.BOTTOM_BAR, ultraNarrowCover.navigationStyle)
        assertEquals(2, ultraNarrowCover.gridColumns)
        assertTrue(ultraNarrowCover.isShortHeight)
        assertFalse(ultraNarrowCover.isDualPane)

        val flipFlexLandscape = classifyBitOSLayout(widthDp = 412, heightDp = 380)
        assertEquals(BitOSLayoutClass.COMPACT, flipFlexLandscape.layoutClass)
        assertEquals(BitOSPosture.LANDSCAPE_PHONE, flipFlexLandscape.posture)
        assertTrue(flipFlexLandscape.useVideoTheaterFraming)
    }

    @Test
    fun `foldable outer screen is compact and unfolded inner screen is medium`() {
        val zFoldOuter = classifyBitOSLayout(widthDp = 384, heightDp = 854)
        assertEquals(BitOSLayoutClass.COMPACT, zFoldOuter.layoutClass)
        assertEquals(BitOSNavigationStyle.BOTTOM_BAR, zFoldOuter.navigationStyle)
        assertFalse(zFoldOuter.isDualPane)

        val zFoldInner = classifyBitOSLayout(widthDp = 673, heightDp = 841)
        assertEquals(BitOSLayoutClass.MEDIUM, zFoldInner.layoutClass)
        assertEquals(BitOSNavigationStyle.NAV_RAIL, zFoldInner.navigationStyle)
        assertEquals(BitOSPosture.NORMAL, zFoldInner.posture)
        assertEquals(AdaptiveLayoutDefaults.READABLE_CONTENT_MAX_WIDTH_DP, zFoldInner.contentMaxWidthDp)
        assertEquals(4, zFoldInner.gridColumns)
        assertFalse(zFoldInner.isDualPane)
        assertTrue(zFoldInner.useVideoTheaterFraming)
    }

    @Test
    fun `exact breakpoint boundaries match 600dp and 840dp contract`() {
        val maxCompact = classifyBitOSLayout(widthDp = 599, heightDp = 900)
        assertEquals(BitOSLayoutClass.COMPACT, maxCompact.layoutClass)
        assertEquals(BitOSNavigationStyle.BOTTOM_BAR, maxCompact.navigationStyle)
        assertFalse(maxCompact.isDualPane)

        val minMedium = classifyBitOSLayout(widthDp = 600, heightDp = 900)
        assertEquals(BitOSLayoutClass.MEDIUM, minMedium.layoutClass)
        assertEquals(BitOSNavigationStyle.NAV_RAIL, minMedium.navigationStyle)
        assertFalse(minMedium.isDualPane)

        val maxMedium = classifyBitOSLayout(widthDp = 839, heightDp = 900)
        assertEquals(BitOSLayoutClass.MEDIUM, maxMedium.layoutClass)
        assertEquals(BitOSNavigationStyle.NAV_RAIL, maxMedium.navigationStyle)
        assertFalse(maxMedium.isDualPane)

        val minExpanded = classifyBitOSLayout(widthDp = 840, heightDp = 900)
        assertEquals(BitOSLayoutClass.EXPANDED, minExpanded.layoutClass)
        assertEquals(BitOSNavigationStyle.NAV_SIDEBAR, minExpanded.navigationStyle)
        assertEquals(BitOSPosture.DUAL_PANE, minExpanded.posture)
        assertTrue(minExpanded.isDualPane)
        assertEquals(5, minExpanded.gridColumns)
    }

    @Test
    fun `tablet and S-Note portrait and landscape classify as expanded dual-pane`() {
        val tabletPortrait = classifyBitOSLayout(widthDp = 900, heightDp = 1280)
        assertEquals(BitOSLayoutClass.EXPANDED, tabletPortrait.layoutClass)
        assertEquals(BitOSNavigationStyle.NAV_SIDEBAR, tabletPortrait.navigationStyle)
        assertEquals(BitOSPosture.DUAL_PANE, tabletPortrait.posture)
        assertEquals(AdaptiveLayoutDefaults.READABLE_CONTENT_MAX_WIDTH_DP, tabletPortrait.contentMaxWidthDp)
        assertEquals(5, tabletPortrait.gridColumns)
        assertTrue(tabletPortrait.isDualPane)
        assertFalse(tabletPortrait.isLandscape)
        assertTrue(tabletPortrait.useVideoTheaterFraming)

        val tabletLandscape = classifyBitOSLayout(widthDp = 1280, heightDp = 800)
        assertEquals(BitOSLayoutClass.EXPANDED, tabletLandscape.layoutClass)
        assertEquals(BitOSNavigationStyle.NAV_SIDEBAR, tabletLandscape.navigationStyle)
        assertEquals(BitOSPosture.DUAL_PANE, tabletLandscape.posture)
        assertTrue(tabletLandscape.isDualPane)
        assertTrue(tabletLandscape.isLandscape)
        assertTrue(tabletLandscape.useVideoTheaterFraming)
    }

    @Test
    fun `negative or zero dimensions are clamped safely`() {
        val metrics = classifyBitOSLayout(widthDp = -10, heightDp = 0)
        assertEquals(0, metrics.widthDp)
        assertEquals(0, metrics.heightDp)
        assertEquals(BitOSLayoutClass.COMPACT, metrics.layoutClass)
        assertEquals(BitOSNavigationStyle.BOTTOM_BAR, metrics.navigationStyle)
        assertEquals(3, metrics.gridColumns)
    }
}
