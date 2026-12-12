import SwiftUI
import BusinessCore

/// Prototype publish flow (`#/create-details` → `#/create-review`): the
/// editor's "Next · post details" lands here; details collect the post
/// facts, preflight shows the REAL checklist and runs the existing
/// upload→sign→relay pipeline. Nothing is signed before the media upload
/// hash-verifies (repo safety rule) — the preflight copy says so.
struct MemePostFlowView: View {
    @Environment(\.dismiss) private var dismissFlow
    @Environment(AppEnvironment.self) private var environment
    @Bindable var store: MemeEditorStore
    let identity: IdentityStore
    let publisher: NotePublisher
    /** M4b remix lineage carried from the editor handoff, if any. */
    let remixSeed: MemeRemixSeed?
    /** MSU-050..052 publish-vs-export copy (explainer, verbs, result card). */
    let copy: StudioPublishCopy
    let onPublished: () -> Void
    /** MSU-052 post-publish result card follow-ons. */
    let onSharePost: () -> Void
    let onMakeAnother: () -> Void
    @State private var path: [FlowStep] = []

    init(
        store: MemeEditorStore,
        identity: IdentityStore,
        publisher: NotePublisher,
        remixSeed: MemeRemixSeed? = nil,
        copy: StudioPublishCopy = .decode(),
        onPublished: @escaping () -> Void,
        onSharePost: @escaping () -> Void = {},
        onMakeAnother: @escaping () -> Void = {}
    ) {
        self.store = store
        self.identity = identity
        self.publisher = publisher
        self.remixSeed = remixSeed
        self.copy = copy
        self.onPublished = onPublished
        self.onSharePost = onSharePost
        self.onMakeAnother = onMakeAnother
    }

    enum FlowStep: Hashable { case preflight, publishing, queue }

    var body: some View {
        NavigationStack(path: $path) {
            MemePostDetailsView(
                draft: $store.postDraft,
                store: store,
                identity: identity,
                onBack: { dismissFlow() },
                onEditCover: { dismissFlow() },
                onPost: {
                    beginPublish()
                    path.append(.publishing)
                },
                onSaveToDevice: {
                    store.exportActiveAssetToPhotos()
                }
            )
            .navigationDestination(for: FlowStep.self) { step in
                switch step {
                case .preflight:
                    MemePreflightView(
                        store: store,
                        identity: identity,
                        draft: store.postDraft,
                        copy: copy,
                        richTokens: { content in
                            ((environment.businessCore as? FrameworkBusinessCoreClient)?
                                .bridgeForFollowing() ?? BusinessCoreBridge())
                                .richTokens(content: content)
                        },
                        onSignAndPublish: {
                            beginPublish()
                            path.append(.publishing)
                        }
                    )
                case .publishing:
                    MemePublishingView(
                        store: store,
                        publisher: publisher,
                        copy: copy,
                        onRetry: { beginPublish() },
                        onLater: { dismissFlow() },
                        onPublished: onPublished,
                        onSharePost: onSharePost,
                        onMakeAnother: onMakeAnother,
                        onOpenQueue: { path.append(.queue) }
                    )
                case .queue:
                    MemeRecoveryQueueView(
                        store: store,
                        identity: identity,
                        publisher: publisher,
                        onRetry: { job in
                            let bridge = (environment.businessCore as? FrameworkBusinessCoreClient)?
                                .bridgeForFollowing() ?? BusinessCoreBridge()
                            store.resumePublish(jobId: job, identity: identity, publisher: publisher, bridge: bridge)
                            path = [.publishing]
                        }
                    )
                }
            }
        }
        .preferredColorScheme(nil)
        .navigationBarBackButtonHidden(!path.isEmpty)
        // MST draft persistence: the draft lives in the editor session
        // (store), so a cover-edit round trip never loses the caption.
        // Seed a bitz remix lineage once, on first entry.
        .task {
            if store.postDraft.remixOf.isEmpty, let remixSeed {
                store.postDraft = MemePostDraft(remix: remixSeed)
            }
        }
    }

    /// Runs the REAL pipeline (render → hash-verified upload → sign →
    /// relay); the publishing screen's stepper tracks store.publishStep.
    private func beginPublish() {
        publisher.dismiss()
        let bridge = (environment.businessCore as? FrameworkBusinessCoreClient)?
            .bridgeForFollowing() ?? BusinessCoreBridge()
        let draft = store.postDraft
        RecentHashtagsStore.shared.record(
            used: Array(draft.captionHashtags) + draft.tags
        )
        store.publishActiveAsset(
            caption: draft.caption,
            altText: draft.altText,
            contentWarningReason: draft.contentWarningOn ? draft.contentWarningReason : nil,
            remixEventId: draft.remixOf,
            remixAuthor: draft.remixAuthor,
            remixRelays: draft.remixRelays,
            remixLabel: draft.remixLabel,
            license: draft.license.rawValue,
            extraTags: draft.extraTags,
            powBits: Int32(draft.powBits),
            identity: identity,
            publisher: publisher,
            bridge: bridge
        )
    }
}

/// The post facts the details screen collects (prototype CreateJob subset
/// that ships real protocol effects today; splits/PoW/schedule stay wave 4).
struct MemePostDraft {
    var caption = ""
    var altText = ""
    /// Explicit t-tags (beyond caption #hashtags), ≤ 8, deduped.
    var tags: [String] = []
    var audience: MemeAudience = .everyone
    var allowZaps = false
    var allowRemix = true
    var contentWarningOn = false
    var contentWarningReason = "Sensitive content"
    /// Shared `license` tag vocabulary (RemixRules.LICENSES).
    var license: MemeLicense = .cc0
    /// Optional remix lineage (MST-042): manual source event + author.
    var remixOf = ""
    var remixAuthor = ""
    /// Relay hints for the remix tag (source-tag relays + write relays, ≤3).
    var remixRelays: [String] = []
    /// Source author label — feeds the `attribution` credit on publish.
    var remixLabel = ""
    /// MST post-details PoW pick (NIP-13 difficulty, 0 = off) — mined
    /// after the media upload, before anything is signed.
    var powBits = 0

    /// M4b: a bitz handoff prefills the lineage and picks the web studio's
    /// remix default license (CC-BY-4.0) instead of CC0.
    init(remix seed: MemeRemixSeed? = nil) {
        guard let seed else { return }
        remixOf = seed.eventId
        remixAuthor = seed.pubkey
        remixRelays = seed.relays
        remixLabel = seed.label
        license = .ccBy
    }

