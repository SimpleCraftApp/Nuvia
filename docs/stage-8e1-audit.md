# Stage 8E.1 codebase and package audit

The baseline is merged `main` at `2a40dbf3`, with the same changes as the physically validated ARM64 profile APK from `aa2cac36` (version 25). The APK was measured directly. Source counts exclude build output and include generated localization Dart. Tests are separate from main source.

| Baseline source inventory | Files | Bytes | Lines |
| --- | ---: | ---: | ---: |
| Dart under `lib` | 55 | 1,175,961 | 38,458 |
| Generated Dart within that total | 15 | 781,709 | 26,313 |
| Kotlin under Android `main` | 95 | 989,692 | 21,253 |
| Android resource source files | 166 | 3,180,618 | |
| Flutter asset source files | 15 | 1,757,358 | |
| Flutter tests | 15 | 113,161 | 3,214 |
| Android JVM tests | 30 | 86,422 | 1,839 |
| Android instrumentation tests | 25 | 233,600 | 4,354 |

Android resource sources include 7 animations, 40 drawables, 3 layouts, 12 mipmap files, 99 values files and 5 other XML files. The packaged assets include six selectable interface fonts, Flutter Material glyphs, Cupertino glyphs, launcher and adaptive icon artwork including the night variant and ten color variants, and font and library notices. There are no bundled standalone gallery photos, fixture videos or design prototypes. Encrypted backups, thumbnails and the user's media are runtime data and are outside this APK inventory.

## Dependency and build audit

- Flutter runtime roots were the Flutter SDK, Flutter localizations SDK, `intl` 0.19.0 and `cupertino_icons` 1.0.8. The lockfile went from 29 to 28 package entries across runtime, test and lint configurations. The offline solver removed only Cupertino Icons. Flutter Test and Flutter Lints stay development-only.
- Android runtime roots are Kotlin 2.1.21, Biometric 1.1.0, Tink Android 1.16.0, SQLCipher Android 4.17.0, AndroidX SQLite 2.6.2, Media3 ExoPlayer and UI 1.9.4, ExifInterface 1.4.2 and Flutter's embedding and ABI artifact. The profile graph shows Media3 common, extractor, decoder, datasource and container modules, AndroidX activity, lifecycle, fragment, core and related libraries, plus resolved Guava 33.7.2-android under the existing constraint. AndroidX SQLite provides interfaces used by SQLCipher, while Android's platform SQLite serves public metadata and duplicate reports. Media3 UI is used by Kotlin and XML; ExifInterface preserves orientation and metadata behavior. JUnit, SQLite JDBC and AndroidX Test are scoped to tests. The ARM64 profile artifact resolved locally; several other ABI artifacts and the release Flutter embedding were unavailable offline, so the release dependency graph is partial.
- The pinned Flutter Gradle plugin creates profile from debug, uses the profile engine and preserves Dart AOT and the VM-service snapshot. The existing local init file selects ARM64 and the persistent test signer. The normal release path selects the release engine and configures R8, the optimized default ProGuard file, Flutter rules and Android resource shrinking when Flutter's shrink path is enabled. No app-owned keep-rule file or R8 full-mode opt-out was found. Flutter and native diagnostics entry points are profile-gated, and the native sampling threads start on demand. Production Kotlin and Dart source had no app-owned general-purpose logging to remove. Exact release size, installed size and per-rule R8 retention need an actual release candidate. This audit used the pinned AGP 8.7 toolchain and existing profile artifacts.

## Verified cleanup

| Removal | Evidence |
| --- | --- |
| Flutter package `cupertino_icons` 1.0.8 and generated icon-font entry | Production and test search found no import, `CupertinoIcons` reference, font-family registration or asset lookup for this package. Flutter declares and registers its font automatically when the package is present. The baseline ZIP carried it, and the new ZIP confirms it is absent. Retained font and library license files remain shipped. |
| `res/drawable/nuvia_mark.xml` | The old vector has no manifest, XML, Java or Kotlin reference and no dynamic resource lookup. The active launcher resources reference `nuvia_launcher_art` and the adaptive and monochrome layers. |
| `res/drawable/viewer_fullscreen.xml` | The old vector has no manifest, XML, Java or Kotlin reference and no dynamic resource lookup. Viewer controls use the current native glyph and layout paths. |

The resource audit checked XML and manifest entry points, native lookups and theme and icon paths. The dependency audit accounted for the media XML widgets, SQLCipher JNI and interface dependencies, and kept framework-managed and generated paths, platform channels, serialized keys, and all security-sensitive callbacks. No executable production code or Android runtime dependency was removed. No speculative refactor or new dependency was needed.

## Measured package result

The ARM64 profile APK decreased from **55,680,275 bytes (53.101 MiB)** to **55,551,544 bytes (52.978 MiB)**. The net reduction is **128,731 bytes (0.123 MiB, 0.231%)**. Category sizes come from the ZIP directory. APK totals also include signing, ZIP headers and alignment.

