import SwiftUI

// MARK: - Responsive Breakpoints & Metrics

/// Cross-platform layout width class (parity with Android `BitOSLayoutClass`):
/// - `.compact`: width < 600 pt (iPhone portrait, iPad Slide Over)
/// - `.medium`: 600 pt <= width < 840 pt (iPhone landscape, iPhone Duo, iPad 50% Split View)
/// - `.expanded`: width >= 840 pt (iPad portrait/landscape, iPad Pro 13")
enum BitOSLayoutClass: String, Equatable, Hashable, Sendable {
    case compact
    case medium
    case expanded
}

/// Adaptive primary navigation chrome style derived from `BitOSLayoutClass`.
enum BitOSNavigationStyle: String, Equatable, Hashable, Sendable {
    case bottomTabs
    case navRail
    case sidebar
}

/// Deterministic layout metrics computed from the container size and
/// horizontal size class. Pure value type so it can be unit-tested without UI.
struct BitOSLayoutMetrics: Equatable, Hashable, Sendable {
    static let mediumBreakpoint: CGFloat = 600
    static let expandedBreakpoint: CGFloat = 840
    static let defaultReadableMaxWidth: CGFloat = 680
    static let navRailWidth: CGFloat = 76
    static let sidebarWidth: CGFloat = 220
    static let settingsMasterWidth: CGFloat = 320

    let width: CGFloat
    let height: CGFloat
    let layoutClass: BitOSLayoutClass
    let navigationStyle: BitOSNavigationStyle
    let contentMaxWidth: CGFloat
    let gridColumns: Int
    let topicGridColumns: Int
    let isDualPane: Bool
    let isLandscape: Bool
    let navChromeWidth: CGFloat

    /// Default fallback used before `GeometryReader` resolves (iPhone portrait).
    static let defaultCompact = compute(
        width: 390,
        height: 844,
        horizontalSizeClass: .compact
    )

    static func compute(
        width: CGFloat,
        height: CGFloat,
        horizontalSizeClass: UserInterfaceSizeClass?
    ) -> BitOSLayoutMetrics {
        let safeWidth = max(0, width)
        let safeHeight = max(0, height)
        let isLandscape = safeWidth > safeHeight

        let layoutClass: BitOSLayoutClass
        if safeWidth <= 0 {
            layoutClass = horizontalSizeClass == .regular ? .expanded : .compact
        } else if safeWidth < mediumBreakpoint {
            layoutClass = .compact
        } else if safeWidth < expandedBreakpoint {
            layoutClass = .medium
        } else {
            layoutClass = .expanded
        }

        let navigationStyle: BitOSNavigationStyle
        let contentMaxWidth: CGFloat
        let gridColumns: Int
        let topicGridColumns: Int
        let navChromeWidth: CGFloat

        switch layoutClass {
        case .compact:
            navigationStyle = .bottomTabs
            contentMaxWidth = .infinity
            gridColumns = 3
            topicGridColumns = 1
            navChromeWidth = 0
        case .medium:
            navigationStyle = .navRail
            contentMaxWidth = defaultReadableMaxWidth
            gridColumns = 4
            topicGridColumns = 2
            navChromeWidth = navRailWidth
        case .expanded:
            navigationStyle = .sidebar
            contentMaxWidth = defaultReadableMaxWidth
            gridColumns = 5
            topicGridColumns = 3
            navChromeWidth = sidebarWidth
        }

        return BitOSLayoutMetrics(
            width: safeWidth,
            height: safeHeight,
            layoutClass: layoutClass,
            navigationStyle: navigationStyle,
            contentMaxWidth: contentMaxWidth,
            gridColumns: gridColumns,
            topicGridColumns: topicGridColumns,
            isDualPane: layoutClass == .expanded,
            isLandscape: isLandscape,
            navChromeWidth: navChromeWidth
        )
    }

    /// Whether short-form 9:16 Bitz video should render inside a framed theater
    /// viewport instead of stretching edge-to-edge.
    var usesVideoTheater: Bool {
        layoutClass != .compact || isLandscape
    }

    /// Computes a clean 9:16 theater viewport size inside `containerSize`.
    static func theaterFrameSize(
        in containerSize: CGSize,
        horizontalPadding: CGFloat = 24,
        verticalPadding: CGFloat = 16
    ) -> CGSize {
        let availableWidth = max(1, containerSize.width - horizontalPadding * 2)
        let availableHeight = max(1, containerSize.height - verticalPadding * 2)
        let aspectRatio: CGFloat = 9.0 / 16.0
        let idealWidth = availableHeight * aspectRatio
        let fittedWidth = min(availableWidth, idealWidth)
        let fittedHeight = min(availableHeight, fittedWidth / aspectRatio)
        return CGSize(width: max(1, fittedWidth), height: max(1, fittedHeight))
    }
}

// MARK: - SwiftUI Environment

private struct BitOSLayoutMetricsKey: EnvironmentKey {
    static let defaultValue: BitOSLayoutMetrics = .defaultCompact
}

extension EnvironmentValues {
    var bitosLayoutMetrics: BitOSLayoutMetrics {
        get { self[BitOSLayoutMetricsKey.self] }
        set { self[BitOSLayoutMetricsKey.self] = newValue }
    }
}

// MARK: - Adaptive Readable Container

/// Centers content within a readable max-width column on `.medium` and
/// `.expanded` layouts while staying full-width on `.compact`.
struct AdaptiveReadableContainer<Content: View>: View {
    let maxWidth: CGFloat
    @ViewBuilder let content: () -> Content
    @Environment(\.bitosLayoutMetrics) private var metrics

    init(
        maxWidth: CGFloat = BitOSLayoutMetrics.defaultReadableMaxWidth,
        @ViewBuilder content: @escaping () -> Content
    ) {
        self.maxWidth = maxWidth
        self.content = content
    }

    var body: some View {
        content()
            .frame(maxWidth: metrics.layoutClass == .compact ? .infinity : maxWidth)
            .frame(maxWidth: .infinity)
    }
}

extension View {
    /// Constrains a view to a centered readable width on `.medium`/`.expanded`
    /// while remaining full-width on `.compact`.
    func adaptiveReadableWidth(
        maxWidth: CGFloat = BitOSLayoutMetrics.defaultReadableMaxWidth
    ) -> some View {
        AdaptiveReadableContainer(maxWidth: maxWidth) { self }
    }
}

// MARK: - Adaptive Video Theater Container (Bitz 9:16)

/// Frames 9:16 short-form video cleanly inside a centered theater stage on
/// `.medium`, `.expanded`, and landscape viewports while preserving edge-to-edge
/// full-bleed playback on `.compact` portrait phones.
struct AdaptiveVideoTheaterContainer<Content: View>: View {
    @ViewBuilder let content: () -> Content
    @Environment(\.bitosLayoutMetrics) private var metrics

    var body: some View {
        if metrics.usesVideoTheater {
            GeometryReader { proxy in
                let stage = BitOSLayoutMetrics.theaterFrameSize(in: proxy.size)
                ZStack {
                    Color(red: 0.04, green: 0.04, blue: 0.06)
                        .ignoresSafeArea()
                    content()
                        .frame(width: stage.width, height: stage.height)
                        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                        .overlay(
                            RoundedRectangle(cornerRadius: 18, style: .continuous)
                                .strokeBorder(BitOSTheme.border.opacity(0.35), lineWidth: 1)
                        )
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        } else {
            content()
        }
    }
}
