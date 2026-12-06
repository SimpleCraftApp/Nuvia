# Stage 8E.4A.1 — SimpleCraft Android identity

Version 56 uses `com.simplecraft.nuvia` as both the Android application ID and Kotlin namespace. It builds on PR #50 at `96ad7581`, with minimum SDK 29, compile and target SDK 36, the existing release optimizer and the same local testing certificate.

Android assigns each application ID its own data and Keystore namespace. The new app can coexist with `com.aylinlabs.nuvia` and starts with fresh settings, permissions, App Lock, Vault, and provider authorization. An approved signature does not transfer private application data across package IDs. [Android application ID](https://developer.android.com/build/configure-app-module#set-application-id)

## Move data between installations

1. In legacy Nuvia, create and check an encrypted `.npb` Gallery backup for the desired media, albums, Favorites and portable settings. Create and check a separate `.nvb` backup from Private Vault.
2. Keep both encrypted files and each archive's passphrase or recovery key. Verify that the files are accessible from the new app through Android's document picker.
3. Initialize Private Vault in SimpleCraft Nuvia. Restore `.nvb` while that Vault is empty. Restore `.npb` from Gallery backup & restore and review the verified contents before confirming publication.
4. Verify restored media and albums before removing the legacy app. Reconfigure App Lock, Vault credentials and biometric recovery in the new install.

NPB1 (passphrase or recovery key) and NVB1/NVB2 portable archive identifiers, authenticated headers, key derivation, stream encodings and checks are unchanged. The migration does not copy or decrypt legacy app-private files. The credential and Vault wrapping key alias strings retain their historical `com.aylinlabs.nuvia` prefixes. Android scopes those labels to the calling app, and changing them is independent of portable archive compatibility.

## Register cloud providers

| Provider | Required registration for SimpleCraft Nuvia |
| --- | --- |
| Google Drive | In the existing Google Cloud project, add an Android OAuth client for `com.simplecraft.nuvia` and the SHA-1 of the installed signer. Keep Drive enabled, configure the consent screen and test users, and retain the `drive.file` scope. Set `NUVIA_GOOGLE_DRIVE_CONFIGURED=1` only when the matching Android client exists. |
| Microsoft OneDrive | In the existing Microsoft Entra public-client registration, add the Android platform for `com.simplecraft.nuvia` with the signing certificate's Base64 SHA-1. Register `msauth://com.simplecraft.nuvia/<URI-escaped-signature-hash>`. Keep delegated `Files.ReadWrite.AppFolder` and the supported account types. Set `NUVIA_ONEDRIVE_CLIENT_ID` to the public registration UUID. |

The testing signer's SHA-1 is `47:1A:AE:D4:93:0D:A7:99:C3:E9:BC:F6:79:85:A8:61:39:1D:46:79`. Its Entra signature value is `Rxqu1JMNp5nD6bz2eYWoYTkdRnk=` and its redirect is `msauth://com.simplecraft.nuvia/Rxqu1JMNp5nD6bz2eYWoYTkdRnk%3D`. Register store-delivered APKs with the Play app-signing fingerprint when it differs from the testing or upload key. Retain the old client and redirect registrations while the old package is supported. The testing APK ships with both provider registrations disabled until the new package has configured credentials. [Google Identity authorization](https://developer.android.com/identity/authorization) · [Microsoft mobile redirect setup](https://learn.microsoft.com/en-us/entra/identity-platform/scenario-mobile-app-configuration) · [Play app signing](https://developer.android.com/studio/publish/app-signing)

Both installations use separate authorization state. After registering the new package, authorize with the same provider account and verify visibility of existing encrypted backups. A new Google Cloud project or Entra public client can change the app-specific access to existing files. If needed, download or export the encrypted archive in the legacy installation and restore it locally in SimpleCraft Nuvia. [Drive file scope](https://developers.google.com/workspace/drive/api/guides/api-specific-auth) · [OneDrive app folders](https://learn.microsoft.com/en-us/graph/onedrive-sharepoint-appfolder)

## Identifier audit

- The Gradle namespace and application ID, app/test package directories, Flutter platform channels, custom clipboard tag, Android build checks and instrumentation selectors use the SimpleCraft ID.
- The share provider and Microsoft callback host derive from the application ID in the manifest. `PublicShareCopies` uses the running package's authority. The callback still requires the current package's redirect, a live attempt, matching state and PKCE. The new flow rejects the old callback host.
- Launcher aliases remain package-relative. Private screens and cloud backup entry points retain their existing export restrictions. R8's Tesseract JNI rule names a third-party class and remains in force.
- Remaining legacy strings identify app-local Keystore labels, negative callback tests, migration instructions, or documented old APKs. Third-party license and attribution files were preserved.

## Local validation and release

- Flutter analysis and formatting passed. All 81 Flutter tests and 152 Android JVM tests passed. Localization verification passed for all 15 locales, with 412 Flutter messages and 736 Android messages. The UI literal scan reported zero likely hardcoded literals.
- Two compatibility tests authenticated four synthetic archives created with the legacy v55 codecs. Coverage includes NPB1 using a passphrase and a recovery key, plus NVB1 and NVB2. The tests checked payload bytes, Gallery Favorites and settings, and Vault album membership. Android instrumentation compiled.
- Full debug and release lint reported zero errors and 509 warnings each. Release vital lint, R8 minification, resource shrinking and the merged backup-policy check passed.
- The compiled v55 and v56 manifests have distinct package names, provider authorities and Microsoft redirect hosts. Both have 11 launcher aliases and no shared UID declaration. The release DEX has the five new runtime channel names, and the renamed performance channel is profile-only. The test archive fixtures are excluded from the release APK.
- Signed v56 is 41,036,607 bytes (39.136 MiB), the same size as v55. APK SHA-256 is `db70c637de855639b25bf2f60afbb8a5c37bbfaf7ae7706b72ecedef18cac5be`. Its APK Signature Scheme v2 certificate matches the v55 signer at `8d6ca48c0f23c62d35ed3d5471436993471a3cee9536a279192f6ad94e8b8ce4` (SHA-256). The ZIP alignment check and all seven ARM64 ELF load-alignment checks pass at 16 KiB. Tesseract models, notices and the JNI callback were verified.

## Side-by-side installation

The disposable Google APIs Android 16 emulator supports ARM64 translation. Android Package Manager verified and installed the exact signed ARM64 v55 and v56 APKs. I launched v55 before installing v56, then launched v56 and relaunched v55. The legacy UID, version and first-install record were unchanged.

| Release | App UID on the emulator | Data directory |
| --- | --- | --- |
| v55 legacy | 10216 | `/data/user/0/com.aylinlabs.nuvia` |
| v56 SimpleCraft | 10217 | `/data/user/0/com.simplecraft.nuvia` |

Android also resolved each `msauth` host to its own installed package's callback activity. These checks exercise routing without contacting Google or Microsoft. Provider sign-in and cloud archive visibility require the new registrations described above.

The emulator did not expose an ADB transport. The installation and launch test used its local serial console. Android's instrumentation launcher could not load ART's `libnativeloader.so` from that console's mount namespace, which Android restricted. The test APK installed and the instrumentation suite compiled. No Android instrumentation cases executed.
