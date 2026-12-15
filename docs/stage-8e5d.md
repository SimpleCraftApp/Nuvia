# Stage 8E.5D engineering record · 15 December 2026

**Draft, partial acceptance.** Base beda9f9e022f0e27d56e41a10581805d6e26531e (v66). Release source 0bd9039 (v67). Later test and documentation changes do not alter packaged code. No Play publication, commercial activation, Actions, website or creative changes.

## Implementation

- CredentialSurface gave the biometric and fallback actions too little separation. The shared Orbit layout adds 14 dp of separation, retains touch targets and permits wrapping. OrbitCredentialTest checks separate targets. Enrollment, verification and capture rules stay in the existing domains.
- Gallery selection previously followed changed media, which a share does not produce. gallery_widgets and gallery_selection now finish the current successful nonempty share handoff, including restoring the dock. A revision guards against clearing a newer selection. Android can return after cancellation and cannot establish recipient delivery. No delivery claim. Flutter tests cover the state logic. On the signed emulator build a long press, share, then Back from the chooser cleared selection in place. Verify multi-item, partial grants, target app, lock-on-return and rapid reselection on hardware.
- VideoViewerControls started with the transport visible even when videoPresent was already false. The initial no-op transition left controls on a still. Reproduced on a signed v66 JPEG. The transport starts hidden, neighbor actions require video and MediaViewerActivity guards navigation. Same signed v67 fixture showed no video transport. ViewerActivityTest covers the initial state. Exercise repeated GIF, WebP, video, image and Vault switching separately.
- Gallery fast-scroll logical end inset moves from 8 to 4 dp with the 48 dp hit width intact. Flutter test covers placement. The precise reported slider was ambiguous. No speculative player gesture change. Confirm with edge gestures on device.
- MainActivity and ProBilling reconcile on foreground in configured builds independently of Pro page observation. ProEntitlement ignores duplicate callbacks and avoids repeated state changes. Local doubles only. Offline v67 has no checkout. Test pending completion while closed, refunds, reconnection, acknowledgement and process death with licensed Play accounts before commercial enablement.

## Library and data safety

MediaRepository avoids two repeated album cursor column lookups per row. VaultCatalog adds an idempotent partial index on (state,taken,id) for favorite=1. Existing encrypted data, sort and keyset semantics remain intact. First use on a large old catalog still needs index creation time and free-space testing. No thumbnail eviction or extra full-media copies.

MediaFilter combines up to eight bound metadata predicates with the existing text, type, album, Favorites and date filters. Examples include `ext:jpg`, `size>100MB`, `duration>5m`, `width>=1920 height>=1080`, `is:portrait`, `is:landscape` and `is:4k` (either dimension at least 3840). Size units are decimal. Quote the whole search for literal operators. GalleryFilterBar and PhotosScreen expose examples. Digit normalization does not make keywords multilingual. Provider LIKE folding, missing dimensions and orientation tags vary. No semantic index or OCR persistence.

DuplicateScan reuses the complete prefix for small exact files up to 8192 bytes. Byte comparison, keeper verification and Android consent remain. StorageBridge and storage_widgets separate exact and similar modes. Similar Photos scans public images on request. It requests a 128 px provider thumbnail, samples 9 by 8 RGB, and looks up at most four leaders in each of four indexed 16-bit bands. A 128-entry LRU bounds signature retention. The temporary SQLite index scales with rows and closes with review or cancellation. No persistent image index. A match requires distinct identities, aspect difference within 4%, Hamming distance at most 8, luminance range at least 32 and RGB RMS at most 14. No transitive chaining. Largest encoded size is a heuristic, not a quality guarantee. Results use the existing 80-match pages and explicit selection. Re-read identities and compare selected and retained signatures before the existing removal flow. Estimates refer to potential recovery after permanent removal. Recheck provider changes between validation and consent on hardware.

