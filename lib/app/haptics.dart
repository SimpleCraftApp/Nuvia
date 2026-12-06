import 'dart:async';

import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

enum NuviaHaptic { select, longPress, confirm, error }

class NuviaHaptics extends InheritedWidget {
  const NuviaHaptics({super.key, required this.enabled, required super.child});

  final bool enabled;

  static void feedback(
    BuildContext context, [
    NuviaHaptic event = NuviaHaptic.select,
  ]) {
    if (context.getInheritedWidgetOfExactType<NuviaHaptics>()?.enabled !=
        true) {
      return;
    }
    unawaited(_send(event));
  }

  static Future<void> _send(NuviaHaptic event) async {
    try {
      await const MethodChannel(
        'com.simplecraft.nuvia/platform',
      ).invokeMethod<void>('hapticFeedback', {'event': event.name});
    } on MissingPluginException {
      // The native implementation is optional for desktop previews.
    } on PlatformException {
      // Interaction continues if tactile feedback is unavailable.
    }
  }

  @override
  bool updateShouldNotify(NuviaHaptics oldWidget) =>
      enabled != oldWidget.enabled;
}
