import 'dart:io';
import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/interface_preferences.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/app/theme.dart';
import 'package:nuvia/l10n/localization.dart';
import 'package:nuvia/screens/gallery_preferences_section.dart';
import 'package:nuvia/screens/language_settings.dart';
import 'package:nuvia/widgets/v4_picker.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel('stage8c-test-preferences');
  final messenger =
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
  tearDown(() => messenger.setMockMethodCallHandler(channel, null));

  const previewFont = String.fromEnvironment('NUVIA_PREVIEW_LOCALE_FONT');
  if (previewFont.isNotEmpty) {
    testWidgets('capture localized Settings and confirmation previews', (
      tester,
    ) async {
      tester.view.physicalSize = const Size(390, 844);
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.resetPhysicalSize);
      addTearDown(tester.view.resetDevicePixelRatio);
      await tester.runAsync(() async {
        final fonts = {
          NuviaTokens.fontFamily: 'assets/fonts/Manrope.ttf',
          'sans-serif': previewFont,
          'MaterialIcons':
              'build/unit_test_assets/fonts/MaterialIcons-Regular.otf',
          'preview-ar': 'C:/Windows/Fonts/tahoma.ttf',
          'preview-ja': 'C:/Windows/Fonts/YuGothR.ttc',
          'preview-ko': 'C:/Windows/Fonts/malgun.ttf',
          'preview-zh-Hans': 'C:/Windows/Fonts/msyh.ttc',
          'preview-zh-Hant': 'C:/Windows/Fonts/msjh.ttc',
        };
        for (final entry in fonts.entries) {
          if (!File(entry.value).existsSync()) continue;
          final data = File(entry.value).readAsBytesSync();
          final loader = FontLoader(entry.key)
            ..addFont(Future.value(ByteData.sublistView(data)));
          await loader.load();
        }
      });
      final preferences = PreferencesController(channel: channel)
        ..reduceMotion = true;
      addTearDown(preferences.dispose);
      final boundary = GlobalKey();
      Future<void> capture(String name) async {
        final view =
            boundary.currentContext!.findRenderObject()
                as RenderRepaintBoundary;
        await tester.runAsync(() async {
          final image = await view.toImage(pixelRatio: 2);
          try {
            final data = await image.toByteData(format: ui.ImageByteFormat.png);
            final output = Directory('build/locale-previews')
              ..createSync(recursive: true);
            File.fromUri(
              output.uri.resolve('$name.png'),
            ).writeAsBytesSync(data!.buffer.asUint8List());
          } finally {
            image.dispose();
          }
        });
      }

      for (final locale in nuviaSupportedLocales) {
        final tag = locale.toLanguageTag();
        final text = lookupAppLocalizations(locale);
        final theme = NuviaTheme.build(Brightness.dark);
        final previewTheme = theme.copyWith(
          textTheme: theme.textTheme.apply(
            fontFamilyFallback: ['preview-$tag', 'sans-serif'],
          ),
        );
        preferences.language = tag;
        await tester.pumpWidget(
          RepaintBoundary(
            key: boundary,
            child: MaterialApp(
              key: ValueKey(tag),
              debugShowCheckedModeBanner: false,
              theme: previewTheme,
              locale: locale,
              localizationsDelegates: AppLocalizations.localizationsDelegates,
              supportedLocales: AppLocalizations.supportedLocales,
              home: Scaffold(
                body: SafeArea(
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.all(16),
                    child: GeneralPreferencesSection(preferences: preferences),
                  ),
                ),
              ),
            ),
          ),
        );
        await tester.pumpAndSettle();
        await capture('settings-$tag');
        await tester.ensureVisible(find.text(text.language));
        await tester.tap(find.text(text.language));
        await tester.pumpAndSettle();
        await capture('language-picker-$tag');
        await tester.pumpWidget(
          RepaintBoundary(
            key: boundary,
            child: MaterialApp(
              key: ValueKey('confirmation-$tag'),
              debugShowCheckedModeBanner: false,
              theme: previewTheme,
              locale: locale,
              supportedLocales: AppLocalizations.supportedLocales,
              localizationsDelegates: AppLocalizations.localizationsDelegates,
              home: Scaffold(
                body: Center(
                  child: AlertDialog(
                    title: Text(text.confirmDeletePermanently),
                    content: Text(text.deleteMediaDescription(2)),
                    actions: [
                      TextButton(onPressed: () {}, child: Text(text.cancel)),
                      TextButton(
                        onPressed: () {},
                        child: Text(text.deletePermanently),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        );
        await tester.pumpAndSettle();
        await capture('permanent-deletion-copy-$tag');
      }
    });
  }

  testWidgets('translated Settings fit all interface scale values', (
    tester,
  ) async {
    tester.view.physicalSize = const Size(360, 780);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    final prefs = PreferencesController(channel: channel)..reduceMotion = true;
    addTearDown(prefs.dispose);
    const locales = [Locale('ar'), Locale('de'), Locale('ru')];
    const fonts = InterfaceFont.values;
    for (var scale = 85; scale <= 120; scale += 5) {
      final index = (scale - 85) ~/ 5;
      final locale = locales[index % locales.length];
      prefs.language = locale.toLanguageTag();
      prefs.interfaceScale = scale;
      final brightness = index % 3 == 0 ? Brightness.light : Brightness.dark;
      await tester.pumpWidget(
        MaterialApp(
          key: ValueKey(scale),
          locale: locale,
          supportedLocales: AppLocalizations.supportedLocales,
          localizationsDelegates: AppLocalizations.localizationsDelegates,
          theme: NuviaTheme.build(
            brightness,
            amoled: index % 3 == 2,
            scale: scale / 100,
            font: fonts[index % fonts.length],
          ),
          builder:
              (context, child) => MediaQuery(
                data: MediaQuery.of(
                  context,
                ).copyWith(textScaler: TextScaler.linear(1.5)),
                child: child!,
              ),
          home: Scaffold(
            body: SingleChildScrollView(
              child: GeneralPreferencesSection(preferences: prefs),
            ),
          ),
        ),
      );
      await tester.pumpAndSettle();
      expect(
        tester.takeException(),
        isNull,
        reason: 'Scale $scale for $locale',
      );
    }
  });

  test('Russian uses distinct few and many forms', () {
    final text = lookupAppLocalizations(const Locale('ru'));
    expect(text.itemCount(1), '1 элемент');
    expect(text.itemCount(2), '2 элемента');
    expect(text.itemCount(5), '5 элементов');
    expect(text.itemCount(21), '21 элемент');
  });

  test('Flutter exposes exactly the 16 published catalog locales', () {
    expect(
      nuviaSupportedLocales.map((locale) => locale.toLanguageTag()).toSet(),
      {
        'en',
        'hi',
        'es',
        'pt-BR',
        'fr',
        'it',
        'de',
        'ru',
        'bn',
        'ta',
        'id',
        'ja',
        'ko',
        'zh-Hans',
        'zh-Hant',
        'ar',
      },
    );
  });

  testWidgets(
    'Arabic Settings and the anchored picker inherit RTL at large text',
    (tester) async {
      final prefs =
          PreferencesController(channel: channel)
            ..language = 'ar'
            ..reduceMotion = true;
      addTearDown(prefs.dispose);
      final text = lookupAppLocalizations(const Locale('ar'));
      await tester.pumpWidget(
        MaterialApp(
          locale: const Locale('ar'),
          supportedLocales: AppLocalizations.supportedLocales,
          localizationsDelegates: AppLocalizations.localizationsDelegates,
          builder:
              (context, child) => MediaQuery(
                data: MediaQuery.of(
                  context,
                ).copyWith(textScaler: TextScaler.linear(1.5)),
                child: child!,
              ),
          home: Scaffold(
            body: SingleChildScrollView(
              child: GeneralPreferencesSection(preferences: prefs),
            ),
          ),
        ),
      );
      final row = find.text(text.language);
      expect(Directionality.of(tester.element(row)), TextDirection.rtl);
      await tester.ensureVisible(row);
      await tester.tap(row);
      await tester.pumpAndSettle();
      expect(find.byType(V4Picker), findsOneWidget);
      final field = find.byType(TextField);
      expect(Directionality.of(tester.element(field)), TextDirection.rtl);
      await tester.enterText(field, 'Traditional Chinese');
      await tester.pumpAndSettle();
      expect(find.text('繁體中文'), findsOneWidget);
      expect(find.text('简体中文'), findsNothing);
      await tester.binding.handlePopRoute();
      await tester.pumpAndSettle();
      expect(find.byType(V4Picker), findsNothing);
      expect(prefs.language, 'ar');
      expect(tester.takeException(), isNull);
    },
  );

  test('regional and script fallbacks match the Android locale policy', () {
    const available = [
      Locale('en'),
      Locale('hi'),
      Locale('id'),
      Locale('pt', 'BR'),
      Locale.fromSubtags(languageCode: 'zh', scriptCode: 'Hans'),
      Locale.fromSubtags(languageCode: 'zh', scriptCode: 'Hant'),
    ];
    final samples = {
      Locale('zh', 'CN'): 'zh-Hans',
      Locale('zh', 'SG'): 'zh-Hans',
      Locale('zh', 'TW'): 'zh-Hant',
      Locale('zh', 'HK'): 'zh-Hant',
      Locale('zh', 'MO'): 'zh-Hant',
      Locale.fromSubtags(
            languageCode: 'zh',
            scriptCode: 'Hant',
            countryCode: 'CN',
          ):
          'zh-Hant',
      Locale('pt', 'PT'): 'pt-BR',
      Locale('id', 'ID'): 'id',
      Locale('hi', 'IN'): 'hi',
    };
    for (final entry in samples.entries) {
      expect(
        resolveNuviaLocale([entry.key], available).toLanguageTag(),
        entry.value,
      );
    }
    expect(
      resolveNuviaLocale([const Locale('fr'), const Locale('hi')], available),
      const Locale('hi'),
    );
    expect(
      resolveNuviaLocale([const Locale('ar')], available),
      const Locale('en'),
    );
  });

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
      if (call.method == 'languagePreference') {
        return saves.lastOrNull ?? 'system';
      }
      return null;
    });
    await tester.pumpWidget(
      ListenableBuilder(
        listenable: preferences,
        builder:
            (context, _) => MaterialApp(
              locale: nuviaLocale(preferences.language),
              localizationsDelegates: AppLocalizations.localizationsDelegates,
              supportedLocales: AppLocalizations.supportedLocales,
              home: Scaffold(
                body: LanguagePreference(preferences: preferences),
              ),
            ),
      ),
    );
    await tester.tap(find.text('Language'));
    await tester.pumpAndSettle();
    final search = find.byType(TextField);
    await tester.enterText(search, 'not-a-language');
    await tester.pumpAndSettle();
    expect(find.text('No matching languages'), findsOneWidget);
    await tester.enterText(search, 'hi');
    await tester.pumpAndSettle();
    await tester.tap(find.text('हिन्दी'));
    await tester.pumpAndSettle();
    expect(find.byType(V4Picker), findsNothing);
    expect(saves, ['hi']);
    expect(preferences.language, 'hi');
    expect(find.text('भाषा'), findsOneWidget);
    final localized = tester.element(find.byType(LanguagePreference)).l10n;
    expect(
      localized.deleteMediaDescription(1),
      isNot(localized.deleteMediaDescription(2)),
    );
    expect(localized.deleteMediaDescription(2), contains('रीसायकल बिन'));
    final restarted = PreferencesController(channel: channel);
    addTearDown(restarted.dispose);
    await restarted.refreshLanguage();
    expect(restarted.language, 'hi');
  });
}
