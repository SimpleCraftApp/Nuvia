# Stage 5A security design

Private Vault is an authenticated development shell with separate Photos and Albums views. It acquires no private media and creates no albums or encrypted media objects. The gallery, MediaStore permissions, and existing viewer retain their current behavior.

## Authentication and domain boundaries

Flutter can read the entry mode and request an internal Android screen through a narrow method channel. A non-exported Activity owns PIN entry, pattern entry and confirmation. Credentials travel as transient native character arrays. The Activity and its worker clear owned buffers on submission, cancellation and lifecycle transitions. Android’s secure window flag protects authentication and configuration surfaces. On Android 13 and later, the empty shell can opt into screenshots while recent-app snapshots remain disabled. Earlier Android versions keep the shell secure.

The Kotlin session owns the unlock decision and requires a foreground epoch for authentication and settings changes. Vault and future App Lock have separate domain identifiers and Keystore aliases. Future App Lock needs its own record, retry policy, session and recovery design. There is no app-wide enforcement in Stage 5A. Nuvia uses the Android device lock state only as a reason to end its own session. Its credentials are separate from Android screen lock and OEM App Lock, so the system layer can continue to gate the app independently.

## Credential protection

Version 1 derives a 32-byte verifier with PBKDF2-HMAC-SHA256, 600,000 iterations and a fresh 16-byte random salt per credential. Verification compares verifiers in constant time after validating the input form. The native worker serializes verification and storage writes. Credential changes require an authenticated session and preserve the Vault options. [OWASP password storage guidance](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)

A per-domain 256-bit AES key in Android Keystore encrypts and authenticates the credential, settings and retry state using GCM with a provider-generated nonce. The schema version and domain are authenticated as associated data. Android’s AtomicFile stages and replaces records in the app’s no-backup directory. The implementation verifies the committed ciphertext after writes. Android excludes this directory from backup and transfer. [Android Keystore](https://developer.android.com/privacy-and-security/keystore) · [Android backup exclusions](https://developer.android.com/identity/data/autobackup)

An unreadable or invalid record, missing key, or Keystore error locks the session and shows an unavailable state. An interrupted first write can leave a key without a committed record and is treated as unavailable. Stage 5A has no recovery or reset flow. Uninstalling or losing the device-bound keys may make future private media inaccessible without a suitable encrypted backup.

## Attempts, sessions and entry

The first two failures allow an immediate retry. Subsequent consecutive failures wait 5, 15, 30, 60, 120 and then 300 seconds. The encrypted record tracks failures and the retry deadline against Android’s elapsed time and boot count. Wall-clock adjustments have no effect. A reboot with a stored deadline starts the corresponding delay again on first access. If the boot counter is unavailable, a new process conservatively starts that delay again. Successful verification clears the throttle.

Sessions start locked and live only in the native process. Leaving the Vault or recreating its Activity ends the session. Screen-off ends the session regardless of the background policy. When the Activity stops, the policy locks immediately or allows a 30-second, one-minute or five-minute background window. The native authority checks the deadline before displaying content again. Pausing or locking invalidates in-flight unlock results. Failed attempts that finish after pausing still update the throttle.

The default Folder mode adds a UI-only Private entry to Albums. Hidden gesture mode accepts a single downward pull of at least 112 logical pixels from the absolute top of the unfiltered Photos timeline, on release. Both mode enables both entrances. Flutter waits for the native mode before presenting either shortcut. Privacy & Security remains an authenticated route to the vault, including when the gallery lacks media access.

## Threat model and later stages

The design targets casual device access and ordinary in-app guessing. Four-digit PINs, six-digit PINs and patterns have limited entropy. Hardware backing depends on the device, and a rooted device, compromised OS, app instrumentation or forensic attacker is outside the protection this stage can establish. Restoring historical encrypted records in a compromised sandbox may roll back retry state. Android secure-window controls also cannot prevent an external camera recording the screen.

Stage 5B should create a distinct device-bound wrapping key in Android Keystore and a random Vault root key, with independently generated per-object data keys. Keep the credential-record key separate from this hierarchy. Gate unwrapping on a current native Vault session and clear unwrapped keys on lock where supported. Credential updates should replace the verifier while keeping existing media keys accessible through that hierarchy. Short credentials provide access verification only. Design key loss detection, rotation and transactional updates before storing media. Stage 5C should keep encrypted media and metadata in app-private storage, with authenticated album and object identifiers and explicit import/export. Backup, recovery and biometrics require separate designs in Stage 5E.

## Physical-device verification

Check Android system Back and rotation from setup, unlock, settings and the empty shell. Verify default Folder, Hidden gesture and Both with empty and populated galleries, scrolling, pinch, selection and search. Verify retries through process restart and reboot, screen locking with each policy, screenshot and recent-app behavior, TalkBack, font scaling and all themes. Verify coexistence with HyperOS App Lock on a physical device with both the OEM restriction and Nuvia Vault configured.

For the current biometric unlock and portable media recovery workflows, see [Stage 5E](stage-5e-biometrics-backup-recovery.md).
