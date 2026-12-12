#!/bin/sh

# Build the shared BusinessCore KMP framework as an XCFramework.
#
# The iOS Xcode project references ../../build/BusinessCore.xcframework, so this
# must run before the first xcodebuild from a clean checkout. Both the debug
# simulator build and the App Store release script call it.

set -eu

repo_root=$(cd "$(dirname "$0")/.." && pwd)
cd "$repo_root"

# Locate a JDK 17+ (system java, or the Android Studio bundled runtime).
if command -v java >/dev/null 2>&1 && java -version >/dev/null 2>&1; then
    :
elif [ -x "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/java" ]; then
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    export JAVA_HOME
else
    echo "error: JDK 17+ required (system java or Android Studio JBR)" >&2
    exit 1
fi

echo "==> Building BusinessCore release frameworks (device + simulator)"
./gradlew \
    :shared:business-core:linkReleaseFrameworkIosArm64 \
    :shared:business-core:linkReleaseFrameworkIosSimulatorArm64 \
    :shared:business-core:linkReleaseFrameworkIosX64 \
    --console=plain

echo "==> Creating universal simulator slice"
rm -rf build/universal-sim
mkdir -p build/universal-sim
cp -R shared/business-core/build/bin/iosSimulatorArm64/releaseFramework/BusinessCore.framework \
    build/universal-sim/
lipo -create \
    shared/business-core/build/bin/iosSimulatorArm64/releaseFramework/BusinessCore.framework/BusinessCore \
    shared/business-core/build/bin/iosX64/releaseFramework/BusinessCore.framework/BusinessCore \
    -output build/universal-sim/BusinessCore.framework/BusinessCore

echo "==> Creating BusinessCore.xcframework"
rm -rf build/BusinessCore.xcframework
xcodebuild -create-xcframework \
    -framework shared/business-core/build/bin/iosArm64/releaseFramework/BusinessCore.framework \
    -framework build/universal-sim/BusinessCore.framework \
    -output build/BusinessCore.xcframework

echo "BusinessCore.xcframework: $repo_root/build/BusinessCore.xcframework"
