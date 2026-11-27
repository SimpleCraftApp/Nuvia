# Biometrics, encrypted backup and recovery

## Unlocking Nuvia

App Lock and Private Vault each have a biometric setting. Enable the relevant lock first. In Settings → App Lock or Settings → Private Vault, enter the corresponding Nuvia PIN or pattern, then complete Android's strong biometric prompt. Each lock requires its own enrollment. To turn off biometrics or change the local credential, verify the current Nuvia credential. After a fingerprint or face enrollment change, use the local credential, disable the invalid binding and enroll again.

The native AndroidX Biometric 1.1.0 prompt requests `BIOMETRIC_STRONG` with a Keystore Cipher CryptoObject. Availability depends on the sensor's Android classification. The system owns biometric capture and matching. A device credential, a weak face match or a Flutter callback cannot authorize either domain. Cancellation, platform lockout and unavailable hardware leave the PIN or pattern available under its existing retry policy. An active Nuvia retry delay also blocks biometric authorization.

Each domain has a separate AES-256-GCM key under its authentication alias plus `.biometric`. The key requires authentication per use and invalidates on a change of biometric enrollment. API 30+ specifies strong biometric authorization with a zero validity interval. API 29 uses per-operation biometric authorization. Enabling seals the current verifier with a fresh 12-byte IV, a 128-bit tag, and associated data binding the domain and current credential salt. The sealed proof lives inside the existing authenticated credential record. Records without the extension retain their original encoding. The verifier, biometric proof and device keys stay out of portable backups.

A prompt is tied to one native engine, foreground epoch and Cipher instance. The worker consumes it once and validates the decrypted proof before granting that domain access. Fresh local verification for biometric configuration expires after two minutes or an epoch change. Revocation invalidates pending authorization. Rotating a credential clears its biometric binding. The app-wide gate remains in front of the vault. The system's own screen lock and OEM App Lock retain their separate behavior. [Android biometric authentication](https://developer.android.com/identity/sign-in/biometric-auth)

## Creating, checking and transferring a backup

1. In Settings → Private Vault, choose **Backups and device transfer**. Set up a vault credential first on a new installation.
2. Choose **Create encrypted backup**, verify the vault credential and select a new local document. After returning from Android's picker, verify the vault credential again. Picker transitions can lock App Lock according to its existing timeout.
3. Enter and confirm a separate recovery passphrase. Choose several unrelated words. Creation requires 14 non-space characters, at least four distinct characters and at most 256 UTF-16 code units. Keep the passphrase separately from the file.
4. Keep Nuvia in the foreground until it reports **Created and verified**. The app closes the document, reopens it, authenticates through the final segment, verifies every media digest, and compares the recovered manifest to the snapshot before recording success.
5. Use **Verify encrypted backup** whenever you need to check a saved copy. Verification reports the creation date, format version, media and album counts. It leaves the vault collection as it was. For transfer, copy the encrypted document to a compatible installation and use **Restore encrypted backup** in an empty destination vault.

The encrypted catalog records when a backup was last created and verified on this installation. SQL triggers mark it out of date on item insert, update or deletion, including changes to names, albums, favorites and covers. Thumbnail cache updates do not mark it dirty. The native worker consumes fresh vault credential verification to issue the foreground storage capability used by the selected operation. App Lock verification and biometric-only access cannot issue it. Last-success history is local and cannot establish that a provider still holds an intact copy. A separate verification is a check of the chosen file at the time it runs.

## Portable format version 1

All integers are big endian. The outer 88 bytes consist of the following fields.

| Bytes | Encoding |
| --- | --- |
| 0–3 | ASCII `NVB1` |
| 4–7 | 32-bit suite identifier, 1 |
| 8–11 | 32-bit PBKDF2 iteration count, exactly 600,000 |
| 12–27 | Random 16-byte recovery salt |
| 28–39 | Random 12-byte wrapping nonce |
| 40–87 | 32-byte random archive key encrypted with AES-256-GCM, followed by its 16-byte tag |

