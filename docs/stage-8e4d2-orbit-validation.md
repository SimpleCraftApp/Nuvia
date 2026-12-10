# Stage 8E.4D.2 · Orbit authentication and recovery

The approved authentication checkpoint was `23dec3a`. The production source for the final v59 APK is `c714921061e455c20d960568b57e91664081e5ae`. Subsequent commits update instrumentation and this record.

- First-time Private Vault setup introduces encrypted storage, then uses existing PIN or pattern creation and its explicit confirmation. After successful native creation, eligible users can open Vault recovery settings directly or acknowledge the warning and continue. Existing initialized Vaults retain their usual route.
- App Lock and Vault settings distinguish Recommended, Enabled, Action required and Unavailable. The UI uses the recovery binding for the current security domain, Android strong-biometric availability and known missing or permanently invalidated recovery keys. The Keystore check initializes a cipher to inspect key usability and never decrypts the recovery binding. Actual authentication and enrollment continue through the existing verified flow.
- The authenticated Vault photo root shows one recommendation for eligible users without enrolled recovery. Dismissal is a separate local UI preference. The redundant settings backup shortcut was removed; Settings → Storage & backup retains the dedicated encrypted backup route.
- Production changes retained the approved keypad, pattern and authentication layout. Vault enrollment reuses the Orbit visuals with explicit submission. Capture ownership, App Lock/Vault isolation, credential formats, encrypted archives and offline permissions were preserved.

## Release and local validation

- Flutter analysis and all 81 Flutter tests passed. Android JVM tests passed 143 cases. Localization verified 15 locales, 412 Flutter messages and 724 Android messages. The UI literal scan found zero likely hardcoded strings.
- Debug and release lint had zero errors, 519 warnings and one hint each. Release vital analysis ran successfully. Gradle skipped the separate vital report and lifecycle target.
- On the offline Android 16 release emulator, v59 installed over v58 without clearing data and retained the first installation record. Single cold launch command samples were 1,580 ms on v58 and 2,033 ms on v59. These samples are not controlled performance benchmarks. One later v59 process PSS sample was 210,708 KiB, with no matched baseline. Authentication latency, Vault entry latency, frame pacing and installed footprint need matched physical measurements.
- The signed ARM64 APK is 40,114,014 bytes, 16,384 bytes larger than v58. Application ID `com.simplecraft.nuvia`, version code 59, minimum SDK 29 and target/compile SDK 36. R8 and resource shrinking remain enabled. Verified the existing signer, 16 KiB ZIP and all seven ARM64 ELF load alignments, unchanged native libraries apart from the app payload allowance, and release manifest without `INTERNET`.
- APK SHA-256 `bdf2b8b5d8e34027a7be83f3f02c9524fd9623a218e77d08f1b89df647eb464b`.

## Physical acceptance

Verify actual biometric enrollment, cancellation and invalidation independently in both domains. Confirm the recommendation appears only for eligible users, dismissal survives process recreation and an enrolled recovery removes the banner. Confirm upgrade preservation by unlocking the existing Vault and comparing synthetic media and album contents. Exercise Android Back, screen-off, TalkBack, switch access, large text, RTL, landscape, device cutouts and existing HyperOS capture behavior. No physical-device or real biometric run is claimed.

## Offline Android 16 instrumentation

The latest focused run reported 27 cases with 25 passes, one fixture-guard skip and one failure. Orbit credential tests, App Lock verification, legacy Gallery and Vault archive restoration, and protected backup windows passed. The first-credential setup/Back case passed in the initial run and was skipped by the fixture guard in the latest run. The extended private-gallery browsing test timed out waiting for the synthetic album after unlock. An isolated run advanced to the photo viewer and later failed locating a nested album cell. The current record does not establish the cause or clear this regression. Treat that path as open for device testing and further diagnosis.
