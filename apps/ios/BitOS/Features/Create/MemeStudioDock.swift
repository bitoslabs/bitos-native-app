import SwiftUI

/// Unified 6-category Meme Studio tool taxonomy consolidating the split
/// top-bar and bottom tools into scannable categories.
enum MemeStudioCategory: String, CaseIterable, Identifiable, Sendable {
    case media
    case text
    case stickers
    case audio
    case style
    case timeline

    var id: String { rawValue }

    var label: String {
        switch self {
        case .media: return "Media"
        case .text: return "Text"
        case .stickers: return "Stickers"
        case .audio: return "Audio"
        case .style: return "Style"
        case .timeline: return "Timeline"
        }
    }

    var symbol: String {
        switch self {
        case .media: return AppIcons.photo
        case .text: return AppIcons.textStyle
        case .stickers: return AppIcons.sticker
        case .audio: return AppIcons.sfx
        case .style: return AppIcons.looks
        case .timeline: return AppIcons.timeline
        }
    }

    /// Categories shown in the primary dock for the active mode:
    /// Video/GIF show all 6 (`Media · Text · Stickers · Audio · Style · Timeline`).
    /// Image mode omits `Timeline` so `More` sits cleanly as the 6th slot.
    static func visibleCategories(isTimelineMode: Bool) -> [MemeStudioCategory] {
        if isTimelineMode {
            return [.media, .text, .stickers, .audio, .style, .timeline]
        }
        return [.media, .text, .stickers, .audio, .style]
    }
}

/// Compact bottom Unified 6-Category Tool Dock (`.compact` phones).
struct MemeStudioDock: View {
    let isTimelineMode: Bool
    let activeCategory: MemeStudioCategory?
    let drawActive: Bool
    let isCategoryEnabled: (MemeStudioCategory) -> Bool
    let onSelectCategory: (MemeStudioCategory) -> Void
    let onOpenMore: () -> Void