    /// Caption #hashtags (the composer already derives these itself).
    var captionHashtags: Set<String> {
        var found = Set<String>()
        for word in caption.split(whereSeparator: { $0.isWhitespace }) where word.hasPrefix("#") {
            let tag = word.dropFirst().lowercased()
            if !tag.isEmpty { found.insert(String(tag)) }
        }
        return found
    }

    /// Extra event tags for the publish call: explicit t-tags the caption
    /// doesn't already carry, the license tag, and — when Zap settings is
    /// off — the shared advisory `bitz:zaps` marker our cards honor.
    var extraTags: [[String]] {
        var seen = captionHashtags
        var tags: [[String]] = []
        for tag in self.tags where !seen.contains(tag) {
            seen.insert(tag)
            tags.append(["t", tag])
        }
        tags.append(["license", license.rawValue])
        if !allowZaps { tags.append(["bitz:zaps", "off"]) }
        return tags
    }
}

enum MemeAudience: String, CaseIterable {
    case everyone, followers, dm

    var label: String {
        switch self {
        case .everyone: return "Everyone"
        case .followers: return "Followers"
        case .dm: return "You + DMs"
        }
    }

    var next: MemeAudience {
        switch self {
        case .everyone: return .followers
        case .followers: return .dm
        case .dm: return .everyone
        }
    }
}

enum MemeLicense: String, CaseIterable {
    case cc0 = "CC0-1.0"
    case ccBy = "CC-BY-4.0"
    case nostrOnly = "bitz/all-reserved"

    var label: String {
        switch self {
        case .cc0: return "CC0 (public)"
        case .ccBy: return "CC-BY"
        case .nostrOnly: return "Nostr only"
        }
    }

    var note: String {
        switch self {
        case .cc0:
            return "CC0 — anyone can remix, reuse and commercialize. Maximum spread, maximum remixes."
        case .ccBy:
            return "CC-BY — reuse allowed with attribution. The remix chain keeps your npub attached."
        case .nostrOnly:
            return "Nostr only — relays may mirror, but the license tag asks apps to block external reuploads."
        }
    }
}

// MARK: - Review & Post (pro creator review, export & preflight surface)

private struct MemePostDetailsView: View {
    @Binding var draft: MemePostDraft
    let store: MemeEditorStore
    let identity: IdentityStore
    let onBack: () -> Void
    /// Cover "Edit" — drop the flow and land back on the editor stage,
    /// where the video scrub row's "Set cover" lives.
    let onEditCover: () -> Void
    let onPost: () -> Void
    let onSaveToDevice: () -> Void

    @Environment(\.bitosLayoutMetrics) private var layoutMetrics
    /// Last remixable license the chips held, so the Allow-remix switch can
    /// restore it after "Nostr only" (the switch and the chips are two views
    /// of the same `license` tag).
    @State private var lastRemixableLicense: MemeLicense = .cc0

    private var hasMedia: Bool {
        store.activeAsset != nil || store.isBlankDesign ||
            (store.gifFramesCount > 0 || (store.isBlankGif && store.blankGifHasContent)) ||
            (store.videoClipData != nil && store.blankVideoHasContent)
    }

    private var restoreIncomplete: Bool {
        store.isVideoMode && store.timelineRestoreDroppedClips > 0
    }

    private var overSizeLabel: String? {
        guard store.isVideoMode, store.exportPresetManual,
              let est = store.exportEstimate(), !est.fits else { return nil }
        return est.label
    }

    private var isPublishing: Bool {
        store.publishState == .uploading || store.publishState == .publishing
    }

    private var canPost: Bool {
        identity.account != nil && hasMedia && !restoreIncomplete && overSizeLabel == nil && !isPublishing
    }

    private var liveProgressLabel: String? {
        guard isPublishing else { return nil }
        switch store.publishStep {
        case .render, .none: return "Exporting…"
        case .hash, .upload: return "Uploading…"
        case .verify: return "Verifying…"
        case .build, .sign, .relay, .confirm: return "Publishing…"
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            MemeReviewTopBar(
                title: "Review & Post",
                canGoBack: !isPublishing,
                onBack: onBack
            )

            ScrollView {
                if layoutMetrics.isDualPane {
                    HStack(alignment: .top, spacing: 20) {
                        VStack(alignment: .leading, spacing: 14) {
                            heroAndPreflightColumn
                        }
                        .frame(maxWidth: .infinity)

                        VStack(alignment: .leading, spacing: 14) {
                            tagsAndOptionsColumn
                        }
                        .frame(maxWidth: .infinity)
                    }
                    .padding(.horizontal, 24)
                    .padding(.vertical, 16)
                    .frame(maxWidth: 1040)
                    .frame(maxWidth: .infinity)
                } else {
                    VStack(alignment: .leading, spacing: 14) {
                        heroAndPreflightColumn
                        tagsAndOptionsColumn
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 14)
                    .adaptiveReadableWidth()
                }
            }
            .scrollDismissesKeyboard(.interactively)

            MemeReviewBottomBar(
                canPost: canPost,
                canSave: hasMedia,
                isPublishing: isPublishing,
                progressLabel: liveProgressLabel,
                exportState: store.exportState,
                onPost: onPost,
                onSaveToDevice: onSaveToDevice
            )
        }
        .background(BitOSTheme.background)
        .toolbar(.hidden, for: .navigationBar)
        .onChange(of: draft.license) { _, new in
            if new != .nostrOnly { lastRemixableLicense = new }
        }
    }

    @ViewBuilder
    private var heroAndPreflightColumn: some View {
        MemeReviewHeroCard(
            store: store,
            caption: $draft.caption,
            onEditCover: onEditCover
        )

        MemePreflightReadinessBanner(
            isSignedIn: identity.account != nil,
            hasMedia: hasMedia,
            restoreIncomplete: restoreIncomplete,
            overSizeLabel: overSizeLabel,
            relayCount: DefaultRelays.writeUrls.count,
            onSwitch720p: { store.pickExportPreset(resolution: "P720", quality: "MEDIUM") },
            onSwitchAuto: { store.pickAutoExportPreset() }
        )

        MemeReviewExportCard(store: store)
    }

