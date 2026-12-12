# App Store Connect — App Privacy

Use these answers in App Store Connect → App Privacy. They match
`apps/ios/BitOS/Resources/PrivacyInfo.xcprivacy`.

## Tracking

- Does your app use data for tracking? **No**
- Tracking domains: **none**

## Data types

| Data type | Collected | Linked to user | Used for tracking | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| Identifiers → User ID | Yes | Yes | No | App Functionality |
| User Content → Other user content | Yes | Yes | No | App Functionality |
| User Content → Photos or videos | Yes | Yes | No | App Functionality |
| User Content → Audio data | No | — | — | — |
| Messages → Emails or text messages | Yes (DM content) | Yes | No | App Functionality |
| Search History → Search history | Yes (GIF search only) | No | No | App Functionality |
| Financial Info | No | — | — | — |
| Location, Contacts, Health, Browsing History | No | — | — | — |
| Diagnostics / Usage Data | No | — | — | — |

### Notes

- **User ID:** the Nostr public key (npub) is embedded in every signed event.
- **User Content / Photos / Videos:** notes, replies, profiles, stories, and
  media are published to relays and media hosts the user chooses, including the
  first-party `social.bitos.space` media endpoint.
- **Direct messages:** NIP-17/NIP-44 encrypt the payload on-device before
  publication. Relays see ciphertext plus timing/sender/recipient metadata.
- **Zaps:** payments happen in an external Lightning wallet. BitOS does not
  process, store, or transmit wallet credentials and does not sell sats.
- **No analytics or crash SDK.** MetricKit payloads stay on device.
- **Giphy:** the optional GIF picker sends the search query to Giphy. Disclose
  this in the privacy policy if the deployment uses a shared Giphy key.

If the media host starts retaining uploads beyond the current policy, keep
**Photos or Videos** as Collected and ensure the privacy policy states the
retention period.

## Data deletion

- Local app data: Settings → clear app data, or uninstall the app.
- Published Nostr events: Settings → publish a NIP-09 deletion request where the
  relay supports it. Relays and other clients may keep copies.
- There is no BitOS account server and no server-side journal/transaction store.

## Export compliance

`ITSAppUsesNonExemptEncryption` is set to `false` in
`apps/ios/BitOS/Resources/Info.plist`. The app uses HTTPS/TLS (OS-provided),
Nostr signatures, and NIP-44 encryption for messages. Review the App Store
Connect questionnaire and your counsel before submitting in a new jurisdiction;
change the key to `true` if your classification requires it.
