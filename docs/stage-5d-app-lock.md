# Independent Nuvia App Lock

App Lock starts disabled and is available in Settings → Privacy & Security → App Lock. It gates access to Nuvia. Other applications can still access ordinary unencrypted device media according to Android permissions. Private Vault keeps its own credential, Keystore alias, retry record and native session.

## Native enforcement

The Main, native media viewer, Private Vault and App Lock settings activities share the process-local app authorization state. The launcher is the only exported activity. Native authorization gates gallery method calls, viewer initialization and Vault entry. A secure native window covers protected content while the credential record loads or authentication is required. Hidden content cannot receive input or appear in the accessibility tree. Existing Flutter navigation state can resume after successful authentication.

Each authentication challenge has a native owner and epoch. Moving between Nuvia activities preserves app authorization while another Nuvia window remains started. A permission dialog that only pauses a window does not start the app background timer. A full-screen picker or another app can stop all Nuvia activities and start that timer. Deadlines use elapsed realtime and are checked when returning. Screen-off revokes app authorization and any pending challenge. Process restart begins without app authorization. Recreation checks the same gate and locks if the recreated activity was the last started Nuvia window. Late callbacks can persist a change that completed before revocation, but cannot restore access.

Public playback pauses when leaving the foreground and releases its viewer on stop or revocation. The vault still runs its independent foreground checks and clears its private viewer on pause. API 33 and above use Android's recent-app snapshot control. Earlier supported APIs use the secure window flag for preview protection, which also blocks screenshots. Authentication and App Lock settings always use a secure window.

## Credentials

App Lock uses the existing PBKDF2-HMAC-SHA256 verifier with a random salt, 600,000 iterations and persistent retry delays. The versioned record lives under Android's no-backup directory and is authenticated by its own Android Keystore AES-GCM key. Its enabled flag is authenticated with the other policy fields. Disabling retains the verifier and requires the current credential. Re-enabling after disable also verifies it. Changing a credential, timeout, pattern trail or preview protection requires a fresh check. A missing key or corrupt record fails closed. There is no recovery credential. App Lock and the vault use separate encrypted records, so changing or disabling App Lock leaves the existing vault key hierarchy and encrypted items accessible through the vault’s own credential.

Cold startup reads one small record on the bounded native authentication worker. Verification and atomic storage writes run off the UI thread. Normal foreground authorization uses an in-memory check and only resumed windows subscribe to state changes. No persistent service, OEM hook or new permission is required. No startup timing is asserted.

## Device validation

Use disposable media to exercise cold startup, launcher and supported entry routes, Home/recents, Back, rotation, process termination, each background interval, screen-off, permissions and document pickers. Check gallery navigation into the public viewer and into the Private Vault with both locks enabled. Confirm only the correct credential opens each boundary, playback stops when Nuvia is locked, and recents shows a protected preview when configured. On HyperOS, test Nuvia with the system App Lock enabled separately. A compromised operating system, root access or forensic memory access is outside this boundary. Keep a separate backup of important media.

For the current biometric unlock and portable media recovery workflows, see [Stage 5E](stage-5e-biometrics-backup-recovery.md).