    @ViewBuilder
    private var tagsAndOptionsColumn: some View {
        MemeReviewTagsCard(
            tags: $draft.tags,
            captionHashtags: draft.captionHashtags
        )

        publishingOptionsCard
    }

    // ── Grouped Publishing Options Card ───────────────────────────────

    private var publishingOptionsCard: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text("PUBLISHING OPTIONS")
                .font(.system(size: 11, weight: .bold))
                .tracking(0.6)
                .foregroundStyle(BitOSTheme.textTertiary)
                .padding(.horizontal, 14)
                .padding(.top, 14)
                .padding(.bottom, 8)

            if !draft.remixOf.isEmpty || store.soundtrackRow != nil {
                attributionBanner
                    .padding(.horizontal, 14)
                    .padding(.bottom, 10)
                Rectangle()
                    .fill(BitOSTheme.divider)
                    .frame(height: 0.5)
                    .padding(.leading, 14)
            }

            Toggle(isOn: $draft.allowZaps) {
                DetailRow(
                    icon: AppIcons.zap,
                    tint: BitOSTheme.zap,
                    title: "Allow zaps",
                    subtitle: "Let viewers send Lightning zaps on this post"
                )
            }
            .tint(BitOSTheme.accent)
            .padding(.horizontal, 14)
            .padding(.vertical, 10)

            optionDivider

            Toggle(isOn: allowRemixBinding) {
                DetailRow(
                    icon: "arrow.triangle.2.circlepath",
                    tint: BitOSTheme.cyan,
                    title: "Allow remixes",
                    subtitle: "Others can remix with automatic attribution"
                )
            }
            .tint(BitOSTheme.accent)
            .padding(.horizontal, 14)
            .padding(.vertical, 10)

            optionDivider

            Toggle(isOn: $draft.contentWarningOn) {
                DetailRow(
                    icon: AppIcons.eyeClosed,
                    tint: BitOSTheme.warning,
                    title: "Content warning",
                    subtitle: "Hide media behind a tap-to-reveal warning"
                )
            }
            .tint(BitOSTheme.accent)
            .padding(.horizontal, 14)
            .padding(.vertical, 10)

            optionDivider

            VStack(alignment: .leading, spacing: 8) {
                Text("License")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(BitOSTheme.textPrimary)
                HStack(spacing: 6) {
                    ForEach(MemeLicense.allCases, id: \.rawValue) { license in
                        AppChip(
                            title: license.label,
                            active: draft.license == license,
                            onClick: { draft.license = license }
                        )
                    }
                }
                Text(draft.license.note)
                    .font(.system(size: 11))
                    .foregroundStyle(BitOSTheme.textTertiary)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 10)

            optionDivider

            VStack(alignment: .leading, spacing: 6) {
                HStack {
                    DetailRow(
                        icon: AppIcons.shieldCheck,
                        tint: BitOSTheme.accent,
                        title: "Proof of work",
                        subtitle: "Optional anti-spam stamp mined before signing"
                    )
                    if draft.powBits > 0 {
                        PowBadge(difficulty: draft.powBits)
                    }
                }
                PowDifficultySelector(target: $draft.powBits)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 10)

            optionDivider

            VStack(alignment: .leading, spacing: 6) {
                Text("Alt text (optional)")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(BitOSTheme.textSecondary)
                BitosField("Describe the image or video for accessibility", text: $draft.altText, size: .small)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 12)
        }
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(BitOSTheme.surface)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(BitOSTheme.border.opacity(0.45), lineWidth: 1)
        )
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }

    private var optionDivider: some View {
        Rectangle()
            .fill(BitOSTheme.divider)
            .frame(height: 0.5)
            .padding(.leading, 56)
    }

    private var attributionBanner: some View {
        HStack(spacing: 8) {
            HexIcon(
                systemName: !draft.remixOf.isEmpty ? AppIcons.remix : AppIcons.musicNote,
                size: 30,
                background: BitOSTheme.accent.opacity(0.16),
                foreground: BitOSTheme.accent
            )
            VStack(alignment: .leading, spacing: 1) {
                Text(!draft.remixOf.isEmpty ? "Remix attribution included" : "Soundtrack attribution included")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(BitOSTheme.textPrimary)
                Text(!draft.remixLabel.isEmpty
                     ? "Crediting \(draft.remixLabel)"
                     : (store.soundtrackRow?.label ?? "Original creator credited automatically"))
                    .font(.system(size: 11))
                    .foregroundStyle(BitOSTheme.textSecondary)
                    .lineLimit(1)
            }
            Spacer(minLength: 0)
        }
        .padding(10)
        .background(
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(BitOSTheme.surfaceElevated)
        )
    }

    /// Allow-remix and the license chips are the same `license` tag seen two
    /// ways: off is exactly "Nostr only" (bitz/all-reserved), on restores the
    /// last remixable code the chips held.
    private var allowRemixBinding: Binding<Bool> {
        Binding(
            get: { draft.license != .nostrOnly },
            set: { allow in
                if allow {
                    draft.license = lastRemixableLicense
                } else {
                    if draft.license != .nostrOnly { lastRemixableLicense = draft.license }
                    draft.license = .nostrOnly
                }
            }
        )
    }
}

// MARK: - Preflight (prototype `#/create-review`)

private struct MemePreflightView: View {
    @Environment(\.dismiss) private var dismissFlow
    let store: MemeEditorStore
    let identity: IdentityStore
    let draft: MemePostDraft
    /** MSU-051: the review order, stated once so the screen's shape is
     *  predictable (preview → caption → tags → safety → publish). */
    var copy: StudioPublishCopy = .decode()
    /// NIP-27 rich tokens for the caption preview (bridge seam — the same
    /// tokenizer the feed cards render with).
    let richTokens: (String) -> String
    let onSignAndPublish: () -> Void
    @State private var captionRichJson = "[]"

    private var busy: Bool {
        store.publishState == .uploading || store.publishState == .publishing
    }

    /// Kind + media facts for the summary card.
    private var mediaSummary: String {
        if store.isVideoMode {
            return "Video · \(clock(store.timelineDurationMs)) · \(store.clips.count) clip\(store.clips.count == 1 ? "" : "s")"
        }
        if store.isGifMode {
            return "GIF · \(store.gifFramesCount) frames"
        }
        return "Image meme"
    }

