# Stage 8E.3A performance and resource audit

## Scope and evidence

Audited `main` at `c83daebf117c261874107adf7b3580cfc656a014`. Git tree `9e8a311d13c2c15aae4e455df6dc810c25077910` matches the tested v52 source at `501b6eea`. This review covers Flutter and Kotlin entry points and lifecycles, gallery and Vault data paths, image and video viewers, backup and duplicate scans, storage, and Android packaging. The change set contains documentation and a local inspection tool.

The repository contains 57 Dart files (40,232 lines, 1,274,846 checkout bytes, including 15 generated locale files), 125 main Kotlin files (28,561 lines, 1,351,091 bytes), 255 Android resources (1,236,664 bytes) and 15 Flutter assets (1,758,165 bytes). Test inventory comprises 18 Flutter test files, 42 JVM Kotlin suites and 31 Android test Kotlin files. Checkout byte counts include Windows line endings.

| Evidence class | Measured or inspected | Limits |
| --- | --- | --- |
| Current local release | Existing signed ARM64 v52 APK, shrinker outputs, declared and resolved dependencies, source lifecycle paths | Existing artifact reused. ZIP bytes measure download payload. |
| Current host synthetic data | SQLite query shapes with 1,000, 10,000 and 50,000 records | Desktop SQLite, warm queries and synthetic metadata. Android MediaStore, SQLCipher, actual file I/O and end-to-end scanning require device tests. |
| Historical Android exports | Flutter and window frames, thumbnail distributions, startup, CPU and process PSS | Workload, duration, instrumentation schema and build differ. Useful for selecting workloads, unsuitable for ranking releases. |
| Current Android runtime | No ADB device and no emulator in the configured SDK | Cold/warm startup, idle/mean/peak RAM, viewer settle, idle/active CPU and battery, frame pacing, thumbnail latency, scan throughput and installed storage remain unmeasured for current main. |

## Packaged footprint and build configuration

The existing `Nuvia-tesseract-default-501b6eea-release.apk` is **41,036,607 bytes (39.14 MiB)**. SHA-256 is `0f39074919e73d313be34f2fafd28b85c244ea75597364b4312b46dcea03ab7c`. The manifest identifies `com.aylinlabs.nuvia`, version code 52, minimum API 29 and target API 35.

| APK entry category | Stored bytes | Uncompressed bytes |
| --- | ---: | ---: |
| ARM64 native libraries | 27,947,800 | 27,947,800 |
| DEX | 3,220,096 | 3,220,096 |
| Android manifest and resources | 1,981,191 | 2,115,023 |
| Six bundled OCR language files | 6,160,187 | 12,168,739 |
| Fonts | 1,437,992 | 3,361,820 |
| Other Flutter assets | 23,261 | 65,788 |
| Notices | 102,792 | 144,948 |
| Other entries | 17,942 | 46,949 |
| ZIP headers, signing and alignment | 145,346 | — |

Native library bytes are `libflutter.so` 11,057,968, `libapp.so` 7,275,424, `libtesseract.so` 4,164,360, `libleptonica.so` 2,878,240, `libsqlcipher.so` 2,100,040, `libjpeg.so` 251,888 and `libpngx.so` 219,880. The source bundles the approved launcher/branding art and selectable fonts. The packaged fonts include Material Icons. The archive inventory exposed no bundled design showcases or media fixtures.

