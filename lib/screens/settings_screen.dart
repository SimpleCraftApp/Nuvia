import 'package:flutter/material.dart';
import '../app/preferences.dart';
import '../app/theme.dart';
import '../widgets/common.dart';

class SettingsScreen extends StatelessWidget {
  const SettingsScreen({
    super.key,
    required this.preferences,
    this.onPrivacySettings,
    this.onAppLockSettings,
  });
  final PreferencesController preferences;
  final VoidCallback? onPrivacySettings;
  final VoidCallback? onAppLockSettings;

  String _appearanceName(Appearance value) => switch (value) {
    Appearance.system => 'Follow system',
    Appearance.light => 'Light',
    Appearance.dark => 'Dark',
    Appearance.amoled => 'AMOLED black',
  };

  String _densityName(GalleryDensity value) => switch (value) {
    GalleryDensity.comfortable => 'Comfortable',
    GalleryDensity.compact => 'Compact',
  };

  void _showThemePicker(BuildContext context) {
    showModalBottomSheet<void>(
      context: context,
      showDragHandle: true,
      useSafeArea: true,
      builder:
          (sheetContext) => SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const ListTile(title: Text('Choose a theme')),
                for (final option in Appearance.values)
                  RadioListTile<Appearance>(
                    title: Text(_appearanceName(option)),
                    value: option,
                    groupValue: preferences.appearance,
                    onChanged: (value) {
                      if (value != null) {
                        preferences.setAppearance(value);
                      }
                      Navigator.pop(sheetContext);
                    },
                  ),
              ],
            ),
          ),
    );
  }

  void _showDensityPicker(BuildContext context) {
    showModalBottomSheet<void>(
      context: context,
      showDragHandle: true,
      useSafeArea: true,
      builder:
          (sheetContext) => SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const ListTile(title: Text('Album grid')),
                for (final option in GalleryDensity.values)
                  RadioListTile<GalleryDensity>(
                    title: Text(_densityName(option)),
                    value: option,
                    groupValue: preferences.density,
                    onChanged: (value) {
                      if (value != null) {
                        preferences.setDensity(value);
                      }
                      Navigator.pop(sheetContext);
                    },
                  ),
              ],
            ),
          ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: ListView(
        key: const PageStorageKey('settings-scroll'),
        padding: const EdgeInsets.only(bottom: NuviaTokens.gap),
        children: [
          const ScreenHeader(title: 'Settings'),
          SettingsSection(
            title: 'Appearance',
            children: [
              ListTile(
                title: const Text('Theme'),
                subtitle: Text(_appearanceName(preferences.appearance)),
                leading: const Icon(Icons.palette_outlined),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => _showThemePicker(context),
              ),
              SwitchListTile(
                secondary: const Icon(Icons.color_lens_outlined),
                title: const Text('Use device colours'),
                subtitle: Text(
                  preferences.systemAccent == null
                      ? 'Available on supported devices'
                      : 'Use your wallpaper accent',
                ),
                value:
                    preferences.dynamicColor &&
                    preferences.systemAccent != null,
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
            ],
          ),
          SettingsSection(
            title: 'Gallery',
            children: [
              ListTile(
                leading: const Icon(Icons.grid_view_outlined),
                title: const Text('Album grid'),
                subtitle: Text(_densityName(preferences.density)),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => _showDensityPicker(context),
              ),
            ],
          ),
          if (onPrivacySettings != null || onAppLockSettings != null)
            SettingsSection(
              title: 'Privacy & security',
              children: [
                if (onPrivacySettings != null)
                  ListTile(
                    leading: const Icon(Icons.lock_outline),
                    title: const Text('Private Vault'),
                    subtitle: const Text(
                      'Authentication, backups and recovery',
                    ),
                    trailing: const Icon(Icons.chevron_right),
                    onTap: onPrivacySettings,
                  ),
                if (onAppLockSettings != null)
                  ListTile(
                    leading: const Icon(Icons.shield_outlined),
                    title: const Text('App Lock'),
                    subtitle: const Text('Authentication for Nuvia'),
                    trailing: const Icon(Icons.chevron_right),
                    onTap: onAppLockSettings,
                  ),
              ],
            ),
        ],
      ),
    );
  }
}
