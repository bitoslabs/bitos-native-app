# App Review notes

Paste this into App Store Connect → App Review Information → Notes.

```
BitOS is a native client for the open Nostr social protocol. There is no BitOS
account, login, or server-side social graph.

Review steps:
1. Launch the app and create a local Nostr identity (or import a test key).
2. Browse Home and Bitz using the default relays.
3. Compose a note from the + button; open Settings -> Relays to add/remove relays.
4. Open Settings -> Help for the FAQ and report/block/mute paths.

User-generated content and moderation:
- Notes, Bitz videos, stories, profiles, and DMs come from relays.
- Every note and profile menu has Report as spam / illicit / harassment.
- Settings -> Blocked users lists blocked authors; feeds and the inbox filter
  muted/blocked accounts (NIP-51).
- Support/contact: https://bitos.space and https://social.bitos.space.

Zaps and payments:
- Zaps are peer-to-peer Lightning tips. The app creates an LNURL/Zap request and
  opens the user's external wallet; BitOS never custodies funds.
- There are no in-app purchases, no subscriptions, and no sats sold in the app.
- The developer donation entry is hidden in this store build.

Privacy:
- Keys are generated and stored on-device (Keychain).
- DMs use NIP-17/NIP-44 end-to-end encryption.
- No ads, analytics, tracking SDKs, or third-party login SDKs.

Export compliance:
- Standard TLS plus Nostr signatures/NIP-44; ITSAppUsesNonExemptEncryption is
  set to false. See the App Privacy answers for details.
```

## Build information for reviewers

| Item | Value |
| :--- | :--- |
| Bundle ID | `space.bitos.app` |
| Demo account | Not required |
| In-app purchases | None |
| Ads | None |
| Sign in with Apple | Not used |
| External purchase links | None in store builds |
| Age rating | 17+ recommended (UGC, DMs, open relays) |

## Age rating notes

BitOS displays user-generated notes, short video, images, stories, and direct
messages from open relays. Report, mute, and block tools are available, but the
network is not centrally filtered. Answer the App Store Connect UGC/AI
questionnaire honestly; 17+ is the conservative choice until moderation is
expanded.
