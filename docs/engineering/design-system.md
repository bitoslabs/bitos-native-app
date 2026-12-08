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
