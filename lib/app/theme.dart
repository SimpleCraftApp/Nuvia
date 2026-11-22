import 'package:flutter/material.dart';

/// Typography tokens use bundled Manrope with platform font fallback.
abstract final class NuviaTheme {
  static ThemeData build(
    Brightness brightness, {
    bool amoled = false,
    int? accent,
  }) {
    final dark = brightness == Brightness.dark;
    final seed = accent == null ? const Color(0xff667e9c) : Color(accent);
    final scheme = ColorScheme.fromSeed(
      seedColor: seed,
      brightness: brightness,
      surface:
          amoled
              ? Colors.black
              : dark
              ? const Color(0xff111820)
              : const Color(0xfff7f8fa),
    );
    final base = ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      fontFamily: 'Manrope',
    );
    final text = base.textTheme;
    return base.copyWith(
      scaffoldBackgroundColor: scheme.surface,
      textTheme: text.copyWith(
        headlineMedium: text.headlineMedium?.copyWith(
          fontSize: 30,
          fontWeight: FontWeight.w700,
          letterSpacing: -1,
        ),
        titleLarge: text.titleLarge?.copyWith(
          fontWeight: FontWeight.w700,
          letterSpacing: -0.5,
        ),
        labelLarge: text.labelLarge?.copyWith(fontWeight: FontWeight.w600),
      ),
      dividerTheme: DividerThemeData(
        color: scheme.outlineVariant.withValues(alpha: .45),
        space: 1,
      ),
    );
  }
}
