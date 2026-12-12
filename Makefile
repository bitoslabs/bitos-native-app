.PHONY: doctor check native-test build-ios ios-build ios-install install-ios ios-devices ios-boot run-ios install-ios-sim android-test build-android-apk android-apk android-install install-android service-test infra-check format-check clean-cache clean sync-version check-version store-check package-android package-android-direct package-ios package-ios-upload release-version

IOS_DIR := apps/ios
IOS_PROJECT := $(IOS_DIR)/BitOS.xcodeproj
IOS_SCHEME := BitOS
IOS_APP_ID := space.bitos.app
IOS_DERIVED_DATA := $(CURDIR)/build/ios-derived-data
IOS_APP_PATH := $(IOS_DERIVED_DATA)/Build/Products/Debug-iphonesimulator/$(IOS_SCHEME).app
IOS_SIMULATOR ?=
IOS_SIM_ENV := IOS_DIR="$(IOS_DIR)" IOS_PROJECT="$(IOS_PROJECT)" IOS_SCHEME="$(IOS_SCHEME)" IOS_APP_ID="$(IOS_APP_ID)" IOS_DERIVED_DATA="$(IOS_DERIVED_DATA)" IOS_APP_PATH="$(IOS_APP_PATH)" IOS_SIMULATOR="$(IOS_SIMULATOR)"

doctor:
	./scripts/doctor.sh

check:
	./scripts/check.sh

native-test:
	./scripts/native-test.sh

build-ios:
	./scripts/ios-build.sh

ios-build: build-ios

ios-install:
	./scripts/ios-install.sh

install-ios: ios-install

ios-devices:
	@./scripts/ios-simulator.py list

ios-boot:
	@$(IOS_SIM_ENV) ./scripts/ios-simulator.py boot

install-ios-sim:
	@$(IOS_SIM_ENV) ./scripts/ios-simulator.py install

run-ios:
	@$(IOS_SIM_ENV) ./scripts/ios-simulator.py run

android-test:
	./scripts/android-test.sh

build-android-apk:
	./scripts/android-apk.sh

android-apk: build-android-apk

android-install:
	./scripts/android-install.sh

install-android: android-install

service-test:
	npm run test:services

infra-check:
	docker compose -f infra/compose.yaml config --quiet

format-check:
	npm run format:check

clean-cache:
	./scripts/clean-cache.sh

clean: clean-cache

# Store release helpers (see docs/store-release.md)
sync-version:
	node scripts/sync-version.mjs

check-version:
	node scripts/sync-version.mjs --check

store-check:
	node scripts/release/store-preflight.mjs

package-android:
	./scripts/release/package-android.sh

package-android-direct:
	./scripts/release/package-android.sh --direct

package-ios:
	./scripts/release/package-ios.sh

package-ios-upload:
	./scripts/release/package-ios.sh --upload

release-version:
	@cat VERSION
