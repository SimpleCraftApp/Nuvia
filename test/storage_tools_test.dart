import 'package:nuvia/l10n/generated/app_localizations_en.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/media/gallery_client.dart';
import 'package:nuvia/screens/storage_widgets.dart';

void main() {
  test('removal copy names singular, multiple and mixed media accurately', () {
    expect(selectedMediaLabel(AppLocalizationsEn(), [false]), '1 photo');
    expect(selectedMediaLabel(AppLocalizationsEn(), [true]), '1 video');
    expect(selectedMediaLabel(AppLocalizationsEn(), [true, true]), '2 videos');
    expect(selectedMediaLabel(AppLocalizationsEn(), [true, false]), '2 items');
  });

  testWidgets(
    'recycle bin confirms permanent deletion and delegates restoration to Android',
    (tester) async {
      const channel = MethodChannel('com.aylinlabs.nuvia/storage');
      final messenger =
          TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
      final thumbnails = <Map>[];
      const gallery = MethodChannel('com.aylinlabs.nuvia/gallery');
      final actions = <Map>[];
      final opens = <Map>[];
      const item = {
        'uri': 'content://media/external_primary/images/media/12',
        'name': 'Disposable.jpg',
        'size': 1024,
        'folder': 'Pictures/test/',
        'volume': 'external_primary',
      };
      messenger.setMockMethodCallHandler(channel, (call) async {
        if (call.method == 'binSupported') return true;
        if (call.method == 'list') return [item];
        if (call.method == 'openBinItem') opens.add(call.arguments as Map);
        if (call.method == 'binSelection') return [item];
        if (call.method == 'act') {
          actions.add(call.arguments as Map);
          return false;
        }
        return null;
      });
      messenger.setMockMethodCallHandler(gallery, (call) async {
        if (call.method == 'thumbnail') thumbnails.add(call.arguments as Map);
        return null;
      });
      addTearDown(() {
        messenger.setMockMethodCallHandler(channel, null);
        messenger.setMockMethodCallHandler(gallery, null);
      });
      await tester.pumpWidget(
        MaterialApp(
          home: Scaffold(
            body: Builder(
              builder:
                  (context) => TextButton(
                    onPressed: () => StorageTools.openBin(context),
                    child: const Text('Open bin'),
                  ),
            ),
          ),
        ),
      );
      await tester.tap(find.text('Open bin'));
      await tester.pumpAndSettle();
      await tester.tap(
        find.bySemanticsLabel('Disposable.jpg, Expiry unavailable'),
      );
      await tester.pumpAndSettle();
      expect(thumbnails.first['uri'], item['uri']);
      expect(find.byIcon(Icons.image_outlined), findsOneWidget);
      expect(opens.single['item'], item);
      expect(opens.single['window'], [item]);
      await tester.longPress(
        find.bySemanticsLabel('Disposable.jpg, Expiry unavailable'),
      );
      await tester.pumpAndSettle();
      await tester.tap(find.text('Select all'));
      await tester.pumpAndSettle();
      expect(find.text('1 selected'), findsOneWidget);
      await tester.tap(find.byTooltip('Delete permanently'));
      await tester.pumpAndSettle();
      expect(find.text('Delete permanently?'), findsOneWidget);
      expect(
        find.text(
          'This item will be permanently deleted and cannot be restored from the Recycle Bin.',
        ),
        findsOneWidget,
      );
      await tester.tap(find.text('Cancel'));
      await tester.pumpAndSettle();
      expect(actions, isEmpty);
      await tester.tap(find.text('Restore'));
      await tester.pumpAndSettle();
      expect(actions.single['action'], 'restore');
      expect(actions.single['items'], [item]);
      expect(find.text('No changes made.'), findsOneWidget);
      expect(find.text('1 selected'), findsOneWidget);
    },
  );
}
