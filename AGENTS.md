# Nuvia development instructions

## Temporary local-build policy

- Build and validate locally until the repository owner explicitly authorizes GitHub Actions again. Keep repository Actions disabled. Do not dispatch, retry, or rely on hosted workflows for development during the pause.
- Preserve the existing workflow definitions, signing configuration, and signing secrets. The repository-level pause is reversible in Settings → Actions → General. Restore the previous “Allow all actions and reusable workflows” setting only with explicit authorization.
- Use the project's pinned Flutter and Android toolchain. Run formatting, analysis, Flutter tests, Android unit tests, and the Android build as applicable. Report the exact checks run and any blockers or unavailable device tests.
- Use the existing Gradle debug signing configuration for local testing. For an in-place update, use the same authorized signing certificate as the installed APK and verify the package identity, certificate, and version code. Keep development signing inputs outside the repository and never substitute a throwaway key for a distributable build.
- Keep generated APKs and keystores outside Git. For each delivered APK, record its source commit, exact accessible path, signature verification, and any limits on update compatibility.
