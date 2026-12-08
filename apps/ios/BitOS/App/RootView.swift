import BusinessCore
import SwiftUI

enum AppDestination: Hashable {
    case home
    case bitz
    /// Prototype tabdock center slot: never selects — the selection binding
    /// intercepts it and opens the Create sheet instead.
    case createSlot
    case activity
    case you
}

/// Five-slot product shell (prototype parity): Home · Bitz · ＋ · Activity ·
/// You. The center ＋ opens the Create sheet (New note / New Bitz / New story)
/// and replaces the removed Home composer FAB, which conflicted with the tab
/// bar. Chats lives INSIDE Activity as a chip. Discover stays on the Home
/// header search and the More hub (APP-017); Settings pushes from You.
struct RootView: View {
    /// T16: pending inbound deep link (consumed once by the router below).
    var deepLinkUri: String? = nil
    var onDeepLinkConsumed: () -> Void = {}

    @State private var destination: AppDestination = .home
    // R10 (performance-audit): tabs compose on FIRST selection, then stay
    // alive. Cold launch pays only the initial tab's body cost — the other
    // four heavy surfaces (Bitz pager, chats, activity, you) render
    // `Color.clear` until visited. State preservation is exact: a visited
    // tab is never disposed, and expensive hidden resources are already
    // released by each surface's disappear handlers (players, monitors).
    @State private var visitedDestinations: Set<AppDestination> = [.home]
    // APP-002: first launch gates on the onboarding carousel.
    @State private var showOnboarding = !OnboardingPrefs.hasOnboarded
    @State private var showDiscover = false
    @State private var showMore = false
    /// Deferred Discover trigger when opened from inside the More sheet so
    /// SwiftUI finishes dismissing More before presenting Discover.
    @State private var pendingDiscoverFromMore = false
    /** Prototype `openCreateSheet`: the center ＋ picker. */
    @State private var showCreateSheet = false
    /** The Create sheet's New note row opens the full-page composer. */
    @State private var showCreateNote = false
    /** The Create sheet's New Bitz row opens the capture hub. */
    @State private var showCreateBitz = false
    /** The Create sheet's New story row (prototype `story-compose`). */
    @State private var showStoryComposer = false
    /** T16 deep-link surfaces. */
    @State private var deepLinkAuthor: String?
    @State private var deepLinkInvoice: String?
    /** APP-011 chat-header ⚡ chip target (author zap pipeline). */
    @State private var chatZapPeer: String?
    /** UX-010: full profile page target from chat headers. */
    @State private var chatProfilePeer: String?
    /// APP-003: bumped when the user re-taps the active Home/Bitz tab —
    /// the surface scrolls to top, or refreshes when already at top.
    @State private var feedRetapTick = 0
    @Environment(AppEnvironment.self) private var environment
    @Environment(SettingsStore.self) private var settings

    /// Persisted font size → DynamicTypeSize (applied app-wide).
    private var fontTypeSize: DynamicTypeSize {
        switch settings.state.fontSize {
        case .small: .xSmall
        case .large: .xxLarge
        case .extraLarge: .accessibility2
        default: .large
        }
    }

    var body: some View {
        Group {
            if showOnboarding {
                // Spec §4: first launch gates on the identity onboarding
                // flow (welcome → add identity → import/backup → npub
                // confirmation); Browse now exits into the feed as guest.
                OnboardingScreen(store: environment.identityStore) {
                    OnboardingPrefs.markOnboarded()
                    showOnboarding = false
                }
            } else {
                appTabs
            }
        }
    }

    /// Center Create action slot: renders inline inside the native tab bar
    /// (no floating overlay protruding above the bar). `tabSelection`
    /// intercepts taps on `.createSlot` to open the Create sheet without
    /// changing the selected tab.
    private var createSlotItem: some View {
        Color.clear
            .tag(AppDestination.createSlot)
            .tabItem {
                Label {
                    Text("Create")
                } icon: {
                    Image(uiImage: Self.hexCreateTabIcon)
                }
            }
            .accessibilityLabel("Create")
    }

