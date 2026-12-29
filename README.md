<p align="center"><img src="docs/assets/nuvia.png" width="96" alt="Nuvia Mint Veil"></p>
<h1 align="center">Nuvia</h1>

<p align="center">A thoughtfully designed Android gallery where privacy, personal expression and everyday usability come together. Completely free, open source and offline-first.</p>

<p align="center"><img src="docs/assets/license.svg" alt="GPL-3.0-only"> <img src="docs/assets/android.svg" alt="Android 10+"> <img src="docs/assets/version.svg" alt="1.0.0-rc.2"></p>

<p align="center"><strong><a href="https://github.com/SimpleCraftApp/Nuvia/releases/download/v1.0.0-rc.2/Nuvia-1.0.0-rc.2-arm64-v8a.apk">Download the ARM64 APK from GitHub Releases</a></strong><br>1.0.0-rc.2 · Pre-release · <a href="docs/release-1.0.0-rc.2.md">Release candidate notes</a></p>

## A gallery designed around you.

<p align="center">
  <a href="docs/assets/showcase/01-gallery.webp"><img width="23%" src="docs/assets/showcase/01-gallery.webp" alt="Your memories. Beautifully organized. Photo grid in dark mode"></a>
  <a href="docs/assets/showcase/02-media-viewer.webp"><img width="23%" src="docs/assets/showcase/02-media-viewer.webp" alt="Every detail matters. Still photo in the full-screen viewer"></a>
  <a href="docs/assets/showcase/03-private-vault.webp"><img width="23%" src="docs/assets/showcase/03-private-vault.webp" alt="Private by design. Private Vault pattern unlock"></a>
  <a href="docs/assets/showcase/04-customization.webp"><img width="23%" src="docs/assets/showcase/04-customization.webp" alt="Make it yours. Theme picker with AMOLED black"></a>
</p>
<p align="center">
  <a href="docs/assets/showcase/05-live-text.webp"><img width="23%" src="docs/assets/showcase/05-live-text.webp" alt="Find the words within. Live Text selection on a photograph"></a>
  <a href="docs/assets/showcase/06-duplicate-finder.webp"><img width="23%" src="docs/assets/showcase/06-duplicate-finder.webp" alt="Less clutter. More memories. Exact duplicate groups"></a>
  <a href="docs/assets/showcase/07-encrypted-backup.webp"><img width="23%" src="docs/assets/showcase/07-encrypted-backup.webp" alt="Back up on your terms. Separate Vault and Gallery backups"></a>
  <a href="docs/assets/showcase/08-albums.webp"><img width="23%" src="docs/assets/showcase/08-albums.webp" alt="Made for you. Albums with photographic covers"></a>
</p>

Select any image to see it at full resolution.

## Core features

- **Browse your library.** Organize albums, mark favorites, zoom into photographs, play videos and view animated GIF and WebP files.
- **Read text offline.** Select and copy words in images with bundled Tesseract recognition for English, French, German, Spanish, Portuguese and Indonesian.
- **Find exact duplicates.** Review byte-verified copies, choose what to move to the Recycle Bin and keep a verified original.
- **Protect private media.** Store encrypted copies of selected photos and videos in Private Vault. App Lock and Vault have separate access controls.
- **Back up locally.** Create, verify and restore encrypted Gallery and Private Vault archives separately.
- **Make it yours.** Choose from 16 interface languages, 14 launcher options, custom fonts, accents, navigation layouts and Light, Dark or AMOLED themes.

## Privacy and security

The release has no Internet permission. No account, ads or analytics. Android controls access to shared media. If you choose a document provider, share an image or launch Google Lens, the receiving app may use its own network connection.

A private copy does not remove every existing copy. Verify your backups and store each recovery key or password separately. Restoring a Vault archive requires an initialized, empty Vault with no pending transfers.

[Privacy](PRIVACY.md) · [Report a vulnerability privately](SECURITY.md)

## Installation

1. On an ARM64 device running Android 10 or later, download the APK and `SHA256SUMS` from the same [release](https://github.com/SimpleCraftApp/Nuvia/releases/tag/v1.0.0-rc.2).
2. Compare the checksum with `sha256sum Nuvia-1.0.0-rc.2-arm64-v8a.apk` or PowerShell's `Get-FileHash .\Nuvia-1.0.0-rc.2-arm64-v8a.apk`. Check the [signing certificate](docs/release-1.0.0-rc.2.md).
3. Open the APK. Allow installation for that source if prompted and revoke the allowance afterward. Choose which media Nuvia can access.

**Coming from a development build?** The official certificate is different. Keep your old installation intact and [test encrypted recovery on a second device](docs/migration.md). Clearing app data or uninstalling can destroy access to local Vault contents.

## Architecture

Flutter renders the gallery, settings and navigation. Platform channels connect it to Kotlin activities and Android Views for MediaStore, Media3 playback, authenticated storage and offline OCR. Private Vault uses SQLCipher and Android Keystore. Local Gallery and Vault archives use separate formats.

## Building from source

Use Flutter 3.29.3 with Dart 3.7.2, JDK 17, Android SDK 36, NDK 26.3.11579264 and Python 3.11+. Configure the Android SDK with Flutter and check `flutter doctor`. Use the included Gradle wrapper. Initial dependency and OCR preparation requires network access on the build machine.

```sh
flutter pub get
python tools/prepare_ocr_benchmark.py .dart_tool/nuvia-ocr
flutter gen-l10n --arb-dir lib/l10n --template-arb-file app_en.arb --output-dir lib/l10n/generated --no-synthetic-package --preferred-supported-locales=en
dart format lib/l10n/generated
python tools/verify_localizations.py
flutter analyze
flutter test
flutter build apk --debug
cd android
./gradlew :app:testDebugUnitTest :app:lintDebug :app:lintRelease
```

Use `gradlew.bat` on Windows. Official ARM64 packaging requires the [production signing configuration](docs/production-signing.md). Independent builds need their own signing identity and cannot update official installations. See [build and validation notes](docs/stage-8f.md) and [component notices](THIRD_PARTY_NOTICES.md).

## Roadmap

[Next priorities](ROADMAP.md) include device coverage, accessibility, large libraries and recovery testing. Similar Photos remains disabled while accuracy is evaluated.

## Contributing

Start with the [contribution guide](CONTRIBUTING.md) and [code of conduct](CODE_OF_CONDUCT.md). Use synthetic media in bug reports. Never upload personal albums or backup secrets.

## Licensing and acknowledgments

Nuvia application source © SimpleCraft, licensed under the [GNU GPL version 3 only](LICENSE) (`GPL-3.0-only`). Third-party software, fonts, models and promotional materials retain their own terms. Thank you to the Flutter, AndroidX, Media3, SQLCipher and Tesseract communities.

[Third-party notices and artwork credits](THIRD_PARTY_NOTICES.md) · [Brand guidance](TRADEMARKS.md) · [Changelog](CHANGELOG.md)

## F-Droid metadata

The source tree includes [F-Droid listing metadata](docs/f-droid.md). See [Gallery usability](docs/gallery-usability.md) for the unreleased gallery controls and testing scope. Packaging review is tracked in [request #5131](https://gitlab.com/fdroid/rfp/-/work_items/5131).
