#!/usr/bin/env node
/**
 * Store submission preflight for the BitOS native apps.
 *
 * Usage: node scripts/release/store-preflight.mjs
 * Exit code 1 when a required check fails.
 */

import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

const root = process.cwd();
let failures = 0;
let warnings = 0;

const pass = (msg) => console.log(`\x1b[32m✓\x1b[0m ${msg}`);
const warn = (msg) => {
  warnings++;
  console.log(`\x1b[33m!\x1b[0m ${msg}`);
};
const fail = (msg) => {
  failures++;
  console.log(`\x1b[31m✗\x1b[0m ${msg}`);
};
const read = (path) => readFileSync(join(root, path), 'utf8');
const has = (path) => existsSync(join(root, path));

console.log('BitOS store preflight\n');

// ---- version ---------------------------------------------------------------
const version = read('VERSION').trim();
if (/^\d+\.\d+\.\d+$/.test(version)) {
  pass(`VERSION is ${version}`);
} else {
  fail(`VERSION must be MAJOR.MINOR.PATCH (got "${version}")`);
}

try {
  execFileSync('node', ['scripts/sync-version.mjs', '--check'], { stdio: 'pipe' });
  pass('Gradle, Xcode, and npm versions match VERSION');
} catch {
  fail('Version drift. Run: node scripts/sync-version.mjs');
}

const gradle = read('apps/android/build.gradle.kts');
if (/targetSdk\s*=\s*36/.test(gradle)) {
  pass('Android targetSdk is 36 (current Play requirement)');
} else {
  fail('Android targetSdk must be 36 for Play submission');
}
if (/BITOS_REQUIRE_SIGNING/.test(gradle) && /STORE_BUILD/.test(gradle)) {
  pass('Android store signing and store-build flags are wired');
} else {
  fail('Android store-build/signing guards are missing');
}

// ---- Android manifest ------------------------------------------------------
const manifest = read('apps/android/src/main/AndroidManifest.xml');
if (manifest.includes('android:networkSecurityConfig="@xml/network_security_config"')) {
  pass('Android network security config is declared');
} else {
  fail('Android manifest is missing networkSecurityConfig');
}
const network = read('apps/android/src/main/res/xml/network_security_config.xml');
if (network.includes('cleartextTrafficPermitted="false"')) {
  pass('Android release traffic is HTTPS/WSS only');
} else {
  fail('Android release network config allows cleartext traffic');
}
if (manifest.includes('android:allowBackup="false"')) {
  pass('Android backup is disabled');
} else {
  warn('Android allowBackup is not false');
}

// ---- iOS declarations ------------------------------------------------------
const info = read('apps/ios/BitOS/Resources/Info.plist');
for (const [key, label] of [
  ['NSCameraUsageDescription', 'camera'],
  ['NSMicrophoneUsageDescription', 'microphone'],
  ['NSPhotoLibraryUsageDescription', 'photo library'],
  ['NSPhotoLibraryAddUsageDescription', 'photo library add'],
  ['ITSAppUsesNonExemptEncryption', 'export compliance'],
  ['BitOSStoreBuild', 'store-build flag'],
]) {
  if (info.includes(key)) pass(`Info.plist declares ${label} (${key})`);
  else fail(`Info.plist is missing ${label} (${key})`);
}

const privacyPath = 'apps/ios/BitOS/Resources/PrivacyInfo.xcprivacy';
if (has(privacyPath)) {
  const privacy = read(privacyPath);
  if (privacy.includes('NSPrivacyAccessedAPICategoryUserDefaults') && privacy.includes('CA92.1')) {
    pass('Privacy manifest declares the UserDefaults required-reason API');
  } else {
    fail('Privacy manifest is missing the UserDefaults/CA92.1 declaration');
  }
  if (privacy.includes('<key>NSPrivacyTracking</key>')) {
    pass('Privacy manifest declares tracking status');
  } else {
    fail('Privacy manifest is missing NSPrivacyTracking');
  }
  const collectedTypes = [
    'NSPrivacyCollectedDataTypeUserID',
    'NSPrivacyCollectedDataTypeOtherUserContent',
    'NSPrivacyCollectedDataTypeEmailsOrTextMessages',
    'NSPrivacyCollectedDataTypeSearchHistory',
    'NSPrivacyCollectedDataTypePhotosorVideos',
  ];
  const missingTypes = collectedTypes.filter((type) => !privacy.includes(type));
  if (missingTypes.length === 0) {
    pass('Privacy manifest declares user ID, notes, DMs, and media');
  } else {
    fail(`Privacy manifest is missing collected types: ${missingTypes.join(', ')}`);
  }
  if (privacy.includes('NSPrivacyCollectedDataTypeUserContent<')) {
    fail('Privacy manifest uses the invalid NSPrivacyCollectedDataTypeUserContent value');
  }
} else {
  fail(`Missing ${privacyPath}`);
}

