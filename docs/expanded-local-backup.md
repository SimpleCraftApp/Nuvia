# Expanded encrypted local backup

NPB1 is a separate public format (.npb). Private Vault keeps NVB1/NVB2
(.nvb), its credentials, and its empty-destination rule. The public codec
receives only authorized MediaStore rows and allowlisted preferences.

The 24-byte clear header contains NPB1 magic, a four-byte unlock mode and
16 random salt bytes. All integers are big-endian. For mode 1, derive a
256-bit input key with PBKDF2-HMAC-SHA256 and 600,000 iterations. For mode 2,
decode a generated 256-bit recovery secret and derive a 256-bit input key using
HKDF-HMAC-SHA256 with the header salt and domain Nuvia/NPB1/recovery.
Tink AES-GCM-HKDF Streaming authenticates the full header as associated data
and provides its own salt, nonce prefix, segment authentication and final
marker. No Keystore is needed. Header inspection only determines which
secret to ask for.

The encrypted metadata carries a backup UUID, creation epoch, category bits,
albums, preferences and ordered records with names, folders, MIME, capture
times and byte lengths. A record ordinal is stable within the archive. Each
record stores its optional original payload followed by its SHA-256. A
favorite-only record stores the source digest without its payload. Counts,
string lengths, path depth and payload sizes are bounded. The stream must end
after its authenticated end marker.

The format protects data from a provider that reads, alters, replaces or
truncates archived bytes. A provider can observe archive size and unlock mode,
and a stolen file permits offline guessing of passwords. A compromised device
or disclosed secret is outside this model. The stream codec is independent
from local document access, so a future transport can move an encrypted
archive without having media access or a backup secret.

## Backup and restore behavior

- Under Settings → Storage & backup, Encrypted backup opens the original
  Private Vault screen directly. Gallery backup & restore opens the public
  .npb workflow. The Gallery page has no duplicate Vault shortcut.
- The Vault inventory matches version 43: create, generate a recovery key,
  check, restore, transfer to another device, all eight expandable FAQs,
  backup safety reminder, completion animations and backup history. The
  original authentication, empty-Vault restore requirement and NVB1/NVB2
  compatibility remain in the same Vault code.
- All accessible folders or a selection can contribute original files.
  Favorites can be included without their payloads. Only the explicitly
  validated appearance, gallery, navigation, language, motion, haptic and
  video playback preferences are portable. Sharing privacy, permissions,
  playback positions, internal paths, credentials and grants are excluded.
- Android may redact location metadata unless exact-original access is
  granted. Public backups with media or favorite references require that
  existing permission and read through MediaStore's original-file URI.
  A read is length checked, hashed and bracketed by metadata checks, followed
  by a second inventory validation before success. MediaStore generation
  numbers are used where available. This is not a filesystem snapshot.
- The archive codec uses 64 KiB segments and bounded buffers. NPB1 caps the
  library at 100,000 records, 8,192 albums, 24 MiB of encoded manifest fields,
  and 16 TiB of referenced source bytes. The inventory uses one worker and
  stores metadata, not full-size media. The input-size limit excludes very
  large catalogs from the current version.
- SAF creates a new local document. Nuvia checks that the opened file is
  empty and seekable without truncation, then verifies the expected archive
  by reopening it from the original provider. Providers without this file
  contract are rejected for creation. A capacity check runs when available,
  and a provider may leave an empty or incomplete chosen document if
  creation is cancelled or unsuccessful. There is no general atomic rename
  or durability guarantee across SAF providers.
- Restore selection happens after a full check. The second read compares
  the exact encrypted archive fingerprint to the checked document. Public
  media first goes into operation-specific app-owned pending MediaStore
  rows. Each pending file is read back and checked against its authenticated
  hash. Publication begins after the second archive read is fully
  authenticated. A process interruption can leave a subset already
  published. Restore cleans only still-pending rows bearing its durable
  operation marker and Nuvia's owner package. After a crash, reopening the
  backup screen retries that cleanup and tells the user to check the gallery
  for files that already published.
- Restored files go to primary shared storage. Supported folder hierarchies
  are reused; other public folder paths are nested below Pictures or Movies
  as appropriate. Empty folders Nuvia can verify are recorded, but an empty
  directory is not created using a fabricated media item. The restore receipt
  reports empty folders it could not recreate. Any duplicate skip requires
  an exact SHA-256 match, otherwise a new name is chosen. Matching existing
  favorites requires a unique verified byte match among accessible items with
  the same MIME and size. Excessive candidates, unreadable originals and
  ambiguous matches are left unassigned. When archived media is restored, its
  confirmed MediaStore identity is used directly.
- Neither verification nor restore replaces an existing media file. Media
  already published before an operation stops stays in the gallery. Other
  choices and aggregate counts are shown in the restore receipt.

The document interface is independent of SAF so storage and later transport
can be tested separately. A future cloud adapter can upload and retrieve a
complete encrypted NPB1 file. Incremental backup would need a separately
versioned authenticated index and ordering contract. No remote transport,
account, scheduling or synchronization is part of this version.

## Device acceptance

Use expendable test media. Verify selected-album and Favorites-only backups,
partial Android media access, exact embedded metadata, 1.2 GB animated WebP,
large video, collisions, low space, cancelled providers, process interruption
and App Lock during backup. Include internal, removable and USB storage where
available, plus NVB1 and NVB2 checks from the existing Private Vault entry.
Measure save, reread and restore throughput with process PSS before, during
and after the workload. No device runtime measurements are inferred from APK
assembly or JVM codec tests.

## Local verification

Flutter analysis was clean and 78 Flutter tests passed. Android ran 136
JVM tests with no failures or skips, including the existing NVB1/NVB2
coverage and six new public backup tests. Android instrumentation compiled.
The locale audit verified 15 locales, 410 Flutter messages, and 692 native
messages. The 1,219,545,556-byte synthetic JVM fixture was written, read,
and hash-checked in 3.872 seconds on the development machine. That fixture
tests streaming and byte preservation, with no Android storage, actual WebP
decode, or phone memory claim. No emulator or phone was connected.
