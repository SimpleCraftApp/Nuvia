import 'package:flutter/widgets.dart';

import 'generated/app_localizations.dart';
import 'generated/app_localizations_en.dart';

export 'generated/app_localizations.dart';

const systemLanguageTag = 'system';
const shippedLocaleTags = {'en'};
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

extension NuviaLocalization on BuildContext {
  AppLocalizations get l10n =>
      AppLocalizations.of(this) ?? AppLocalizationsEn();
}
