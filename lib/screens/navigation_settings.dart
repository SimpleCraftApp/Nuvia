import '../l10n/localization.dart';
import 'package:flutter/material.dart';

import '../app/navigation_preferences.dart';
import '../app/preferences.dart';
import '../app/theme.dart';
import '../widgets/common.dart';
import '../widgets/navigation_dock.dart';
import '../widgets/v4_picker.dart';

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
    BuildContext anchor,
    String key,
    String title,
    Map<String, String> options,
  ) async {
    await showV4Picker<String>(
      anchor: anchor,
      preferences: widget.preferences,
      builder:
          (_) => V4Picker(
            title: title,
            child: V4Choices<String>(
              current: _value.toMap()[key] as String,
              choices: options,
              onChoose: (value) => _apply(_value.change(key, value)),
            ),
          ),
    );
  }

  Future<void> _slider(
    BuildContext anchor,
    String key,
    String title,
    int min,
    int max,
    String unit,
  ) async {
    var amount = _value.toMap()[key] as int;
    var selected = _tab;
    final changed = await showV4Picker<int>(
      anchor: anchor,
      preferences: widget.preferences,
      builder:
          (_) => StatefulBuilder(
            builder:
                (context, update) => V4Picker(
                  title: title,
                  actions: [
                    TextButton(
                      onPressed:
                          () => update(
                            () =>
                                amount =
                                    NavigationPreferences.defaults.toMap()[key]
                                        as int,
                          ),
                      child: Text(context.l10n.reset),
                    ),
                    TextButton(
                      onPressed: () => Navigator.pop(context),
                      child: Text(context.l10n.cancel),
                    ),
                    FilledButton(
                      onPressed: () => Navigator.pop(context, amount),
                      child: Text(context.l10n.apply),
                    ),
                  ],
                  child: Column(
                    children: [
                      V4Range(
                        value: amount,
                        min: min,
                        max: max,
                        divisions: max - min,
                        unit: unit,
                        onChanged: (value) => update(() => amount = value),
                      ),
                      _preview(
                        _value.change(key, amount),
                        selected,
                        (index) => update(() => selected = index),
                      ),
                    ],
                  ),
                ),
          ),
    );
    if (mounted && changed != null) _apply(_value.change(key, changed));
  }

  @override
  Widget build(BuildContext context) {
    final styles = {
      'tinted': context.l10n.tinted,
      'frosted': context.l10n.frostedGlass,
    };
    final strengths = {
      'soft': context.l10n.soft,
      'balanced': context.l10n.balanced,
      'strong': context.l10n.strong,
    };
    final colors = {
      'auto': context.l10n.auto,
      'light': context.l10n.light,
      'dark': context.l10n.dark,
    };
    return Material(
      type: MaterialType.transparency,
      child: V4Picker(
        title: context.l10n.navigationBar,
        child: Column(
          mainAxisSize: MainAxisSize.min,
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
              title: context.l10n.disableBottomBarAutoHide,
              subtitle: context.l10n.keepTheNavigationBarVisibleWhileScrolling,
              trailing: Switch(
                value: _value.disableAutoHide,
                onChanged:
                    (value) => _apply(_value.change('disableAutoHide', value)),
              ),
            ),
            SettingsSection(
              title: context.l10n.glass,
              children: [
                SettingsRow(
                  icon: Icons.layers_outlined,
                  title: context.l10n.glassStyle,
                  value: styles[_value.style.name],
                  onOpen:
                      (anchor) => _options(
                        anchor,
                        'style',
                        anchor.l10n.glassStyle,
                        styles,
                      ),
                ),
                SettingsRow(
                  icon: Icons.opacity_outlined,
                  title: context.l10n.glassStrength,
                  value: strengths[_value.strength.name],
                  onOpen:
                      (anchor) => _options(
                        anchor,
                        'strength',
                        anchor.l10n.glassStrength,
                        strengths,
                      ),
                ),
                SettingsRow(
                  icon: Icons.palette_outlined,
                  title: context.l10n.glassColor,
                  value: colors[_value.color.name],
                  onOpen:
                      (anchor) => _options(
                        anchor,
                        'color',
                        anchor.l10n.glassColor,
                        colors,
                      ),
                ),
                SettingsRow(
                  icon: Icons.blur_on,
                  title: context.l10n.glassBlur,
                  value: '${_value.blur}',
                  onOpen:
                      (anchor) => _slider(
                        anchor,
                        'blur',
                        anchor.l10n.glassBlur,
                        0,
                        100,
                        '',
                      ),
                ),
                SettingsRow(
                  icon: Icons.contrast,
                  title: context.l10n.glassOpacity,
                  value: '${_value.opacity}%',
                  onOpen:
                      (anchor) => _slider(
                        anchor,
                        'opacity',
                        anchor.l10n.glassOpacity,
                        0,
                        100,
                        '%',
                      ),
                ),
              ],
            ),
            SettingsSection(
              title: context.l10n.shapeAndPosition,
              children: [
                SettingsRow(
                  icon: Icons.rounded_corner,
                  title: context.l10n.roundEnds,
                  trailing: Switch(
                    value: _value.roundEnds,
                    onChanged:
                        (value) => _apply(_value.change('roundEnds', value)),
                  ),
                ),
                SettingsRow(
                  icon: Icons.height,
                  title: context.l10n.glassHeight,
                  value: '${_value.height}%',
                  onOpen:
                      (anchor) => _slider(
                        anchor,
                        'height',
                        anchor.l10n.glassHeight,
                        70,
                        150,
                        '%',
                      ),
                ),
                SettingsRow(
                  icon: Icons.width_normal,
                  title: context.l10n.glassWidth,
                  value: '${_value.width}%',
                  onOpen:
                      (anchor) => _slider(
                        anchor,
                        'width',
                        anchor.l10n.glassWidth,
                        50,
                        100,
                        '%',
                      ),
                ),
                SettingsRow(
                  icon: Icons.vertical_align_bottom,
                  title: context.l10n.barPosition,
                  value: '${_value.position} dp',
                  onOpen:
                      (anchor) => _slider(
                        anchor,
                        'position',
                        anchor.l10n.barPosition,
                        0,
                        32,
                        ' dp',
                      ),
                ),
                SettingsRow(
                  icon: Icons.restart_alt,
                  title: context.l10n.resetToDefaults,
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
