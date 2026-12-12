# BitOS Native Design System (Android Compose & iOS SwiftUI)

This document defines the UI/UX component and layout standards for BitOS native apps. All colors, spacing, and typography derive from the shared token contract in `shared/business-core` (`DesignTokens`).

---

## 1. Core Principles

- **Platform-native, visually unified:** Keep Compose and SwiftUI idiomatic while sharing one visual language: OLED dark default, high-contrast AA light mode, Bitcoin-orange primary accent (`#F7931A`), and the flat-top hexagon identity motif (`HexShape`).
- **Use Design System primitives — never raw Material 3 defaults for brand controls:**
  - **Sliders:** Always use `BitosSlider` / `BitosAdjustmentSlider` ([BitosSlider.kt](../../apps/android/src/main/kotlin/space/bitos/app/ui/components/BitosSlider.kt)) instead of raw `androidx.compose.material3.Slider` (which renders M3 Expressive dotted tracks and vertical bar thumbs that clash with BitOS).
  - **Switches / Toggles:** Always use `AppSwitch` ([AppSwitch.kt](../../apps/android/src/main/kotlin/space/bitos/app/ui/designsystem/AppSwitch.kt)) with a crisp white checked thumb on `BitOSColors.primary` track and bordered `surfaceElevated` unchecked track.
  - **Selection Chips / Presets:** Always use `AppChip` ([AppChip.kt](../../apps/android/src/main/kotlin/space/bitos/app/ui/designsystem/AppChip.kt)) (`32 dp` height, pill shape, crisp border, active inversion / brand tint) instead of hand-rolled `Text(...).clip(...).background(...)` pills.
  - **Buttons & Cards:** Prefer `AppButton`, `AppCard`, `SectionCard` / `HubCard` with `16 dp` radius, `BitOSColors.surface.copy(alpha = 0.6f)` fill, and `1 dp` `BitOSColors.border.copy(alpha = 0.4f)` hairline border.
  - **Hex Identity:** Always use the `HexShape()` singleton and `HexIconTile` / `PubkeyAvatar` (`HexAvatar` / `RingHexAvatar`).

---

## 2. Layout & Navigation Chrome

- **Sticky Subpage Headers:** Every pushed detail/settings screen (`SettingsDetail`, `MoreScreen`, `ZapsScreen`, `BookmarksScreen`, `AuthorProfileScreen`) must render a sticky top bar (explicit Back arrow or Done action, title, optional `HexIconTile`, and a `0.5 dp` `BitOSColors.divider`) *above* its scrollable content.
- **Full-Screen Overlays Hide the Bottom Tab Bar:** Top-level destinations (`Home`, `Bitz`, `Activity`, `You`) host the 5-slot tab dock. Full-screen overlays (`More`, `Settings`, `CreateNote`, `CreateHub`, `MemeRemix`, `MemeSound`, `StaticPage`, `Zaps`, `Bookmarks`, `TrendingSounds`, `AuthorBitz`) hide the bottom bar via `ShellOverlay.hidesBottomBar = true` so nested subpages stay uncluttered.
- **Single-Source-of-Truth Settings Routing:** Both **Home → More → Settings** and **You → Settings** route to the same shell-level Settings surface (`ShellOverlay.Settings(null)` on Android with `AnimatedContent` slide/fade transitions; `NavigationStack { SettingsView(showDoneButton: true) }` modal sheet or pushed `SettingsView()` on iOS) — never a duplicate tab-local Settings host.
- **Grouped Settings & Hub Cards:**
  - Section headers: uppercase `labelSmall`, `W700`, `0.6 sp` letter spacing, `BitOSColors.textTertiary`, `start = 4.dp, top = 12.dp, bottom = 4.dp`.
  - Rows inside a card: `14 dp` horizontal padding, `10–12 dp` vertical padding, full-row clickable hit target (`>= 48 dp`), separated by inset `0.5 dp` `BitOSColors.divider` hairlines.
  - Footnotes: `bodySmall`, `BitOSColors.textTertiary`, `start = 6.dp, end = 6.dp, top = 2.dp, bottom = 4.dp`.
  - Never duplicate a card's header title inside its first child control (e.g., omit inner `OptionRow` titles when `DetailCard` already states the title).
- **Copy & Action Feedback:** Every copy-to-clipboard action (`npub`, profile link, lightning address) must show immediate inline feedback (`Copy → Check` / `"Copied"` for ~1.8 s, cancelled cleanly on dispose).
- **Clean User-Facing Copy:** Never expose internal architecture terms (e.g., `shared-contract parity`, `settings v1`) in user-facing footers or labels.

---

## 3. Performance & Smooth-Scroll UI Rules

- **Android Compose:**
  - Keep all `:shared:business-core` immutable models whitelisted in `apps/android/compose_stability.conf`.
  - Collect only narrow `StateFlow` slices at screen roots (`feedHeaderState`, `feedContentState`, `feedProfiles`); scope modal/sheet state (`authorRepository.state`, `zapState`, `notePublisher.state`) inside the active modal branch.
  - Provide stable `key` and `contentType` for every `LazyColumn` / `LazyRow` / `LazyVerticalGrid` item.
  - Use `createTexturePlayerView` (`TextureView`) + `onRelease { it.player = null }` for Compose video surfaces, and pause `VideoPlayerPool` on `ON_STOP`.
  - Avoid `Modifier.blur(...)` on scrolling list/grid items.
