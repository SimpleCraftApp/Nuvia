#!/usr/bin/env bash
set -euo pipefail

package=com.simplecraft.nuvia
apk=build/app/outputs/flutter-apk/app-debug.apk

build_signed() {
  local version=$1 certificate=$2 output=$3 signer badging sdk
  sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Android SDK path is required}}
  signer="$sdk/build-tools/35.0.0/apksigner"
  if [[ ! -x "$signer" ]]; then
    sdkmanager 'build-tools;35.0.0'
  fi

  NUVIA_DEVELOPMENT_SIGNING=1 flutter build apk --debug --no-pub --build-number="$version"
  local report observed identity
  report=$("$signer" verify --verbose --print-certs "$apk")
  if ! grep -Fxq 'Number of signers: 1' <<<"$report"; then
    echo 'Expected exactly one Android APK signer.' >&2
    exit 1
  fi
  observed=$(awk 'tolower($0) ~ /^[[:space:]]*signer.*certificate.*sha-?256/ {print $NF}' <<<"$report" | tr -d '[:space:]:')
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
    git worktree add --detach "$dir/base" HEAD^1
    (cd "$dir/base"; flutter pub get --enforce-lockfile; build_signed 1001 "$certificate" "$dir/old.apk")
    git worktree remove --force "$dir/base"
    build_signed 1002 "$certificate" "$dir/new.apk"
    sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?}}
    "$sdk/build-tools/35.0.0/apksigner" sign --ks "$NUVIA_DEV_KEYSTORE_PATH" --ks-key-alias "$NUVIA_DEV_KEY_ALIAS" \
      --ks-pass env:NUVIA_DEV_STORE_PASSWORD --key-pass env:NUVIA_DEV_KEY_PASSWORD \
      --out "$dir/test.apk" build/app/outputs/apk/androidTest/debug/app-debug-androidTest.apk
    rm -f -- "$NUVIA_DEV_KEYSTORE_PATH"
    echo "NUVIA_UPDATE_FIXTURE_DIR=$dir" >> "$GITHUB_ENV"
    ;;
  smoke-install)
    # This runs only on the disposable CI emulator, after instrumentation installs the test build.
    [[ "${GITHUB_ACTIONS:-}" == true ]]
    if [[ "$(adb shell getprop ro.boot.qemu | tr -d '\r')" != 1 &&
          "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" != 1 ]]; then
      echo 'The signing compatibility fixture requires the disposable CI emulator.' >&2
      exit 1
    fi
    dir=${NUVIA_UPDATE_FIXTURE_DIR:?}
    tag=$(cat /proc/sys/kernel/random/uuid)
    probe() {
      local phase=$1
      adb shell am instrument -w -r -e class "$package.VaultUpgradeTest#preserveAuthenticatedVaultAcrossUpdate" \
        -e nuviaUpgradePhase "$phase" -e nuviaUpgradeId "$tag" "$package.test/androidx.test.runner.AndroidJUnitRunner" \
        | tr -d '\r' | tee "$dir/$phase.log"
      grep -Fq 'OK (1 test)' "$dir/$phase.log"
      grep -Fxq 'INSTRUMENTATION_CODE: -1' "$dir/$phase.log"
    }
    preview_setup() {
      local revision=$1
      adb shell am instrument -w -r -e class "$package.SecuritySetupComparisonTest#captureBlankCredentialSetupScreens" \
        -e nuviaSecuritySetupPreview "$revision" "$package.test/androidx.test.runner.AndroidJUnitRunner" \
        | tr -d '\r' | tee "$dir/setup-$revision.log"
      grep -Fq 'OK (1 test)' "$dir/setup-$revision.log"
      grep -Fxq 'INSTRUMENTATION_CODE: -1' "$dir/setup-$revision.log"
    }
    if adb shell pm path "$package.test" | grep -q "^package:"; then adb uninstall "$package.test"; fi
    if adb shell pm path "$package" | grep -q "^package:"; then adb uninstall "$package"; fi
    adb install "$NUVIA_UPDATE_FIXTURE_DIR/old.apk"
    adb install -t "$dir/test.apk"
    probe seed
    if [[ "${NUVIA_CAPTURE_SECURITY_SETUP:-}" == 1 ]]; then preview_setup before; fi
    printf 'retained-across-update\n' | adb shell run-as "$package" sh -c '"cat > nuvia_update_probe"'
    adb install -r "$NUVIA_UPDATE_FIXTURE_DIR/new.apk"
    probe verify
    if [[ "${NUVIA_CAPTURE_SECURITY_SETUP:-}" == 1 ]]; then preview_setup after; fi
    adb shell run-as "$package" cat nuvia_update_probe | tr -d '\r' | grep -Fx 'retained-across-update'
    adb shell dumpsys package "$package" | grep -E 'versionCode=1002( |$)'
    ;;
  *) echo 'Expected publish, fixture or smoke-install.' >&2; exit 2 ;;
esac
