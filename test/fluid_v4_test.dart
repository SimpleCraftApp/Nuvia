import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/media/media_confirmation.dart';
import 'package:nuvia/screens/interface_settings.dart';
import 'package:nuvia/screens/navigation_settings.dart';
import 'package:nuvia/widgets/common.dart';
import 'package:nuvia/widgets/v4_picker.dart';

Widget host(Widget child) =>
    MaterialApp(home: Scaffold(body: Center(child: child)));

void main() {
  testWidgets('interface scale updates live from the anchored picker', (
    tester,
  ) async {
    final prefs = PreferencesController()..reduceMotion = true;
    addTearDown(prefs.dispose);
    await tester.pumpWidget(
      host(
        SettingsRow(
          title: 'Interface scale',
          icon: Icons.format_size,
          onOpen: (anchor) => chooseInterfaceScale(anchor, prefs),
        ),
      ),
    );
    await tester.tap(find.text('Interface scale'));
    await tester.pumpAndSettle();
    final slider = tester.widget<Slider>(find.byType(Slider));
    expect(slider.min, 85);
    expect(slider.max, 120);
    expect(slider.divisions, 7);
    slider.onChanged!(115);
    await tester.pumpAndSettle();
    expect(prefs.interfaceScale, 115);
    await tester.tap(find.text('Done'));
    await tester.pumpAndSettle();
    expect(find.byType(V4Picker), findsNothing);
  });

  testWidgets('nested Navigation Bar range cancel leaves its parent active', (
    tester,
  ) async {
    final prefs = PreferencesController()..reduceMotion = true;
    addTearDown(prefs.dispose);
    await tester.pumpWidget(
      host(
        SettingsRow(
          title: 'Edit navigation',
          icon: Icons.dashboard_outlined,
          onOpen:
              (anchor) => showV4Picker<void>(
                anchor: anchor,
                preferences: prefs,
                builder: (_) => NavigationSettings(prefs),
              ),
        ),
      ),
    );
    await tester.tap(find.text('Edit navigation'));
    await tester.pumpAndSettle();
    expect(find.text('Disable bottom bar auto hide'), findsOneWidget);
    final opacity = find.text('Glass opacity');
    await tester.ensureVisible(opacity);
    await tester.tap(opacity);
    await tester.pumpAndSettle();
    final slider = tester.widget<Slider>(find.byType(Slider));
    slider.onChanged!(67);
    await tester.pumpAndSettle();
    expect(prefs.navigation.opacity, 30);
    await tester.tap(find.text('Cancel'));
    await tester.pumpAndSettle();
    expect(find.text('Navigation Bar'), findsOneWidget);
    expect(find.byType(Slider), findsNothing);
    expect(prefs.navigation.opacity, 30);
  });

  testWidgets(
    'public confirmation distinguishes permanent deletion and cancellation',
    (tester) async {
      bool? result;
      await tester.pumpWidget(
        host(
          SettingsRow(
            title: 'Manage item',
            icon: Icons.delete_outline,
            onOpen: (anchor) async {
              result = await confirmPublicMedia(
                anchor,
                change: PublicMediaChange.delete,
                count: 1,
                expiry: 'Expires 30 Dec 2026',
                reduced: true,
              );
            },
          ),
        ),
      );
      await tester.tap(find.text('Manage item'));
      await tester.pumpAndSettle();
      expect(find.text('Delete permanently?'), findsOneWidget);
      expect(find.textContaining('cannot be restored'), findsOneWidget);
      expect(find.text('Expires 30 Dec 2026'), findsOneWidget);
      expect(result, isNull);
      await tester.tap(find.text('Cancel'));
      await tester.pumpAndSettle();
      expect(result, isFalse);
    },
  );
}
