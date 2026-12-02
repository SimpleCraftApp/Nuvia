import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../widgets/common.dart';

class MediaManagementPreference extends StatefulWidget {
  const MediaManagementPreference({super.key, required this.active});

  final bool active;

  @override
  State<MediaManagementPreference> createState() =>
      _MediaManagementPreferenceState();
}

class _MediaManagementPreferenceState extends State<MediaManagementPreference>
    with WidgetsBindingObserver {
  static const _channel = MethodChannel('com.aylinlabs.nuvia/storage');
  Map<String, bool>? _status;
  bool _opening = false;
  int _revision = 0;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    if (widget.active) _refresh();
  }

  @override
  void didUpdateWidget(MediaManagementPreference oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.active && !oldWidget.active) _refresh();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (widget.active && state == AppLifecycleState.resumed) _refresh();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  Future<void> _refresh() async {
    final revision = ++_revision;
    Map<String, bool>? status;
    try {
      status = await _channel.invokeMapMethod<String, bool>(
        'mediaManagementAccess',
      );
    } on Exception {
      // The storage bridge can be unavailable while Nuvia is locked.
    }
    if (mounted && revision == _revision) setState(() => _status = status);
  }

  Future<void> _openSettings() async {
    if (_opening) return;
    _opening = true;
    try {
      if (await _channel.invokeMethod<bool>('openMediaManagementSettings') ==
          true) {
        return;
      }
    } on Exception {
      // If the system screen cannot open, normal Android consent still applies.
    } finally {
      _opening = false;
    }
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(
        content: Text('Android media management settings are unavailable.'),
      ),
    );
    await _refresh();
  }

  @override
  Widget build(BuildContext context) {
    final status = _status;
    if (status == null) return const SizedBox.shrink();
    final available = status['settingsAvailable'] == true;
    final granted = status['granted'] == true;
    return SettingsRow(
      icon: Icons.perm_media_outlined,
      title: 'Media management access',
      subtitle:
          'Allow Nuvia to manage photos and videos without repeated system '
          'confirmation prompts. Nuvia will still ask before deleting your media.',
      value:
          granted
              ? 'Allowed'
              : available
              ? 'Not allowed'
              : status['supported'] == true
              ? 'Unavailable'
              : 'Requires Android 12',
      onTap: available ? _openSettings : null,
    );
  }
}