    private func clock(_ ms: Int64) -> String {
        String(format: "%d:%02d", Int(ms / 1000) / 60, Int(ms / 1000) % 60)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BitOSTheme.Spacing.md) {
                // MSU-051: the review order, stated once.
                Text(copy.reviewSteps.map(\.title).joined(separator: "  ·  "))
                    .font(.system(size: 11, design: .monospaced))
                    .foregroundStyle(BitOSTheme.textTertiary)
                // Summary card: thumb + kind + imeta facts, with the caption
                // rendered under the facts exactly as the feed card will
                // show it.
                HStack(alignment: .top, spacing: BitOSTheme.Spacing.md) {
                    MemePostPreviewThumb(store: store)
                        .frame(width: 64, height: 96)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(mediaSummary)
                            .font(.subheadline.weight(.bold))
                        Text("kind \(kindLabel) · imeta dims + sha256 pinned at upload\(draft.contentWarningOn ? " · CW on" : "")")
                            .font(.caption)
                            .foregroundStyle(BitOSTheme.textSecondary)
                        if !draft.caption.isEmpty {
                            ExpandableRichText(json: captionRichJson)
                        }
                    }
                    Spacer(minLength: 0)
                }
                .padding(BitOSTheme.Spacing.md)
                .background(BitOSTheme.surface)
                .clipShape(RoundedRectangle(cornerRadius: BitOSTheme.Radius.sm))
                .task(id: draft.caption) {
                    captionRichJson = richTokens(draft.caption)
                }

                VStack(spacing: 0) {
                    PreflightLine(done: true, label: "Media ready", meta: mediaSummary)
                    Divider().padding(.leading, 32)
                    PreflightLine(
                        done: true,
                        label: "Caption + tags",
                        meta: "\(draft.caption.isEmpty ? "(none)" : "✓") · \(draft.captionHashtags.count + draft.tags.count) t-tags"
                    )
                    Divider().padding(.leading, 32)
                    PreflightLine(
                        done: !draft.altText.isEmpty || !draft.caption.isEmpty,
                        label: "Alt text",
                        meta: draft.altText.isEmpty ? "defaults to caption" : "✓ set"
                    )
                    Divider().padding(.leading, 32)
                    PreflightLine(
                        done: !draft.contentWarningOn || !draft.contentWarningReason.isEmpty,
                        label: "Content warning",
                        meta: draft.contentWarningOn ? "gated: \(draft.contentWarningReason)" : "off"
                    )
                    Divider().padding(.leading, 32)
                    PreflightLine(
                        done: true,
                        label: "License",
                        meta: "\(draft.license.label) · license tag"
                    )
                    Divider().padding(.leading, 32)
                    PreflightLine(
                        done: true,
                        label: "Zaps",
                        meta: draft.allowZaps ? "on · viewers can zap" : "off · advisory bitz:zaps tag"
                    )
                    Divider().padding(.leading, 32)
                    PreflightLine(done: true, label: "Audience", meta: "Everyone · public post")
                    Divider().padding(.leading, 32)
                    PreflightLine(
                        done: true,
                        label: "Relays",
                        meta: "\(DefaultRelays.writeUrls.count) write relays · receipt machine"
                    )
                    Divider().padding(.leading, 32)
                    PreflightLine(
                        done: identity.account != nil,
                        label: "Signer",
                        meta: identity.account != nil ? "device key ready" : "import an identity first (Profile tab)"
                    )
                }
                .padding(BitOSTheme.Spacing.sm)
                .background(BitOSTheme.surface)
                .clipShape(RoundedRectangle(cornerRadius: BitOSTheme.Radius.sm))

                if let failure = store.publishFailure {
                    Text(failure)
                        .font(.caption)
                        .foregroundStyle(BitOSTheme.error)
                }
                switch store.publishState {
                case .uploading, .publishing:
                    HStack(spacing: 8) {
                        ProgressView()
                        Text(store.publishState == .uploading
                             ? "Uploading + hash-verifying media…"
                             : "Signing + publishing to relays…")
                            .font(.caption)
                            .foregroundStyle(BitOSTheme.textSecondary)
                    }
                case .done:
                    HStack(spacing: 6) {
                        AppIcons.image(for: AppIcons.checkCircle)
                        Text("Published — nothing was signed before the hash check ✓")
                    }
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(BitOSTheme.success)
                case .idle:
                    EmptyView()
                }

                HStack(spacing: BitOSTheme.Spacing.sm) {
                    Button {
                        dismissFlow()
                    } label: {
                        Text("Edit")
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .disabled(busy)
                    publishButton
                }
                Text("Order is fixed by protocol: media uploads & hash-verifies before anything is signed.")
                    .font(.caption2)
                    .foregroundStyle(BitOSTheme.textSecondary)
            }
            .padding(BitOSTheme.Spacing.md)
        }
        .navigationTitle("Preflight")
        .navigationBarTitleDisplayMode(.inline)
        .background(BitOSTheme.background)
    }

    private var kindLabel: String {
        if store.isVideoMode { return "22/21 by orientation" }
        if store.isGifMode { return "20 · image/gif" }
        return "20 · picture"
    }

    private var publishButton: some View {
        Button {
            onSignAndPublish()
        } label: {
            Text("Sign & publish")
                .font(.subheadline.weight(.semibold))
                .frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
        .tint(BitOSTheme.accent)
        .disabled(busy || identity.account == nil)
    }
}

// MARK: - Publishing machine (prototype `#/publishing`)

/// The publish machine: 8 REAL pipeline stages as a stepper with a
/// progress bar, the per-attempt job chip, failure recovery (Retry /
/// Later) and the confirmed-event result. Rows track
/// `store.publishStep` — set at actual checkpoints, never simulated.
private struct MemePublishingView: View {
    let store: MemeEditorStore
    let publisher: NotePublisher
    /** MSU-050..052 publish-vs-export copy (verbs, result card labels). */
    var copy: StudioPublishCopy = .decode()
    let onRetry: () -> Void
    let onLater: () -> Void
    let onPublished: () -> Void
    var onSharePost: () -> Void = {}
    var onMakeAnother: () -> Void = {}
    var onOpenQueue: () -> Void = {}

    private var publisherFailed: Bool {
        switch publisher.result {
        case .rejected, .timeout, .signingRefused, .invalid: return true
        default: return false
        }
    }

    private var succeeded: Bool { publisher.result == .published }
    private var failed: Bool { store.publishFailure != nil || publisherFailed }
    private var running: Bool {
        store.publishState == .uploading || store.publishState == .publishing
    }

