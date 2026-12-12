# Store submission assets

Play Console and App Store Connect copy, privacy mappings, and graphics live
here. The step-by-step release process is in
[`docs/store-release.md`](../docs/store-release.md).

## Google Play

| File | Use |
| :--- | :--- |
| `play/listing/en-US.md` | Name, short/full description, category, release notes |
| `play/data-safety.md` | Data safety questionnaire answers |
| `play/graphics/icon-512.png` | 512 × 512 listing icon |
| `play/graphics/README.md` | Feature graphic and screenshot requirements |

## Apple App Store

| File | Use |
| :--- | :--- |
| `appstore/listing/en-US.md` | Name, subtitle, promo text, keywords, description |
| `appstore/app-privacy.md` | App Privacy nutrition label |
| `appstore/review-notes.md` | Reviewer instructions, UGC moderation, zap policy |

## Submission checklist

- [ ] `VERSION` bumped and `make sync-version` run
- [ ] `make check` passes (or every available lane documented)
- [ ] `make store-check` passes
- [ ] Upload keystore backed up (Play) / distribution certificate backed up (Apple)
- [ ] Privacy policy URL reachable and accurate
- [ ] Data safety / App Privacy answers match the shipped build
- [ ] Developer donation entry hidden in store builds
- [ ] UGC report/mute/block paths verified on a real device
- [ ] Icons, feature graphic, and screenshots meet the size requirements
- [ ] Review notes and demo steps current
- [ ] Internal testing track / TestFlight build verified on a real device
- [ ] Content rating, target audience, and ads declaration completed
- [ ] Zaps/no-IAP/no-custody explanation included in review notes

## Identifiers

| Store | Package / bundle ID |
| :--- | :--- |
| Google Play | `space.bitos.app` |
| Apple App Store | `space.bitos.app` |

The shared identifier is intentional. Do not change it after the first store
upload.
