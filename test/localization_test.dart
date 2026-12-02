import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/l10n/localization.dart';
import 'package:nuvia/screens/language_settings.dart';
import 'package:nuvia/widgets/v4_picker.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel('stage8c-test-preferences');
  final messenger =
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
  tearDown(() => messenger.setMockMethodCallHandler(channel, null));

  test(
    'external preference changes sync and unsupported tags are ignored',
    () async {
      final preferences = PreferencesController(channel: channel);
      addTearDown(preferences.dispose);
      var tag = 'en';
      var saves = 0;
      messenger.setMockMethodCallHandler(channel, (call) async {
        if (call.method == 'languagePreference') return tag;
        if (call.method == 'savePreference') saves++;
        return null;
      });
      await preferences.refreshLanguage();
      expect(preferences.language, 'en');
      await preferences.setLanguage('not-a-shipped-locale');
      expect(saves, 0);
      tag = 'system';
      await preferences.refreshLanguage();
      expect(preferences.language, 'system');
    },
  );

  testWidgets('the anchored picker searches and persists after closing', (
    tester,
  ) async {
    final preferences = PreferencesController(channel: channel)
      ..reduceMotion = true;
    addTearDown(preferences.dispose);
    final saves = <String>[];
    messenger.setMockMethodCallHandler(channel, (call) async {
      if (call.method == 'savePreference') {
        saves.add((call.arguments as Map)['value'] as String);
      }
      return null;
    });
    await tester.pumpWidget(
      MaterialApp(
        localizationsDelegates: AppLocalizations.localizationsDelegates,
        supportedLocales: AppLocalizations.supportedLocales,
        home: Scaffold(body: LanguagePreference(preferences: preferences)),
      ),
    );
    await tester.tap(find.text('Language'));
    await tester.pumpAndSettle();
    final search = find.byType(TextField);
    await tester.enterText(search, 'not-a-language');
    await tester.pumpAndSettle();
    expect(find.text('No matching languages'), findsOneWidget);
    await tester.enterText(search, 'english');
    await tester.pumpAndSettle();
    await tester.tap(find.text('English'));
    await tester.pumpAndSettle();
    expect(find.byType(V4Picker), findsNothing);
    expect(saves, ['en']);
    expect(preferences.language, 'en');
  });
}
