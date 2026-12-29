# Gallery usability

## Album presentation

Long-press an album to pin or unpin it, open the reorder screen or reset the order. Drag from the handle or use the Move up and Move down buttons. Reordering is confined to the current group. The reorder list scrolls when a drag approaches its viewport edge.

Public album preferences store the MediaStore volume and bucket pair. Album ordering reads the existing newest-first results, places pinned albums first and applies the saved order where available. Newly discovered albums follow saved entries in their group. Missing buckets remain in the saved order so that removable volumes, temporarily empty folders and limited access can recover their positions. A successful in-app rename transfers the preferences to the bucket returned for the new path. A rename performed outside the app may produce a new bucket without a reliable link to its previous identity. Reset clears both pin and manual order. Favorites and Private Vault keep their separate entry points.

## Gestures and filters

The native photo pager applies second-tap vertical drag to the existing bounded image transform, keeping the second-tap point fixed where image edges allow it. Crossing touch slop suppresses the release-time double-tap toggle. Photo pinch and continuous zoom share the same transform and refinement pipeline. Videos keep their own double-tap and drag behaviors.

The public timeline is reused for Photos, filtered searches, device folders and Favorites. A density change records the media item beneath the pinch center and restores the item’s position after layout. The current density persists using the existing adaptive column preference. Vault keeps its separate grid preference.

Horizontal tab swipes use Flutter's gesture arena and exclude Android edge gesture insets, the filter strip and gallery selection surfaces. Neighbor tabs mount when first visited or revealed by a swipe. Canceled transitions keep the active destination and visited tabs preserve their state. The dock indicator follows the gesture using RTL-aware destination positions. The startup preference continues remembering the last Photos or Albums destination when configured.

Gallery settings offer a startup media filter, an optional remembered filter and a separate hide-videos switch. The last filter takes precedence when remembering is active. Selecting a default also applies it to the current timeline. Hidden videos are filtered at the MediaStore query boundary for public browsing. Album aggregation selects image rows so covers and counts reflect visible content, and video-only albums are absent. The Vault, file transfers, recovery tools and media files retain their own behavior.

## Device validation

Exercise both drag and accessible reordering, removable storage mount changes, manual album renames and permission changes. Check swipes from the center and system edges with gesture and three-button navigation. Check RTL, landscape, large-screen panes, screen reader actions and reduced motion. Exercise repeat zoom, pinch, swipe-to-dismiss, video seeking and Live Text with mixed media. Check cold and warm caches on a large library and compare frame pacing with RC.2 on 60, 90 and 120 Hz hardware.

### Comparing performance builds

Use the same Flutter build mode, device and synthetic gallery for an A/B comparison. Debug builds retain the Dart kernel, debug engine and unminified Android code. Profile builds compile Dart ahead of time and retain frame timing and profiling support. The RC.2 release APK is smaller because it uses release Flutter binaries together with R8 and resource shrinking.

When a local development build explicitly selects ARM64 or another ABI, Gradle packages JNI libraries for the selected ABI alongside the matching Flutter engine. The APK retains the existing development signing identity. An official release installation uses a different certificate and requires a separate test device or an isolated test environment for these artifacts.

Interactive swipes update the indicator independently of the dock's labels and glass layout. Neighbor pages retain browsing state but stop their tickers while inactive. The widget test verifies that the full navigation dock does not rebuild during six consecutive swipe frames.

## Moving media out of Private Vault

Select media in Private Vault and choose **Move out of Private Vault** in the selection menu. The same action is available for the current item in the private viewer. It publishes photos in Pictures/Nuvia and videos in Movies/Nuvia. The existing Export copies action keeps the encrypted originals.

Each item is streamed to a pending MediaStore file and read back for integrity verification before publication. Nuvia checks the published row and file length, then marks the matching Vault item for deletion under the existing authenticated storage lock. A cancelled export or one that fails verification leaves the Vault original. Interruption after publication can leave a public copy, so check both locations before retrying. If interrupted after the deletion marker commits, standard Vault recovery completes the encrypted object cleanup. Files moved out of Vault are available to other apps with Android media access.
