# Contributing to Nuvia

Start with the [build guide](README.md#building-from-source). For a change that affects encrypted data, permission handling or media deletion, discuss the intended behavior privately if it could reveal a security issue. See [SECURITY.md](SECURITY.md).

1. Branch from the current main branch. Keep one behavioral change per pull request and explain the problem it solves.
2. Follow nearby Dart and Kotlin conventions. Use the existing Flutter widgets and native Android views. Keep decoding bounded, release readers on cancellation and keep protected screens protected.
3. Add regression coverage. Run the checks in the build guide and list the Android version, emulator or device, and checks you actually ran. Use disposable synthetic fixtures. Never submit personal media, credentials or private logs.
4. Update English source strings and corresponding interface catalogs together. Preserve placeholders and plural categories. Regenerate Flutter accessors, run the locale verifier and check narrow screens, RTL and large text.
5. Document new dependencies, their licenses, permissions, offline behavior and size impact. Include attribution for assets and submit only work you can offer under the project license.

Build and test locally while hosted CI is paused. Do not commit signing material, local SDK paths or build output. No copyright assignment is requested.