| APK category | Before compressed | Before uncompressed | After compressed | After uncompressed |
| --- | ---: | ---: | ---: | ---: |
| Native libraries | 29,919,640 | 29,919,640 | 29,919,640 | 29,919,640 |
| DEX | 19,734,644 | 19,734,644 | 19,734,572 | 19,734,572 |
| Android manifest, table and resources | 4,056,237 | 4,198,169 | 4,055,165 | 4,196,257 |
| Fonts | 1,659,880 | 3,619,448 | 1,532,856 | 3,361,820 |
| Other Flutter assets | 106,229 | 150,737 | 106,090 | 150,271 |
| Other entries | 15,913 | 44,427 | 15,913 | 44,427 |
| ZIP overhead | 187,732 | | 187,308 | |

The three removed entries are precisely the Cupertino font and the two vectors. The font accounted for 127,024 compressed bytes. The native library sizes match in both APKs: `libapp.so` 10,421,152 bytes, `libflutter.so` 15,759,120 bytes, `libsqlcipher.so` 2,100,040 bytes and `libvmservice_snapshot.so` 1,639,328 bytes. The latter three are byte-identical. The rebuilt Dart AOT binary has the same size. All six font licenses and three explicitly bundled library notices are byte-identical. The before and after Android profile graphs contain the same ARM64 runtime modules after excluding the non-ARM64 Flutter entries omitted by the explicit build target.

## Validation

Offline Flutter analysis, 65 Flutter tests, 100 Android JVM tests and the 15-language catalog verifier passed. Gradle compiled the instrumentation APK and built the version 26 ARM64 profile APK. Instrumentation and version 26 device runs are pending. On device, check the in-place upgrade, launcher appearances, viewer fullscreen affordances, Settings font choices and the existing protected-media journeys using disposable or synthetic media. No startup, memory or battery improvements are claimed from this package-size measurement.

## Existing measurements

The available historical `Latest.txt` sample spans 154.3 seconds at 120 Hz. It recorded Flutter UI and raster p95 of 5.807 and 7.349 ms, 4.49% estimated over-budget Flutter frames, native public thumbnail p99 of 79.269 ms and request-to-Flutter-frame p99 of 96.023 ms. Sampled peak process PSS was 810,967 KiB, peak managed heap was 129,096,672 bytes, the Flutter keep-alive image cache was 14,737,852 bytes at export, and foreground CPU averaged 69.30% of one core. Private thumbnails had 44 failures across 59 misses in that older capture. The later diagnostic classification and retry changes make a fresh sample necessary. Startup milestone fields were largely null in the historical export. There are no matched version 25 and 26 device traces or valid cold-start comparisons. See the existing [capture instructions](stage-8b-performance.md).

## Ranked opportunities for later milestones

| Priority | Source locations and possible impact | Measurement |
| --- | --- | --- |
| 1. Separate Dart, JVM, native and graphics memory | `lib/app/performance_diagnostics.dart`, `PerformanceDiagnostics.kt`, `MediaViewerActivity.kt:107,845,860,958`, `PhotoDecoder.kt:126,192`. Viewer previews have a 4/10 MiB allocation-based cache, beside active decode and tile lifetimes. The measured PSS peak justifies tracing overlapping lifetimes before changing budgets. | Replay the same photo, zoom, rapid paging, animated media and return workload. Compare Dart live heap and image cache, ART allocations, native allocation samples, Graphics/GL categories and post-close PSS at fixed checkpoints. |
| 2. Private Vault decoding and eviction | `PrivateGallery.kt:49,198,1143,1167,1263,1307`, `PrivateThumbnailRetry.kt`. Decode, reader and retry costs can compound during scroll or session exit. Eviction already occurs on close and trim. | Capture outcome categories, retries, queue wait, live bitmap bytes and reader counts on synthetic encrypted media. Verify that relock cancels in-flight work and memory returns after leaving Vault. |
| 3. Public scrolling and refresh | `ThumbnailLoader.kt:25,42,181`, `GalleryBridge.kt:97,124,304`, `MediaRepository.kt:35,86,129`, `lib/media/gallery_widgets.dart:160,416`, `lib/media/gallery_session.dart:9,125`. The encoded native cache is 4/8 MiB and the pending queue is capped at 48. Related Flutter image retention and repeated provider work are plausible sources of tail latency. | Compare cold and warm flings, a mixed-library album load and burst MediaStore edits. Record rebuild counts, per-query row count and latency, unique requests, cache hits, evictions, decode size and frame p95/p99. |
| 4. Playback and background teardown | `LocalVideoPlayer.kt:52,412`, `MediaViewerActivity.kt:479,1764`, `NuviaWallpaperService.kt:34,110`, `lib/media/gallery_session.dart:118`. Check executor, listener, stream and player lifetimes across repeated opens, lock, rotation and backgrounding. | Count codecs, surfaces, active jobs, listeners, streams and workers. Measure retained allocations and CPU after close and after background idle with wallpaper enabled and disabled. |
| 5. Cold startup and package footprint | `MainActivity.kt:52,70`, `StartupRecorder.kt:16,34`, `lib/main.dart:10`, `android/app/build.gradle.kts`. Profile DEX and native payloads dominate the APK. Splash-to-gallery initialization and release reachability need separate baselines. | Record fresh cold-process samples with and without App Lock. Compare first frame and first gallery content, time delayed initialization, and measure the signed production-mode ARM64 artifact, DEX, native payloads and clean installed bytes separately from app data and caches. |

Kotlin source locations in this table are under `android/app/src/main/kotlin/com/simplecraft/nuvia/`.
