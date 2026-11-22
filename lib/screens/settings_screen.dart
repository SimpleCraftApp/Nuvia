import 'package:flutter/material.dart';
import '../app/preferences.dart';
import '../widgets/common.dart';

class SettingsScreen extends StatelessWidget {
  const SettingsScreen({super.key, required this.preferences});
  final PreferencesController preferences;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return SafeArea(
      child: ListView(
        key: const PageStorageKey('settings-scroll'),
        children: [
          const ScreenHeader(title: 'Settings', subtitle: 'Make Nuvia yours'),
          _section(context, 'APPEARANCE'),
          ListTile(
            title: const Text('Theme'),
            subtitle: Text(switch (preferences.appearance) {
              Appearance.system => 'Follow system',
              Appearance.light => 'Light',
              Appearance.dark => 'Dark',
              Appearance.amoled => 'AMOLED black',
            }),
            leading: const Icon(Icons.palette_outlined),
            trailing: const Icon(Icons.chevron_right),
            onTap:
                () => showModalBottomSheet<void>(
                  context: context,
                  showDragHandle: true,
                  builder:
                      (context) => SafeArea(
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            const ListTile(title: Text('Choose a theme')),
                            for (final option in Appearance.values)
                              RadioListTile<Appearance>(
                                title: Text(switch (option) {
                                  Appearance.system => 'Follow system',
                                  Appearance.light => 'Light',
                                  Appearance.dark => 'Dark',
                                  Appearance.amoled => 'AMOLED black',
                                }),
                                value: option,
                                groupValue: preferences.appearance,
                                onChanged: (value) {
                                  if (value != null) {
                                    preferences.setAppearance(value);
                                  }
                                  Navigator.pop(context);
                                },
                              ),
                          ],
                        ),
                      ),
                ),
          ),
          SwitchListTile(
            secondary: const Icon(Icons.color_lens_outlined),
            title: const Text('Use device colours'),
            subtitle: Text(
              preferences.systemAccent == null
                  ? 'Available on supported Android devices'
                  : 'Use your wallpaper accent',
            ),
            value: preferences.dynamicColor && preferences.systemAccent != null,
            onChanged:
                preferences.systemAccent == null
                    ? null
                    : preferences.setDynamicColor,
          ),
          SwitchListTile(
            secondary: const Icon(Icons.motion_photos_off_outlined),
            title: const Text('Reduce motion'),
            subtitle: const Text('Use fewer interface animations'),
            value: preferences.reduceMotion,
            onChanged: preferences.setReduceMotion,
          ),
          const SizedBox(height: 16),
          _section(context, 'GALLERY'),
          ListTile(
            leading: const Icon(Icons.grid_view_rounded),
            title: const Text('Album grid'),
            subtitle: Text(
              preferences.density == GalleryDensity.compact
                  ? 'Compact · applies when albums are available'
                  : 'Comfortable · applies when albums are available',
            ),
            trailing: DropdownButton<GalleryDensity>(
              value: preferences.density,
              underline: const SizedBox.shrink(),
              onChanged: (value) {
                if (value != null) {
                  preferences.setDensity(value);
                }
              },
              items: const [
                DropdownMenuItem(
                  value: GalleryDensity.comfortable,
                  child: Text('Comfortable'),
                ),
                DropdownMenuItem(
                  value: GalleryDensity.compact,
                  child: Text('Compact'),
                ),
              ],
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 24, 20, 24),
            child: Text(
              'More ways to make Nuvia yours will arrive in future updates.',
              style: Theme.of(
                context,
              ).textTheme.bodySmall?.copyWith(color: scheme.onSurfaceVariant),
            ),
          ),
        ],
      ),
    );
  }

  Widget _section(BuildContext context, String title) => Padding(
    padding: const EdgeInsets.fromLTRB(20, 12, 20, 8),
    child: Text(
      title,
      style: Theme.of(context).textTheme.labelSmall?.copyWith(
        color: Theme.of(context).colorScheme.primary,
        letterSpacing: 1.1,
        fontWeight: FontWeight.w700,
      ),
    ),
  );
}
