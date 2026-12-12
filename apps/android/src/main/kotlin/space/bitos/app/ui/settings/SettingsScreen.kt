@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package space.bitos.app.ui.settings

import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import space.bitos.core.identity.NostrKeyCodec
import space.bitos.app.R
import space.bitos.app.ui.theme.AppIcons
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import space.bitos.app.data.feed.DefaultRelays
import space.bitos.app.data.feed.FeedRepository
import space.bitos.app.data.publish.NotePublisher
import space.bitos.app.data.relay.RelayConnectionState
import space.bitos.app.data.relay.RelayManager
import space.bitos.app.data.settings.SettingsStore
import space.bitos.app.identity.IdentityViewModel
import space.bitos.app.ui.components.BrandWordmark
import space.bitos.app.ui.components.HexShape
import space.bitos.app.ui.components.PubkeyAvatar
import space.bitos.app.ui.designsystem.AdaptiveContentFrame
import space.bitos.app.ui.designsystem.AdaptiveLayoutDefaults
import space.bitos.app.ui.designsystem.LocalBitOSLayoutMetrics
import space.bitos.app.ui.theme.BitOSColors
import androidx.activity.compose.BackHandler

/**
 * APP-018 Settings hub (unified feature spec §3.18, legacy Flutter
 * `SettingsView`/`settings_section_page` parity): account hero + the shared
 * section catalog from business-core (web mobile index grouping), hex icon
 * tiles, per-section detail screens executing the shared settings contract
 * through [SettingsStore]. Sections whose features are later waves show
 * honest pending notes, never fake controls.
 */
@Composable
fun SettingsScreen(
    identityViewModel: IdentityViewModel,
    store: SettingsStore,
    feedRepository: FeedRepository,
    relayManager: RelayManager,
    notePublisher: NotePublisher,
    notifications: space.bitos.app.data.feed.NotificationRepository,
    algorithmStore: space.bitos.app.data.feed.AlgorithmStore,
    homeViewModel: space.bitos.app.ui.feed.HomeViewModel,
    privacyPrefs: space.bitos.app.data.settings.PrivacyPrefsStore,
    profileLookup: space.bitos.app.data.feed.ProfileLookupStore,
    initialSection: String? = null,
    onBack: () -> Unit = {},
) {
    var openSection by rememberSaveable(initialSection) { mutableStateOf<String?>(initialSection) }
    val layoutMetrics = LocalBitOSLayoutMetrics.current
    val isDualPane = layoutMetrics.isDualPane

    BackHandler(enabled = !isDualPane && openSection != null) {
        if (initialSection != null && openSection == initialSection) {
            onBack()
        } else {
            openSection = null
        }
    }

    if (!isDualPane && openSection != null) {
        SettingsDetail(
            sectionKey = openSection!!,
            identityViewModel = identityViewModel,
            store = store,
            feedRepository = feedRepository,
            relayManager = relayManager,
            notePublisher = notePublisher,
            notifications = notifications,
            algorithmStore = algorithmStore,
            homeViewModel = homeViewModel,
            privacyPrefs = privacyPrefs,
            profileLookup = profileLookup,
            showBackButton = true,
            onBack = {
                if (initialSection != null && openSection == initialSection) {
                    onBack()
                } else {
                    openSection = null
                }
            },
        )
        return
    }

    val identity by identityViewModel.state.collectAsStateWithLifecycle()
    val feedProfiles by homeViewModel.feedProfiles.collectAsStateWithLifecycle()
    val account = identity.account
    val accountProfile = account?.let { feedProfiles[it.pubkeyHex] }
    var confirmSignOut by remember { mutableStateOf(false) }
    val appVersion = installedAppVersion(androidx.compose.ui.platform.LocalContext.current)
    val activeDualPaneSection = openSection ?: "algorithm"

    Column(Modifier.fillMaxSize().background(BitOSColors.background)) {
        // Sticky top bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.W800,
                color = BitOSColors.textPrimary,
            )
            TextButton(onClick = onBack) {
                Text("Done", color = BitOSColors.primary, fontWeight = FontWeight.W700)
            }
        }
        androidx.compose.material3.HorizontalDivider(thickness = 0.5.dp, color = BitOSColors.divider)

        if (isDualPane) {
            Row(Modifier.fillMaxSize()) {
                SettingsHubContent(
                    accountPubkey = account?.pubkeyHex,
                    accountNpub = account?.npub,
                    accountProfile = accountProfile,
                    store = store,
                    appVersion = appVersion,
                    selectedKey = activeDualPaneSection,
                    onSelectSection = { openSection = it },
                    onRequestSignOut = { confirmSignOut = true },
                    modifier = Modifier
                        .width(AdaptiveLayoutDefaults.MasterPaneWidth)
                        .fillMaxHeight(),
                )
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(0.5.dp)
                        .background(BitOSColors.divider),
                )
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    SettingsDetail(
                        sectionKey = activeDualPaneSection,
                        identityViewModel = identityViewModel,
                        store = store,
                        feedRepository = feedRepository,
                        relayManager = relayManager,
                        notePublisher = notePublisher,
                        notifications = notifications,
                        algorithmStore = algorithmStore,
                        homeViewModel = homeViewModel,
                        privacyPrefs = privacyPrefs,
                        profileLookup = profileLookup,
                        showBackButton = false,
                        onBack = onBack,
                    )
                }
            }
        } else {
            AdaptiveContentFrame(modifier = Modifier.fillMaxSize()) {
                SettingsHubContent(
                    accountPubkey = account?.pubkeyHex,
                    accountNpub = account?.npub,
                    accountProfile = accountProfile,
                    store = store,
                    appVersion = appVersion,
                    selectedKey = null,
                    onSelectSection = { openSection = it },
                    onRequestSignOut = { confirmSignOut = true },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (confirmSignOut) {
        space.bitos.app.ui.components.ConfirmDialog(
            title = "Sign out of this account?",
            body = "Your account stays sealed on this device — you can switch back to it anytime.",
            confirmLabel = "Sign out",
            destructive = true,
            onConfirm = {
                identityViewModel.signOut()
                confirmSignOut = false
            },
            onDismiss = { confirmSignOut = false },
        )
    }
}

@Composable
private fun SettingsHubContent(
    accountPubkey: String?,
    accountNpub: String?,
    accountProfile: space.bitos.core.model.ProfileMetadata?,
    store: SettingsStore,
    appVersion: String,
    selectedKey: String?,
    onSelectSection: (String) -> Unit,
    onRequestSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // ── Account hero ─────────────────────────────────────────────
        SectionCard {
            if (accountPubkey != null && accountNpub != null) {
                val accountSelected = selectedKey == "account"
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            if (accountSelected) BitOSColors.primary.copy(alpha = 0.12f) else Color.Transparent,
                        )
                        .clickable { onSelectSection("account") }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PubkeyAvatar(
                        pubkey = accountPubkey,
                        size = 50,
                        pictureUrl = accountProfile?.picture,
                        label = accountProfile?.bestDisplayName,
                        hasLightning = !accountProfile?.lud16.isNullOrBlank(),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            accountProfile?.bestDisplayName?.takeIf { it.isNotBlank() } ?: "Your account",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.W700,
                            color = if (accountSelected) BitOSColors.primary else BitOSColors.textPrimary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Text(
                            store.shortNpub(accountNpub),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = BitOSColors.textSecondary,
                        )
                    }
                    Chevron(selected = accountSelected)
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("No account", fontSize = 16.sp, fontWeight = FontWeight.W700, color = BitOSColors.textPrimary)
                    Text(
                        "Create or import a key from the You tab to start publishing.",
                        fontSize = 13.sp,
                        color = BitOSColors.textSecondary,
                    )
                }
            }
        }

        SectionGroupLabel("Preferences")
        SectionCard {
            val prefs = sectionSpecs.filter { it.group == "PREFERENCES" }
            prefs.forEachIndexed { index, spec ->
                SectionRow(spec, selected = selectedKey == spec.key) { onSelectSection(spec.key) }
                if (index < prefs.lastIndex) SectionRowDivider()
            }
        }

        SectionGroupLabel("Content")
        SectionCard {
            val content = sectionSpecs.filter { it.group == "CONTENT" }
            content.forEachIndexed { index, spec ->
                SectionRow(spec, selected = selectedKey == spec.key) { onSelectSection(spec.key) }
                if (index < content.lastIndex) SectionRowDivider()
            }
        }

        SectionGroupLabel("Support")
        SectionCard {
            val support = sectionSpecs.filter { it.group == "SUPPORT" }
            support.forEachIndexed { index, spec ->
                SectionRow(spec, selected = selectedKey == spec.key) { onSelectSection(spec.key) }
                if (index < support.lastIndex) SectionRowDivider()
            }
        }

        if (accountPubkey != null) {
            Spacer(Modifier.height(14.dp))
            SectionCard {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRequestSignOut)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Sign out",
                        color = BitOSColors.error,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.W700,
                    )
                }
            }
        }

        // Official wordmark (theme-aware) above the version line.
        BrandWordmark(
            height = 16.dp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 20.dp),
        )
        Text(
            "BitOS $appVersion",
            fontSize = 11.sp,
            color = BitOSColors.textTertiary,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp, bottom = 20.dp),
        )
    }
}

