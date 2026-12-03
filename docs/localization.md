# Nuvia localization

The Stage 8C.3 testing build offers English, Hindi, Spanish, Brazilian Portuguese, French, German, Russian, Bengali, Tamil, Indonesian, Japanese, Korean, Simplified Chinese, Traditional Chinese, Arabic and System default. The picker searches native names, English names and language tags. Flutter, native activities and Android's per-app settings share the same language list. Language selection works offline.

System default tries the device's languages in order. For each candidate it tries the exact tag, then a base-language match or the app's script/region mapping. An explicitly requested Chinese script wins over the region. Without an explicit script, China and Singapore resolve to Simplified Chinese, and Taiwan, Hong Kong and Macao resolve to Traditional Chinese. Other Chinese regions default to Simplified Chinese. Other Portuguese variants fall back to Brazilian Portuguese. Only installed app catalogs participate. If none matches, Nuvia uses English.

Android provides the system media permission, biometric and wallpaper interfaces. Media filenames, album names, codec names and raw diagnostic keys come from their source data. The selected interface font uses system glyph fallback on Android.

## Catalogs and validation

- Keep complete Flutter messages in `lib/l10n/app_en.arb`. Regenerate and commit the accessors when a catalog changes. The pinned Flutter Gradle plugin otherwise treats the same generated files as outputs of both debug and profile builds.
- Keep native messages and plurals in `android/app/src/main/res/values/`. Use one resource for a complete sentence, positional arguments in native format strings and typed ICU placeholders in ARB files.
- Run `python tools/verify_localizations.py` for key and type parity, plural categories, encoding, resource uniqueness, locale lists and generated signatures. To verify the full generated output, regenerate and format in a temporary directory, then pass `--generated-dir` with that directory.
- Run `python tools/audit_localized_ui.py` to find likely uncataloged UI literals and count distinct catalog references by feature. Keys can appear in multiple rows. Review computed messages, enum labels and indirectly resolved text when changing a feature. A clean scan covers the patterns it recognizes.
- When a locale is complete, add its ARB file and matching Android resource directory, then add the same BCP 47 tag to `shippedLocaleTags`, `NuviaLocales.supportedTags`, and `res/xml/locales_config.xml`.
- Flutter's generator requires base-language catalogs for the Brazilian Portuguese and Chinese variants. Keep `app_pt.arb` aligned with `app_pt_BR.arb`, and `app_zh.arb` aligned with `app_zh_Hans.arb`. The base tags are hidden from the picker. Traditional Chinese has its own catalog and uses regional terms such as 影片, 檔案, 相簿, and 垃圾桶.
- Keep names supplied by the user and identifiers supplied by MediaStore or the vault as data. Translate only app-owned labels and messages.

```sh
flutter gen-l10n --arb-dir lib/l10n --template-arb-file app_en.arb --output-dir lib/l10n/generated --no-synthetic-package --preferred-supported-locales=en
dart format lib/l10n/generated
```

## Translation and Android review

Stage 8C.3 used offline translation assistance and targeted edits to product terms, plural forms and safety-sensitive copy. Traditional Chinese uses regional terminology in addition to script-specific glyphs. Native-speaker review and Android device verification are still pending.

Arabic Settings and picker content inherit the resolved RTL direction. Navigation and back affordances follow that direction. The video transport and seek timeline stay left-to-right, as do the physical pattern positions used by existing credentials. Gallery semantics isolate filenames inside RTL announcements. The app uses Android system glyph fallback alongside the chosen interface font. Widget previews use Windows-host fallback fonts for a representative visual check.

Review Private Vault, App Lock, Recycle Bin, Favorites, Move to bin, Delete permanently, Restore, Biometric unlock and recovery, and Media management access for consistent terminology in each locale. Verify the meaning of destructive actions, account and credential recovery, and backup restoration with native speakers. Preserve the Nuvia and SimpleCraft names.

On Android, check external per-app language changes on API 33+, in-app selection on API 29–32, and locked and unlocked navigation. For each enabled language, check large text and interface scale, the chosen font and Android glyph fallback, plural and date formats, and important confirmation screens. Check Arabic reading order and directional controls while keeping image and video content in its original orientation.
