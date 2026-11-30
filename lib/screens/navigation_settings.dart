import 'package:flutter/material.dart';

import '../app/navigation_preferences.dart';
import '../app/preferences.dart';
import '../app/theme.dart';
import '../widgets/common.dart';
import '../widgets/navigation_dock.dart';

class NavigationSettings extends StatefulWidget {
  const NavigationSettings(this.preferences, {super.key});
  final PreferencesController preferences;

  @override
  State<NavigationSettings> createState() => _NavigationSettingsState();
}

class _NavigationSettingsState extends State<NavigationSettings> {
  int _tab = 0;

  NavigationPreferences get _value => widget.preferences.navigation;

  void _apply(NavigationPreferences value) {
    setState(() => widget.preferences.setNavigation(value));
  }

  Widget _preview(
    NavigationPreferences value,
    int selected,
    ValueChanged<int> change,
  ) {
    final colors = Theme.of(context).colorScheme;
    return ClipRRect(
      borderRadius: BorderRadius.circular(NuviaTokens.controlRadius),
      child: Stack(
        alignment: Alignment.bottomCenter,
        children: [
          SizedBox(
            height: 140,
            child: Row(
              children: [
                for (final color in [
                  colors.surfaceContainerHighest,
                  colors.outline,
                  colors.surfaceContainer,
                  colors.primaryContainer,
                ])
                  Expanded(
                    child: ColoredBox(
                      color: color,
                      child: const SizedBox.expand(),
                    ),
                  ),
              ],
            ),
          ),
          MediaQuery.removeViewPadding(
            context: context,
            removeBottom: true,
            child: NuviaNavigationDock(
              selected: selected,
              onDestinationSelected: change,
              reducedMotion: NuviaMotion.reduced(
                context,
                widget.preferences.reduceMotion,
              ),
              preferences: value,
            ),
          ),
        ],
      ),
    );
  }

