# Stage 8B.2 playback, wallpaper and performance

## Video controls

The Stage 8B.1 Rotate button changed only the angle of the video surface. The screen orientation control now asks Android to lay out the whole viewer in Automatic, Portrait or Landscape. The public viewer handles orientation and window-size changes in place. The current player, surface, tracks and playback state survive the layout change. The player can still rotate the picture independently from Video options. The gallery resumes its own requested orientation when leaving the viewer. Android controls orientation in windows that disallow it.

Portrait uses a flat title with ellipsis, a distinct play button, a wide scrubber and a tool row that wraps at narrow widths. Landscape uses the same rendering session with side tools, centered transport and direct audio and subtitle buttons when space permits. Previous and next video resolve against the existing album, collection and filters on demand. The position label is omitted when the current neighbor window cannot establish an exact collection position. The viewer keeps the active Media3 decoder name in landscape where available.

The Aspect ratio control opens its own anchored menu. Original fits the whole picture, Fill crops while preserving proportions, and Stretch fills the view with non-uniform scale. 16:9, 4:3, 21:9, 1:1, 9:16 and a custom ratio crop inside the selected frame. Custom ratios must be positive and within 1:5 to 5:1. Reset restores Original. The subtitle overlay follows the displayed frame rather than the oversized crop content. These changes affect playback presentation only.

## Launcher icons

The eleven choices include the previous launcher artwork as Default and all ten supplied adaptive icons. The picker draws previews from those same Android resources when opened. The archive's marketing PNGs and SVG masters are excluded. The project supports Android 10 and later, so the supplied adaptive resources cover the minimum SDK. The monochrome artwork is shared by the ten pack icons where Android supports themed icons.

All aliases target the existing App Lock-protected activity. The activity remains resolvable for previously pinned explicit shortcuts. Android 13 and later apply the enabled states in one package-manager call. Earlier releases enable the incoming alias first and record a pending switch before changing any component. After an interruption, the next launch finishes that switch. HyperOS and other launchers can cache old icon images or shortcut positions, so their visual update may lag.

## Wallpaper

The public viewer opens an app-owned full-screen wallpaper preview. The source is rechecked against the public MediaStore identity and readable authorization before applying. Pinch, drag, reset and accessibility actions alter a normalized crop. Static previews use sampled images. The final static bitmap is decoded from the original image at the display crop and applied with the Android WallpaperManager to Home, Lock, or Both. Device policy can disable wallpaper changes.

Video preview plays the original video muted and looping. When the user continues, Nuvia stages a bounded, byte-for-byte copy in app-private no-backup storage and hands off to Android's live wallpaper picker. Android offers the destinations supported by that device. Nuvia accepts the picker’s successful result or a newly observable Nuvia wallpaper component. If Nuvia is already the wallpaper and an OEM picker returns an ambiguous result, the prior copy is retained. The wallpaper service reads the confirmed copy after app exit or restart. Frame cropping is performed on the output texture, so adjusting the frame does not transcode or modify the source file. The app allows videos up to 192 MB and 4K, with a 60 fps limit when Android exposes frame-rate metadata. Device codecs still determine what can play.

Only the visible wallpaper or its preview holds the live wallpaper playback lease. The engine releases the decoder and output when the surface goes away, when it is hidden, or when Android turns off the display. Audio and text decoding are disabled. Cancelling leaves any confirmed copy intact and discards the staged candidate. Replacing a confirmed Nuvia video deletes the previous copy. Stale staged files are pruned on a later wallpaper operation. The app's wallpaper entry point rejects private and external-provider content. Private Vault media requires its separate explicit export before it can be used as public wallpaper.

## Supplied device captures

Stage 8B recorded 184.028 seconds. The latest Stage 8B.1 capture recorded 154.288 seconds. These observations came from different workloads.

