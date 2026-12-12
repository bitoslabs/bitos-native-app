import SwiftUI

// MARK: - Sticky Review Header

/// Sticky top bar for the Meme Studio Review & Post screen:
/// explicit Back button (preserves draft caption/tags/options), `"Review & Post"`
/// title, and a `0.5pt` `BitOSTheme.divider` bottom hairline.
struct MemeReviewTopBar: View {
    let title: String
    let canGoBack: Bool
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ZStack {
                HStack {
                    Button(action: onBack) {
                        HStack(spacing: 4) {
                            AppIcons.image(for: AppIcons.chevronLeft)
                                .font(.system(size: 15, weight: .semibold))
                            Text("Back")
                                .font(.system(size: 15, weight: .semibold))
                        }
                        .foregroundStyle(canGoBack ? BitOSTheme.accent : BitOSTheme.textTertiary)
                        .frame(minWidth: 44, minHeight: 44, alignment: .leading)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .disabled(!canGoBack)
                    .accessibilityLabel("Back to editor")

                    Spacer(minLength: 0)
                }

                Text(title)
                    .font(.system(size: 17, weight: .bold))
                    .foregroundStyle(BitOSTheme.textPrimary)
                    .lineLimit(1)
            }
            .padding(.horizontal, 16)
            .frame(height: 52)
            .background(BitOSTheme.background)

            Rectangle()
                .fill(BitOSTheme.divider)
                .frame(height: 0.5)
        }
    }
}

// MARK: - Hero Preview + Caption Card

/// Grouped `16pt` bordered card pairing the dark-framed media thumbnail
/// (with `"Edit cover"` pill for Video/GIF + format/duration/size meta pill)
/// alongside the Caption editor.
struct MemeReviewHeroCard: View {
    let store: MemeEditorStore
    @Binding var caption: String
    let onEditCover: () -> Void

    private var metaBadge: String {
        if store.isVideoMode {
            let secs = Int(store.timelineDurationMs) / 1000
            let clock = String(format: "%d:%02d", secs / 60, secs % 60)
            if let est = store.exportEstimate() {
                return "MP4 · \(clock) · \(est.label)"
            }
            return "MP4 · \(clock)"
        }
        if store.isGifMode {
            return "GIF · \(store.gifFramesCount)f"
        }
        return "Image"
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .top, spacing: 14) {
                ZStack(alignment: .bottom) {
                    MemePostPreviewThumb(store: store)
                        .frame(width: 94, height: 128)
                        .background(MemeStudioSurface.canvasBackdrop)
                        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .overlay(
                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                .strokeBorder(BitOSTheme.border.opacity(0.5), lineWidth: 1)
                        )

                    if store.isVideoMode || store.isGifMode {
                        Button(action: onEditCover) {
                            Text("Edit cover")
                                .font(.system(size: 10, weight: .bold))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(Capsule().fill(Color.black.opacity(0.72)))
                                .overlay(Capsule().strokeBorder(Color.white.opacity(0.22), lineWidth: 0.75))
                        }
                        .buttonStyle(.plain)
                        .padding(.bottom, 6)
                        .accessibilityLabel("Edit cover frame")
                    }
                }

                VStack(alignment: .leading, spacing: 6) {
                    HStack(spacing: 6) {
                        Text(metaBadge)
                            .font(.system(size: 11, weight: .semibold, design: .monospaced))
                            .foregroundStyle(BitOSTheme.textSecondary)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 3)
                            .background(Capsule().fill(BitOSTheme.surfaceElevated))
                        Spacer(minLength: 0)
                        Text("\(caption.count)/300")
                            .font(.system(size: 11, weight: .medium, design: .monospaced))
                            .foregroundStyle(caption.count >= 285 ? BitOSTheme.warning : BitOSTheme.textTertiary)
                    }

                    BitosField("Write a caption… #tag @mention", text: $caption, axis: .vertical)
                        .lineLimit(4, reservesSpace: true)
                        .onChange(of: caption) { _, value in
                            if value.count > 300 { caption = String(value.prefix(300)) }
                        }
                }
            }
        }
        .padding(14)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(BitOSTheme.surface)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(BitOSTheme.border.opacity(0.45), lineWidth: 1)
        )
    }
}

