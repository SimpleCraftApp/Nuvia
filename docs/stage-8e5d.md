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
## Stage 8E.5D.1 · 15 December 2026 · v68 testing candidate

**Partial acceptance.** This section supersedes the v67 numbers above for the tests repeated here. PR #60 remains a draft. No production purchase, publication or certification.

### Release and reproduction

- Built from 9747a981b8a84657e9ab8418b42ce1e176837e24. Later changes to the host benchmark and this report do not change the app.
- AndroidDev/artifacts/Nuvia/v68/Nuvia-stage-8e5d1-9747a98-release.apk, com.simplecraft.nuvia, build 68, min 29, target/compile 36, ARM64 only. 40,401,070 bytes, +126,976 versus v66 and +110,592 versus v67.
- SHA-256 `52089dda0f37d2ede03677d02cb28cb73e979923d39117d5542344c32b3d322e`. v2 signer SHA-256 `8d6ca48c0f23c62d35ed3d5471436993471a3cee9536a279192f6ad94e8b8ce4` matches v66. ZIP verified with zipalign -c -P 16 4. Seven ELF libraries with minimum LOAD alignment 16 KiB, 64 KiB for libapp and libflutter. All non-app libraries and 12 OCR/license assets matched v66 byte for byte.
- Local evidence under v68/evidence includes tests, lint XML, runtime dependencies, merged manifest, permissions, Perfetto trace, raw measurements and emulator captures. Mapping, seeds, usage, configuration and resource report retained privately in v68/mapping. No separate native debug symbol bundle was available. C: free space 29.56 GiB before, 27.97 GiB at final check. No shared-cache purge.
- Existing optimized release with minification, R8 and resource shrinking ran. Material icon font fell from 1,645,184 to 13,992 bytes during this build. No speculative keep-rule changes. Missing optional proguard-rules.pro warning remains. Explicit OCR JNI rules stay in place. AGP 8.10.1 predates [optimized resource shrinking](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization) opt-in support. No compiler migration or independent R8 Analyzer result. No INTERNET or billing permission. ACCESS_NETWORK_STATE remains. Release graph showed no Play Billing, GMS or Firebase dependency. This is a package check, not a packet capture.
- ART dump experiment on API 36 using pm dump-profiles --dump-classes-and-methods found 25 app namespace matches in v67 release output and 4,155 in the debug dump including 47 matching Test. Minified names and instrumentation pollution prevent treating these as an app-specific [baseline or startup profile](https://developer.android.com/topic/performance/baselineprofiles/manually-create-measure). None added. Existing profile compilation ran. Still need representative clean journeys on a profileable release-equivalent variant, profile installation verification, DEX placement checks and compilation-mode comparisons. Dart AOT is separate from ART.
- Reviewed [SQLCipher releases](https://github.com/sqlcipher/sqlcipher/releases), [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android/releases), [libpng maintenance notices](https://github.com/pnggroup/libpng/security/advisories) and [Media3](https://developer.android.com/jetpack/androidx/releases/media3). SQLCipher 4.17.0 has newer maintenance releases. No app use found for sqlcipher_export or hexkey URI parameters. Tesseract4Android 4.9.0 upstream records Tesseract 5.5.1 and libpng 1.6.48. Confirm actual bundled codec provenance and review subsequent PNG fixes before sign-off. No verified compatible replacement tested. No dependency upgrades. Media3 1.9.4, Tink 1.16.0, AndroidX and transitive advisories still need a complete version-by-version review. No security clearance implied.

### Local tests and compatibility

Flutter analysis clean, 89 tests passed. 159 JVM tests passed, no failures or skips. Debug and release lint each 0 errors and 520 warnings. Standalone lintVitalRelease succeeded after the combined task graph skipped the duplicate vital task. Of 9 DrawAllocation warnings, eight in VaultInputs change LayoutParams on stack transitions, one in AdaptiveWindow computes inset edges. Avoid removing adaptive layout for a lint count. Six clickable accessibility cases cover OCR, editor, playback unlock, credentials and controls. Verify alternative actions with TalkBack. Check the five RTL cases in menus, viewer, OCR and Vault search against physical gesture coordinates. 15 custom constructors, 10 possible plurals and 47 unused resources remain review items. No blanket suppression.

Internal x86 instrumentation used the real package identity. These runs preceded final Italian registration and are distinct from testing the signed ARM64 release.

| Emulator | Executed successfully | Failures | Assumption skips |
|---|---:|---:|---:|
| API 29 | 114 initially plus 2 targeted reruns | 2 initially, 0 on rerun | 4 |
| API 35, 16 KiB | 116 | 0 | 4 |
| API 36 | 116 | 0 | 4 |

The API 29 storage fixture had free pages and did not force the intended condition. VACUUM before imposing the page limit fixed the fixture. The icon test conflated 14 installed resources with 11 available choices without Pro. Test both entitlement states against the corresponding inventory and check all resources. No entitlement changes. Skips on all three were the opt-in authorized nested browsing case, two security preview captures and the first credential/back case requiring absent local Vault state. Do not erase existing data to make these run.

- Signed release upgrades on disposable API 36 foldable from v66 through v67 to v68. API 35 and 36 phones accepted v68 over same-signer internal builds. Launch and emulator gallery content checked. No Poco F6 attached.
- Separately on API 29, seeded synthetic encrypted data with two internal builds using v66 code and v66 plus the v67 catalog change respectively. Both seed and v68 verification runs passed. These are catalog compatibility fixtures, not retail APK-to-APK populated Vault journeys. Assertions include preference and encrypted root continuity, denial before authorization, nested album, cover, Favorite, metadata, restored bytes and different restored key material. Verify populated upgrades on actual releases before acceptance.
- Repeated suite coverage includes credential recovery, pattern cancellation, protected backup windows, loss of keys, independent recovery-key restoration, legacy Vault and Gallery archives, NPB1 passphrase and recovery key, interrupted and uncertain publication, encrypted thumbnail reads, media permissions, Media3 playback and rotation. Do not infer full process-death, biometric hardware or real consent coverage. No archive, KDF, default billing or entitlement changes.

### Measurements

Run `python tools/measure_release.py emulator-5950 results.json` only on a reserved disposable emulator. The tool stops the app between cold runs. Same API 36 foldable inner display 2208×1840 at 60 Hz, airplane mode, granted access, 1,000 JPEG records repeated from 20 test photos. Thermal status 0 at each start. One warm-up, ten forced cold starts per signed build in version order, memory sampled after three seconds. Numbers below use median and nearest-rank p95 (maximum for ten runs). Translation of ARM64 on x86, sequential installs, host load and ART/cache history confound attribution.

| Build | Cold TotalTime ms | Home return WaitTime ms | Java / native PSS KiB median | Total PSS KiB median / max |
|---|---:|---:|---:|---:|
| 66 | 1168 / 1183 | 11.5 / 14 | 7074 / 30970 | 193404 / 194526 |
| 67 | 1719 / 1934 | 14.5 / 36 | 7092 / 30656 | 193792 / 194722 |
| 68 | 1273 / 1315 | 11.5 / 17 | 7536 / 31476 | 195354 / 196339 |

Launch time is not usable gallery time. Return classification was UNKNOWN (0). No true warm/hot claim. The scripted swipe endpoint showed Settings on v68, gfxinfo reported zero frames across all three builds and graphics PSS zero is unusable. Exclude those swipe samples from gallery comparisons. No causal startup gain established.

For a separate visually confirmed v68 grid, ten swipes gave 237,791 KiB PSS then 237,771 after ten seconds. 15 s Perfetto sched trace showed 1,037.5 ms CPU on the main thread, 658.8 ms raster and 323.3 ms on pool-5-thread-2. Seven gfxinfo frames do not characterize Flutter pacing. A separate ten-swipe photo viewer run sampled up to 225,378 KiB. Missing post-close sample. Need Flutter frame timings, first-content and first-thumbnail telemetry, CPU/FD/decoder counts and memory after viewer close, scans, OCR and lock. Repeat mixed media, album queries, refresh, search, Favorites and paging at 10k/50k. Only database scale reached those sizes.

### Encrypted catalogs

VaultCatalog tolerates a full disk when creating the optional Favorites index. Other failures still propagate. Test rollback of uncommitted creation and retry, constrained storage, preserved rows and SQLCipher EXPLAIN using favorites_date. Repeated creation on populated encrypted tables, ten measurements per size in ms. First-page times are separate from credential derivation and first Vault open.

| Rows | API 29 median / p95 | API 35 median / p95 | API 36 median / p95 | API 36 page median µs |
|---:|---:|---:|---:|---:|
| 1000 | 2.272 / 3.872 | 6.048 / 7.285 | 4.455 / 4.727 | 206 |
| 10000 | 1.702 / 7.774 | 5.920 / 11.654 | 4.151 / 9.446 | 708 |
| 50000 | 27.984 / 28.695 | 35.644 / 38.722 | 30.410 / 32.382 | 608 |

At 50k on API 36, catalog grew from 23,736,320 to 26,255,360 bytes with 100 copies of a 24,186-byte test JPEG. One derivative size cannot justify eviction. Real storage stress, cold encrypted open, lock/read/write contention, mixed folder paging and process-kill recovery remain open.

### Similar Photos and search

- DuplicateScan ranks by pixel count before encoded bytes and URI. A recommendation is not a quality guarantee. Four hash bands now consider up to eight leaders per band and rank up to 16 candidates for comparison. The 9×9 RGB signature tests quarter turns and conditionally a half turn on two-axis texture. Compare transposed aspect ratios and keep distance thresholds. Use the rendered provider thumbnail to avoid applying EXIF twice. Crowded bands can still hide candidates. Explicit review, revalidation and separate exact byte verification remain. Comparison uses zoomable fit-inside images and adapts to available width.
- Host `python tools/benchmark_similar_photos.py <test-jpeg-directory>` on 20 photos. Recompression, resize, 90°, 180°, brightness and contrast each 20/20. Previous 90° was 0/20. Crop fell from 17 to 15/20. No false hits among 190 distinct pairs. 40/40 recompressed test screens matched but 222/780 distinct same-layout screens also matched. Across these prescribed comparisons 175 true positives, 5 misses, 222 false positives, 748 true negatives. Precision 44.1%, recall 97.2%. This deliberately difficult mixture is not a prevalence estimate. Host rerun 0.389 s excluding provider, database and Android decoding. Do not accept screenshot quality based on photo results.
- Android provider test covers disposable recompression, inverse content, stale identity and cancellation cleanup. Quarter turns tested separately at signature level. Outstanding work includes provider EXIF matrix, actual bursts, broader photo corpus, screenshot discrimination, peak RAM, scratch size and crowding measurements.
- Localized preset controls for size, duration, orientation, extension and dimensions supplement existing type, date, Favorites and advanced syntax. Mutually exclusive terms are replaced and nonpositive dimensions excluded from portrait and landscape matching. Check localized digits, Unicode filenames, EXIF, combinations in albums and viewer traversal on devices.

### OCR

OcrEngine prioritizes the active supported language, conditionally corrects small sparse tilted single lines with bounded sampling, doubles the corrected text scale, uses single-line segmentation and inverse-maps recognition geometry. Other inputs keep the ordinary pipeline. Same six offline models for English, German, French, Spanish, Portuguese and Indonesian.

API 36 internal corpus with default language, CER / WER and elapsed ms. Small rotated 0 / 0 in 278 ms versus prior 50% CER. Portuguese 18.92% / 80% in 333 ms, French 6.67% / 40% in 278 ms, Spanish 5% / 33.33% in 331 ms. Cold screenshot 392 ms and warm 278 ms. Other fixtures recorded zero errors, including the no-text control. Maximum sampled process PSS 286,125 KiB. API 35 reproduced the rotated and Portuguese character results. Repeating with pt-BR on API 36 gave zero CER and WER on all 12 fixtures. Locale ordering helps this small sample but does not resolve arbitrary mixed-language text. Still need blur, dense columns, mixed scripts, selection handles under rotation and zoom, and comparative segmentation tests. No extra models shipped. Hindi, Bengali, Arabic, Russian and CJK model licensing, footprint, accuracy and runtime comparisons remain outstanding.

### Localization and adaptive evidence

Shipped 16 languages plus System default. English, Hindi, Spanish, Brazilian Portuguese, French, German, Russian, Bengali, Tamil, Indonesian, Japanese, Korean, Simplified Chinese, Traditional Chinese, Arabic and Italian. 452 Flutter and 728 Android messages per registered locale. Added Italian with reviewed overrides, plural categories, generated accessors, native config, picker and registration tests. Corrected mixed storage labels and measured the active dock label. Settings allows the Pro badge to wrap separately. Literal scan still flags Nuvia Pro branding. No native-speaker certification. Review recovery, destructive actions, biometric terms, storage units and plurals with speakers.

**30-language requirement open.** Fresh offline drafts had missing or malformed output and terminology issues. Turkish, Vietnamese, Thai, Dutch, Polish, Ukrainian, Malay, Filipino, Marathi, Telugu, Kannada, Malayalam, Urdu and Persian remain unregistered. Review each against the English source in context, distinguish verification from restoration and recovery keys from credentials, preserve typed placeholders, check plurals and run both catalog validators before registration. Urdu and Persian RTL still pending.

All 16 Settings screens captured at 1.0 and 1.4 on API 36 with the signed build. See evidence/screens/locale-*.png and qa.png. German, Portuguese and Tamil headings stayed intact. A floating dock overlays scrolled content, so validate access to the last row. The following supplements the [Tier 3 matrix](https://developer.android.com/develop/adaptive-apps/quality-guidelines/adaptive-app-quality/tier-3) above. All observations are emulator-only.

| Requirement | v68 evidence | Still needed |
|---|---|---|
| T-Config_Orientation and T-Config_State | outer-settings, half-settings and tabletop-ar captures. German 140% outer and book pane, Arabic tabletop. | Folding to outer in a combined change returned to Photos before reselecting Settings. Isolate lock, locale recreation and fold. Check selection, editor, zoom and security state. |
| T-Config_Combinations | search-half and window68 show is:landscape through rotation, half-open with keyboard and reopening. | Occluding hardware, repeated posture changes with playback and private surfaces. |
| T-Multi-Window_Functionality | split68 and split-ime show real split with Android Settings, divider moved to narrow pane, query and keyboard retained. | Freeform launch reused fullscreen task. Free resizing, taskbar and dialog coverage pending. |
| T-Multi-Window_Focus and T-Multi-Window_Resources | Both apps visible. Media3 rotation and paused restoration tested independently. | Multi-resume audio focus, competing decoders, listeners and FD counts. |
| T-Camera_Preview and T-Media_Projection | No in-app camera preview or projection feature in scope. | Confirm protected surfaces on OEM builds. |
| T-Keyboard_Input | Injected text and Back, software IME on tablet and split screen. | Physical keyboard traversal and shortcuts. |
| T-Mouse_Trackpad_Basic | No hardware evidence. | Mouse, wheel, trackpad, drag and right click. |
| T-Stylus_Basic and T-Stylus_Text_Input | No hardware evidence. | Pen navigation and handwriting on compatible hardware. |

### Final acceptance gates

1. Use an authorized disposable Poco F6 test library only. Check cold and warm provider results, fast scrolling, ordinary photos without transport, rapid GIF/WebP/video switching and slider reach in portrait and landscape. API 35 video35, brightness and volume captures show separate controls clear of the gesture bar. No evidence for a slider displacement, so positions remain unchanged.
2. Verify Sharesheet handoff, cancelled and failed preparation, partial failures, stale callbacks, rapid reselection and retained scroll across single and mixed selections. Handoff does not prove delivery. Exercise real Android consent and revocation.
3. On synthetic credentials only, check PIN/pattern, recovery spacing, each biometric domain, screen-off, timeout, Overview, blocked capture, process death and nested browsing. Validate restoration and interruptions with disposable signed-install archives. Never clear personal app data.
4. Resolve the incomplete language, matching, profiling, dependency and adaptive items above before final acceptance. Keep draft status. No Stage 8E.5E.
