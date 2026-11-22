import 'dart:ui' show FontVariation;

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
    ).copyWith(
      surfaceContainerLow:
          amoled
              ? const Color(0xff101419)
              : dark
              ? const Color(0xff19222c)
              : const Color(0xffeef1f5),
      surfaceContainer:
          amoled
              ? const Color(0xff181d23)
              : dark
              ? const Color(0xff202b36)
              : const Color(0xffe8edf2),
    );
    final base = ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      fontFamily: 'Manrope',
    );
    final text = base.textTheme;
    TextStyle? weight(TextStyle? style, double value) => style?.copyWith(
      fontVariations: [FontVariation('wght', value)],
      fontWeight: value >= 700 ? FontWeight.w700 : FontWeight.w600,
    );
    return base.copyWith(
      scaffoldBackgroundColor: scheme.surface,
      textTheme: text.copyWith(
        headlineMedium: weight(
          text.headlineMedium,
          700,
        )?.copyWith(fontSize: 24, height: 1.25, letterSpacing: -0.5),
        titleLarge: weight(
          text.titleLarge,
          700,
        )?.copyWith(fontSize: 18, letterSpacing: -0.2),
        titleMedium: weight(text.titleMedium, 650)?.copyWith(fontSize: 15),
        titleSmall: weight(text.titleSmall, 650),
        bodyMedium: weight(text.bodyMedium, 600)?.copyWith(height: 1.4),
        bodySmall: weight(text.bodySmall, 600)?.copyWith(height: 1.4),
        labelLarge: weight(text.labelLarge, 700),
        labelSmall: weight(text.labelSmall, 700),
      ),
      dividerTheme: DividerThemeData(
        color: scheme.outlineVariant.withValues(alpha: .45),
        space: 1,
      ),
    );
  }
}
