#!/usr/bin/env bash
# Archive, export, and optionally upload the iOS App Store build.
#
# Usage:
#   BITOS_IOS_TEAM_ID=ABCDE12345 ./scripts/release/package-ios.sh
#   ./scripts/release/package-ios.sh --unsigned     # CI validation archive
#
# Options:
#   --skip-framework      Reuse build/BusinessCore.xcframework
#   --unsigned            Build an unsigned .xcarchive (no IPA)
#   --method METHOD       app-store-connect (default), development, ad-hoc
#   --output DIR          Default: dist/ios
#   --upload              Validate and upload the IPA with xcrun altool
#   --validate            Validate the IPA without uploading
#
# Signing (automatic):
#   BITOS_IOS_TEAM_ID            Apple Developer team ID
#   ASC_API_KEY_ID               App Store Connect API key ID   } upload only
#   ASC_API_ISSUER_ID            App Store Connect issuer ID    }
#   or APPLE_ID + APPLE_APP_PASSWORD (app-specific password)
#
# Store archives pass BITOS_STORE_BUILD=YES, which hides the developer donation
# entry (App Store billing policy). See docs/store-release.md.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
IOS_DIR="$ROOT_DIR/apps/ios"
PROJECT="$IOS_DIR/BitOS.xcodeproj"
SCHEME="BitOS"
OUT_DIR="$ROOT_DIR/dist/ios"
TEAM_ID="${BITOS_IOS_TEAM_ID:-}"
METHOD="app-store-connect"
VERSION="$(tr -d '[:space:]' < "$ROOT_DIR/VERSION")"
BUILD_NUMBER=""
SKIP_FRAMEWORK=0
UNSIGNED=0
UPLOAD=0
VALIDATE=0

log() { printf '\033[1;36m==>\033[0m %s\n' "$1"; }
warn() { printf '\033[1;33mwarning:\033[0m %s\n' "$1" >&2; }
die() { printf '\033[1;31merror:\033[0m %s\n' "$1" >&2; exit 1; }

while [[ $# -gt 0 ]]; do
    case "$1" in
        --skip-framework) SKIP_FRAMEWORK=1; shift ;;
        --unsigned) UNSIGNED=1; shift ;;
        --method) METHOD="$2"; shift 2 ;;
        --output) OUT_DIR="$2"; shift 2 ;;
        --version) VERSION="$2"; shift 2 ;;
        --build-number) BUILD_NUMBER="$2"; shift 2 ;;
        --upload) UPLOAD=1; shift ;;
        --validate) VALIDATE=1; shift ;;
        -h|--help) sed -n '2,27p' "$0"; exit 0 ;;
        *) die "Unknown argument: $1" ;;
    esac
done

