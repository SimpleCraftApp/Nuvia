#!/usr/bin/env bash
set -euo pipefail

package=com.aylinlabs.nuvia
apk=build/app/outputs/flutter-apk/app-debug.apk

build_signed() {
  local version=$1 certificate=$2 output=$3 signer badging sdk
  sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Android SDK path is required}}
  signer=$(find "$sdk/build-tools" -mindepth 2 -maxdepth 2 -type f -name apksigner | sort -V | tail -n1)
  [[ -n "$signer" ]] || { echo 'Android Build Tools apksigner is required.' >&2; exit 1; }

  NUVIA_DEVELOPMENT_SIGNING=1 flutter build apk --debug --build-number="$version"
  local report observed identity
  report=$("$signer" verify --verbose --print-certs "$apk")
  if ! grep -Fxq 'Number of signers: 1' <<<"$report"; then
    echo 'Expected exactly one Android APK signer.' >&2
    exit 1
  fi
  observed=$(awk -F': ' '/^Signer #1 certificate SHA-256 digest: / {print $2}' <<<"$report" | tr -d '[:space:]:')
  if [[ "${observed,,}" != "${certificate,,}" ]]; then
    echo "::error::APK certificate mismatch. Observed SHA-256: $observed"
    exit 1
  fi
  badging=$("${signer%/*}/aapt2" dump badging "$apk")
  identity=$(sed -n 's/^package: name=\x27\([^\x27]*\)\x27 versionCode=\x27\([^\x27]*\)\x27.*/\1 \2/p' <<<"$badging")
  if [[ "$identity" != "$package $version" ]]; then
    echo "::error::Expected APK identity $package $version. Found: $identity"
    exit 1
  fi
  install -Dm644 "$apk" "$output"
  echo "Verified $package, version code $version, certificate SHA-256 $certificate"
}

case "${1:-}" in
  publish)
    for input in NUVIA_DEV_KEYSTORE_BASE64 NUVIA_DEV_STORE_PASSWORD NUVIA_DEV_KEY_ALIAS NUVIA_DEV_KEY_PASSWORD NUVIA_DEV_CERT_SHA256; do
      if [[ -z "${!input:-}" ]]; then
        echo "::error::Missing $input. See docs/development-signing.md for one-time setup."
        exit 1
      fi
    done
    [[ "$NUVIA_DEV_CERT_SHA256" =~ ^[a-fA-F0-9]{64}$ ]]
    [[ "$GITHUB_RUN_NUMBER" =~ ^[1-9][0-9]{0,9}$ ]]
    version=$((1000 + GITHUB_RUN_NUMBER))
    (( version <= 2100000000 ))
    umask 077
    export NUVIA_DEV_KEYSTORE_PATH
    NUVIA_DEV_KEYSTORE_PATH=$(mktemp "$RUNNER_TEMP/nuvia-keystore.XXXXXXXX")
    trap 'rm -f -- "$NUVIA_DEV_KEYSTORE_PATH"' EXIT
    printf '%s' "$NUVIA_DEV_KEYSTORE_BASE64" | base64 --decode > "$NUVIA_DEV_KEYSTORE_PATH"
    unset NUVIA_DEV_KEYSTORE_BASE64
    build_signed "$version" "$NUVIA_DEV_CERT_SHA256" "$RUNNER_TEMP/nuvia-distribution/nuvia-development.apk"
    ;;
  fixture)
    dir=$(mktemp -d "$RUNNER_TEMP/nuvia-update.XXXXXXXX")
    export NUVIA_DEV_KEYSTORE_PATH="$dir/fixture.p12" NUVIA_DEV_STORE_PASSWORD=fixture-only
    export NUVIA_DEV_KEY_ALIAS=fixture NUVIA_DEV_KEY_PASSWORD=fixture-only
    keytool -genkeypair -keystore "$NUVIA_DEV_KEYSTORE_PATH" -storetype PKCS12 -alias "$NUVIA_DEV_KEY_ALIAS" \
      -storepass "$NUVIA_DEV_STORE_PASSWORD" -keyalg RSA -keysize 2048 -validity 2 -dname 'CN=CI update fixture'
    certificate=$(keytool -exportcert -keystore "$NUVIA_DEV_KEYSTORE_PATH" -alias "$NUVIA_DEV_KEY_ALIAS" \
      -storepass "$NUVIA_DEV_STORE_PASSWORD" | sha256sum | cut -d ' ' -f1)
    build_signed 1001 "$certificate" "$dir/old.apk"
    build_signed 1002 "$certificate" "$dir/new.apk"
    rm -f -- "$NUVIA_DEV_KEYSTORE_PATH"
    echo "NUVIA_UPDATE_FIXTURE_DIR=$dir" >> "$GITHUB_ENV"
    ;;
  smoke-install)
    # This runs only on the disposable CI emulator, after instrumentation installs the test build.
    if adb shell pm path "$package" | grep -q "^package:"; then adb uninstall "$package"; fi
    adb install "$NUVIA_UPDATE_FIXTURE_DIR/old.apk"
    printf 'retained-across-update\n' | adb shell run-as "$package" sh -c '"cat > nuvia_update_probe"'
    adb install -r "$NUVIA_UPDATE_FIXTURE_DIR/new.apk"
    adb shell run-as "$package" cat nuvia_update_probe | tr -d '\r' | grep -Fx 'retained-across-update'
    adb shell dumpsys package "$package" | grep -E 'versionCode=1002( |$)'
    ;;
  *) echo 'Expected publish, fixture or smoke-install.' >&2; exit 2 ;;
esac
