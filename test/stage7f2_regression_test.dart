import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/haptics.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/media/gallery_client.dart';
import 'package:nuvia/media/gallery_session.dart';

class _AccessClient extends GalleryClient {
  final events = StreamController<void>.broadcast();
  AccessMode mode = AccessMode.full;
  int thumbnailClears = 0;

  @override
  Stream<void> get changes => events.stream;
  @override
  Future<GalleryAccess> access({bool request = false}) async => (
    mode: mode,
    settings: false,
  );
  @override
  Future<void> clearThumbnails() async => thumbnailClears++;
}

void main() {
  testWidgets(
    'viewer return rechecks full access and retains the feed revision',
    (tester) async {
      final client = _AccessClient();
      final session = GallerySession(client);
      await tester.pump();
      final revision = session.revision;
      expect(session.allowed, isTrue);
      session.didChangeAppLifecycleState(AppLifecycleState.paused);
      session.didChangeAppLifecycleState(AppLifecycleState.resumed);
      expect(session.retainingFullLibrary, isTrue);
      await tester.pump();
      expect(session.revision, revision);
      expect(client.thumbnailClears, 0);

      session.didChangeAppLifecycleState(AppLifecycleState.paused);
      client.events.add(null);
      await tester.pump();
      session.didChangeAppLifecycleState(AppLifecycleState.resumed);
      await tester.pump();
      expect(session.revision, revision + 1);
      session.dispose();
      await client.events.close();
    },
  );

  testWidgets(
    'changed or partial permissions invalidate previous thumbnail state',
    (tester) async {
      final client = _AccessClient();
      final session = GallerySession(client);
      await tester.pump();
      client.mode = AccessMode.limited;
      session.didChangeAppLifecycleState(AppLifecycleState.paused);
      session.didChangeAppLifecycleState(AppLifecycleState.resumed);
      await tester.pump();
      expect(session.access?.mode, AccessMode.limited);
      expect(session.permissionsRevision, 1);
      expect(client.thumbnailClears, 1);
      session.didChangeAppLifecycleState(AppLifecycleState.paused);
      expect(session.checking, isTrue);
      session.didChangeAppLifecycleState(AppLifecycleState.resumed);
      await tester.pump();
      expect(client.thumbnailClears, 2);
      session.dispose();
      await client.events.close();
    },
  );

  testWidgets(
    'haptics are enabled initially, persist, stop immediately and reset',
    (tester) async {
      const channel = MethodChannel('com.simplecraft.nuvia/platform');
      final messenger =
          TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
      final values = <String, Object?>{};
      final pulses = <String>[];
      messenger.setMockMethodCallHandler(channel, (call) async {
        switch (call.method) {
          case 'loadPreferences':
            return values;
          case 'savePreference':
            final args = call.arguments as Map;
            values[args['key'] as String] = args['value'];
          case 'resetGalleryPreferences':
            values.clear();
          case 'hapticFeedback':
            pulses.add((call.arguments as Map)['event'] as String);
        }
        return null;
      });
      addTearDown(() => messenger.setMockMethodCallHandler(channel, null));
      final prefs = PreferencesController();
      addTearDown(prefs.dispose);
      await prefs.load();
      await tester.pumpWidget(
        MaterialApp(
          home: ListenableBuilder(
            listenable: prefs,
            builder:
                (_, _) => NuviaHaptics(
                  enabled: prefs.hapticFeedback,
                  child: Builder(
                    builder:
                        (context) => FilledButton(
                          onPressed: () => NuviaHaptics.feedback(context),
                          child: const Text('Trigger'),
                        ),
                  ),
                ),
          ),
        ),
      );
      await tester.tap(find.text('Trigger'));
      await tester.pump();
      expect(pulses, ['select']);
      prefs.setHapticFeedback(false);
      await tester.pump();
      await tester.tap(find.text('Trigger'));
      await tester.pump();
      expect(pulses, ['select']);
      final reopened = PreferencesController();
      addTearDown(reopened.dispose);
      await reopened.load();
      expect(reopened.hapticFeedback, isFalse);
      await prefs.resetGalleryPreferences();
      expect(prefs.hapticFeedback, isTrue);
    },
  );
}
