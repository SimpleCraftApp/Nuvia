# Stage 8B.1 reliability and playback

## Behavior changes

- **Biometrics.** App Lock and Private Vault previously required separate enrollment for biometric unlock and recovery. Each settings page now presents one confirmation followed by verification of its current credential. A fresh setup takes two strong Android biometric prompts because unlock and recovery use separate per-use Keystore keys. Both new bindings are committed together. Existing unlock-only or recovery-only users keep the working binding and explicitly enroll the missing capability. Turning biometrics off clears both bindings for that lock. A biometric credential reset replaces the forgotten PIN or pattern and clears both enrollments. The new credential must unlock the app or vault before re-enrollment. The encrypted media, catalog, and backup keys retain their existing format.
- **Open with.** Android can launch the native viewer directly for supported content URIs. The exported entry point reads the action, data URI and media MIME type. Internal gallery and Vault extras have no effect. Nuvia enforces App Lock before resolving or reading media and checks the URI grant or existing MediaStore access. The external viewer opens a single item with playback and viewing controls. Back returns to the caller. Gallery actions stay on the internal gallery entry point.
- **Fast scroll.** The old November badge was an always-rendered timeline control. Its presence depended on loaded month offsets, which could exist with grouping set to None. The new handle expands during drag and shows a transient date for chronological groups or a position for flat and non-date views. Tapping it can still open the loaded-date chooser. Public seeking covers the loaded scroll range and retains normal pagination. The Vault rail reports position within the current encrypted page. Both targets reserve space for the floating navigation.
- **Video.** The viewer has dedicated transport controls, landscape audio and subtitle buttons, and access to fit, rotation, speed, repeat and fullscreen controls. Decoder text comes from Media3’s active decoder callback. The playback lock suppresses ordinary player controls and paging. Tap the video to reveal **Slide to unlock**, then drag the lock or activate the accessible unlock button. Android Back and Vault revocation still work. Public videos accept SRT, WebVTT, ASS, SSA and TTML sidecars up to 4 MB through the Android document picker. The association stays with the active video in the viewer. Embedded tracks and Off remain available. A failing sidecar is removed and the player prepares the original video again. The private player uses embedded tracks and its existing authenticated data source.
- **Launch reports.** Startup recording now schedules the first Flutter frame during initialization, buffers early framework events while checking whether recording is armed, and accepts milestones until the collection window ends. Native timing is relative to Android uptime, with eligibility based on the Activity’s start. The latest timing report is retained in the profile build’s app preferences. App Lock authorization time is separate from gallery content. A hot return that reuses already displayed content can still have no new thumbnail event.

## Findings from the supplied measurement

| Metric | Earlier capture | Later capture |
| --- | ---: | ---: |
| Duration | 75.301 s | 184.028 s |
| Flutter raster p95 | 10.052 ms | 5.390 ms |
| Flutter raster p99 | 16.997 ms | 9.021 ms |
| Native window p95 | 21.527 ms | 10.911 ms |
| Estimated Flutter over-budget work | 6.75% | 5.51% |
| Public native thumbnail p99 | 84.113 ms | 226.608 ms |
| Public queue-wait p99 | 64.991 ms | 170.625 ms |
| Public failed thumbnail requests | 4 | 20 |

The captures used different workloads and durations. The later public thumbnail queue reached 12 pending requests, up from 8, and the slower tail appeared in both queue wait and total time. The aggregates cannot isolate queue contention, workload changes and codec failures. The request priority and decode budgets from Stage 8A remain in use.

Private thumbnail instrumentation recorded 54 misses, 11 completions, 43 failures, zero cancellations and 10 cache hits. Several paths collapsed exceptions or a missing preview into the same count. The new report distinguishes recycled or superseded requests, session end, queue rejection, unavailable media, unsupported formats, no preview, memory pressure and decoder errors. A ticket records one terminal result. The original 43 failures cannot be assigned retrospectively. The report holds counts and timings without media identifiers.

The later process sample recorded foreground PSS of 327,190 KiB at the last sample and 467,717 KiB at the sampled peak. Background last PSS was 375,795 KiB. CPU averaged 44.96% of one core in the foreground and 1.31% in the background. These samples cannot establish a leak or sustained idle cost. The Flutter report now identifies keep-alive cache bytes and separately counts live and pending images. Android resource sampling runs on a separate worker from FrameMetrics so a PSS read cannot block the frame callback handler. The previous 74 dropped callbacks still require a comparable follow-up recording.

## Physical-device verification

Use synthetic media and disposable credentials for enrollment and recovery checks. Keep the current installation and install the newer signed APK over version code 13.

1. Open a photo and video from HyperOS File Manager with App Lock on and off. Check Android’s chooser, cold and warm launch, expired grants, and Back to File Manager.
2. Test biometric enrollment, cancellation, legacy unlock-only migration and disabling on App Lock and Private Vault independently. Reset a test PIN and pattern and verify the replacement credential opens the original synthetic vault files.
3. In Photos, switch among None, Day, Month and Year and between date and filename sorting. Drag, cancel and release the fast-scroll handle. In Private Vault, repeat within a loaded page and lock during thumbnail decoding.
4. Play a video in portrait and landscape. Test scrubbing, repeat, control lock, short and completed unlock drags, the accessible unlock action and Android Back. Add, switch, turn off and remove a subtitle. Try an unreadable sidecar and confirm the clip can resume with its prior playback options.
5. Record cold, warm and hot launches and compare thumbnail tails and memory using the same collection, grid, interactions, recording durations and cache conditions. Review playback layout and capture native screenshots and video on a device. Windows Flutter theme renders do not exercise the Kotlin viewer.