- **iOS SwiftUI:**
  - Use `RemoteImageView` (`RemoteImageCache` + single-pass ImageIO thumbnailing) and `HexAvatarView` (`AvatarImageLoader`) instead of raw uncached `AsyncImage` in scrolling feeds, grids, and banners.
  - Cache decoded rich-text tokens (`RichTextDecoder`) and image aspect ratios (`RemoteImageCache`).
  - Pause `PlayerPool` on `scenePhase != .active`.


---

## 4. Responsive & Adaptive Layout (Phones, Foldables, Flip, iPhone Duo & Tablets)

One width-based classifier drives layout on both platforms. It is pure and deterministic, and unit-tested on each side (`AdaptiveLayout.kt` / `AdaptiveLayoutTest.kt`, `AdaptiveLayout.swift` / `AdaptiveLayoutTests.swift`). Never branch on device model — use the container width (dp / pt), not the screen or device width, so split-screen, Slide Over and fold postures work.

| Class | Width (dp/pt) | Typical devices | Navigation | Grid cols | Settings |
|---|---|---|---|---|---|
| `COMPACT` | `< 600` | Phone portrait, Flip outer/cover, iPad Slide Over | Bottom dock (`Home · Bitz · ＋ · Activity · You`) | 3 | Single pane (Hub → pushed subpage) |
| `MEDIUM` | `600 … 839` | Phone landscape, Z Fold inner (small), iPhone Duo-style, 50% Split View, small tablets | Left **Navigation Rail** (76 dp/pt) | 4 | Single pane |
| `EXPANDED` | `>= 840` | Tablets, S-Note, unfolded large foldables, iPad / iPad Pro 13" | Left **Sidebar** | 5 | **Two-pane** |

Boundaries are exact: 599 → `COMPACT`, 600 → `MEDIUM`, 839 → `MEDIUM`, 840 → `EXPANDED`. Android and iOS must keep identical thresholds.

### Navigation shell transitions (Bottom Dock → Nav Rail → Sidebar)

- `COMPACT`: bottom tab dock only.
- `MEDIUM`: the bottom dock is hidden. The rail shows the BitOS hex mark, `Home`, `Bitz`, `Activity` (with unread badge), `You`, the hex `＋` Create CTA, and `More` / `Settings` shortcuts.
- `EXPANDED`: the bottom dock is hidden. The sidebar (`220 dp/pt` wide on both Android and iOS) shows icons and labels, a prominent hex `Create` CTA, `Home`, `Bitz`, `Activity` (badge), `You`, a hairline divider, then `Discover`, `Saved`, `Zaps`, `More`, `Settings`.
- There is one navigation state. Rotating, folding or resizing only swaps the chrome — it never resets the selected tab, the overlay stack or scroll position. Android handles this via `configChanges`/`rememberSaveable`; iOS via a single selection binding shared by `TabView`, rail and sidebar.
- Full-screen overlays (`ShellOverlay.hidesBottomBar`) must still hide the dock on `COMPACT`. Back/Done and the sticky top bar behave the same at every size, and `BackHandler` still pops the overlay stack.
- Chrome must respect safe-area, display-cutout and hinge insets (`WindowInsets.safeDrawing` on Android, safe area on iOS). Never place interactive content under a fold or hinge.
- No portrait lock: Android `MainActivity` is `resizeableActivity="true"`. iOS sets `UIRequiresFullScreen = false` and all four orientations on iPad (`UISupportedInterfaceOrientations~ipad`).

### Readable content width

- Text-first screens (`Home` feed, `Profile`, `More`, `Discover`, settings detail) use `AdaptiveContentFrame` (Android) / `AdaptiveReadableContainer` (iOS). On `MEDIUM`/`EXPANDED` it centers content at a **max width of 680 dp/pt**. On `COMPACT` it stays full-width, edge to edge.
- Backgrounds, dividers and sticky bars may span the full pane. Only the reading column is capped.
- Grids use the class column count above (`gridColumns`) rather than a fixed count. Keep stable `key` + `contentType` on items, and add no per-item `blur`.

### Two-pane Settings (`EXPANDED` only)

- Master–detail: Settings Hub in a fixed **320 dp/pt** left pane with a highlighted active row. The selected section renders in the right pane, defaulting to `algorithm`.
- Settings stays a single shell-level surface (see §2). Do not create a second Settings host for the two-pane layout.
- On `COMPACT`/`MEDIUM`, keep the existing Hub → pushed subpage flow with a sticky Back/Done bar.

### Bitz 9:16 theater framing

