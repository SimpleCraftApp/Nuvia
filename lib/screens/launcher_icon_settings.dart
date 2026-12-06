import '../l10n/localization.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/preferences.dart';
import '../widgets/common.dart';
import '../widgets/v4_picker.dart';

class LauncherIconPreference extends StatefulWidget {
  const LauncherIconPreference({super.key, required this.preferences});

  final PreferencesController preferences;

  @override
  State<LauncherIconPreference> createState() => _LauncherIconPreferenceState();
}

class _LauncherIconPreferenceState extends State<LauncherIconPreference> {
  static const _platform = MethodChannel('com.simplecraft.nuvia/platform');
  bool _busy = false;
  String? _title;

  Future<void> _open(BuildContext anchor) async {
    if (_busy) return;
    setState(() => _busy = true);
    try {
      final data = await _platform.invokeMapMethod<String, Object?>(
        'launcherIconChoices',
      );
      if (!anchor.mounted) return;
      if (data == null) throw StateError(anchor.l10n.iconChoicesUnavailable);
      final selected = data['selected'] as String;
      final titles = <String, String>{};
      final artwork = <String, Uint8List>{};
      for (final value in data['choices'] as List<Object?>) {
        final entry = value as Map<Object?, Object?>;
        final id = entry['id'] as String;
        titles[id] = entry['title'] as String;
        artwork[id] = entry['art'] as Uint8List;
      }
      final choice = await showV4Picker<String>(
        anchor: anchor,
        preferences: widget.preferences,
        builder:
            (context) => V4Picker(
              title: context.l10n.nuviaIcon,
              child: V4Choices<String>(
                current: selected,
                choices: titles,
                grid: true,
                columns:
                    MediaQuery.textScalerOf(context).scale(14) > 19 ? 2 : 3,
                tile:
                    (_, id) =>
                        Image.memory(artwork[id]!, width: 44, height: 44),
              ),
            ),
      );
      if (!mounted || choice == null || choice == selected) return;
      final changed = await _platform.invokeMethod<bool>('setLauncherIcon', {
        'id': choice,
      });
      if (!mounted) return;
      if (changed != true) throw StateError(context.l10n.iconChangeFailed);
      setState(() => _title = titles[choice]);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(context.l10n.yourLauncherMayTakeAMomentToUpdate),
        ),
      );
    } on Object {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(context.l10n.couldnTChangeTheLauncherIconTryAgain),
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) => SettingsRow(
    icon: Icons.apps_rounded,
    title: context.l10n.nuviaIcon,
    subtitle: context.l10n.appIconOnYourHomeScreen,
    value: _title,
    onOpen: _busy ? null : _open,
  );
}
