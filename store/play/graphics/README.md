# Store graphics

Source icon: `apps/ios/BitOS/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon.png`
(1024 × 1024, opaque). The Play listing icon is the 512 × 512 downscale in
`icon-512.png`; regenerate with:

```sh
sips -z 512 512 apps/ios/BitOS/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon.png \
  --out store/play/graphics/icon-512.png
```

## Google Play

| Asset | Size | Format | File |
| :--- | :--- | :--- | :--- |
| App icon | 512 × 512 | 32-bit PNG, opaque | `icon-512.png` (present) |
| Feature graphic | 1024 × 500 | PNG/JPEG, no alpha | `feature-graphic-1024x500.png` (add) |
| Phone screenshots | 2–8 | PNG/JPEG, 16:9 or 9:16, 320–3840 px | `screenshots/phone/` (add) |
| 7-inch tablet | 2–8 | PNG/JPEG, 16:9 or 9:16 | `screenshots/tablet-7/` (add) |
| 10-inch tablet | 2–8 | PNG/JPEG, 16:9 or 9:16 | `screenshots/tablet-10/` (add) |

Suggested phone shots (dark theme, no personal data):

1. Home feed with a note and zap counts
2. Bitz short-video reel
3. Composer with media/poll options
4. Encrypted DM thread
5. Profile and relay settings

## Apple App Store

`TARGETED_DEVICE_FAMILY = 1,2`, so App Store Connect requires iPhone and iPad
screenshots:

| Display | Size |
| :--- | :--- |
| iPhone 6.9-inch | 1320 × 2868 |
| iPhone 6.7-inch | 1290 × 2796 (accepted alternative) |
| iPad 13-inch | 2064 × 2752 |
| iPad 12.9-inch | 2048 × 2732 (accepted alternative) |

Capture from the simulator:

```sh
make build-ios
make run-ios
xcrun simctl io booted screenshot ~/Desktop/bitos-home.png
```

Export as PNG without transparency. No screenshots are committed here; add them
under `store/play/graphics/screenshots/` and upload the same set to App Store
Connect.