[[ "$(uname -s)" == "Darwin" ]] || die "iOS builds require macOS."
command -v xcodebuild >/dev/null 2>&1 || die "xcodebuild not found (install Xcode)."
command -v node >/dev/null 2>&1 || die "Node.js 24+ is required (see package.json)."
[[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "VERSION must be MAJOR.MINOR.PATCH (got '$VERSION')"

if [[ -z "$BUILD_NUMBER" ]]; then
    IFS='.' read -r V_MAJOR V_MINOR V_PATCH <<< "$VERSION"
    BUILD_NUMBER=$(( 100000 + V_MAJOR * 10000 + V_MINOR * 100 + V_PATCH ))
fi

if [[ "$VERSION" == "$(tr -d '[:space:]' < "$ROOT_DIR/VERSION")" ]]; then
    log "Checking version sync"
    node "$ROOT_DIR/scripts/sync-version.mjs" --check
else
    warn "Building explicit version $VERSION ($BUILD_NUMBER); skipping the VERSION sync check."
fi

if [[ "$UNSIGNED" -eq 0 && -z "$TEAM_ID" ]]; then
    warn "BITOS_IOS_TEAM_ID is not set; falling back to an unsigned archive."
    UNSIGNED=1
fi

if [[ "$SKIP_FRAMEWORK" -eq 0 ]]; then
    log "Building BusinessCore.xcframework"
    "$ROOT_DIR/scripts/build-business-core.sh"
else
    [[ -d "$ROOT_DIR/build/BusinessCore.xcframework" ]] \
        || die "Missing build/BusinessCore.xcframework (run without --skip-framework)."
    log "Reusing existing BusinessCore.xcframework"
fi

mkdir -p "$OUT_DIR"
ARCHIVE="$OUT_DIR/BitOS.xcarchive"
EXPORT_DIR="$OUT_DIR/export"
rm -rf "$ARCHIVE" "$EXPORT_DIR"

ARCHIVE_ARGS=(
    -project "$PROJECT"
    -scheme "$SCHEME"
    -configuration Release
    -destination "generic/platform=iOS"
    -archivePath "$ARCHIVE"
    MARKETING_VERSION="$VERSION"
    CURRENT_PROJECT_VERSION="$BUILD_NUMBER"
    BITOS_STORE_BUILD=YES
    -allowProvisioningUpdates
)

if [[ "$UNSIGNED" -eq 1 ]]; then
    log "Archiving unsigned build"
    xcodebuild "${ARCHIVE_ARGS[@]}" CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO archive
    ZIP_OUT="$OUT_DIR/BitOS-${VERSION}-unsigned.xcarchive.zip"
    ditto -c -k --sequesterRsrc --keepParent "$ARCHIVE" "$ZIP_OUT"
    log "Unsigned archive ready: $ZIP_OUT"
    echo
    echo "This archive cannot be uploaded. Set BITOS_IOS_TEAM_ID and an Apple"
    echo "signing certificate to export an IPA."
    exit 0
fi

log "Archiving signed build (team $TEAM_ID)"
xcodebuild "${ARCHIVE_ARGS[@]}" \
    CODE_SIGN_STYLE=Automatic \
    CODE_SIGN_IDENTITY="Apple Distribution" \
    DEVELOPMENT_TEAM="$TEAM_ID" \
    archive

EXPORT_PLIST="$OUT_DIR/ExportOptions.plist"
cat > "$EXPORT_PLIST" <<PLIST
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
  <key>method</key>
  <string>${METHOD}</string>
  <key>destination</key>
  <string>export</string>
  <key>signingStyle</key>
  <string>automatic</string>
  <key>teamID</key>
  <string>${TEAM_ID}</string>
  <key>uploadSymbols</key>
  <true/>
  <key>manageAppVersionAndBuildNumber</key>
  <false/>
</dict>
</plist>
PLIST

log "Exporting IPA ($METHOD)"
xcodebuild -exportArchive \
    -archivePath "$ARCHIVE" \
    -exportOptionsPlist "$EXPORT_PLIST" \
    -exportPath "$EXPORT_DIR" \
    -allowProvisioningUpdates

IPA_SRC="$(find "$EXPORT_DIR" -maxdepth 1 -name '*.ipa' | head -n 1)"
[[ -n "$IPA_SRC" ]] || die "No .ipa produced in $EXPORT_DIR"
IPA_OUT="$OUT_DIR/BitOS-${VERSION}.ipa"
mv "$IPA_SRC" "$IPA_OUT"
(
    cd "$OUT_DIR"
    shasum -a 256 "$(basename "$IPA_OUT")" > iOS-SHA256SUMS.txt
)
log "IPA ready: $IPA_OUT"

upload_args=(-f "$IPA_OUT" -t ios)
if [[ -n "${ASC_API_KEY_ID:-}" && -n "${ASC_API_ISSUER_ID:-}" ]]; then
    upload_args+=(--apiKey "$ASC_API_KEY_ID" --apiIssuer "$ASC_API_ISSUER_ID")
elif [[ -n "${APPLE_ID:-}" && -n "${APPLE_APP_PASSWORD:-}" ]]; then
    upload_args+=(-u "$APPLE_ID" -p "$APPLE_APP_PASSWORD")
fi

if [[ "$VALIDATE" -eq 1 || "$UPLOAD" -eq 1 ]]; then
    [[ " ${upload_args[*]} " == *" --apiKey "* || " ${upload_args[*]} " == *" -u "* ]] \
        || die "Set ASC_API_KEY_ID/ASC_API_ISSUER_ID or APPLE_ID/APPLE_APP_PASSWORD to validate or upload."
    log "Validating IPA"
    xcrun altool --validate-app "${upload_args[@]}" --verbose
fi

if [[ "$UPLOAD" -eq 1 ]]; then
    log "Uploading IPA to App Store Connect"
    xcrun altool --upload-app "${upload_args[@]}" --verbose
    log "Upload complete. Processing usually takes 5-30 minutes."
else
    echo
    echo "Next: open Transporter (or run with --upload) and deliver"
    echo "  $IPA_OUT"
    echo "to App Store Connect -> TestFlight -> App Store."
fi
