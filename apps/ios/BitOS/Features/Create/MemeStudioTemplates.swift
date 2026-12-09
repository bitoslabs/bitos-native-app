import SwiftUI

/// 1-Tap Meme Starter Templates empty state for the dark studio canvas:
/// 4 quick starter cards:
/// 1. `Classic Meme` (top + bottom bold outlined Impact text)
/// 2. `Caption Bar` (top caption bar layout)
/// 3. `Short Video / Bitz` (switches to 9:16 video mode)
/// 4. `Resume Draft` (when a saved draft exists) OR `Pick Media`
struct MemeStudioStarterGrid: View {
    let activeMode: MemeStudioMode
    let latestDraft: MemeProjectStore.SlotEntryUi?
    let onClassicMeme: () -> Void
    let onCaptionBar: () -> Void
    let onShortVideo: () -> Void
    let onPickMedia: () -> Void
    let onResumeDraft: (MemeProjectStore.SlotEntryUi) -> Void
    let onBrowseGifs: () -> Void
    let onBlankCanvas: () -> Void

    private let columns = [
        GridItem(.flexible(), spacing: 10),
        GridItem(.flexible(), spacing: 10),
    ]

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                VStack(spacing: 4) {
                    Text("Start creating")
                        .font(.system(size: 16, weight: .bold))
                        .foregroundStyle(MemeStudioSurface.textPrimary)
                    Text("Choose a starter layout or pick your own media")
                        .font(.system(size: 12))
                        .foregroundStyle(MemeStudioSurface.textSecondary)
                        .multilineTextAlignment(.center)
                }

                LazyVGrid(columns: columns, spacing: 10) {
                    starterCard(
                        icon: "textformat.size",
                        tint: BitOSTheme.accent,
                        title: "Classic Meme",
                        subtitle: "Top & bottom bold Impact",
                        action: onClassicMeme
                    )
                    starterCard(
                        icon: "rectangle.topthird.inset.filled",
                        tint: Color(hex: 0x06B6D4),
                        title: "Caption Bar",
                        subtitle: "Top bar meme layout",
                        action: onCaptionBar
                    )
                    starterCard(
                        icon: AppIcons.bitz,
                        tint: Color(hex: 0xEC4899),
                        title: "Short Video / Bitz",
                        subtitle: "Vertical 9:16 video",
                        action: onShortVideo
                    )
                    if let draft = latestDraft {
                        starterCard(
                            icon: "clock.arrow.circlepath",
                            tint: Color(hex: 0x10B981),
                            title: "Resume Draft",
                            subtitle: draft.label.isEmpty ? "Continue where you left off" : draft.label,
                            action: { onResumeDraft(draft) }
                        )
                    } else {
                        starterCard(
                            icon: AppIcons.photo,
                            tint: Color(hex: 0x3B82F6),
                            title: "Pick Media",
                            subtitle: activeMode == .video ? "Import video clips" : "Photos, videos & GIFs",
                            action: onPickMedia
                        )
                    }
                }
                .frame(maxWidth: 420)

                // Quick secondary row so Pick Media, Browse GIFs, and Blank Canvas
                // remain 1 tap away even when Resume Draft occupies card 4.
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        if latestDraft != nil {
                            secondaryPill(icon: AppIcons.photo, label: "Pick Media", action: onPickMedia)
                        }
                        secondaryPill(icon: AppIcons.gifLibrary, label: "Browse GIFs", action: onBrowseGifs)
                        secondaryPill(icon: "rectangle.on.rectangle", label: "Blank", action: onBlankCanvas)
                    }
                    .padding(.horizontal, 16)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 18)
            .frame(maxWidth: .infinity)
        }
        .scrollIndicators(.hidden)
    }

    private func starterCard(
        icon: String,
        tint: Color,
        title: String,
        subtitle: String,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 8) {
                HexIcon(
                    systemName: icon,
                    size: 36,
                    background: tint.opacity(0.18),
                    foreground: tint
                )
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.system(size: 13, weight: .bold))
                        .foregroundStyle(.white)
                        .lineLimit(1)
                    Text(subtitle)
                        .font(.system(size: 11))
                        .foregroundStyle(Color.white.opacity(0.62))
                        .lineLimit(2)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(12)
            .frame(maxWidth: .infinity, minHeight: 108, alignment: .topLeading)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(MemeStudioSurface.elevated)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .strokeBorder(MemeStudioSurface.border, lineWidth: 1)
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel("\(title) — \(subtitle)")
    }

    private func secondaryPill(icon: String, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 5) {
                Image(systemName: icon)
                    .font(.system(size: 11, weight: .semibold))
                Text(label)
                    .font(.system(size: 12, weight: .semibold))
            }
            .foregroundStyle(MemeStudioSurface.textPrimary)
            .padding(.horizontal, 12)
            .padding(.vertical, 7)
            .background(
                Capsule()
                    .fill(MemeStudioSurface.elevated)
            )
            .overlay(
                Capsule()
                    .strokeBorder(MemeStudioSurface.pillBorder, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
    }
}