    /// Flat-top hexagon ＋ icon rendered once in brand orange (`.alwaysOriginal`)
    /// so it sits inline with the other tab bar items on both standard and
    /// iOS 26 pill tab bars without floating above the chrome.
    private static let hexCreateTabIcon: UIImage = {
        let size = CGSize(width: 26, height: 26)
        let renderer = UIGraphicsImageRenderer(size: size)
        let accent = UIColor(red: 0xF7 / 255.0, green: 0x93 / 255.0, blue: 0x1A / 255.0, alpha: 1.0)
        let image = renderer.image { ctx in
            let rect = CGRect(origin: .zero, size: size).insetBy(dx: 1.5, dy: 1.5)
            let center = CGPoint(x: rect.midX, y: rect.midY)
            let radius = min(rect.width, rect.height) / 2
            let hexPath = UIBezierPath()
            for i in 0..<6 {
                let angle = CGFloat(i) * (.pi / 3)
                let point = CGPoint(
                    x: center.x + radius * cos(angle),
                    y: center.y + radius * sin(angle)
                )
                if i == 0 { hexPath.move(to: point) } else { hexPath.addLine(to: point) }
            }
            hexPath.close()
            hexPath.lineJoinStyle = .round
            hexPath.lineWidth = 2.0
            accent.withAlphaComponent(0.14).setFill()
            hexPath.fill()
            accent.setStroke()
            hexPath.stroke()

            let arm: CGFloat = 5.0
            let plusPath = UIBezierPath()
            plusPath.move(to: CGPoint(x: center.x - arm, y: center.y))
            plusPath.addLine(to: CGPoint(x: center.x + arm, y: center.y))
            plusPath.move(to: CGPoint(x: center.x, y: center.y - arm))
            plusPath.addLine(to: CGPoint(x: center.x, y: center.y + arm))
            plusPath.lineWidth = 2.2
            plusPath.lineCapStyle = .round
            accent.setStroke()
            plusPath.stroke()
        }
        return image.withRenderingMode(.alwaysOriginal)
    }()

    /// Activity hosts BOTH inbox chips (prototype parity): notifications
    /// and — since the tab merge — Chats (NIP-17 DMs).
    private var activityItem: some View {
        deferred(.activity) {
            InboxView(
                store: environment.inboxStore,
                dmUnreadCount: dmUnreadCount,
                chats: AnyView(DmScreen(
                    onZapPeer: { chatZapPeer = $0 },
                    onOpenProfile: { chatProfilePeer = $0 }
                ))
            )
        }
        .tag(AppDestination.activity)
        .tabItem { Label { Text("Activity") } icon: { AppIcons.image(for: AppIcons.inbox) } }
    }

