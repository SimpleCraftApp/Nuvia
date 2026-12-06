# Stage 8E.4A — Android 16 release compatibility

## Scope and baseline

Main `5b5cb07f` includes PR #49 and has the same tree as the tested v54 source `c6becfde` (`7afb7b746ced41ef15245b5db0fa857281cc12bc`). The signed ARM64 v54 baseline is 41,052,991 bytes (39.15 MiB), with min SDK 29, target SDK 35 and compile SDK 35. The testing certificate SHA-256 is `8d6ca48c0f23c62d35ed3d5471436993471a3cee9536a279192f6ad94e8b8ce4`.

Stage 8E.3A identified the release lint backlog, inherited R8 rules and platform risks. Stage 8E.3B addressed viewer resource ownership and API 29 gates. Stage 8E.3C addressed large-library scans and query costs. The API 36 update preserves those changes. Android 16 enforces edge-to-edge and routes Back through predictive navigation callbacks. Google Play lists API 36 for new apps and updates beginning August 31, 2026. [Android 16 changes](https://developer.android.com/about/versions/16/behavior-changes-16) · [Google Play target requirements](https://developer.android.com/google/play/requirements/target-sdk)

## Source changes

- Compile and target SDK 36 with min SDK 29. AGP 8.10.1 supports API 36 and requires Gradle 8.11.1. The wrapper pins its distribution checksum. Flutter, Kotlin, and the runtime dependency versions are preserved. [AGP compatibility](https://developer.android.com/build/releases/agp-8-10-0-release-notes)
- Vault and App Lock Settings register lifecycle-bound AndroidX Back callbacks. Existing App Lock gate priority, confirmation cancellation, protected session revocation, `FLAG_SECURE`, capture and autofill protections, and backup interruption paths are preserved. The Flutter host and transient overlays continue to use their own Back registration. The protected Vault setup test checks the dispatcher path and asserts that the window remains secure while finishing.
- The media viewer uses compatible insets and system-bar controllers. Playback controls and volume/brightness overlays respect stable bar and display-cutout bounds when fullscreen controls return. Vault restores the visible bars when leaving the viewer. Protected surfaces use the larger of the navigation inset and keyboard inset so the keyboard does not cover bottom content. Native theme bar colors use the legacy setters only below API 35.
- Android-version guards explicitly protect granular media and selected-media permissions. Media type filtering uses one permission snapshot. Android 16 can preselect app-owned media in the limited-access chooser. A selected grant remains limited, and `MANAGE_MEDIA` remains optional special access through system Settings. Existing consent flows apply when Android requires them. [Shared-media access](https://developer.android.com/training/data-storage/shared/media)
- Local Media3 opt-ins cover the public viewer implementation, Vault viewer and authenticated DataSource. They do not mark unrelated navigation or diagnostics as Media3 callers. Native hardware volume observations follow the public Window callback after normal dispatch. Vault import reads public EXIF tags and retains original capture time, timezone and fractional seconds, with regression coverage for invalid dates. Toasts use the supported duration constant. The manifest lint exception is scoped to the single documented `MANAGE_MEDIA` declaration.

## Release and dependency review

- R8 full mode is the AGP default. Release minification and resource shrinking are explicit. The shipped Java/Kotlin library versions, Flutter platform registration, SQLCipher, Tink, Media3, Tesseract and the narrow OCR JNI Keep rule are preserved. The merged rules still include Flutter registration, Media3 reflective factories and the SQLCipher consumer rules. R8 emits configuration, mapping, seeds, usage and resource reports. Keep-rule changes for JNI and reflection require a minified device test. Gradle still reports the inherited missing optional Flutter `proguard-rules.pro` file. The actual app rule in `ocr-jni.pro` is applied.
- App Bundle language splitting is disabled so switching to any of the 15 supported languages remains available offline. The APK already ships as one multilingual artifact. Debug fixtures, source audits and benchmark tools remain outside the release payload.
- The existing `33.7.2-android` Guava constraint covers the reviewed deserialization advisory. The OSV Maven version query returned no matches for the ten checked coordinates (Biometric, Window, Tink, SQLCipher, AndroidX SQLite, both direct Media3 modules, ExifInterface, Play Services Auth and Guava). This is a point-in-time dependency check. Vendored native libraries and all transitive code require separate advisory coverage. [Guava advisory](https://github.com/google/guava/security/advisories/GHSA-xxph-c9ww-hj94)

## Validation and lint triage

- Flutter analyze passed. All 81 Flutter tests and 150 Android JVM tests passed. The generated localization check verified 15 locales, 412 Flutter messages and 736 Android messages. The format gate passed for all 60 handwritten Dart sources. The broad dry run flagged 15 generated localization files, which retain the generator's output. Android instrumentation compiled and was not executed.
- Full debug lint moved from **53 errors / 438 warnings** to **0 errors / 518 warnings / 1 hint**. The new lint version reports 86 `UseKtx`, eight dependency update suggestions and one AGP update suggestion. No lint baseline or global suppression was added. The release build runs `lintVitalRelease` separately.
- `InlinedApi` went from 11 warnings to zero. In addition to media grants, the migration gates synchronous launcher alias writes, original-format MediaStore requests, extractor color-key fallback and playback unlock haptics by API level. Vault completion notices use the accessibility timeout API directly at min SDK 29.
- Remaining typography and resource findings are dominated by 309 localized ellipsis notices and 43 static unused-resource findings. These warrant localization and resource reachability review before removal. Keep the 10 API-qualified manifest attributes for per-app locales and Back on newer devices. Most other flags are layout, accessibility or maintenance follow-ups: programmatic view constructors, plural selection, RTL alignment, draw/layout allocations, drawable compatibility, space queries and locale naming. For hardware-backed widgets and physically positioned media controls, validate the behavior on device before acting on a mechanical lint suggestion.
- The App Lock singleton stores `applicationContext`. The startup recorder commits its editor through `persist`. Public backup records history from the worker after archive creation, so the synchronous write avoids moving that operation behind the completion screen. The platform EXIF reader in the zoom decoder stays in place pending equivalent large-file and format validation.

## Signed ARM64 release comparison

Version 55 (`1.0.0`) is **41,036,607 bytes (39.136 MiB)**, 16,384 bytes smaller than v54. Package `com.aylinlabs.nuvia`, min SDK 29, target/compile SDK 36. The single APK Signature Scheme v2 signer matches v54. `zipalign -c -P 16 4` passed and all seven ELF files have `PT_LOAD` alignment of at least 16 KiB. APK SHA-256 is `a9bf36512b3eaf25769f5d96e4f62e78a4b247c4b02209eae9010a800716be11`.

ZIP entry sizes exclude the container headers, alignment padding and APK signing block. This is a download/package comparison. Installed storage and post-OCR model extraction were not measured.

| Component | Entries, v54 / v55 | Stored bytes, v54 | Stored bytes, v55 | Delta | Raw bytes, v54 / v55 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Android resources and manifest | 611 / 611 | 1,981,191 | 1,981,186 | -5 | 2,115,023 / 2,115,023 |
| DEX | 1 / 1 | 3,227,576 | 3,209,828 | -17,748 | 3,227,576 / 3,209,828 |
| Flutter fonts | 7 / 7 | 1,437,992 | 1,437,992 | +0 | 3,361,820 / 3,361,820 |
| Native libraries | 7 / 7 | 27,947,800 | 27,947,800 | +0 | 27,947,800 / 27,947,800 |
| Notices and other entries | 61 / 61 | 18,082 | 18,086 | +4 | 47,089 / 47,095 |
| OCR assets | 12 / 12 | 6,182,331 | 6,182,331 | +0 | 12,228,397 / 12,228,397 |
| Other Flutter assets | 15 / 15 | 103,909 | 103,909 | +0 | 151,078 / 151,078 |

All seven ARM64 libraries, including Dart AOT, are byte-identical to v54. The six Tesseract model files (`eng`, `deu`, `fra`, `spa`, `por`, `ind`) and their six notices are byte-identical. The package retains the JNI callback and has no ML Kit or DataTransport entries. No direct socket-client imports were detected in the four OCR libraries. There was no runtime network capture in this stage. The local release dependency report resolved the ARM64 Flutter runtime. The separately listed ARMv7 and x86-64 Flutter engines are uncached and outside the verified ARM64 package.

The build copy was checked against all 578 tracked build and test inputs. R8 and resource shrinking ran, and full release lint reported zero errors and 509 warnings. The separately invoked release vital lint passed.

## Device validation

No device or emulator was available for this build. Run these checks on a test device with synthetic media and a disposable Vault. For upgrade coverage, install v54, create test data and then update in place with the signed v55 APK.

| Configuration | Check |
| --- | --- |
| API 29, three-button navigation | Vault and App Lock setup, Back, keyboard, protected dialog transitions and legacy media consent with cancellation. Confirm files remain unchanged when consent is denied. |
| API 35 and 36, gestures and three buttons | Verify status and navigation contrast, keyboard insets and cutouts in both orientations, including when fullscreen bars reappear. Open and dismiss transient menus. Begin, cancel and complete a Back gesture from the viewer and Vault, checking that protected content never appears in recents or behind authentication. Recheck with reduced motion. |
| API 36 large screen or foldable | Resize while the viewer, keyboard and protected dialogs are open. Ensure layout stays within the visible pane and playback orientation options match the activity window. |
| API 36 limited media | Start with photos only, videos only and selected rows. Include one app-owned edit, deselect it, revoke access in Settings and resume. Verify gallery, albums and thumbnails reflect the new grant. Cancel and approve trash or restore requests. |
| Minified release on API 29 and 36 | Run App Lock, encrypted backup and restore, Gallery and Vault image and Media3 playback, Duplicate Finder and Tesseract Live Text in airplane mode. Verify restored counts and preserve the prior data and credential formats. |
| API 36 on a 16 KB page-size device | Confirm `adb shell getconf PAGE_SIZE` returns `16384`, then open and exercise Vault, OCR and the native viewer. ZIP and ELF checks establish packaging alignment. Runtime checks cover native library initialization. |
