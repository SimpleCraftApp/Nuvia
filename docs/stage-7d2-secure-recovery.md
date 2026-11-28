# Stage 7D.2 secure recovery

## Authority

App Lock and Private Vault each have an independent credential record. The existing biometric-unlock alias and binding are unchanged. Explicit recovery opt-in uses a second Keystore alias ending in `.biometric-recovery`. Enrollment requires fresh verification of that lock’s current PIN or pattern and its own per-use Android `BIOMETRIC_STRONG` prompt. Each recovery envelope binds the recovery purpose, security domain and credential salt as AES-GCM associated data. Android 29 uses per-operation biometric authorization. Android 30 and later specify `AUTH_BIOMETRIC_STRONG` with a zero validity duration. Enrollment invalidation and platform biometric lockout remain in effect.

Recovery requires a fresh prompt and a matching Cipher instance. The native engine consumes that prompt once and issues an in-memory replacement capability bound to the engine, foreground epoch, credential salt and a two-minute deadline. It does not grant access to the gallery, vault, backup or settings. A background transition, losing the window, cancellation, or an active retry delay blocks recovery. The worker rechecks the epoch after deriving the new credential. Publication uses the existing atomic encrypted record and clears both biometric bindings after replacement. Successful reset returns to credential verification. The user can re-enroll each biometric feature with the new credential. A process interruption before atomic publication leaves the original credential. An interruption once publication starts can leave the new credential committed. Use the new credential if the change completed.

Legacy credential records and unlock-only biometric records preserve their encoding and remain readable. Records with the new recovery binding append an authenticated flags byte and its fixed-size envelopes inside the existing encrypted record. Earlier builds can reject records containing this extension. The separate Keystore-wrapped vault root, SQLCipher catalog and encrypted media are untouched by credential replacement.

## Portable backup recovery

NVB1 keeps the original passphrase format, including all 600,000 PBKDF2-HMAC-SHA256 iterations. NVB2 uses one independent recovery key per file. The key starts with `NVR2`, followed by eight groups of 32 random bits and one 32-bit truncated SHA-256 checksum group in hexadecimal. The checksum catches ordinary transcription mistakes. It carries no authorization of its own.

| Bytes | NVB2 field |
| --- | --- |
| 0–3 | ASCII `NVB2` |
| 4–7 | Big-endian suite identifier 2 |
| 8–11 | Reserved zero |
| 12–27 | Random 16-byte salt |
| 28–39 | Random 12-byte AES-GCM wrapping nonce |
| 40–87 | Wrapped random 32-byte backup key and 16-byte authentication tag |

Tink HKDF-SHA256 uses the 256 random key bits, the header salt and the UTF-8 context `Nuvia/NVB2/wrap` to derive a 32-byte wrapping key. JCA AES-256-GCM authenticates the first 40 bytes when wrapping the random backup key. Tink streaming AEAD binds the entire 88-byte prefix to the content. The manifest, media bytes, digests and terminal marker remain the same as NVB1. Format identification is only a prompt hint. Key verification and restore authenticate the archive through EOF before publishing. NVB2 supports recovery-key access and NVB1 supports passphrase access. A backup file never carries a live-vault key or credential. [NVB1 format and publication details](stage-5e-biometrics-backup-recovery.md)

New recovery keys are revealed during creation within a short foreground session following fresh vault credential verification. Nuvia clears the displayed key and owned character arrays when that session ends. Save the key before creating the archive. If you leave to save it, Nuvia keeps only a short-lived in-memory fingerprint and the chosen document. Resume by authenticating again and entering the same key. Process death abandons that unfinished operation. Keyed backups can be verified or restored by entering the corresponding key. The destination vault must have independent local credentials and remain empty. Recovery results cannot overwrite an existing locked vault. Keyed backups issued by this build require NVB2 support.

The Android clipboard entry is marked sensitive. Nuvia attempts to clear it after 60 seconds using both a unique clip marker and a content digest. An OS clipboard access restriction or a lost process can prevent cleanup. Another app, input method or clipboard history can retain copied text. Store the archive and its secret separately.

## POCO F6 device checks

- Opt in to biometric unlock and recovery separately for each lock. Try a fresh recovery, cancellation, retry cooldown, adding or removing a fingerprint, HyperOS App Lock, screen-off, rotation and Home. Verify that a recovery for one lock does not affect the other.
- Use disposable media to exercise Photos and Albums, private search, Favorites, selection and Lock Vault. Confirm the old credential fails after recovery and the new credential opens the same media, albums and favorites.
- Create a passphrase backup and a recovery-key backup. Test both against wrong secrets and a tampered or truncated file. Restore on a separately initialized empty vault. Compare source bytes, metadata, covers and favorites. Attempt cancellation and low-storage failure with disposable files.
- Check screenshots, recents and clipboard behavior while a disposable key is visible. Check the theme and large-text layouts, long-file throughput and restore after a compatible signed upgrade. Emulator checks do not establish physical strong-biometric behavior.
