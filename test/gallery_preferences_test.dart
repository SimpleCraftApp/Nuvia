import 'package:nuvia/widgets/common.dart';
import 'package:flutter/material.dart'
    show Scrollable, Switch, MaterialApp, Slider;
import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/app.dart';
import 'package:nuvia/app/navigation_preferences.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/screens/navigation_settings.dart';
import 'package:nuvia/media/gallery_options.dart';
import 'package:nuvia/widgets/navigation_dock.dart';

import 'widget_test.dart' show FakeGallery, FakePrivacy;

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel('gallery-preferences-test');
  final messenger =
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
  late Map<String, dynamic> stored;

  setUp(() {
    stored = {'reduceMotion': true, 'systemAccent': 0xff517ea7};
    messenger.setMockMethodCallHandler(channel, (call) async {
      if (call.method == 'loadPreferences') return stored;
      if (call.method == 'savePreference') {
        final args = call.arguments as Map;
        stored[args['key'] as String] = args['value'];
      }
      if (call.method == 'resetGalleryPreferences') {
        stored.removeWhere((key, _) => key != 'systemAccent');
      }
      return null;
    });
  });
  tearDown(() => messenger.setMockMethodCallHandler(channel, null));

  test(
    'legacy motion migrates and display choices survive a new controller',
    () async {
      final prefs = PreferencesController(channel: channel);
      await prefs.load();
      expect(prefs.motion, AppMotion.reduced);
      prefs.setMotion(AppMotion.minimal);
      await prefs.setLanguage('en');
      prefs.setGalleryColumns(4);
      prefs.setGallerySort(GallerySort.sizeLargest);
      prefs.setGalleryGrouping(GalleryGrouping.month);
      prefs.setLabel(GalleryLabel.filenames, true);
      prefs.setLabel(GalleryLabel.durations, false);
      prefs.setLabel(GalleryLabel.animatedBadges, false);
      prefs.setLabel(GalleryLabel.headings, false);
      prefs.setAccent(0x1453a0);
      prefs.setStartup(StartupTab.last);
      prefs.rememberTab(1);
      prefs.rememberTab(2);
      await Future<void>.delayed(Duration.zero);
      final restored = PreferencesController(channel: channel);
      await restored.load();
      expect(restored.motion, AppMotion.minimal);
      expect(restored.language, 'en');
      expect(restored.galleryColumns, 4);
      expect(restored.gallerySort, GallerySort.sizeLargest);
      expect(restored.galleryGrouping, GalleryGrouping.month);
      expect(restored.labels, {GalleryLabel.filenames});
      expect(restored.accent, 0xff1453a0);
      expect(restored.startupIndex, 1);
      await restored.resetGalleryPreferences();
      expect(restored.startupIndex, 0);
      expect(restored.galleryColumns, 3);
      expect(restored.motion, AppMotion.system);
      expect(restored.language, 'system');
      expect(restored.labels.contains(GalleryLabel.filenames), isFalse);
      expect(restored.accent, isNull);
      expect(restored.systemAccent, 0xff517ea7);
    },
  );

  testWidgets(
    'navigation preview supports cancel and persists applied values',
    (tester) async {
      final preferences = PreferencesController(channel: channel);
      await preferences.load();
      await tester.pumpWidget(
        MaterialApp(home: NavigationSettings(preferences)),
      );
      final autoHideSetting = find.widgetWithText(
        SettingsRow,
        'Disable bottom bar auto hide',
      );
      final toggle = find.descendant(
        of: autoHideSetting,
        matching: find.byType(Switch),
      );
      expect(
        tester.getTopLeft(autoHideSetting).dy,
        lessThan(tester.getTopLeft(find.text('Glass')).dy),
      );
      expect(tester.widget<Switch>(toggle).value, isFalse);
      await tester.tap(toggle);
      await tester.pumpAndSettle();
      expect(preferences.navigation.disableAutoHide, isTrue);
      await tester.tap(find.text('Glass blur'));
      await tester.pumpAndSettle();
      final slider = tester.widget<Slider>(find.byType(Slider));
      expect(slider.min, 0);
      expect(slider.max, 100);
      slider.onChanged!(75);
      await tester.pump();
      expect(find.text('75'), findsOneWidget);
      await tester.tap(find.text('Cancel'));
      await tester.pumpAndSettle();
      expect(preferences.navigation.blur, NavigationPreferences.defaults.blur);

      await tester.tap(find.text('Glass blur'));
      await tester.pumpAndSettle();
      tester.widget<Slider>(find.byType(Slider)).onChanged!(75);
      await tester.pump();
      await tester.tap(find.text('Apply'));
      await tester.pumpAndSettle();
      final restored = PreferencesController(channel: channel);
      await restored.load();
      expect(restored.navigation.blur, 75);
      expect(restored.navigation.disableAutoHide, isTrue);
      await tester.scrollUntilVisible(
        find.text('Reset to defaults'),
        200,
        scrollable: find.byType(Scrollable).first,
      );
      await tester.pumpAndSettle();
      final reset = find.widgetWithText(SettingsRow, 'Reset to defaults');
      await tester.ensureVisible(reset);
      await tester.pumpAndSettle();
      expect(reset.hitTestable(), findsOneWidget);
      await tester.tap(reset.hitTestable());
      await tester.pumpAndSettle();
      await restored.load();
      expect(restored.navigation.disableAutoHide, isFalse);
      expect(restored.navigation.blur, NavigationPreferences.defaults.blur);
    },
  );

  testWidgets(
    'Photos startup leaves Albums and Settings idle and reuses themes',
    (tester) async {
      final prefs = PreferencesController(channel: channel);
      await prefs.load();
      final gallery = FakeGallery();
      addTearDown(gallery.events.close);
      await tester.pumpWidget(
        NuviaApp(preferences: prefs, gallery: gallery, privacy: FakePrivacy()),
      );
      await tester.pumpAndSettle();
      await tester.pump(const Duration(milliseconds: 600));
      expect(gallery.pageCalls, 1);
      expect(gallery.albumCalls, 0);
      expect(find.text('Preferences'), findsNothing);
      final material = find.byType(MaterialApp);
      final oldTheme = tester.widget<MaterialApp>(material).theme;
      prefs.setGalleryColumns(4);
      await tester.pumpAndSettle();
      expect(
        identical(tester.widget<MaterialApp>(material).theme, oldTheme),
        isTrue,
      );
      prefs.setAccent(0x654321);
      await tester.pumpAndSettle();
      expect(
        identical(tester.widget<MaterialApp>(material).theme, oldTheme),
        isFalse,
      );
      await tester.tap(find.byKey(const ValueKey('dock-Albums')));
      await tester.pumpAndSettle();
      expect(gallery.albumCalls, 1);
      expect(gallery.pageCalls, 1);
    },
  );

  testWidgets(
    'launches the saved album tab and skips Settings in tab history',
    (tester) async {
      stored['startup'] = 'albums';
      final prefs = PreferencesController(channel: channel);
      await prefs.load();
      final gallery = FakeGallery();
      addTearDown(gallery.events.close);
      await tester.pumpWidget(
        NuviaApp(preferences: prefs, gallery: gallery, privacy: FakePrivacy()),
      );
      await tester.pumpAndSettle();
      expect(find.text('No albums yet'), findsOneWidget);
      expect(gallery.albumCalls, 1);
      expect(gallery.pageCalls, 0);
      final dock = find.byType(NuviaNavigationDock);
      await tester.tap(
        find.descendant(
          of: dock,
          matching: find.byKey(const ValueKey('dock-Photos')),
        ),
      );
      await tester.pumpAndSettle();
      await tester.tap(
        find.descendant(
          of: dock,
          matching: find.byKey(const ValueKey('dock-Albums')),
        ),
      );
      await tester.pumpAndSettle();
      await tester.tap(
        find.descendant(
          of: dock,
          matching: find.byKey(const ValueKey('dock-Settings')),
        ),
      );
      await tester.pumpAndSettle();
      expect(stored['lastTab'], 1);
    },
  );
}