// ── Section catalog presentation (labels/icons/tints stay native) ─────

private data class SectionSpec(
    val key: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val group: String,
)

private val sectionSpecs = listOf(
    SectionSpec("account", "Account", AppIcons.User, Color(0xFF2F95F6), "HERO"),
    SectionSpec("lightning", "Lightning & Zaps", AppIcons.Zap, Color(0xFFFF9500), "PREFERENCES"),
    SectionSpec("privacy", "Privacy", AppIcons.Lock, Color(0xFF5856D6), "PREFERENCES"),
    SectionSpec("notifications", "Notifications", AppIcons.Inbox, Color(0xFFFF3B30), "PREFERENCES"),
    SectionSpec("appearance", "Appearance", AppIcons.Looks, Color(0xFFFF2D92), "PREFERENCES"),
    SectionSpec("algorithm", "Algorithm & Feed", AppIcons.Algorithm, Color(0xFFBF5AF2), "PREFERENCES"),
    SectionSpec("security", "Security", AppIcons.Shield, Color(0xFFFF9500), "CONTENT"),
    SectionSpec("media", "Media", AppIcons.MediaSettings, Color(0xFF34C759), "CONTENT"),
    SectionSpec("language", "Language & Region", AppIcons.Language, Color(0xFF5AC8FA), "CONTENT"),
    SectionSpec("relays", "Relays", AppIcons.Relays, Color(0xFF5AC8FA), "CONTENT"),
    SectionSpec("help", "Help & FAQ", AppIcons.Help, Color(0xFF32ADE6), "SUPPORT"),
    SectionSpec("about", "About", AppIcons.Info, Color(0xFF8E8E93), "SUPPORT"),
)

// ── Shared building blocks ─────────────────────────────────────────────

@Composable
private fun SectionGroupLabel(label: String) {
    Text(
        label.uppercase(),
        fontSize = 11.sp, fontWeight = FontWeight.W700,
        color = BitOSColors.textTertiary,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BitOSColors.surface.copy(alpha = 0.6f))
            .border(1.dp, BitOSColors.border.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
    ) { content() }
}

@Composable
private fun SectionRowDivider() {
    androidx.compose.material3.HorizontalDivider(
        thickness = 0.5.dp,
        color = BitOSColors.divider.copy(alpha = 0.6f),
        modifier = Modifier.padding(start = 62.dp, end = 12.dp),
    )
}

@Composable
private fun SectionRow(spec: SectionSpec, selected: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) BitOSColors.primary.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HexIconTile(icon = spec.icon, tint = spec.tint, size = 36)
        Spacer(Modifier.width(12.dp))
        Text(
            spec.label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.W700 else FontWeight.W500,
            color = if (selected) BitOSColors.primary else BitOSColors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Chevron(selected = selected)
    }
}

/** Hex tile matching the iOS `HexIcon` / legacy Flutter `HexIconTile`
 *  (12% tint background + 1.2dp ring inside the brand hexagon). */
@Composable
internal fun HexIconTile(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, size: Int = 38) {
    Box(
        Modifier
            .size(size.dp)
            .clip(HexShape())
            .background(tint.copy(alpha = 0.12f))
            .border(1.2.dp, tint.copy(alpha = 0.35f), HexShape()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((size * 0.48f).dp))
    }
}

@Composable
private fun Chevron(selected: Boolean = false) {
    Icon(
        AppIcons.ChevronRight,
        contentDescription = null,
        tint = if (selected) BitOSColors.primary else BitOSColors.textTertiary,
    )
}

// ── Detail screens ─────────────────────────────────────────────────────