    var body: some View {
        let categories = MemeStudioCategory.visibleCategories(isTimelineMode: isTimelineMode)
        HStack(spacing: 2) {
            ForEach(categories) { category in
                let isActive = activeCategory == category || (category == .style && drawActive)
                let enabled = isCategoryEnabled(category)
                Button {
                    onSelectCategory(category)
                } label: {
                    VStack(spacing: 3) {
                        Image(systemName: category.symbol)
                            .font(.system(size: 17, weight: isActive ? .bold : .medium))
                        Text(category.label)
                            .font(.system(size: 11, weight: .semibold))
                            .lineLimit(1)
                            .minimumScaleFactor(0.8)
                    }
                    .frame(maxWidth: .infinity, minHeight: 48)
                    .foregroundStyle(isActive ? BitOSTheme.accent : MemeStudioSurface.textSecondary)
                    .background(
                        RoundedRectangle(cornerRadius: 10, style: .continuous)
                            .fill(isActive ? BitOSTheme.accent.opacity(0.16) : Color.clear)
                    )
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .disabled(!enabled)
                .opacity(enabled ? 1 : 0.38)
                .accessibilityLabel(category.label)
            }

            Button(action: onOpenMore) {
                VStack(spacing: 3) {
                    Image(systemName: AppIcons.moreIcon)
                        .font(.system(size: 17, weight: .medium))
                    Text("More")
                        .font(.system(size: 11, weight: .semibold))
                        .lineLimit(1)
                }
                .frame(width: isTimelineMode ? 48 : nil)
                .frame(maxWidth: isTimelineMode ? nil : .infinity, minHeight: 48)
                .foregroundStyle(MemeStudioSurface.textSecondary)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("More tools")
        }
        .padding(.horizontal, 6)
        .padding(.vertical, 6)
        .background(MemeStudioSurface.chromeBackground)
        .overlay(alignment: .top) {
            Rectangle()
                .fill(MemeStudioSurface.border)
                .frame(height: 0.5)
        }
    }
}

/// 68pt Left Tool Rail for `.expanded` iPad Pro / iPad landscape workspaces.
struct MemeStudioToolRail: View {
    let isTimelineMode: Bool
    let selectedCategory: MemeStudioCategory
    let drawActive: Bool
    let isCategoryEnabled: (MemeStudioCategory) -> Bool
    let onSelectCategory: (MemeStudioCategory) -> Void
    let onOpenMore: () -> Void

    static let width: CGFloat = 68

    var body: some View {
        let categories = MemeStudioCategory.visibleCategories(isTimelineMode: isTimelineMode)
        VStack(spacing: 6) {
            ForEach(categories) { category in
                let isActive = selectedCategory == category || (category == .style && drawActive)
                let enabled = isCategoryEnabled(category)
                Button {
                    onSelectCategory(category)
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: category.symbol)
                            .font(.system(size: 18, weight: isActive ? .bold : .medium))
                        Text(category.label)
                            .font(.system(size: 10, weight: .semibold))
                            .lineLimit(1)
                            .minimumScaleFactor(0.8)
                    }
                    .frame(width: 56, height: 52)
                    .foregroundStyle(isActive ? BitOSTheme.accent : MemeStudioSurface.textSecondary)
                    .background(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .fill(isActive ? BitOSTheme.accent.opacity(0.16) : Color.clear)
                    )
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .disabled(!enabled)
                .opacity(enabled ? 1 : 0.38)
                .accessibilityLabel(category.label)
            }

            Spacer(minLength: 0)

            Button(action: onOpenMore) {
                VStack(spacing: 3) {
                    Image(systemName: AppIcons.moreIcon)
                        .font(.system(size: 17, weight: .medium))
                    Text("More")
                        .font(.system(size: 10, weight: .semibold))
                }
                .frame(width: 56, height: 48)
                .foregroundStyle(MemeStudioSurface.textSecondary)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("More tools")
        }
        .padding(.vertical, 10)
        .frame(width: Self.width)
        .frame(maxHeight: .infinity)
        .background(MemeStudioSurface.chromeBackground)
        .overlay(alignment: .trailing) {
            Rectangle()
                .fill(MemeStudioSurface.border)
                .frame(width: 0.5)
        }
    }
}

/// Live side Inspector / Tool Panel rendered on `.medium` (42% right pane) and
/// `.expanded` (320pt right pane) workspaces.
struct MemeStudioInspectorPanel: View {
    let category: MemeStudioCategory
    let activeMode: MemeStudioMode
    let drawMode: Bool
    let hasVideoClip: Bool
    let hasMedia: Bool
    let selectedOverlay: MemeOverlayUi?
    let onPickMedia: () -> Void
    let onBrowseGifs: () -> Void
    let onCanvasSettings: () -> Void
    let onAddText: () -> Void
    let onOpenMemeCaptions: () -> Void
    let onOpenStickers: () -> Void
    let onOpenGiphyStickers: () -> Void
    let onOpenSoundtrack: () -> Void
    let onOpenSfx: () -> Void
    let onOpenVolume: () -> Void
    let onOpenLooks: () -> Void
    let onToggleDraw: () -> Void
    let onOpenTimeline: () -> Void
    let onOpenTrim: () -> Void
    let onOpenSpeed: () -> Void
    let onOpenClips: () -> Void
    let onEditSelected: () -> Void
    let onOpenPrecision: () -> Void
    let onOpenExport: () -> Void
    let onOpenMore: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Image(systemName: category.symbol)
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(BitOSTheme.accent)
                    Text(category.label)
                        .font(.system(size: 15, weight: .bold))
                        .foregroundStyle(MemeStudioSurface.textPrimary)
                    Spacer(minLength: 0)
                }

                categoryActions

                if let selectedOverlay {
                    Divider().overlay(MemeStudioSurface.border)
                    selectedSummaryCard(selectedOverlay)
                }

                Divider().overlay(MemeStudioSurface.border)

                HStack(spacing: 8) {
                    studioDarkPill(
                        icon: AppIcons.save,
                        label: "Save copy",
                        enabled: hasMedia,
                        action: onOpenExport
                    )
                    studioDarkPill(
                        icon: AppIcons.moreIcon,
                        label: "More",
                        enabled: true,
                        action: onOpenMore
                    )
                }
            }
            .padding(14)
        }
        .background(MemeStudioSurface.chromeBackground)
    }

    @ViewBuilder
    private var categoryActions: some View {
        switch category {
        case .media:
            actionCard(
                icon: activeMode == .video ? AppIcons.video : AppIcons.photo,
                title: activeMode == .video ? "Add video clip" : (activeMode == .gif ? "Add GIF frames" : "Pick photo"),
                subtitle: "Import from your library",
                action: onPickMedia
            )
            actionCard(
                icon: AppIcons.gifLibrary,
                title: "Browse GIFs",
                subtitle: "Search trending animated GIFs",
                action: onBrowseGifs
            )
            actionCard(
                icon: "rectangle.on.rectangle",
                title: "Canvas & aspect",
                subtitle: "Ratio & background color",
                action: onCanvasSettings
            )

        case .text:
            actionCard(
                icon: AppIcons.textStyle,
                title: "Add text",
                subtitle: "Type directly on the canvas",
                accent: true,
                action: onAddText
            )
            actionCard(
                icon: AppIcons.captions,
                title: "Classic meme & captions",
                subtitle: "Top/bottom Impact or .srt/.vtt",
                action: onOpenMemeCaptions
            )

        case .stickers:
            actionCard(
                icon: AppIcons.sticker,
                title: "Emoji & sticker packs",
                subtitle: "Place scalable stickers on stage",
                accent: true,
                action: onOpenStickers
            )
            actionCard(
                icon: AppIcons.remix,
                title: "Giphy stickers",
                subtitle: "Animated transparent overlays",
                action: onOpenGiphyStickers
            )

        case .audio:
            actionCard(
                icon: AppIcons.musicNote,
                title: "Soundtrack",
                subtitle: hasVideoClip ? "Attach or browse sounds" : "Add a video clip first",
                enabled: hasVideoClip,
                action: onOpenSoundtrack
            )
            actionCard(
                icon: AppIcons.sfx,
                title: "Sound effects (SFX)",
                subtitle: hasVideoClip ? "Drop punchy cues on timeline" : "Available in Video mode",
                enabled: hasVideoClip,
                action: onOpenSfx
            )
            actionCard(
                icon: "speaker.wave.2",
                title: "Audio mix & volume",
                subtitle: "Balance clip & soundtrack levels",
                enabled: hasVideoClip,
                action: onOpenVolume
            )

        case .style:
            actionCard(
                icon: AppIcons.looks,
                title: "Looks & color grade",
                subtitle: hasMedia ? "Presets, brightness, contrast & crop" : "Add media first",
                enabled: hasMedia,
                action: onOpenLooks
            )
            actionCard(
                icon: AppIcons.pen,
                title: drawMode ? "Finish drawing" : "Freehand draw",
                subtitle: drawMode ? "Pen is active on stage" : "Sketch directly on the canvas",
                accent: drawMode,
                action: onToggleDraw
            )
            actionCard(
                icon: "rectangle.on.rectangle",
                title: "Canvas & ratio",
                subtitle: "9:16, 1:1, 4:5, 16:9 & backdrop",
                action: onCanvasSettings
            )

        case .timeline:
            actionCard(
                icon: AppIcons.timeline,
                title: "Open full timeline",
                subtitle: hasVideoClip ? "Multi-track clip & layer suite" : "Add a video clip first",
                accent: true,
                enabled: hasVideoClip,
                action: onOpenTimeline
            )
            actionCard(
                icon: "scissors",
                title: "Trim clip",
                subtitle: "Adjust in/out points",
                enabled: hasVideoClip,
                action: onOpenTrim
            )
            actionCard(
                icon: AppIcons.durationTimer,
                title: "Playback speed",
                subtitle: "Slow-mo or speed ramp",
                enabled: hasVideoClip,
                action: onOpenSpeed
            )
            actionCard(
                icon: AppIcons.video,
                title: "Clips & order",
                subtitle: "Reorder or replace takes",
                enabled: hasVideoClip,
                action: onOpenClips
            )
        }
    }

    private func selectedSummaryCard(_ overlay: MemeOverlayUi) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("SELECTED LAYER")
                .font(.system(size: 10, weight: .bold))
                .tracking(0.6)
                .foregroundStyle(MemeStudioSurface.textSecondary)
            HStack(spacing: 8) {
                if !overlay.isSticker && !overlay.isImage {
                    studioDarkPill(
                        icon: "pencil",
                        label: "Edit text",
                        accent: true,
                        enabled: true,
                        action: onEditSelected
                    )
                }
                studioDarkPill(
                    icon: "move",
                    label: "Move / Rotate",
                    enabled: true,
                    action: onOpenPrecision
                )
            }
        }
    }

    private func studioDarkPill(
        icon: String,
        label: String,
        accent: Bool = false,
        enabled: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 6) {
                Image(systemName: icon)
                    .font(.system(size: 11, weight: .bold))
                Text(label)
                    .font(.system(size: 12, weight: .semibold))
                    .lineLimit(1)
            }
            .foregroundStyle(accent ? BitOSTheme.accent : MemeStudioSurface.textPrimary)
            .padding(.horizontal, 12)
            .frame(height: 32)
            .background(
                Capsule().fill(accent ? BitOSTheme.accent.opacity(0.16) : MemeStudioSurface.elevated)
            )
            .overlay(
                Capsule().strokeBorder(
                    accent ? BitOSTheme.accent.opacity(0.45) : MemeStudioSurface.pillBorder,
                    lineWidth: 1
                )
            )
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.42)
    }

    private func actionCard(
        icon: String,
        title: String,
        subtitle: String,
        accent: Bool = false,
        enabled: Bool = true,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 12) {
                HexIcon(
                    systemName: icon,
                    size: 36,
                    background: accent ? BitOSTheme.accent.opacity(0.2) : MemeStudioSurface.elevated,
                    foreground: accent ? BitOSTheme.accent : MemeStudioSurface.textPrimary
                )
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(MemeStudioSurface.textPrimary)
                        .lineLimit(1)
                    Text(subtitle)
                        .font(.system(size: 11))
                        .foregroundStyle(MemeStudioSurface.textSecondary)
                        .lineLimit(2)
                }
                Spacer(minLength: 0)
            }
            .padding(10)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(MemeStudioSurface.elevated)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .strokeBorder(
                        accent ? BitOSTheme.accent.opacity(0.5) : MemeStudioSurface.border,
                        lineWidth: 1
                    )
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.42)
    }
}
