import 'interface_settings.dart';
import 'navigation_settings.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/preferences.dart';
import '../app/fluid_motion.dart';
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
  BuildContext context,
  PreferencesController prefs,
  String title,
  T current,
  Map<T, String> choices, {
  Widget Function(T)? preview,
}) => NuviaFluidMotion.show<T>(
  context: context,
  reduced: NuviaMotion.reduced(context, prefs.reduceMotion),
  builder:
      (sheet) => SafeArea(
        top: false,
        child: SingleChildScrollView(
          padding: const EdgeInsets.only(bottom: 12),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            mainAxisSize: MainAxisSize.min,
            children: [
              Padding(
                padding: const EdgeInsets.fromLTRB(20, 0, 20, 10),
                child: Semantics(
                  header: true,
                  child: Text(
                    title,
                    style: Theme.of(sheet).textTheme.titleLarge,
                  ),
                ),
              ),
              for (final entry in choices.entries)
                Semantics(
                  selected: entry.key == current,
                  child: ListTile(
                    leading: preview?.call(entry.key),
                    title: Text(entry.value),
                    trailing:
                        entry.key == current
                            ? Icon(
                              Icons.check_rounded,
                              color: Theme.of(sheet).colorScheme.primary,
                            )
                            : null,
                    onTap: () => Navigator.pop(sheet, entry.key),
                  ),
                ),
            ],
          ),
        ),
      ),
);

Future<void> _select<T>(
  BuildContext context,
  PreferencesController prefs,
  String title,
  T current,
  Map<T, String> choices,
  ValueChanged<T> apply, {
  Widget Function(T)? preview,
}) async {
  final value = await _choose(
    context,
    prefs,
    title,
    current,
    choices,
    preview: preview,
  );
  if (value != null && context.mounted) apply(value);
}

class GeneralPreferencesSection extends StatelessWidget {
  const GeneralPreferencesSection({super.key, required this.preferences});
  final PreferencesController preferences;