PBKDF2-HMAC-SHA256 derives a 256-bit wrapping key from the entered passphrase and salt using Android's JCA provider. Preserve the exact passphrase, including case, spaces and Unicode spelling. The first 40 bytes are wrapping associated data. The complete 88-byte prefix is associated data for the inner Tink AES-GCM-HKDF streaming ciphertext, using SHA-256, a 256-bit derived key and 256 KiB ciphertext segments. The suite fixes both algorithm and cost. Readers reject a different suite or iteration count before running the KDF. The fixed work factor matches Nuvia's existing native implementation and the published PBKDF2-HMAC-SHA256 guidance. Android instrumentation times this derivation separately. Argon2id would require an additional implementation and a different format suite. [OWASP guidance](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) · [Tink streaming AEAD](https://developers.google.com/tink/streaming-aead)

The authenticated plaintext has three parts.

1. A 32-bit manifest length followed by the manifest. It starts with a random archive UUID, creation time in Unix milliseconds and a 32-bit row count. Each row contains the UUID, optional parent UUID, display name, MIME or `album`, capture and added timestamps, original length, width, height, duration, favorite flag, optional cover UUID and orientation. UUIDs use two 64-bit words. Optional references use a 0/1 byte followed by a UUID when present. Text uses Java's length-prefixed modified UTF-8. Timestamps, duration and file lengths are 64-bit. Width and height are 32-bit. Favorite and orientation use one byte each.
2. In manifest order, each media row supplies a 32-bit descriptor metadata length, the original descriptor metadata, 32 bytes of SHA-256 and exactly the declared number of original media bytes. Album rows have no payload. Device-specific ciphertext, local catalog keys, credentials, retry counters, biometric state and thumbnails are excluded.
3. A 32-bit `END1` marker and authenticated stream EOF. The reader checks every digest, the terminal marker and EOF before reporting success. A partially written file is unsuitable for recovery.

The reader caps the manifest at 8 MiB and 16,384 entries, opaque descriptor metadata at 64 KiB, individual media at 1 TiB and combined media lengths at 16 TiB. It checks metadata ranges and rejects duplicate UUIDs, missing parents, cycles, invalid cover relationships, invalid flags and inconsistent lengths. Names are display data. Only UUIDs determine internal object paths. Distinct entries with identical authenticated content digests keep their identities and relationships. The result reports repeated content. Albums with the same name remain distinct.

## Snapshot, publication and failure handling

Creation holds the existing process semaphore and vault file lock across snapshot, streaming and readback. Incomplete catalog transfers must be reconciled by opening the private gallery first. Each source object is decrypted with its current vault root and checked against its encrypted descriptor and digest. Only the portable archive reaches the document provider.

Version 1 restores into an initialized empty vault. It also refuses a destination with unpublished or unindexed object bundles. This keeps an existing collection accessible and avoids ambiguous merges. Restore validates the manifest, preflights local space, streams into a private restore journal and re-encrypts each object under the destination's own root. It reopens the new descriptor and verifies the new ciphertext. Media are staged under UUIDs with random ownership claims. No object is moved to its final location until the entire archive authenticates.

After syncing staging, restore moves the verified bundles and syncs both directories. One SQLCipher transaction publishes all rows, relationships, favorites and covers. On interruption, the next authorized storage operation examines the journal. It keeps objects belonging to committed rows and removes only unpublished bundles with matching ownership evidence. A revoked session defers cleanup until authorization returns. Unknown committed data is preserved. A process death after SQL commit can leave the media restored before the success screen appears. Check the destination gallery before retrying. Thumbnails regenerate on demand.

A backup operation runs on a foreground activity worker. Streaming uses 64 KiB transfer buffers, bounded Tink segments and bounded catalog metadata. Memory also depends on manifest size, digest tracking, SQLCipher and runtime allocation. A full destination key hierarchy, encrypted object data and verification reads require time and free storage. Creation reads every original and rereads the complete backup. Restore writes and reads each new encrypted object. Preflight cannot reserve space or account for all provider quotas. There is no plaintext scratch archive. Owned transfer buffers and passphrase arrays are cleared where practical. Android input methods, managed strings and crypto providers can have independent memory lifetimes.

Backgrounding, screen lock, recreation and explicit cancellation revoke ongoing work. Closing a provider descriptor, a KDF already running, or a filesystem sync may take time. Backup and verification hold temporary document grants only. Android providers vary in seek, truncate, persistence, close and deletion behavior. Reopening verifies the bytes the provider returns at that moment. Nuvia cannot promise atomic replacement or durable storage at every destination. Keep a previous verified backup until the new file verifies. A cancelled picker, failed write or process death may leave an empty or partial file. Nuvia never automatically deletes the selected document or original media. Experimental removal still uses separate authorization, source identity checks and verified private copies.

## Losing access

A forgotten App Lock credential can prevent entry to this installation. A forgotten vault credential can prevent fresh authentication even if biometric unlock still works. Keep the installation and its data. Nuvia has no master reset code. A portable backup cannot open a live locked vault. On replacement, reinstall or local key loss, initialize an empty vault with a new local credential and restore a previously verified backup with its passphrase. Uninstalling or clearing app data can destroy the local vault and its Keystore keys. Losing the backup passphrase can make that backup permanently unrecoverable. Changes made since the backup require another accessible copy.

## Validation

JVM tests cover the native credential policy with a biometric hardware double, cipher binding, archive parsing, tampering, passphrase failure and catalog relationships. Android instrumentation uses isolated aliases and disposable media for independent-key restore, mixed photos and videos, nested albums, covers and favorites, ciphertext verification, missing providers, simulated low space, cancellation and crash-journal cleanup. It also samples managed heap, elapsed time, archive size and destination storage for a generated fixture. CI emits these figures under `NuviaVaultPerf`. Managed-heap samples exclude native allocations and are not peak RSS. CI exercises emulator builds on API 35 and 36. It cannot establish physical sensor behavior, device throughput or provider durability.

### Physical-device checklist

- Enable just App Lock biometrics, just vault biometrics, then both. Check that each domain prompts independently, including direct viewer and vault entry. Try success, cancellation, repeated failures, biometric lockout, removing or adding an enrolled sensor, a device without strong biometrics and PIN or pattern fallback.
- Test API 29 and current Android, including a strong face sensor where available, fingerprint, and HyperOS with its own App Lock active. Exercise Home, screen-off, rotation, recents and process death during a prompt, document picker and long transfer.
- With disposable media, create, reopen and verify a backup using local storage and removable storage. Test insufficient space, revoked provider access, disconnect, and interruption during finalization. Confirm the previous verified backup remains available.
- Restore on a second device with different credentials and keys. Compare original bytes, albums, covers, dates, favorites, playback and export. Try a changed byte, wrong passphrase, missing local key, nonempty destination and intentional duplicate files. Check that private items remain accessible after a compatible signed update.
- Measure representative multi-gigabyte files and collections on the target device. Record wall time, battery, thermal behavior, memory and storage headroom. No independent security audit or physical-device result is asserted here.
