# Nuvia 1.0.0-rc.1

Proposed GitHub pre-release · build 69 · Android 10+ · ARM64 only

Browse photos and albums, find exact duplicates, select text offline and store encrypted copies in Private Vault. All launcher variants and accent colors are available to everyone. No account, advertising or Internet permission is required. The interface supports 16 languages and Live Text includes six recognition languages.

## Install or update

Download `Nuvia-1.0.0-rc.1-arm64-v8a.apk` and `SHA256SUMS` together once approved. Verify with `sha256sum -c SHA256SUMS` and Android Build Tools' `apksigner verify --print-certs Nuvia-1.0.0-rc.1-arm64-v8a.apk`.

- Package `com.simplecraft.nuvia`, 40,319,150 bytes
- APK SHA-256 `e1cd821c7fa3212ceb589ddd814bc1088cd0abec0602b96a49df03cd6d770ea5`
- Certificate SHA-256 `8d6ca48c0f23c62d35ed3d5471436993471a3cee9536a279192f6ad94e8b8ce4`

Verify encrypted backups first and keep passwords or recovery keys separately. Open the APK and install over a matching older SimpleCraft installation. If Android refuses the update, keep the old installation intact. Other package IDs and independently signed builds cannot upgrade in place. Do not clear data. Restoring a Vault archive requires an initialized empty Vault without pending transfers.

## Known limits

- Exact Duplicate Finder remains available. Similar Photos is disabled because visually different screenshots can match.
- ARM64 targets current phones. No additional ABI package is proposed until there is device demand and equivalent native testing.
- Real-device validation of hardware biometrics, rapid playback changes, removable storage, recovery, launcher behavior and older upgrade paths remains open. Back up before testing.
- Other apps can independently transmit material you choose to share or save through them.

See [source and test evidence](stage-8f.md), [licensing](../THIRD_PARTY_NOTICES.md) and [private security reporting](../SECURITY.md).
