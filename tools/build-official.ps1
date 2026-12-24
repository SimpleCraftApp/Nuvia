# SPDX-License-Identifier: GPL-3.0-only
$ErrorActionPreference = 'Stop'
if ($env:NUVIA_PRODUCTION_PASSWORD) { throw 'Start a fresh shell without a signing password.' }
Set-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)
$secret = Read-Host 'Nuvia production signing password' -AsSecureString
try {
    $env:NUVIA_PRODUCTION_PASSWORD = [Net.NetworkCredential]::new('', $secret).Password
    $env:GRADLE_OPTS = "$env:GRADLE_OPTS -Dorg.gradle.daemon=false -Dorg.gradle.configuration-cache=false"
    & flutter build apk --release --no-pub --target-platform android-arm64
    if ($LASTEXITCODE -ne 0) { throw 'Release build failed. Do not distribute any existing output.' }
} finally {
    Remove-Item Env:NUVIA_PRODUCTION_PASSWORD -ErrorAction SilentlyContinue
    $secret.Dispose()
}
