import 'package:flutter/material.dart';

/// Typography uses Android's system sans-serif, with a single integration point
/// for licensed bundled font families in the later typography stage.
abstract final class NuviaTheme {
  static ThemeData build(Brightness brightness, {bool amoled = false, int? accent}) {
    final dark = brightness == Brightness.dark;
    final seed = accent == null ? const Color(0xff667e9c) : Color(accent);
    final scheme = ColorScheme.fromSeed(
      seedColor: seed,
      brightness: brightness,
      surface: amoled ? Colors.black : dark ? const Color(0xff111820) : const Color(0xfff7f8fa),
    );
    final base = ThemeData(useMaterial3: true, colorScheme: scheme);
    final text = base.textTheme.apply(fontFamily: 'sans-serif');
    return base.copyWith(
      scaffoldBackgroundColor: scheme.surface,
      textTheme: text.copyWith(
        headlineMedium: text.headlineMedium?.copyWith(fontSize: 30, fontWeight: FontWeight.w700, letterSpacing: -1),
        titleLarge: text.titleLarge?.copyWith(fontWeight: FontWeight.w700, letterSpacing: -0.5),
        labelLarge: text.labelLarge?.copyWith(fontWeight: FontWeight.w600),
      ),
      dividerTheme: DividerThemeData(color: scheme.outlineVariant.withValues(alpha: .45), space: 1),
    );
  }
}
