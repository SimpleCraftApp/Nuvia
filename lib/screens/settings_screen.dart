import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import '../app/performance_diagnostics.dart';
import '../app/preferences.dart';
import '../app/theme.dart';
import '../widgets/common.dart';
import 'about_nuvia.dart';
import 'gallery_preferences_section.dart';
import 'media_management_preference.dart';
import 'playback_preferences.dart';
import 'storage_widgets.dart';

class SettingsScreen extends StatelessWidget {
  const SettingsScreen({
    super.key,
    required this.preferences,
    this.active = true,
    this.onBackup,
    this.onPrivacySettings,
    this.onAppLockSettings,
  });
  final PreferencesController preferences;
  final bool active;
  final VoidCallback? onBackup;
  final VoidCallback? onPrivacySettings;
  final VoidCallback? onAppLockSettings;

  @override
  Widget build(BuildContext context) => SafeArea(
    bottom: false,
    child: Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 680),
        child: ListView(
          key: const PageStorageKey('settings-scroll'),
          padding: EdgeInsets.only(
            bottom: NuviaTokens.gutter + MediaQuery.paddingOf(context).bottom,
          ),
          children: [
            const ScreenHeader(title: 'Settings'),
            StorageDashboard(active: active),
            GeneralPreferencesSection(preferences: preferences),
            GalleryPreferencesSection(preferences: preferences),
            const SettingsSection(
              title: 'Video playback',
              children: [PlaybackPreferences()],
            ),
            SettingsSection(
              title: 'Privacy & security',
              children: [
                if (onPrivacySettings != null)
                  SettingsRow(
                    icon: Icons.lock_outline_rounded,
                    title: 'Private Vault',
                    subtitle:
                        'Vault credential, biometrics and screen protection',
                    onTap: onPrivacySettings,
                  ),
                if (onAppLockSettings != null)
                  SettingsRow(
                    icon: Icons.shield_outlined,
                    title: 'App Lock',
                    subtitle: 'Unlocking, automatic lock and recent apps',
                    onTap: onAppLockSettings,
                  ),
                const SharePrivacyPreference(),
                MediaManagementPreference(active: active),
              ],
            ),
            SettingsSection(
              title: 'Storage & backup',
              children: [
                SettingsRow(
                  icon: Icons.delete_outline_rounded,
                  title: 'Recycle Bin',
                  subtitle: 'Review and restore trashed media',
                  onTap: () => StorageTools.openBin(context),
                ),
                SettingsRow(
                  icon: Icons.copy_all_outlined,
                  title: 'Duplicate finder',
                  subtitle: 'Compare files for exact matches',
                  onTap: () => StorageTools.openDuplicates(context),
                ),
                if (onBackup != null)
                  SettingsRow(
                    icon: Icons.enhanced_encryption_outlined,
                    title: 'Encrypted backup',
                    subtitle: 'Back up, verify or transfer your vault',
                    onTap: onBackup,
                  ),
              ],
            ),
            const AboutSection(),
            SettingsSection(
              title: 'Preferences',
              children: [
                if (kProfileMode)
                  SettingsRow(
                    icon: Icons.monitor_heart_outlined,
                    title: 'Performance diagnostics',
                    onTap:
                        () => Navigator.of(context).push(
                          MaterialPageRoute<void>(
                            builder:
                                (_) => const PerformanceDiagnosticsScreen(),
                          ),
                        ),
                  ),
                SettingsRow(
                  icon: Icons.settings_backup_restore_rounded,
                  title: 'Reset preferences',
                  subtitle: 'Restore appearance and gallery defaults',
                  onTap: () => resetGalleryPreferences(context, preferences),
                ),
              ],
            ),
          ],
        ),
      ),
    ),
  );
}
