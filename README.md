# Nuvia

Nuvia is an Android gallery project. Stage 0 currently contains a minimal Flutter application and a Kotlin platform channel; gallery and vault features are future work.

## Build

Use Flutter 3.29.3, Java 17, and a configured Android SDK. Run `flutter pub get --enforce-lockfile`, `dart format --output=none --set-exit-if-changed lib test`, `flutter analyze`, `flutter test`, and `flutter build apk --debug`.

GitHub Actions runs the same checks and uploads a debug APK as a workflow artifact for 14 days. Open the successful workflow run, download the artifact ZIP, extract it, and install the APK on an Android device. Debug builds are for testing only; builds signed with different debug keys may not upgrade one another.

Minimum Android version is 10 (API 29). No media permissions are requested.
