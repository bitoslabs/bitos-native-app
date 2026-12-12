# App Store listing — English (en-US)

Paste these values into App Store Connect → My Apps → BitOS → App Information
and the version's **App Store** tab.

| Field | Limit | Value |
| :--- | :--- | :--- |
| Name | 30 | BitOS |
| Subtitle | 30 | Nostr social, video & zaps |
| Primary category | — | Social Networking |
| Secondary category | — | Entertainment |
| Age rating | — | 17+ recommended (UGC, DMs, open relays) |
| Support URL | — | https://bitos.space |
| Marketing URL | — | https://social.bitos.space |
| Privacy policy URL | — | https://social.bitos.space/privacy |
| Copyright | — | 2026 BitOS |

## Promotional text (max 170 characters)

```
Own your social identity. BitOS is a local-first Nostr client with short video, encrypted DMs, and Lightning zaps. No ads, no trackers, no account.
```

## Keywords (max 100 characters, comma-separated)

```
nostr,bitcoin,lightning,zaps,social,video,decentralized,privacy,creator,feed
```

## Description (max 4,000 characters)

BitOS is a native, local-first client for Nostr — the open social protocol. Your keys stay on your device, your feed is built from relays you choose, and there are no ads or trackers.

SHORT VIDEO & NOTES
• Bitz: a short-video feed with For You and Following
• Notes, replies, quotes, reactions, polls, and proof-of-work publishing
• 24-hour stories, bookmarks, and a discover/search grid
• Camera capture, trim, and hash-verified media upload

PRIVATE BY DEFAULT
• Your Nostr identity is generated and stored on your device
• NIP-17/NIP-44 end-to-end encrypted direct messages
• Multiple local accounts, each with its own key
• No email signup, no password, no BitOS account server

RELAYS YOU CONTROL
• Add, remove, and switch relays at any time
• Follow your social graph across clients
• Media is published to the Blossom/media servers you use

LIGHTNING ZAPS
• Send sats to creators with LNURL/Lightning invoices
• Pay from any external Lightning wallet — BitOS never holds your funds
• No in-app purchases and no custody

OPEN SOURCE
• MIT licensed, built on the open Nostr protocol
• Native SwiftUI on iOS and Jetpack Compose on Android
• Shared Kotlin business core for identical product rules

BitOS is software, not a hosted social network. Content you publish travels through relays and media hosts you choose, and may be copied or cached by others.

## What's New (per version)

```
• Faster feed, video, and media upload performance
• Direct-message and notification reliability fixes
• Relay management and zap-flow fixes
• Accessibility and stability improvements
```

## Screenshots

See `store/play/graphics/README.md` for the required iPhone and iPad sizes.

## Build and upload

```sh
BITOS_IOS_TEAM_ID=ABCDE12345 make package-ios          # archive + export IPA
BITOS_IOS_TEAM_ID=ABCDE12345 make package-ios-upload   # archive, export, validate, upload
```

Then TestFlight → internal testing → App Store submission. See
`docs/store-release.md`.
