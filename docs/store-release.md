# Store release runbook

End-to-end steps for shipping the BitOS native apps to Google Play and the Apple
App Store. This repo is the iOS/Android native platform; the web client lives in
`../bitos-nostr-web`.

## Quick commands

| Command | Result |
| :--- | :--- |
| `make store-check` | Validates versions, targetSdk, permissions, privacy manifest, icons, UGC safety, metadata |
| `make package-android` | Signed Play AAB + APK in `dist/android/` (requires a release keystore) |
| `make package-android-direct` | Direct/GitHub build (keeps the donation entry, debug signing allowed) |
| `make package-ios` | `.xcarchive` + IPA in `dist/ios/` (`BITOS_IOS_TEAM_ID` required for a signed IPA) |
| `BITOS_IOS_TEAM_ID=… make package-ios-upload` | Archive, export, validate, upload |
| `make sync-version` | Write `VERSION` into Gradle, Xcode, and npm metadata |
| `make check-version` | Verify no version drift |

## 1. One-time setup

### Google Play

1. Create the app with package name **`space.bitos.app`**.
2. Enable **Play App Signing** and create an upload keystore:

   ```sh
   keytool -genkeypair -v -keystore ~/keys/bitos-upload.jks \
     -alias bitos -keyalg RSA -keysize 4096 -validity 10000
   ```

3. Create `apps/android/keystore.properties` (gitignored):

   ```properties
   BITOS_RELEASE_STORE_FILE=/Users/you/keys/bitos-upload.jks
   BITOS_RELEASE_STORE_PASSWORD=…
   BITOS_RELEASE_KEY_ALIAS=bitos
   BITOS_RELEASE_KEY_PASSWORD=…
   ```

   Or export the same `BITOS_RELEASE_*` variables. CI uses
   `ORG_GRADLE_PROJECT_BITOS_RELEASE_*`.
4. Complete **App content**: privacy policy, Data safety
   (`store/play/data-safety.md`), content rating (UGC), target audience, ads
   declaration, and app access instructions.
5. Add the listing and graphics from `store/play/`.
6. Personal developer accounts created after 13 Nov 2023 must run a closed test
   with at least 12 testers for 14 days before production access.

### Apple App Store

1. Enroll in the Apple Developer Program and note the **Team ID**.
2. Register the bundle ID **`space.bitos.app`** and create the app record.
3. Create an **Apple Distribution** certificate and let automatic signing manage
   the App Store profile. `package-ios.sh` uses `-allowProvisioningUpdates`, so a
   signed-in Xcode account is enough locally.
4. Create an App Store Connect API key for uploads (Users and Access → Keys) and
   store the `.p8` file in `~/.appstoreconnect/private_keys/`.
5. Fill in **App Privacy** (`store/appstore/app-privacy.md`), age rating
   (`17+` recommended), export compliance, review notes
   (`store/appstore/review-notes.md`), and screenshots.
6. Verify https://social.bitos.space/privacy is live and matches the shipped
   data handling. It is the public privacy-policy URL for both stores.

## 2. Every release

1. **Bump the version** in the root `VERSION` (`MAJOR.MINOR.PATCH`), then:

   ```sh
   make sync-version
   ```

   This updates `gradle.properties`, `apps/ios/BitOS.xcodeproj/project.pbxproj`,
   and `package.json`. Commit the result.

2. **Run the gates.**

   ```sh
   make check
   make store-check
   ```

3. **Android.**

   ```sh
   make package-android
   ```

   Upload `dist/android/BitOS-<version>-playstore.aab` to Play Console →
   Internal testing. Verify feed, video, DMs, relays, report/mute/block, and the
   donation entry being absent. Promote to Closed testing → Production.

4. **iOS.**

   ```sh
   BITOS_IOS_TEAM_ID=ABCDE12345 make package-ios
   # validate/upload when ASC credentials are configured:
   BITOS_IOS_TEAM_ID=ABCDE12345 make package-ios-upload
   ```

   The IPA lands in `dist/ios/`. Upload with Transporter or `--upload`, wait for
   processing, test through TestFlight, then submit.

5. **Tag.** Create `v<version>` on the release commit. The Android release
   workflow validates that the tag matches `VERSION`.

## 3. Versioning rules

