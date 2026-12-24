# Nuvia 1.0.0-rc.1

GitHub pre-release · build 69 · Android 10+ · ARM64 only

Browse photos and albums, find exact duplicates, select text offline and store encrypted copies in Private Vault. All launcher variants and accent colors are available to everyone. No account, advertising or Internet permission is required. The interface supports 16 languages and Live Text includes six recognition languages.

## Install or update

Download the [ARM64 APK](https://github.com/SimpleCraftApp/Nuvia/releases/download/v1.0.0-rc.1/Nuvia-1.0.0-rc.1-arm64-v8a.apk) and [SHA256SUMS](https://github.com/SimpleCraftApp/Nuvia/releases/download/v1.0.0-rc.1/SHA256SUMS). Verify with `sha256sum -c SHA256SUMS` and Android Build Tools' `apksigner verify --print-certs Nuvia-1.0.0-rc.1-arm64-v8a.apk`.

- Package `com.simplecraft.nuvia`, 40,380,789 bytes
- APK SHA-256 `b320491329fcf340c79a940dc689642d547d4e41d689bef83b8f5b7472f55bc9`
- Certificate SHA-256 `5fd2721dd53f17e07d2307e5fcd8027e6e5639b4454c5b9bee1e62a8fd557b7b`

**Existing preview users** — This is the first production certificate. Development builds cannot update in place. Keep the old installation intact. [Verify both encrypted backups on another device](migration.md) before migrating. New users can open the verified APK and follow Android’s installation prompts.

## Known limits

- Exact Duplicate Finder remains available. Similar Photos is disabled because visually different screenshots can match.
- ARM64 targets current phones. No additional ABI package is proposed until there is device demand and equivalent native testing.
- Real-device validation of hardware biometrics, rapid playback changes, removable storage, recovery, launcher behavior and older upgrade paths remains open. Back up before testing.
- Other apps can independently transmit material you choose to share or save through them.

See [source and test evidence](stage-8f.md), [licensing](../THIRD_PARTY_NOTICES.md) and [private security reporting](../SECURITY.md).
