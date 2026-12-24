# Official Nuvia signing

Official releases of com.simplecraft.nuvia use a dedicated RSA-4096 PKCS12 entry called `nuvia-release`. The self-signed certificate subject and issuer are CN=Nuvia Release Signing, O=SimpleCraft. Its validity runs from 24 December 2026 to 24 December 2076. SHA-256 of its DER certificate:

```text
5fd2721dd53f17e07d2307e5fcd8027e6e5639b4454c5b9bee1e62a8fd557b7b
```

Verify with `apksigner verify --verbose --print-certs PATH_TO_APK`. Compare **Signer #1 certificate SHA-256 digest** above and separately verify the APK checksum from the release. The certificate fingerprint stays constant across ordinary updates, while each APK has its own checksum.

## Maintainer builds

Keep the keystore outside the checkout. Set `nuvia.production.store` in the ignored android/local.properties to its absolute path using forward slashes, or set NUVIA_PRODUCTION_STORE for the build process. Use a private build machine. The password must come from an interactive masked prompt or a local secret manager into the short-lived NUVIA_PRODUCTION_PASSWORD environment variable. Never put it in source, shell history, local.properties or a build log.

Prepare Flutter and OCR inputs as in the README. On Windows run `powershell.exe -NoProfile -File tools/build-official.ps1` from the root. Do not enable debug logging, build scans or configuration caching. The release signing guard validates alias, certificate validity and SHA-256. Missing signing inputs fail packaging. Development settings apply only to debug. Forks must explicitly configure their own independent identity and fingerprint and distinguish their builds from SimpleCraft.

Keep two independently protected offline copies of the keystore in separate locations. Preserve the password in a separate password manager. Check the file hashes against the original and test reading each backup with keytool's interactive prompt before relying on it. Do not disclose or upload the keystore. Losing the key or password can prevent future updates.

## Installation boundary

Development-signed builds through local v69 cannot receive the public candidate as a normal update. [Back up and test recovery first](migration.md). The release tag identifies the source plus signing and release documentation. RC1 re-signs the previously tested optimized v69 ARM64 payload. All 704 original ZIP entries have identical content. Signature metadata is excluded from this comparison. No signing credentials are required for debug builds.