Run `python tools/benchmark_similar_photos.py <jpeg-directory>` with host Pillow. Twenty local editorial photos each supplied four expected positives. Recompression 20/20, half-size 20/20, central crop removing 2.5% per side 17/20, quarter turns 0/20. Distinct source pairs yielded 0/190 false matches. Pair precision 57/57, recall 57/80. This approximates the signature only. It does not measure Android thumbnail quality, band crowding, EXIF, or real-world precision. Flat screenshots, bursts, edits, rotations and crowded bands can miss. Validate on a labeled larger library, including false matches in same-layout screenshots. No automatic selection or re-encoded video matching. Temporal sampling would add decoder and seek work without a validated threshold.

## Performance measurements

Signed ARM64 builds on the same API 36 translated emulator. One forced-stop cold activity launch each via am start -S -W and a dumpsys sample about four seconds later. Caches and background workload were uncontrolled. No statistical speed or memory conclusion.

| Metric | v66 | v67 |
|---|---:|---:|
| Activity TotalTime ms | 1682 | 1626 |
| PSS KiB | 197798 | 201382 |
| Native heap summary KiB | 31064 | 30660 |
| Java heap summary KiB | 6600 | 6904 |
| APK bytes | 40274094 | 40290478 |
| APK MiB | 38.41 | 38.42 |

One v67 hot launch took 79 ms. API 35 16 KiB v67 cold launch took 1131 ms after internal tests, a different environment. Neither is a paired comparison. Frame data was insufficient. No matched CPU, energy, thermals, gallery-to-first-thumbnail, sustained scroll, viewer settlement or installed storage result.

| Rows | Host Favorites before / indexed median us | API 36 / 35 SQLCipher median us | Encrypted catalog bytes | Host exact scan ms | Scratch bytes |
|---:|---:|---:|---:|---:|---:|
|1000|165.8 / 11.1|370 / 244|569344|44.38|479232|
|10000|874.5 / 51.6|1091 / 745|5287936|299.84|4530176|
|50000|925.6 / 51.2|1029 / 699|26300416|1990.43|23285760|

Run tools/benchmark_vault_favorites.py for identical in-memory SQLite queries, 1% favorites, 51 iterations, identical output and planner checks. Only those host columns isolate the index. VaultFavoritesScaleTest measures synthetic debug encrypted catalogs. Adding 100 thumbnails of 24186 bytes each grew the last database to 28819456 bytes (+2519040). This is insufficient evidence for deleting cached derivatives. Run tools/benchmark_duplicate_scan.py --legacy-limit 0 for indexed common-prefix simulation, one candidate visit per dataset. No equivalent signed v66 scan measurements. Android instrumentation also exercised 5000 mixed entries including 638 copies.

For matched follow-up use disposable equivalent snapshots, fixed refresh rate, equivalent permissions, identical 1k/10k/50k libraries and idle thermal conditions. Alternate builds across independent snapshots. Repeat at least ten cold, warm and hot runs. Record first usable grid, frame deadlines, cache misses, CPU time, PSS and graphics before, during and 5/30/60 seconds after scrolling, 20 alternating viewer transitions, OCR and Vault lock. Record p50/p95, errors, storage and thermal state separately. Use aggregate local traces only. Include Poco F6, low-memory hardware and removable media.

## Live Text and OCR

OcrSelection permits precise precomposed accented Latin glyph selection when symbol order and geometry agree. Combined graphemes retain conservative grouping. This does not change Tesseract recognition, unlock Vault input, or establish an accuracy improvement.

API 36 debug synthetic instrumented measurements, one sample per input. PSS includes the full process.

| Input | Character error rate | ms | sampled peak KiB |
|---|---:|---:|---:|
| Screenshot cold |0|605|236773|
| Screenshot warm |0|410|235629|
| French |0.0667|415|222471|
| German |0|349|227879|
| Spanish |0.05|466|234615|
| Portuguese |0.1892|530|233923|
| Indonesian |0|477|225111|
| Print |0|475|228703|
| Sign |0|483|237007|
| Small rotated |0.50|411|238363|
| Low light |0|410|221335|
| No text |0|471|231627|

