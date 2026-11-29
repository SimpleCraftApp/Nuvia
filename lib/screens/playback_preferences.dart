import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';

import '../widgets/common.dart';

class PlaybackPreferences extends StatelessWidget {
  const PlaybackPreferences({super.key});

  @override
  Widget build(BuildContext context) => const _ViewerOptions(privacy: false);
}

class SharePrivacyPreference extends StatelessWidget {
  const SharePrivacyPreference({super.key});

  @override
  Widget build(BuildContext context) => const _ViewerOptions(privacy: true);
}

class _ViewerOptions extends StatefulWidget {
  const _ViewerOptions({required this.privacy});

  final bool privacy;

  @override
  State<_ViewerOptions> createState() => _ViewerOptionsState();
}

class _ViewerOptionsState extends State<_ViewerOptions> {
  static const _channel = MethodChannel('com.aylinlabs.nuvia/gallery');
  static const _speeds = [0.5, 0.75, 1.0, 1.25, 1.5, 2.0];
  Map<String, dynamic>? _values;
  bool _failed = false;
  bool _busy = false;

  @override
  void initState() {
    super.initState();
    _update();
  }

  Future<void> _update([String? key, Object? value]) async {
    if (_busy) return;
    setState(() {
      _busy = true;
      _failed = false;
    });
    try {
      final values = await _channel.invokeMapMethod<String, dynamic>(
        key == null ? 'viewerOptions' : 'setViewerOption',
        key == null ? null : {'key': key, 'value': value},
      );
      if (values == null) throw StateError('Preferences unavailable');
      if (mounted) setState(() => _values = values);
    } on Object {
      if (!mounted) return;
      if (key == null) {
        setState(() => _failed = true);
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Could not save this preference.')),
        );
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  String _speedLabel(double speed) =>
      '${speed.toString().replaceFirst(RegExp(r'\.0$'), '')}×';

  Future<void> _chooseSpeed(double current) async {
    final choice = await showModalBottomSheet<double>(
      context: context,
      useSafeArea: true,
      showDragHandle: true,
      sheetAnimationStyle: NuviaMotion.sheet(
        NuviaMotion.reduced(context, false),
      ),
      builder:
          (sheet) => ListView(
            shrinkWrap: true,
            children: [
              const ListTile(title: Text('Default playback speed')),
              for (final speed in _speeds)
                RadioListTile<double>(
                  title: Text(_speedLabel(speed)),
                  value: speed,
                  groupValue: current,
                  onChanged: (value) => Navigator.pop(sheet, value),
                ),
            ],
          ),
    );
    if (choice != null && mounted) await _update('speed', choice);
  }

  Widget _toggle(String key, IconData icon, String title, String subtitle) {
    final value = _values![key] == true;
    return Semantics(
      toggled: value,
      child: SettingsRow(
        icon: icon,
        title: title,
        subtitle: subtitle,
        onTap: _busy ? null : () => _update(key, !value),
        trailing: ExcludeSemantics(
          child: IgnorePointer(
            child: Switch(value: value, onChanged: _busy ? null : (_) {}),
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (_values == null) {
      return SettingsRow(
        icon:
            widget.privacy ? Icons.location_off_outlined : Icons.movie_outlined,
        title: widget.privacy ? 'Remove location on share' : 'Video defaults',
        subtitle: _failed ? 'Unavailable. Tap to try again.' : 'Loading…',
        onTap: _failed ? _update : null,
      );
    }
    if (widget.privacy) {
      return _toggle(
        'sanitizeShare',
        Icons.location_off_outlined,
        'Remove location on share',
        'Shares JPEG copies with metadata removed. Other formats are blocked.',
      );
    }
    final speed = (_values!['speed'] as num).toDouble();
    return Column(
      children: [
        _toggle(
          'autoplay',
          Icons.play_circle_outline,
          'Autoplay videos',
          'Play when opened in the public gallery',
        ),
        const Divider(height: 1, indent: 64),
        _toggle(
          'muted',
          Icons.volume_off_outlined,
          'Start muted',
          'Open videos with sound off',
        ),
        const Divider(height: 1, indent: 64),
        _toggle(
          'remember',
          Icons.history,
          'Remember position',
          'Resume recent public videos where you left off',
        ),
        const Divider(height: 1, indent: 64),
        SettingsRow(
          icon: Icons.speed,
          title: 'Playback speed',
          value: _speedLabel(speed),
          onTap: _busy ? null : () => _chooseSpeed(speed),
        ),
        const Divider(height: 1, indent: 64),
        _toggle(
          'crop',
          Icons.crop_free,
          'Crop to fill',
          'Fill the screen instead of fitting the entire frame',
        ),
        const Divider(height: 1, indent: 64),
        _toggle(
          'repeat',
          Icons.repeat_one,
          'Repeat videos',
          'Replay the current video when it ends',
        ),
      ],
    );
  }
}
