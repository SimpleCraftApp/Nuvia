# Stage 8E.4D.4B security and privacy acceptance

Baseline is merged main at `410329a43870033a373bb9a1379c66cf732b7416`, signed v62, 40,114,014 bytes.

## Capture policy

| Surface | Foreground screenshot and recording policy | Recent-app policy |
| --- | --- | --- |
| Authorized public gallery, albums, viewers, search, Duplicate Finder, ordinary settings | Permitted while authorized. App Lock releases its window requirement when its gate is dismissed. | App Lock preview preference on Android 13+. On Android 10–12, the preference conceals content and secures the window at pause. |
| App Lock or Vault gate, PIN and pattern setup and change, recovery and credential material | Protected at all supported API levels. Security-specific settings and backup windows stay protected. | Protected. |
| Authenticated Vault browsing and viewing, all supported versions | Screenshots and screen recording stay blocked. The settings page explains the restriction. Stored preferences remain intact. | The Vault requests no saved Overview screenshot on API 33+ and retains the secure window on all versions. |

The v62 App Lock gate kept its secure flag after unlock on Android 10–12 when recent-app preview protection was enabled. The Vault gate and activity also maintained separate assumptions about the same window flag. Android 16 recreation retained a decor view after creating a different Activity and Window. A controller attached solely to the decor could address the replaced Window. Capture ownership now binds to the current Activity and Window and rejects old owners after handover.

The first signed candidate permitted authenticated Vault foreground capture when the old preference was Off. On Android 16, the two-second recording correctly showed the opted-out synthetic photo but Overview also displayed that photo, despite the separate saved-snapshot opt-out and pause-time secure flag. This is direct evidence that the available separation is insufficient for this implementation. The final policy protects Vault media on all supported versions and presents an explanatory note instead of an ineffective toggle. The existing encrypted option is retained without migration. [Android Activity API](https://developer.android.com/reference/android/app/Activity#setRecentsScreenshotEnabled(boolean))

## Privacy inventory

| Area | Implementation evidence |
| --- | --- |
| Network and analytics | Release manifest and packaged permissions are checked for the absence of INTERNET. Android dependencies are local media, UI, cryptography, storage, biometric and bundled OCR components. MainActivity creates performance diagnostics for the profile build. |
| Processing | Tesseract language data ships in the APK. Gallery queries, recognition, playback and editing run locally. |
| Backup | Android application backup and data transfer are denied through manifest and exclusion rules. Local document-provider operations are user selected. An external document provider can apply its own storage, sync and privacy policy. |
| Sharing and external intents | Explicit user actions can hand off to the Android Sharesheet, selected providers, Google Lens, a browser, Play Store or an email app. OCR search or share can pass selected text. The private Vault and its database are outside the public share provider. Temporary sanitized share copies use narrow URI grants and cleanup. |
| Credentials and recovery | App Lock and Vault use independent credential domains and authorization. Authentication and recovery UI uses secure surfaces. Vault disables Android content capture and excludes descendants from autofill. Protected controls restrict copying sensitive input. |
| Permissions | Media reads respect full or selected access. Optional Android media-management access and MediaStore consent are handled by the existing confirmation path. |
| Logs | The targeted source audit found no direct production application logging calls in the audited media and credential files. Android and its libraries may emit their own diagnostics. |

Physical-device acceptance must cover Overview and recording behavior, screen-off or rapid switching while private media is on screen, sensor-backed recovery enrollment and invalidation in both domains, and media integrity on the signed upgrade. Emulator results are recorded separately from physical evidence.


## Tested data and known limits

The signed upgrade fixture used a fresh disposable Vault initialized on v62. It contained a nested album, a PNG marked as a Favorite and a Matroska clip. Both encrypted copies were verified during import. After the signed upgrade, the enrolled PIN opened the child album and the Favorite persisted. Explicit exports through the app produced byte-identical SHA-256 values against both synthetic input files. No real files or credentials were used.

On Android 10, the existing thumbnail assertion failed on the decoded width before reaching its center-pixel color check. The provider could exceed the requested edge. Nuvia now downsizes oversized provider results while preserving aspect ratio before encoding. Both the original dimension and color assertions passed with the correction.

Sensor-backed biometric enrollment and key invalidation remain physical-device checks. The local model tests exercise recovery status, biometric policy, expiry and domain isolation. Encrypted recovery and portable archive tests are separate from live biometric verification.

## Validation and signed artifact

- Flutter analysis passed. All 83 Flutter tests and all 143 Android JVM tests passed. Localization validation covered 15 locales, 414 Flutter messages and 725 Android messages.
- Android 16 instrumentation on the first capture-policy candidate ran 43 tests. Forty-two passed and one pristine-install credential test was skipped by its device-state assumption. The final protected policy passed a separate signed Android 16 smoke test. The synthetic photo was absent from the screenshot, screen recording and Overview capture, even when the previous build had stored the Vault capture preference as Off. Returning after Overview and a screen-off cycle showed the Vault PIN gate.
- The final Android 10 policy and archive run passed all nine tests. Debug and release lint reported zero errors, 524 warnings and one hint per variant. Release vital lint completed.
- The signed v62 to v63 upgrade and media digest comparison used the first signed candidate. Installing the final v63 over that candidate retained the same Vault data. The final build reopened and authenticated to the nested album and still showed both media entries and the Favorite. These emulator checks use synthetic files and disposable authentication.
- The final ARM64 release was built from source commit `9470898`. It is 40,118,110 bytes, an increase of 4,096 bytes over v62. SHA-256 is `8b4859040eeef5dcc5041839fe1deb8c37a39e486375175a3dd2d62523fd45bb`. The package is `com.simplecraft.nuvia`, version code 63, min SDK 29 and target SDK 36. The signer matches v62. APK ZIP and all seven native ELF files meet 16 KiB alignment. The packaged manifest has no INTERNET permission. It retains ACCESS_NETWORK_STATE from the playback dependency.
- Physical HyperOS capture, authentic biometric signals, and the remainder of the device lifecycle matrix still require acceptance. The available emulator coverage does not establish Xiaomi Gallery or File Manager behavior.

## Later billing inventory

Stage 8E.5A.2 keeps the signed offline preview free of the billing SDK and INTERNET permission. The separately compiled Play adapter and the SDK's transitive diagnostics and network permissions require a distinct distribution decision. See [Nuvia Pro billing and Play acceptance](stage-8e5a2-play-billing.md) for provisioned transaction data, protected local evidence and remaining Console and privacy validation.