@Composable
private fun SettingsDetail(
    sectionKey: String,
    identityViewModel: IdentityViewModel,
    store: SettingsStore,
    feedRepository: FeedRepository,
    relayManager: RelayManager,
    notePublisher: NotePublisher,
    notifications: space.bitos.app.data.feed.NotificationRepository,
    algorithmStore: space.bitos.app.data.feed.AlgorithmStore,
    homeViewModel: space.bitos.app.ui.feed.HomeViewModel,
    privacyPrefs: space.bitos.app.data.settings.PrivacyPrefsStore,
    profileLookup: space.bitos.app.data.feed.ProfileLookupStore,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
) {
    val snapshot by store.snapshot.collectAsStateWithLifecycle()
    val spec = remember(sectionKey) { sectionSpecs.firstOrNull { it.key == sectionKey } }

    Column(Modifier.fillMaxSize().background(BitOSColors.background)) {
        // Sticky subpage navigation bar with explicit Back affordance (single-pane).
        Row(
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (showBackButton) 6.dp else 16.dp,
                    vertical = if (showBackButton) 8.dp else 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBackButton) {
                androidx.compose.material3.IconButton(onClick = onBack) {
                    Icon(
                        AppIcons.Back,
                        contentDescription = "Back",
                        tint = BitOSColors.textPrimary,
                    )
                }
            }
            if (spec != null) {
                HexIconTile(icon = spec.icon, tint = spec.tint, size = 30)
                Spacer(Modifier.width(10.dp))
            }
            Text(
                detailTitle(sectionKey),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.W700,
                color = BitOSColors.textPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        androidx.compose.material3.HorizontalDivider(thickness = 0.5.dp, color = BitOSColors.divider)

        AdaptiveContentFrame(modifier = Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (sectionKey) {
                    "notifications" -> NotificationsDetail(snapshot, store, notifications)
                    "appearance" -> AppearanceDetail(snapshot, store)
                    "algorithm" -> AlgorithmDetail(snapshot, store, algorithmStore)
                    "media" -> MediaDetail(snapshot, store)
                    "language" -> LanguageDetail(snapshot, store)
                    "account" -> AccountDetail(identityViewModel, store, feedRepository)
                    "about" -> AboutDetail(store)
                    "security" -> SecurityDetail(identityViewModel)
                    "lightning" -> LightningDetail(snapshot, store)
                    "privacy" -> PrivacyDetail(snapshot, store, homeViewModel, identityViewModel, notePublisher, relayManager, privacyPrefs)
                    "relays" -> RelaysDetail(feedRepository, relayManager, identityViewModel, notePublisher)
                    "help" -> HelpDetail(profileLookup)
                    else -> PendingDetail(sectionKey)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private fun detailTitle(key: String): String =
    sectionSpecs.firstOrNull { it.key == key }?.label ?: key.replaceFirstChar { it.uppercase() }

@Composable
private fun NotificationsDetail(
    snapshot: space.bitos.core.settings.SettingsSnapshot,
    store: SettingsStore,
    notifications: space.bitos.app.data.feed.NotificationRepository,
) {
    val notifState by notifications.state.collectAsStateWithLifecycle()
    val muted = notifState.mutedKinds
    DetailCard("Notifications") {
        PrefRow("Notifications", snapshot.notificationsEnabled) {
            store.setRaw(space.bitos.core.settings.SettingsContract.KEY_NOTIFICATIONS_ENABLED, if (it) "1" else "0")
        }
        PrefRow("Sound", snapshot.soundEnabled, enabled = snapshot.notificationsEnabled) {
            store.setRaw(space.bitos.core.settings.SettingsContract.KEY_SOUND_ENABLED, if (it) "1" else "0")
        }
        PrefRow("Haptics", snapshot.hapticEnabled) {
            store.setRaw(space.bitos.core.settings.SettingsContract.KEY_HAPTIC_ENABLED, if (it) "1" else "0")
        }
    }
    Footnote("Push delivery arrives with the notification service (APP-012).")
    DetailCard("Notify me about") {
        for (kind in space.bitos.core.model.NotificationKind.entries) {
            PrefRow(notificationTypeLabel(kind), kind !in muted) { enabled ->
                val next = if (enabled) muted - kind else muted + kind
                notifications.setMutedKinds(next)
            }
        }
    }
    Footnote("Muted types drop from the inbox, unread counts and the Activity badge (same mutes as the inbox header menu).")
}

private fun notificationTypeLabel(kind: space.bitos.core.model.NotificationKind): String = when (kind) {
    space.bitos.core.model.NotificationKind.REPLY -> "Replies"
    space.bitos.core.model.NotificationKind.MENTION -> "Mentions"
    space.bitos.core.model.NotificationKind.REACTION -> "Likes"
    space.bitos.core.model.NotificationKind.REPOST -> "Reposts"
    space.bitos.core.model.NotificationKind.ZAP -> "Zaps"
    space.bitos.core.model.NotificationKind.FOLLOW -> "New follows"
}

@Composable
private fun AppearanceDetail(
    snapshot: space.bitos.core.settings.SettingsSnapshot,
    store: SettingsStore,
) {
    DetailCard("Theme") {
        OptionRow(
            title = "",
            options = listOf("light" to "Light", "dark" to "Dark", "system" to "System"),
            selected = snapshot.themeMode.wire,
        ) { store.setRaw(space.bitos.core.settings.SettingsContract.KEY_THEME_MODE, it) }
    }
    Footnote("Applies immediately — System follows your device's light/dark setting.")
    DetailCard("Text Size") {
        OptionRow(
            title = "",
            options = listOf("small" to "Small", "default" to "Default", "large" to "Large", "extra_large" to "Extra Large"),
            selected = snapshot.fontSize.wire,
        ) { store.setRaw(space.bitos.core.settings.SettingsContract.KEY_FONT_SIZE, it) }
    }
    Footnote("Text scaling applies app-wide on top of your system font scale.")
    DetailCard("Layout") {
        PrefRow("Compact mode", snapshot.compactMode) {
            store.setRaw(space.bitos.core.settings.SettingsContract.KEY_COMPACT_MODE, if (it) "1" else "0")
        }
    }
    DetailCard("Accent Color") {
        AccentPaletteRow(
            selectedHex = snapshot.accentColorHex,
            onPick = { store.setRaw(space.bitos.core.settings.SettingsContract.KEY_ACCENT_COLOR, it) },
        )
    }
    Footnote("Accent restyles brand actions app-wide immediately.")
}

@Composable
private fun AlgorithmDetail(
    snapshot: space.bitos.core.settings.SettingsSnapshot,
    store: SettingsStore,
    algorithmStore: space.bitos.app.data.feed.AlgorithmStore,
) {
    val C = space.bitos.core.settings.SettingsContract
    val algo by algorithmStore.snapshot.collectAsStateWithLifecycle()
    var surface by remember { mutableStateOf<space.bitos.core.feed.AlgorithmSurface>(space.bitos.core.feed.AlgorithmSurface.FEED) }
    val setting = algo.surfaces[surface] ?: space.bitos.core.feed.AlgorithmContract.preset(
        surface, space.bitos.core.feed.AlgorithmPresetId.BALANCED,
    )
    val preset = algorithmStore.detectPreset(surface)

    DetailCard("Feed") {
        OptionRow("Timeline", listOf("latest" to "Latest", "trending" to "Trending"), snapshot.feedTimeline.wire) {
            store.setRaw(C.KEY_FEED_TIMELINE, it)
        }
        PrefRow("Media previews", snapshot.mediaPreview) { store.setRaw(C.KEY_FEED_MEDIA_PREVIEW, if (it) "1" else "0") }
        PrefRow("Show reactions", snapshot.showReactions) { store.setRaw(C.KEY_FEED_SHOW_REACTIONS, if (it) "1" else "0") }
        PrefRow("Protocol notes", snapshot.showProtocolNotes) { store.setRaw(C.KEY_FEED_SHOW_PROTOCOL_NOTES, if (it) "1" else "0") }
    }
    Footnote("Serialized channel records, such as channel:__roster, are hidden by default.")

    // ── Ranking (origin AlgorithmSettings parity) ─────────────────────
    DetailCard("Freshness") {
        OptionRow(
            "Recency half-life",
            listOf(
                1 to "Live · 1h",
                6 to "Balanced · 6h",
                24 to "Relaxed · 24h",
                72 to "Chill · 3d",
            ).map { (h, label) -> h.toString() to label },
            selected = space.bitos.core.feed.AlgorithmContract.FRESHNESS_STEPS_HOURS
                .firstOrNull { it == algo.freshnessHours }?.toString()
                ?: space.bitos.core.feed.AlgorithmContract.FRESHNESS_DEFAULT_HOURS.toString(),
        ) { algorithmStore.setFreshness(it.toInt()) }
    }
    Footnote("Freshness retunes the recency signal everywhere — older notes survive longer at higher steps.")

    DetailCard("Surfaces") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (s in space.bitos.core.feed.AlgorithmSurface.entries) {
                    space.bitos.app.ui.designsystem.AppChip(
                        text = s.name.lowercase().replaceFirstChar { it.uppercase() },
                        active = s == surface,
                        onClick = { surface = s },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            PrefRow(
                "Ranked ${surface.name.lowercase()}",
                setting.enabled,
            ) { algorithmStore.setEnabled(surface, it) }
            if (setting.enabled) {
                PrefRow("Diverse authors", setting.diversityEnabled) { enabled ->
                    algorithmStore.setDiversity(surface, enabled)
                }
            }
            if (!setting.enabled) {
                Footnote("Off = strict reverse-chronological — never hidden.")
            }
        }
    }

    if (setting.enabled) {
        DetailCard("Preset") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for ((id, label) in listOf(
                        space.bitos.core.feed.AlgorithmPresetId.LATEST to "Latest",
                        space.bitos.core.feed.AlgorithmPresetId.BALANCED to "Balanced",
                        space.bitos.core.feed.AlgorithmPresetId.TRENDING to "Trending",
                        space.bitos.core.feed.AlgorithmPresetId.TRUSTED to "Trusted",
                    )) {
                        space.bitos.app.ui.designsystem.AppChip(
                            text = label,
                            active = id == preset,
                            onClick = { algorithmStore.setPreset(surface, id) },
                        )
                    }
                    if (preset == space.bitos.core.feed.AlgorithmPresetId.CUSTOM) {
                        space.bitos.app.ui.designsystem.AppChip(
                            text = "Custom",
                            active = true,
                        )
                    }
                }
            }
        }

        DetailCard("Signals") {
            MixBar(setting)
            val signals = space.bitos.core.feed.AlgorithmSignal.entries
            val totalWeight = setting.signals.values.filter { it.enabled && it.weight > 0 }.sumOf { it.weight }
            signals.forEachIndexed { index, signal ->
                SignalRow(
                    signal = signal,
                    config = setting.signals[signal] ?: space.bitos.core.feed.SignalSetting(false, 0.0),
                    totalWeight = totalWeight,
                    onChange = { enabled, weight -> algorithmStore.setSignal(surface, signal, enabled, weight) },
                )
                if (index < signals.lastIndex) {
                    androidx.compose.material3.HorizontalDivider(
                        thickness = 0.5.dp,
                        color = BitOSColors.divider.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }
        }
        Footnote("Weights re-balance live — turning a signal off instantly re-normalizes the mix. Topics & Web-of-trust contribute once their data feeds land (W2).")
    TextButton(
        onClick = { algorithmStore.setPreset(surface, preset) },
        modifier = Modifier.padding(horizontal = 4.dp),
    ) {
        Text("Reset to preset", color = BitOSColors.primary, fontWeight = FontWeight.W600)
    }
    }
}

@Composable
private fun MixBar(setting: space.bitos.core.feed.SurfaceSetting) {
    val active = setting.signals.entries.filter { it.value.enabled && it.value.weight > 0 }
    if (active.isEmpty()) return
    val total = active.sumOf { it.value.weight }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)
            .height(8.dp)
            .clip(RoundedCornerShape(99.dp)),
    ) {
        for ((signal, config) in active) {
            Box(
                Modifier
                    .weight((config.weight / total).toFloat())
                    .fillMaxHeight()
                    .background(signalColor(signal)),
            )
        }
    }
}

@Composable
private fun signalColor(signal: space.bitos.core.feed.AlgorithmSignal): Color = when (signal) {
    space.bitos.core.feed.AlgorithmSignal.RECENCY -> BitOSColors.primary
    space.bitos.core.feed.AlgorithmSignal.ENGAGEMENT -> BitOSColors.like
    space.bitos.core.feed.AlgorithmSignal.ZAPS -> BitOSColors.zap
    space.bitos.core.feed.AlgorithmSignal.AFFINITY -> BitOSColors.reply
    space.bitos.core.feed.AlgorithmSignal.TOPICS -> BitOSColors.accent
    space.bitos.core.feed.AlgorithmSignal.WOT -> BitOSColors.success
}

@Composable
private fun SignalRow(
    signal: space.bitos.core.feed.AlgorithmSignal,
    config: space.bitos.core.feed.SignalSetting,
    totalWeight: Double,
    onChange: (Boolean, Double) -> Unit,
) {
    val tint = signalColor(signal)
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(tint))
            Spacer(Modifier.width(10.dp))
            Text(
                signal.name.lowercase().replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W500,
                color = if (config.enabled) BitOSColors.textPrimary else BitOSColors.textTertiary,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (config.enabled && totalWeight > 0) "${(config.weight / totalWeight * 100).toInt()}%" else "—",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = BitOSColors.textSecondary,
            )
            Spacer(Modifier.width(12.dp))
            space.bitos.app.ui.designsystem.AppSwitch(
                checked = config.enabled,
                onCheckedChange = { onChange(it, config.weight) },
            )
        }
        if (config.enabled) {
            space.bitos.app.ui.components.BitosSlider(
                value = config.weight.toFloat(),
                onValueChange = { onChange(true, it.toDouble()) },
                valueRange = 0.05f..1f,
                activeColor = tint,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun MediaDetail(
    snapshot: space.bitos.core.settings.SettingsSnapshot,
    store: SettingsStore,
) {
    val C = space.bitos.core.settings.SettingsContract
    DetailCard("Playback") {
        OptionRow("Autoplay", listOf("always" to "Always", "wifi" to "Wi-Fi Only", "never" to "Never"), snapshot.mediaAutoPlay.wire) {
            store.setRaw(C.KEY_MEDIA_AUTO_PLAY, it)
        }
        OptionRow("Video quality", listOf("auto" to "Auto", "high" to "High", "low" to "Low"), snapshot.videoQuality.wire) {
            store.setRaw(C.KEY_VIDEO_QUALITY, it)
        }
        OptionRow(
            "Playback rate",
            listOf("0.5" to "0.5×", "0.75" to "0.75×", "1" to "1×", "1.25" to "1.25×", "1.5" to "1.5×", "2" to "2×"),
            snapshot.videoPlaybackRate.wire,
        ) {
            store.setRaw(C.KEY_VIDEO_PLAYBACK_RATE, it)
        }
    }
    Footnote("Autoplay honors the network policy above; downloads stay hash-verified (Blossom).")
    DetailCard("Uploads") {
        InfoLine("Provider", "Blossom (default)")
    }
    Footnote("Hash-verified Blossom uploads before signing; S3/Cloudinary fallbacks arrive with the media wave.")
}

@Composable
private fun LanguageDetail(
    snapshot: space.bitos.core.settings.SettingsSnapshot,
    store: SettingsStore,
) {
    val C = space.bitos.core.settings.SettingsContract
    DetailCard("Language") {
        OptionRow("Language", listOf("en" to "English", "lo" to "ລາວ / Lao"), snapshot.language.wire) {
            store.setRaw(C.KEY_LANGUAGE, it)
        }
    }
    Footnote("Lao translation strings arrive with APP-024.")
    DetailCard("Region") {
        OptionRow("Date format", listOf("MDY" to "Month · Day · Year", "DMY" to "Day · Month · Year", "YMD" to "Year · Month · Day"), snapshot.dateFormat.wire) {
            store.setRaw(C.KEY_DATE_FORMAT, it)
        }
        InfoLine("Time zone", if (snapshot.timeZone == "auto") "Automatic" else snapshot.timeZone)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AccountDetail(
    identityViewModel: IdentityViewModel,
    store: SettingsStore,
    feedRepository: FeedRepository,
) {
    val identity by identityViewModel.state.collectAsStateWithLifecycle()
    val profileEditState by identityViewModel.profileEditState.collectAsStateWithLifecycle()
    val registered by identityViewModel.registeredAccounts.collectAsStateWithLifecycle()
    val activePubkey by identityViewModel.activeRegistryPubkey.collectAsStateWithLifecycle()
    val snapshot by store.snapshot.collectAsStateWithLifecycle()
    val account = identity.account
    val clipboard = LocalClipboardManager.current
    var npubCopied by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    // Removal is gated by ConfirmDialog — never an in-place button swap.
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    // APP-018a row 1: switches ride the branded overlay (MoreScreen parity).
    var switchTarget by remember {
        mutableStateOf<space.bitos.core.identity.RegisteredAccount?>(null)
    }

    if (account == null) {
        Footnote("No account — create or import a key on the You tab.")
        return
    }
    if (showEdit) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showEdit = false }) {
            space.bitos.app.ui.profile.ProfileEditContent(
                initialNip05 = "",
                initialLud16 = "",
                error = profileEditState.error,
                busy = profileEditState.busy,
                onPublish = { name, displayName, about, nip05, lud16, picture, banner, website ->
                    identityViewModel.publishProfile(name, displayName, about, nip05, lud16, picture, banner, website)
                },
                onClose = { showEdit = false; identityViewModel.clearProfileEditError() },
            )
        }
    }
    DetailCard("Identity") {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PubkeyAvatar(pubkey = account.pubkeyHex, size = 48)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Your account", fontSize = 15.sp, fontWeight = FontWeight.W600, color = BitOSColors.textPrimary)
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(account.npub)); npubCopied = true
                }) {
                    Text(
                        if (npubCopied) "copied ✓" else store.shortNpub(account.npub),
                        fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = BitOSColors.primary,
                    )
                }
            }
        }
        TextButton(onClick = { showEdit = true }, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text("Edit profile", color = BitOSColors.primary, fontWeight = FontWeight.W600)
        }
    }

    DetailCard("Accounts on this device") {
        if (registered.isEmpty()) {
            Text(
                "No saved accounts — create or import a key on the You tab.",
                fontSize = 13.sp, color = BitOSColors.textSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        } else {
            for (acct in registered) {
                val isActive = acct.pubkeyHex == (activePubkey ?: account?.pubkeyHex)
                var displayName by remember(acct.pubkeyHex) { mutableStateOf(acct.displayName ?: "") }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isActive) { switchTarget = acct }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PubkeyAvatar(pubkey = acct.pubkeyHex, size = 36)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            displayName.ifEmpty { "Account" },
                            fontSize = 14.sp, fontWeight = if (isActive) FontWeight.W700 else FontWeight.W500,
                            color = BitOSColors.textPrimary,
                        )
                        Text(
                            store.shortNpub(acct.npub),
                            fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = BitOSColors.textSecondary,
                        )
                    }
                    if (isActive) {
                        Icon(
                            AppIcons.Zap,
                            contentDescription = "Active account",
                            tint = BitOSColors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    TextButton(onClick = { confirmRemove = acct.pubkeyHex }) {
                        Text("Remove", color = BitOSColors.textSecondary)
                    }
                }
            }
            // Description rides inside the card here — pad it like a card row
            // (Footnote's 4dp is for page-background placement only).
            Text(
                "Switching keeps every account sealed on this device — one tap back. Remove wipes that account's key (back it up first).",
                fontSize = 12.sp, color = BitOSColors.textTertiary,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
            )
        }
    }

    DetailCard("Storage") {
        InfoLine("Settings cache", store.cacheSizeLabel())
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        TextButton(onClick = {
            store.clearCache()
            scope.launch { feedRepository.clearEventCache() }
        }) {
            Text("Clear cache (keeps theme & language)", color = BitOSColors.error, fontWeight = FontWeight.W600)
        }
    }

    switchTarget?.let { target ->
        space.bitos.app.ui.components.AccountSwitchOverlay(
            fromPubkey = (activePubkey ?: account?.pubkeyHex),
            toPubkey = target.pubkeyHex,
            toName = target.displayName ?: target.npub.take(10) + "…",
            hapticsEnabled = { snapshot.hapticEnabled },
            switchAction = { identityViewModel.switchTo(target.pubkeyHex) },
            onFinished = { switchTarget = null },
        )
    }

    confirmRemove?.let { pubkey ->
        val target = registered.firstOrNull { it.pubkeyHex == pubkey }
        val next = registered.firstOrNull { it.pubkeyHex != pubkey }
        val consequence = "That account's sealed key is wiped from this device — without an nsec backup it can't be restored here."
        space.bitos.app.ui.components.ConfirmDialog(
            title = "Remove ${target?.displayName?.takeIf { it.isNotBlank() } ?: "account"} from this device?",
            body = if (next != null) {
                "$consequence You'll switch to ${next.displayName?.takeIf { it.isNotBlank() } ?: "your other saved account"}."
            } else {
                "$consequence It's your only saved account, so you'll be signed out to browse."
            },
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = {
                identityViewModel.removeRegisteredAccount(pubkey)
                confirmRemove = null
            },
            onDismiss = { confirmRemove = null },
        )
    }
}