The no-text fixture produced no spurious recognition. Existing six bundled languages are English, German, French, Spanish, Portuguese and Indonesian. The rotated and Portuguese fixtures still need work. No matched preprocessing, alternate segmentation, blur, complex reading order, WER or additional language cost/quality study completed. Before bundling Indic, RTL, CJK or Cyrillic inputs, verify each pinned model's license, asset and extracted sizes, initialization, memory and labeled script accuracy separately. No extra model, download or unvalidated preprocessing. Test handles at zoom, mixed-line selection, pan, copy, sharing and interrupted work on device.

## Localization

15 shipped languages plus system default. English, Hindi, Bengali, Tamil, German, French, Spanish, Brazilian Portuguese, Russian, Indonesian, Arabic, Japanese, Korean, Simplified Chinese and Traditional Chinese. All three new Duplicate Finder messages use generated accessors. tools/verify_localizations.py passed for 447 Flutter messages and 728 Android resources per locale. tools/audit_localized_ui.py flagged the Nuvia Pro brand. Literal scanning misses mixed-language resources and cannot assess naturalness.

API 36 signed Settings captures in all 15 languages at system font scales 1.0 and 1.4, AMOLED and Manrope. Arabic mirrored and distinct Chinese scripts appeared. At 1.4 German wraps the final letter of Einstellungen alone, Portuguese and Tamil headings also wrap, and some dock labels truncate. Mixed English in storage labels includes Device in Indonesian and Tamil and English usage wording in Tamil. These remain open. Locale override and scale restored. Existing native representative glyph, RTL pattern and script tests passed. Check long labels, TalkBack, currencies, plurals, delete versus trash, backup versus restore, biometric recovery and domain separation with fluent reviewers. No native-speaker signoff.

**30-language gate unmet.** Offline drafts had repeated Kannada text, grammatical errors and uncertain Tagalog to Filipino equivalence. No adequate Telugu output. No unreviewed catalog registered. Italian, Turkish, Vietnamese, Thai, Dutch, Polish, Ukrainian, Malay, Filipino, Marathi, Telugu, Kannada, Malayalam, Urdu and Persian all remain pending complete translation, ICU/plural review, per-app registration, RTL and real rendering. App bundle language splitting remains disabled.

## Adaptive Ready evidence