    private var appTabs: some View {
        TabView(selection: tabSelection) {
            deferred(.home) {
                HomeView(store: environment.feedStore,
                         onOpenDiscover: { showDiscover = true },
                         onOpenProfile: { destination = .you },
                         onOpenHub: { showMore = true },
                         retapTick: feedRetapTick)
            }
            .tag(AppDestination.home)
            .tabItem { Label { Text("Home") } icon: { AppIcons.image(for: AppIcons.home) } }

            deferred(.bitz) {
                BitzView(retapTick: feedRetapTick)
            }
            .tag(AppDestination.bitz)
            .tabItem { Label { Text("Bitz") } icon: { AppIcons.image(for: AppIcons.bitz) } }

            // Prototype tabdock center: the ＋ is intercepted by
            // tabSelection (opens the Create sheet); the slot composes
            // nothing and never selects.
            createSlotItem

            activityItem
                .badge(activityBadge)

            deferred(.you) {
                ProfileView(
                    store: environment.identityStore,
                    onOpenMore: { showMore = true }
                )
            }
            .tag(AppDestination.you)
            .tabItem { Label { Text("You") } icon: { AppIcons.image(for: AppIcons.userProfile) } }
        }
        .tint(BitOSTheme.accent)
        // R10: mark the selected destination as visited (first composition).
        .onChange(of: destination, initial: true) { _, selected in
            visitedDestinations.insert(selected)
        }
        // APP-018 functional setting: font size applies app-wide.
        .environment(\.dynamicTypeSize, fontTypeSize)
        // Web feedPreferences parity: the persisted protocol-notes opt-in
        // drives the feed gate live (Settings → Feed → Protocol notes).
        .onChange(of: settings.state.showProtocolNotes, initial: true) { _, enabled in
            environment.feedStore.setShowProtocolNotes(enabled)
        }
        // APP-018/APP-023 functional setting: the persisted theme applies
        // app-wide (SettingsStore also syncs BitOSTheme.modeOverride so the
        // dynamic palette tokens follow; system = follow the device).
        .preferredColorScheme(settings.state.themeMode.colorScheme)
        .environment(environment.identityStore)
        // One shared feed store backs Home and Bitz. Own its relay lifecycle
        // at the shell so switching tabs never closes and reopens the same
        // subscription.
        .task {
            await environment.feedStore.start()
        }
        // Audit R10: the signed-in shell renders immediately from the public
        // account registry; this task re-verifies the active entry against
        // its sealed slot off-main and replaces or clears the provisional
        // account (see `IdentityStore.restoreActiveSession`).
        .task {
            await environment.identityStore.restoreActiveSession()
        }
        // Shell-level account wiring: the Activity badge needs the inbox
        // subscription alive from app start, not only while the tab is open;
        // the Chats badge rides the DM store's own subscription.
        .task(id: environment.identityStore.account?.pubkeyHex) {
            environment.feedStore.setAccount(environment.identityStore.account?.pubkeyHex)
            environment.inboxStore.setAccount(environment.identityStore.account?.pubkeyHex)
            environment.dmStore.setAccount(environment.identityStore.account?.pubkeyHex)
            environment.hashtagFollows.setAccount(environment.identityStore.account?.pubkeyHex)
        }
        // APP-011 chat ⚡ chip → profile zap sheet (mock chip-orange parity).
        .sheet(item: Binding(
            get: { chatZapPeer.map { ZapPeerTarget(pubkey: $0) } },
            set: { chatZapPeer = $0?.pubkey }
        )) { target in
            ZapSheet(
                authorPubkey: target.pubkey,
                profile: environment.feedStore.profiles[target.pubkey],
                onClose: { chatZapPeer = nil }
            )
            .environment(environment.identityStore)
            .preferredColorScheme(BitOSTheme.preferredScheme)
        }
        // UX-010: chat header → full in-app profile page.
        .sheet(item: Binding(
            get: { chatProfilePeer.map { ZapPeerTarget(pubkey: $0) } },
            set: { chatProfilePeer = $0?.pubkey }
        )) { target in
            AuthorProfileSheet(authorPubkey: target.pubkey) {
                chatProfilePeer = nil
            }
            .environment(environment)
            .environment(environment.identityStore)
        }
        // Center ＋ Create picker sheet (BitOS design system: grouped 16pt card,
        // flat-top HexIcon tiles, hairline borders, clean user-facing copy).
        .sheet(isPresented: $showCreateSheet) {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Text("Create")
                        .font(.system(size: 17, weight: .bold))
                        .foregroundStyle(BitOSTheme.textPrimary)
                    Spacer()
                    Button {
                        showCreateSheet = false
                    } label: {
                        Image(systemName: "xmark")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(BitOSTheme.textSecondary)
                            .frame(width: 30, height: 30)
                            .background(Circle().fill(BitOSTheme.surfaceElevated))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("Close")
                }

                VStack(spacing: 0) {
                    createRow(
                        icon: "square.and.pencil",
                        title: "New note",
                        subtitle: "Text, polls, photos & GIFs"
                    ) {
                        showCreateSheet = false
                        showCreateNote = true
                    }
                    Divider()
                        .overlay(BitOSTheme.divider)
                        .padding(.leading, 66)
                    createRow(
                        icon: "camera.fill",
                        title: "New Bitz",
                        subtitle: "Record or import short video"
                    ) {
                        showCreateSheet = false
                        showCreateBitz = true
                    }
                    Divider()
                        .overlay(BitOSTheme.divider)
                        .padding(.leading, 66)
                    createRow(
                        icon: "film.fill",
                        title: "New story",
                        subtitle: "24-hour photo or video update"
                    ) {
                        showCreateSheet = false
                        showStoryComposer = true
                    }
                }
                .background(
                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .fill(BitOSTheme.surface.opacity(0.85))
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .strokeBorder(BitOSTheme.border.opacity(0.45), lineWidth: 1)
                )
                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))

