import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/l10n/localization.dart';
import 'package:nuvia/screens/nuvia_pro.dart';
import 'package:nuvia/widgets/common.dart';

void main() {
  testWidgets('Settings Pro badge has separate focus and a scrollable page', (
    tester,
  ) async {
    final semantics = tester.ensureSemantics();

    tester.view.devicePixelRatio = 1;
    tester.view.physicalSize = const Size(320, 650);
    addTearDown(tester.view.resetDevicePixelRatio);
    addTearDown(tester.view.resetPhysicalSize);
    await tester.pumpWidget(
      MaterialApp(
        localizationsDelegates: AppLocalizations.localizationsDelegates,
        supportedLocales: nuviaSupportedLocales,
        locale: const Locale('en'),
        builder:
            (context, child) => MediaQuery(
              data: MediaQuery.of(
                context,
              ).copyWith(textScaler: TextScaler.linear(2)),
              child: child!,
            ),
        home: const Scaffold(
          body: ScreenHeader(title: 'Settings', actions: [ProBadge()]),
        ),
      ),
    );
    expect(find.bySemanticsLabel('Settings'), findsOneWidget);
    expect(find.bySemanticsLabel('Support Nuvia'), findsOneWidget);
    await tester.tap(find.bySemanticsLabel('Support Nuvia'));
    await tester.pumpAndSettle();
    expect(
      find.text('A better gallery, together.', findRichText: true),
      findsOneWidget,
    );
    await tester.scrollUntilVisible(
      find.widgetWithText(FilledButton, 'Support Nuvia'),
      220,
    );
    expect(
      tester.widget<FilledButton>(find.byType(FilledButton)).onPressed,
      isNull,
    );
    expect(tester.takeException(), isNull);
    semantics.dispose();
  });
}
