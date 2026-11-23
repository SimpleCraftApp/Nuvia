# Xiaomi Gallery and File Manager incident

The reported device is a POCO F6 on Android 16 / HyperOS. Xiaomi Gallery and the system File Manager reportedly freeze or crash after Nuvia use, and the symptoms continue after uninstall. The installed Nuvia build, exact HyperOS build and patch level, crash timestamps, and whether a trash or delete action was approved are unconfirmed. No physical-device logs were available for this audit. The incident remains open.

## Source and build evidence

The audit started from merged [main at `6798384`](https://github.com/aylinlabs/Nuvia/commit/67983848306afa77d24101c38cd0b21dd899e001). It reviewed [Stage 2 discovery and thumbnails](https://github.com/aylinlabs/Nuvia/pull/3), [the immersive viewer](https://github.com/aylinlabs/Nuvia/pull/5), [batch media actions](https://github.com/aylinlabs/Nuvia/pull/7), and [the resolution engine](https://github.com/aylinlabs/Nuvia/pull/8), as well as intervening sorting, search, and Favorites paths. The [baseline run](https://github.com/aylinlabs/Nuvia/actions/runs/45041873166) passed six Android 15 emulator tests. Earlier logs showed a [Kotlin compilation failure](https://github.com/aylinlabs/Nuvia/actions/runs/45038149538) and a [test-fixture cleanup failure](https://github.com/aylinlabs/Nuvia/actions/runs/45035687239). These runs used stock emulator software and did not capture the reported device failure.

| Finding | Source evidence and disposition |
| --- | --- |
| Canceled reads could accumulate | `GalleryBridge` used a fixed pool with an unbounded waiting queue. Cancellation marked the signal and left the queued task and reply in place. `GalleryQueries` bounds the waiting queue, removes canceled work, and completes canceled requests once. Explicit media actions use their own single-operation worker. |
| Duplicate album enumeration and refresh churn | `MediaRepository.albums` streams every accessible row and keeps one summary per volume and bucket. Albums and the folder picker independently requested those full scans. `AlbumCatalog` now shares a scan and retains one snapshot until media changes, scope changes, permission verification, or backgrounding. `MediaChanges` coalesces provider events in a fixed window. Full-access changes can reuse the running scan and expire its result, avoiding a restart loop while MediaProvider is busy. |
| Stale folder names after revocation | The open folder picker loaded once and could keep showing a previous query result after access changed. It now clears the list when access is being verified or has been withdrawn, and ignores canceled responses. |
| Thumbnail clients could be stranded on allocation failure | `ThumbnailLoader` caught `Exception`. A bitmap allocation failure could escape into its future before the main-thread reply. It now returns the existing missing-thumbnail result, releases the work entry, and prevents a pre-trim decode from repopulating the evicted cache. |
| Overlapping viewer work | `MediaViewerActivity` could launch adjacent previews while the primary image or video was still being checked or decoded. Adjacent metadata stays available for paging. Preview decoding waits for the current media preparation result. A tile allocation failure ends detail decoding for that source and the base frame stays visible. |
| Noncanonical item URIs | The shared image/video URI parser accepted query strings and nonpositive or noncanonical IDs while batch actions already required canonical URIs. All gallery entry points now use the same canonical item check. |

## What could affect other apps

- MediaStore queries and system thumbnails use the shared MediaProvider. Repeated scans, sorting, and thumbnail requests can plausibly add contention while the process is running. Text searches with leading wildcards, capture-date sort, and pages over very large Favorites sets can still be expensive. Query limits bound the returned page size. The first album listing still scans accessible records to compute exact counts. [Android ContentResolver API](https://developer.android.com/reference/android/content/ContentResolver)
- Read cursors and descriptor checks use scoped cleanup. Region decoding retains one descriptor for its active session and closes it on the same worker during release. Images and previews use bounded output sizes, tiles, and caches. Already-running native decodes can finish after cancellation, and codec scratch space or video codec resources depend on the platform. Animated drawables stop on pause. The viewer detaches video listeners and releases the player with `VideoView.suspend()` even if preparation failed. `stopPlayback()` first calls the state-sensitive `MediaPlayer.stop()`. [Android VideoView source](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/master/core/java/android/widget/VideoView.java) The source shows transient pressure paths, with no confirmed leaked descriptor or persistent resource exhaustion.
- The manifest requests media reads and selected-media access and declares no all-files access or background media service. Gallery discovery, viewing, thumbnails, and sharing do not write original files. Sharesheet grants are temporary reads. Favorites and preferences are app-local. The explicit trash and permanent-delete paths are the shared-media mutations found in production code. They require an in-app confirmation and Android 11+ uses system consent requests. Android 10 uses MediaStore and handles recoverable consent where required. Successful shared-media changes can survive uninstall. AOSP MediaProvider can also generate provider-owned thumbnail files while serving read requests. Those derived files belong to the provider and can outlive the caller. There is no evidence of a damaged thumbnail or storage exhaustion here. [AOSP MediaProvider source](https://android.googlesource.com/platform/packages/providers/MediaProvider/+/refs/heads/android16-release/src/com/android/providers/media/MediaProvider.java) There is no evidence that those actions happened on the affected device. [Android MediaStore API](https://developer.android.com/reference/android/provider/MediaStore)
- A malformed file, vendor codec error, database fault, or contention in a shared service could affect several media clients. Those are hypotheses for matching against device logs. The source and stock emulator logs do not establish Xiaomi Gallery or File Manager corruption, and Nuvia's running threads and caches cannot keep executing after uninstall. [Android 16 behavior changes](https://developer.android.com/about/versions/16/behavior-changes-all)

## Read-only device capture

Use Android Platform Tools on the computer. Connect and authorize USB debugging, and reproduce just by opening the affected **system** app. Reinstalling Nuvia, changing permissions, clearing app data, and resetting MediaProvider are unnecessary for the first capture. Commands below use PowerShell.

```powershell
adb devices
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.security_patch
adb shell getprop ro.build.version.incremental
adb shell pm list packages | Select-String 'miui.gallery|fileexplorer|documentsui|providers.media'
adb logcat -b crash -d -v threadtime > nuvia-crash.txt
adb logcat -b main,system,crash,events -v threadtime -T 1 > nuvia-repro.txt
```

With the last command running, open Xiaomi Gallery or the affected File Manager, note the local time and app name, and stop the command with Ctrl+C a few seconds after the dialog appears. Use discovered package names if they differ on the device. The exit history may be unavailable or redacted on some builds.

```powershell
adb shell dumpsys activity exit-info com.miui.gallery > gallery-exits.txt
adb shell dumpsys activity exit-info com.mi.android.globalFileexplorer > file-manager-exits.txt
Select-String -Path nuvia-repro.txt -Pattern 'FATAL EXCEPTION|ANR in|am_anr|Fatal signal|tombstoned|OutOfMemoryError|lmkd|lowmemorykiller|MediaProvider|SQLiteException|ENOSPC|EMFILE|com.miui.gallery|fileexplorer' -Context 8,18
```

Keep the raw files local. Share only the relevant excerpts with timestamps, process and thread names, exception messages and stack frames, signal, exit reason, or ANR subject. Redact paths, media filenames, account details, device serials, and unrelated entries. If the logs show an ANR but omit its stack, an optional `adb bugreport nuvia-anr.zip` can be inspected **locally** for that app's ANR trace if the build includes it. Share the excerpt, since full bug reports may contain unrelated private data. [Logcat](https://developer.android.com/tools/logcat) · [Android bug reports](https://developer.android.com/studio/debug/bug-report)

## Regression coverage

The regressions exercise bounded and canceled concurrent reads, overlapping and repeated album requests, 416 synthetic MediaStore rows, rapid thumbnail cancellations and an injected allocation failure, corrupt JPEG/PNG/WebP, invalid item URIs, and notification bursts. Flutter tests cover permission withdrawal with an open folder picker. Viewer tests include unsupported video, navigation, backgrounding and recreation, large rotated JPEG and PNG images, low-memory detail release, GIF, and system Back. Tests touch only synthetic fixtures. API 36 CI exercises stock Android 16 and provides no coverage of Xiaomi's proprietary Gallery, File Manager, MediaProvider modifications, or codecs.
