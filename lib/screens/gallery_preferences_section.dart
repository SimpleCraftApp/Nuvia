import '../l10n/localization.dart';
import 'interface_settings.dart';
import 'navigation_settings.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/preferences.dart';
import 'launcher_icon_settings.dart';
import 'language_settings.dart';
import '../widgets/v4_picker.dart';
import '../app/theme.dart';
import '../media/gallery_client.dart';
import '../media/gallery_layout.dart';
import '../media/gallery_options.dart';
import '../widgets/common.dart';

Map<Appearance, String> _themes(BuildContext context) => {
  Appearance.system: context.l10n.followSystem,
  Appearance.light: context.l10n.light,
  Appearance.dark: context.l10n.dark,
  Appearance.amoled: context.l10n.amoledBlack,
};
Map<AppMotion, String> _motions(BuildContext context) => {
  AppMotion.system: context.l10n.followSystem,
  AppMotion.full: context.l10n.fullAnimations,
  AppMotion.reduced: context.l10n.reducedMotion,
  AppMotion.minimal: context.l10n.minimalAnimations,
};
Map<StartupTab, String> _startup(BuildContext context) => {
  StartupTab.photos: context.l10n.photos,
  StartupTab.albums: context.l10n.albums,
  StartupTab.last: context.l10n.lastUsedTab,
};
Map<int, String> _accents(BuildContext context) => {
  -1: context.l10n.obsidian,
  0x5794dd: context.l10n.azure,
  0xb286da: context.l10n.orchid,
  0xc68352: context.l10n.copper,
  0xce8293: context.l10n.rose,
  ...{
    -3: context.l10n.metalChampagne,
    -4: context.l10n.metalBronze,
    -5: context.l10n.metalRose,
  },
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
    final current = p.metalAccent ?? (p.dynamicColor ? wallpaper : p.accentRgb);
    await showV4Picker<int>(
      anchor: anchor,
      preferences: p,
      builder:
          (picker) => V4Picker(
            title: picker.l10n.accentColor,
            child: Column(
              children: [
                V4Choices<int>(
                  current: current,
                  choices: {
                    ..._accents(picker),
                    if (p.systemAccent != null)
                      wallpaper: picker.l10n.wallpaper,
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
                              : metalAccents.containsKey(rgb)
                              ? 0xff000000 | metalAccents[rgb]!
                              : rgb < 0
                              ? null
                              : 0xff000000 | rgb,
                        ),
                      ),
                  onChoose: (rgb) {
                    if (rgb == wallpaper) {
                      p.setDynamicColor(true);
                    } else {
                      if (metalAccents.containsKey(rgb)) {
                        p.setMetalAccent(rgb);
                      } else {
                        p.setAccent(rgb);
                      }
                    }
                  },
                ),
                const SizedBox(height: 6),
                const Divider(height: 1),
                SettingsRow(
                  icon: Icons.colorize_outlined,
                  title: picker.l10n.customColor,
                  value:
                      !p.dynamicColor && !_accents(picker).containsKey(current)
                          ? picker.l10n.selected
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
      title: context.l10n.general,
      children: [
        SettingsRow(
          icon: Icons.font_download_outlined,
          title: context.l10n.interfaceFont,
          value: p.interfaceFont.label(context.l10n),
          onOpen: (anchor) => chooseInterfaceFont(anchor, p),
        ),
        SettingsRow(
          icon: Icons.format_size,
          title: context.l10n.interfaceScale,
          subtitle: context.l10n.adjustTheSizeOfInterfaceElements,
          value: '${p.interfaceScale}%',
          onOpen: (anchor) => chooseInterfaceScale(anchor, p),
        ),
        SettingsRow(
          icon: Icons.space_dashboard_outlined,
          title: context.l10n.navigationBar,
          subtitle: context.l10n.glassSizeAndPosition,
          onOpen:
              (anchor) => showV4Picker<void>(
                anchor: anchor,
                preferences: p,
                builder: (_) => NavigationSettings(p),
              ),
        ),
        LanguagePreference(preferences: p),
        SettingsRow(
          icon: Icons.contrast_rounded,
          title: context.l10n.theme,
          subtitle: context.l10n.galleryAppearance,
          value: _themes(context)[p.appearance],
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                anchor.l10n.theme,
                p.appearance,
                _themes(context),
                p.setAppearance,
                grid: true,
                preview: (mode) => _ThemeMiniature(mode: mode, preferences: p),
              ),
        ),
        LauncherIconPreference(preferences: p),
        SettingsRow(
          icon: Icons.color_lens_outlined,
          title: context.l10n.accentColor,
          subtitle:
              p.metalAccent != null
                  ? _accents(context)[p.metalAccent]
                  : p.dynamicColor
                  ? context.l10n.wallpaperAccent
                  : _accents(context)[p.accentRgb] ?? context.l10n.customColor,
          trailing: _swatch(context, p.accent),
          onOpen: _pickAccent,
        ),
        SettingsRow(
          icon: Icons.bolt_outlined,
          title: context.l10n.animations,
          subtitle: context.l10n.interfaceMotion,
          value: _motions(context)[p.motion],
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                anchor.l10n.animations,
                p.motion,
                _motions(context),
                p.setMotion,
              ),
        ),
        SettingsRow(
          icon: Icons.vibration_outlined,
          title: context.l10n.hapticFeedback,
          subtitle: context.l10n.feelSubtleVibrationsDuringInteractions,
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
      title: context.l10n.customColor,
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: Text(context.l10n.cancel),
        ),
        FilledButton(
          onPressed: color == null ? null : () => Navigator.pop(context, color),
          child: Text(context.l10n.apply),
        ),
      ],
      child: TextField(
        controller: _input,
        decoration: InputDecoration(
          labelText: context.l10n.hexColor,
          hintText: '9298A4',
          prefixText: '#',
          helperText: context.l10n.sixDigitsFrom09AndAF,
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
    final densities = {
      GalleryDensity.comfortable: context.l10n.comfortable,
      GalleryDensity.compact: context.l10n.compact,
    };
    return SettingsSection(
      title: context.l10n.gallery,
      children: [
        SettingsRow(
          icon: Icons.grid_on_outlined,
          title: context.l10n.photoGrid,
          subtitle: context.l10n.columnsPerRow,
          value: '${p.galleryColumns.clamp(2, maxColumns)}',
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                anchor.l10n.photoGrid,
                p.galleryColumns.clamp(2, maxColumns),
                {for (var c = 2; c <= maxColumns; c++) c: '$c columns'},
                p.setGalleryColumns,
                preview: (c) => _grid(context, c),
              ),
        ),
        SettingsRow(
          icon: Icons.grid_view_outlined,
          title: context.l10n.albumGrid,
          subtitle: context.l10n.albumCoverSize,
          value: densities[p.density],
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                anchor.l10n.albumGrid,
                p.density,
                densities,
                p.setDensity,
                preview:
                    (d) => _grid(context, d == GalleryDensity.compact ? 3 : 2),
              ),
        ),
        SettingsRow(
          icon: Icons.home_outlined,
          title: context.l10n.defaultTab,
          subtitle: context.l10n.opensOnLaunch,
          value: _startup(context)[p.startup],
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                anchor.l10n.defaultTab,
                p.startup,
                _startup(context),
                p.setStartup,
              ),
        ),
        SettingsRow(
          icon: Icons.videocam_off_outlined,
          title: context.l10n.hidePublicVideos,
          trailing: Switch(
            value: p.hidePublicVideos,
            onChanged: p.setHidePublicVideos,
          ),
        ),
        SettingsRow(
          icon: Icons.filter_alt_outlined,
          title: context.l10n.defaultMediaFilter,
          value: p.allowedType(p.defaultMediaFilter).label(context.l10n),
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                anchor.l10n.defaultMediaFilter,
                p.allowedType(p.defaultMediaFilter),
                {
                  for (final type in GalleryMediaType.values)
                    if (p.allowedType(type) == type)
                      type: type.label(context.l10n),
                },
                p.setDefaultMediaFilter,
              ),
        ),
        SettingsRow(
          icon: Icons.history,
          title: context.l10n.rememberMediaFilter,
          trailing: Switch(
            value: p.rememberMediaFilter,
            onChanged: p.setRememberMediaFilter,
          ),
        ),
        SettingsRow(
          icon: Icons.sort_rounded,
          title: context.l10n.defaultSorting,
          subtitle: p.gallerySort.label(context.l10n),
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                anchor.l10n.defaultSorting,
                p.gallerySort,
                {for (final s in GallerySort.values) s: s.label(context.l10n)},
                p.setGallerySort,
              ),
        ),
        SettingsRow(
          icon: Icons.calendar_view_month_outlined,
          title: context.l10n.timelineGrouping,
          subtitle:
              p.gallerySort.isDate
                  ? context.l10n.groupPhotosByDate
                  : context.l10n.appliesWhenSortedByDate,
          value: p.galleryGrouping.label(context.l10n),
          onOpen:
              (anchor) => _select(
                anchor,
                p,
                anchor.l10n.timelineGrouping,
                p.galleryGrouping,
                {
                  for (final g in GalleryGrouping.values)
                    g: g.label(context.l10n),
                },
                p.setGalleryGrouping,
              ),
        ),
        SettingsRow(
          icon: Icons.label_outline,
          title: context.l10n.galleryLabels,
          subtitle: context.l10n.filenamesBadgesAndDateHeadings,
          onOpen:
              (anchor) => showV4Picker<void>(
                anchor: anchor,
                preferences: p,
                builder:
                    (_) => V4Picker(
                      title: context.l10n.galleryLabels,
                      child: ListenableBuilder(
                        listenable: p,
                        builder:
                            (context, _) => Column(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                for (final entry
                                    in {
                                      GalleryLabel.filenames:
                                          context.l10n.filenames,
                                      GalleryLabel.durations:
                                          context.l10n.videoDuration,
                                      GalleryLabel.animatedBadges:
                                          context.l10n.animatedMediaBadges,
                                      GalleryLabel.headings:
                                          context.l10n.dateHeadings,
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
          scrollable: true,
          title: Text(dialog.l10n.resetGalleryPreferences),
          content: Text(
            dialog
                .l10n
                .restoreDefaultAppearanceLanguageStartupAndGalleryDisplay,
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(dialog, false),
              child: Text(dialog.l10n.cancel),
            ),
            FilledButton(
              onPressed: () => Navigator.pop(dialog, true),
              child: Text(dialog.l10n.resetPreferences),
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
        SnackBar(content: Text(context.l10n.preferencesCouldNotBeReset)),
      );
    }
  } on MissingPluginException {
    if (context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(context.l10n.preferenceStorageIsUnavailable)),
      );
    }
  }
}
