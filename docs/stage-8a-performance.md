# Stage 8A gallery performance

The comparison baseline is the signed Stage 7F.3 ARM64 profile APK from source `5c92947c`, version code 10 and size 52,003,717 bytes. Main contains the identical source tree after PR #28. The separate diagnostic baseline adds only the same opt-in measurement interface and counters. Its scheduler, cache behavior, media queries and gallery cells remain those of Stage 7F.3.

## Findings from code inspection

| Area | Baseline behavior | Stage 8A |
| --- | --- | --- |
| Public queue | Three FIFO workers can be busy with speculative requests already behind the viewport. | Visible requests outrank ahead, nearby and other work. One or two workers are admitted according to device memory class and available cores. At most one speculative decode and one video decode are active. The queue holds up to 48 waiting jobs and can replace lower-priority waiting work. |
| Thumbnail lifetime | One MediaStore notification clears the entire public byte cache. | Specific item notifications invalidate the affected identity and all of its resolutions, including the MediaStore Files alias. Broad or unknown notifications still clear the cache. Keys include volume-qualified URI, dimensions, date modified and generation modified where supported. |
| Albums | A library session change can request another full device-folder scan. | A bounded folder snapshot can be reused for full access while the observer is active. Actual media or permission changes discard it. The initial folder scan still runs off the main thread. |
| Private gallery | Each GridView bind constructs the cell again and queries the catalog for MIME metadata that media rows already supply. | Rebind existing cells and clear old image and listener associations. Use the row MIME type for ordinary tiles. Encrypted album cover identity remains distinct. Low-memory devices use one private worker. |

Existing directional deferral, scroll physics, stable grid keys, timeline grouping, paginated query windows and gallery scroll anchors remain in use. Existing viewport-size selection, public JPEG encoding quality and authenticated private decoding remain in place. GIFs, WebP and videos still take the provider's representative thumbnail path on the public grid. Static thumbnails use the existing private decoder in the Vault. Animated playback remains in the media viewer. Android still controls display refresh, and the floating navigation retains its bounded clip and configured blur.

The public encoded thumbnail cache is capped at 8 MiB (4 MiB on low-memory devices), including its per-entry budget. The private decoded cache is capped at 12 MiB and scoped to the authorized gallery session. Permission and App Lock gates still clear public work when access changes. Private callbacks validate the session and the cell binding before displaying data. Device memory pressure still clears the caches. There is no second app-managed disk cache.

## Repeatable device comparison

The generator uses Python and Pillow with animated WebP support. Run these from the repository root:

```powershell
python tools/generate_performance_media.py C:/Temp/NuviaPerf-1k --count 1000
python tools/generate_performance_media.py C:/Temp/NuviaPerf-10k --count 10000
```

Copy the ten NuviaPerf media folders to the device through a file manager, then wait for scanning to finish. Generated collections include a fixed mix of JPEG, EXIF-rotated JPEG, large images, GIF, animated WebP and the repository's synthetic Matroska video. The manifest lists the mix, known fixture hashes and actual size. Existing photo libraries and credentials are unnecessary. Import a small fixture subset into a disposable test Vault for the private pass.

In a profile test build, open **Settings â†’ Preferences â†’ Performance diagnostics**. Start, return to Photos or Albums, perform a single workload, return to the page, then stop and copy the report. Reset discards the current sample. Record each workload three times on each build, with the same grid density, system refresh setting, theme and device temperature. Keep settings and viewer transitions out of the measured path where practical. Their frames are included if they occur during the session.

- For a cold-process pass, force stop and restart the app before recording. Android's media provider may still have a warm system cache. For a warm pass, scroll back over the same region.
- Run a controlled downward scroll, then fast flings with reversals. Run separate album, viewer-return and authorized Vault passes. Repeat for both fixture sizes when device storage permits.
- Check that images retain detail and orientation, stills have no wrong tiles after reversing or switching albums, videos and animated formats open normally, and lock conceals private tiles immediately.
- Keep Power Saver, display setting and other active apps consistent. Use synthetic media for Vault verification, and install the APK manually without attaching the device.

The report includes recent sample percentiles (up to 2,048 per series), over-budget estimates from Flutter UI and raster work, Android window metrics, decode queue wait, request latency, cache counts and a process memory snapshot. Android 31+ reports the proportion of window frame durations exceeding a known deadline. Unsupported deadlines are left unavailable. A missing metric and a zero count are distinct. Dropped metric notifications are reported separately. Flutter timings are engine work, and native window timings are platform work. Neither is presented FPS. Very short sessions may lose Flutter's final batched report. Use longer repeated runs for comparisons.

Decode telemetry reports native results, and the Flutter thumbnail timing ends at the first Flutter image frame callback. Private telemetry contains aggregate counts and durations. The report collects no filenames, paths, album names, credentials or media contents. Recording defaults to off and the controls are available only in profile builds.

## Validation boundary

Local source checks and synthetic rendering validate behavior under the test harness. Device measurements for missed-frame estimates, p95 and p99 timing, real thumbnail display latency, cache hit rate and memory remain pending. The approved gallery style and dimensions were checked with the same synthetic Flutter fixtures. Native thumbnail output and permission behavior require instrumentation or manual testing on Android. Use the version-code 10 diagnostic baseline before installing the version-code 11 test APK on the same device profile. If the newer APK is already installed, use a separate disposable device for baseline measurements.


## Stage 8A.1 behavior

Vault photo cells use the actual GridView column width for their covers. Layout and attachment changes update the thumbnail request for its current physical-pixel bounds. A recycled view receives a result only if its authorized binding and measured size still match. Album footers measure both text lines using the selected font and text scale.

Pinch in the Vault Photos grid or a nested album to choose a supported density. The gesture settles on release around the media nearest the focal point. The grid reuses its cells and can paint an already authorized thumbnail from the preceding density while the new size loads. The ordinary gallery keeps a separate preference.

The floating dock hides after a downward browsing movement and returns after a shorter reverse movement. It keeps its layout footprint and uses the configured height and safe area. Search, selection, the top of the grid and destination changes restore access to the dock. **Disable bottom bar auto hide** in Navigation Bar settings keeps it visible. Reduced motion changes visibility immediately.

For an 8A versus 8A.1 comparison, record the same public and Vault browse sequence at the same density with auto-hide disabled on the newer build. Then measure another run with auto-hide enabled, including repeated reversals and a Vault pinch. Check portrait, landscape, and square fixtures, plus a long album name at high Android text scale. Native frame timings, warm cache behavior and real-device thumbnail rendering still need measurements on the POCO F6.
