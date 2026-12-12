#!/usr/bin/env bash
# Build a signed Google Play App Bundle (.aab) and a universal test APK.
#
# Store builds hide the developer donation entry (Play/App Store billing policy)
# and require a release keystore. Use --direct for GitHub/direct-distribution
# builds that keep the donation entry and may fall back to debug signing.
#
# Usage:
#   ./scripts/release/package-android.sh [--direct] [--output DIR]
#       [--version X.Y.Z] [--version-code N]
#
# Signing (one of):
#   apps/android/keystore.properties  (local, gitignored)
#   BITOS_RELEASE_STORE_FILE + BITOS_RELEASE_STORE_PASSWORD +
#   BITOS_RELEASE_KEY_ALIAS + BITOS_RELEASE_KEY_PASSWORD
#   ORG_GRADLE_PROJECT_BITOS_RELEASE_* (CI)
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
ANDROID_DIR="$ROOT_DIR/apps/android"
OUT_DIR="$ROOT_DIR/dist/android"
VERSION="$(tr -d '[:space:]' < "$ROOT_DIR/VERSION")"
VERSION_CODE=""
DIRECT_BUILD=0

log() { printf '\033[1;36m==>\033[0m %s\n' "$1"; }
warn() { printf '\033[1;33mwarning:\033[0m %s\n' "$1" >&2; }
die() { printf '\033[1;31merror:\033[0m %s\n' "$1" >&2; exit 1; }

while [[ $# -gt 0 ]]; do
    case "$1" in
        --direct) DIRECT_BUILD=1; shift ;;
        --output) OUT_DIR="$2"; shift 2 ;;
        --version) VERSION="$2"; shift 2 ;;
        --version-code) VERSION_CODE="$2"; shift 2 ;;
        -h|--help) sed -n '2,20p' "$0"; exit 0 ;;
        *) die "Unknown argument: $1" ;;
    esac
done