  Future<void> _options(
    String key,
    String title,
    Map<String, String> options,
  ) async {
    final result = await NuviaMotion.dialog<String>(
      context: context,
      builder:
          (context) => SimpleDialog(
            title: Text(title),
            children: [
              for (final entry in options.entries)
                RadioListTile<String>(
                  value: entry.key,
                  groupValue: _value.toMap()[key] as String,
                  title: Text(entry.value),
                  onChanged: (value) => Navigator.pop(context, value),
                ),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                child: Align(
                  alignment: AlignmentDirectional.centerEnd,
                  child: TextButton(
                    onPressed: () => Navigator.pop(context),
                    child: const Text('Cancel'),
                  ),
                ),
              ),
            ],
          ),
    );
    if (mounted && result != null) _apply(_value.change(key, result));
  }

  Future<void> _slider(
    String key,
    String title,
    int min,
    int max,
    String unit,
  ) async {
    var amount = _value.toMap()[key] as int;
    var selected = _tab;
    final changed = await NuviaMotion.dialog<int>(
      context: context,
      builder:
          (context) => StatefulBuilder(
            builder:
                (context, update) => AlertDialog(
                  scrollable: true,
                  title: Text(title),
                  content: SizedBox(
                    width: 325,
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        _preview(
                          _value.change(key, amount),
                          selected,
                          (index) => update(() => selected = index),
                        ),
                        const SizedBox(height: 14),
                        Text(
                          '$amount$unit',
                          style: Theme.of(context).textTheme.titleLarge,
                        ),
                        Slider(
                          value: amount.toDouble(),
                          min: min.toDouble(),
                          max: max.toDouble(),
                          divisions: max - min,
                          semanticFormatterCallback:
                              (value) => '${value.round()}$unit',
                          onChanged:
                              (value) => update(() => amount = value.round()),
                        ),
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [Text('$min$unit'), Text('$max$unit')],
                        ),
                      ],
                    ),
                  ),
                  actions: [
                    TextButton(
                      onPressed:
                          () => update(
                            () =>
                                amount =
                                    NavigationPreferences.defaults.toMap()[key]
                                        as int,
                          ),
                      child: const Text('Reset'),
                    ),
                    TextButton(
                      onPressed: () => Navigator.pop(context),
                      child: const Text('Cancel'),
                    ),
                    FilledButton(
                      onPressed: () => Navigator.pop(context, amount),
                      child: const Text('Apply'),
                    ),
                  ],
                ),
          ),
    );
    if (mounted && changed != null) _apply(_value.change(key, changed));
  }

  @override
  Widget build(BuildContext context) {
    const styles = {'tinted': 'Tinted', 'frosted': 'Frosted glass'};
    const strengths = {
      'soft': 'Soft',
      'balanced': 'Balanced',
      'strong': 'Strong',
    };
    const colors = {'auto': 'Auto', 'light': 'Light', 'dark': 'Dark'};
    return Scaffold(
      appBar: AppBar(title: const Text('Navigation Bar')),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.only(bottom: 16),
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(18, 8, 18, 4),
              child: _preview(
                _value,
                _tab,
                (index) => setState(() => _tab = index),
              ),
            ),
            SettingsRow(
              icon: Icons.vertical_align_bottom,
              title: 'Disable bottom bar auto hide',
              subtitle: 'Keep the navigation bar visible while scrolling.',
              trailing: Switch(
                value: _value.disableAutoHide,
                onChanged:
                    (value) => _apply(_value.change('disableAutoHide', value)),
              ),
            ),
            SettingsSection(
              title: 'Glass',
              children: [
                SettingsRow(
                  icon: Icons.layers_outlined,
                  title: 'Glass style',
                  value: styles[_value.style.name],
                  onTap: () => _options('style', 'Glass style', styles),
                ),
                SettingsRow(
                  icon: Icons.opacity_outlined,
                  title: 'Glass strength',
                  value: strengths[_value.strength.name],
                  onTap:
                      () => _options('strength', 'Glass strength', strengths),
                ),
                SettingsRow(
                  icon: Icons.palette_outlined,
                  title: 'Glass color',
                  value: colors[_value.color.name],
                  onTap: () => _options('color', 'Glass color', colors),
                ),
                SettingsRow(
                  icon: Icons.blur_on,
                  title: 'Glass blur',
                  value: '${_value.blur}',
                  onTap: () => _slider('blur', 'Glass blur', 0, 100, ''),
                ),
                SettingsRow(
                  icon: Icons.contrast,
                  title: 'Glass opacity',
                  value: '${_value.opacity}%',
                  onTap: () => _slider('opacity', 'Glass opacity', 0, 100, '%'),
                ),
              ],
            ),
            SettingsSection(
              title: 'Shape and position',
              children: [
                SettingsRow(
                  icon: Icons.rounded_corner,
                  title: 'Round ends',
                  trailing: Switch(
                    value: _value.roundEnds,
                    onChanged:
                        (value) => _apply(_value.change('roundEnds', value)),
                  ),
                ),
                SettingsRow(
                  icon: Icons.height,
                  title: 'Glass height',
                  value: '${_value.height}%',
                  onTap: () => _slider('height', 'Glass height', 70, 150, '%'),
                ),
                SettingsRow(
                  icon: Icons.width_normal,
                  title: 'Glass width',
                  value: '${_value.width}%',
                  onTap: () => _slider('width', 'Glass width', 50, 100, '%'),
                ),
                SettingsRow(
                  icon: Icons.vertical_align_bottom,
                  title: 'Bar position',
                  value: '${_value.position} dp',
                  onTap:
                      () => _slider('position', 'Bar position', 0, 32, ' dp'),
                ),
                SettingsRow(
                  icon: Icons.restart_alt,
                  title: 'Reset to defaults',
                  onTap: () => _apply(NavigationPreferences.defaults),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
