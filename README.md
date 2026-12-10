# Nuvia

Nuvia is a local-first Android gallery for browsing, organizing and viewing photos and videos. A Flutter interface brings together Photos, Albums and Settings, while native Kotlin handles Android media access, image rendering and playback.

[![Android CI](https://github.com/SimpleCraftApp/Nuvia/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/SimpleCraftApp/Nuvia/actions/workflows/android.yml)

**Requires Android 10 or later (API 29).** Nuvia is in active development and offers signed development APKs for device testing.

## Offline use and privacy

Gallery, Private Vault, Live Text and encrypted backup work offline. The Android document picker lets you choose where an encrypted archive is saved or opened. Google Lens, sharing, support email and the online Privacy Policy open external apps at your request. See [Nuvia’s privacy policy](docs/privacy-policy.md).

## Features

### Gallery and organization

- Discover accessible photos, videos and device albums through Android MediaStore. Albums show covers and media counts.
- Adjust the photo grid from two to five columns as screen width allows, or pinch to change density. Group date-sorted timelines by day, month or year.
- Sort in either direction by capture date, date added, filename or file size. Capture-date sorting uses date added for items without a valid capture time.
- Search filenames, media titles and album names offline. Filter by media type, including GIF and WebP, date range or folder. Save items to a local Favorites collection.
- Gallery and appearance preferences persist. The gallery preserves browsing context during tab switches, viewer visits and routine refreshes within the current session.

### Media management

- Long-press to select items individually, select a range within the loaded window, select a date group, or select all matching items in the active filter or album.
- Share authorized photos and videos through the Android Sharesheet, up to 100 items per action.
- Move items to Android’s system trash on Android 11 or later, or confirm permanent deletion. Trash and deletion accept up to 2,000 items per action and use Android’s consent flow where required.

### Photo and video viewer

- Open media from the gallery with a cached preview when available. Swipe between adjacent photos and videos in the active album, search or filter, and return with Android system Back. Predictive Back is enabled on supported versions.
- Pinch or double-tap to zoom photos and pan while zoomed. The viewer refines visible detail using JPEG and PNG region decoding where supported. Android supplies decoding for supported animated images and thumbnails for some RAW files.
- Play videos through Media3, which opens their content URIs directly and prefers hardware decoders. Use scrubbing, 10-second double-tap seeking, playback speeds from 0.5× to 2×, mute, fit or crop, and supported embedded audio and subtitle tracks. The viewer restores the current clip’s position after recreation and resumes paused.
- Open the media details sheet to inspect and copy available file properties, photo EXIF, and video and audio stream information. Codec and HDR playback depend on Android and device capabilities. An HDR metadata label describes the file’s signaling.

### Appearance

Choose the system, light, dark or AMOLED theme, with Manrope typography, an optional device accent on supported Android versions and reduced-motion controls.

## Privacy and Android access

Gallery discovery, search, playback and metadata inspection run on the device. Favorites store media references in a local SQLite database without copying the original files. Nuvia uses Android’s scoped-storage APIs and supports selected-media access on Android 14 and later.

Photo coordinates appear only when the file contains GPS data and Android permits access. The media details sheet offers a separate opt-in for photo location permission. Private Vault supports a separate Nuvia PIN or pattern, a configurable entry, and an authenticated private gallery. See the [Stage 5A security design](docs/stage-5a-security.md) for credential handling and limitations. The [native storage engine](docs/stage-5b-vault-storage.md) supports encrypted objects and metadata. [Private Photos and Albums](docs/stage-5c-private-gallery.md) support verified local import and export, nested albums, and authenticated image and video viewing. Vault imports leave the original in place. The [security and data-loss review](docs/stage-5f-security-audit.md) documents backup limits, recovery behavior and device checks.

App Lock and Private Vault each support their own optional strong biometric unlock and PIN or pattern fallback. From Settings → Private Vault → Backups and device transfer, create a passphrase-protected backup, verify a saved file, or restore into an empty vault on another device. Keep the recovery passphrase separately. [Biometrics, encrypted backup and recovery](docs/stage-5e-biometrics-backup-recovery.md)

## Download a debug build

1. Sign in to GitHub and open a successful run of the [Android workflow](https://github.com/SimpleCraftApp/Nuvia/actions/workflows/android.yml?query=branch%3Amain).
2. Download the `nuvia-development-…` artifact.
3. Extract the ZIP and install `nuvia-development.apk` on a compatible device.

GitHub Actions retains artifacts for 14 days. See the [development signing guide](docs/development-signing.md) for one-time setup and migration from older APKs.

## Develop Nuvia

Flutter owns the interface, settings and gallery state. A platform channel connects it to Kotlin for MediaStore queries, thumbnail loading, permissions and media actions. The native viewer uses Android ImageDecoder and BitmapRegionDecoder for photos, Media3 for video playback, ExifInterface for photo metadata, and Android MediaExtractor and MediaMetadataRetriever for video metadata. Gallery pages and preview caches are bounded, and the viewer cancels obsolete decode requests.

### Toolchain

Use Git, Flutter 3.29.3, JDK 17, and a configured Android SDK with Platform 35 and Platform Tools. Gradle uses the checked-in wrapper.

| Component | Version or setting |
| --- | --- |
| Flutter / bundled Dart | 3.29.3 / 3.7.2 |
| Gradle / Android Gradle Plugin | 8.11.1 / 8.10.1 |
| Kotlin Android plugin / Java and Kotlin bytecode target | 2.1.21 / JVM 11 |
| Android SDK | Minimum 29, compile and target 36 |
| Android NDK | 26.3.11579264 with the pinned Flutter SDK |
| Vault streaming encryption | Tink Android 1.16.0, AES-256-GCM-HKDF |
| Encrypted catalog / biometric prompt | SQLCipher Android 4.17.0 / AndroidX Biometric 1.1.0 |
| Application ID | `com.simplecraft.nuvia` |
| AndroidX Media3 / ExifInterface | 1.9.4 / 1.4.2 |
| Direct hosted Dart packages | `cupertino_icons` 1.0.8, `flutter_lints` 5.0.0 (development) |

See the [Android build configuration](android/app/build.gradle.kts), [Gradle plugin versions](android/settings.gradle.kts) and [Dart dependency lockfile](pubspec.lock).

The SimpleCraft package installs alongside the legacy Nuvia package. To move
data between the two installations, use the matching encrypted Gallery or
Private Vault backup and restore flow. See the [identity migration guide](docs/stage-8e4a1-simplecraft-identity.md).

### Build and validate

```bash
git clone https://github.com/SimpleCraftApp/Nuvia.git
cd Nuvia
flutter pub get --enforce-lockfile
dart format --output=none --set-exit-if-changed lib test
flutter analyze
flutter test
flutter build apk --debug
```

The APK is written to `build/app/outputs/flutter-apk/app-debug.apk`.

After the debug build, run the native tests from the repository root. The instrumentation tests require a connected Android device or emulator. CI runs instrumentation on Android 15 (API 35) and Android 16 (API 36) emulators.

```bash
./android/gradlew -p android :app:testDebugUnitTest
./android/gradlew -p android :app:connectedDebugAndroidTest
```

On Windows PowerShell, use `.\android\gradlew.bat` in place of `./android/gradlew`. The [Android workflow](.github/workflows/android.yml) runs these checks and publishes a signed development APK from `main`.

## Roadmap

### Implemented milestones

| Stage | Scope |
| --- | --- |
| 0 | Flutter and native Android foundation |
| 1 | Interface and appearance system |
| 2 | Native MediaStore discovery and gallery engine |
| 2C | Immersive media navigation |
| 3A | Sorting, timeline grouping and adaptive grid |
| 3B | Search, filters and Favorites |
| 3C | Multi-selection and Android media management |
| 4A | High-resolution photo viewer |
| 4B | Media3 video playback |
| 4C | Media metadata and details |
| 4D | Viewer transitions, paging and resource management |
| 5A | Privacy settings, configurable Vault entry and independent authentication |
| 5B | Session-authorized encrypted storage, integrity verification and transaction recovery |
| 5C | Encrypted private gallery, nested albums, verified media transfers and private playback |
| 5D | Independent App Lock and screen privacy controls |
| 5E | Optional strong biometrics, portable encrypted vault backups and empty-vault restoration |

### Planned work

- **5F** — Security hardening and validation.
- **6** — Photo editing, video trimming and original-preserving export workflows.
- **7** — More typography, theme and appearance options.
- **8** — Wider device, accessibility, performance and reliability testing, final branding, release signing and a stable release.

Roadmap scope may evolve with implementation and physical-device testing.

## Feedback

For support or privacy inquiries, email [SimpleCraft support](mailto:simplecraftsupport@gmail.com). Read the [Nuvia Privacy Policy](https://simplecraft.simplecraftsupport.workers.dev/nuvia/privacy/).

When reporting an issue, include your device model, Android version, Nuvia build or commit, steps to reproduce, and the expected and actual behavior. Include relevant diagnostic logs with personal details removed when available. [GitHub Issues](https://github.com/SimpleCraftApp/Nuvia/issues)

Published by [SimpleCraft](https://github.com/SimpleCraftApp). Manrope is distributed under the [SIL Open Font License 1.1](assets/fonts/OFL.txt).

## Production submission

- [ ] After monetization is implemented and before production submission, complete the mandatory final review of the published Privacy Policy and the Google Play Data safety declaration. Reconcile both with the production build's actual data practices, including monetization SDKs, and publish any required updates before submitting.