const pbxproj = read('apps/ios/BitOS.xcodeproj/project.pbxproj');
if (pbxproj.includes('PrivacyInfo.xcprivacy in Resources')) {
  pass('Privacy manifest is in the app Resources build phase');
} else {
  fail('PrivacyInfo.xcprivacy is not in the Xcode app target');
}
if (pbxproj.includes('BITOS_STORE_BUILD = NO;')) {
  pass('Xcode app configurations define BITOS_STORE_BUILD');
} else {
  fail('Xcode app configurations are missing BITOS_STORE_BUILD');
}

// ---- UGC safety (App Store 1.2) --------------------------------------------
const iosSafety =
  read('apps/ios/BitOS/Features/Settings/SettingsView.swift').includes('Blocked users') &&
  (read('apps/ios/BitOS/Features/Profile/AuthorProfilePage.swift').includes('Report user') ||
    read('apps/ios/BitOS/Features/Home/HomeView.swift').includes('Report as spam'));
const androidSafety =
  read('apps/android/src/main/kotlin/space/bitos/app/ui/settings/SettingsScreen.kt').includes('Blocked users');
if (iosSafety && androidSafety) {
  pass('UGC report/block/mute surfaces are present on both platforms');
} else {
  fail('UGC report/block/mute surfaces are missing (App Store Guideline 1.2)');
}

// ---- developer donation gating --------------------------------------------
if (read('apps/ios/BitOS/Features/Settings/SettingsView.swift').includes('StoreBuild.isStoreBuild')) {
  pass('iOS hides the developer donation entry in store builds');
} else {
  fail('iOS donation entry is not gated by StoreBuild');
}
if (
  read('apps/android/src/main/kotlin/space/bitos/app/ui/settings/SettingsScreen.kt').includes(
    'BuildConfig.STORE_BUILD',
  )
) {
  pass('Android hides the developer donation entry in store builds');
} else {
  fail('Android donation entry is not gated by BuildConfig.STORE_BUILD');
}

// ---- icons -----------------------------------------------------------------
function pngInfo(path) {
  if (!has(path)) return null;
  const buffer = readFileSync(join(root, path));
  if (buffer.subarray(1, 4).toString() !== 'PNG') return null;
  const width = buffer.readUInt32BE(16);
  const height = buffer.readUInt32BE(20);
  const colorType = buffer[25];
  const hasAlpha = colorType === 4 || colorType === 6 || buffer.includes(Buffer.from('tRNS'));
  return { width, height, hasAlpha };
}

const playIcon = pngInfo('store/play/graphics/icon-512.png');
if (playIcon?.width === 512 && playIcon?.height === 512) {
  pass('Play store icon is 512×512');
} else {
  fail('store/play/graphics/icon-512.png must be a 512×512 PNG');
}
if (playIcon && !playIcon.hasAlpha) {
  pass('Play store icon has no alpha channel');
} else {
  warn('Play store icon may contain alpha (Play prefers an opaque 512×512 PNG)');
}

const iosIcon = pngInfo('apps/ios/BitOS/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon.png');
if (iosIcon?.width === 1024 && iosIcon?.height === 1024) {
  pass('iOS AppIcon is 1024×1024');
} else {
  fail('iOS AppIcon.png must be a 1024×1024 PNG');
}
if (iosIcon && !iosIcon.hasAlpha) {
  pass('iOS AppIcon has no alpha channel');
} else {
  fail('iOS AppIcon must not contain an alpha channel');
}

// ---- store metadata --------------------------------------------------------
for (const path of [
  'store/README.md',
  'store/play/listing/en-US.md',
  'store/play/data-safety.md',
  'store/play/graphics/README.md',
  'store/appstore/listing/en-US.md',
  'store/appstore/app-privacy.md',
  'store/appstore/review-notes.md',
  'docs/store-release.md',
]) {
  if (has(path)) pass(`Found ${path}`);
  else fail(`Missing ${path}`);
}

// ---- secrets hygiene -------------------------------------------------------
let tracked = '';
try {
  tracked = execFileSync('git', ['ls-files'], { encoding: 'utf8' });
} catch {
  warn('Not a git checkout; skipped tracked-secret scan');
}
if (tracked) {
  const leaked = tracked
    .split('\n')
    .filter((path) => /(^|\/)(keystore\.properties|[^/]+\.(jks|keystore|p12|p8))$/.test(path));
  if (leaked.length) {
    fail(`Signing material is tracked in git: ${leaked.join(', ')}`);
  } else {
    pass('No keystore, .p12, or .p8 signing material is tracked');
  }
}

console.log('');
if (failures) {
  console.log(`\x1b[31m${failures} check(s) failed\x1b[0m, ${warnings} warning(s).`);
  process.exit(1);
}
console.log(`\x1b[32mStore preflight passed\x1b[0m (${warnings} warning(s)).`);
