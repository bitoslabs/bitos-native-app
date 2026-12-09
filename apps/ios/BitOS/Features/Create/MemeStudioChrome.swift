import SwiftUI

/// Dedicated dark neutral studio surface tokens used end-to-end across the
/// entire Meme Studio regardless of Light/Dark app theme (CapCut / IG Edits
/// standard) so colors, outlines, and grades read accurately.
enum MemeStudioSurface {
    static let canvasBackdrop = Color(red: 0.043, green: 0.043, blue: 0.059)    // #0B0B0F
    static let chromeBackground = Color(red: 0.071, green: 0.071, blue: 0.094)  // #121218
    static let elevated = Color(red: 0.110, green: 0.110, blue: 0.141)          // #1C1C24
    static let border = Color(red: 0.169, green: 0.169, blue: 0.212)            // #2B2B36
    static let pillBorder = Color(red: 0.180, green: 0.180, blue: 0.227)        // #2E2E3A
    static let disabledFill = Color(red: 0.137, green: 0.137, blue: 0.176)      // #23232D
    static let disabledText = Color(red: 0.486, green: 0.486, blue: 0.541)      // #7C7C8A
    static let textPrimary = Color(red: 0.957, green: 0.957, blue: 0.973)       // #F4F4F8
    static let textSecondary = Color(red: 0.627, green: 0.627, blue: 0.690)     // #A0A0B0
    static let floatingBar = Color(red: 0.095, green: 0.095, blue: 0.125)
}

/// Active studio mode for the single 48pt top bar segmented pill.
enum MemeStudioMode: String, CaseIterable, Identifiable, Sendable {
    case video = "Video"
    case gif = "GIF"
    case image = "Image"

    var id: String { rawValue }
}

/// Single sleek 48pt dark Studio Top Bar replacing the legacy 2-row chrome + mode pills:
/// - Left: `✕` Close (auto-saves draft silently) + subtle `Saved ✓` status pill/dot
/// - Center: Compact `[Video · GIF · Image]` segmented pill + `↩ Undo / ↪ Redo`
/// - Right: ONE primary BitOS accent pill (`Next` / `Export`)
struct MemeStudioTopBar: View {
    let activeMode: MemeStudioMode
    let draftSaveState: MemeEditorStore.DraftSaveState
    let canUndo: Bool
    let canRedo: Bool
    let canProceed: Bool
    let primaryLabel: String
    let onClose: () -> Void
    let onSelectMode: (MemeStudioMode) -> Void
    let onUndo: () -> Void
    let onRedo: () -> Void
    let onPrimary: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            // Left: Close + subtle draft save status
            HStack(spacing: 4) {
                Button(action: onClose) {
                    AppIcons.image(for: AppIcons.close)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(MemeStudioSurface.textPrimary)
                        .frame(width: 36, height: 36)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("Close editor")

                draftStatusBadge
            }

            Spacer(minLength: 4)

            // Center: Segmented [Video · GIF · Image] + Undo/Redo
            HStack(spacing: 6) {
                HStack(spacing: 2) {
                    ForEach(MemeStudioMode.allCases) { mode in
                        let isSelected = mode == activeMode
                        Button {
                            onSelectMode(mode)
                        } label: {
                            Text(mode.rawValue)
                                .font(.system(size: 11, weight: .bold))
                                .foregroundStyle(
                                    isSelected
                                        ? Color(red: 0.04, green: 0.04, blue: 0.06)
                                        : MemeStudioSurface.textSecondary
                                )
                                .padding(.horizontal, 9)
                                .padding(.vertical, 5)
                                .background(
                                    Capsule()
                                        .fill(isSelected ? BitOSTheme.accent : Color.clear)
                                )
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel("\(mode.rawValue) mode\(isSelected ? ", selected" : "")")
                    }
                }
                .padding(3)
                .background(Capsule().fill(MemeStudioSurface.elevated))
                .overlay(Capsule().strokeBorder(MemeStudioSurface.border, lineWidth: 1))

                if canUndo || canRedo {
                    HStack(spacing: 2) {
                        Button(action: onUndo) {
                            AppIcons.image(for: AppIcons.undo)
                                .font(.system(size: 13, weight: .semibold))
                                .foregroundStyle(
                                    canUndo
                                        ? MemeStudioSurface.textPrimary
                                        : MemeStudioSurface.disabledText.opacity(0.55)
                                )
                                .frame(width: 30, height: 32)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .disabled(!canUndo)
                        .accessibilityLabel("Undo")

                        Button(action: onRedo) {
                            AppIcons.image(for: AppIcons.redo)
                                .font(.system(size: 13, weight: .semibold))
                                .foregroundStyle(
                                    canRedo
                                        ? MemeStudioSurface.textPrimary
                                        : MemeStudioSurface.disabledText.opacity(0.55)
                                )
                                .frame(width: 30, height: 32)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .disabled(!canRedo)
                        .accessibilityLabel("Redo")
                    }
                }
            }

            Spacer(minLength: 4)

            // Right: ONE primary BitOS accent pill with crisp disabled contrast
            Button(action: onPrimary) {
                Text(primaryLabel)
                    .font(.system(size: 13, weight: .bold))
                    .foregroundStyle(canProceed ? Color.white : MemeStudioSurface.disabledText)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 7)
                    .background(
                        Capsule()
                            .fill(canProceed ? BitOSTheme.accent : MemeStudioSurface.disabledFill)
                    )
            }
            .buttonStyle(.plain)
            .disabled(!canProceed)
            .accessibilityLabel("\(primaryLabel) — open export and publish flow")
        }
        .padding(.horizontal, 10)
        .frame(height: 48)
        .background(MemeStudioSurface.chromeBackground)
        .overlay(alignment: .bottom) {
            Rectangle()
                .fill(MemeStudioSurface.border)
                .frame(height: 0.5)
        }
    }

    @ViewBuilder
    private var draftStatusBadge: some View {
        switch draftSaveState {
        case .saving:
            ProgressView()
                .controlSize(.mini)
                .tint(MemeStudioSurface.textSecondary)
                .accessibilityLabel("Saving draft")
        case .saved:
            HStack(spacing: 3) {
                Circle()
                    .fill(BitOSTheme.success)
                    .frame(width: 6, height: 6)
                Text("Saved ✓")
                    .font(.system(size: 10, weight: .semibold))
                    .foregroundStyle(MemeStudioSurface.textSecondary)
                    .lineLimit(1)
            }
            .padding(.horizontal, 6)
            .padding(.vertical, 3)
            .background(Capsule().fill(MemeStudioSurface.elevated))
            .accessibilityLabel("Draft saved")
        case .failed:
            Circle()
                .fill(BitOSTheme.warning)
                .frame(width: 7, height: 7)
                .accessibilityLabel("Draft save failed")
        case .idle:
            EmptyView()
        }
    }
}
