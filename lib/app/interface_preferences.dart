import 'package:flutter/material.dart';

import '../l10n/localization.dart';

enum InterfaceFont {
  system(null, 'sans-serif'),
  manrope('Manrope', 'Manrope'),
  googleSans('Google Sans', 'Google Sans'),
  roboto('Roboto', 'Roboto'),
  varelaRound('Varela Round', 'Varela Round'),
  fredoka('Fredoka SemiBold', 'Fredoka'),
  plusJakartaSans('Plus Jakarta Sans', 'Plus Jakarta Sans');

  const InterfaceFont(this._brand, this.family);
  final String? _brand;
  final String family;

  String label(AppLocalizations text) => _brand ?? text.systemDefault;

  static InterfaceFont restore(Object? value) =>
      values.where((font) => font.name == value).firstOrNull ?? manrope;
}

int restoreInterfaceScale(Object? value) =>
    value is int && value >= 85 && value <= 120 && value % 5 == 0 ? value : 100;

class NuviaInterfaceScale extends ThemeExtension<NuviaInterfaceScale> {
  const NuviaInterfaceScale(this.factor);

  final double factor;

  static double of(BuildContext context) =>
      Theme.of(context).extension<NuviaInterfaceScale>()?.factor ?? 1;

  static double touch(double factor) => factor > 1 ? 48 * factor : 48;

  @override
  NuviaInterfaceScale copyWith({double? factor}) =>
      NuviaInterfaceScale(factor ?? this.factor);

  @override
  NuviaInterfaceScale lerp(NuviaInterfaceScale? other, double t) =>
      NuviaInterfaceScale(factor + ((other?.factor ?? factor) - factor) * t);
}