    private var currentStep: MemeEditorStore.PublishMachineStep {
        store.publishStep ?? .confirm
    }

    private var doneCount: Double {
        if succeeded { return Double(MemeEditorStore.PublishMachineStep.allCases.count) }
        return Double(currentStep.rawValue)
    }

    /// The in-flight step's REAL fraction (render encoder %, upload socket
    /// bytes) — only while that step is actually current, so a stale value
    /// never leaks onto another row.
    private var stageFraction: Double? {
        guard running, !failed, !succeeded, store.publishStageProgress != nil else { return nil }
        return store.publishStageProgress
    }

    private func rowState(_ index: Int) -> MemePublishingViewRowState {
        if succeeded { return .done }
        let current = currentStep.rawValue
        if failed {
            if index < current { return .done }
            if index == current { return .failed }
            return .pending
        }
        if index < current { return .done }
        if index == current { return .current }
        return .pending
    }

    /// Mode-specific facts for the render row + summary.
    private var renderDetail: String {
        if store.isVideoMode {
            return "MP4 · \(monoClock(store.timelineDurationMs)) · \(store.clips.count) clip\(store.clips.count == 1 ? "" : "s")"
        }
        if store.isGifMode {
            return "GIF · \(store.gifFramesCount) frames"
        }
        if let asset = store.activeAsset {
            let width = Int((asset.image.size.width * asset.image.scale).rounded())
            let height = Int((asset.image.size.height * asset.image.scale).rounded())
            return "PNG · \(width)×\(height)"
        }
        return "final media"
    }

    private var kindDetail: String {
        if store.isVideoMode { return "kind 22/21 · imeta + tags" }
        if store.isGifMode { return "kind 20 · imeta (image/gif)" }
        return "kind 20 · imeta + tags"
    }

    private var confirmDetail: String {
        let accepted = publisher.receipts.filter { $0.accepted == true }.map(\.relayHost)
        if !accepted.isEmpty {
            return "OK from " + accepted.prefix(3).joined(separator: ", ")
        }
        return "\(DefaultRelays.writeUrls.count) write relays · awaiting first OK"
    }

    private var rows: [(String, String)] {
        [
            ("Render & encode", renderDetail),
            ("Content hash", "SHA-256 over the rendered bytes"),
            // Videos route BitOS-first (canonical) with a Blossom replica;
            // the row must say where bytes actually go, not just "Blossom".
            (store.isVideoMode ? "Upload media" : "Upload to Blossom",
             store.isVideoMode ? "BitOS API (canonical) + Blossom replica" : "blossom.primal.net · authed PUT"),
            ("Verify hash", "server hash must match the local one"),
            ("Build event", kindDetail),
            ("Sign", "key never leaves the device"),
            ("Publish to relays", "\(DefaultRelays.writeUrls.count) write relays"),
            ("Relay confirms", confirmDetail),
        ]
    }

    private func monoClock(_ ms: Int64) -> String {
        String(format: "%d:%02d", Int(ms / 1000) / 60, Int(ms / 1000) % 60)
    }

    private var eventIdLabel: String? {
        guard let id = store.publishEventId ?? publisher.inFlightId, id.count >= 12 else { return nil }
        return "\(id.prefix(8))…\(id.suffix(4))"
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BitOSTheme.Spacing.md) {
                HStack {
                    Text(succeeded ? "Published" : failed ? "Publish stalled" : "Publishing…")
                        .font(.headline)
                    Spacer()
                    Text("job \(store.publishJobId)")
                        .font(.system(size: 10, weight: .semibold, design: .monospaced))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(Capsule().fill(BitOSTheme.surface))
                        .overlay(Capsule().strokeBorder(BitOSTheme.border))
                        .foregroundStyle(BitOSTheme.textSecondary)
                }

                // At-a-glance ring: percent of completed stages + the
                // current stage's REAL intra fraction (render encoder %,
                // upload socket bytes) absorbed into the overall percent,
                // and the in-flight stage's sweep arc for liveness on the
                // steps that cannot report one.
                PublishProgressRing(
                    fraction: (doneCount + (stageFraction ?? 0)) / 8,
                    percent: Int(((doneCount + (stageFraction ?? 0)) / 8 * 100).rounded()),
                    stepIndex: currentStep.rawValue,
                    stepCount: MemeEditorStore.PublishMachineStep.allCases.count,
                    stepLabel: rows[min(rows.count - 1, max(0, currentStep.rawValue))].0 +
                        (running ? (store.publishStageDetail.map { " · \($0)" } ?? "") : ""),
                    running: running,
                    failed: failed,
                    succeeded: succeeded
                )

                VStack(spacing: 0) {
                    ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                        MachineRowView(
                            number: index + 1,
                            label: row.0,
                            detail: index == 7 ? confirmDetail : row.1,
                            state: rowState(index),
                            liveDetail: rowState(index) == .current ? store.publishStageDetail : nil,
                            liveFraction: rowState(index) == .current ? stageFraction : nil
                        )
                        if index < rows.count - 1 {
                            Divider().padding(.leading, 32)
                        }
                    }
                }
                .padding(BitOSTheme.Spacing.sm)
                .background(BitOSTheme.surface)
                .clipShape(RoundedRectangle(cornerRadius: BitOSTheme.Radius.sm))

