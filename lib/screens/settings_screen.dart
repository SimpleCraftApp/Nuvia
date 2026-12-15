import '../l10n/localization.dart';
import 'nuvia_pro.dart';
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
    this.onGalleryBackup,
    this.backupRevision = 0,
    this.onPrivacySettings,
    this.onAppLockSettings,
  });
  final PreferencesController preferences;
  final bool active;
  final VoidCallback? onBackup;
  final VoidCallback? onGalleryBackup;
  final int backupRevision;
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
            Padding(
              padding: const EdgeInsetsDirectional.fromSTEB(
                NuviaTokens.gutter,
                10,
                12,
                8,
              ),
              child: Wrap(
                alignment: WrapAlignment.spaceBetween,
                crossAxisAlignment: WrapCrossAlignment.center,
                spacing: 8,
                runSpacing: 4,
                children: [
                  Semantics(
                    header: true,
                    child: Text(
                      context.l10n.settings,
                      style: Theme.of(context).textTheme.headlineMedium,
                    ),
                  ),
                  ProBadge(reduceMotion: preferences.reduceMotion),
                ],
              ),
            ),
            StorageDashboard(active: active),
            GeneralPreferencesSection(preferences: preferences),
            GalleryPreferencesSection(preferences: preferences),
            SettingsSection(
              title: context.l10n.videoPlayback,
              children: [PlaybackPreferences(key: ValueKey(backupRevision))],
            ),
            SettingsSection(
              title: context.l10n.privacySecurity,
              children: [
                if (onPrivacySettings != null)
                  SettingsRow(
                    icon: Icons.lock_outline_rounded,
                    title: context.l10n.privateVault,
                    subtitle: context.l10n.privateVaultSettings,
                    onTap: onPrivacySettings,
                  ),
                if (onAppLockSettings != null)
                  SettingsRow(
                    icon: Icons.shield_outlined,
                    title: context.l10n.appLock,
                    subtitle: context.l10n.appLockSettings,
                    onTap: onAppLockSettings,
                  ),
                const SharePrivacyPreference(),
                MediaManagementPreference(active: active),
              ],
            ),
            SettingsSection(
              title: context.l10n.storageBackup,
              children: [
                SettingsRow(
                  icon: Icons.delete_outline_rounded,
                  title: context.l10n.recycleBin,
                  subtitle: context.l10n.reviewTrashedMedia,
                  onTap: () => StorageTools.openBin(context),
                ),
                SettingsRow(
                  icon: Icons.copy_all_outlined,
                  title: context.l10n.duplicateFinder,
                  subtitle: context.l10n.compareExactFiles,
                  onTap: () => StorageTools.openDuplicates(context),
                ),
                if (onBackup != null)
                  SettingsRow(
                    icon: Icons.lock_outline_rounded,
                    title: context.l10n.encryptedBackup,
                    subtitle: context.l10n.backupVaultMedia,
                    onTap: onBackup,
                  ),
                if (onGalleryBackup != null)
                  SettingsRow(
                    icon: Icons.photo_library_outlined,
                    title: context.l10n.galleryBackupRestore,
                    subtitle: context.l10n.backupGalleryMedia,
                    onTap: onGalleryBackup,
                  ),
              ],
            ),
            const AboutSection(),
            SettingsSection(
              title: context.l10n.preferences,
              children: [
                if (kProfileMode)
                  SettingsRow(
                    icon: Icons.monitor_heart_outlined,
                    title: context.l10n.performanceDiagnostics,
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
                  title: context.l10n.resetPreferences,
                  subtitle: context.l10n.restoreAppearanceDefaults,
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