                Spacer(minLength: 0)
            }
            .padding(.horizontal, BitOSTheme.Spacing.screen)
            .padding(.top, 20)
            .padding(.bottom, 12)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            .presentationDetents([.height(292)])
            .presentationDragIndicator(.visible)
            .presentationCornerRadius(24)
            .presentationBackground(BitOSTheme.background)
            .preferredColorScheme(BitOSTheme.preferredScheme)
        }
        // Create sheet → New story: the APP-006 story composer (same
        // surface the stories rail's Create story card opens, HomeView
        // parity). A sheet keeps swipe-to-dismiss over the keyboard.
        .sheet(isPresented: $showStoryComposer) {
            StoryComposerSheet(
                onPublish: { text, imageUrls, background, altText, sensitive, videoUrl, videoMime, videoDurationMs, videoPoster, pow in
                    Task {
                        if let pow {
                            await environment.notePublisher.publishStoryWithPow(
                                text: text,
                                imageUrls: imageUrls,
                                background: background,
                                altText: altText,
                                sensitive: sensitive,
                                dTag: pow.dTag,
                                nonce: pow.nonce,
                                targetDifficulty: Int32(pow.targetDifficulty),
                                createdAt: pow.createdAt,
                                videoUrl: videoUrl,
                                videoMime: videoMime,
                                videoDurationMs: videoDurationMs ?? 0,
                                videoPoster: videoPoster
                            )
                        } else {
                            await environment.notePublisher.publishStory(
                                text: text,
                                imageUrls: imageUrls,
                                background: background,
                                altText: altText,
                                sensitive: sensitive,
                                videoUrl: videoUrl,
                                videoMime: videoMime,
                                videoDurationMs: videoDurationMs ?? 0,
                                videoPoster: videoPoster
                            )
                        }
                    }
                },
                onClose: { showStoryComposer = false }
            )
            .environment(environment.identityStore)
            .environment(environment)
            .presentationDetents([.large])
            .preferredColorScheme(BitOSTheme.preferredScheme)
        }
        // Create sheet → New note: the full-page composer (legacy parity).
        .fullScreenCover(isPresented: $showCreateNote) {
            ComposerScreen {
                environment.notePublisher.dismiss()
                showCreateNote = false
            }
        }
        // Create sheet → New Bitz: the capture hub (record / import).
        .fullScreenCover(isPresented: $showCreateBitz) {
            CreateView()
                .preferredColorScheme(BitOSTheme.preferredScheme)
        }
        .sheet(isPresented: $showMore, onDismiss: {
            if pendingDiscoverFromMore {
                pendingDiscoverFromMore = false
                showDiscover = true
            }
        }) {
            MoreView(
                onOpenProfile: { showMore = false; destination = .you },
                onOpenDiscover: { pendingDiscoverFromMore = true; showMore = false }
            )
            .environment(environment)
            .environment(settings)
            .environment(environment.relayManager)
            .environment(environment.privacyPrefs)
        }
        .sheet(isPresented: $showDiscover) {
            NavigationStack {
                DiscoverView()
            }
        }
        // ── T16 deep-link routing (spec §1.2) ───────────────────────────
        .onChange(of: deepLinkUri) { _, uri in
            guard let uri, let json = (BusinessCoreBridge().deepLinkJson(uri: uri) as String?),
                  let data = json.data(using: .utf8),
                  let target = try? JSONSerialization.jsonObject(with: data) as? [String: String],
                  let kind = target["kind"], let value = target["value"] else { return }
            switch kind {
            case "author":
                environment.authorStore.open(authorPubkey: value)
                deepLinkAuthor = value
            case "note":
                // Discover's ref-search fetches the head and its result
                // card opens the thread sheet.
                showDiscover = true
                environment.searchStore.search(value)
            case "lightning":
                deepLinkInvoice = value
            default: break
            }
            onDeepLinkConsumed()
        }
        .sheet(item: Binding(
            get: { deepLinkAuthor.map { DeepLinkAuthorTarget(pubkey: $0) } },
            set: { deepLinkAuthor = $0?.pubkey }
        )) { target in
            AuthorProfileSheet(authorPubkey: target.pubkey, onClose: { deepLinkAuthor = nil })
                .environment(environment.identityStore)
                .presentationDetents([.medium, .large])
        }
        .sheet(isPresented: Binding(
            get: { deepLinkInvoice != nil },
            set: { if !$0 { deepLinkInvoice = nil } }
        )) {
            if let deepLinkInvoice {
                LightningInvoiceSheet(invoiceUri: deepLinkInvoice)
                    .preferredColorScheme(BitOSTheme.preferredScheme)
            }
        }
    }

    private struct DeepLinkAuthorTarget: Identifiable {
        let pubkey: String
        var id: String { pubkey }
    }

    private struct ZapPeerTarget: Identifiable {
        let pubkey: String
        var id: String { pubkey }
    }

    /** Unread badge for the Activity tab; "9+" cap keeps the bar tidy. */
    private var activityBadge: Text? {
        // Prototype tabdock: the combined badge covers BOTH inbox surfaces
        // — notifications + chats now that Chats lives inside Activity.
        let count = environment.inboxStore.unreadCount
            + environment.dmStore.unreadCount + environment.dmStore.requestCount
        guard count > 0 else { return nil }
        return Text(count > 9 ? "9+" : "\(count)")
    }

    /** Chats unread for the in-Activity chip (DM unread + pending requests). */
    private var dmUnreadCount: Int {
        environment.dmStore.unreadCount + environment.dmStore.requestCount
    }

    /**
     * APP-003 re-tap routing: re-selecting the active Home/Bitz tab bumps
     * the shared tick (scroll-to-top; at top → refresh). SwiftUI only
     * delivers the same-value set on newer iOS releases — where it does
     * not, the behavior is inert rather than wrong.
     */
    private var tabSelection: Binding<AppDestination> {
        Binding(
            get: { destination },
            set: { next in
                // Prototype tabdock: the center ＋ is an action, not a
                // destination — open the Create sheet and keep the current
                // tab selected.
                if next == .createSlot {
                    UIImpactFeedbackGenerator(style: .light).impactOccurred()
                    showCreateSheet = true
                    return
                }
                if next == destination, next == .home || next == .bitz {
                    feedRetapTick += 1
                }
                destination = next
            }
        )
    }

    /// R10 deferred composition: unvisited tabs render nothing until first
    /// selected; visited tabs stay composed (state preservation).
    @ViewBuilder
    private func deferred(_ dest: AppDestination, @ViewBuilder content: () -> some View) -> some View {
        if dest == destination || visitedDestinations.contains(dest) {
            content()
        } else {
            Color.clear
        }
    }

    /// One Create-sheet row (BitOS design system: flat-top HexIcon tile,
    /// full-row hit target, trailing chevron).
    private func createRow(icon: String, title: String, subtitle: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 12) {
                HexIcon(
                    systemName: icon,
                    size: 40,
                    background: BitOSTheme.accent.opacity(0.14),
                    foreground: BitOSTheme.accent
                )
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(BitOSTheme.textPrimary)
                    Text(subtitle)
                        .font(.system(size: 12))
                        .foregroundStyle(BitOSTheme.textTertiary)
                }
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(BitOSTheme.textTertiary)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 12)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