                if failed {
                    HStack(alignment: .top, spacing: BitOSTheme.Spacing.xs) {
                        AppIcons.image(for: AppIcons.close)
                            .font(.system(size: 13, weight: .bold))
                        Text(failureText)
                            .font(.caption)
                    }
                    .foregroundStyle(BitOSTheme.error)
                    .padding(BitOSTheme.Spacing.sm)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(BitOSTheme.error.opacity(0.1))
                    .clipShape(RoundedRectangle(cornerRadius: BitOSTheme.Radius.sm))

                    Text("The job is recoverable — nothing was signed before the hash check, so retrying never double-publishes media.")
                        .font(.caption2)
                        .foregroundStyle(BitOSTheme.textSecondary)

                    HStack(spacing: BitOSTheme.Spacing.sm) {
                        Button {
                            onLater()
                        } label: {
                            Text("Later")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.bordered)
                        Button {
                            onRetry()
                        } label: {
                            Text("Retry now")
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(BitOSTheme.accent)
                        .disabled(running)
                    }
                    Button("Recovery queue", action: onOpenQueue)
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(BitOSTheme.accent)
                        .frame(maxWidth: .infinity)
                }

                if succeeded {
                    // MSU-052: a result card with follow-on actions instead
                    // of a bare done state — the creator can view the post,
                    // share it, or start another without hunting for exit.
                    HStack(alignment: .top, spacing: BitOSTheme.Spacing.xs) {
                        AppIcons.image(for: AppIcons.checkCircle)
                            .font(.system(size: 13))
                        Text(successText)
                            .font(.caption.weight(.semibold))
                    }
                    .foregroundStyle(BitOSTheme.success)
                    .padding(BitOSTheme.Spacing.sm)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(BitOSTheme.success.opacity(0.1))
                    .clipShape(RoundedRectangle(cornerRadius: BitOSTheme.Radius.sm))

                    HStack(spacing: BitOSTheme.Spacing.sm) {
                        Button {
                            onPublished()
                        } label: {
                            Text(copy.view)
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(BitOSTheme.accent)
                        Button {
                            onSharePost()
                        } label: {
                            Text(copy.share)
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.bordered)
                    }
                    HStack(spacing: BitOSTheme.Spacing.sm) {
                        Button("Recovery queue", action: onOpenQueue)
                            .frame(maxWidth: .infinity)
                            .buttonStyle(.bordered)
                        Button {
                            onMakeAnother()
                        } label: {
                            Text(copy.makeAnother)
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.bordered)
                    }
                }

                if running {
                    Text("Order is fixed by protocol: media uploads & hash-verifies before anything is signed.")
                        .font(.caption2)
                        .foregroundStyle(BitOSTheme.textSecondary)
                }
            }
            .padding(BitOSTheme.Spacing.md)
        }
        .navigationTitle("Publishing")
        .navigationBarTitleDisplayMode(.inline)
        .background(BitOSTheme.background)
    }

    private var failureText: String {
        if let failure = store.publishFailure { return failure }
        switch publisher.result {
        case .rejected(let detail): return "A relay rejected the event\(detail.map { " — \($0)" } ?? "")."
        case .timeout: return "No relay confirmed within the window — the event may still land; retry is safe."
        case .signingRefused: return "Signing refused — import an identity first (Profile tab)."
        case .invalid: return "The event could not be composed."
        default: return "Publish failed."
        }
    }

    private var successText: String {
        let accepted = publisher.receipts.filter { $0.accepted == true }.count
        let id = eventIdLabel.map { "event \($0) " } ?? ""
        return "\(copy.posted) — \(id)confirmed on \(accepted) relay\(accepted == 1 ? "" : "s")."
    }
}

/// Determinate ring showing the percent of COMPLETED machine stages
/// (checkpoints only — the fraction never simulates), a rotating sweep
/// arc for liveness while a stage is in flight, and the step counter +
/// current stage name beside it. Success fills green with a check;
/// failure freezes at the stalled fraction in error red.
private struct PublishProgressRing: View {
    let fraction: Double
    let percent: Int
    /// 0-based index of the current (or stalled) stage.
    let stepIndex: Int
    let stepCount: Int
    let stepLabel: String
    let running: Bool
    let failed: Bool
    let succeeded: Bool

    private var caption: String {
        if succeeded { return "All \(stepCount) stages complete" }
        if failed { return "Stalled at step \(stepIndex + 1) of \(stepCount)" }
        return "Step \(stepIndex + 1) of \(stepCount)"
    }

    private var subtitle: String {
        if succeeded { return "Event confirmed by relay receipt" }
        return stepLabel
    }

    var body: some View {
        HStack(spacing: BitOSTheme.Spacing.md) {
            ZStack {
                Circle()
                    .stroke(BitOSTheme.surface, lineWidth: 6)
                Circle()
                    .trim(from: 0, to: CGFloat(max(0, min(1, fraction))))
                    .stroke(
                        failed ? BitOSTheme.error : succeeded ? BitOSTheme.success : BitOSTheme.accent,
                        style: StrokeStyle(lineWidth: 6, lineCap: .round)
                    )
                    .rotationEffect(.degrees(-90))
                    .animation(.easeInOut(duration: 0.3), value: fraction)
                // Sweep arc: runs ahead of the frozen fraction so long
                // single stages (video encode, big upload) read as alive.
                // Own view = own state, so a retry after a terminal state
                // restarts the rotation instead of inheriting 360°.
                if running {
                    PublishSweepArc()
                }
                Group {
                    if succeeded {
                        AppIcons.image(for: AppIcons.checkCircle)
                            .font(.system(size: 20, weight: .semibold))
                            .foregroundStyle(BitOSTheme.success)
                    } else if failed {
                        Image(systemName: "xmark")
                            .font(.system(size: 15, weight: .bold))
                            .foregroundStyle(BitOSTheme.error)
                    } else {
                        Text("\(percent)%")
                            .font(.system(size: 15, weight: .bold, design: .rounded))
                            .foregroundStyle(BitOSTheme.textPrimary)
                            .monospacedDigit()
                    }
                }
            }
            .frame(width: 68, height: 68)
            .accessibilityElement(children: .combine)
            .accessibilityLabel(
                succeeded ? "Publish complete" :
                    failed ? "Publish stalled at \(stepLabel), \(percent) percent done" :
                    "\(percent) percent done, current step \(stepLabel)"
            )

            VStack(alignment: .leading, spacing: 2) {
                Text(caption)
                    .font(.system(size: 11, weight: .semibold, design: .monospaced))
                    .foregroundStyle(failed ? BitOSTheme.error : succeeded ? BitOSTheme.success : BitOSTheme.accent)
                Text(subtitle)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(BitOSTheme.textPrimary)
            }
            Spacer(minLength: 0)
        }
        .padding(BitOSTheme.Spacing.sm)
        .background(BitOSTheme.surface)
        .clipShape(RoundedRectangle(cornerRadius: BitOSTheme.Radius.sm))
    }
}

/// The rotating arc orbiting the ring while a stage is in flight. Its
/// `@State` is scoped to its own appearance: a retry re-inserts the view
/// and restarts the sweep from 0°.
private struct PublishSweepArc: View {
    @State private var angle = 0.0

    var body: some View {
        Circle()
            .trim(from: 0.94, to: 1)
            .stroke(
                BitOSTheme.accent.opacity(0.85),
                style: StrokeStyle(lineWidth: 6, lineCap: .round)
            )
            .rotationEffect(.degrees(-90 + angle))
            .onAppear {
                withAnimation(.linear(duration: 1.1).repeatForever(autoreverses: false)) {
                    angle = 360
                }
            }
    }
}

