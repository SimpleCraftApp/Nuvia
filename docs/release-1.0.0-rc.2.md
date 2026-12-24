# Nuvia 1.0.0-rc.2

GitHub pre-release · build 70 · Android 10 or later · ARM64 only

## What's changed

- Removed the Rate us option from Settings.
- Removed obsolete Google Play Store integration.
- Cleaned up associated unused resources.

## Install or update

Download [Nuvia-1.0.0-rc.2-arm64-v8a.apk](https://github.com/SimpleCraftApp/Nuvia/releases/download/v1.0.0-rc.2/Nuvia-1.0.0-rc.2-arm64-v8a.apk) and [SHA256SUMS](https://github.com/SimpleCraftApp/Nuvia/releases/download/v1.0.0-rc.2/SHA256SUMS) together. Compare the downloaded APK's SHA-256 with the checksum file and verify the certificate using Android Build Tools' apksigner verify --print-certs.

- Package com.simplecraft.nuvia
- Certificate SHA-256 5fd2721dd53f17e07d2307e5fcd8027e6e5639b4454c5b9bee1e62a8fd557b7b

Keep verified encrypted backups. Open the verified APK on an ARM64 device. If Android requests permission to install from that source, grant it for this installation and revoke it afterward.

For the official production-signed RC.1 choose Update. No data reset is needed. If Android rejects the signature, keep the existing installation intact. Older development-signed builds have a different certificate. [Test encrypted recovery separately](migration.md) before any migration.