@Composable
private fun AboutDetail(store: SettingsStore) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val version = installedAppVersion(context)
    val facts = space.bitos.core.settings.AppFacts

    // Brand card (legacy About hero parity).
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BitOSColors.surface.copy(alpha = 0.6f))
            .border(1.dp, BitOSColors.border.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HexIconTile(icon = AppIcons.Zap, tint = BitOSColors.primary, size = 56)
        Spacer(Modifier.height(10.dp))
        Text(facts.APP_NAME, fontSize = 20.sp, fontWeight = FontWeight.W800, color = BitOSColors.textPrimary)
        Text(
            "version $version · built on ${facts.BUILT_ON} · ${facts.LICENSE}",
            fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = BitOSColors.textTertiary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            facts.TAGLINE,
            fontSize = 13.sp, color = BitOSColors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }

    DetailCard("Supported NIPs") {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (nip in facts.SUPPORTED_NIPS) {
                Text(
                    "NIP-${if (nip < 10) "0$nip" else "$nip"}",
                    fontSize = 10.sp, fontFamily = FontFamily.Monospace,
                    color = BitOSColors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(BitOSColors.surfaceOverlay.copy(alpha = 0.5f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
    Footnote("Only NIPs live in this client are listed — the list grows with each shipped wave.")

    DetailCard("Version") {
        InfoLine("Settings schema", "v${space.bitos.core.settings.SettingsContract.SCHEMA_VERSION}")
        InfoLine("App facts schema", "v${space.bitos.core.settings.AppFacts.SCHEMA_VERSION}")
        InfoLine("Contract keys", "${space.bitos.core.settings.SettingsContract.SECTIONS.size} sections")
    }
    Footnote("Notes are canonical signed events; this app is a projection of them.")
}

private fun installedAppVersion(context: android.content.Context): String = try {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    "${packageInfo.versionName} (${packageInfo.longVersionCode})"
} catch (_: Exception) {
    "${space.bitos.app.BuildConfig.VERSION_NAME} (${space.bitos.app.BuildConfig.VERSION_CODE})"
}

@Composable
private fun PendingDetail(sectionKey: String) {
    Footnote("Coming in a later wave.")
}

// ── Security (legacy SecurityPage parity: keys + danger zone) ─────────

@Composable
private fun SecurityDetail(identityViewModel: IdentityViewModel) {
    val identity by identityViewModel.state.collectAsStateWithLifecycle()
    val registered by identityViewModel.registeredAccounts.collectAsStateWithLifecycle()
    val account = identity.account ?: run {
        Footnote("No account — create or import a key on the You tab.")
        return
    }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copiedToken by remember { mutableStateOf<String?>(null) }
    var nsec by remember { mutableStateOf<String?>(null) }
    var confirmReveal by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }

    DetailCard("Keys") {
        KeyRow("npub (public)", account.npub, "npub", copiedToken) {
            clipboard.setText(AnnotatedString(account.npub))
            copiedToken = "npub"
        }
        val secret = nsec
        if (secret != null) {
            KeyRow("nsec (secret)", secret, "nsec", copiedToken) {
                clipboard.setText(AnnotatedString(secret))
                copiedToken = "nsec"
            }
        } else if (confirmReveal) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    "Anyone with your nsec controls your identity. Never share or screenshot it.",
                    fontSize = 12.sp, color = BitOSColors.textSecondary,
                )
                Row {
                    TextButton(onClick = {
                        confirmReveal = false
                        scope.launch { nsec = identityViewModel.revealNsec() }
                    }) { Text("Reveal", color = BitOSColors.error, fontWeight = FontWeight.W600) }
                    TextButton(onClick = { confirmReveal = false }) {
                        Text("Cancel", color = BitOSColors.textSecondary)
                    }
                }
            }
        } else {
            TextButton(onClick = { confirmReveal = true }, modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Reveal secret key (nsec)", color = BitOSColors.error, fontWeight = FontWeight.W600)
            }
        }
    }
    Footnote("Back up your nsec somewhere safe — it is the only way to recover this account.")

    DetailCard("Danger zone") {
        TextButton(onClick = { confirmRemove = true }, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text("Remove key from this device", color = BitOSColors.error, fontWeight = FontWeight.W600)
        }
    }
    Footnote("Keeps every saved theme and feed preference — only the active key is removed.")

    if (confirmRemove) {
        val next = registered.firstOrNull { it.pubkeyHex != identity.account?.pubkeyHex }
        space.bitos.app.ui.components.ConfirmDialog(
            title = "Remove the active key from this device?",
            body = if (next != null) {
                "The active key is wiped — back up your nsec first or this identity can't be restored here. " +
                    "You'll switch to ${next.displayName?.takeIf { it.isNotBlank() } ?: "your other saved account"}."
            } else {
                "The active key is wiped — back up your nsec first or this identity can't be restored here. " +
                    "Themes and feed preferences stay; you'll be signed out to browse."
            },
            confirmLabel = "Remove key",
            destructive = true,
            onConfirm = {
                identityViewModel.removeAccount()
                confirmRemove = false
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

@Composable
private fun KeyRow(label: String, value: String, token: String, copiedToken: String?, onCopy: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.W600, color = BitOSColors.textPrimary)
        Text(
            value,
            fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = BitOSColors.textSecondary,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        if (copiedToken == token) {
            Text("copied ✓", fontSize = 11.sp, color = BitOSColors.success)
        }
    }
}

// ── Lightning (legacy parity: default zap amount) ─────────────────────

@Composable
private fun LightningDetail(
    snapshot: space.bitos.core.settings.SettingsSnapshot,
    store: SettingsStore,
) {
    val C = space.bitos.core.settings.SettingsContract
    DetailCard("Zaps") {
        ZapAmountRow(snapshot.defaultZapAmount) { store.setRaw(C.KEY_DEFAULT_ZAP_AMOUNT, it.toString()) }
    }
    Footnote("Wallet pairing (LNURL/NWC) and the sats ledger arrive with the wallet wave (APP-014).")
}

// ── Privacy (live rows + honest pending gates) ────────────────────────

@Composable
private fun PrivacyDetail(
    snapshot: space.bitos.core.settings.SettingsSnapshot,
    store: SettingsStore,
    homeViewModel: space.bitos.app.ui.feed.HomeViewModel,
    identityViewModel: IdentityViewModel,
    notePublisher: NotePublisher,
    relayManager: RelayManager,
    privacyPrefs: space.bitos.app.data.settings.PrivacyPrefsStore,
) {
    val privacy by privacyPrefs.state.collectAsStateWithLifecycle()
    val C = space.bitos.core.settings.SettingsContract
    val feedState by homeViewModel.state.collectAsStateWithLifecycle()
    val identity by identityViewModel.state.collectAsStateWithLifecycle()
    val publishState by notePublisher.state.collectAsStateWithLifecycle()
    val blocked = feedState.blocked

    DetailCard("Content") {
        OptionRow("Media auto-load", listOf("always" to "Always", "wifi" to "Wi-Fi Only", "never" to "Never"), snapshot.mediaAutoPlay.wire) {
            store.setRaw(C.KEY_MEDIA_AUTO_PLAY, it)
        }
        PrefRow("Protocol notes in feed", snapshot.showProtocolNotes) {
            store.setRaw(C.KEY_FEED_SHOW_PROTOCOL_NOTES, if (it) "1" else "0")
        }
        OptionRow(
            "Sensitive media",
            listOf("cover" to "Cover by default", "show" to "Show directly"),
            snapshot.sensitiveMedia.wire,
        ) { store.setRaw(C.KEY_SENSITIVE_MEDIA, it) }
    }
    Footnote("Cover keeps NIP-36 flagged notes behind a tap-to-reveal; Show renders them directly. Device-local choice.")

    DetailCard("Account privacy") {
        PrefRow("Private account", privacy.privateAccount) { enabled ->
            privacyPrefs.update { it.copy(privateAccount = enabled) }
        }
        PrefRow("Include client tag", privacy.includeClientTag) { enabled ->
            privacyPrefs.update { it.copy(includeClientTag = enabled) }
        }
        PrefRow("Activity visible to others", privacy.activityVisible) { enabled ->
            privacyPrefs.update { it.copy(activityVisible = enabled) }
        }
        PrefRow("Read receipts", privacy.readReceipts) { enabled ->
            privacyPrefs.update { it.copy(readReceipts = enabled) }
        }
        PrefRow("Show sensitive-content reason", privacy.sensitiveReason) { enabled ->
            privacyPrefs.update { it.copy(sensitiveReason = enabled) }
        }
        PrefRow("Allow story sharing", privacy.storyShare) { enabled ->
            privacyPrefs.update { it.copy(storyShare = enabled) }
        }
    }
    Footnote("Read receipts and story sharing take effect when DMs and stories ship (W2); the choices persist now — legacy parity.")

    DetailCard("Interactions") {
        OptionRow(
            "Who can message me",
            listOf("everyone" to "Everyone", "followers" to "Followers", "none" to "No one"),
            privacy.messagePermission.wire,
        ) { privacyPrefs.setMessagePermission(space.bitos.core.settings.MessagePermission.parse(it)) }
        OptionRow(
            "Who can comment",
            listOf("everyone" to "Everyone", "followers" to "Followers", "friends" to "Friends"),
            privacy.commentPermission.wire,
        ) { privacyPrefs.setCommentPermission(space.bitos.core.settings.CommentPermission.parse(it)) }
    }
    Footnote("Gates apply to incoming interactions (W2 DMs/comments enforcement; persisted now — legacy parity).")

    DetailCard("Blocked users") {
        if (blocked.isEmpty()) {
            Text(
                "No blocked authors on this account's kind-10004 list.",
                fontSize = 13.sp, color = BitOSColors.textSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        } else {
            for (pubkey in blocked.take(50)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PubkeyAvatar(pubkey = pubkey, size = 28)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        space.bitos.core.identity.NostrKeyCodec.npub(pubkey)
                            ?.let(store::shortNpub) ?: pubkey,
                        fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                        color = BitOSColors.textSecondary, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        notePublisher.dismiss()
                        notePublisher.publishBlockList(
                            blocked = blocked.filterNot { it == pubkey },
                            signerProvider = { identityViewModel.createSigner() },
                            writeRelays = relayManager.writeRelays(),
                        )
                    }) { Text("Unblock", color = BitOSColors.primary, fontWeight = FontWeight.W600) }
                }
            }
            if (blocked.size > 50) {
                Text(
                    "Showing first 50 of ${blocked.size} blocked authors.",
                    fontSize = 12.sp, color = BitOSColors.textTertiary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            PublishStatusLine(publishState)
            Text(
                "Unblock publishes a new kind-10004 head to your write relays.",
                fontSize = 12.sp, color = BitOSColors.textTertiary,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
            )
        }
    }
    Footnote("Blocked authors are filtered from feeds and the inbox (NIP-51). DM/mention gates and read receipts arrive with the DM wave.")
}

// ── Relays manager (APP-018 §3.18: CRUD, roles, status dots, NIP-65) ──

@Composable
private fun RelaysDetail(
    feedRepository: FeedRepository,
    relayManager: RelayManager,
    identityViewModel: IdentityViewModel,
    notePublisher: NotePublisher,
) {
    val feedState by feedRepository.state.collectAsStateWithLifecycle()
    val health = feedState.relayHealth
    val entries by relayManager.entries.collectAsStateWithLifecycle()
    val connections by relayManager.connectionStates.collectAsStateWithLifecycle()
    val publishState by notePublisher.state.collectAsStateWithLifecycle()
    val identity by identityViewModel.state.collectAsStateWithLifecycle()
    var addInput by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    DetailCard("Status") {
        InfoLine("Connected", "${health.connected}/${health.total}")
    }
    Footnote("Edits connect and disconnect sockets immediately and persist on this device.")

    DetailCard("Configured relays") {
        for (entry in entries) {
            RelayRow(
                entry = entry,
                state = connections[entry.url],
                onRemove = { relayManager.remove(entry.url) },
                onToggleRead = { relayManager.setRoles(entry.url, !entry.read, entry.write) },
                onToggleWrite = { relayManager.setRoles(entry.url, entry.read, !entry.write) },
                onTogglePrimary = { relayManager.setPrimary(entry.url, !entry.primary) },
            )
        }
    }
    Footnote("Roles follow NIP-65: read relays serve your feeds; write relays receive your events. A relay needs at least one role.")

    DetailCard("Add relay") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            OutlinedTextField(
                value = addInput,
                onValueChange = { addInput = it; addError = null },
                singleLine = true,
                isError = addError != null,
                placeholder = { Text("wss://relay.example.com", fontSize = 13.sp) },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
            if (addError != null) {
                Text(addError!!, fontSize = 12.sp, color = BitOSColors.error)
            }
            val suggestions = listOf("wss://nostr-01.yakihonne.com", "wss://relay.primal.net", "wss://relay.damus.io", "wss://nos.lol")
                .filterNot { url -> entries.any { it.url.value == url } }
            if (suggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    for (url in suggestions) {
                        Text(
                            url.removePrefix("wss://").removePrefix("relay."),
                            fontSize = 11.sp, color = BitOSColors.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(BitOSColors.primaryContainer)
                                .clickable { addInput = url; addError = null }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Row {
                TextButton(
                    onClick = {
                        if (!relayManager.add(addInput)) {
                            addError = when {
                                entries.any { it.url.value == addInput.trim() } -> "Already in your relay set."
                                entries.size >= space.bitos.core.model.RelayListContract.MAX_RELAYS ->
                                    "Relay set is full (${space.bitos.core.model.RelayListContract.MAX_RELAYS})."
                                else -> "Enter a valid wss:// relay URL."
                            }
                        } else {
                            addInput = ""
                        }
                    },
                    enabled = addInput.isNotBlank(),
                ) {
                    Icon(
                        AppIcons.Add,
                        contentDescription = null,
                        tint = BitOSColors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Add relay", color = BitOSColors.primary, fontWeight = FontWeight.W600)
                }
            }
        }
    }

    DetailCard("Publish") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (identity.account == null) {
                Footnote("Publishing the relay list (kind 10002) needs an account — create or import a key on the You tab.")
            } else {
                TextButton(onClick = {
                    notePublisher.dismiss()
                    notePublisher.publishRelayList(
                        relayListJson = relayManager.encode(),
                        signerProvider = { identityViewModel.createSigner() },
                        writeRelays = relayManager.writeRelays(),
                    )
                }) {
                    Icon(
                        AppIcons.Zap,
                        contentDescription = null,
                        tint = BitOSColors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Publish relay list (NIP-65)", color = BitOSColors.primary, fontWeight = FontWeight.W600)
                }
                PublishStatusLine(publishState)
            }
        }
    }
    Footnote("The published kind-10002 event advertises your relays to other clients (NIP-65).")
}

@Composable
private fun RelayRow(
    entry: space.bitos.core.model.RelayEntry,
    state: RelayConnectionState?,
    onRemove: () -> Unit,
    onToggleRead: () -> Unit,
    onToggleWrite: () -> Unit,
    onTogglePrimary: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(relayStateColor(state)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                entry.url.value,
                fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = BitOSColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (entry.write) {
                TextButton(onClick = onTogglePrimary) {
                    Text(
                        if (entry.primary) "★" else "☆",
                        fontSize = 16.sp,
                        color = if (entry.primary) BitOSColors.warning else BitOSColors.textTertiary,
                    )
                }
            }
            TextButton(onClick = onRemove) {
                Icon(
                    AppIcons.Delete,
                    contentDescription = "Remove ${entry.url.host()}",
                    tint = BitOSColors.error,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RoleChip("read", entry.read, onToggleRead)
            RoleChip("write", entry.write, onToggleWrite)
        }
    }
}

@Composable
private fun relayStateColor(state: RelayConnectionState?): Color = when (state) {
    RelayConnectionState.CONNECTED -> BitOSColors.success
    RelayConnectionState.CONNECTING, RelayConnectionState.RETRYING -> BitOSColors.warning
    else -> BitOSColors.textTertiary
}

@Composable
private fun RoleChip(label: String, active: Boolean, onClick: () -> Unit) {
    val color = if (active) BitOSColors.primary else BitOSColors.textTertiary
    Text(
        label,
        fontSize = 10.sp, fontWeight = FontWeight.W600,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(color.copy(alpha = 0.15f))
            .clickable(onClickLabel = "Toggle $label role") { onClick() }
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun PublishStatusLine(publishState: space.bitos.app.data.publish.PublishUiState) {
    val text = when {
        publishState.result == null && publishState.inFlightId != null -> "Publishing…"
        publishState.result == space.bitos.app.data.publish.PublishResult.PUBLISHED -> "Published ✓"
        publishState.result == space.bitos.app.data.publish.PublishResult.REJECTED ->
            "Rejected: ${publishState.receipts.firstOrNull { it.accepted == false }?.message ?: "relay declined"}"
        publishState.result == space.bitos.app.data.publish.PublishResult.TIMEOUT -> "No relay receipt before timeout."
        publishState.result == space.bitos.app.data.publish.PublishResult.SIGNING_REFUSED -> "No account key available."
        publishState.result == space.bitos.app.data.publish.PublishResult.INVALID -> "Relay list invalid — nothing sent."
        else -> null
    } ?: return
    Text(
        text,
        fontSize = 12.sp,
        color = if (publishState.result == space.bitos.app.data.publish.PublishResult.PUBLISHED) BitOSColors.success else BitOSColors.textSecondary,
    )
}

// ── Help (legacy SupportSettings parity: FAQ + contribute + donate) ────

private val helpFaq: List<Pair<String, String>> =
    space.bitos.core.settings.AppFacts.FAQ.map { it.question to it.answer }

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun HelpDetail(profileLookup: space.bitos.app.data.feed.ProfileLookupStore) {
    var expanded by remember { mutableStateOf<String?>(null) }
    var showDonate by remember { mutableStateOf(false) }

    // Store builds hide the developer donation flow: external payment calls
    // to action conflict with Play/App Store billing policies.
    if (!space.bitos.app.BuildConfig.STORE_BUILD) {
        DetailCard("Support the project") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    space.bitos.core.settings.AppFacts.CONTRIBUTE_NOTE,
                    fontSize = 13.sp, color = BitOSColors.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showDonate = true }) {
                    Icon(
                        AppIcons.Zap,
                        contentDescription = null,
                        tint = BitOSColors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Donate sats", color = BitOSColors.primary, fontWeight = FontWeight.W600)
                }
            }
        }
        Footnote("Donations go straight to the project's Lightning address — no custodian.")
    }


    DetailCard("FAQ") {
        for ((question, answer) in helpFaq) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = if (expanded == question) null else question }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(question, fontSize = 15.sp, fontWeight = FontWeight.W500, color = BitOSColors.textPrimary, modifier = Modifier.weight(1f))
                    Text(
                        if (expanded == question) "−" else "+",
                        fontSize = 16.sp, fontWeight = FontWeight.W700, color = BitOSColors.textTertiary,
                    )
                }
                if (expanded == question) {
                    Spacer(Modifier.height(6.dp))
                    Text(answer, fontSize = 13.sp, color = BitOSColors.textSecondary)
                }
            }
        }
    }

    // ── Contributors (legacy ContributorsWidget parity) ────────────────
    val contributorPubkeys = remember {
        space.bitos.core.settings.AppFacts.CONTRIBUTOR_NPUBS.mapNotNull { NostrKeyCodec.parseNpub(it) }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { profileLookup.lookup(contributorPubkeys) }
    val contributorProfiles by profileLookup.profiles.collectAsStateWithLifecycle()
    DetailCard("Contributors") {
        if (contributorPubkeys.isEmpty()) {
            Text("—", fontSize = 13.sp, color = BitOSColors.textSecondary, modifier = Modifier.padding(12.dp))
        } else {
            for ((npub, hex) in space.bitos.core.settings.AppFacts.CONTRIBUTOR_NPUBS.zip(contributorPubkeys)) {
                val profile = contributorProfiles[hex]
                val name = profile?.bestDisplayName?.takeIf { it.isNotBlank() }
                    ?: (npub.take(14) + "…" + npub.takeLast(10))
                val clipboard = LocalClipboardManager.current
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PubkeyAvatar(pubkey = hex, size = 36)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, fontSize = 14.sp, fontWeight = FontWeight.W600, color = BitOSColors.textPrimary, maxLines = 1)
                        Text("Contributor", fontSize = 11.sp, color = BitOSColors.textTertiary)
                    }
                    TextButton(onClick = { clipboard.setText(AnnotatedString(npub)) }) {
                        Text("Copy npub", fontSize = 12.sp, color = BitOSColors.primary)
                    }
                }
            }
        }
    }

    DetailCard("Links") {
        LinkRow("Nostr Improvement Possibilities", space.bitos.core.settings.AppFacts.LINK_NIPS)
        LinkRow("What is Nostr?", space.bitos.core.settings.AppFacts.LINK_NOSTR)
        if (space.bitos.core.settings.AppFacts.LINK_SOURCE.isNotEmpty()) {
            LinkRow("Source code", space.bitos.core.settings.AppFacts.LINK_SOURCE)
        }
    }

    if (showDonate && !space.bitos.app.BuildConfig.STORE_BUILD) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showDonate = false }) {
            space.bitos.app.ui.components.SupportDonateSheet(
                supportNpub = space.bitos.core.settings.AppFacts.SUPPORT_NPUB,
                tiers = space.bitos.core.settings.AppFacts.SUPPORT_TIERS.map { it.sats to it.recommended },
                profileLookup = profileLookup,
                onDismiss = { showDonate = false },
            )
        }
    }
}