/// One stepper row: numbered dot (✓ done · spinner current · ✗ failed) +
/// label + mono detail. The current row can carry its own REAL fraction
/// (render encoder %, upload socket bytes) as a live detail line + thin
/// sub-bar.
private struct MachineRowView: View {
    let number: Int
    let label: String
    let detail: String
    let state: MemePublishingViewRowState
    /// Live byte/encoder truth for the in-flight stage (nil otherwise).
    var liveDetail: String? = nil
    var liveFraction: Double? = nil

    var body: some View {
        HStack(alignment: .top, spacing: BitOSTheme.Spacing.sm) {
            ZStack {
                Circle()
                    .strokeBorder(
                        state == .current ? BitOSTheme.accent :
                            state == .failed ? BitOSTheme.error : BitOSTheme.border,
                        lineWidth: state == .current ? 2 : 1
                    )
                    .frame(width: 22, height: 22)
                switch state {
                case .done:
                    AppIcons.image(for: AppIcons.checkCircle)
                        .font(.system(size: 13))
                        .foregroundStyle(BitOSTheme.success)
                case .failed:
                    Image(systemName: "xmark")
                        .font(.system(size: 9, weight: .bold))
                        .foregroundStyle(BitOSTheme.error)
                case .current:
                    // The in-flight stage gets a live spinner, not a static
                    // number — a stage can legitimately run for a long time
                    // (video encode, large upload) between checkpoints.
                    ProgressView()
                        .controlSize(.small)
                        .tint(BitOSTheme.accent)
                case .pending:
                    Text("\(number)")
                        .font(.system(size: 10, weight: .semibold, design: .monospaced))
                        .foregroundStyle(BitOSTheme.textSecondary)
                }
            }
            VStack(alignment: .leading, spacing: 2) {
                Text(label)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(state == .pending ? BitOSTheme.textSecondary : BitOSTheme.textPrimary)
                Text(liveDetail ?? detail)
                    .font(.system(size: 10, design: .monospaced))
                    .foregroundStyle(BitOSTheme.textSecondary)
                if let fraction = liveFraction {
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            Capsule().fill(BitOSTheme.border.opacity(0.35))
                            Capsule()
                                .fill(BitOSTheme.accent)
                                .frame(width: max(3, geo.size.width * fraction))
                        }
                    }
                    .frame(height: 3)
                    .padding(.top, 2)
                    .animation(.easeInOut(duration: 0.2), value: fraction)
                }
            }
            Spacer(minLength: 0)
        }
        .padding(.vertical, 8)
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(label), \(state == .done ? "done" : state == .failed ? "failed" : state == .current ? "in progress" : "pending")")
    }
}

// MARK: - Recovery queue (prototype `#/queue`)

/// Durable publish-job recovery: every non-terminal attempt from the
/// ledger with its stage, the REAL integrity check (stored bytes vs the
/// recorded digest), retry-from-media and discard.
private struct MemeRecoveryQueueView: View {
    let store: MemeEditorStore
    let identity: IdentityStore
    let publisher: NotePublisher
    let onRetry: (Int) -> Void
    @State private var verifyResults: [Int: String] = [:]
    @State private var discardTarget: MemePublishJob?

    private static let stageNames = [
        "render & encode", "content hash", "upload to Blossom", "verify hash",
        "build event", "sign", "publish to relays", "relay confirms",
    ]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BitOSTheme.Spacing.md) {
                let jobs = store.jobStore.recoverable
                if jobs.isEmpty {
                    Text("Nothing to recover — every publish finished or was discarded. Killing the app mid-publish is safe: the attempt lands here and resumes from the stored media.")
                        .font(.caption)
                        .foregroundStyle(BitOSTheme.textSecondary)
                        .padding(BitOSTheme.Spacing.md)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(BitOSTheme.surface)
                        .clipShape(RoundedRectangle(cornerRadius: BitOSTheme.Radius.sm))
                }
                ForEach(jobs) { job in
                    jobCard(job)
                }
                Text("Every background job is durable, idempotent and cancellable. Retries re-run from the stored media — the upload dedupes by content hash, and nothing signs before that hash verifies.")
                    .font(.caption2)
                    .foregroundStyle(BitOSTheme.textSecondary)
            }
            .padding(BitOSTheme.Spacing.md)
        }
        .navigationTitle("Recovery queue")
        .navigationBarTitleDisplayMode(.inline)
        .background(BitOSTheme.background)
        .confirmationDialog(
            "Discard job?",
            isPresented: Binding(
                get: { discardTarget != nil },
                set: { if !$0 { discardTarget = nil } }
            ),
            titleVisibility: .visible
        ) {
            Button("Discard (media stays on Blossom until GC)", role: .destructive) {
                if let job = discardTarget {
                    store.jobStore.discard(job.id)
                }
                discardTarget = nil
            }
            Button("Cancel", role: .cancel) {}
        }
    }

    private func jobCard(_ job: MemePublishJob) -> some View {
        let fraction = CGFloat(min(8, max(0, job.stage))) / 8
        return VStack(alignment: .leading, spacing: BitOSTheme.Spacing.sm) {
            HStack(spacing: BitOSTheme.Spacing.xs) {
                Text("job \(job.id)")
                    .font(.system(size: 10, weight: .semibold, design: .monospaced))
                    .padding(.horizontal, 8)
                    .padding(.vertical, 3)
                    .background(Capsule().fill(BitOSTheme.accent.opacity(0.15)))
                    .foregroundStyle(BitOSTheme.accent)
                Text("\(job.mode.capitalized) · \(job.caption.isEmpty ? "untitled" : String(job.caption.prefix(40)))")
                    .font(.subheadline.weight(.semibold))
                    .lineLimit(1)
                Spacer()
                if job.status == "failed" {
                    Text("stalled").font(.caption2.weight(.bold)).foregroundStyle(BitOSTheme.error)
                }
            }
            GeometryReader { proxy in
                ZStack(alignment: .leading) {
                    Capsule().fill(BitOSTheme.surfaceOverlay)
                    Capsule().fill(BitOSTheme.accent).frame(width: proxy.size.width * fraction)
                }
            }
            .frame(height: 5)
            Text("stuck at \(Self.stageNames[min(7, max(0, job.stage))]) · retry re-runs from the stored media · idempotent by content hash")
                .font(.system(size: 10, design: .monospaced))
                .foregroundStyle(BitOSTheme.textSecondary)
            if let error = job.lastError {
                Text(error).font(.caption2).foregroundStyle(BitOSTheme.error)
            }
            if let verified = verifyResults[job.id] {
                Text(verified).font(.caption2).foregroundStyle(BitOSTheme.textSecondary)
            }
            HStack(spacing: BitOSTheme.Spacing.sm) {
                Button {
                    onRetry(job.id)
                } label: {
                    Text("Retry now").font(.caption.weight(.semibold))
                }
                .buttonStyle(.borderedProminent)
                .tint(BitOSTheme.accent)
                .disabled(!job.retryAllowed)
                Button {
                    let ok = store.jobStore.integrityOK(job)
                    verifyResults[job.id] = ok == nil
                        ? "Media file missing — retry will fail fast; discard the job."
                        : (ok! ? "Hash matches the original render ✓ — safe to resume." : "Hash MISMATCH — the stored media changed; discard the job.")
                } label: {
                    Label("Verify integrity", systemImage: "checkmark.shield")
                        .font(.caption)
                }
                .buttonStyle(.bordered)
                Spacer()
                Button(role: .destructive) {
                    discardTarget = job
                } label: {
                    Label("Discard", systemImage: "trash")
                        .font(.caption)
                }
                .buttonStyle(.bordered)
                .tint(BitOSTheme.error)
            }
            if !job.retryAllowed {
                Text("An event was already signed — it may be live; verify on your profile before re-sending.")
                    .font(.caption2)
                    .foregroundStyle(BitOSTheme.warning)
            }
        }
        .padding(BitOSTheme.Spacing.md)
        .background(BitOSTheme.surface)
        .clipShape(RoundedRectangle(cornerRadius: BitOSTheme.Radius.sm))
    }
}