// MARK: - Actionable Preflight Readiness Banner

/// Plain-language preflight readiness banner showing green `"Ready to publish"`
/// when all checks pass, or clear amber/red actionable rows (with 1-tap
/// `"Switch to 720p"` / `"Auto"` fixes when over the publish cap).
struct MemePreflightReadinessBanner: View {
    let isSignedIn: Bool
    let hasMedia: Bool
    let restoreIncomplete: Bool
    let overSizeLabel: String?
    let relayCount: Int
    let onSwitch720p: () -> Void
    let onSwitchAuto: () -> Void

    var isReady: Bool {
        isSignedIn && hasMedia && !restoreIncomplete && overSizeLabel == nil
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            if isReady {
                HStack(spacing: 10) {
                    Image(systemName: AppIcons.checkCircle)
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundStyle(BitOSTheme.success)
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Ready to publish")
                            .font(.system(size: 14, weight: .bold))
                            .foregroundStyle(BitOSTheme.textPrimary)
                        Text("Media verified before signing · \(relayCount) write relays connected")
                            .font(.system(size: 12))
                            .foregroundStyle(BitOSTheme.textSecondary)
                    }
                    Spacer(minLength: 0)
                }
            } else {
                HStack(spacing: 8) {
                    Image(systemName: AppIcons.warningTriangle)
                        .font(.system(size: 15, weight: .bold))
                        .foregroundStyle(BitOSTheme.warning)
                    Text("Action needed before posting")
                        .font(.system(size: 13, weight: .bold))
                        .foregroundStyle(BitOSTheme.textPrimary)
                    Spacer(minLength: 0)
                }

                if let overSizeLabel {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Estimated file (\(overSizeLabel)) exceeds the publish limit. Lower quality or use Auto:")
                            .font(.system(size: 12))
                            .foregroundStyle(BitOSTheme.textSecondary)
                        HStack(spacing: 8) {
                            AppChip(
                                title: "Switch to 720p",
                                brand: true,
                                leadingSymbol: "sparkles",
                                onClick: onSwitch720p
                            )
                            AppChip(
                                title: "Auto",
                                brand: false,
                                onClick: onSwitchAuto
                            )
                        }
                    }
                }

                if !hasMedia {
                    blockerRow(
                        icon: AppIcons.photo,
                        text: "Add media or text first before posting."
                    )
                }

                if restoreIncomplete {
                    blockerRow(
                        icon: AppIcons.warningTriangle,
                        text: "Some clips are still restoring — reopen your draft to retry."
                    )
                }

