# Stage 8E.2.8 backup security and reliability audit

## Baseline and scope

PR #43 was squash-merged as `f1097ec25b9e4458d5b28b8e55ddb68c503b3e4a`. Its tree matches the tested version 47 head `43284c498fb1fa5398f114f12025095c77a53b2d`. The annotated rollback tag is `stage-8e2-7-1-v47`. The version 47 signed artifact is 70,260,876 bytes with SHA-256 `338a954b7051073aee267ce12921219f7a32ae0c5dd146735af3f871f151b552`.

The audit traced Gallery and Private Vault backup, verification, restore, picker and credential flows, plus both cloud providers. No archive format, key derivation work factor, user data format, dependency or localization was changed. Stage 8E.2.8 is a testing build. Production approval remains blocked by the SDK privacy finding and outstanding Android and provider tests.

## Findings

| Severity | Finding and conditions | Remediation and evidence |
| --- | --- | --- |
| High, open | The bundled ML Kit Text Recognition 16.0.1 SDK conflicts with the requirement for no telemetry. Google documents that ML Kit sends API usage and performance metrics. With the app's Internet permission, the released dependency graph includes the DataTransport CCT backend, job service and alarm receiver. This is SDK-level evidence. Actual transmissions by Nuvia were not captured. | Keep the finding open. Removing the SDK's startup provider does not establish that metrics are disabled when OCR runs. A supported mitigation that preserves offline OCR and passes on-device network verification is required before production. There was no verified mitigation within the backup scope. [Google ML Kit terms and privacy](https://developers.google.com/ml-kit/terms) |
| Medium, fixed | Android Auto Backup was enabled by default, and the legacy and Android 12+ rules explicitly opted `nuvia_preferences.xml` into system backup. This exposed app preferences to Android's automatic cloud or migration transport outside the manual archive flow. The rules did not include Vault media or credentials. | Disabled Android Auto Backup and added explicit credential-protected and device-protected storage exclusions for the older format, Android cloud backup and Android device transfer. The merged release and policy regression check passed. Android transport behavior still needs device verification. Previously created platform backups remain subject to the platform's retention. [Android Auto Backup](https://developer.android.com/identity/data/autobackup) |
| Medium, fixed | A Vault destination was authenticated after creation, but it was compared with the expected manifest only. Reopening a distinct valid archive with the same manifest could mark the requested backup as verified after the provider returned different bytes. | Hash the exact encrypted bytes written and reopened in addition to the existing full archive authentication and manifest comparison. Reject before updating history if either check fails. A synthetic same-manifest substitution test compiled for instrumentation. |
| Medium, fixed | The Cloud download resume loop retried local output I/O failures. A write can append bytes before reporting failure, so a network retry at the previous offset can leave extra bytes in scratch storage. Invalid ranges also used the transient retry path. Final digest comparison at the destination had guarded against reporting the altered copy as verified. | Local write and response framing failures now stop immediately. Genuine interrupted network reads still resume at the last successful write offset. Host tests exercise partial disk writes, invalid ranges and interrupted reads. |
| Medium, fixed | Cancel could arrive after the cloud worker returned but before main-thread delivery. The success path could still navigate into restore or report a transfer complete. | Check cancellation at delivery, then suppress success or the restore handoff when cancellation won. The host rule test passes. A remote upload already committed by a provider can still exist, and an incomplete user-chosen local file can remain. |
| Medium, fixed | Backup and credential screens called a view-level content capture API introduced in Android 11 even though Nuvia supports Android 10. The Android 10 platform does not implement this method, so opening an affected screen could fail. | The always-secure backup and App Lock windows rely on their existing secure flags. Vault explicitly opts out at the activity level through the Android 10 content capture API, independently of the screenshot preference. The shared credential view checks the SDK before using the view API. Five lint errors cleared, and the window-protection instrumentation test compiled. [Android content capture API](https://developer.android.com/reference/android/view/contentcapture/ContentCaptureManager) |
| Low, fixed | The release application had no explicit cleartext transport policy even though it now has Internet permission. | Disallow cleartext through Android's application configuration and verify the merged release flag. Cloud endpoint code already requires HTTPS, validates provider hosts and disables automatic HTTP redirects. |

No critical finding was confirmed by this audit. The High finding is a release blocker.

## Encryption and archive boundaries

- **NVB1.** The header requires the fixed format and cost. A passphrase derives a 256-bit wrapping key using PBKDF2-HMAC-SHA256 with 600,000 iterations and a random salt. AES-GCM wraps a per-archive random content key and authenticates the header. Tink AES-GCM-HKDF Streaming protects the archive body in 256 KiB segments. The reader checks the bounded manifest, parent/cover references, per-item lengths and SHA-256 digests, and the authenticated final marker.
- **NVB2.** A randomly generated 256-bit recovery key replaces the passphrase. A domain-separated HKDF-SHA256 key wraps the per-archive AES key. The recovery-key checksum is for entry validation. AES-GCM and streaming AEAD provide cryptographic authenticity. The Vault PIN remains independent of these archive secrets.
- **NPB1.** The existing versioned header selects PBKDF2-HMAC-SHA256 at the same cost or domain-separated recovery-key HKDF-SHA256. Tink AES-GCM-HKDF authenticates contents in 64 KiB segments. The manifest bounds text fields, row counts and aggregate metadata. It limits restoration to allowed MediaStore paths, image/video types and explicitly supported preference keys. Embedded media is read through exact-length digesting streams.
- The code wipes owned passphrase, derived key and scratch arrays on normal and exceptional exits. JVM, crypto-provider, IME, view and clipboard internals can have transient copies beyond those buffers. Cloud bearer strings are memory-only and cannot be explicitly wiped. A user-initiated recovery-key copy uses a sensitive clipboard entry and timed cleanup, with Android/OEM clipboard and keyboard behavior still requiring verification.
- Different archive kinds use separate entry points and parser checks. A cloud extension or header is a routing hint. Upload requires full local archive authentication before network transfer and identical ciphertext on reread. Cloud download checks the provider revision, the ciphertext digest and the saved bytes, then hands the result to the correct local restore flow for archive authentication. A downloaded file does not by itself prove archive authenticity.

## Vault isolation and recovery

- The merged manifest keeps Vault, Gallery backup and the cloud activity non-exported. The Microsoft callback is the only exported cloud boundary. Its in-memory mailbox requires the certificate-specific redirect, random state, valid deadline and a single matching callback before accepting a code. A process restart drops the pending attempt. Callback extras do not authorize private media access.
- Vault data lives under app-private no-backup storage. The Vault session and App Lock have separate authorization checks. Vault cloud transfer reauthorizes with the enrolled Vault PIN or pattern before inspecting an upload or starting the download. Vault restore returns through the existing Vault authorization and archive-secret workflow. Screen-off and stale callback protections were traced. Secure window, autofill and content capture settings were reviewed, including Vault's existing screenshot preference. OEM recent-app snapshots and settings combinations need runtime checks.
- Vault restore checks the empty and initialized destination, stages ciphertext, verifies each staged object before publication and uses a journal with ownership claims plus the catalog transaction. Recovery uses the catalog to distinguish committed objects from owned, uncommitted objects. A failed or uncertain commit has separate reporting. The source and existing Vault objects are not overwritten.
- Gallery restore first verifies the encrypted archive. Its second read creates owned pending MediaStore rows and reads them back to check their digests before publication. The destination fingerprint must match the selected archive. Collision handling publishes unique names, with existing identical items kept. Cleanup is scoped to app-owned pending rows bearing the active journal marker. Publication can be partial if interrupted between rows, and the Gallery receipt accounts for partial or uncertain changes.
- Local create and cloud save decline a nonempty or unverifiable document instead of truncating it. A provider failure, full disk or process death can leave an incomplete destination file. Reopening and authenticating the saved file is required for a success result. Existing source media are never deleted by backup or restore. Incomplete cloud scratch files contain only ciphertext and are cleaned on a later cloud operation if the process was killed.

## Cloud and local-first review

- Google Drive uses `drive.file` through Google Play services and scopes discovery by the archive-type app property. OneDrive uses delegated `Files.ReadWrite.AppFolder`, PKCE S256 and a short-lived state. Only foreground user actions initiate backup traffic. No account is needed for local operations. No app-owned scheduler, background backup sync, telemetry uploader, proprietary backup backend, persistent provider access token or stored refresh token was found in the audited paths. The ML Kit exception is described above.
- Requests use fixed HTTPS API hosts. OneDrive capability URLs are restricted to provider domains, and OAuth tokens do not follow those requests. Upload offset acknowledgements and download byte ranges are checked. Google SHA-256 metadata is used when supplied. Other upload verification reads the remote bytes. OneDrive cancellation uses best-effort session cleanup. Drive lets incomplete sessions expire. Session resume is scoped to surviving foreground work.
- The release dependency report includes Tink 1.16.0, SQLCipher 4.17.0, Play services Auth 22.0.0 and bundled ML Kit 16.0.1. The merged manifest added no storage permission for this audit. Gallery media access includes Android selected-media support. The transitive manifest includes network-state, wake-lock and fingerprint permissions. The GMS revocation service and transport diagnostics receiver are permission-protected. The wallpaper export is protected by the platform bind permission. No new components were introduced.
- Version 48 shipped optional provider support. Stage 8E.4C removed those integrations. The archive formats remain compatible.

## Host performance

The Android JVM test on the Windows build host wrote and fully authenticated one NPB1 recovery-key archive with a synthetic 1,219,545,556-byte payload. The read pass hashed the decoded bytes and checked their digest. It did not publish real MediaStore media.

| Metric | Dedicated 96 MiB JVM run |
| --- | ---: |
| Encrypted archive on disk | 1,219,843,597 bytes |
| Encrypted write | 2.229 s, 522 MiB/s |
| Authenticated read and digest | 1.190 s, 977 MiB/s |
| Test-thread CPU time, write and read | 2.219 s and 1.172 s |
| Test-thread CPU time divided by wall time, write and read | 99.5% and 98.4% of one thread |
| Peak sampled used JVM heap | 37,857,816 bytes (36.10 MiB) |
| Heap cap | 100,663,296 bytes (96 MiB) |

The full suite also passed the fixture with its default JVM heap settings. Heap sampling every 8 MiB of input does not capture every allocation. The figures exclude process RSS/PSS, Android UI and provider I/O, passphrase derivation, Vault SQLCipher and actual restore writes. They show that this specific archive stream succeeds without retaining a 1.22 GB input in memory. The host timing should not be used to estimate device speed.

Local Vault I/O uses 64 KiB copy buffers and 256 KiB crypto segments. Gallery staging requires temporary destination space up to the restored media payload plus provider overhead. Cloud upload and download each require room for one encrypted archive in cache. Saving a download needs another archive's worth of space at the chosen destination. The cloud upload array is 1.25 MiB and copy and download buffers are 64 KiB. Checks are on worker threads, with throttled foreground progress. Main-thread scheduling, repeated-operation memory, large-catalog use, and low-storage behavior have yet to be measured on Android.

## Validation and outstanding checks

| Verification layer | Result |
| --- | --- |
| Flutter | Analysis passed. All 79 tests passed. There were no Dart source changes. |
| Android host | All 148 JVM tests passed, including wrong secrets, archive corruption, truncation, format isolation, provider interruption fixtures, and the new download and cancellation tests. The separate 96 MiB archive test passed. |
| Localization | 15 locales, 412 Flutter messages and 736 Android messages verified. The UI literal scan found zero likely matches within its static patterns. |
| Platform policy | Merged release flags, four backup activity/export boundaries and legacy/modern extraction rules passed the static regression check. |
| Android lint | Ran and failed on 67 inherited errors versus 72 on the version 47 baseline. Five Android 10 content capture errors were resolved. No new errors were reported. The 459 warnings include seven newer-dependency advisories after refreshing the tool cache. No dependency changed. |
| Android instrumentation | `assembleDebugAndroidTest` passed, including the new Vault exact-copy and backup-window protection tests. Zero instrumented tests executed because no emulator or device was connected. |
| Physical-device and live providers | Zero tests executed. No real accounts, backups or private media were used. |

Before production:

- Run the compiled Vault lifecycle, App Lock, stale callback, exact-copy, restore rollback, secret-handling and independently initialized destination tests on Android. Test screen-off, backgrounding, process death, credential changes, clipboard, autofill, recent-app redaction and OEM device transfer.
- Use disposable data to test selected-media restrictions, revoked permissions, removable storage, insufficient space, nonempty and unavailable destinations, repeated cancel/retry, mixed large photos and video, process death during Gallery publication and Vault commit, and byte-for-byte restored output. Record peak and settled PSS, CPU, UI frame timing and temporary storage with repeated workloads.
- Exercise configured Google and Microsoft accounts with both archive kinds, tenant consent, expired authorization, quota errors, partial responses, remote edits, cancellation at final acknowledgement, and interrupted upload and download. Confirm scope, actual hosts, and recovery without broad permission grants. Test offline manual backups with no provider configured.
- Resolve the ML Kit telemetry blocker and verify network silence outside explicitly initiated operations before revisiting production privacy and Play Data safety disclosures.

The signed version 48 profile APK is ARM64 only. The existing testing certificate SHA-256 is `8d6ca48c0f23c62d35ed3d5471436993471a3cee9536a279192f6ad94e8b8ce4`. APK Signature Scheme v2, package identity, version code, 16 KiB ZIP alignment and all five native ELF libraries were verified. The APK is 70,277,260 bytes (67.02 MiB), up 16,384 bytes from version 47, with SHA-256 `423ed82325bb46a5074b516a66e1df32255d02ed68857014214ec910cb9749b6`. Signature and package metadata permit an in-place update from version 47. An actual installation or data migration was not performed.
