# Stage 8E.3C large-library performance

Base `df7fa8e9aa9a77dada0d58ddfeeb3f9d1fda9dc3` is main after PR #48. Comparisons use the v53 query and scan shapes and the existing v53 signed ARM64 release. The local SDK had no connected device or installed emulator. See [8E.3A](stage-8e3a-performance-audit.md) and [8E.3B](stage-8e3b-resource-lifecycle.md) for the prior baselines.

## Duplicate Finder

The old scanner decoded every retained same-prefix snapshot on each new file. The new scratch database enforces one unhashed keeper per prefix. The first file defers its full hash. When a peer appears, the scan promotes that one candidate, stores its full digest, and probes the `(prefix,digest)` index. Only full-digest matches reach the existing streaming byte comparison. A deferred file that can no longer be read is skipped. The media snapshot, including the video duration, still participates in retaining a keeper and verifying a selection before Android consent. This removes quadratic candidate enumeration for the common-prefix, distinct-full-digest case. A true full-digest collision still requires checking its candidates byte for byte.

Every active scratch database and its sidecars are excluded from the existing cache-cleanup list. The registration spans the running scan and the displayed result. Interrupted scans delete their database on cancellation or failure, including cancellation at the last progress callback. Result pages pass a cancellation signal to SQLite. Process death leaves only a disposable index eligible for the existing cache cleanup. The cleanup still targets the specific scan filenames within the app cache.

### Host duplicate benchmark

Run `python tools/benchmark_duplicate_scan.py`. The matching v53 10,000-record run used `--sizes 10000 --legacy-limit 10000`. The harness uses desktop Python and SQLite 3.49.1, deterministic in-memory payloads, and a temporary disk database. Every file shares the first 8,192 bytes and differs in its four-byte suffix. Bytes hashed include both partial and full SHA-256 passes. Candidate visits count materialized metadata rows, excluding index existence checks. Scratch samples measure database and journal files around the commit. Memory is process peak working set, including Python and SQLite.

| Records | Scan | Candidate snapshots | Bytes hashed | Elapsed | Scratch bytes observed | Peak working set bytes |
| ---: | --- | ---: | ---: | ---: | ---: | ---: |
| 1,000 | v53 | 499,500 | 16,388,000 | 771.16 ms | 475,136 | 22,396,928 |
| 1,000 | Indexed | 1 | 16,388,000 | 22.62 ms | 479,232 | 22,556,672 |
| 10,000 | v53 | 49,995,000 | 163,880,000 | 106,414.18 ms | 4,527,616 | 24,125,440 |
| 10,000 | Indexed | 1 | 163,880,000 | 164.55 ms | 4,530,176 | 24,334,336 |
| 50,000 | Indexed | 1 | 819,400,000 | 934.94 ms | 23,285,760 | 24,399,872 |

The v53 scan would materialize 1,249,975,000 snapshots on the same 50,000-record fixture by the sum of the preceding candidate counts. Its full 50,000-record time, scratch size and host memory were not measured. The fixture intentionally isolates candidate enumeration. Provider I/O, Android cursor behavior, true-duplicate verification and cancellation latency require Android measurement. The scan does the same hashing work on this fixture, with a small measured increase in host scratch and working set at the matched sizes.

## Private Vault catalog

Sequential grid pages seek by sort value and stable ID in either direction. Numeric sorts use row-value ranges. Name order adds a matching leading range with SQLite NOCASE collation so the planner can seek within the existing index. The complete key still resolves ties. Mixed folders retain album-first positional paging. Existing bookmarked page loads, viewer jumps and destination-folder pickers retain their positional queries. Search, Favorites and parent filters use the existing predicates before choosing a page.

