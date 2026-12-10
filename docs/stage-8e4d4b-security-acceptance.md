# Stage 8E.4D.4B security and privacy acceptance

Baseline is merged main at `410329a43870033a373bb9a1379c66cf732b7416`, signed v62, 40,114,014 bytes.

## Capture policy

| Surface | Foreground screenshot and recording policy | Recent-app policy |
| --- | --- | --- |
| Authorized public gallery, albums, viewers, search, Duplicate Finder, ordinary settings | Permitted while authorized. App Lock releases its window requirement when its gate is dismissed. | App Lock preview preference on Android 13+. On Android 10–12, the preference conceals content and secures the window at pause. |
| App Lock or Vault gate, PIN and pattern setup and change, recovery and credential material | Protected at all supported API levels. Security-specific settings and backup windows stay protected. | Protected. |
| Authenticated Vault browsing and viewing on Android 13+ | Protected by default. The Vault preference permits capture after the authenticated gallery is ready. Sensitive inline panels hold their own protection until dismissal. | Vault disables Overview captures independently. It also secures its window before pause and revocation. |
| Vault on Android 10–12 | Protected. Settings show an explanatory note in place of the toggle. The persisted preference applies again on supporting versions. | The secure window protects both capture paths. |

The v62 App Lock gate kept its secure flag after unlock on Android 10–12 when recent-app preview protection was enabled. The Vault gate and activity also maintained separate assumptions about the same window flag. `CaptureProtection` tracks each requirement per window and preserves a flag already present when the first requirement is added. Vault opts out only after its authenticated gallery is ready and reasserts protection before moving to a locked, background, or sensitive state. Inline panel instances have their own ownership. The Vault settings explanation covers copying private media outside encrypted storage through either capture path.

The Android Overview API is available from API 33 and applies only to the activity snapshot in Overview. Screenshot and recording authorization still comes from the foreground window policy. [Android Activity API](https://developer.android.com/reference/android/app/Activity#setRecentsScreenshotEnabled(boolean))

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
