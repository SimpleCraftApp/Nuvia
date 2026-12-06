import 'package:nuvia/l10n/generated/app_localizations_en.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/media/gallery_client.dart';
import 'package:nuvia/screens/storage_widgets.dart';

void main() {
  testWidgets(
    'duplicate pages retain one video and send only selected copies',
    (tester) async {
      const channel = MethodChannel('com.simplecraft.nuvia/storage');
      final messenger =
          TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
      final actions = <Map>[];
      Map<String, Object?> item(int id, String name) => {
        'uri': 'content://media/external_primary/video/media/$id',
        'name': name,
        'size': 1048576,
        'folder': 'Movies/test/',
        'volume': 'external_primary',
        'video': true,
        'duration': 3500,
        'width': 1920,
        'height': 1080,
      };
      final keeper = item(11, 'Retained.mp4');
      final first = item(12, 'First copy.mp4');
      final second = item(13, 'Second copy.mp4');
      Map<String, Object?> page(Map<String, Object?> copy, int next) => {
        'groups': [
          [keeper, copy],
        ],
        'next': next,
        'more': next == 1,
        'copies': 2,
        'bytes': 2097152,
        'skipped': 0,
      };
      messenger.setMockMethodCallHandler(channel, (call) async {
        switch (call.method) {
          case 'binSupported':
          case 'originalAccess':
            return true;
          case 'scan':
            return page(first, 1);
          case 'duplicatePage':
            expect((call.arguments as Map)['after'], 1);
            return page(second, 2);
          case 'act':
            actions.add(call.arguments as Map);
            return false;
          default:
            return null;
        }
      });
      addTearDown(() => messenger.setMockMethodCallHandler(channel, null));
      await tester.pumpWidget(
        MaterialApp(
          home: Scaffold(
            body: Builder(
              builder:
                  (context) => TextButton(
                    onPressed: () => StorageTools.openDuplicates(context),
                    child: const Text('Open duplicates'),
                  ),
            ),
          ),
        ),
      );
      await tester.tap(find.text('Open duplicates'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Find duplicates'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Scan files'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Load more'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Match 1'));
      await tester.pumpAndSettle();
      expect(find.text('Retained.mp4'), findsOneWidget);
      expect(find.textContaining('1920 × 1080'), findsWidgets);
      expect(find.byType(CheckboxListTile), findsNWidgets(2));
      await tester.ensureVisible(find.text('First copy.mp4'));
      await tester.tap(find.text('First copy.mp4'));
      await tester.ensureVisible(find.text('Second copy.mp4'));
      await tester.tap(find.text('Second copy.mp4'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Move to Recycle Bin'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Move to bin'));
      await tester.pumpAndSettle();
      expect(actions.single['action'], 'duplicates');
      expect(actions.single['items'], [first, second]);
      expect(find.text('No changes made.'), findsOneWidget);
    },
  );

  test('removal copy names singular, multiple and mixed media accurately', () {
    expect(selectedMediaLabel(AppLocalizationsEn(), [false]), '1 photo');
    expect(selectedMediaLabel(AppLocalizationsEn(), [true]), '1 video');
    expect(selectedMediaLabel(AppLocalizationsEn(), [true, true]), '2 videos');
    expect(selectedMediaLabel(AppLocalizationsEn(), [true, false]), '2 items');
  });

  testWidgets(
    'recycle bin confirms permanent deletion and delegates restoration to Android',
    (tester) async {
      const channel = MethodChannel('com.simplecraft.nuvia/storage');
      final messenger =
          TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
      final thumbnails = <Map>[];
      const gallery = MethodChannel('com.simplecraft.nuvia/gallery');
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