| Metric | Stage 8B | Stage 8B.1 |
| --- | ---: | ---: |
| Flutter thumbnail-display p99 | 261.640 ms | 96.023 ms |
| Native public thumbnail p99 | 226.608 ms | 79.269 ms |
| Public thumbnail queue p99 | 170.625 ms | 62.407 ms |
| Estimated Flutter over-budget frames | 5.51% | 4.49% |
| Dropped FrameMetrics callbacks | 74 | 0 |
| Flutter UI p95 | 2.801 ms | 5.807 ms |
| Flutter raster p95 | 5.390 ms | 7.349 ms |
| Foreground mean process CPU, one core | 44.96% | 69.30% |
| Foreground peak sampled PSS | 467,717 KiB | 810,967 KiB |
| Foreground peak sampled managed heap | 73,698,464 B | 129,096,672 B |
| Public thumbnail cache hit rate | 67.03% | 57.16% |

The latest report has 906 public misses, 580 completions, 72 failures and 254 cancellations. Private Vault has 59 misses, 15 completions, 44 failures, zero cancellations and 54 cache hits. The old failure bucket does not identify the affected codec or operation. The earlier encrypted catalog thumbnail table is legacy storage. The current grid generates size-appropriate previews from the authenticated originals and caches them in memory. It does not display the legacy entries.

New outcomes distinguish source I/O, malformed or truncated images, integrity failures, reader contention, video-source setup and frame retrieval. For proxy-source I/O failures on small images, the vault retries via a bounded authenticated buffer and clears it after decoding. Video preview retrieval retries a bounded first-frame request if Android has no default preview. A busy reader receives one deferred retry. These counts contain no filenames, media IDs, content or exception messages.

Viewer inspection found that neighboring video previews could activate frame extraction while the main player was decoding. Speculative video extraction now waits until there is no active viewer video. The still-preview cache is trimmed to a small bounded budget when video opens. Media3 uses a separate encoded read-ahead target of 24 MiB for viewing and 10 MiB for wallpaper. These targets exclude codec and GPU buffers. Wallpaper work initializes on demand. The largest PSS sample cannot be attributed to a leak or to one screen from the aggregate report.

## Startup recording

The previous capture held an Activity entry with all later fields empty and no launch identifier. That record could be returned as a stored timing snapshot with no way to tell its capture or completion state. The earlier native recorder was owned by Flutter channel registration. Native collection now begins at Android Activity entry and continues independently of the engine. Flutter's native renderer listener and framework messages record their own milestones. The channel validates a fresh random launch ID so an old engine or pending callback cannot mark the wrong capture. Reports show recording, complete, incomplete, interrupted or legacy status. An empty library, blocked permission, or an already visible thumbnail may leave the thumbnail milestone empty.

For a cold capture, open **Settings → Preferences → Performance diagnostics → Record next launch**. Wait for **Next launch armed**. Open Android Settings, select Nuvia, tap **Force stop**, then reopen Nuvia from its launcher icon. Unlock App Lock if enabled and wait for gallery content. Copy the launch report and check its session ID and status. For comparable resource captures, replay the same media, cache state, routes and duration. No uninstall or data clearing is needed.

## Device review

Use a disposable installation or synthetic media for destructive and security fixtures. On the POCO F6, install the version 15 profile APK over the same-signed version 14 and verify the gallery and vault open. Rotate a playing and paused video, change aspect and subtitles, and verify keyboard, Back and playback lock. Switch every icon including Default and reopen with App Lock. Apply a photo to each destination that Android permits. Confirm and cancel a video wallpaper and verify that the muted wallpaper survives restart and releases playback when hidden. Review native layouts at large text, in portrait and in landscape with a cutout. Collect matching performance and cold-launch reports on the device.

References for platform behavior [Android runtime changes](https://developer.android.com/guide/topics/resources/runtime-changes), [PackageManager component state](https://developer.android.com/reference/android/content/pm/PackageManager#setComponentEnabledSettings(java.util.List)), and [WallpaperService.Engine](https://developer.android.com/reference/android/service/wallpaper/WallpaperService.Engine).