  Future<void> _pickAccent(BuildContext context) async {
    const wallpaper = -2;
    const custom = -3;
    final p = preferences;
    final current =
        p.dynamicColor
            ? wallpaper
            : _accents.containsKey(p.accentRgb)
            ? p.accentRgb
            : custom;
    final choice = await _choose(
      context,
      p,
      'Accent color',
      current,
      {
        ..._accents,
        if (p.systemAccent != null) wallpaper: 'Wallpaper accent',
        custom: 'Custom color',
      },
      preview:
          (rgb) => _swatch(
            context,
            rgb == wallpaper
                ? p.systemAccent
                : rgb == custom
                ? p.accent
                : rgb < 0
                ? null
                : 0xff000000 | rgb,
          ),
    );
    if (choice == null || !context.mounted) return;
    if (choice == wallpaper) {
      p.setDynamicColor(true);
    } else if (choice == custom) {
      final rgb = await NuviaMotion.dialog<int>(
        context: context,
        builder:
            (_) => _CustomAccent(
              initial: p.accentRgb < 0 ? 0x9298a4 : p.accentRgb,
            ),
      );
      if (rgb != null && context.mounted) p.setAccent(rgb);
    } else {
      p.setAccent(choice);
    }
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
          onTap: () => chooseInterfaceFont(context, p),
        ),
        SettingsRow(
          icon: Icons.format_size,
          title: 'Interface scale',
          subtitle: 'Adjust the size of interface elements.',
          value: '${p.interfaceScale}%',
          onTap: () => chooseInterfaceScale(context, p),
        ),
        SettingsRow(
          icon: Icons.space_dashboard_outlined,
          title: 'Navigation Bar',
          subtitle: 'Glass, size and position',
          onTap:
              () => Navigator.of(context).push<void>(
                NuviaFluidMotion.page(
                  (_) => NavigationSettings(preferences),
                  reduced: NuviaMotion.reduced(
                    context,
                    preferences.reduceMotion,
                  ),
                ),
              ),
        ),
        SettingsRow(
          icon: Icons.language_outlined,
          title: 'Language',
          subtitle: 'App display language',
          value: p.english ? 'English' : 'System',
          onTap:
              () => _select(context, p, 'Language', p.english, {
                false: 'Follow system',
                true: 'English',
              }, p.setEnglish),
        ),
        SettingsRow(
          icon: Icons.contrast_rounded,
          title: 'Theme',
          subtitle: 'Gallery appearance',
          value: _themes[p.appearance],
          onTap:
              () => _select(
                context,
                p,
                'Choose a theme',
                p.appearance,
                _themes,
                p.setAppearance,
                preview: (mode) {
                  final dark =
                      mode == Appearance.system
                          ? MediaQuery.platformBrightnessOf(context) ==
                              Brightness.dark
                          : mode != Appearance.light;
                  final scheme =
                      NuviaTheme.build(
                        dark ? Brightness.dark : Brightness.light,
                        amoled: mode == Appearance.amoled,
                        accent: p.accent,
                      ).colorScheme;
                  return Container(
                    width: 40,
                    height: 30,
                    padding: const EdgeInsets.all(5),
                    decoration: BoxDecoration(
                      color: scheme.surface,
                      border: Border.all(color: scheme.outline),
                      borderRadius: BorderRadius.circular(7),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Container(width: 12, height: 3, color: scheme.primary),
                        const SizedBox(height: 3),
                        Expanded(
                          child: ColoredBox(
                            color: scheme.surfaceContainerHigh,
                            child: const SizedBox.expand(),
                          ),
                        ),
                      ],
                    ),
                  );
                },
              ),
        ),
        SettingsRow(
          icon: Icons.apps_rounded,
          title: 'Nuvia Icon Pack',
          subtitle: 'App icon on your Home screen',
          onTap: () async {
            try {
              await const MethodChannel(
                'com.aylinlabs.nuvia/platform',
              ).invokeMethod<bool>('openLauncherIconPicker');
            } on PlatformException {
              if (context.mounted) {
                ScaffoldMessenger.of(context).showSnackBar(
                  const SnackBar(
                    content: Text('Couldn’t open the icon picker'),
                  ),
                );
              }
            } on MissingPluginException {
              if (context.mounted) {
                ScaffoldMessenger.of(context).showSnackBar(
                  const SnackBar(
                    content: Text('Icon selection is available on Android'),
                  ),
                );
              }
            }
          },
        ),
        SettingsRow(
          icon: Icons.color_lens_outlined,
          title: 'Accent color',
          subtitle:
              p.dynamicColor
                  ? 'Wallpaper accent'
                  : _accents[p.accentRgb] ?? 'Custom color',
          trailing: _swatch(context, p.accent),
          onTap: () => _pickAccent(context),
        ),
        SettingsRow(
          icon: Icons.bolt_outlined,
          title: 'Animations',
          subtitle: 'Interface motion',
          value: _motions[p.motion],
          onTap:
              () => _select(
                context,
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
    return AlertDialog(
      title: const Text('Custom accent'),
      content: TextField(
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
          onTap:
              () => _select(
                context,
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
          onTap:
              () => _select(
                context,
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
          onTap:
              () => _select(
                context,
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
          onTap:
              () => _select(context, p, 'Default sorting', p.gallerySort, {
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
          onTap:
              () => _select(
                context,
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
          onTap:
              () => NuviaFluidMotion.show<void>(
                context: context,
                reduced: NuviaMotion.reduced(context, p.reduceMotion),
                builder:
                    (sheet) => SafeArea(
                      top: false,
                      child: SingleChildScrollView(
                        child: ListenableBuilder(
                          listenable: p,
                          builder:
                              (context, _) => Column(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  for (final entry
                                      in const {
                                        GalleryLabel.filenames: 'Filenames',
                                        GalleryLabel.durations:
                                            'Video duration',
                                        GalleryLabel.animatedBadges:
                                            'Animated media badges',
                                        GalleryLabel.headings: 'Date headings',
                                      }.entries)
                                    SwitchListTile(
                                      title: Text(entry.value),
                                      value: p.labels.contains(entry.key),
                                      onChanged:
                                          (value) =>
                                              p.setLabel(entry.key, value),
                                    ),
                                ],
                              ),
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
