import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/app.dart';
import 'package:nuvia/app/preferences.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel('com.aylinlabs.nuvia/platform');
  late Map<String, Object> stored;

  setUp(() {
    stored = {};
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
          if (call.method == 'loadPreferences') return stored;
          if (call.method == 'savePreference') {
            final args = Map<String, dynamic>.from(call.arguments as Map);
            stored[args['key'] as String] = args['value'] as Object;
          }
          return null;
        });
  });

  tearDown(
    () => TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null),
  );

  testWidgets('navigation, theme and preferences persist', (tester) async {
    final semantics = tester.ensureSemantics();
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    await tester.pumpWidget(NuviaApp(preferences: prefs));
    expect(find.text('Your photos belong here'), findsOneWidget);
    final photosElement = tester.element(find.text('Your photos belong here'));
    expect(find.bySemanticsLabel('Photos'), findsWidgets);
    semantics.dispose();
    await tester.tap(find.text('Albums').last);
    await tester.pumpAndSettle();
    expect(find.text('Your albums, in one place'), findsOneWidget);
    await tester.tap(find.text('Settings').last);
    await tester.pumpAndSettle();
    await tester.tap(find.text('Theme'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('AMOLED black'));
    await tester.pumpAndSettle();
    expect(
      Theme.of(
        tester.element(find.text('Settings').first),
      ).scaffoldBackgroundColor,
      Colors.black,
    );
    expect(stored['appearance'], 'amoled');
    await tester.tap(find.text('Reduce motion'));
    await tester.pumpAndSettle();
    expect(stored['reduceMotion'], true);
    await tester.tap(find.text('Photos').last);
    await tester.pumpAndSettle();
    expect(find.text('Your photos belong here'), findsOneWidget);
    expect(
      tester.element(find.text('Your photos belong here')),
      same(photosElement),
    );
    final reloaded = PreferencesController(channel: channel);
    await reloaded.load();
    expect(reloaded.appearance, Appearance.amoled);
    expect(reloaded.reduceMotion, isTrue);
  });

  testWidgets('small screens show contextual feedback and settings', (
    tester,
  ) async {
    tester.view.physicalSize = const Size(320, 640);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    await tester.pumpWidget(NuviaApp(preferences: prefs));

    await tester.tap(find.byTooltip('Search photos'));
    await tester.pumpAndSettle();
    expect(find.text('Search will arrive with your gallery.'), findsOneWidget);
    expect(find.byType(SnackBar), findsNothing);
    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();
    await tester.tap(find.text('Settings').last);
    await tester.pumpAndSettle();
    await tester.tap(find.text('Album grid'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Compact'));
    await tester.pumpAndSettle();
    expect(stored['density'], 'compact');
    expect(tester.takeException(), isNull);
  });

  test('loads defaults for unknown stored values', () async {
    stored['appearance'] = 'unknown';
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    expect(prefs.appearance, Appearance.system);
  });
}
