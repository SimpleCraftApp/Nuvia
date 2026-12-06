# Optional cloud backup

Cloud backup is available from the two existing backup screens. Create an
encrypted backup using the existing local flow, then choose Cloud backup, a
provider, and Upload encrypted backup. For restore, choose Cloud backup, a
provider, and Restore from cloud. Nuvia saves a verified encrypted copy to a
new document you choose. The original Gallery or Vault restore flow then
authenticates the archive and handles the restore. The original Vault session
checks apply to both entering the Vault cloud option and restoring to Vault.

Gallery uses NPB1 (.npb). Private Vault uses NVB1/NVB2 (.nvb). Google Drive
files are listed by app property for their archive type. OneDrive lists files
by archive type inside the app folder. File extensions and headers serve as
routing checks. The archive's authenticated format and secret are verified
by the matching codec. Generated remote filenames carry the date and a random
suffix instead of names from your gallery or Vault.

## Configure providers

Register the SimpleCraft identity in the existing provider projects when
possible. Keep the legacy Android client and redirect registrations for
devices still running `com.aylinlabs.nuvia`. The new installation authorizes
providers afresh. Confirm that the same account can still list and restore the
existing encrypted archives. If an archive is unavailable, export or download it
in the legacy app and open that encrypted file from the matching restore screen
in the new app.

### Google Drive

1. Enable the Drive API in the Google Cloud project.
2. Configure the Google Auth Platform consent screen and add the intended
   test users if the project is in testing.
3. Register an Android OAuth client for `com.simplecraft.nuvia` and the signing
   certificate SHA-1 of the installed build. Register development and
   production signing fingerprints separately as needed.
4. The Android Google Identity Services authorization flow requests only
   https://www.googleapis.com/auth/drive.file. It uses Google Play services
   on the device. No server OAuth client, client secret, backend exchange,
   refresh token or Nuvia account is required.

