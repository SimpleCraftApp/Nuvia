# Stage 8E.4C offline release validation

Stage 8E.4C removes the integrated Google Drive and OneDrive backup paths. The release build uses source commit `e5824fe`. The prior registration work was cancelled. Local Gallery and Private Vault keep separate encrypted workflows, archive routing, passphrases, recovery keys, verification and history. The archive formats and Vault security code were preserved.

## Privacy boundary

- The merged release manifest and signed binary have no Android `INTERNET` permission. The build rejects that permission on the release manifest when running the backup platform verifier. The debug and profile tooling manifests still declare it for Flutter tooling.
- Media3 contributes `ACCESS_NETWORK_STATE` and `WAKE_LOCK`. These do not grant internet access. The local player remains intact.
- The Android release runtime graph, Flutter package graph, merged manifest and signed DEX showed no Google Play Services authentication SDK, Firebase Analytics, ML Kit, DataTransport or cloud OAuth callback. Profile performance diagnostics remain local. This was a source and packaging audit, plus offline runtime tests. No network packet trace was collected.
- The Android picker reads and writes encrypted documents through the chosen provider. A local destination works offline, while a remote provider may independently fetch or sync the encrypted archive. Nuvia does not clean up a user's existing archive files.
- Google Lens hands eligible public photos to an external app at the user's request. The Sharesheet can hand off selected media or text. Support email and the online policy open external apps. The recipient may transmit data under its own policy. This is separate from Nuvia's network permission.
- The [updated policy](privacy-policy.md) is in the repository. The public Workers deployment source and credentials were unavailable, so the hosted copy was not updated.

## Local evidence

- Flutter analysis and all 81 Flutter tests passed. Verification passed for 15 locales, 412 Flutter messages and 713 Android messages. The static UI scan found zero likely hardcoded literals.
- All 141 Android JVM tests passed. Debug and release lint passed with zero errors, 515 warnings and one hint each. Release vital analysis ran successfully, and its report and lifecycle task were skipped by Gradle.
- Fifteen Android 16 instrumentation tests passed with Wi-Fi and mobile data off on the separate debug regression emulator. Coverage includes NPB1 passphrase and recovery-key restores, legacy NVB1 and NVB2 restores, checks that do not publish, interruption, protected windows and preservation of prior Vault bytes on failed publication.
- The signed v58 release installed over signed v57 without clearing data on a separate Android 16 emulator. Android kept the original first-install record. The existing synthetic gallery loaded and opened a video viewer with Wi-Fi and mobile data off. Existing Vault contents were not independently unlocked and compared on the signed upgrade. Physical ARM64 acceptance and broader signed offline feature checks remain open.

## Signed APK

ARM64 release v58, `com.simplecraft.nuvia`, SDK 29 minimum and 36 target/compile. R8 and resource shrinking remain enabled. The APK is 40,097,630 bytes, down 938,977 bytes (0.895 MiB, about 2.29%) from v57. Signature Scheme v2, the existing v57 testing certificate, 16 KiB ZIP alignment and all seven ARM64 ELF load alignments passed.

SHA-256 `123d0718a77efad8030bbdf221a73a4c96077432fc041f567831d28240552e37`.
