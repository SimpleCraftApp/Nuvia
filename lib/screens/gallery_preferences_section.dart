import 'interface_settings.dart';
import 'navigation_settings.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/preferences.dart';
import 'launcher_icon_settings.dart';
import '../widgets/v4_picker.dart';
import '../app/theme.dart';
import '../media/gallery_layout.dart';
import '../media/gallery_options.dart';
import '../widgets/common.dart';

const _themes = {
  Appearance.system: 'Follow system',
  Appearance.light: 'Light',
  Appearance.dark: 'Dark',
  Appearance.amoled: 'AMOLED black',
};
const _motions = {
  AppMotion.system: 'Follow system',
  AppMotion.full: 'Full animations',
  AppMotion.reduced: 'Reduced motion',
  AppMotion.minimal: 'Minimal animations',
};
const _startup = {
  StartupTab.photos: 'Photos',
  StartupTab.albums: 'Albums',
  StartupTab.last: 'Last used tab',
};
const _accents = {
  -1: 'Obsidian',
  0x5794dd: 'Azure',
  0xb286da: 'Orchid',
  0xc68352: 'Copper',
  0xce8293: 'Rose',
};

Future<T?> _choose<T>(
  BuildContext anchor,
  PreferencesController prefs,
  String title,
  T current,
  Map<T, String> choices, {
  Widget Function(T)? preview,
  bool grid = false,
  ValueChanged<T>? onChoose,
}) => showV4Picker<T>(
  anchor: anchor,
  preferences: prefs,
  builder:
      (_) => V4Picker(
        title: title,
        child: V4Choices<T>(
          current: current,
          choices: choices,
          grid: grid,
          tile: preview == null ? null : (_, value) => preview(value),
          onChoose: onChoose,
        ),
      ),
);

Future<void> _select<T>(
  BuildContext anchor,
  PreferencesController prefs,
  String title,
  T current,
  Map<T, String> choices,
  ValueChanged<T> apply, {
  Widget Function(T)? preview,
  bool grid = false,
}) async {
  await _choose(
    anchor,
    prefs,
    title,
    current,
    choices,
    preview: preview,
    grid: grid,
    onChoose: apply,
  );
}

class GeneralPreferencesSection extends StatelessWidget {
  const GeneralPreferencesSection({super.key, required this.preferences});
  final PreferencesController preferences;

  Future<void> _pickAccent(BuildContext anchor) async {
    const wallpaper = -2;
    final p = preferences;
    final current = p.dynamicColor ? wallpaper : p.accentRgb;
    await showV4Picker<int>(
      anchor: anchor,
      preferences: p,
      builder:
          (picker) => V4Picker(
            title: 'Accent color',
            child: Column(
              children: [
                V4Choices<int>(
                  current: current,
                  choices: {
                    ..._accents,
                    if (p.systemAccent != null) wallpaper: 'Wallpaper',
                  },
                  grid: true,
                  columns:
                      MediaQuery.textScalerOf(picker).scale(14) > 19 ? 2 : 3,
                  tile:
                      (context, rgb) => Center(
                        child: _swatch(
                          context,
                          rgb == wallpaper
                              ? p.systemAccent
                              : rgb < 0
                              ? null
                              : 0xff000000 | rgb,
                        ),
                      ),
                  onChoose: (rgb) {
                    if (rgb == wallpaper) {
                      p.setDynamicColor(true);
                    } else {
                      p.setAccent(rgb);
                    }
                  },
                ),
                const SizedBox(height: 6),
                const Divider(height: 1),
                SettingsRow(
                  icon: Icons.colorize_outlined,
                  title: 'Custom color',
                  value:
                      !p.dynamicColor && !_accents.containsKey(current)
                          ? 'Selected'
                          : null,
                  onOpen: (customAnchor) async {
                    final color = await showV4Picker<int>(
                      anchor: customAnchor,
                      preferences: p,
                      builder:
                          (_) => _CustomAccent(
                            initial: p.accentRgb < 0 ? 0x9298a4 : p.accentRgb,
                          ),
                    );
                    if (color != null &&
                        picker.mounted &&
                        ModalRoute.of(picker)?.isCurrent == true) {
                      p.setAccent(color);
                      Navigator.pop(picker);
                    }
                  },
                ),
              ],
            ),
          ),
    );
  }

  Widget _swatch(BuildContext context, int? value) => Container(
    width: 28,
    height: 28,
    decoration: BoxDecoration(
      shape: BoxShape.circle,
      color:
          value == null ? Theme.of(context).colorScheme.primary : Color(value),
      border: Border.all(color: Theme.of(context).colorScheme.outline),
    ),
  );

