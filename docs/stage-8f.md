# Nuvia · Stage 8F approval record

**Production-signed release candidate, 1.0.0-rc.1+69.** Application source df0748742265e2e59ff401feb80c4b013a1c36e2 advances v68 (c80c9c6). Subsequent changes pin the production signer, add a local signing command and update documentation. No Dart, Kotlin or media payload changes followed. [Candidate notes and checksums](release-1.0.0-rc.1.md) · [License review](../THIRD_PARTY_NOTICES.md) · [README](../README.md)

## What changed

- Removed the Flutter offer, badge, appreciation and ownership routes, native billing and entitlement implementations, bridge calls, commercial source sets, SDK configuration, identifiers, offer translations and associated tests. No product registration, checkout, restore-purchase route, account requirement or replacement service. All 14 launcher IDs and all accent choices, including Champagne, Bronze and Rose Champagne, are available. App Lock still protects preference access.
- Kept existing aliases, color IDs and the legacy stored accent key to avoid losing a selection. Retired receipt storage and its dedicated key are cleaned up best-effort when an old receipt or its backup exists. A key left without a receipt is inert. No deletion of Vault keys, media or local archives. No change to encryption formats, credential derivation, biometric controls or automatic locking.
- Similar Photos is unavailable. The selection control was removed and the native entry rejects similarity requests. Experimental comparison code remains for evaluation. Exact scans still use size, partial and full hashes, byte verification, keeper protection and Android consent. No automatic removal.
- Retained the v68 photo transport, share handoff, recovery layout, slider, Favorites database fallback, adaptive layouts and decoder lifecycle changes. No new throughput or battery claim.

## Validation

| Check | Evidence |
|---|---|
| Flutter | Analysis clean. 89 tests passed. The focused appearance test also passed independently. |
| Android | 148 JVM tests passed. Debug and release lint each had zero errors and 518 warnings. Release vital lint passed. Existing warnings require triage before stable. |
| Localization | 425 Flutter and 728 Android messages per locale. 16 interface languages plus System. Removed 27 Flutter keys per locale. Literal scan found no likely UI literals. Static checks do not certify every translation or every rendered state. |
| API 36 emulator | 114 instrumentation passes, four assumption skips out of 118. Skips were authorized nested browsing, two security capture fixtures and first credential/back with absent Vault. Coverage includes protected windows, archive safety, photo-only controls, Media3 rotation, encrypted animation and launcher resources. |
| Upgrade | Populated disposable v68 to v69 debug fixture on API 36 passed separate seed and verification runs including encrypted catalog, album, favorite, recovery and content checks. Signed ARM64 v68 to v69 installed in place on the 16 KiB API 35 emulator. No clearing of user data. These are different tests. |
| Local candidate | Development signer, v2 verification, ARM64 only, API 29–36 (minimum and target), ZIP alignment at 16 KiB and all seven ELF LOAD minima at least 16 KiB. R8, resource shrinking and icon tree shaking retained. 40,401,070 to 40,319,150 bytes, down 81,920 bytes (80 KiB). This is the net package change. Six non-app libraries, six OCR models and six OCR notices match v68 byte for byte. |
| Privacy | Release graph, merged and packaged manifests, compiled classes, Dart snapshot, resources and Flutter notices checked for removed billing identifiers. No billing SDK, billing or Internet permission found. ACCESS_NETWORK_STATE remains. External intents and document providers operate separately. Static review does not establish packet-level behavior. |

The Windows outage recovery retained the source checkpoint, used a fresh local build session and regenerated a damaged Gradle transform. Release assembly finished before a separate lint failure involving path escaping in the disposable local.properties. Both lint analyses were run again with correct SDK path escaping. Debug instrumentation compilation and JVM tests succeeded on retry. Failed task logs were not counted as passes.

### Similarity experiment

Host run of `tools/benchmark_similar_photos.py` with 20 synthetic editorial photos matched 20/20 for JPEG recompression, resize, 90° and 180° rotation, brightness and contrast, 15/20 for crop and 0/190 unrelated pairs. Same-layout synthetic screenshots gave 80/80 repeat hits but 835/3,160 distinct-pair hits, consistent with the earlier 222/780 concern. An exploratory local-error filter yielded 80/80 and 0/3,160 on that same corpus. This is not an independent holdout or Android measurement. Require independent screenshot, near-duplicate, crop, multilingual and low-end device validation before reconsidering availability.

