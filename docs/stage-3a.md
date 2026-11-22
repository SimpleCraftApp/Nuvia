# Stage 3A gallery organization

Photos has a compact organization sheet for sort, date grouping and preferred columns. Preferences persist through the existing Android settings store. Two-finger pinch changes one density step per crossed threshold, suppresses media taps during the gesture, and keeps the visible row anchored without animating the entire grid. The preferred column count is constrained by available width. Albums retain their device bucket and volume identities and their existing album density control.

## Ordering and grouping

The native repository runs keyset queries on permitted image and video collections, merges only bounded page candidates, and reverses the same compound ordering to fetch earlier pages. Missing values sort last. Date taken falls back to date added when capture time is missing, nonpositive, or outside the supported timestamp range. Filename order uses MediaStore's binary, case-sensitive name order. All modes break ties by descending MediaStore ID and media type. A photo's location in the window can change if its ordering metadata is edited.

Day, month and year sections use local device dates and Flutter's locale formatting. English day labels include Today and Yesterday. One layout pass per visible data window establishes section boundaries and row offsets independently of native page boundaries. Non-date order is flat. The grid builds rows lazily and uses the existing native thumbnail pipeline.

## Restoration and performance

Each open timeline retains up to 480 media records and pages in both directions. An anchor records the first media item of the visible row and fractional offset. Refresh fetches a bounded window around the anchor's ordering key. If the item was deleted or is inaccessible, the nearby successor or predecessor takes its place. Density and grouping changes preserve the visible anchor; changing sort starts at that sort's first item. Tab switches preserve the mounted timeline. No scroll position is written to disk across process restarts.

Capture-date sorting queries valid capture timestamps and fallback add dates separately. Windows around an anchor can require multiple bounded provider reads, and a provider may scan or sort more rows internally when its indexes cannot satisfy an ordering. Large-library latency, fast fling continuity, thumbnail frame pacing, permission transitions and gesture feel require physical-device testing.

## Device verification

- Test all sort directions with mixed photos and videos, tied filenames and sizes, and files without capture dates.
- Scroll across page boundaries in day, month and year views. Check a non-English locale and media around local midnight.
- Pinch at the ends of the column range, rotate the phone, and verify the visible group stays in place. No item should open from a pinch.
- Open and close a photo, switch tabs, background the app and change the library from another app. Delete the top visible item and verify restoration near its neighbor.
- Recheck device albums and partial-photo access. Measure scroll, sort latency and memory with a large library on representative devices.
