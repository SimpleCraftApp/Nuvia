import '../l10n/localization.dart';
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
        (context) => V4Picker(
          title: context.l10n.interfaceFont,
          child: V4Choices<InterfaceFont>(
            current: preferences.interfaceFont,
            choices: {
              for (final font in InterfaceFont.values)
                font: font.label(context.l10n),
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
              title: context.l10n.interfaceScale,
              actions: [
                TextButton(
                  onPressed: () => change(100),
                  child: Text(context.l10n.reset),
                ),
                FilledButton(
                  onPressed: () => Navigator.pop(context),
                  child: Text(context.l10n.done),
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
                      context.l10n.yourGallery,
                      style: Theme.of(context).textTheme.headlineMedium,
                    ),
                    SettingsRow(
                      icon: Icons.photo_outlined,
                      title: context.l10n.recentPhotos,
                      subtitle: context.l10n.tuesday18August,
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
