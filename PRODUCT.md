# Nuvia

Free, offline-first and open source. All appearance choices are included. Duplicate Finder offers exact matches only.

Nuvia is SimpleCraft's Android gallery for people who want to browse, organize and protect the photos and videos stored on their devices. The app brings together a fast local gallery, an immersive native viewer and a separate Private Vault.

## Everyday use

- **Photos** is the starting point for scanning the library, changing its sort or timeline, searching, filtering and selecting items.
- **Albums** is the collection view for device folders, Favorites and the Private Vault entry when enabled.
- **Settings** groups appearance and gallery preferences with separate entry points for App Lock and Vault settings.
- Opening a photo or video gives the media the screen. Back returns to the preceding browsing context.
- Private media appears only inside its authenticated native surfaces. App Lock and Private Vault retain independent credentials and authorization.

The interface assumes frequent short visits and media libraries of different sizes. Compact chrome, stable browsing state and readable controls matter most. Keep permission, empty and error states useful for a person who has just installed the app or allowed only selected photos.

Nuvia uses Flutter for the public gallery and settings, and Kotlin for Android media access, playback and private features. See [DESIGN.md](DESIGN.md) for the shared visual system.

## Platform

android