- On `COMPACT` portrait, Bitz video fills the screen.
- On `MEDIUM`/`EXPANDED` or in landscape (`AdaptiveVideoTheaterFrame` / `AdaptiveVideoTheaterContainer`), video is letterboxed to a centered **9:16** viewport on a dark theater backdrop. It is never stretched or awkwardly cropped.
- Keep a single player surface (`TextureView` on Android) and pause rules unchanged. Action rails and captions are laid out relative to the framed video, not the full pane.

### Checklist for new screens

1. Read layout metrics from `LocalBitOSLayoutMetrics` (Android) or `\.bitosLayoutMetrics` (iOS); never hardcode a device width.
2. Cap text columns at 680 dp/pt via the frame helper.
3. Test at 599 / 600 / 839 / 840 and in a landscape + split-screen case.

---

## 5. Meme Studio UX-UI Architecture

Meme Studio uses one shared visual and interaction model across Android (`apps/android/.../ui/create/meme/MemeStudio*.kt`) and iOS (`apps/ios/BitOS/Features/Create/MemeStudio*.swift`).

- **Single 48 dp/pt Studio Top Bar (`MemeStudioChrome`):**
  - Left: `✕` Close (auto-saves draft silently) + subtle `Saved ✓` / saving status badge.
  - Center: Compact `[Video · GIF · Image]` segmented pill + compact `↩ Undo / ↪ Redo` buttons (shown whenever history exists).
  - Right: One primary BitOS accent pill (`Next` / `Export`) opening the export/publish flow.
- **Dark Neutral Studio Canvas (`#0B0B0F`):**
  - The stage canvas always renders on `Color(0xFF0B0B0F)` (`StudioCanvasBackdrop` / `MemeStudioSurface.canvasBackdrop`) regardless of Light/Dark app theme so outlines, colors, and grades read accurately.
  - Maximize canvas height on compact phones (~65–72%).
- **Floating Selection Context Bar & Center-Snap Guides (`MemeStudioContextBar`):**
  - When an overlay is selected (and not inline text-editing), show a compact floating pill above the dock with `>= 40 dp/pt` hit targets: `Edit` (text), `Duplicate`, `Layer ↑/↓`, `Timing` (Android video mode), and `Delete`. The bar recedes during active drag gestures.
  - Dragging an overlay within `±0.025` normalized stage units of 50% X or 50% Y snaps to center and renders crisp `1 dp/pt` BitOS accent (`#F7931A`) alignment hairlines.
- **Unified 6-Category Tool Dock (`MemeStudioDock`):**
  - Consolidates all tools into 6 scannable categories: `Media`, `Text`, `Stickers`, `Audio`, `Style`, and `Timeline` (in Video/GIF modes), plus a `More` overflow for secondary actions (Batch, Shortcuts, Save copy).
- **1-Tap Meme Starter Templates (`MemeStudioTemplates`):**
  - Empty stage renders a 2×2 dark-framed starter grid: `Classic Meme` (top + bottom bold outlined Impact text), `Caption Bar` (top banner caption layout), `Short Video / Bitz` (switches to 9:16 video), and `Resume Draft` (when a saved draft exists) or `Pick Media`.
- **Adaptive Workspace Layout (`LocalBitOSLayoutMetrics` / `\.bitosLayoutMetrics`):**
  - `COMPACT` (`< 600`): Vertical stack (48 dp/pt Top Bar → Dark Stage Canvas → Floating Context Bar → Unified Dock).
  - `MEDIUM` (`600–839`, Foldables / Flip / iPhone Duo / Split View): Side-by-side 58% Dark Stage Canvas (left) + 42% Live Inspector / Tool Panel (right).
  - `EXPANDED` (`>= 840`, Tablets / S-Note / iPad Pro): 68 dp/pt Left Tool Rail + Live Center Dark Stage Canvas + 320 dp/pt Right Live Inspector + full-width bottom Timeline (in Video/GIF modes).
- **Review, Export & Preflight Flow (`MemeStudioReviewComponents`):**
  - Sticky `Review & Post` top bar with explicit `Back` affordance (preserves draft caption/tags/options) and `0.5 dp/pt` hairline divider; `680 dp/pt` readable width on `COMPACT`/`MEDIUM` and a 2-column layout (preview + preflight on left, cards on right) on `EXPANDED`.
  - Grouped `16 dp/pt` bordered cards: Hero Preview + Caption (dark `#0B0B0F` thumbnail with `Edit cover` badge + meta pill), Actionable Preflight Readiness Banner (green `Ready to publish` or plain-language blockers with 1-tap `Switch to 720p` / `Auto` fix chips — never raw internal codes), Export & Quality (`AppChip` presets + live MB + `Fits` badge), Tags & Discovery (removable `AppChip` pills + `#meme` / `#bitz` / `#nostr` quick-add), and Publishing Options (`AppSwitch` / BitOS accent toggles, License, PoW, attribution chip).
  - Sticky bottom action bar (`0.5 dp/pt` top divider, IME/safe-area aware) with primary `Post to BitOS` (live `Exporting → Uploading → Verifying → Publishing` progress; never signs before upload + hash verification) and secondary `Save to device` (works even when signed out).
