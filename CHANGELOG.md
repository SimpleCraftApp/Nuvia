# Changelog

## 1.0.0-rc.3 · build 71 · pre-release

[Release notes](docs/release-1.0.0-rc.3.md).

- Move selected media out of Private Vault. Nuvia verifies the Gallery file before removing its encrypted original.
- Pin public device albums and reorder pinned and ordinary albums independently. The order and pin state are saved locally.
- Hold and drag on the second tap to zoom photos. Pinch public media grids to resize around the gesture.
- Swipe between Photos, Albums and Settings. Set a startup media filter or remember the last filter, and optionally hide public videos.
- Add F-Droid listing metadata and regenerate the verified Gradle 8.11.1 wrapper.

## 1.0.0-rc.2 · build 70 · pre-release

Removed Rate us from Settings, its Google Play listing launcher and the associated localized strings. [Release notes](docs/release-1.0.0-rc.2.md).

## 1.0.0-rc.1 · build 69 · pre-release

- All 14 launcher choices and all appearance colors are available without an account. Existing preference identifiers and launcher aliases remain compatible.
- Gallery and Settings use their full header space. The app has no checkout, ownership checks or commercial SDK variants.
- Duplicate Finder offers only exact, byte-verified matches. Visual suggestions are withheld pending accuracy validation.
- Retains the 16 interface languages, six bundled OCR languages, encrypted Gallery and Private Vault archives and Favorites index fallback from the preview series.

See [installation and known limitations](docs/release-1.0.0-rc.1.md).