- `VERSION` is the single source of truth and **must never move backwards**.
- Android `versionCode` and iOS `CFBundleVersion` share
  `100000 + MAJOR*10000 + MINOR*100 + PATCH`
  (e.g. `0.1.3` → `100103`). The base keeps new builds above the legacy
  `v0.1.x` APKs (versionCode 3).
- A rebuild of the same version must still increase the build number. Bump the
  patch digit before uploading again.
- The release workflow rejects a tag that does not match `VERSION` /
  `BITOS_APP_VERSION_NAME`.

## 4. Store builds and payments

BitOS has no in-app purchases. Zaps are peer-to-peer Lightning tips paid in an
external wallet; the app never custodies funds. The **developer donation entry**
(About/Help → Donate sats) is hidden in store builds because external payment
calls to action conflict with App Store Guideline 3.1.1 and Play billing policy:

- Android: `package-android.sh` passes `-PBITOS_STORE_BUILD=true`; the Help
  screen hides the donation card and sheet.
- iOS: `package-ios.sh` passes `BITOS_STORE_BUILD=YES`; `StoreBuild.isStoreBuild`
  hides the Donate button.
- Direct/GitHub builds keep the donation entry (`--direct` or a debug build).

If App Review objects to zaps, the fallback is to hide the zap entry points in
store builds; do not add external-purchase links.

## 5. UGC safety (App Store 1.2 / Play UGC)

The app must keep:

- Report actions on notes and profiles (kind-1984 reports).
- Mute and block lists (NIP-51) that filter feeds and the inbox.
- A published support/contact path (`https://bitos.space` and the in-app Help
  section).
- Review notes explaining that relays are user-chosen and unfiltered.

`make store-check` verifies the report/block surfaces are present.

Known gap before submission: block lists filter feeds and the inbox, but DM
threads are not yet filtered by the block list (the Settings copy says DM gates
arrive with the DM wave). If App Review exercises DMs with a blocked account,
either implement DM filtering or document that blocking hides the author's
profile/notes and report the message. Do not claim DM blocking in the review
notes until it ships.

## 6. Privacy and data safety

- Public policy: https://social.bitos.space/privacy
- Play Data safety: `store/play/data-safety.md`
- App Privacy: `store/appstore/app-privacy.md`
- iOS privacy manifest: `apps/ios/BitOS/Resources/PrivacyInfo.xcprivacy`
- No ads, analytics, or tracking SDKs. MetricKit stays on device.
- DMs are NIP-17/NIP-44 encrypted before relay publication.
- Media uploads use the configured host, including the first-party
  `https://social.bitos.space/api/media/upload` endpoint.
- Release Android builds enforce HTTPS/WSS (`network_security_config.xml`).
  Plain `ws://`/`http://` relays or media hosts only work in debug builds.

## 7. Troubleshooting

| Symptom | Fix |
| :--- | :--- |
| Play: "Version code has already been used" | Bump `VERSION`, run `make sync-version`, rebuild. |
| Play: target API error | `targetSdk` must be 36; update `apps/android/build.gradle.kts`. |
| Play: 16 KB page-size warning | `package-android.sh` checks every `arm64-v8a`/`x86_64` `.so`; update Media3/AndroidX if a library is still 4 KB aligned. |
| Android release unsigned | Configure `apps/android/keystore.properties` or `BITOS_RELEASE_*`; store builds fail without it. |
| iOS archive fails with missing BusinessCore | Run `./scripts/build-business-core.sh` (or omit `--skip-framework`). |
| App Store: missing compliance | Set `ITSAppUsesNonExemptEncryption` or answer the App Store Connect questionnaire. |
| App Store: invalid privacy manifest | Keep `PrivacyInfo.xcprivacy` in the app Resources phase and declare every required-reason API. |
| iOS archive has no signing identity | Set `BITOS_IOS_TEAM_ID` and sign in to Xcode with the team account. |
| IPA export fails | Confirm the bundle ID and App Store profile match `space.bitos.app`. |
| `xcodebuild` warning about orientations | iPad orientations are already complete; iPhone does not require upside-down. |

## 8. Manual submission links

- Play Console: https://play.google.com/console
- App Store Connect: https://appstoreconnect.apple.com
- Transporter: https://apps.apple.com/app/transporter/id1450874784
