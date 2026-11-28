import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/screens/storage_widgets.dart';

void main() {
  testWidgets('recycle bin sends only confirmed restoration of selected rows', (
    tester,
  ) async {
    const channel = MethodChannel('com.aylinlabs.nuvia/storage');
    final messenger =
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
    final actions = <Map>[];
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
      if (call.method == 'act') {
        actions.add(call.arguments as Map);
        return false;
      }
      return null;
    });
    addTearDown(() => messenger.setMockMethodCallHandler(channel, null));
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
    await tester.tap(find.text('Disposable.jpg'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Delete permanently'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Cancel'));
    await tester.pumpAndSettle();
    expect(actions, isEmpty);
    await tester.tap(find.text('Restore'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Continue'));
    await tester.pumpAndSettle();
    expect(actions.single['action'], 'restore');
    expect(actions.single['items'], [item]);
    expect(find.text('Cancelled.'), findsOneWidget);
  });
}