                if !isSignedIn {
                    blockerRow(
                        icon: AppIcons.user,
                        text: "Sign in on the You tab to post. You can still save to your device below."
                    )
                }
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(isReady ? BitOSTheme.success.opacity(0.10) : BitOSTheme.warning.opacity(0.10))
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(
                    isReady ? BitOSTheme.success.opacity(0.35) : BitOSTheme.warning.opacity(0.4),
                    lineWidth: 1
                )
        )
    }

    private func blockerRow(icon: String, text: String) -> some View {
        HStack(alignment: .top, spacing: 8) {
            AppIcons.image(for: icon)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(BitOSTheme.warning)
                .padding(.top, 2)
            Text(text)
                .font(.system(size: 12))
                .foregroundStyle(BitOSTheme.textSecondary)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}

// MARK: - Export & Quality Card

/// Grouped `16pt` bordered card with `AppChip` selectors for Auto / Resolution /
/// Quality + live estimated MB and green/amber `Fits` badge.
struct MemeReviewExportCard: View {
    let store: MemeEditorStore

    private static let resolutions = [
        ("P1080", "1080p"),
        ("P720", "720p"),
        ("P480", "480p"),
    ]
    private static let qualities = [
        ("HIGH", "High"),
        ("MEDIUM", "Balanced"),
        ("LOW", "Compact"),
    ]

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("EXPORT & QUALITY")
                    .font(.system(size: 11, weight: .bold))
                    .tracking(0.6)
                    .foregroundStyle(BitOSTheme.textTertiary)
                Spacer(minLength: 0)
                if store.isVideoMode, let est = store.exportEstimate() {
                    let fits = !store.exportPresetManual || est.fits
                    HStack(spacing: 4) {
                        Circle()
                            .fill(fits ? BitOSTheme.success : BitOSTheme.warning)
                            .frame(width: 6, height: 6)
                        Text("\(est.label) · \(fits ? "Fits" : "Over limit")")
                            .font(.system(size: 11, weight: .bold))
                            .foregroundStyle(fits ? BitOSTheme.successText : BitOSTheme.warningText)
                    }
                    .padding(.horizontal, 8)
                    .padding(.vertical, 3)
                    .background(
                        Capsule().fill((fits ? BitOSTheme.success : BitOSTheme.warning).opacity(0.14))
                    )
                }
            }

            if store.isVideoMode {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        AppChip(
                            title: "Auto",
                            active: !store.exportPresetManual,
                            onClick: { store.pickAutoExportPreset() }
                        )
                        ForEach(Self.resolutions, id: \.0) { id, label in
                            AppChip(
                                title: label,
                                active: store.exportPresetManual && store.exportPreset.resolution == id,
                                onClick: { store.pickExportPreset(resolution: id, quality: store.exportPreset.quality) }
                            )
                        }
                    }
                }
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(Self.qualities, id: \.0) { id, label in
                            AppChip(
                                title: label,
                                active: store.exportPresetManual && store.exportPreset.quality == id,
                                onClick: { store.pickExportPreset(resolution: store.exportPreset.resolution, quality: id) }
                            )
                        }
                    }
                }
            } else {
                HStack(spacing: 8) {
                    HexIcon(
                        systemName: store.isGifMode ? AppIcons.gifFilm : AppIcons.photo,
                        size: 34,
                        background: BitOSTheme.accent.opacity(0.14),
                        foreground: BitOSTheme.accent
                    )
                    VStack(alignment: .leading, spacing: 2) {
                        Text(store.isGifMode ? "Animated GIF" : "Full-resolution image")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(BitOSTheme.textPrimary)
                        Text(store.isGifMode
                             ? "\(store.gifFramesCount) frames · optimized for smooth looping"
                             : "Lossless PNG · crisp text outlines and stickers")
                            .font(.system(size: 11))
                            .foregroundStyle(BitOSTheme.textSecondary)
                    }
                    Spacer(minLength: 0)
                }
            }
        }
        .padding(14)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(BitOSTheme.surface)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(BitOSTheme.border.opacity(0.45), lineWidth: 1)
        )
    }
}

// MARK: - Tags & Discovery Card

/// Grouped `16pt` bordered card with tag input, removable `AppChip` pills,
/// and quick-add creator tags (`#meme`, `#bitz`, `#nostr`).
struct MemeReviewTagsCard: View {
    @Binding var tags: [String]
    let captionHashtags: Set<String>
    @State private var tagInput = ""

    private static let maxTags = 8
    private static let quickTags = ["meme", "bitz", "nostr"]

    var body: some View {
        let existing = Set(tags).union(captionHashtags)
        let recent = RecentHashtagsStore.shared.suggestions(exclude: Array(existing))
        let quickSuggestions = (Self.quickTags.filter { !existing.contains($0) } + recent)
            .reduce(into: [String]()) { acc, tag in
                if !acc.contains(tag) { acc.append(tag) }
            }

        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("TAGS & DISCOVERY")
                    .font(.system(size: 11, weight: .bold))
                    .tracking(0.6)
                    .foregroundStyle(BitOSTheme.textTertiary)
                Spacer(minLength: 0)
                Text("\(tags.count)/\(Self.maxTags)")
                    .font(.system(size: 11, design: .monospaced))
                    .foregroundStyle(BitOSTheme.textTertiary)
            }

