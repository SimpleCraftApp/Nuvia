# Stage 8E.2 memory and resource lifecycle

The baseline is merged `main` at `2a1b6780` and the Stage 8E.1 ARM64 profile APK (version 26). [Stage 8E.1 audit](stage-8e1-audit.md)

The older 810,967 KiB peak is a sampled process PSS under a mixed workload. It includes multiple types of memory and proves neither a leak nor a viewer-specific peak. It came with a 129,096,672-byte managed-heap peak and a 14,737,852-byte Flutter image-cache reading at export. This environment had no configured emulator or authorized physical profiling target. There are no matched version 26 and 27 memory readings, including no observed reduction in PSS, graphics, decoder or SQLCipher memory.

## Confirmed lifetime issues and changes

| Area | Source finding and remediation |
| --- | --- |
| Public viewer | `PhotoDecoder.kt`, `MediaViewerActivity.kt` and `ZoomPicture.kt`. The decoder session retained its most recently decoded layer even if the main thread rejected it. Zoom refinements now borrow only the layer the picture actually displays. Stale results recycle newly allocated, unpublished bitmaps and retain borrowed display tiles for the renderer. Result callbacks can drain after teardown to dispose of rejected output. Stable detail still uses full-resolution region tiles where supported; fallback size, orientation, sampling and preview quality are preserved. The outgoing picture drops its detail layer on release. |
| Private Vault | `PrivateGallery.kt` and `PrivateReader.kt`. Cancelling the old viewport signal did not remove its queued zoom task. The new path removes superseded queued zoom tasks from the existing worker and promptly cancels the authenticated reader and proxy reads. It can reuse eligible displayed tiles across region-decoder opens and recycles unpublished results after relock, viewer changes or supersession. A completed thumbnail with no valid visible target is discarded before cache admission. The per-flight retry policy remains in use. |
| Public gallery | `GalleryBridge.kt` and `MainActivity.kt`. Cancelling a queued MediaStore read previously left its task, call arguments and callback in the worker queue until a worker reached it. Cancelled queued reads are now removed and resolved immediately; active reads still use the cancellation signal. Memory pressure drops the retained album snapshot and prevents a pre-trim read from putting it back. Engine cleanup also unregisters the platform method handler. |

The public encoded thumbnail cache remains 4/8 MiB, with up to 48 waiting thumbnail jobs and one or two decode workers. Flutter keeps its existing decoded-image cache behavior. Thumbnail cells evict their image key on disposal and Flutter clears its keep-alive image cache on memory-pressure notification. The native album snapshot remains limited to 1,024 rows, and the six-page Flutter feed window is unchanged. The Vault cache remains 12 MiB of bitmap allocation size, with a 32-task thumbnail executor queue, one or two thumbnail workers and retries associated with attached targets. The existing 8 MiB transient decrypted thumbnail fallback remains in memory and is zeroed on exit. No plaintext file is created.

The public viewer keeps its 4/10 MiB adjacent-preview cache and its existing 8/24 visible-tile limit, halved for wide-gamut images. Vault detail keeps its 8-tile limit and 32 MiB encoded region-source guard. One private detail request may wait after rapid zoom changes, in addition to an active decode that is unwinding. The cache and tile limits do not imply a total process or GPU byte limit.

Playback was reviewed through `LocalVideoPlayer.close`, `MediaViewerActivity.releaseCurrent`, `PrivateGallery.reset`, and the wallpaper engine's surface and visibility callbacks. Existing paths detach surfaces, release players, cancel watchdog or gesture work and stop animations. The Vault still conceals and closes its gallery on pause. Playback policy, rotation, wallpaper, authorization, and durable formats retain their existing paths.

## Matched device workload

Use the same physical device, Android build, display refresh setting, grid density and synthetic library for both APKs. Use the same long and short video files and large stills, plus GIF and WebP samples. Put synthetic copies of a fixed set of items in a disposable Vault. Run three trials on version 26 before installing version 27 over it. If version 27 is already installed, use a separate disposable device or test profile for version 26. Avoid downgrading or clearing the real app library.

For each trial, cold launch using the existing diagnostics workflow, unlock if needed, then start **Settings → Preferences → Performance diagnostics**. Keep the device on the same power and thermal conditions. Run the workload below in order. Take checkpoints immediately after each phase and again after 30 seconds of idle. Export the in-app report at the end of the run. [Existing diagnostics workflow](stage-8b-performance.md)

| Phase | Workload |
| --- | --- |
| Gallery | Idle on Photos for 30 seconds, then perform ten matched flings in a large gallery and open Albums, then Settings, then Photos three times. |
| Stills | Open and close a high-resolution photo ten times. Page through ten stills rapidly, zoom into visible text or detail and pan across several tile boundaries. Switch items while a zoom refinement is active. |
| Animated media | Open each GIF and WebP for five seconds, page away, and open each three more times. |
| Playback | Open, play, rotate, background and resume the same video. Close it and repeat five times. Repeat a separate short run with video wallpaper configured. |
| Private Vault | Scroll the same Vault collection, open and zoom an encrypted photo, rapidly change the viewport, then relock during decoding. Re-enter and repeat five times. Confirm that no media remains visible after relock and that thumbnails still load after unlocking. |
| Settle | Return to Photos and stay idle for 60 seconds. Record memory and outstanding work after the first and last 30-second checkpoints. |

Capture comparable measurements rather than attributing differences in a single total:

- Record sampled peak and settled process PSS, foreground CPU, Flutter UI/raster p95/p99, thumbnail request p95/p99, cache bytes, in-flight and queue peaks, cancellation and decode outcomes from the existing diagnostic reports where available. Record observed flicker, tile quality and video return behavior.
- On an authorized test device, use `adb shell dumpsys meminfo com.aylinlabs.nuvia` at the fixed checkpoints. Compare Java/ART, native heap, graphics and mapped categories rather than summing them into a second total. Use Flutter DevTools Memory for the Dart heap and external allocations. Treat unavailable graphics counters as unavailable. [Android dumpsys](https://developer.android.com/tools/dumpsys) · [Flutter DevTools Memory](https://docs.flutter.dev/tools/devtools/memory)
- For attribution, run a separate profiler trial on synthetic data. Measure native bitmap allocations and GPU or surface residency during zoom and playback. Compare decoder and surface lifetime around the close and background checkpoints. For Vault, compare the no-Vault idle checkpoint against unlocked/reading and post-relock checkpoints; attribute SQLCipher, reader buffers and encrypted mappings only when profiler evidence separates them. Keep heap captures local to the disposable environment.

Compare the median of the three runs and the worst observed peak. A repeatable peak decrease and recovery toward the initial settled footprint support a memory claim only if image quality, frame timing and cancellation consistency remain acceptable.