Flutter runtime dependencies are Flutter, Flutter localizations and `intl`. Android uses AGP 8.7.0 and Kotlin 2.1.21. Direct runtime inputs include Biometric 1.1.0, Window 1.2.0, Tink 1.16.0, SQLCipher 4.17.0, AndroidX SQLite 2.6.2, Media3 1.9.4, ExifInterface 1.4.2, Play Services Auth 22.0.0 and the pinned Tesseract4Android Standard 4.9.0 AAR. The release dependency report resolves Guava to `33.7.2-android`, the patched Android release for the advisory already tracked in the build file. The app has no ML Kit OCR dependency. Gradle version suggestions and security advisories need separate triage before release. [Guava advisory](https://github.com/google/guava/security/advisories/GHSA-xxph-c9ww-hj94)

The v52 build ran R8 and has merged configuration, mapping, seeds, usage and resource reports. The release build log includes `lintVitalRelease` and resource shrinking. The app-owned [OCR keep rule](../android/app/ocr-jni.pro) narrowly protects the native progress callback. The earlier release without that rule dropped the required callback. Broader rules came from Flutter, the Android platform template, AAPT and dependency consumer rules, including SQLCipher package retention and AndroidX/Play Services reflection and entry points. The offline dependency report resolved the cached ARM64 Flutter runtime and flagged uncached ARMv7 and x86-64 Flutter release engines. The signed APK independently confirms the audited ARM64 variant. No app-owned package-wide keep rule or removable class was established. Changing SQLCipher, JNI, manifest, reflection or parcelable rules needs evidence from a same-configuration release build and a minified smoke suite. [Android keep-rule guidance](https://developer.android.com/topic/performance/app-optimization/keep-rules-overview) · [Stage 8E.1 audit](stage-8e1-audit.md)

Profile captures include Flutter timing and opt-in diagnostics. Release uses the optimized variant and APK packaging from v52. Use profile-to-profile for Flutter timings, and release-to-release for package size and production-facing measurements. Earlier profile artifacts changed both code and OCR configuration, so no package-size delta is inferred here. The OCR model files are copied once to private no-backup storage before recognition. Their combined 12,168,739 bytes describes an extra logical file payload after first use. Actual installed size also depends on ART, filesystem allocation, cache, app data and the install mechanism.

## Historical performance and current safeguards

| Historical export | Duration | Peak / last PSS (KiB) | Foreground CPU (% of a core) | Flutter UI / raster p95 (ms) |
| --- | ---: | ---: | ---: | ---: |
| Stage 8B, schema 2 | 154.3 s | 810,967 / 393,734 | 69.30 | 5.807 / 7.349 |
| v30, schema 3 | 244.7 s | 1,742,149 / 742,404 | 59.91 | 3.342 / 8.357 |
| v31 GIF/WebP, schema 4 | 140.7 s | 1,257,348 / 447,247 | 27.29 | 3.033 / 9.402 |
| v32 Vault, schema 5 | 166.5 s | 1,392,573 / 335,339 | 91.21 | 2.578 / 12.532 |

The v30 startup session reported first Flutter frame at 511 ms, gallery authorization at 4,265 ms and first thumbnail at 4,355 ms from process uptime origin. That single launch included authorization. The v32 Vault export recorded 754 completed native thumbnails with zero failures or retries and visible-thumbnail p95 of 636.117 ms. It settled around 327 MiB after Vault exit. The v30 and v32 captures had different workloads. A PSS peak includes resident shares from several allocators and graphics domains. Compare PSS to PSS and correlate it with operation events. Managed heap, image-cache bytes, native allocation windows, graphics and PSS overlap or use different accounting. Summing them would misstate process memory.

The former Vault reader-retry tail and oversized encoded-source traces informed work already present on main. [VaultDecodeInput.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/VaultDecodeInput.kt) uses a bounded authenticated probe, classifies known video signatures and can bound WebP thumbnail input to the first frame. Full display of valid animation can still require the full stream. [LatestViewerJob.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/LatestViewerJob.kt) serializes viewer work with one running and one replaceable queued task. Activity teardown, route invalidation and Vault session cleanup already close resources. The current review found plausible transient allocations, but no evidence establishing a persistent leak, a current reader contention regression, or a current threshold for OS kills. [Prior memory investigation](stage-8e2-memory.md) · [Android memory guidance](https://developer.android.com/topic/performance/memory)

Gallery thumbnails already use bounded native workers and an encoded cache, request cancellation, a bounded Flutter page window and memory-pressure handling. Active recording enables the frame callback and the 2-second resource sampler. Those observers must be disabled for idle power comparisons. The reviewed app source has no permanent wake-lock acquisition or scheduled duplicate/backup scans. Video playback uses a view-scoped screen-on flag. Foreground sync, device-provider changes and manual operations still require separate CPU and I/O measurement. [Gallery bridge](../android/app/src/main/kotlin/com/simplecraft/nuvia/GalleryBridge.kt) · [Flutter gallery session](../lib/media/gallery_session.dart) · [Android performance diagnostics](../android/app/src/main/kotlin/com/simplecraft/nuvia/PerformanceDiagnostics.kt) · [Local video player](../android/app/src/main/kotlin/com/simplecraft/nuvia/LocalVideoPlayer.kt)

## Synthetic query results

Windows Python SQLite 3.49.1. Each cell is the median of nine warmed executions and includes materializing returned rows. The script creates a temporary database for each size. It records query plans and candidate counts.

| Query shape | 1,000 rows | 10,000 rows | 50,000 rows |
| --- | ---: | ---: | ---: |
| Album full projection (ms) | 0.659 | 6.130 | 32.897 |
| Deep Vault OFFSET (ms) | 0.158 | 0.967 | 6.964 |
| Candidate indexed Vault keyset (ms) | 0.100 | 0.066 | 0.066 |
| Duplicate common-prefix candidate enumeration (ms) | 0.407 | 4.568 | 23.504 |
| Candidate digest-index lookup for a missing digest (ms) | 0.023 | 0.023 | 0.023 |
| Synthetic database size (bytes) | 450,560 | 4,169,728 | 21,168,128 |

The common-prefix query materialized 1,000, 10,000 and 50,000 candidates. The candidate digest lookup materialized zero in this fixture because no digest matched. A distinct-digest group of those sizes can require about 0.5 million, 50 million or 1.25 billion pair visits across the whole current scan. Those figures are analytical upper-case estimates for that bucket shape, with no whole-scan time extrapolation. Earlier v51 host byte verification exercised 600 synthetic files (125,337,600 input bytes) in 108.9 ms. It measured the streaming comparison loop separately from provider queries, result publication and the candidate index. [Earlier Duplicate Finder benchmark](stage-8e2-9a-duplicates.md)

## Prioritized findings

Severity represents the observed mechanism and likely user impact. There is no confirmed Critical issue. Runtime questions are marked for measurement below.

### High · Duplicate Finder candidate enumeration scales quadratically for a common prefix

[DuplicateScan.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/DuplicateScan.kt) groups by size and partial hash, then queries `seen` using the prefix and excluding the current URI. It creates a `(prefix,digest)` index, but reads every peer in the bucket and reconstructs candidate metadata before rejecting the full digest. Lazy digest computation avoids repeated full hashing of already hashed peers. Large groups that share a prefix but differ elsewhere can still drive repeated SQL, metadata allocation, disk churn and scan latency.

In 8E.3C, test a per-bucket promotion path for unknown digests, then use the full-digest index for known candidates and keep byte-for-byte confirmation. Preserve the retained original, duration, scan boundaries, consent and permission checks. Validate common-prefix distinct files, exact copies, digest-match byte mismatches using injected fixtures, stale records, mixed media, SD volumes, cancellation and storage accounting. Report elapsed time, candidate visits, bytes hashed, maximum scratch bytes and cancellation latency.

### High · Media3 release can wait on the UI thread

[MediaViewerActivity.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/MediaViewerActivity.kt) releases the current player on item replacement, stop and destroy. [LocalVideoPlayer.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/LocalVideoPlayer.kt) detaches its surface/listener and calls `release()` from the activity path. Media3 1.9.4 posts a playback-thread release and synchronously waits for completion or timeout. The dependency mechanism is confirmed. No current frame stall or ANR was measured. [Pinned Media3 implementation](https://github.com/androidx/media/blob/1.9.4/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/ExoPlayerImplInternal.java#L558-L571)

In 8E.3B, trace release and surface detach alongside frame deadlines on rapid swipes, rotation, background and Vault exit, including a video wallpaper run. If the wait is material, test a lifecycle change that preserves Media3 application-looper rules, ordered teardown and private session revocation. Blindly moving `release()` to an executor risks invalid-thread calls, stale frames, overlapping decoders and audio.

### Medium · Album aggregation and offstage refresh add work with library size

[MediaRepository.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/MediaRepository.kt) iterates the media cursor to compute album counts and covers. [GalleryBridge.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/GalleryBridge.kt) combines provider and saved-album work and caches album snapshots only under full access and a 1,024-album cap. [PublicAlbums.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/PublicAlbums.kt) also resolves saved album access. Flutter keeps destinations mounted in an [IndexedStack](../lib/app/app.dart), and the [media feed](../lib/media/gallery_session.dart) can react to revisions while Photos is offstage. Thumbnail work already checks visibility. Retaining surface state helps navigation and can make work invisible to the user.

In 8E.3C, count provider queries, rows and cursor/method-channel payloads across tab switches and mutations. Coalesce redundant work where repro confirms it, preserve lazy refresh and selection/scroll state, and validate counts, covers, Favorites, selected-photo grants and revocations, SD volumes and renamed albums at all three library sizes.

### Medium · Private Vault deep pages and contains search make demand grow with collection size

[VaultCatalog.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/VaultCatalog.kt) returns bounded 49-row pages using OFFSET and stable ID tie-breaking. Deep OFFSET must traverse the preceding records. Contains searches can scan eligible rows. The host probe isolates the date-sort OFFSET effect. Vault album ordering, other sorts and encrypted cursor costs require native execution.

In 8E.3C, prototype keyset pagination for the dominant sort and measure it against SQLCipher. Keep encrypted local search, exact filters, album ordering, invalidation and protected state. Validate all sort modes, ties, duplicates/missing rows across concurrent moves, Favorites, search changes, and cancellation when locked.

### Medium · Encrypted Vault derivatives have a per-thumbnail limit and no aggregate disk budget

[VaultCatalog.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/VaultCatalog.kt) allows one encrypted-catalog thumbnail per item, capped at 128 KiB. Foreign keys are enabled and deleted owners cascade to their thumbnail rows. At 50,000 maximum-size previews the payload ceiling implied by the per-item limit is 6,553,600,000 bytes, before SQLCipher page overhead. The real thumbnail distribution and database file size are unknown. This is persistent storage apart from the bounded in-memory cache.

In 8E.3C, account for actual encrypted derivative bytes and SQLCipher page growth first. If material, benchmark an eviction/compaction policy that leaves original media, encryption and backups intact. Validate regeneration, lock during background work, restore compatibility, low free space and crash recovery.

### Medium · Native image and OCR work have bounded outputs with potentially overlapping allocations

[PhotoDecoder.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/PhotoDecoder.kt) uses previews, detail tiles or frames and bounded output dimensions. [MediaViewerActivity.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/MediaViewerActivity.kt) can prefetch adjacent previews. A display frame, decode scratch, tile and graphics upload may coexist; output caps alone do not bound platform decoder input. For Live Text, [PublicPhotoOcr.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/PublicPhotoOcr.kt) sizes the source and recycles the bitmap, and [OcrEngine.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/OcrEngine.kt) initializes the six-language native instance per request and retires it in `finally`. A 3.2 MP ARGB image accounts for up to about 12.2 MiB before preprocessing, native OCR state and rendering overhead. Actual overlap and PSS impact are unknown.

In 8E.3B, measure still-image zoom, long GIF/WebP, rapid picture/video switches and repeated OCR in isolation and alongside viewer operations. Match active owner counts, native allocations, output pixels, cold/warm latency and settled memory. Explore decode/surface overlap or OCR initialization reuse only if trace and testing justify it. Preserve originals, zoom quality, animations, supported scripts, cancellation, offline behavior and teardown.

### Medium · The navigation dock can incur a raster cost during scroll

[NavigationDock](../lib/widgets/navigation_dock.dart) clips a configurable backdrop filter to the dock. It can still resample changing gallery content below it, particularly at higher blur levels and refresh rates. No current trace established a cost. Measure identical scrolls at 60/120 Hz with the supported glass modes, inspect raster time and compare rebuild and frame targets before changing paint boundaries or invalidation. Keep the approved theme, animation, scale, reduced motion and foldable behavior. Target 8E.3C.

### Medium · Manual storage operations can contend, and interrupted scans leave removable scratch files

[StorageBridge.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/StorageBridge.kt) uses one worker for storage work including Duplicate Finder, offers cancellation and clears transient matches. [DuplicateScan.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/DuplicateScan.kt) uses a disk-backed scratch index. [RemovableCache.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/RemovableCache.kt) classifies orphan indexes as removable. A long job can delay other tasks queued behind it, and process death can leave scratch files. The audit found no measurement of user-visible wait or orphan footprint. Public backup enumerates metadata and compares restore candidates in [PublicBackupMedia.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/PublicBackupMedia.kt). Backup growth and I/O ownership should be measured separately from Duplicate Finder.

In 8E.3C, measure cancellation-to-idle, queue delays, scratch lifecycle and restore scans with overlapping manual operations and a low-storage scenario. Test revocation and process death with synthetic fixtures. Any cleanup must identify expired scan files precisely and preserve active work and encrypted backups. Avoid scheduled scans and disk polling.

### Low · Startup and idle candidates require narrower attribution

[MainActivity.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/MainActivity.kt) initializes bridge and security state and schedules icon reconciliation after initial creation. [LauncherIcons.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/LauncherIcons.kt) dispatches reconciliation to a worker. Record startup slices before moving work. Measure preference reads, channel setup, first provider query and the icon worker separately from credential verification and its deliberate work factor. Separate paused media and visible live wallpaper from idle gallery measurements. Leave credential security settings intact.

### Low · Release build and edge-to-edge follow-up

[ViewerWindow.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/ViewerWindow.kt), [NuviaVisualTheme.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/NuviaVisualTheme.kt), and [PhotoEditorActivity.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/PhotoEditorActivity.kt) contain deprecated system-bar color/visibility calls and API-specific cutout behavior. This is compatibility debt. It needs verification on API 29/35/36 before changing it. Android 15 enforces edge-to-edge for target SDK 35. Confirm gesture and 3-button navigation, IME, rotation, split-window sizing, cutouts, player fullscreen, Vault and dialogs. [Android edge-to-edge guidance](https://developer.android.com/develop/ui/views/layout/edge-to-edge)

The largest remaining package opportunities are large native libraries and packaged OCR data, which have active functionality. Start 8E.4A with advisory and lint triage, targeted dependency-origin/R8 analysis and signed release smoke tests. Compare delivery and first-use installed storage separately. Preserve all existing OCR scripts, runtime entry points and licenses. No evidence currently justifies removing a font, media path, native library, or supported locale.

### Medium · Android lint identifies API 29 and release verification gaps

Full `lintDebug` found 65 errors and 452 warnings. The errors are 41 unsafe opt-in, 12 API availability, 8 restricted API, 2 wrong constant, 1 missing super call and 1 protected permission. The API findings include content-capture setters on protected UI in [PrivateGallery.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/PrivateGallery.kt), [VaultSearchField.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/VaultSearchField.kt), [MediaDetailsSheet.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/MediaDetailsSheet.kt) and [V4Confirmation.kt](../android/app/src/main/kotlin/com/simplecraft/nuvia/V4Confirmation.kt), plus MediaStore request calls. Some MediaStore paths already branch on SDK level outside the flagged call. Lint cannot establish whether each path is reachable on API 29. Test search, confirmation, details, App Lock Back and every consent entry point there. Preserve secure window flags and authorization, use precise version guards and opt-in scope where warranted, and avoid broad suppressions. The `MANAGE_MEDIA` manifest finding needs triage against the existing platform special-access flow.

The warning categories include 9 draw-allocation findings and 43 unused-resource candidates. Trace the draw paths before pooling or caching and validate crop, gestures and visual state. Cross-check resource usage against locales, launcher aliases, framework and dynamic entry points before considering any removal. Keep this work and the visual compatibility matrix in 8E.4A, with API 29 protected-flow smoke tests at the start of 8E.3B.

## Reproducible measurement plan

Use the local [audit tool](../tools/audit_performance.py) with Python 3.11+.

```text
python tools/audit_performance.py apk <path-to-v52-release.apk>
python tools/audit_performance.py sqlite --sizes 1000 10000 50000
adb devices -l
python tools/audit_performance.py device --adb <path-to-adb> --serial <test-device>
```

The ADB command samples a running package through `dumpsys meminfo`, cumulative `gfxinfo` and the recent aggregate CPU window. Record phase labels and timestamps in the test log. Use identical baseline/end snapshots or separate processes for cumulative frame counters. Do not interpret a single `cpuinfo` sample as idle battery drain. It captures neither background wake-up totals nor GPU frame pacing.

1. Use a low-RAM device and one flagship. Record OS/API, ABI, refresh rate, build commit, thermal state, power mode, access scope, Vault state and wallpaper status. Use synthetic media and a dedicated test installation. Keep personal data, file identifiers and credentials out of exports.
2. Compare like-for-like ARM64 variants with identical signing, grants, artifacts and screen configuration. Separate first-use from warm-cache tests. Use at least five cold and five warm launch trials. On the profile variant arm **Record next launch**, force stop in Android Settings and relaunch from the launcher without clearing data. Capture process begin, first Flutter frame, authorization, first content and thumbnail. Record warm return from Home separately. [Cold-launch instructions](stage-8b2-playback-wallpaper.md)
3. Use a fixed scroll and navigation sequence with 1,000/10,000/50,000 items and separately vary album count and permission scope. The [existing synthetic generator](../tools/generate_performance_media.py) can seed 1,000 or 10,000 media. Compose disjoint batches for the optional 50,000-file device run or use this stage's verified record-only host fixture. Record native queue and work p50/p95/p99, Flutter request-to-frame and UI/raster times, provider query count, and actual scan time and cancel delay. Keep cursor coverage and public/Vault counts separate.
4. For memory, sample launch idle, repeated public still/zoom, GIF/WebP, video open/play/exit (with and without live wallpaper), Vault still/thumb/exit and OCR first/warm runs. Take checkpoints before, immediately after, and after 30/60 seconds settled. Repeat cycles in the same process. Correlate PSS with Dart/Java/native allocations, graphics, owner counts and decoder/surface events. A growing settled floor and a large transient peak are different outcomes. Collect detailed heap and system traces in separate repetitions to bound observer effects.
5. For idle power, run foreground and screen-off idle trials with the profile recorder disabled. Compare process CPU deltas and Perfetto scheduling, wakeups and I/O. Collect a separate long-duration battery trial at a fixed display and battery state. For installed footprint, compare Android app storage when newly installed on a disposable test device, after first OCR, and after standardized viewer/scan/backup operations. Keep base APK, compiled code, cache, app data and user-created originals separate. [Android performance tools](https://developer.android.com/topic/performance/inspecting-overview)

## Stage sequencing and gates

| Stage | Implement after attribution | Release or regression gate |
| --- | --- | --- |
| **8E.3B · Resource lifecycle** | Capture the device baseline and isolate native decode, graphics, video release and OCR ownership. Narrow recovery work to reproduced allocations or release delays. | Repeated workload settles at a stable floor, with a matched peak/latency improvement and no regressions in image quality, playback, Vault autolock or OCR. |
| **8E.3C · Gallery and large-library work** | Prioritize duplicate prefix scaling, then album refresh and Vault pagination. Measure candidate counts, cursor work, cache, scroll and I/O before changing budgets or animation. | Compare 1k/10k/50k workloads. Validate duplicate keeper safety, permission changes, scroll continuity, encrypted derivatives and backup cancellation/recovery. |
| **8E.4A · Release optimization and compatibility** | Resolve or document verified lint/security issues, validate inset compatibility, and use same-release R8/resource comparisons for targeted changes. | Signed ARM64 package/16 KB alignment, minified runtime smoke, licensing, all locales, offline Live Text and Vault/backup upgrade checks. Compare installed/first-use footprint and production startup on representative hardware. |

## Local checks

The local tool completed APK inventory and all three host query fixtures. Invalid input and missing-ADB paths return an error. The localization verifier passed with 15 release locales, 412 Flutter messages and 736 Android messages. `aapt`, `apksigner` and 16 KiB `zipalign` checks passed for the existing release APK. Full Android lint completed and reported the inherited findings listed above. Its input comparison covered 476 tracked source, resource and build files against current main, normalizing line endings for text. The previous release's app tests and build evidence are retained in the existing stage reports. No new APK or runtime result was produced.
