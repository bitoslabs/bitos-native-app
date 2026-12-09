import SwiftUI
import XCTest
@testable import BitOS

final class AdaptiveLayoutTests: XCTestCase {

    // MARK: - Compact (iPhone Portrait & iPad Slide Over)

    func testIPhonePortraitIsCompactBottomTabs() {
        let metrics = BitOSLayoutMetrics.compute(
            width: 393,
            height: 852,
            horizontalSizeClass: .compact
        )
        XCTAssertEqual(metrics.layoutClass, .compact)
        XCTAssertEqual(metrics.navigationStyle, .bottomTabs)
        XCTAssertEqual(metrics.contentMaxWidth, .infinity)
        XCTAssertEqual(metrics.gridColumns, 3)
        XCTAssertEqual(metrics.topicGridColumns, 1)
        XCTAssertFalse(metrics.isDualPane)
        XCTAssertFalse(metrics.isLandscape)
        XCTAssertFalse(metrics.usesVideoTheater)
        XCTAssertEqual(metrics.navChromeWidth, 0)
    }

    func testIPadSlideOverIsCompact() {
        let metrics = BitOSLayoutMetrics.compute(
            width: 320,
            height: 1024,
            horizontalSizeClass: .compact
        )
        XCTAssertEqual(metrics.layoutClass, .compact)
        XCTAssertEqual(metrics.navigationStyle, .bottomTabs)
        XCTAssertFalse(metrics.isDualPane)
        XCTAssertFalse(metrics.isLandscape)
    }

    func testCompactUpperBoundaryAt599pt() {
        let metrics = BitOSLayoutMetrics.compute(
            width: 599,
            height: 900,
            horizontalSizeClass: .compact
        )
        XCTAssertEqual(metrics.layoutClass, .compact)
        XCTAssertEqual(metrics.navigationStyle, .bottomTabs)
    }

    // MARK: - Medium (iPhone Landscape, iPhone Duo, iPad 50% Split View)

    func testMediumLowerBoundaryAt600pt() {
        let metrics = BitOSLayoutMetrics.compute(
            width: 600,
            height: 900,
            horizontalSizeClass: .regular
        )
        XCTAssertEqual(metrics.layoutClass, .medium)
        XCTAssertEqual(metrics.navigationStyle, .navRail)
        XCTAssertEqual(metrics.contentMaxWidth, 680)
        XCTAssertEqual(metrics.gridColumns, 4)
        XCTAssertEqual(metrics.topicGridColumns, 2)
        XCTAssertFalse(metrics.isDualPane)
        XCTAssertTrue(metrics.usesVideoTheater)
        XCTAssertEqual(metrics.navChromeWidth, 76)
    }

    func testIPhoneLandscapeUsesNavRailAndTheater() {
        let metrics = BitOSLayoutMetrics.compute(
            width: 812,
            height: 375,
            horizontalSizeClass: .compact
        )
        XCTAssertEqual(metrics.layoutClass, .medium)
        XCTAssertEqual(metrics.navigationStyle, .navRail)
        XCTAssertTrue(metrics.isLandscape)
        XCTAssertTrue(metrics.usesVideoTheater)
        XCTAssertFalse(metrics.isDualPane)
    }

    func testIPadSplitViewAndIPhoneDuoAreMedium() {
        let splitView = BitOSLayoutMetrics.compute(
            width: 678,
            height: 1024,
            horizontalSizeClass: .compact
        )
        XCTAssertEqual(splitView.layoutClass, .medium)
        XCTAssertEqual(splitView.navigationStyle, .navRail)
        XCTAssertFalse(splitView.isDualPane)

        let upperMedium = BitOSLayoutMetrics.compute(
            width: 839,
            height: 1180,
            horizontalSizeClass: .regular
        )
        XCTAssertEqual(upperMedium.layoutClass, .medium)
        XCTAssertEqual(upperMedium.navigationStyle, .navRail)
        XCTAssertFalse(upperMedium.isDualPane)
    }

    // MARK: - Expanded (iPad Portrait/Landscape, iPad Pro 13")

    func testExpandedLowerBoundaryAt840pt() {
        let metrics = BitOSLayoutMetrics.compute(
            width: 840,
            height: 1180,
            horizontalSizeClass: .regular
        )
        XCTAssertEqual(metrics.layoutClass, .expanded)
        XCTAssertEqual(metrics.navigationStyle, .sidebar)
        XCTAssertEqual(metrics.contentMaxWidth, 680)
        XCTAssertEqual(metrics.gridColumns, 5)
        XCTAssertEqual(metrics.topicGridColumns, 3)
        XCTAssertTrue(metrics.isDualPane)
        XCTAssertFalse(metrics.isLandscape)
        XCTAssertTrue(metrics.usesVideoTheater)
        XCTAssertEqual(metrics.navChromeWidth, 220)
    }

    func testIPadPro13PortraitAndLandscape() {
        let portrait = BitOSLayoutMetrics.compute(
            width: 1032,
            height: 1376,
            horizontalSizeClass: .regular
        )
        XCTAssertEqual(portrait.layoutClass, .expanded)
        XCTAssertEqual(portrait.navigationStyle, .sidebar)
        XCTAssertTrue(portrait.isDualPane)
        XCTAssertFalse(portrait.isLandscape)

        let landscape = BitOSLayoutMetrics.compute(
            width: 1376,
            height: 1032,
            horizontalSizeClass: .regular
        )
        XCTAssertEqual(landscape.layoutClass, .expanded)
        XCTAssertEqual(landscape.navigationStyle, .sidebar)
        XCTAssertTrue(landscape.isDualPane)
        XCTAssertTrue(landscape.isLandscape)
        XCTAssertTrue(landscape.usesVideoTheater)
    }

    // MARK: - Theater 9:16 Framing

    func testTheaterFramePreservesNineBySixteenAspectRatio() {
        let stage = BitOSLayoutMetrics.theaterFrameSize(
            in: CGSize(width: 1144, height: 1032)
        )
        XCTAssertEqual(stage.width / stage.height, 9.0 / 16.0, accuracy: 0.001)
        XCTAssertLessThan(stage.width, 1144)
        XCTAssertLessThanOrEqual(stage.height, 1000)
    }
}
