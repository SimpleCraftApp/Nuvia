# Nuvia 1.0.0-rc.3

GitHub pre-release · build 71 · Android 10 or later · ARM64 only

## What's changed

- Pin and reorder device albums. Pinned albums appear first, and your order is remembered.
- Double-tap and drag to zoom photos with one finger. Pinch to resize the public media grid in Photos, albums, Favorites and search results.
- Swipe between Photos, Albums and Settings. The floating dock follows the swipe, and your visited tabs keep their browsing state.
- Choose a default media filter or remember the last one you used. Optionally hide videos throughout the public gallery.
- Move selected media out of Private Vault in one action. Nuvia verifies each file in Gallery before removing its encrypted original. Export copies remains available.
- Added F-Droid listing metadata and regenerated the verified Gradle 8.11.1 wrapper. F-Droid packaging review is still pending.

See [PR #62](https://github.com/SimpleCraftApp/Nuvia/pull/62) for the implementation and validation history.

## Install or update

Use `Nuvia-1.0.0-rc.3-arm64-v8a.apk` and `SHA256SUMS` from the same GitHub release. Compare the APK's SHA-256 digest with the checksum file and check the certificate with `apksigner verify --print-certs`.

- Application ID `com.simplecraft.nuvia`
- Production certificate SHA-256 `5fd2721dd53f17e07d2307e5fcd8027e6e5639b4454c5b9bee1e62a8fd557b7b`

Official RC.2 installations can update in place. Keep current encrypted backups. If Android reports a signature mismatch, leave the current installation intact. Older development builds use a different certificate. See [backup and migration guidance](migration.md).
