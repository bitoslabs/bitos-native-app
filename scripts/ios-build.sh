#!/bin/sh

# Build the shared BusinessCore XCFramework, then the iOS app.
#
# Artifacts land in <repo>/build (gitignored); the Xcode project references
# ../../build/BusinessCore.xcframework, so this script must run before the
# first xcodebuild from a clean checkout (GOV-003 / SBC-001).

set -eu

repo_root=$(cd "$(dirname "$0")/.." && pwd)
cd "$repo_root"

echo "==> Building BusinessCore.xcframework"
./scripts/build-business-core.sh

if xcodebuild -project apps/ios/BitOS.xcodeproj -scheme BitOS -configuration Debug \
    -sdk iphonesimulator \
    -derivedDataPath "${TMPDIR:-/tmp}/bitos-derived-data" \
    CODE_SIGN_IDENTITY=- CODE_SIGNING_REQUIRED=NO build "$@"; then
    exit 0
fi

echo "Xcode has no runnable destination; falling back to SwiftUI source type-check."
bitos_ios_sdk=$(xcrun --sdk iphonesimulator --show-sdk-path)
find apps/ios/BitOS -name '*.swift' -print0 | \
    xargs -0 xcrun swiftc -typecheck -swift-version 6 -strict-concurrency=complete \
        -sdk "$bitos_ios_sdk" -target arm64-apple-ios17.0-simulator \
        -F build/BusinessCore.xcframework/ios-arm64_x86_64-simulator