[Android authorization](https://developer.android.com/identity/authorization)
and [Drive resumable uploads](https://developers.google.com/workspace/drive/api/guides/manage-uploads)
describe the supported flows.

### Microsoft OneDrive

1. Register an Entra public client with the intended supported account types.
   The current implementation uses the common authority. Register Android
   package com.simplecraft.nuvia and the matching certificate signature hash.
   The redirect is msauth://com.simplecraft.nuvia/SIGNATURE_HASH, with the SHA-1
   signature hash encoded as Base64 and then URI-escaped.
2. Grant the delegated Microsoft Graph Files.ReadWrite.AppFolder permission
   and configure the applicable tenant consent. Validate that this scope can
   create upload sessions for each supported account type; app-folder and
   tenant restrictions can differ.
3. Set the public client UUID as NUVIA_ONEDRIVE_CLIENT_ID in the local build
   environment. An unconfigured build displays that OneDrive is unavailable.
   Do not put a client secret into the application.

[Microsoft Android redirect setup](https://learn.microsoft.com/en-us/entra/identity-platform/scenario-mobile-app-configuration),
[Authorization code and PKCE](https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-auth-code-flow),
[OneDrive app folders](https://learn.microsoft.com/en-us/graph/onedrive-sharepoint-appfolder)
and [Graph upload sessions](https://learn.microsoft.com/en-us/graph/api/driveitem-createuploadsession)
cover registration and transfer behavior.

## Security and lifecycle

- Upload requires local archive authentication first. Nuvia rereads into a
  bounded app-cache file and compares its SHA-256 to the authenticated input
  before creating a remote upload session. Backup secrets are cleared before
  upload. The cloud activity can access only explicitly selected encrypted
  documents and never receives media paths, Vault keys, or authorization to
  read Vault rows. Cache files contain archive bytes and are removed at
  completion or failure. A later cloud operation cleans abandoned scratch
  files after a process exit. Local free space for one encrypted archive is
  required.
- Google Play services manages consent. Microsoft sign-in opens the external
  browser with S256 PKCE and a random state. The redirect mailbox accepts
  only a single matching, unexpired response for the installed certificate's
  redirect path. Access tokens are scoped and kept in memory. Ending the
  session drops Nuvia's access token; provider-side consent remains
  manageable through the provider. No refresh tokens or credentials are saved.
- Application API calls use fixed HTTPS endpoints. Preauthorized OneDrive
  transfer URLs are restricted to provider hosts and receive no OAuth header.
  Auth responses, capability URLs, secrets and archive names are omitted from
  logs. The existing local and OCR entry points remain usable offline. The
  release manifest now declares Android INTERNET access for cloud backup.
- Uploads use 1.25 MiB chunks and reconcile offsets after transient errors.
  Downloads resume using validated byte ranges. Other copy buffers use
  64 KiB. One worker owns transfers. Google Drive's SHA-256 is used when
  available; otherwise Nuvia rereads the cloud object and compares a
  locally computed SHA-256. Downloads check stable revisions and verify the
  actual saved bytes before invoking the existing authenticated restore.
- Cancel tears down the active connection and closes the document
  descriptor. OneDrive session cleanup is best effort. Drive lets incomplete
  sessions expire. A completed cloud object is never deleted automatically,
  including when the final response is lost. A failed or cancelled local
  save may leave an incomplete file at the chosen destination.
- Resume works within the same foreground transfer. Leaving foreground,
  locking Nuvia, losing the process, or expiring authorization ends the
  operation. Durable transfer state, automatic backups, background work and
  provider integration tests are outside this build. Cloud object listings
  are bounded to 500 items. Transfers are also limited by local cache space,
  provider quota and file size limits.

## Before production

On configured devices verify consent, cancellation, provider-side expiry,
a disconnect during a multi-chunk upload and download, remote corruption,
quota errors, Android document grants, and restoration of both archive
types to the correct workflow. Run the offline regression cases with cloud
accounts unavailable. Review the published privacy policy and Google Play
Data safety declaration for optional cloud transfer and SDK behavior before
production.

## Stage 8E.2.7.1 authorization and device setup

For a testing build, start in Google Cloud Console. Enable Drive, configure
the consent screen, add your test Google account, and create an Android
OAuth client for com.simplecraft.nuvia. Enter the SHA-1 printed by
apksigner verify --print-certs for the installed APK. The testing signing
certificate SHA-1 is 471aaed4930da799c3e9bcf67985a861391d4679. After
registration, set NUVIA_GOOGLE_DRIVE_CONFIGURED=1 when building. Nuvia uses
Google Play services to authorize drive.file.

In the Entra portal, register the intended personal or organizational account
types. Add an Android platform for com.simplecraft.nuvia with the Base64 SHA-1
signature printed by the signing tool or computed from the same certificate.
Copy the redirect displayed by Entra to confirm it matches the app's msauth
scheme, package and signature path. Add the delegated Microsoft Graph
Files.ReadWrite.AppFolder permission and enable public client flows. Copy
the application client ID (a UUID) into NUVIA_ONEDRIVE_CLIENT_ID at build
time. The testing build defaults to unavailable for both providers pending
configuration. No client secret is needed.

The provider or Android document picker may temporarily put Nuvia in the
background. Only an explicit, five-minute, in-memory handoff can survive
App Lock prompting on return. The app does not start work while App Lock is
closed. Private Vault cloud entry checks the Vault session independently.
After choosing a file or destination, a dedicated Vault credential screen
verifies the enrolled PIN or pattern before the cloud operation continues.
Restore then re-enters the existing Vault authorization and archive-secret
flow. Turning the screen off clears the handoff and tokens and cancels work.
An ordinary background transition cancels active transfers. New Google
attempts use different request codes so late results cannot complete another
attempt.

Routing inspects NPB1, NVB1 and NVB2 magic before password entry or writing
a downloaded archive into the chosen document. A recognized archive from the
other workflow gives the corresponding corrective message and a new selection
action. The matching archive codec still authenticates the actual bytes.
Gallery and Vault keys, credential derivation, codecs, and the Vault's
empty-destination rule retain their existing implementations.

On a signed physical device, exercise both OAuth providers, App Lock with
immediate locking, each Vault auto-lock setting, backgrounding while the
picker is open, locking during transfer, redirected auth after cancellation,
and cross-type restores with renamed files. Check the UI with TalkBack and
large text. Unit tests exercise the archive routing and handoff deadlines;
they cannot substitute for the Android lifecycle or provider tests.