## Build and release evidence

Follow the [source build instructions](../README.md). AGP 8.10.1, Gradle 8.11.1 and Kotlin 2.1.21. The default OCR input directory can be overridden with NUVIA_TESSERACT_INPUTS pointing at the prepared root. No project credentials required for a standard debug build. Run instrumented tests only on a disposable emulator with synthetic media using `./gradlew :app:connectedDebugAndroidTest`. Keep destructive and protected-screen fixtures opt-in.

For this candidate, retain only ARM64 libraries from the assembled Flutter release, remove old signature entries, preserve compression methods with DEFLATE level 9, align with Build Tools 35.0.0 `zipalign -f -P 16 4`, then sign using apksigner with the private testing identity. Verify using `zipalign -c -P 16 4`, apksigner, aapt and llvm-readelf. Verify retained payloads against the assembled APK. Preserve the R8 mapping privately. No bit-for-bit reproducibility claim. Before publication pair the reviewed revision with the APK, checksums, packaging instructions and corresponding source.

## Repository review and remaining approvals

- Checked fetched branches, tags and pull-request refs with Git object connectivity and a local all-ref object scan. Before the documentation commit, the recovered history included 277 commits. Inspected filenames and content for key blocks, embedded credentials, token formats, local paths, private archives, environments, dumps, contact data and binary assets. No matching private key or service secret identified. Four tracked archive samples and their recovery data belong to synthetic v55 compatibility tests. The MKV is an Android test asset. Keep the signer, local configuration, logs, mappings and marketing masters private.
- Four distinct author/committer email identities occur in history. Review contributor consent, historical internal reports, old PR discussions, deleted refs outside the local scan, GitHub artifacts, sample origins and rights as part of the release review. Pattern checks cannot certify arbitrary binary contents or account ownership. No history rewrite. See [component and asset review](../THIRD_PARTY_NOTICES.md).
- Showcase previews use the approved eight 1080 × 1920 masters with only three in-frame replacements. Combined WebP weight 1,169,022 bytes. Local Edge rendering at 1280 and 360 px, light and dark, verified 4 × 2 placement and linked full-size images. The download button targets the signed ARM64 asset. GitHub mobile rendering may vary.
- Confirm direct signed v66 and v67 upgrades separately. Retest user preferences, legacy accent choices, launcher aliases, hardware biometrics and autolock, real recovery, permission changes, low storage and rapid media switching on disposable devices. Include API 29, HyperOS and foldables, large text, RTL and TalkBack. No physical-device acceptance claimed.
- Website follow-up for separate approval: align the product, FAQ, terms, screenshots and privacy contact with the free offline app, remove old commercial drafts from publication paths and review any future store Data safety submission against the actual release. No website deployment or Play submission.


## Official release candidate

The earlier 40,319,150-byte package is an internal test build. Only the [production-signed APK](release-1.0.0-rc.1.md) is intended for distribution. The APK signature verifies across API levels 29 through 36. All 704 original ZIP members were compared by uncompressed SHA-256. Three added META-INF signature files and signing metadata account for the size change. Final size is 40,380,789 bytes. The new signer is documented in [production signing](production-signing.md). Preserve both installation histories separately. [Read the migration procedure](migration.md) before attempting to migrate.

A release task graph check covered APK and bundle creation. The signer guard failed as expected with a missing location and separately with a missing password. The published candidate uses Android Build Tools to sign the verified payload directly. The Gradle path is for subsequent builds.

A final repository review compared local objects with 71 remote ref entries, including PR heads and tags. No exact copy of the local development keystores or matching private-key blocks was identified. All eight promotional WebPs, six OFL notices and the device-frame attribution are retained. The project owner selected GPL-3.0-only. See [the dependency record](dependencies.md) and [redistribution notes](../THIRD_PARTY_NOTICES.md). These checks cannot prove the absence of disclosures outside this repository.

## Cross-signature restoration

On an API 36 emulator a disposable development-signed installation produced encrypted Gallery and Vault archives. An isolated non-debuggable installation signed by the new production key restored them into fresh storage. Gallery checks compared the original synthetic PNG bytes, folder and Favorite. Vault checks compared the original payload bytes and metadata, parent and child albums, album cover and Favorite. Both passed. No existing user installation was removed or migrated. This validates the archive implementations using synthetic fixtures. It does not test the complete picker UI, physical-device storage providers, user-specific archives or biometric migration.
