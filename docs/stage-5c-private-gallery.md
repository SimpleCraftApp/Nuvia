# Encrypted private gallery

Stage 5F supersedes the experimental source removal described below. Current vault imports copy the accessible bytes and keep the original.

The native vault owns gallery navigation and media operations. Authentication still uses the Stage 5A session. The immutable Stage 5B media container, Keystore wrapping key, per-object keys, tags and verification pass are preserved.

## Collection and albums

SQLCipher for Android 4.9.0 protects the version 1 catalog and its journal under the private no-backup vault directory. A domain-separated HMAC of the vault root supplies its 256-bit raw database key. Connections use memory-only temporary storage, foreign keys, full synchronization and a fail-closed corruption handler. Album relationships, names, size, capture and import time, reported dimensions, EXIF orientation and duration, MIME type, favorite flag, cover ID, operation state and thumbnail blobs are encrypted. The catalog uses opaque UUIDs. Indexed queries return at most 48 rows and use an ID tie-breaker. Dates fall back to import time when absent. Source EXIF stays in the unchanged original. The import worker falls back to EXIF capture time and image headers or video metadata when available. Location is not extracted into the index.

Moves and album dissolution change catalog rows in a transaction. Moving an album under a descendant is rejected. Removing an album reparents its children. Media deletion requires separate confirmation and records a tombstone before unlinking its encrypted object. Recovery finishes tombstones and removes references and thumbnail rows. Directory entries and ciphertext sizes can reveal approximate counts and lengths.

## Copy, removal and export

The system document picker supports up to 100 photos and videos per batch. Public gallery selection offers a copy action. The private activity authenticates before receiving confirmation. Inputs must expose a seekable regular descriptor, starting at byte zero, with a consistent length. Pipes, virtual or partial documents can be rejected. The engine streams exact source bytes and checks descriptor identity, size and mutation timestamps before atomic publication. A pending catalog row precedes the write. Reopening the vault checks pending records, verifies published objects and promotes only complete copies. Corrupt committed objects remain on disk. An uncertain result never authorizes original removal.

Copy retains the original. Experimental removal is opt-in for each batch. Verification for removal explicitly requests unredacted original bytes and fails closed when Android denies access. A document provider can supply a privacy-filtered representation for ordinary copy. It requires a supported MediaStore URI on Android 11 or later, a generation fingerprint, verified publication, system write consent and a fresh in-app destructive confirmation. The worker re-verifies the encrypted object, hashes the original again and conditionally deletes using the original generation and added timestamp. Denial, stale identity and process death discard removal authority. Copies in trash, other apps and backups can remain. Logical deletion does not imply physical erasure.

Export asks for a destination in Downloads/Nuvia or the matching Pictures/Nuvia or Movies/Nuvia folder. It inserts a fresh pending MediaStore row, streams authenticated ranges, syncs the descriptor, then reopens and hashes the destination before clearing the pending flag. The vault copy stays intact. Failure cleans up the owned pending destination. Android controls expiry of pending entries after process death. Exported media is ordinary shared media.

## Rendering and session ownership

Visible grid cells request thumbnails on one bounded worker. JPEG thumbnails use a separate encrypted table and a private 4 MiB memory cache. Photo decoding uses an unexported, read-only proxy file descriptor serviced by a dedicated thread. Video thumbnails use a bounded frame request through MediaMetadataRetriever. Neither path populates the ordinary gallery cache. Unsupported thumbnails leave the item label available.

Private playback supplies a UUID-bound Media3 data source to the progressive extractor. Its Tink seekable reader authenticates each requested segment, uses 64-bit offsets and copies at most 64 KiB after checking the foreground epoch. A maximum of eight registered readers can coexist. Epoch changes immediately deny further delivery and schedule channel cleanup. Closing the vault clears its views, player, animations, thumbnail cache and pending work. Managed and platform decoder copies cannot be guaranteed erased. Recent-app screenshots remain disabled. The user's screenshot preference applies in the authenticated gallery.

Photos reuse the native viewer transform and pager. Images up to the decode budget render at native resolution. Larger images use sampling with a 3,072-pixel edge limit, animated formats a 1,280-pixel limit. Zooming into a sampled JPEG or PNG requests up to eight visible tiles through the same authenticated descriptor and the Stage 4A region decoder. Tile refinement is capped at 32 MiB of encoded input because a platform region decoder can buffer compressed data. Other formats and larger files keep the sampled view. Progressive video support, audio and subtitles depend on device codecs and Media3. DRM and streaming manifests are outside this release. The private gallery has no public provider or private sharing endpoint.

## Validation before storing important media

Use disposable media to check permission revocation, picker and system-consent cancellation, unplugging storage, simultaneous source edits, device lock during playback or export, rotation, thermal behavior, memory pressure and interrupted writes on target devices. Confirm exported byte hashes and ordinary-gallery isolation. Uninstall or Keystore loss can permanently prevent access. Keep an independent backup. Encrypted recovery is a later stage.
