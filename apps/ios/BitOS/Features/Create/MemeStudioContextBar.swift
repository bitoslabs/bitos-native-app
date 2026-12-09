import SwiftUI

/// Compact floating Selection Context Bar shown above the dock whenever an
/// overlay is selected and not inline text-editing. Provides 40pt+ hit targets
/// for Edit (text), Duplicate, Layer ↑/↓, and Delete.
struct MemeStudioContextBar: View {
    let overlay: MemeOverlayUi
    let isGestureActive: Bool
    let onEdit: () -> Void
    let onDuplicate: () -> Void
    let onLayerUp: () -> Void
    let onLayerDown: () -> Void
    let onDelete: () -> Void

    private var isEditableText: Bool {
        !overlay.isSticker && !overlay.isImage && overlay.assetId == nil
    }

    var body: some View {
        HStack(spacing: 4) {
            if isEditableText {
                contextButton(
                    symbol: "pencil",
                    label: "Edit",
                    tint: BitOSTheme.accent,
                    action: onEdit
                )
                divider
            }
            contextButton(
                symbol: "plus.square.on.square",
                label: "Duplicate",
                tint: MemeStudioSurface.textPrimary,
                action: onDuplicate
            )
            contextButton(
                symbol: "arrow.up.square",
                label: "Layer up",
                tint: MemeStudioSurface.textPrimary,
                action: onLayerUp
            )
            contextButton(
                symbol: "arrow.down.square",
                label: "Layer down",
                tint: MemeStudioSurface.textPrimary,
                action: onLayerDown
            )
            divider
            contextButton(
                symbol: "trash",
                label: "Delete",
                tint: BitOSTheme.error,
                action: onDelete
            )
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 4)
        .background(
            Capsule()
                .fill(MemeStudioSurface.floatingBar.opacity(0.96))
        )
        .overlay(
            Capsule()
                .strokeBorder(MemeStudioSurface.border, lineWidth: 1)
        )
        .shadow(color: .black.opacity(0.35), radius: 10, y: 4)
        .opacity(isGestureActive ? 0.28 : 1)
        .animation(.easeOut(duration: 0.15), value: isGestureActive)
    }

    private var divider: some View {
        Rectangle()
            .fill(Color.white.opacity(0.14))
            .frame(width: 0.75, height: 22)
            .padding(.horizontal, 2)
    }

    private func contextButton(
        symbol: String,
        label: String,
        tint: Color,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(tint)
                .frame(minWidth: 40, minHeight: 40)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

/// Crisp hairline center-snap alignment guides (vertical/horizontal
/// `BitOSTheme.accent` hairlines) displayed over the stage when dragging an
/// overlay near 50% X or 50% Y.
struct MemeStudioSnapGuides: View {
    let selectedOverlay: MemeOverlayUi?
    let isGestureActive: Bool

    static let snapTolerance: Float = 0.025

    static func shouldShowVerticalGuide(for overlay: MemeOverlayUi?, gestureActive: Bool) -> Bool {
        guard gestureActive, let overlay else { return false }
        return abs(overlay.x - 0.5) <= snapTolerance
    }

    static func shouldShowHorizontalGuide(for overlay: MemeOverlayUi?, gestureActive: Bool) -> Bool {
        guard gestureActive, let overlay else { return false }
        return abs(overlay.y - 0.5) <= snapTolerance
    }

    var body: some View {
        let showV = Self.shouldShowVerticalGuide(for: selectedOverlay, gestureActive: isGestureActive)
        let showH = Self.shouldShowHorizontalGuide(for: selectedOverlay, gestureActive: isGestureActive)

        ZStack {
            if showV {
                Rectangle()
                    .fill(BitOSTheme.accent.opacity(0.88))
                    .frame(width: 1)
                    .frame(maxHeight: .infinity)
            }
            if showH {
                Rectangle()
                    .fill(BitOSTheme.accent.opacity(0.88))
                    .frame(height: 1)
                    .frame(maxWidth: .infinity)
            }
            if showV && showH {
                Circle()
                    .fill(BitOSTheme.accent)
                    .frame(width: 7, height: 7)
            }
        }
        .allowsHitTesting(false)
        .animation(.easeOut(duration: 0.1), value: showV)
        .animation(.easeOut(duration: 0.1), value: showH)
    }
}
