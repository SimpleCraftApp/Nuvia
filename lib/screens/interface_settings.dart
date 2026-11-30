import 'package:flutter/material.dart';
import '../app/haptics.dart';

import '../app/interface_preferences.dart';
import '../app/preferences.dart';
import '../app/fluid_motion.dart';
import '../app/theme.dart';
import '../widgets/common.dart';

Future<void> chooseInterfaceFont(
  BuildContext context,
  PreferencesController preferences,
) async {
  final result = await _interfaceSheet<InterfaceFont>(
    context,
    preferences,
    'Interface font',
    preferences.interfaceFont,
    InterfaceFont.manrope,
    (context, font, change) => [
      for (final choice in InterfaceFont.values)
        RadioListTile<InterfaceFont>(
          value: choice,
          groupValue: font,
          title: Text(
            choice.label,
            style: TextStyle(
              fontFamily: choice.family,
              fontWeight:
                  choice == InterfaceFont.fredoka ? FontWeight.w600 : null,
              fontVariations:
                  choice == InterfaceFont.fredoka
                      ? const [FontVariation('wght', 600)]
                      : null,
            ),
          ),
          onChanged: (value) => change(value!),
        ),
      _InterfacePreview(preferences, font, preferences.interfaceScale),
    ],
  );
  if (result != null) await preferences.setInterfaceFont(result);
}

Future<void> chooseInterfaceScale(
  BuildContext context,
  PreferencesController preferences,
) async {
  final result = await _interfaceSheet<int>(
    context,
    preferences,
    'Interface scale',
    preferences.interfaceScale,
    100,
    (context, scale, change) => [
      Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16),
        child: Text('$scale%', style: Theme.of(context).textTheme.titleLarge),
      ),
      Slider(
        min: 85,
        max: 120,
        divisions: 7,
        value: scale.toDouble(),
        label: '$scale%',
        semanticFormatterCallback: (value) => '${value.round()} percent',
        onChanged: (value) {
          if (value.round() == scale) return;
          NuviaHaptics.feedback(context);
          change(value.round());
        },
      ),
      const Padding(
        padding: EdgeInsets.symmetric(horizontal: 16),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [Text('85%'), Text('120%')],
        ),
      ),
      _InterfacePreview(preferences, preferences.interfaceFont, scale),
    ],
  );
  if (result != null) await preferences.setInterfaceScale(result);
}

Future<T?> _interfaceSheet<T>(
  BuildContext context,
  PreferencesController preferences,
  String title,
  T initial,
  T defaultValue,
  List<Widget> Function(BuildContext, T, ValueChanged<T>) content,
) {
  var draft = initial;
  return NuviaFluidMotion.show<T>(
    context: context,
    reduced: NuviaMotion.reduced(context, preferences.reduceMotion),
    builder:
        (context) => StatefulBuilder(
          builder:
              (context, update) => SafeArea(
                top: false,
                child: ConstrainedBox(
                  constraints: BoxConstraints(
                    maxWidth: 560,
                    maxHeight: MediaQuery.sizeOf(context).height * .78,
                  ),
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.fromLTRB(18, 14, 18, 18),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Padding(
                          padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
                          child: Text(
                            title,
                            style: Theme.of(context).textTheme.titleLarge,
                          ),
                        ),
                        ...content(
                          context,
                          draft,
                          (value) => update(() => draft = value),
                        ),
                        const SizedBox(height: 12),
                        OverflowBar(
                          alignment: MainAxisAlignment.end,
                          spacing: 6,
                          overflowSpacing: 6,
                          children: [
                            TextButton(
                              onPressed:
                                  () => update(() => draft = defaultValue),
                              child: const Text('Reset to default'),
                            ),
                            TextButton(
                              onPressed: () => Navigator.pop(context),
                              child: const Text('Cancel'),
                            ),
                            FilledButton(
                              onPressed: () => Navigator.pop(context, draft),
                              child: const Text('Apply'),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                ),
              ),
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
