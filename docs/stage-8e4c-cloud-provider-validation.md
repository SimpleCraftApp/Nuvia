# Stage 8E.4C provider registration and validation

## Status

[PR #52](https://github.com/SimpleCraftApp/Nuvia/pull/52) is merged. Stage 8E.4C starts from main at `a4edbaec89dc36c9ee41fecc381a7583ca86a4a7`. GitHub Actions is disabled. Owner registration and test-account consent are pending for both providers. Provider authentication, upload, download, network behavior and restore have not been verified. Build the configured release after both testing registrations are confirmed.

Reviewed [cloud backup](https://github.com/SimpleCraftApp/Nuvia/blob/7846c4356e685e05ee55b7fc93bb8aeabf58b979/docs/cloud-backup.md), [SimpleCraft identity migration](https://github.com/SimpleCraftApp/Nuvia/blob/7846c4356e685e05ee55b7fc93bb8aeabf58b979/docs/stage-8e4a1-simplecraft-identity.md) and [production readiness](https://github.com/SimpleCraftApp/Nuvia/blob/7846c4356e685e05ee55b7fc93bb8aeabf58b979/docs/stage-8e4b-production-readiness.md). PR #52 was merged with the reviewed head as a parent. The cloud implementation and its documentation are unchanged by that PR.

## Verified testing identity

| Field | Value |
| --- | --- |
| Baseline | Signed ARM64 release v57, size 41,036,607 bytes |
| Package | `com.simplecraft.nuvia` |
| SDK | Minimum 29, target and compile 36 |
| APK SHA-256 | `528fba0a1f5739512ad2acfd6eededd05b59975f4c1b3e98e5ef693f607e2db0` |
| Certificate SHA-1 | `47:1A:AE:D4:93:0D:A7:99:C3:E9:BC:F6:79:85:A8:61:39:1D:46:79` |
| Certificate SHA-256 | `8d6ca48c0f23c62d35ed3d5471436993471a3cee9536a279192f6ad94e8b8ce4` |
| Entra signature hash | `Rxqu1JMNp5nD6bz2eYWoYTkdRnk=` |
| Expected Entra redirect | `msauth://com.simplecraft.nuvia/Rxqu1JMNp5nD6bz2eYWoYTkdRnk%3D` |
| APK verification | Signature Scheme v2, 16 KiB ZIP alignment and all seven ARM64 ELF load alignments passed |
| Release settings | Gradle enables minification and resource shrinking |

## Google Drive testing registration

1. Sign in as the SimpleCraft project owner or authorized administrator. Reuse the existing project if available. Keep any legacy package OAuth client while legacy installations are supported.
2. Enable Google Drive API and configure Nuvia's Google Auth Platform Branding. Use the existing SimpleCraft support address `simplecraftsupport@gmail.com` and the [official Nuvia Privacy Policy](https://simplecraft.simplecraftsupport.workers.dev/nuvia/privacy/). In Audience, choose External for consumer testing, keep the registration in Testing and add the disposable Google test accounts. [Consent setup](https://developers.google.com/workspace/guides/configure-oauth-consent)
3. Under Data Access, declare only `https://www.googleapis.com/auth/drive.file` for Drive. Under Clients, create an Android client for the package and testing certificate SHA-1 above. [Drive scopes](https://developers.google.com/workspace/drive/api/guides/api-specific-auth) · [Android OAuth client setup](https://developers.google.com/workspace/guides/create-credentials)
4. Confirm the Android client, API and tester audience are ready. The local release build uses `NUVIA_GOOGLE_DRIVE_CONFIGURED=1` after confirmation. The app obtains authorization through Google Play services on the device.

## OneDrive testing registration

1. Sign in to Microsoft Entra as the registration owner or an authorized administrator. Reuse the existing public application if available. For the common authority, select accounts in any organizational directory and personal Microsoft accounts where permitted. Organizational accounts also need a provisioned OneDrive and tenant consent policies that allow the app.
2. In Authentication, add the Android platform for the package and Base64 signature hash above. Compare the portal-generated redirect with the expected value. Review the public-client configuration. Nuvia uses browser authorization code flow with S256 PKCE and random state. [Mobile registration](https://learn.microsoft.com/en-us/entra/identity-platform/scenario-mobile-app-configuration) · [Authorization code flow](https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-auth-code-flow)
3. Add delegated Microsoft Graph `Files.ReadWrite.AppFolder`. Check that the registration does not rely on broader file permissions. Copy the public **Application (client) ID** UUID from Overview for the local `NUVIA_ONEDRIVE_CLIENT_ID` setting.
4. Test app-folder discovery and the exact upload-session route first, separately for personal and permitted organizational accounts. Nuvia calls `POST /me/drive/special/approot:/{filename}:/createUploadSession`. The app-folder guide lists session creation. The general Graph endpoint permission table lists `Files.ReadWrite` as the least-privileged delegated permission, and Microsoft's OneDrive scope reference describes delegated app-folder scope as personal-only. Live results are required for each account type. Record the sanitized HTTP status and service error code on failure. Keep unsupported account/provider configurations unavailable and keep the scoped grant unchanged. [App-folder operations](https://learn.microsoft.com/en-us/onedrive/developer/rest-api/concepts/special-folders-appfolder) · [Upload-session permissions](https://learn.microsoft.com/en-us/graph/api/driveitem-createuploadsession) · [OneDrive permission scopes](https://learn.microsoft.com/en-us/onedrive/developer/rest-api/concepts/permissions_reference)

## Live acceptance matrix

Use disposable accounts and a test-only Android installation with synthetic media. Record registration, authorization, upload, listing, download and completed restore independently for Drive, OneDrive personal, and OneDrive organizational. Start each trial with a known fixture manifest and local archive digest. Use generated names and leave existing remote objects and personal media untouched.

| Test | Evidence to retain |
| --- | --- |
| Signed and unavailable builds | Google Android OAuth client matches the installed signer. Entra redirect resolves to the installed package. Unconfigured providers show their unavailable state while Gallery, Vault and local backup remain usable. |
| Authentication and account lifecycle | Consent and account selection, expiry and revocation, late callback after cancellation, and switching between disposable accounts. Record scope and outcome without tokens, credentials, account addresses or authorization URLs. |
| Archive separation | Upload Gallery NPB1 and Vault NVB1/NVB2 fixtures using the matching workflows. Cover passphrase/recovery-key archives, renamed cross-type files and wrong secrets. Record authenticated archive type, remote length and ciphertext SHA-256. |
| Restore publication | Compare source and restored media hashes, albums, Favorites and portable settings where applicable. Initialize a disposable empty Vault and independently authenticate it. Confirm the regular Gallery cannot expose restored Vault media. |
| Multi-chunk and interruptions | Use archives larger than several 1.25 MiB chunks. Interrupt upload and download with a brief disconnect, cancel each direction, exhaust test-local and test-cloud space, expire authorization, and exercise backgrounding, screen-off and App Lock. Record offset recovery or clean cancellation and destination integrity. |
| Network isolation | Observe app-UID traffic during idle, Gallery and OCR with networking available and then disabled. Compare to explicit cloud transfers. Attribute browser and Google Play services traffic separately. Record only destinations, timing, request classes and counts. Keep tokens, session URLs, media names and decrypted content out of traces. |

The current ADB probe could not start or connect to its daemon. No Android runtime or test suite was executed in this preflight. Existing instrumentation and unit results in the production-readiness report apply to the signed baseline. The configured release still requires the local Flutter, Android, localization and lint runs and its own APK verification.

## Play app signing and disclosures

Register OAuth against the certificate used to sign the APK actually installed from Google Play. If it differs from the testing certificate, add a separate Google Android OAuth client for that SHA-1 and a separate Entra Android redirect built from the Base64 SHA-1, retaining the testing entries. Validate a Play-delivered test build independently. [Play App Signing](https://developer.android.com/studio/publish/app-signing)

Before production submission, review consent and policy branding, review the live Privacy Policy against optional manually initiated encrypted provider transfers, and reconcile the Data safety form with observed release and SDK behavior. Review the external cloud-storage, end-to-end encryption and sharing provisions against the exact behavior before selecting declarations. The published policy URL could not be independently loaded in this preflight. OAuth publication and app submission remain owner decisions. [Google Play Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469)
