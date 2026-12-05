# Foldable and large-screen adaptive foundation

This branch starts from main at `965f9afd7b4ead83183a8ef81ca2dc7ea12fce84`, the merge of PR #35. The accepted device reference is version 33 from `a76aacfd`. The decoder routes, authenticated Vault readers, cache budgets, worker limits and bounded animated-WebP thumbnail input still use that implementation.

## Layout and state

- **Flutter shell.** Photos, Albums, album contents, Settings and their routes share a single mounted Navigator. A separating hinge or half-open fold limits the shell to the largest contiguous pane. Equal panes select the upper or logical leading pane. Dialogs use its local geometry, safe areas and keyboard insets. Fluid V4 converts its source coordinates from the app view to the Navigator overlay. Large Settings screens retain their readable content cap, and short picker viewports can scroll to the title and actions.
- **Gallery density.** Photos and Vault keep independent saved 2–5 column preferences. Width determines capacity, up to nine displayed columns. Very narrow panes can use one column. A window resize does not write preferences. Photos reuses the retained gallery session and item/fraction anchor. Vault reevaluates column count on the existing grid, restores the first visible item and top offset, and preserves the adapter, search, album/page and selection. Vault album columns adapt independently. Private thumbnail scheduling and limits do not depend on effective column count.
- **Native layout.** The viewer, external viewer, Vault, wallpaper preview, editor and App Lock settings measure their current content in a shared native frame. The frame deals only with separating or fully occluding folds. It reuses the pinned WindowManager 1.2.0 artifact already supplied transitively by Flutter. Vault adjusts the header, search position, grid and dock from measured bounds. Credential and security forms have centered readable widths, and pattern actions can stack as width changes. Native app-owned media details, Vault sheets, playback dialogs and recovery guidance follow the active pane.
- **Viewer and editor.** Window changes invalidate transient gestures and obsolete morph origins. They do not start a second player or replace its renderer on a handled resize. Existing public playback, zoom, crop, and editor recreation paths still own their state. The fullscreen orientation action is available on compact single-window displays. Large configurations and multi-window use Android's window orientation. Media fit, crop, timeline direction and the geometry of credential patterns follow existing behavior.
- **Privacy and lifecycle.** A handled resize in an active session retains permitted in-memory navigation and display state. The App Lock challenge stays in a separate view above concealed content. Its secure flags, back handling and gate callbacks still belong to App Lock. Vault backgrounding, session expiry, screen lock and activity recreation retain their established revocation, secure-window and reauthentication paths. No private labels, media IDs, credentials, decryption keys, pixels or authorization are added to saved-state bundles. The public viewer does not pause simply because the window loses focus. Existing Activity pause/stop and audio-focus handling applies when Android actually pauses or stops it. Wallpaper preview has its own existing pause policy. Test split-screen focus changes on the target OEM.

## Android adaptive-ready applicability

| Requirement ID | Coverage and remaining evidence |
| --- | --- |
| `Config_Changes` | Flutter routes and selection are exercised across compact, square, 4:3, landscape and narrow constraints in widget tests. Native window changes keep the current views, with focused grid instrumentation available. Execute `T-Config_Orientation` and `T-Config_State` on Android using Photos, Albums, Search, Settings, both viewers, Vault, App Lock, editor and wallpaper. |
| `Config_Combinations` | Hinge and tabletop geometry have automated coverage. Execute `T-Config_Combinations` with repeated open/fold, rotation, divider dragging, keyboard visibility and a return to the original viewport. |
| `Multi-Window_Functionality` | The manifest permits resizing on the primary activities. Compact-only orientation requests, measured viewport controls and the existing public viewer state support the layout path. Execute `T-Multi-Window_Functionality` with a still image at zoom, paused and playing video, animated WebP, Vault grid and editing controls. |
| `Multi-Resume` | The public viewer keeps permission and audio-focus boundaries and has no focus-loss pause callback. Android's actual pause applies existing behavior. Vault pause and recreation intentionally retain reauthentication/concealment policy. Execute `T-Multi-Window_Focus` and `T-Multi-Window_Resources` with another resumed app, overlapping audio and actual backgrounding. Confirm one active decoder per viewer and expected settlement. |
| `Camera_Preview` | Inapplicable to Nuvia. It does not acquire camera preview frames. |
| `Media_Projection` | Inapplicable to Nuvia. It does not capture or share the Android display. |
| `Keyboard_Input` | Ordinary Flutter text fields and native EditTexts keep standard focus/IME paths. Verify `T-Keyboard_Input` including connect/disconnect while typing in gallery/Vault search and the playback aspect-ratio form. |
| `Mouse_Trackpad_Basic` | Native grids use Android View input. Flutter limits the two-touch density gesture to touch pointers. Verify `T-Mouse_Trackpad_Basic` click, long-press equivalents, scroll, focus visibility and list selection. |
| `Stylus_Basic` | Existing View and Flutter controls can receive normal pointer input. Verify `T-Stylus_Basic` including gallery selection and editor crop. |
| `Stylus_Text_Input` | The pinned Flutter framework defaults ordinary EditableText handwriting on. Ordinary supported native EditTexts use the platform input path. Verify `T-Stylus_Text_Input` on Android with a handwriting-capable IME. PIN, recovery verification and pattern controls retain their existing security input behavior. |

