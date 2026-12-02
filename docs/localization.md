# Nuvia localization

This draft ships English and the System default preference, which falls back to English when no installed app catalog matches the device. The searchable Language picker lists only shipped app catalogs. Native Android activities use the same published language set as Flutter and Android's per-app settings.

The first extraction covers the Language picker, Settings section labels, parts of General and Gallery, Playback and About, gallery navigation, public media confirmation and result messages, and parts of native authentication, recovery, Private Vault, the viewer, editor and wallpaper preview. Some app-owned text remains in Dart and Kotlin. Native Android permissions, biometric prompts and the system wallpaper UI are provided by Android.

## Catalogs and validation

- Keep complete Flutter messages in `lib/l10n/app_en.arb`. Regenerate and commit the accessors when a catalog changes. The pinned Flutter Gradle plugin otherwise treats the same generated files as outputs of both debug and profile builds.
- Keep native messages and plurals in `android/app/src/main/res/values/`. Use one resource for a complete sentence, positional arguments in native format strings and typed ICU placeholders in ARB files.
- Check coverage, matching release language sets, placeholder names and UTF-8 with `python tools/verify_localizations.py`. Formatting, analysis and the standard Flutter and Android tests still apply.
- When a locale is complete, add its ARB file and matching Android resource directory, then add the same BCP 47 tag to `shippedLocaleTags`, `NuviaLocales.supportedTags`, and `res/xml/locales_config.xml`.
- Keep names supplied by the user and identifiers supplied by MediaStore or the vault as data. Translate only app-owned labels and messages.

```sh
flutter gen-l10n --arb-dir lib/l10n --template-arb-file app_en.arb --output-dir lib/l10n/generated --no-synthetic-package --preferred-supported-locales=en
dart format lib/l10n/generated
```

## Review before enabling further languages

Complete extraction and review are pending for Hindi (`hi`), Bengali (`bn`), Tamil (`ta`), Spanish (`es`), Brazilian Portuguese (`pt-BR`), French (`fr`), German (`de`), Russian (`ru`), Arabic (`ar`), Indonesian (`id`), Japanese (`ja`), Korean (`ko`), Simplified Chinese (`zh-Hans`) and Traditional Chinese (`zh-Hant`).

Review Private Vault, App Lock, Recycle Bin, Favorites, Move to bin, Delete permanently, Restore, Biometric unlock and recovery, and Media management access for consistent terminology in each locale. Verify the meaning of destructive actions, account and credential recovery, and backup restoration with native speakers. Preserve the Nuvia and SimpleCraft names.

On Android, check external per-app language changes on API 33+, in-app selection on API 29–32, and locked and unlocked navigation. For each enabled language, check large text and interface scale, the chosen font and Android glyph fallback, plural and date formats, and important confirmation screens. Check Arabic reading order and directional controls while keeping image and video content in its original orientation.
