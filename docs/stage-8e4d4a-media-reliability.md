# Stage 8E.4D.4A media pipeline reliability

Baseline is merged main at `0bf65e9`, signed v61, 40,114,014 bytes. The historical reference is PR #9 at `4b9aa51`. The Xiaomi Gallery and File Manager incident remains unattributed. Stock Android tests establish application and provider behavior in the emulator only.

## Historical reconciliation

| PR #9 proposal | Disposition at v61 | Current evidence and stage outcome |
| --- | --- | --- |
| Bound gallery reads, remove obsolete work and deliver one reply | Partially resolved | `GalleryBridge` removed waiting reads on cancel and Flutter `MediaFeed` discarded stale generations. Its executor still accepted an unlimited backlog and also ran explicit operations. `GalleryReads` admits two active jobs and 16 waiting jobs, removes obsolete jobs, gives each client one result, and rejects excess work immediately. |
| Isolate approved media operations | Still present | `MediaManagement`, `PublicAlbums`, and Favorites now dispatch on a serial operation worker. Their existing consent and continuation checks still govern each operation. Each coordinator admits one operation. The operation worker is allowed to finish cleanup at close. |
| Share album enumeration and retain one snapshot | Partially resolved | `GalleryBridge` retained full-access results but concurrent misses ran independently. Equivalent in-flight reads now share a scan keyed by permission scope, content revision, cache generation and album fallback label. `MediaRepository.albums` and `PublicAlbums.includeEmpty` still provide exact counts, volume keys and empty folder reconciliation. |
| Coalesce provider notifications and manage observers | Already resolved | `GalleryBridge.recordChanges` coalesces refresh into a 200 ms window. `ThumbnailChanges` deduplicates identities and collapses broad or oversized bursts to one full invalidation. `MediaViewerActivity` has its own foreground observer and invalidates neighbor work. The existing `PublicThumbnailPolicyTest` exercises window deduplication and overflow. |
| Discard revoked folder data and obsolete permission results | Still present | The gallery filter and Move/Copy sheets previously retained their initial results. Both now follow `GallerySession` permission and library revisions. Native publication rechecks the captured access scope and authorization. Backgrounding, access requests and gate loss cancel pending reads. |
| Finish thumbnail work after allocation failure | Already resolved | `ThumbnailLoader` catches allocation failures and finishes or drops the owning work. Retry remains limited to transient source I/O. The recovered injected-OOM test verifies terminal delivery and a later successful decode. |
| Prevent pre-trim thumbnail jobs from refilling caches | Still present | `ThumbnailLoader.trim`, `trimForBackground` and `PrivateGallery.trim` now advance their cache generation. Older work can still satisfy its live, authorized display target while skipping cache insertion. No displayed bitmap is recycled by this policy. |
| Validate noncanonical MediaStore item URIs | Partially resolved | Batch identities used canonical equality. The shared `GalleryBridge.mediaKind` now checks positive canonical IDs too. Both the aggregate external URI and named removable volumes are covered. External SAF inputs keep their separate grant-based route. |
| Defer neighbor pixels until primary media is ready and cancel stale results | Already resolved | `MediaViewerActivity.schedulePreviews` checks presentation readiness, lifecycle, detail state and trim state. Page tokens and `LatestViewerJob` reject superseded work. The rapid switching and viewer lifecycle tests exercise these paths. |
| Release video after failed preparation | Superseded by newer architecture | `LocalVideoPlayer.close` and `MediaViewerActivity.releaseCurrent` own Media3 player and surface teardown. Existing unsupported-video and recreation tests cover the current path. |
| Stop detail work and release descriptors on decode failure | Superseded by newer architecture | `PhotoDetails` and `PhotoRegion` own bounded detail allocation and descriptor cleanup. Invalid regions fall back through the existing bounded frame path. The corrupt JPEG, PNG and WebP fixtures and existing zoom tests exercise decoder failure and recovery. |
| Historical workflow diagnostic changes | Superseded by local validation policy | Current test and build evidence comes from local Flutter, Gradle and ADB. The historical workflow was not reapplied. |
| POCO F6 system-app freezes and persistence after uninstall | Requires physical-device evidence | No OEM logs or matched physical reproduction are available. No claim of causation or remediation is supported. |

## Resource evidence

The host probe held both read workers for each queue configuration and submitted 1,000 further reads. v61 admitted all 1,000. With the v62 capacity, 16 queued and 984 were rejected immediately. The Android regression exercised the actual scheduler, freed a waiting slot by cancelling its client, admitted follow-up work and verified one terminal callback per client. An overlapping same-scope album request reused one read. A different scope used its own read. The emulator provider fixture verified exact counts and duplicate-free paging over 416 owned rows.

These are deterministic admission and scan-count measurements. Device query latency, heap and RSS, file descriptor peaks, CPU and battery impact have no matched before-and-after measurements.

## Read-only device follow-up

Use `adb devices -l` to identify the authorized device and add `-s SERIAL` to every command. Record `adb shell getprop ro.build.version.incremental` and `adb shell getprop ro.build.version.security_patch`. Reproduce the system app symptom with a synthetic library and note the time. Collect `adb logcat -b crash -d -v threadtime` and `adb shell dumpsys activity exit-info PACKAGE` for the affected system package. While reproducing, `adb logcat -b main,system,events -v threadtime -T 1` provides the matching context. For matched Nuvia runs, sample `adb shell dumpsys meminfo com.simplecraft.nuvia` and `adb shell dumpsys cpuinfo` before browsing, during the same workload and after viewer dismissal. Retain logs locally and share only relevant timestamps, exception or ANR excerpts and aggregate measurements. Redact filenames, paths, account details and device identifiers.

Historical source: [PR #9](https://github.com/SimpleCraftApp/Nuvia/pull/9) · [incident report](https://github.com/SimpleCraftApp/Nuvia/blob/4b9aa51f1879be243d6a026dafb69142194db710/docs/media-pipeline-incident.md)

## Validation

Flutter analysis passed. All 83 Flutter tests and 143 Android JVM tests passed. All 15 locales passed validation. Debug and release lint each reported zero errors, 521 warnings and one hint. All 40 final Android 16 instrumentation tests passed, including native queue stress, malformed media, nested Vault navigation, App Lock, Media3 lifecycle and portable backup restoration.

Android 10 passed 9 of 10 tests, including the legacy NPB1 recovery-key restore. The existing public-thumbnail test receives a correctly sized bitmap but fails its center-pixel green channel assertion. An isolated rerun reproduced the failure. A separate debug build from merged v61 source reproduced the same assertion on the same emulator. The test and provider thumbnail behavior are retained for further diagnosis.
