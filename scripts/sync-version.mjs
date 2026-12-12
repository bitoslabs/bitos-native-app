#!/usr/bin/env node
/**
 * Propagate the canonical repo VERSION into the native app build metadata.
 *
 * Usage:
 *   node scripts/sync-version.mjs          # write VERSION into Gradle/Xcode/npm
 *   node scripts/sync-version.mjs --check  # exit 1 when anything is out of sync
 *
 * Android versionName / iOS MARKETING_VERSION are the semantic version.
 * Android versionCode / iOS CURRENT_PROJECT_VERSION share one monotonic build
 * number: 100000 + MAJOR*10000 + MINOR*100 + PATCH. The 100000 base keeps new
 * store builds above the legacy v0.1.0/v0.1.3 APKs (versionCode 3).
 *
 * VERSION must never move backwards: Play and App Store Connect reject a build
 * whose build number decreased.
 */

import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const checkOnly = process.argv.includes('--check');
const root = process.cwd();
const version = readFileSync(join(root, 'VERSION'), 'utf8')
  .trim()
  .replace(/^v/i, '');

if (!/^\d+\.\d+\.\d+$/.test(version)) {
  console.error(`[version] VERSION must be MAJOR.MINOR.PATCH (found "${version}")`);
  process.exit(1);
}

const [major, minor, patch] = version.split('.').map(Number);
const buildNumber = 100000 + major * 10000 + minor * 100 + patch;

const targets = [
  {
    file: 'gradle.properties',
    apply: (source) =>
      source
        .replace(/^BITOS_APP_VERSION_NAME=.*$/m, `BITOS_APP_VERSION_NAME=${version}`)
        .replace(/^BITOS_APP_VERSION_CODE=.*$/m, `BITOS_APP_VERSION_CODE=${buildNumber}`),
  },
  {
    file: 'apps/ios/BitOS.xcodeproj/project.pbxproj',
    apply: (source) =>
      source
        .replace(/MARKETING_VERSION = [^;]+;/g, `MARKETING_VERSION = ${version};`)
        .replace(/CURRENT_PROJECT_VERSION = [^;]+;/g, `CURRENT_PROJECT_VERSION = ${buildNumber};`),
  },
  {
    file: 'package.json',
    apply: (source) =>
      source.replace(/("version":\s*")[^"]*(")/, `$1${version}$2`),
  },
];

let failures = 0;
let changed = 0;

for (const target of targets) {
  const path = join(root, target.file);
  const source = readFileSync(path, 'utf8');
  const next = target.apply(source);
  if (next === source) continue;

  changed++;
  if (checkOnly) {
    failures++;
    console.error(`[version] ${target.file}: out of sync with VERSION`);
  } else {
    writeFileSync(path, next);
    console.log(`[version] updated ${target.file}`);
  }
}

if (checkOnly && failures > 0) {
  console.error(`[version] run "node scripts/sync-version.mjs" to update ${changed} file(s)`);
  process.exit(1);
}

console.log(
  checkOnly
    ? `Version OK — ${version} (build ${buildNumber})`
    : `Version ${version} synced (build ${buildNumber})`,
);