            if !tags.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(tags, id: \.self) { tag in
                            AppChip(
                                title: "#\(tag)",
                                brand: true,
                                onRemove: { tags.removeAll { $0 == tag } }
                            )
                        }
                    }
                }
            }

            HStack(spacing: 8) {
                Image(systemName: AppIcons.hashtag)
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(BitOSTheme.textSecondary)
                BitosField("Add tag and press space", text: $tagInput, size: .small)
                    .onSubmit(commitTag)
                    .onChange(of: tagInput) { _, value in
                        if value.hasSuffix(" ") { commitTag() }
                    }
            }

            if !quickSuggestions.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(quickSuggestions.prefix(8), id: \.self) { tag in
                            AppChip(
                                title: "#\(tag)",
                                brand: false,
                                leadingSymbol: AppIcons.add,
                                onClick: { addTag(tag) }
                            )
                        }
                    }
                }
            }
        }
        .padding(14)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(BitOSTheme.surface)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(BitOSTheme.border.opacity(0.45), lineWidth: 1)
        )
    }

    private func commitTag() {
        let cleaned = tagInput
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "#", with: "")
            .lowercased()
        tagInput = ""
        addTag(cleaned)
    }

    private func addTag(_ tag: String) {
        guard !tag.isEmpty, !tags.contains(tag), tags.count < Self.maxTags else { return }
        tags.append(tag)
    }
}

// MARK: - Sticky Bottom Action Bar

/// Pinned bottom bar with `0.5pt` top divider:
/// - Primary BitOS accent button: **`Post to BitOS`** (shows live progress stage while running)
/// - Secondary outlined button: **`Save to device`** (always works even when signed out)
struct MemeReviewBottomBar: View {
    let canPost: Bool
    let canSave: Bool
    let isPublishing: Bool
    let progressLabel: String?
    let exportState: MemeExportState
    let onPost: () -> Void
    let onSaveToDevice: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            Rectangle()
                .fill(BitOSTheme.divider)
                .frame(height: 0.5)

            VStack(spacing: 8) {
                HStack(spacing: 10) {
                    Button(action: onSaveToDevice) {
                        HStack(spacing: 6) {
                            if exportState == .saving {
                                ProgressView()
                                    .controlSize(.mini)
                            } else if case .saved = exportState {
                                Image(systemName: AppIcons.checkCircle)
                                    .font(.system(size: 14, weight: .semibold))
                                    .foregroundStyle(BitOSTheme.success)
                            } else {
                                Image(systemName: AppIcons.save)
                                    .font(.system(size: 14, weight: .semibold))
                            }
                            Text(saveButtonTitle)
                                .font(.system(size: 14, weight: .semibold))
                                .lineLimit(1)
                        }
                        .foregroundStyle(canSave ? BitOSTheme.textPrimary : BitOSTheme.textTertiary)
                        .frame(maxWidth: .infinity, minHeight: 46)
                        .background(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .fill(BitOSTheme.surfaceElevated)
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .strokeBorder(BitOSTheme.border.opacity(0.75), lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                    .disabled(!canSave || exportState == .saving)
                    .accessibilityLabel("Save to device")

                    Button(action: onPost) {
                        HStack(spacing: 8) {
                            if isPublishing {
                                ProgressView()
                                    .controlSize(.small)
                                    .tint(.white)
                            }
                            Text(isPublishing ? (progressLabel ?? "Publishing…") : "Post to BitOS")
                                .font(.system(size: 15, weight: .bold))
                                .lineLimit(1)
                        }
                        .foregroundStyle(canPost || isPublishing ? Color.white : BitOSTheme.textTertiary)
                        .frame(maxWidth: .infinity, minHeight: 46)
                        .background(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .fill(canPost || isPublishing ? BitOSTheme.accent : BitOSTheme.surfaceElevated)
                        )
                    }
                    .buttonStyle(.plain)
                    .disabled(!canPost || isPublishing)
                    .accessibilityLabel("Post to BitOS")
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .adaptiveReadableWidth()
            .background(BitOSTheme.surface)
        }
    }

    private var saveButtonTitle: String {
        switch exportState {
        case .saving: return "Saving…"
        case .saved, .savedAdjusted: return "Saved ✓"
        case .failed, .idle: return "Save to device"
        }
    }
}