@Composable
private fun LinkRow(label: String, url: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)),
                    )
                }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            AppIcons.AppsGrid,
            contentDescription = null,
            tint = BitOSColors.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 15.sp, color = BitOSColors.textPrimary, modifier = Modifier.weight(1f))
        Text(
            url.removePrefix("https://").removePrefix("www."),
            fontSize = 11.sp, color = BitOSColors.textTertiary,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

// ── Controls ───────────────────────────────────────────────────────────

@Composable
private fun DetailCard(title: String, content: @Composable () -> Unit) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.W700,
        letterSpacing = 0.6.sp,
        color = BitOSColors.textTertiary,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp),
    )
    SectionCard { content() }
}

@Composable
private fun PrefRow(label: String, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.clickable { onChange(!value) } else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.W500,
            color = if (enabled) BitOSColors.textPrimary else BitOSColors.textTertiary,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        space.bitos.app.ui.designsystem.AppSwitch(
            checked = value,
            onCheckedChange = onChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun OptionRow(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onPick: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (title.isNotBlank()) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = BitOSColors.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((wire, label) in options) {
                space.bitos.app.ui.designsystem.AppChip(
                    text = label,
                    active = wire == selected,
                    onClick = { onPick(wire) },
                )
            }
        }
    }
}

@Composable
private fun ZapAmountRow(amount: Int, onChange: (Int) -> Unit) {
    val presets = listOf(1, 5, 21, 100, 500, 1000)
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Default zap",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W500,
                color = BitOSColors.textPrimary,
            )
            Text(
                "$amount sats",
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.W700,
                color = BitOSColors.primary,
            )
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (preset in presets) {
                val isSelected = preset == amount
                space.bitos.app.ui.designsystem.AppChip(
                    text = "$preset ⚡",
                    active = isSelected,
                    brand = !isSelected,
                    onClick = { onChange(preset) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        // Fine stepper (shared rules hard-validate 1..100_000).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val canDec = amount > space.bitos.core.settings.SettingsContract.ZAP_AMOUNT_MIN
            val canInc = amount < space.bitos.core.settings.SettingsContract.ZAP_AMOUNT_MAX
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(BitOSColors.surfaceElevated)
                    .border(1.dp, BitOSColors.border, CircleShape)
                    .clickable(enabled = canDec) {
                        onChange((amount - 1).coerceAtLeast(space.bitos.core.settings.SettingsContract.ZAP_AMOUNT_MIN))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "−",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.W700,
                    color = if (canDec) BitOSColors.textPrimary else BitOSColors.textTertiary,
                )
            }
            Text(
                "$amount sats",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = BitOSColors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(BitOSColors.surfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(BitOSColors.surfaceElevated)
                    .border(1.dp, BitOSColors.border, CircleShape)
                    .clickable(enabled = canInc) {
                        onChange((amount + 1).coerceAtMost(space.bitos.core.settings.SettingsContract.ZAP_AMOUNT_MAX))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "+",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.W700,
                    color = if (canInc) BitOSColors.textPrimary else BitOSColors.textTertiary,
                )
            }
        }
    }
}

/** Legacy `accentColorOptions` palette (web/Flutter parity — same 15 colors as iOS). */
@Composable
private fun AccentPaletteRow(selectedHex: String, onPick: (String) -> Unit) {
    val palette = listOf(
        "#F7931A", "#8B5CF6", "#7C3AED", "#6366F1", "#3B82F6",
        "#0EA5E9", "#06B6D4", "#14B8A6", "#10B981", "#84CC16",
        "#F59E0B", "#EF4444", "#E11D48", "#EC4899", "#D946EF",
    )
    val rows = palette.chunked(5)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for (row in rows) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (hex in row) {
                    val color = Color(hex.removePrefix("#").toLong(16).toInt() or 0xFF000000.toInt())
                    val isSelected = hex == selectedHex
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) BitOSColors.textPrimary else Color.Black.copy(alpha = 0.15f),
                                shape = CircleShape,
                            )
                            .clickable { onPick(hex) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                AppIcons.Check,
                                contentDescription = "Selected accent",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.W500, color = BitOSColors.textPrimary)
        Text(value, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = BitOSColors.textSecondary)
    }
}

@Composable
private fun Footnote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = BitOSColors.textTertiary,
        modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 4.dp),
    )
}
