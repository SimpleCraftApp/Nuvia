# Stage 8B startup and resource performance

The reference is Stage 8A.1, version code 12, source b71456a7 and 52,140,921 bytes. The merged main source tree is identical. Both comparison APKs use ARM64 Flutter profile builds and the existing local signer.

## Verified work on startup and lifecycle paths

| Area | Source finding | Change |
| --- | --- | --- |
| First destination | Both gallery tabs were constructed at startup. Photos could request a page while Albums was the saved destination. Photos could also trigger an offscreen Albums scan after its first thumbnail. | Mount each destination on first use and retain it thereafter. The first visit to Albums still needs its existing device-folder query. Subsequent eligible queries retain Stage 8A snapshot reuse. |
| Native startup | Creating the media-management object submitted file cleanup to a gallery worker before browsing started. Creating the storage bridge resolved disk-cache and scan objects even when Settings was unopened. Vault entrance presentation could start credential-service work before the first Flutter frame. | Schedule restart share cleanup after a foreground delay and retain expiry enforcement, share-time pruning and the existing post-share cleanup. Create storage tools on demand. Fetch Vault entrance presentation after the first Flutter frame. App Lock authorization, encrypted access and runtime permission checks keep their original gate. |
| Appearance | Changes such as gallery density reconstructed both theme objects although their visual inputs were unchanged. | Reuse the existing theme objects until their relevant appearance, font, scale, AMOLED or accent inputs change. Load saved appearance before the first Flutter frame. |
| Background work | Thumbnail dispatch and per-notification invalidation could continue after the full-access gallery stopped. A UI-hidden memory callback cleared all public thumbnail bytes. | Pause admission while the gallery is offscreen, allow existing work to settle, and apply a bounded batch of observer changes before resuming. Trim the encoded cache to half its budget when the UI hides and evict it under stronger memory pressure. Actual authorization loss and limited-access backgrounding still clear protected state. |
| Native viewer | Optional filename and Favorite identity reads were separate MediaStore queries. A decode that lost a page race could leave an unpublished bitmap for later garbage collection. Fixed-pool threads could remain resident during inactivity. | Read those columns together, explicitly release unpublished buffers and let idle viewer, gallery and Vault workers time out. Keep the current renderer, prefetched window, decoded quality, Media3, playback and region-decode paths. |

The fully hidden floating dock already skips paint at zero opacity, and the blur is clipped to its capsule during visible frames. The stage preserves this path. There is no device GPU trace to justify further changes. Existing partial-permission checks, scroll restoration, Vault credentials, decoded-cache authorization and screen protections remain in use.

## Local comparison

A synthetic Flutter test replayed both saved startup destinations with the same two media rows, thumbnail bytes and a 700 ms test-clock advance. These counts are bridge requests from the harness rather than device timings.

| Saved destination | Stage 8A.1 photo pages / album queries | Stage 8B photo pages / album queries |
| --- | --- | --- |
| Photos | 1 / 1 | 1 / 0 |
| Albums | 1 / 1 | 0 / 1 |

Native permissions, actual MediaStore latency, time to first content, GPU load, resource usage and frame pacing still need an Android device. APK sizes can be compared locally.

## Record and compare on Android

Open **Settings → Preferences → Performance diagnostics** in a profile APK. The controls are disabled by default until you start a sample or arm a launch.

- For startup, tap **Record next launch**. For a cold process, use Android App info to force stop Nuvia and reopen it from the launcher. For a warm activity, close Nuvia from its root screen and reopen it while Android still retains the process, if it does. For a hot return, go Home and reopen the existing activity. Copy the launch report from the same page after each run.
- Reports label the path observed by the app. The cold reference uses Android process-start uptime. Warm and hot reports use activity callback entry. These are app-side timings. They exclude launcher time before those boundaries. With App Lock enabled, gallery-content milestones include the time it took to authenticate. A hot return that reuses already displayed pixels can have no new thumbnail event. A missing event is reported as null.
- For resources and rendering, tap **Start**. Measure idle browsing, a background interval of at least 10 seconds, a controlled scroll and a fast fling, viewer open and close, sustained video and animated playback, and authorized Vault browsing in separate runs. Tap **Stop** and **Copy report**. CPU is process CPU time expressed relative to one logical core, so it can exceed 100 percent. Memory peaks are maxima among the two-second process PSS and managed-heap samples. Foreground and background are classified by resumed app activities. Intervals spanning a state change are omitted from CPU rates.
- Use the same synthetic collection, display refresh policy, grid density, temperatures and cache conditions. Start with the version 12 diagnostic APK if the phone still has version 12. Install version 13 afterward over the same signing identity. If version 13 is already installed, keep its data and use another disposable Android profile or device for the baseline. No uninstall, data clear or downgrade is required. See the [synthetic media procedure](stage-8a-performance.md).
- Cold startup on an existing install does not represent first-install startup. Check first-install and App Lock setup on a disposable test installation only. Repeat comparable runs and report medians and tails. Use the existing Flutter and Android timing summaries for p95 and p99. Display refresh rate, Flutter frame work and Android window frame work are separate measurements.

## Android profiles

AGP 8.7 can consume Android Baseline and Startup Profiles. Baseline Profiles guide ART compilation of native app and library bytecode, and Startup Profiles guide build-time DEX layout. The Flutter application already uses its own precompiled ARM64 AOT binary. Android profile rules do not tune Dart AOT instructions. The installed SDK has no emulator and the project has no Macrobenchmark module. This change adds no generated app profile rules and leaves the toolchain unchanged.

When a physical test target is available, use Android Macrobenchmark to generate app-specific profiles from startup, Photos, Albums, photo and video viewing and Settings. Include an authenticated Vault journey on a disposable instance with synthetic media, with no credential data in the profile or reports. Compare identical APK modes. [Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/overview) · [Startup Profiles](https://developer.android.com/topic/performance/startupprofiles/overview) · [Android startup timing](https://developer.android.com/topic/performance/vitals/launch-time)