[Android Tier 3 requirements](https://developer.android.com/develop/adaptive-apps/quality-guidelines/adaptive-app-quality/tier-3) · [Google Play adaptive quality standards](https://developer.android.com/blog/posts/google-play-adaptive-quality-standards) · [Android multi-window guidance](https://developer.android.com/develop/ui/views/layout/support-multi-window-mode) · [Flutter adaptive and responsive guidance](https://docs.flutter.dev/ui/adaptive-responsive/general)

## Scope of validation

The established toolchain is Flutter 3.29.3, Dart 3.7.2, Android Gradle Plugin 8.7.0, Gradle 8.10.2 and Kotlin 2.1.21. Android min SDK is 29, with compile SDK and target SDK 35. API 37 testing remains separate. Include mandatory expanded-window behavior, orientation handling, process memory behavior and new input modes in that pass. [Android 17 behavior changes](https://developer.android.com/about/versions/17/behavior-changes-all)

The automated viewport cases use Flutter widget tests, including a live hinge shift with a focused Fluid text field. Native hinge selection and column calculations run on the JVM. The native adapter retention and scroll-anchor scenario is an Android instrumentation test and needs a device to execute. Flutter widget dimensions do not substitute for Android fold postures, graphics playback or lifecycle tests.

- Flutter formatting and analysis passed. The Flutter suite passed 72 tests.
- Android JVM tests passed 110 tests. The Android instrumentation APK compiled successfully.
- Localization verification passed for 15 locales, 396 Flutter messages and 589 Android resources.
- The signed test build used the ARM64 profile configuration and version code 34.

The local ADB inventory had no connected device, and the configured SDK had no Android emulator or installed foldable image. Consequently Android runtime tests and real 1:1 unfolded, 4:3 unfolded and 10:16 portrait outer-display screenshots are pending. Repeat with synthetic content on those displays and on a tablet. Toggle increased font size and Arabic during the review. Verify action reachability while the keyboard is open, and exercise mouse, trackpad, stylus and handwriting on hardware that supports them. In the wallpaper preview and editor, also check crop framing and narrow-window action visibility. Use secure UI only where appropriate. The evidence here is insufficient to claim Tier 3 compliance.

## Poco F6 in-place smoke check

1. Install the signed profile APK over version 33 with the Android package installer. Verify version 34 and that the existing gallery, settings, selected Veil icon, App Lock and Vault still open.
2. Select a photo and scroll well into Photos. Rotate and enter split-screen, drag the divider and return. Confirm the selected item, current section and saved column setting survive. Repeat with a search and an open album.
3. While a video plays, move focus to the other split-screen app. Check audio focus, then pause the video, resize again and check the position and paused state. Repeat with a zoomed still and the previously approved large WebP.
4. Unlock Vault, start a search, resize with the keyboard visible and verify media and actions stay in the active pane while the session remains authorized. Lock the device and return. Check that Vault requires authorization as configured and that no private frame or label is exposed while locked.