/// Row state shared by the machine rows (named for file scope).
enum MemePublishingViewRowState { case done, current, pending, failed }

// MARK: - Shared bits

/// Post preview thumbnail per mode: graded still (image), first frame
/// (GIF), cover URL or poster tile (video) + duration badge.
struct MemePostPreviewThumb: View {
    let store: MemeEditorStore

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            if store.isVideoMode {
                if let url = store.coverThumbUrl, let target = URL(string: url) {
                    AsyncImage(url: target) { phase in
                        if let image = phase.image {
                            image.resizable().scaledToFill()
                        } else {
                            posterFallback
                        }
                    }
                } else {
                    posterFallback
                }
            } else if store.isGifMode, let frame = store.gifFrames.first {
                Image(uiImage: store.gradedImage(frame.image, cacheKey: "poster-\(frame.id)"))
                    .resizable()
                    .scaledToFill()
            } else if let asset = store.activeAsset {
                Image(uiImage: store.gradedImage(asset.image, cacheKey: "poster-\(asset.id)"))
                    .resizable()
                    .scaledToFill()
            } else {
                Color.black.opacity(0.2)
            }
            if store.isVideoMode, !store.clips.isEmpty {
                Text("\(Int((store.timelineDurationMs + 999) / 1000))s")
                    .font(.system(size: 8, weight: .semibold, design: .monospaced))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 4)
                    .padding(.vertical, 2)
                    .background(Color.black.opacity(0.6))
                    .clipShape(RoundedRectangle(cornerRadius: 3))
                    .padding(3)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 10))
        .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(BitOSTheme.border))
    }

    private var posterFallback: some View {
        ZStack {
            Color.black.opacity(0.35)
            Image(systemName: "play.fill")
                .font(.system(size: 18))
                .foregroundStyle(.white.opacity(0.9))
        }
    }
}

private struct FlowTagRow: View {
    let tags: [String]
    let onRemove: (String) -> Void

    var body: some View {
        LazyVGrid(
            columns: [GridItem(.adaptive(minimum: 88), spacing: BitOSTheme.Spacing.xs)],
            alignment: .leading,
            spacing: BitOSTheme.Spacing.xs
        ) {
            ForEach(tags, id: \.self) { tag in
                HStack(spacing: 4) {
                    Text("#\(tag)")
                        .font(.caption2.weight(.semibold))
                        .lineLimit(1)
                    Button {
                        onRemove(tag)
                    } label: {
                        Image(systemName: "xmark")
                            .font(.system(size: 7, weight: .bold))
                    }
                    .accessibilityLabel("Remove \(tag)")
                }
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(Capsule().fill(BitOSTheme.accent.opacity(0.15)))
                .foregroundStyle(BitOSTheme.accent)
            }
        }
    }
}

/// One settings row (prototype list-row): plate icon, title + subtitle and
/// an optional trailing value or chevron.
private struct DetailRow: View {
    enum Trailing { case value(String) }
    let icon: String
    var tint: Color = BitOSTheme.textSecondary
    let title: String
    let subtitle: String
    var trailing: Trailing?

    var body: some View {
        HStack(spacing: BitOSTheme.Spacing.md) {
            Image(systemName: icon)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(tint)
                .frame(width: 28, height: 28)
                .background(Circle().fill(BitOSTheme.background))
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.subheadline.weight(.semibold))
                Text(subtitle)
                    .font(.caption2)
                    .foregroundStyle(BitOSTheme.textSecondary)
            }
            Spacer(minLength: 0)
            if case .value(let value) = trailing {
                Text(value)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(BitOSTheme.accent)
            }
        }
        .contentShape(Rectangle())
    }
}

/// One preflight checklist line: green check / amber alert + mono meta.
private struct PreflightLine: View {
    let done: Bool
    let label: String
    let meta: String

    var body: some View {
        HStack(alignment: .top, spacing: BitOSTheme.Spacing.sm) {
            Image(systemName: done ? "checkmark.circle.fill" : "exclamationmark.triangle.fill")
                .font(.system(size: 14))
                .foregroundStyle(done ? BitOSTheme.success : BitOSTheme.warning)
            VStack(alignment: .leading, spacing: 2) {
                Text(label).font(.subheadline.weight(.semibold))
                Text(meta)
                    .font(.system(size: 10, design: .monospaced))
                    .foregroundStyle(BitOSTheme.textSecondary)
            }
            Spacer(minLength: 0)
        }
        .padding(.vertical, 8)
    }
}
