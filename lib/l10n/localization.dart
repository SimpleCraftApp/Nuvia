import 'package:flutter/widgets.dart';

import 'generated/app_localizations.dart';
import 'generated/app_localizations_en.dart';

export 'generated/app_localizations.dart';

const systemLanguageTag = 'system';
const shippedLocaleTags = {
  'en',
  'hi',
  'es',
  'pt-BR',
  'fr',
  'it',
  'de',
  'ru',
  'bn',
  'ta',
  'id',
  'ja',
  'ko',
  'zh-Hans',
  'zh-Hant',
  'ar',
};
final nuviaSupportedLocales = List<Locale>.unmodifiable(
  AppLocalizations.supportedLocales.where(
    (locale) => shippedLocaleTags.contains(locale.toLanguageTag()),
  ),
);

Locale? nuviaLocale(String tag) {
  for (final locale in nuviaSupportedLocales) {
    if (locale.toLanguageTag() == tag) return locale;
  }
  return null;
}

Locale resolveNuviaLocale(
  List<Locale>? preferences,
  Iterable<Locale> supported,
) {
  final byTag = {
    for (final locale in supported) locale.toLanguageTag(): locale,
  };
  for (final locale in preferences ?? const <Locale>[]) {
    final exact = byTag[locale.toLanguageTag()];
    if (exact != null) return exact;
    final language = locale.languageCode;
    final region = locale.countryCode;
    final tag = switch (language) {
      'zh' =>
        locale.scriptCode == 'Hant' ||
                (locale.scriptCode == null &&
                    const {'TW', 'HK', 'MO'}.contains(region))
            ? 'zh-Hant'
            : 'zh-Hans',
      'pt' => 'pt-BR',
      _ => language,
    };
    final fallback = byTag[tag];
    if (fallback != null) return fallback;
  }
  return byTag['en'] ?? const Locale('en');
}

extension NuviaLocalization on BuildContext {
  AppLocalizations get l10n =>
      AppLocalizations.of(this) ?? AppLocalizationsEn();

  /// Keeps a filename or other source value separate from an RTL sentence.
  String isolateRtlValue(String value) =>
      Directionality.maybeOf(this) == TextDirection.rtl
          ? '\u2068$value\u2069'
          : value;
}