[[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "VERSION must be MAJOR.MINOR.PATCH (got '$VERSION')"

if [[ -z "$VERSION_CODE" ]]; then
    IFS='.' read -r V_MAJOR V_MINOR V_PATCH <<< "$VERSION"
    VERSION_CODE=$(( 100000 + V_MAJOR * 10000 + V_MINOR * 100 + V_PATCH ))
fi

STORE_BUILD="true"
REQUIRE_SIGNING=1
if [[ "$DIRECT_BUILD" -eq 1 ]]; then
    STORE_BUILD="false"
    REQUIRE_SIGNING=0
fi

# Prefer the JDK used by the Android build docs when JAVA_HOME is unset.
if [[ -z "${JAVA_HOME:-}" ]]; then
    if [[ -d "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ]]; then
        export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
    elif [[ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]]; then
        export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    fi
fi
command -v java >/dev/null 2>&1 || [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]] \
    || die "JDK 17+ is required (set JAVA_HOME)."
command -v node >/dev/null 2>&1 || die "Node.js 24+ is required (see package.json)."

# Local keystore.properties keeps store credentials out of shell history.
# Keys are BITOS_RELEASE_STORE_FILE, BITOS_RELEASE_STORE_PASSWORD,
# BITOS_RELEASE_KEY_ALIAS, BITOS_RELEASE_KEY_PASSWORD.
KEYSTORE_PROPS="$ANDROID_DIR/keystore.properties"
if [[ -f "$KEYSTORE_PROPS" ]]; then
    read_prop() {
        awk -F= -v key="$1" '$1 == key { sub(/^[^=]*=/, ""); print; exit }' "$KEYSTORE_PROPS"
    }
    BITOS_RELEASE_STORE_FILE="${BITOS_RELEASE_STORE_FILE:-$(read_prop BITOS_RELEASE_STORE_FILE)}"
    BITOS_RELEASE_STORE_PASSWORD="${BITOS_RELEASE_STORE_PASSWORD:-$(read_prop BITOS_RELEASE_STORE_PASSWORD)}"
    BITOS_RELEASE_KEY_ALIAS="${BITOS_RELEASE_KEY_ALIAS:-$(read_prop BITOS_RELEASE_KEY_ALIAS)}"
    BITOS_RELEASE_KEY_PASSWORD="${BITOS_RELEASE_KEY_PASSWORD:-$(read_prop BITOS_RELEASE_KEY_PASSWORD)}"
    export BITOS_RELEASE_STORE_FILE BITOS_RELEASE_STORE_PASSWORD BITOS_RELEASE_KEY_ALIAS BITOS_RELEASE_KEY_PASSWORD
fi

GRADLE_USER_PROPS="${GRADLE_USER_HOME:-$HOME/.gradle}/gradle.properties"
has_signing() {
    [[ -n "${ORG_GRADLE_PROJECT_BITOS_RELEASE_STORE_FILE:-}" ]] \
        || [[ -n "${BITOS_RELEASE_STORE_FILE:-}" ]] \
        || { [[ -f "$GRADLE_USER_PROPS" ]] && grep -q '^BITOS_RELEASE_STORE_FILE=' "$GRADLE_USER_PROPS"; }
}

if [[ "$REQUIRE_SIGNING" -eq 1 ]] && ! has_signing; then
    die "No release keystore. Create apps/android/keystore.properties or set BITOS_RELEASE_STORE_FILE (see docs/store-release.md), or pass --direct."
fi

if [[ -n "${BITOS_RELEASE_STORE_FILE:-}" ]]; then
    export ORG_GRADLE_PROJECT_BITOS_RELEASE_STORE_FILE="$BITOS_RELEASE_STORE_FILE"
    export ORG_GRADLE_PROJECT_BITOS_RELEASE_STORE_PASSWORD="${BITOS_RELEASE_STORE_PASSWORD:-}"
    export ORG_GRADLE_PROJECT_BITOS_RELEASE_KEY_ALIAS="${BITOS_RELEASE_KEY_ALIAS:-}"
    export ORG_GRADLE_PROJECT_BITOS_RELEASE_KEY_PASSWORD="${BITOS_RELEASE_KEY_PASSWORD:-}"
fi

log "Checking version sync"
node "$ROOT_DIR/scripts/sync-version.mjs" --check

log "Building AAB + APK (version $VERSION, code $VERSION_CODE, store=$STORE_BUILD)"
(
    cd "$ROOT_DIR"
    ./gradlew :apps:android:bundleRelease :apps:android:assembleRelease --console=plain \
        -PBITOS_APP_VERSION_NAME="$VERSION" \
        -PBITOS_APP_VERSION_CODE="$VERSION_CODE" \
        -PBITOS_STORE_BUILD="$STORE_BUILD" \
        -PBITOS_REQUIRE_SIGNING="$([[ "$REQUIRE_SIGNING" -eq 1 ]] && echo true || echo false)"
)

AAB_SRC="$ANDROID_DIR/build/outputs/bundle/release/android-release.aab"
APK_SRC="$ANDROID_DIR/build/outputs/apk/release/android-release.apk"
if [[ ! -f "$APK_SRC" ]]; then
    APK_SRC="$ANDROID_DIR/build/outputs/apk/release/android-release-unsigned.apk"
fi
[[ -f "$AAB_SRC" ]] || die "Missing $AAB_SRC"
[[ -f "$APK_SRC" ]] || die "Missing release APK (looked for android-release.apk / android-release-unsigned.apk)"
if [[ "$REQUIRE_SIGNING" -eq 1 && "$APK_SRC" == *"-unsigned.apk" ]]; then
    die "Store build produced an unsigned APK; check the release signing properties."
fi

# Google Play requires 16 KB page-size compatible native libraries.
NDK_ROOT="${ANDROID_NDK_HOME:-${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}/ndk}"
READELF="$(ls "$NDK_ROOT"/*/toolchains/llvm/prebuilt/darwin-*/bin/llvm-readelf 2>/dev/null | tail -n 1 || true)"
if [[ -z "$READELF" ]]; then
    READELF="$(ls "$NDK_ROOT"/toolchains/llvm/prebuilt/darwin-*/bin/llvm-readelf 2>/dev/null | tail -n 1 || true)"
fi
if [[ -n "$READELF" && -x "$READELF" ]]; then
    TMP_DIR="$(mktemp -d)"
    trap 'rm -rf "$TMP_DIR"' EXIT
    for abi in arm64-v8a x86_64; do
        mkdir -p "$TMP_DIR/$abi"
        unzip -oq "$APK_SRC" "lib/$abi/*.so" -d "$TMP_DIR" 2>/dev/null || true
        for lib in "$TMP_DIR/lib/$abi"/*.so; do
            [[ -f "$lib" ]] || continue
            align="$("$READELF" -l "$lib" | awk '/LOAD/ { value=$NF } END { print value }')"
            case "$align" in
                0x4000|0x10000|0x20000|0x40000|0x80000|0x100000) ;;
                *) die "$(basename "$lib") ($abi) is not 16 KB page aligned (LOAD align $align)" ;;
            esac
        done
    done
    log "Native libraries are 16 KB page aligned"
else
    warn "llvm-readelf not found; skipped the 16 KB page-size check"
fi

mkdir -p "$OUT_DIR"
AAB_OUT="$OUT_DIR/BitOS-${VERSION}-playstore.aab"
APK_OUT="$OUT_DIR/BitOS-${VERSION}-android.apk"
cp "$AAB_SRC" "$AAB_OUT"
cp "$APK_SRC" "$APK_OUT"
(
    cd "$OUT_DIR"
    shasum -a 256 "$(basename "$AAB_OUT")" "$(basename "$APK_OUT")" > SHA256SUMS.txt
)

log "Artifacts ready:"
ls -lh "$AAB_OUT" "$APK_OUT" "$OUT_DIR/SHA256SUMS.txt"
echo
echo "Next: Play Console -> Testing -> Internal testing -> Upload the .aab."
echo "See docs/store-release.md for the full checklist."
