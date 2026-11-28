# Development APK signing

## Testing APKs

The Android workflow publishes one `Nuvia-Testing-Debug-APK-<commit>` artifact from its API 35 job. Open the successful workflow run, download the ZIP from **Artifacts**, and extract `app-debug.apk`. This build uses Android's standard debug signing and is available independently of persistent signing on main.

Debug certificates can differ between CI runs and from the persistent development certificate. Android may reject an in-place update. **Uninstalling Nuvia or clearing its data can permanently remove Private Vault data and device keys.** Install the testing APK on a spare device or emulator if your current installation holds important private media. Use an APK signed with the same established certificate for in-place updates.


Successful `main` pushes and manual Android workflow runs on `main` publish a development APK after both emulator test jobs pass. Pull requests run the regular tests without signing secrets. Changes to signing also test an in-place update using an isolated test key and confirm that an app-private file survives.

## One-time setup

Choose the signer before distributing the first build under this workflow. If you own the exact key used to sign an installed APK and want to preserve its data through an update, use that keystore and alias. Compare the certificate SHA-256 from the old APK with `apksigner verify --print-certs old.apk`. Otherwise, generate a dedicated development key with JDK 17. Keep the keystore and passwords in a secure backup outside the repository.

```sh
keytool -genkeypair -storetype PKCS12 -keystore nuvia-development.p12 \
  -alias nuvia-development -keyalg RSA -keysize 2048 -validity 10000
```

In the GitHub repository under **Settings → Secrets and variables → Actions**, create the following repository secrets.

| Secret | Value |
| --- | --- |
| `NUVIA_DEV_KEYSTORE_BASE64` | Base64 of the entire keystore, on a single line |
| `NUVIA_DEV_STORE_PASSWORD` | Keystore password |
| `NUVIA_DEV_KEY_ALIAS` | Signing key alias, such as `nuvia-development` |
| `NUVIA_DEV_KEY_PASSWORD` | Key password. Use the same password for a newly generated PKCS#12 file. |

On macOS or Linux, `base64 < nuvia-development.p12 | tr -d '\n'` produces the value. In PowerShell, use `[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\nuvia-development.p12).Path))`. Transfer the value directly to GitHub and clear the clipboard afterward. Treat the encoded value as a signing secret.

Run `keytool -list -v -keystore nuvia-development.p12 -alias nuvia-development`. Under **Actions → Variables**, create `NUVIA_DEV_CERT_SHA256` using the SHA-256 certificate fingerprint with the colons removed. This independent check prevents an accidental key change from publishing an incompatible APK. After merging the signing changes, run the Android workflow on `main` if the secrets were added after the merge build started.

## Updates and existing installations

Sign in to GitHub, download the `nuvia-development-…` artifact from a successful main run and extract `nuvia-development.apk`. Install it over the previous copy. The application ID is `com.aylinlabs.nuvia`. Android matches its signing certificate and enforces the version code. CI assigns `1000 + github.run_number`, above the repository's legacy version code of 1. A new workflow run increments the code. Retrying a run reuses its code. Keep the Android workflow's counter when changing CI so later builds continue to increase.

Earlier CI runners created their own debug keystores. Where the original signer is unavailable, Android rejects an in-place update. Keep that installation to retain its data. If you choose to migrate to the new signer, first export important vault media, verify the exported files and keep a separate backup. Then uninstall the old app and install the new APK. Uninstalling deletes app-private data and the device-bound vault keys, so copying encrypted vault files alone cannot restore the vault. Settings and other app-private state may need to be recreated.

This signer is for development APKs. Store future production signing credentials separately. A production APK using a different certificate would likewise require a migration for devices running the development package. [Android app signing](https://developer.android.com/studio/publish/app-signing)
