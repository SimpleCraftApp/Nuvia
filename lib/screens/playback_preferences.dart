import '../l10n/localization.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../widgets/v4_picker.dart';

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
  static const _channel = MethodChannel('com.simplecraft.nuvia/gallery');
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
          SnackBar(content: Text(context.l10n.couldNotSaveThisPreference)),
        );
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  String _speedLabel(double speed) =>
      '${speed.toString().replaceFirst(RegExp(r'\.0$'), '')}×';

  Future<void> _chooseSpeed(BuildContext anchor, double current) async {
    await showV4Picker<double>(
      anchor: anchor,
      builder:
          (_) => V4Picker(
            title: context.l10n.playbackSpeed,
            child: V4Choices<double>(
              current: current,
              choices: {for (final speed in _speeds) speed: _speedLabel(speed)},
              onChoose: (value) => _update('speed', value),
            ),
          ),
    );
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
        title:
            widget.privacy
                ? context.l10n.removeLocationOnShare
                : context.l10n.videoDefaults,
        subtitle:
            _failed
                ? context.l10n.unavailableTapToTryAgain
                : context.l10n.loading,
        onTap: _failed ? _update : null,
      );
    }
    if (widget.privacy) {
      return _toggle(
        'sanitizeShare',
        Icons.location_off_outlined,
        context.l10n.removeLocationOnShare,
        context.l10n.sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked,
      );
    }
    final speed = (_values!['speed'] as num).toDouble();
    return Column(
      children: [
        _toggle(
          'autoplay',
          Icons.play_circle_outline,
          context.l10n.autoplayVideos,
          context.l10n.playWhenOpenedInThePublicGallery,
        ),
        const Divider(height: 1, indent: 64),
        _toggle(
          'muted',
          Icons.volume_off_outlined,
          context.l10n.startMuted,
          context.l10n.openVideosWithSoundOff,
        ),
        const Divider(height: 1, indent: 64),
        _toggle(
          'remember',
          Icons.history,
          context.l10n.rememberPosition,
          context.l10n.resumeRecentPublicVideosWhereYouLeftOff,
        ),
        const Divider(height: 1, indent: 64),
        SettingsRow(
          icon: Icons.speed,
          title: context.l10n.playbackSpeed,
          value: _speedLabel(speed),
          onOpen: _busy ? null : (anchor) => _chooseSpeed(anchor, speed),
        ),
        const Divider(height: 1, indent: 64),
        _toggle(
          'crop',
          Icons.crop_free,
          context.l10n.cropToFill,
          context.l10n.fillTheScreenInsteadOfFittingTheEntireFrame,
        ),
        const Divider(height: 1, indent: 64),
        _toggle(
          'repeat',
          Icons.repeat_one,
          context.l10n.repeatVideos,
          context.l10n.replayTheCurrentVideoWhenItEnds,
        ),
      ],
    );
  }
}