[Android Tier 3 criteria](https://developer.android.com/develop/adaptive-apps/quality-guidelines/adaptive-app-quality/tier-3). No certification claim.

| Requirement and tests | Evidence and outstanding work |
|---|---|
| Config_Changes · T-Config_Orientation, T-Config_State | Signed API 36 landscape rotation retained is:landscape query. Debug grid retained adapter and visible item on remeasure. Verify process recreation, editor, zoom, playback and security re-entry. |
| Config_Combinations · T-Config_Combinations | Locale and font captures plus separate rotation. Fold, rotate and resize simultaneously with IME and selection pending. |
| Multi-Window_Functionality · T-Multi-Window_Functionality | Split, freeform, narrow window dialogs and taskbar insets pending. |
| Multi-Resume · T-Multi-Window_Focus, T-Multi-Window_Resources | Verify focus loss, decoder ownership, App Lock and Vault re-lock during adjacent multitasking. |
| Camera_Preview, Media_Projection · T-Camera_Preview, T-Media_Projection | No app camera preview or screen projection feature in this scope. Protected screen capture rules remain separate. |
| Keyboard_Input · T-Keyboard_Input | Search with IME exercised. Physical keyboard switching, focus order and shortcut review pending. |
| Mouse_Trackpad_Basic · T-Mouse_Trackpad_Basic | Exercise wheel, click, drag and selection across grid and viewer. |
| Stylus_Basic, Stylus_Text_Input · T-Stylus_Basic, T-Stylus_Text_Input | Hardware taps, scrolling, editor precision and API 34+ handwriting on eligible fields pending. Preserve credential restrictions. |

## Validation and release quality

- Flutter analysis clean and 89 tests passed. Real package JVM rerun passed 158 tests across 47 suites, zero failures or skips. An earlier suffixed JVM run failed the package identity assertion.
- API 36 isolated debug instrumentation ran 14/14 and 39/43 plus 1/1 new provider similarity test. Four identity assertions rejected the test suffix. API 35 16 KiB with the real package ran 8/8 including unchanged NVB1, NVB2 and both NPB1 credentials, provider metadata filtering, spacing, transport and encrypted scale. Counts include repeats. No assertion weakened. The provider similarity test matched recompression, rejected inverse luminance and stale bytes, and verified cancelled scan scratch cleanup. No full all-API instrumentation claim.
- Exercised disposable media consent construction and trash state, revocation and interrupted publication, key loss, authenticated reads, nonempty restore refusal, cancellation, corrupt inputs, allocation pressure, sparse WebP, tile disposal, viewer cancellation, capture flags, protected backup windows and pending queue limits. Still need real biometric enrollment, HyperOS media transitions and cold thumbnails, actual user-granted removal lifecycle, low-space interruption, long-running lock and backup stress. Never use real private media in fixtures.
- Debug and release lint each report 0 errors, 519 warnings. Release vital passed. Main groups include 309 TypographyEllipsis, 91 UseKtx, 47 unused resources, 15 ViewConstructor, 10 PluralsCandidate, 9 DrawAllocation, 9 unused attributes and 6 clickable accessibility. Investigate constructor inflation, accessibility and draw allocation before cosmetic suggestions. No blanket suppression. API 29 runtime, predictive back across every activity, external storage grants, Play Vitals and OEM behavior remain open.
- Existing AGP 8.10.1 R8 and resource shrinking retained with OCR JNI rules. Release mapping, usage, configuration and seeds kept privately. Check optional missing proguard-rules.pro warning and retained reflection before changing keep rules. No generated separate native symbol archive verified. Packaged dexopt baseline.prof and baseline.profm exist. No app-specific profile generation, startup layout or compilation-mode benefit measured. See [R8](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization) and [profiles](https://developer.android.com/topic/performance/baselineprofiles/overview).
- No new app dependencies. SQLCipher 4.17.0, Media3 1.9.4, Tesseract4Android 4.9.0 retained. No comprehensive advisory clearance. Six non-Dart native libraries unchanged. Material icon tree shaking retained. OCR assets and notices preserved. Merged release has no INTERNET, billing, ad or tracking SDK identified. ACCESS_NETWORK_STATE and WAKE_LOCK remain. No packet capture. Search and image comparison stay local. Temporary public scan metadata is removed through scan cleanup. Review interrupted scratch cleanup. No new developer collection identified. Suggested privacy wording if listing local processing explicitly is “Similar Photos compares public photo thumbnails on your device during a scan you start.” No new Data safety transfer category identified. Recheck with owner and before enabling billing. Listing may describe local metadata filters and reviewed visual matches. Avoid claiming exact matches for Similar Photos or 30 shipped languages. Recheck any listing image showing video controls on stills.

## Signed offline preview

Local path under AndroidDev is `artifacts/Nuvia/v67/Nuvia-stage-8e5d-0bd9039-release.apk`. Version code 67, com.simplecraft.nuvia, min 29, compile and target 36. ARM64-only payload repacked, zipaligned and signed with the established local testing certificate. Package payload checked against retained entries. 40290478 bytes, +16384 bytes (+0.015625 MiB) over v66. Android v2 signature passed, certificate SHA-256 8d6ca48c0f23c62d35ed3d5471436993471a3cee9536a279192f6ad94e8b8ce4 matches baseline. APK SHA-256 bb171594f1ce9df5f5525572c95a8db2af654b6540077c5e31d081564b518126. zipalign -c -P 16 4 passed and all seven ELF libraries have at least 16384-byte load alignment.

Signed v66 to signed v67 in-place update on API 36 preserved first install time and public state. Signed API 35 release reinstalled after identity instrumentation and launched on 16384-byte pages. No evidence of complete preexisting user Vault migration from these smoke checks. Emulator captures, test logs, alignment and mapping evidence remain in the local artifact directory. No physical-device or Play acceptance.
