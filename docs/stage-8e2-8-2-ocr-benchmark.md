# Stage 8E.2.8.2 Tesseract benchmark

Version 48 (`575caf50`, 70,277,260 signed APK bytes) is the ML Kit baseline. Default builds still use bundled ML Kit. The English and Latin opt-ins compile only the Tesseract adapter and include only its engine, trained data and licenses. The experimental Gradle configuration disables release variants. Neither option changes backup, Vault, identity or signing code.

## Reproduce the builds

Prepare inputs outside the checkout with `python tools/prepare_ocr_benchmark.py <absolute-directory>`. The script checks the upstream Tesseract4Android 4.9.0 Standard AAR SHA-256 and the six tessdata_fast Git blob hashes. It downloads redistribution notices and creates separate `english` and `latin` asset directories. Set `NUVIA_TESSERACT_INPUTS` to that directory and `NUVIA_TESSERACT_MODE` to `english` or `latin`. Use the existing local signing configuration and build `:app:assembleProfile` with `-Ptarget-platform=android-arm64`. Unset the mode for the regular ML Kit build. The test artifacts use the same application ID and signing key as version 48.

English uses `eng`. Latin tests `eng+deu+fra+spa+por+ind`. This is a representative sample, and no change to released OCR language coverage is approved. The adapter requests local LSTM recognition, uses page segmentation without a separate orientation model, and maps ordered blocks, lines, words and symbols into the existing Live Text document. Tesseract rectangles approximate geometry on tilted text. The app still applies its existing EXIF normalization, OCR access checks, work lease, output bounds and stale-result suppression. No network fetch occurs for model installation. On first use, the app copies bundled data into app-private no-backup storage, which also counts toward installed size.

## Redistribution

The Android wrapper, Tesseract and tessdata_fast are Apache 2.0. The candidates include their license texts and the Leptonica, Independent JPEG Group and libpng notices for the wrapper's pinned native versions. These components permit commercial redistribution subject to their license terms, including preserving applicable notices. The candidates carry no ML Kit model or notices. [Wrapper and native versions](https://github.com/adaptech-cz/Tesseract4Android/tree/4.9.0) · [Language-data license](https://github.com/tesseract-ocr/tessdata_fast/blob/main/LICENSE)

## Device protocol

Use a disposable Android user or test phone with synthetic fixtures and no personal Vault data. All artifacts have the same Android package. Collect the version 48 baseline first, then test English and Latin in ascending version order. A fresh test-data state for each build is important when measuring storage and first use. Do not clear personal Nuvia data or downgrade a production installation.

1. Use the same public photos for each run. Include clean English screenshots, dense and two-column screenshots, printed pages photographed with shadows and perspective, tilted storefront text, EXIF-rotated photos, low contrast, no text and at least two examples per sample language. Record expected transcription and reading order. Existing `PublicPhotoOcrInstrumentedTest` provides synthetic smoke fixtures and reports request time, character error rate and sampled PSS when instrumentation is run. Check each misleading detection and skipped line separately.
2. Run at least five cold process requests and twenty warm requests on the same device and build, with temperatures and power state comparable. Separate first-use asset extraction from later cold launches. Time request-to-usable overlay and report p50/p95 with the sample count. Use Perfetto or equivalent process samples to record total and native PSS before OCR, during OCR, after exit and after repeats. Record Android's app and data sizes before first OCR and after both cold and repeated runs. Measure bytes on each fresh test state so extracted models from another configuration do not contaminate the result.
3. Compare character and word error rate, missed words, false positives on no-text fixtures and reading order. Test word taps, character handles, line-crossing selection, zoom/pan, rotated and oblique text, copy and reader output, access revocation and stale result suppression. Record selection differences from rectangular Tesseract bounds as regressions when they alter usability.
4. Run offline from a fresh install before the first recognition. Compare online idle control with OCR runs through backgrounding, reconnect and a delayed observation window. Attribute traffic to the app UID and note Play services separately. Keep Lens, Search/Share and cloud actions out of the OCR capture. Confirm authorized cloud backup in a separate run. Static absence of SDK components and model-download code is distinct from an observed network trace.
5. Keep the default engine until matched results justify a migration. Any loss of language coverage or APK growth needs a separate approval. The version 48 ML Kit privacy blocker remains open for the default build.

## Local results

| Signed ARM64 profile APK | Version code | Bytes | Change from v48 |
| --- | ---: | ---: | ---: |
| ML Kit baseline | 48 | 70,277,260 | Reference |
| Tesseract English | 49 | 65,185,439 | −5,091,821 bytes |
| Tesseract six-language Latin | 50 | 69,376,032 | −901,228 bytes |

English SHA-256 is `e16da2e736dfb88e297697f5008cda24ee653c2f8ee97d845e9d14e047a1bafc`. Latin SHA-256 is `f8270e84ba5710aa5194c149bced92238a00284a5dda27da59e6112f1856085d`. Both verified with APK Signature Scheme v2, the existing version 48 signer, the same Android package, 16 KB ZIP alignment and 16 KB ELF alignment in all eight native libraries.

The signed candidates have the expected trained-data assets and notices. Binary manifest and DEX checks found no ML Kit or DataTransport components. Internet permission remains for explicit cloud backup. All 148 Android JVM tests passed with the default ML Kit configuration. This is packaging, source and host-test evidence. No Android runtime was attached, so recognition, geometry fidelity, cold and warm latency, peak RAM, installed storage and actual network traffic are unmeasured. Known first-use model extraction is 4,113,088 bytes for English or 12,168,739 bytes for Latin, apart from filesystem overhead and other installed data.
