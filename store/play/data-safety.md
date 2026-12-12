# Google Play Data safety answers

Use this mapping in Play Console → App content → Data safety. BitOS is a
local-first Nostr client: most data is created by the user and sent to relays
and media hosts the user chooses. There is no BitOS analytics or ad SDK.

## Does your app collect or share user data?

**Yes — user-generated social content and the Nostr public key.** The app sends
the user's signed events to relays and uploads media to the configured media
host (including the first-party `social.bitos.space` endpoint). Those are
third-party or first-party services, not local-only storage.

| Data type | Collected | Shared | Purpose | Optional | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Personal info → User IDs | Yes | Yes | App functionality | No | Nostr public key (npub) is embedded in every signed event. |
| User content → Other user content | Yes | Yes | App functionality | No | Notes, replies, profile fields, stories, reactions, follows. |
| Messages → Other in-app messages | Yes | Yes | App functionality | Yes | NIP-17/NIP-44 DMs are end-to-end encrypted before relay publication; relays see ciphertext and metadata. |
| Photos and videos → Photos / videos | Yes | Yes | App functionality | Yes | Media selected or recorded by the user is uploaded to the configured media host. |
| App activity → Other actions | Yes | Yes | App functionality | Yes | Likes, follows, bookmarks, and zaps are signed public events. |
| App activity → In-app search history | Yes | Yes | App functionality | Yes | Only GIF search queries, sent to Giphy when the picker is used. |
| Financial info | No | No | — | — | Zaps are paid in an external Lightning wallet; BitOS does not process or store payment credentials. |
| Location, contacts, calendar, health, SMS, call logs | No | No | — | — | Not requested. |
| Device or other IDs | No | No | — | — | No advertising ID or device identifier collection. |
| Diagnostics / crash data | No | No | — | — | No analytics or crash-reporting SDK. MetricKit stays on device. |

## Security practices

| Question | Answer |
| :--- | :--- |
| Is data encrypted in transit? | Yes. HTTPS/WSS for relays and media; DM payloads are E2EE. |
| Can users request data deletion? | Local data is cleared in Settings or by uninstalling. Published Nostr events can be removed with a NIP-09 deletion request, but relays and other clients may ignore it. |
| Is data collected from children? | No. The app is not directed at children. |
| Do you share data with third parties? | Yes — relays, media hosts, and the GIF provider (Giphy) that the user chooses or triggers. |
| Is data used for advertising or tracking? | No. No ads, tracking SDKs, or cross-app identifiers. |

## Content rating questionnaire

- Category: Social Networking
- User-generated content: **Yes** — notes, video, images, stories, DMs
- User-to-user interaction: **Yes**
- Violence, sexual content, profanity, gambling, drugs: depends on the open
  network; answer the IARC questionnaire honestly. Moderation tools (report,
  mute, block) are available in-app.
- In-app purchases: **No**
- Ads: **No**

## App access (review instructions)

No account or login is required. Reviewers can:

1. Launch the app and create a local Nostr identity (or use an existing key).
2. Browse the default relays on Home and Bitz.
3. Compose a note and open Settings → Relays to see relay management.
4. Open Settings → Help to see the report/block/mute paths and FAQ.

Zaps require an external Lightning wallet; they are optional.
