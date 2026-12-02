import 'package:flutter/material.dart';
import '../app/haptics.dart';

import '../app/interface_preferences.dart';
import '../app/preferences.dart';
import '../widgets/v4_picker.dart';
import '../app/theme.dart';
import '../widgets/common.dart';

Future<void> chooseInterfaceFont(
  BuildContext anchor,
  PreferencesController preferences,
) async {
  await showV4Picker<InterfaceFont>(
    anchor: anchor,
    preferences: preferences,
    builder:
        (_) => V4Picker(
          title: 'Interface font',
          child: V4Choices<InterfaceFont>(
            current: preferences.interfaceFont,
            choices: {
              for (final font in InterfaceFont.values) font: font.label,
            },
            labelStyle:
                (_, font) => TextStyle(
                  fontFamily: font.family,
                  fontWeight:
                      font == InterfaceFont.fredoka ? FontWeight.w600 : null,
                  fontVariations:
                      font == InterfaceFont.fredoka
                          ? const [FontVariation('wght', 600)]
                          : null,
                ),
            onChoose: preferences.setInterfaceFont,
          ),
        ),
  );
}

Future<void> chooseInterfaceScale(
  BuildContext anchor,
  PreferencesController preferences,
) async {
  await showV4Picker<void>(
    anchor: anchor,
    preferences: preferences,
    builder:
        (context) => StatefulBuilder(
          builder: (context, update) {
            final scale = preferences.interfaceScale;
            void change(int value) {
              if (value == preferences.interfaceScale) return;
              NuviaHaptics.feedback(context);
              update(() {
                preferences.setInterfaceScale(value);
              });
            }

            return V4Picker(
              title: 'Interface scale',
              actions: [
                TextButton(
                  onPressed: () => change(100),
                  child: const Text('Reset'),
                ),
                FilledButton(
                  onPressed: () => Navigator.pop(context),
                  child: const Text('Done'),
                ),
              ],
              child: Column(
                children: [
                  V4Range(
                    value: scale,
                    min: 85,
                    max: 120,
                    divisions: 7,
                    unit: '%',
                    onChanged: change,
                  ),
                  _InterfacePreview(
                    preferences,
                    preferences.interfaceFont,
                    scale,
                  ),
                ],
              ),
            );
          },
        ),
  );
}

class _InterfacePreview extends StatelessWidget {
  const _InterfacePreview(this.preferences, this.font, this.scale);
  final PreferencesController preferences;
  final InterfaceFont font;
  final int scale;

  @override
  Widget build(BuildContext context) {
    final preview = NuviaTheme.build(
      Theme.of(context).brightness,
      amoled: preferences.appearance == Appearance.amoled,
      accent: preferences.accent,
      font: font,
      scale: scale / 100,
    );
    final motion = NuviaMotion.reduced(context, preferences.reduceMotion);
    return AnimatedTheme(
      data: preview,
      duration: NuviaMotion.duration(motion, NuviaMotion.control),
      curve: NuviaMotion.settle,
      child: Builder(
        builder:
            (context) => DecoratedBox(
              decoration: BoxDecoration(
                color: Theme.of(context).colorScheme.surfaceContainerLow,
                border: Border.all(
                  color: Theme.of(context).colorScheme.outlineVariant,
                ),
                borderRadius: BorderRadius.circular(NuviaTokens.controlRadius),
              ),
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Your gallery',
                      style: Theme.of(context).textTheme.headlineMedium,
                    ),
                    const SettingsRow(
                      icon: Icons.photo_outlined,
                      title: 'Recent photos',
                      subtitle: 'Tuesday, 18 August',
                      value: '128',
                    ),
                  ],
                ),
              ),
            ),
      ),
    );
  }
}
