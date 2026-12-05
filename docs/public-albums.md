# Public device albums

Album creation and rename use Android's folder picker and the device's external-storage documents provider. Select the parent folder under DCIM, Pictures or Movies. Gallery lists track physical empty folders created or renamed by Nuvia while their persistent read grants remain available. Favorites and Private Vault are separate collections.

Moves use Android's write consent and same-volume MediaStore relocation on Android 11 or later. Unsupported paths, unavailable storage, and cross-volume moves leave the source in place. Copies stream the original bytes into a pending MediaStore item, reread and verify them, then publish. Android assigns a unique name where its MediaStore implementation permits name collisions. The app never asks to replace a destination file. Source files are never deleted by the copy flow.

Device acceptance still needs to cover removable media, OEM MediaStore and folder-provider behavior, original EXIF access, animated WebP, low storage, interrupted batches, consent denial, and the visibility of a renamed folder while Android reindexes it. Use expendable test media for these checks.
