# Stage 2 media engine

Photos and Albums use the device's MediaStore. Android 10–12 uses read-only external storage permission. Android 13 uses separate image and video permissions. Android 14–16 supports selected media and reselection. Nuvia rechecks grants on foreground return and offers system Settings when Android can no longer prompt. Without access, no library query runs. Permissions are explained before the first prompt.

## Data flow

Kotlin queries the image and video collections on background workers, merges bounded pages by date added, ID and type, and returns volume-specific content URIs. Date taken is available as metadata when the provider exposes it. Albums are grouped by volume and bucket on demand with a narrow streaming cursor, retaining one cover and a count per album. Observer notifications are coalesced, and refreshed queries replace their first page. Changing the library while deep in the timeline can require scrolling back to the previous location. The grid remains chronologically ordered without date section headers.

The native thumbnail queue uses three workers, a maximum of 48 waiting requests, and an 8 MiB in-memory LRU. Requests share work by URI, size and modification time. Disposing a tile releases its request and its Flutter image cache entry. Android memory trim, library invalidation and backgrounding clear the native cache. There is no disk cache, media import or network transfer.

Discoverability depends on MediaStore indexing and permissions. Android ImageDecoder handles orientation and animates GIF and animated WebP when supported. The gallery identifies GIF by MIME type and does not infer WebP animation from MIME alone. Photos are decoded at a bounded display size for viewing. Video playback uses the device's Android decoder through VideoView. HEIC, AVIF, RAW previews, HDR, MOV, MKV, HEVC and AV1 vary by device and file. Unsupported or deleted items use a fallback. The basic viewer closes when it goes to the background.

## Device checklist

- Install the Actions debug APK on Android 10–12, 13, and 14–16 where available. Deny access, grant access, grant selected media, change the selection, and revoke access in Settings.
- Confirm real photos, videos and album covers appear. Open a camera album. Open a photo, pinch and pan, play and pause a video, and check a GIF and animated WebP on supported devices.
- Take a photo, download a video, then delete an item while Nuvia is open or backgrounded. Confirm Photos and Albums refresh and that a missing or unsupported item shows a fallback.
- Scroll a large library, change grid density, and switch tabs. Check for repeated items, stuck thumbnails or missed media. Profile frame pacing and memory on representative devices.