An additive revision counter and triggers live inside the encrypted catalog. Item inserts, updates and removals advance it transactionally. Thumbnail writes leave it alone. Page turns check the revision while holding the existing authenticated storage lock. A changed catalog restarts at the first page of the current filter and sort, discarding old boundaries. The key, storage format of media and backup formats are preserved. [SQLite row-value pagination](https://www.sqlite.org/rowvalue.html#scrolling_window_queries)

The thumbnail table stores one encrypted derivative per item with a 128 KiB logical payload cap and deletion cascades for its owning row. At 1,000, 10,000 and 50,000 maximum-size derivatives, the corresponding logical ceilings are 131,072,000, 1,310,720,000 and 6,553,600,000 bytes before SQLCipher page overhead. These are upper bounds. Measuring encrypted derivative byte totals, database pages and device storage behavior is required before introducing eviction or compaction. [Prior thumbnail audit](stage-8e3a-performance-audit.md#medium--encrypted-vault-derivatives-have-a-per-thumbnail-limit-and-no-aggregate-disk-budget)

### Host Vault benchmark

Run `python tools/audit_performance.py sqlite --sizes 1000 10000 50000`. The harness matches each deep seek result to its corresponding OFFSET result, reports the query plan, and measures nine warmed executions. The figures use desktop SQLite and global media queries. Scoped, mixed, filtered and encrypted Android workloads need device measurements.

| Sort | 1,000 OFFSET → seek (ms) | 10,000 OFFSET → seek (ms) | 50,000 OFFSET → seek (ms) |
| --- | ---: | ---: | ---: |
| Newest | 0.156 → 0.068 | 0.971 → 0.072 | 8.968 → 0.072 |
| Oldest | 0.106 → 0.065 | 0.533 → 0.070 | 5.275 → 0.069 |
| Name, NOCASE | 0.108 → 0.066 | 0.561 → 0.072 | 5.004 → 0.073 |
| Size | 0.161 → 0.069 | 1.261 → 0.074 | 12.869 → 0.079 |

## Gallery and rendering

Hidden Photos feeds defer refreshes and cancel pending page work. The active feed still clears on permission revocation, and the hidden feed clears sensitive rows if authorization changes. On activation it applies the newest revision once. An ordinary tab switch retains the loaded window; a revision or query change uses the existing anchor and reset logic. Hidden Albums cancels its pending provider read. Fewer provider requests translate to fewer result payloads across the method channel. Per-row wire fields stay compatible.

Album aggregation resolves bucket, volume and path column positions once per cursor. The saved-folder pass reads the mounted-volume list at most once per scan, skips the pass entirely when no folders are saved, and propagates cancellation. Group keys remain volume-aware, preserving counts and cover selection with removable storage. Albums still need a full provider cursor for exact counts. The navigation dock uses an already clipped backdrop and its own repaint boundary. Blur quality, thumbnail policy and animation are preserved pending a raster trace that can isolate their costs.

## Validation

- Flutter analysis and **81 Flutter tests** passed, including hidden-feed revisions, query changes and permission revocation. Localization checks passed for 15 locales, 412 Flutter messages and 736 Android messages.
- **149 Android JVM tests** passed across 42 suites. Android instrumentation compiled, including the new common-prefix scan, keeper, cancellation, SQLCipher sort, tie and mutation tests. There was no local Android runtime to execute them.
- Full debug lint reports the same **53 errors and 438 warnings** as v53. The errors match by source file, issue and message. Release vital lint and assembly passed.
- The signed ARM64 release has application ID `com.aylinlabs.nuvia`, version name 1.0.0, version code **54**, min API 29 and target API 35. APK size is **41,052,991 bytes** (v53 was 41,036,607 bytes, +16,384 bytes). SHA-256 is `eb32da351183c6b8ecf5003c56546990aeefea8d2f7427e91a3d9a53fae04a67`.
- APK Signature Scheme v2, the existing v53 signer, ZIP alignment and all seven ARM64 ELF load alignments were verified. The six OCR models, redistribution notices and JNI callback remain present. Actual in-place installation and migration remain device checks.

## Android measurements remaining

1. Compare signed v53 and v54 with equivalent synthetic 1k, 10k and 50k libraries and the same provider, grants, thermal state and storage volume. Include same-prefix JPEG/video fixtures with verified copies and similar prefixes but different suffixes. Time scan and cancel-to-idle and check keeper identity, stale-file protection and Android consent.
2. Flip Photos, Albums and Settings during an active query, library changes, access revocation and SD removal or insertion. Compare cursor activity, transferred rows, anchor stability, selection and album covers. Test dock glass modes on matched 60/120 Hz traces and inspect raster frames during scrolling.
3. Page both ways through every Vault sort with ties, search, Favorites, mixed albums, concurrent item edits and lock/cancel. Confirm the existing v53 Vault and backup work after upgrade. With synthetic content, measure encrypted thumbnail row counts and byte totals and compare overall SQLCipher file size without reading media contents.
4. Kill the process with a live duplicate result, restart, and use the existing cache cleanup. Verify that orphan sidecars disappear while a new active scan or result remains readable. Confirm original media and backups stay intact.
