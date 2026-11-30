import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/interface_preferences.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/app/theme.dart';
import 'package:nuvia/screens/interface_settings.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  final messenger =
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
  const channel = MethodChannel('interface-preferences-test');
  late Map<String, Object?> stored;

  setUp(() {
    stored = {};
    messenger.setMockMethodCallHandler(channel, (call) async {
      switch (call.method) {
        case 'loadPreferences':
          return stored;
        case 'savePreference':
          final map = call.arguments as Map;
          stored[map['key'] as String] = map['value'];
        case 'resetGalleryPreferences':
          stored.clear();
      }
      return null;
    });
  });
  tearDown(() => messenger.setMockMethodCallHandler(channel, null));

  test(
    'interface options persist, reject invalid entries and reset independently',
    () async {
      final first = PreferencesController(channel: channel);
      await first.load();
      await first.setInterfaceFont(InterfaceFont.googleSans);
      await first.setInterfaceScale(120);
      final reopened = PreferencesController(channel: channel);
      await reopened.load();
      expect(reopened.interfaceFont, InterfaceFont.googleSans);
      expect(reopened.interfaceScale, 120);
      expect(reopened.galleryColumns, 3);
      await reopened.resetGalleryPreferences();
      expect(reopened.interfaceFont, InterfaceFont.manrope);
      expect(reopened.interfaceScale, 100);
      stored.addAll({'interfaceFont': 'Linotte', 'interfaceScale': 121});
      await reopened.load();
      expect(reopened.interfaceFont, InterfaceFont.manrope);
      expect(reopened.interfaceScale, 100);
      expect(
        NuviaTheme.build(
          Brightness.dark,
          font: InterfaceFont.system,
        ).textTheme.titleLarge?.fontFamily,
        'sans-serif',
      );
    },
  );

  for (final appearance in [
    Appearance.light,
    Appearance.dark,
    Appearance.amoled,
  ]) {
    testWidgets(
      'small large-text preview permits font and scale changes in $appearance',
      (tester) async {
        tester.view.physicalSize = const Size(320, 660);
        tester.view.devicePixelRatio = 1;
        addTearDown(tester.view.resetPhysicalSize);
        addTearDown(tester.view.resetDevicePixelRatio);
        final prefs = PreferencesController(channel: channel)
          ..appearance = appearance;
        await tester.pumpWidget(
          MaterialApp(
            theme: NuviaTheme.build(
              appearance == Appearance.light
                  ? Brightness.light
                  : Brightness.dark,
              amoled: appearance == Appearance.amoled,
            ),
            builder:
                (context, child) => MediaQuery(
                  data: MediaQuery.of(
                    context,
                  ).copyWith(textScaler: const TextScaler.linear(1.6)),
                  child: child!,
                ),
            home: Scaffold(
              body: Builder(
                builder:
                    (context) => Column(
                      children: [
                        TextButton(
                          onPressed: () => chooseInterfaceFont(context, prefs),
                          child: const Text('Font'),
                        ),
                        TextButton(
                          onPressed: () => chooseInterfaceScale(context, prefs),
                          child: const Text('Scale'),
                        ),
                      ],
                    ),
              ),
            ),
          ),
        );
        await tester.tap(find.text('Font'));
        await tester.pumpAndSettle();
        await tester.tap(find.text('Google Sans'));
        await tester.pumpAndSettle();
        await tester.ensureVisible(find.text('Apply'));
        await tester.tap(find.text('Apply'));
        await tester.pumpAndSettle();
        expect(prefs.interfaceFont, InterfaceFont.googleSans);

        await tester.tap(find.text('Scale'));
        await tester.pumpAndSettle();
        tester.widget<Slider>(find.byType(Slider)).onChanged!(120);
        await tester.pumpAndSettle();
        await tester.ensureVisible(find.text('Apply'));
        await tester.tap(find.text('Apply'));
        await tester.pumpAndSettle();
        expect(prefs.interfaceScale, 120);
        expect(tester.takeException(), isNull);
      },
    );
  }
}