  @override
  Widget build(BuildContext context) {
    final p = preferences;
    return SettingsSection(
      title: 'General',
      children: [
        SettingsRow(
          icon: Icons.font_download_outlined,
          title: 'Interface font',
          value: p.interfaceFont.label,
          onOpen: (anchor) => chooseInterfaceFont(anchor, p),
        ),
        SettingsRow(
          icon: Icons.format_size,
          title: 'Interface scale',
          subtitle: 'Adjust the size of interface elements.',
          value: '${p.interfaceScale}%',
          onOpen: (anchor) => chooseInterfaceScale(anchor, p),
        ),
        SettingsRow(
          icon: Icons.space_dashboard_outlined,
          title: 'Navigation Bar',
          subtitle: 'Glass, size and position',
          onOpen:
              (anchor) => showV4Picker<void>(
                anchor: anchor,
                preferences: p,
                builder: (_) => NavigationSettings(p),
              ),
        ),
        SettingsRow(
          icon: Icons.language_outlined,
          title: 'Language',
          subtitle: 'App display language',
          value: p.english ? 'English' : 'System',
          onOpen:
              (anchor) => _select(anchor, p, 'Language', p.english, {
                false: 'System default',
                true: 'English',
              }, p.setEnglish),
        ),
        SettingsRow(
          icon: Icons.contrast_rounded,
          title: 'Theme',
          subtitle: 'Gallery appearance',
          value: _themes[p.appearance],
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                'Theme',
                p.appearance,
                _themes,
                p.setAppearance,
                grid: true,
                preview: (mode) => _ThemeMiniature(mode: mode, preferences: p),
              ),
        ),
        LauncherIconPreference(preferences: p),
        SettingsRow(
          icon: Icons.color_lens_outlined,
          title: 'Accent color',
          subtitle:
              p.dynamicColor
                  ? 'Wallpaper accent'
                  : _accents[p.accentRgb] ?? 'Custom color',
          trailing: _swatch(context, p.accent),
          onOpen: _pickAccent,
        ),
        SettingsRow(
          icon: Icons.bolt_outlined,
          title: 'Animations',
          subtitle: 'Interface motion',
          value: _motions[p.motion],
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                'Animations',
                p.motion,
                _motions,
                p.setMotion,
              ),
        ),
        SettingsRow(
          icon: Icons.vibration_outlined,
          title: 'Haptic feedback',
          subtitle: 'Feel subtle vibrations during interactions.',
          trailing: Switch(
            value: p.hapticFeedback,
            onChanged: p.setHapticFeedback,
          ),
        ),
      ],
    );
  }
}

class _ThemeMiniature extends StatelessWidget {
  const _ThemeMiniature({required this.mode, required this.preferences});
  final Appearance mode;
  final PreferencesController preferences;

