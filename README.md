# Nuvia

**A modern, privacy-focused Android gallery built for simplicity, performance and control.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Android](https://img.shields.io/badge/Android-10%2B-3DDC84)
![Flutter](https://img.shields.io/badge/Flutter-02569B?logo=flutter&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Status](https://img.shields.io/badge/Status-Active_Development-blue)
![GitHub stars](https://img.shields.io/github/stars/aylinlabs/Nuvia)
![GitHub issues](https://img.shields.io/github/issues/aylinlabs/Nuvia)

Nuvia is a native-integrated Android gallery designed to deliver an intuitive, refined and responsive media experience. It combines Flutter's flexible interface with native Kotlin media processing, Android MediaStore and Media3 playback.

Built around simplicity, personalization and privacy, Nuvia aims to give users greater control over their digital memories without unnecessary complexity.

## Features

### Gallery & Organization

- Automatic photo and video discovery through Android MediaStore.
- Device album detection with covers and media counts.
- Adaptive photo grid with pinch-to-resize interaction.
- Adjustable grid density from two to five columns.
- Timeline grouping by day, month or year.
- Sorting by capture date, date added, filename and file size.
- Ascending and descending sorting.
- Offline media search.
- Media type, date range and folder filters.
- Dedicated Favorites collection.
- Persistent browsing preferences and scroll position.
- Paginated media loading.

### Media Management

- Long-press multi-selection.
- Individual and range selection.
- Date-group selection.
- Select all matching media.
- Album-level selection.
- Native Android sharing.
- Batch photo and video sharing.
- System-supported trash and deletion.
- Android-mediated confirmation for applicable destructive operations.
- Media identity and permission verification.

### Advanced Photo Viewer

- Immersive edge-to-edge viewing.
- High-resolution image rendering.
- Progressive image detail refinement.
- Region-based JPEG and PNG decoding where supported.
- Pinch-to-zoom.
- Touch-focused double-tap zoom.
- Edge-aware image panning.
- Horizontal navigation between media.
- EXIF orientation correction.
- Adjacent-media preview loading.
- Animated GIF and WebP support where available.
- Device-supported RAW previews and modern image formats.
- Original aspect-ratio preservation.
- Memory-conscious image decoding.

### Advanced Video Player

Powered by AndroidX Media3 ExoPlayer.

- Original-source video playback without application-side transcoding.
- Hardware-decoder preference.
- Responsive playback controls and seeking.
- Ten-second double-tap rewind and fast-forward.
- Adjustable playback speed from 0.5× to 2×.
- Mute and unmute.
- Fit and crop display modes.
- Embedded subtitle selection.
- Audio track selection.
- Automatic control hiding.
- Playback-position restoration.
- Lifecycle-aware player management.
- Device-supported H.264, HEVC, VP9 and AV1 playback.
- Device-dependent 10-bit and HDR presentation.

Actual codec, profile, resolution and HDR support depends on Android, the device's decoder capabilities and display hardware.

### Media Information

- Filename, format and MIME type.
- File size and resolution.
- Capture and modification dates.
- Camera and lens information.
- ISO, aperture and shutter speed.
- Focal length and available EXIF properties.
- Video duration and codec information.
- Available bitrate and frame-rate information.
- Audio stream properties.
- HDR metadata indicators.
- Permission-controlled photo GPS metadata.
- Copyable information fields.
- Dedicated media-details bottom sheet.

Metadata availability varies by file format, device and Android permissions.

### Appearance & Personalization

- Refined, media-focused interface.
- Manrope typography.
- Light theme.
- Dark theme.
- AMOLED theme.
- System theme synchronization.
- Optional device accent colors.
- Reduced-motion support.
- Persistent appearance preferences.
- Consistent Flutter and native viewer styling.

### Performance & Android Integration

- Native Kotlin media-processing architecture.
- Bounded media pagination.
- Memory-limited thumbnail caching.
- Asynchronous media decoding.
- Cancellation of obsolete rendering requests.
- Prioritized foreground media rendering.
- Optimized adjacent-media preloading.
- Lifecycle-aware resource management.
- Smooth viewer transitions.
- Android system-back integration.
- Predictive Back support where available.
- Scoped-storage compatibility.
- Android selected-photo access support.

## Privacy

Nuvia is designed around local-first media management.

- Media discovery and processing take place on the device.
- Core gallery functionality does not require an online account.
- Android media permissions are respected.
- Ordinary media is accessed through Android's supported storage APIs.
- Location metadata is accessed only when available and authorized.
- Media-management operations follow applicable Android consent requirements.

An encrypted Private Vault and independent application authentication are planned as part of the upcoming privacy and security development phase.

These features are not yet available in the current build.

## Development Roadmap

### Foundation

- [x] Stage 0 — Flutter and native Android project foundation
- [x] Stage 1 — Premium interface and appearance system
- [x] Stage 2 — Native MediaStore discovery and gallery engine
- [x] Stage 2C — Immersive media navigation

### Gallery & Media Management

- [x] Stage 3A — Sorting, timeline grouping and adaptive grid
- [x] Stage 3B — Search, filters and Favorites
- [x] Stage 3C — Multi-selection and media management

### Advanced Media Experience

- [x] Stage 4A — High-resolution photo viewer
- [x] Stage 4B — Advanced Media3 video playback
- [x] Stage 4C — Media metadata and information
- [x] Stage 4D — Viewer optimization and interaction refinement

### Privacy & Security

- [ ] Stage 5A — Privacy settings and independent PIN/pattern authentication
- [ ] Stage 5B — Authenticated encryption and secure key management
- [ ] Stage 5C — Private gallery, encrypted albums and secure import/export
- [ ] Stage 5D — Independent Nuvia App Lock
- [ ] Stage 5E — Optional biometrics, encrypted backup and recovery
- [ ] Stage 5F — Security hardening and comprehensive validation

Planned privacy capabilities include:

- Configurable Private Vault entrance.
- Compact private folder entry.
- Optional hidden swipe-down gesture.
- Independent PIN and pattern credentials.
- Encrypted photo and video storage.
- Encrypted album names, thumbnails and metadata.
- Custom private albums and nested organization.
- Original-quality media import and export.
- Configurable automatic locking.
- Screenshot and recent-app privacy controls.
- Independent application-level App Lock.
- Encrypted backup and recovery.

Nuvia's planned authentication features will operate exclusively within its own application sandbox, independently of Android and manufacturer-specific App Lock implementations.

### Media Editing

- [ ] Stage 6 — Photo editing and media utilities
- [ ] Image cropping and rotation
- [ ] Image adjustments
- [ ] Video trimming
- [ ] Original-preserving export workflows

### Advanced Personalization

- [ ] Stage 7 — Extended customization
- [ ] Font selection
- [ ] Additional typography options
- [ ] Expanded theme customization
- [ ] Advanced appearance preferences

### Release Preparation

- [ ] Stage 8 — Production readiness
- [ ] Comprehensive performance profiling
- [ ] Battery and memory optimization
- [ ] Security and privacy review
- [ ] Outstanding media-pipeline reliability investigation
- [ ] Expanded Android device compatibility testing
- [ ] Accessibility improvements
- [ ] Final application branding
- [ ] Release signing
- [ ] Stable public release

The roadmap represents the intended development direction and may evolve as implementation and device testing progress.

## Technology Stack

| Component | Technology |
|---|---|
| User interface | Flutter |
| Application language | Dart |
| Native Android integration | Kotlin |
| Media discovery | Android MediaStore |
| Video playback | AndroidX Media3 / ExoPlayer |
| Image rendering | Android ImageDecoder / BitmapRegionDecoder |
| Image metadata | AndroidX ExifInterface |
| Video metadata | Android MediaExtractor / MediaMetadataRetriever |
| Local Favorites storage | SQLite |
| Typography | Manrope |
| Build system | Gradle |
| Continuous integration | GitHub Actions |
| Minimum Android version | Android 10 — API 29 |

## Architecture

Nuvia uses a hybrid Flutter and native Android architecture.

```text
Nuvia
├── Flutter UI
│   ├── Photos
│   ├── Albums
│   ├── Settings
│   ├── Search and Filters
│   └── Appearance and Preferences
│
├── Native Kotlin Layer
│   ├── MediaStore Repository
│   ├── Permission Management
│   ├── Thumbnail Pipeline
│   ├── Image Decoder
│   ├── Media3 Video Player
│   ├── Media Metadata
│   └── Media Management
│
└── Android Platform
    ├── Scoped Storage
    ├── MediaStore
    ├── MediaCodec
    └── System Navigation
```

Flutter provides the application interface, while native Android components handle media discovery, rendering, playback and platform-specific operations.

## Download

Nuvia is currently under active development.

Development APKs are available through [GitHub Actions](https://github.com/aylinlabs/Nuvia/actions).

1. Open a successful Android workflow run.
2. Download the available APK artifact.
3. Extract the downloaded ZIP archive.
4. Install `app-debug.apk` on a compatible Android device.

Workflow artifacts are retained for a limited period.

Debug builds are intended for development and testing. Builds signed with different debug keys may not support in-place updates.

A stable production release is planned after the core development roadmap and security validation are completed.

## Build from Source

### Requirements

- Flutter SDK compatible with the repository's pinned toolchain.
- Java Development Kit 17.
- Android SDK.
- Git.

### Clone the repository

```bash
git clone https://github.com/aylinlabs/Nuvia.git
cd Nuvia
```

### Install dependencies

```bash
flutter pub get --enforce-lockfile
```

### Run validation

```bash
dart format --output=none --set-exit-if-changed lib test
flutter analyze
flutter test
```

### Build the Android APK

```bash
flutter build apk --debug
```

The generated APK is available at:

```text
build/app/outputs/flutter-apk/app-debug.apk
```

## Continuous Integration

Nuvia uses GitHub Actions to validate application changes.

The development pipeline includes:

- Dependency resolution.
- Dart formatting checks.
- Flutter static analysis.
- Flutter automated tests.
- Kotlin unit tests.
- Android instrumentation tests in applicable workflows.
- Android APK compilation.
- APK artifact generation.

See the [Actions page](https://github.com/aylinlabs/Nuvia/actions) for current build and validation results.

## Development Status

Nuvia is currently a development-stage application.

Although the core gallery and advanced media-viewing features are implemented, broader physical-device testing, security validation and production release preparation are ongoing.

An outstanding media-pipeline reliability investigation is documented in [PR #9](https://github.com/aylinlabs/Nuvia/pull/9). The cause of the reported system-app crashes has not been confirmed.

Development builds should not be relied upon as the sole storage location for important media.

## Feedback & Contributions

Bug reports, feature suggestions and constructive feedback are welcome.

When reporting an issue, please include:

- Device model.
- Android version.
- Nuvia build version or commit.
- Steps to reproduce.
- Expected and actual behavior.
- Relevant, privacy-redacted diagnostic logs where available.

Submit reports through [GitHub Issues](https://github.com/aylinlabs/Nuvia/issues).

## Acknowledgments

Nuvia is built using Flutter, Kotlin, Android Jetpack, Media3 and other technologies from the Android development ecosystem.

Manrope is distributed under the SIL Open Font License.

---

**Nuvia — Your memories. Your space. Your control.**

Developed by [AylinLabs](https://github.com/aylinlabs).