  @override
  Widget build(BuildContext context) {
    final brightness =
        mode == Appearance.system
            ? MediaQuery.platformBrightnessOf(context)
            : mode == Appearance.light
            ? Brightness.light
            : Brightness.dark;
    final palette =
        NuviaTheme.build(
          brightness,
          accent: preferences.accent,
          amoled: mode == Appearance.amoled,
        ).colorScheme;
    return Container(
      height: 66,
      padding: const EdgeInsets.all(6),
      decoration: BoxDecoration(
        color: palette.surface,
        border: Border.all(color: palette.outlineVariant),
        borderRadius: BorderRadius.circular(9),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Nuvia',
            textScaler: TextScaler.noScaling,
            style: TextStyle(
              color: palette.onSurface,
              fontWeight: FontWeight.w800,
              fontSize: 9,
            ),
          ),
          const SizedBox(height: 5),
          Expanded(
            child: Row(
              children: [
                for (var i = 0; i < 3; i++)
                  Expanded(
                    child: Container(
                      margin: const EdgeInsets.symmetric(horizontal: 1),
                      decoration: BoxDecoration(
                        color:
                            i == 1
                                ? palette.primaryContainer
                                : palette.surfaceContainerHigh,
                        borderRadius: BorderRadius.circular(3),
                      ),
                    ),
                  ),
              ],
            ),
          ),
          const SizedBox(height: 4),
          Center(
            child: Container(
              width: 48,
              height: 5,
              decoration: BoxDecoration(
                color: palette.primary,
                borderRadius: BorderRadius.circular(10),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _CustomAccent extends StatefulWidget {
  const _CustomAccent({required this.initial});
  final int initial;
  @override
  State<_CustomAccent> createState() => _CustomAccentState();
}

class _CustomAccentState extends State<_CustomAccent> {
  late final _input = TextEditingController(
    text: widget.initial.toRadixString(16).padLeft(6, '0').toUpperCase(),
  );
  @override
  void dispose() {
    _input.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final valid = RegExp(r'^[a-fA-F0-9]{6}$').hasMatch(_input.text);
    final color = valid ? int.parse(_input.text, radix: 16) : null;
    return V4Picker(
      title: 'Custom color',
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: const Text('Cancel'),
        ),
        FilledButton(
          onPressed: color == null ? null : () => Navigator.pop(context, color),
          child: const Text('Apply'),
        ),
      ],
      child: TextField(
        controller: _input,
        decoration: const InputDecoration(
          labelText: 'Hex color',
          hintText: '9298A4',
          prefixText: '#',
          helperText: 'Six digits, from 0–9 and A–F',
        ),
        inputFormatters: [
          FilteringTextInputFormatter.allow(RegExp('[a-fA-F0-9]')),
          LengthLimitingTextInputFormatter(6),
        ],
        onChanged: (_) => setState(() {}),
      ),
    );
  }
}

class GalleryPreferencesSection extends StatelessWidget {
  const GalleryPreferencesSection({super.key, required this.preferences});
  final PreferencesController preferences;

  Widget _grid(BuildContext context, int columns) {
    final color = Theme.of(context).colorScheme.primary;
    return SizedBox(
      width: 36,
      height: 24,
      child: Column(
        children: [
          for (var row = 0; row < 2; row++)
            Expanded(
              child: Row(
                children: [
                  for (var i = 0; i < columns; i++)
                    Expanded(
                      child: Container(
                        margin: const EdgeInsets.all(1),
                        decoration: BoxDecoration(
                          color: color,
                          borderRadius: BorderRadius.circular(1.5),
                        ),
                      ),
                    ),
                ],
              ),
            ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final p = preferences;
    final maxColumns = availableColumns(MediaQuery.sizeOf(context).width);
    const densities = {
      GalleryDensity.comfortable: 'Comfortable',
      GalleryDensity.compact: 'Compact',
    };
    return SettingsSection(
      title: 'Gallery',
      children: [
        SettingsRow(
          icon: Icons.grid_on_outlined,
          title: 'Photo grid',
          subtitle: 'Columns per row',
          value: '${p.galleryColumns.clamp(2, maxColumns)}',
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                'Photo grid',
                p.galleryColumns.clamp(2, maxColumns),
                {for (var c = 2; c <= maxColumns; c++) c: '$c columns'},
                p.setGalleryColumns,
                preview: (c) => _grid(context, c),
              ),
        ),
        SettingsRow(
          icon: Icons.grid_view_outlined,
          title: 'Album grid',
          subtitle: 'Album cover size',
          value: densities[p.density],
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                'Album grid',
                p.density,
                densities,
                p.setDensity,
                preview:
                    (d) => _grid(context, d == GalleryDensity.compact ? 3 : 2),
              ),
        ),
        SettingsRow(
          icon: Icons.home_outlined,
          title: 'Default tab',
          subtitle: 'Opens on launch',
          value: _startup[p.startup],
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                'Default tab',
                p.startup,
                _startup,
                p.setStartup,
              ),
        ),
        SettingsRow(
          icon: Icons.sort_rounded,
          title: 'Default sorting',
          subtitle: p.gallerySort.label,
          onOpen:
              (anchor) => _select(anchor, p, 'Default sorting', p.gallerySort, {
                for (final s in GallerySort.values) s: s.label,
              }, p.setGallerySort),
        ),
        SettingsRow(
          icon: Icons.calendar_view_month_outlined,
          title: 'Timeline grouping',
          subtitle:
              p.gallerySort.isDate
                  ? 'Group photos by date'
                  : 'Applies when sorted by date',
          value: p.galleryGrouping.label,
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                'Timeline grouping',
                p.galleryGrouping,
                {for (final g in GalleryGrouping.values) g: g.label},
                p.setGalleryGrouping,
              ),
        ),
        SettingsRow(
          icon: Icons.label_outline,
          title: 'Gallery labels',
          subtitle: 'Filenames, badges and date headings',
          onOpen:
              (anchor) => showV4Picker<void>(
                anchor: anchor,
                preferences: p,
                builder:
                    (_) => V4Picker(
                      title: 'Gallery labels',
                      child: ListenableBuilder(
                        listenable: p,
                        builder:
                            (context, _) => Column(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                for (final entry
                                    in const {
                                      GalleryLabel.filenames: 'Filenames',
                                      GalleryLabel.durations: 'Video duration',
                                      GalleryLabel.animatedBadges:
                                          'Animated media badges',
                                      GalleryLabel.headings: 'Date headings',
                                    }.entries)
                                  SwitchListTile(
                                    title: Text(entry.value),
                                    value: p.labels.contains(entry.key),
                                    onChanged:
                                        (value) => p.setLabel(entry.key, value),
                                  ),
                              ],
                            ),
                      ),
                    ),
              ),
        ),
      ],
    );
  }
}

Future<void> resetGalleryPreferences(
  BuildContext context,
  PreferencesController preferences,
) async {
  final confirm = await NuviaMotion.dialog<bool>(
    context: context,
    builder:
        (dialog) => AlertDialog(
          title: const Text('Reset gallery preferences?'),
          content: const Text(
            'Restore default appearance, language, startup and gallery display settings. Your media, favorites, vault, backups and security settings are kept.',
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(dialog, false),
              child: const Text('Cancel'),
            ),
            FilledButton(
              onPressed: () => Navigator.pop(dialog, true),
              child: const Text('Reset preferences'),
            ),
          ],
        ),
  );
  if (confirm != true || !context.mounted) return;
  try {
    await preferences.resetGalleryPreferences();
  } on PlatformException {
    if (context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Preferences could not be reset.')),
      );
    }
  } on MissingPluginException {
    if (context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Preference storage is unavailable.')),
      );
    }
  }
}
