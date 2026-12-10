import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/widgets/selection_bar.dart';

void main() {
  Future<void> mount(
    WidgetTester tester, {
    required double width,
    double scale = 1,
    required VoidCallback remove,
  }) => tester.pumpWidget(
    MaterialApp(
      home: Builder(
        builder:
            (context) => MediaQuery(
              data: MediaQuery.of(
                context,
              ).copyWith(textScaler: TextScaler.linear(scale)),
              child: Scaffold(
                body: Align(
                  alignment: Alignment.topCenter,
                  child: SizedBox(
                    width: width,
                    child: GallerySelectionBar(
                      label: '12 selected',
                      busy: false,
                      onClose: () {},
                      onShare: () {},
                      onDelete: remove,
                      onOrganize: () {},
                    ),
                  ),
                ),
              ),
            ),
      ),
    ),
  );

  testWidgets('phone-width selection separates share and delete by 18 dp', (
    tester,
  ) async {
    await mount(tester, width: 390, remove: () {});
    final close = tester.getRect(find.byTooltip('Clear selection'));
    final share = tester.getRect(find.byTooltip('Share selected'));
    final delete = tester.getRect(find.byTooltip('Remove selected media'));
    final more = tester.getRect(find.byTooltip('Organize selection'));
    for (final target in [close, share, delete, more]) {
      expect(target.size, const Size(48, 48));
    }
    expect(delete.left - share.right, 18);
    expect(more.left - delete.right, 8);
    expect(find.text('12 selected'), findsOneWidget);
  });

  testWidgets('compact large-text selection keeps actions in the overflow', (
    tester,
  ) async {
    var deleted = false;
    await mount(tester, width: 304, scale: 2, remove: () => deleted = true);
    expect(find.text('12 selected'), findsOneWidget);
    expect(find.byTooltip('Share selected'), findsNothing);
    final more = find.byTooltip('Selection actions');
    expect(tester.getSize(more), const Size(48, 48));
    await tester.tap(more);
    await tester.pumpAndSettle();
    expect(find.text('Share selected'), findsOneWidget);
    await tester.tap(find.text('Remove selected media'));
    await tester.pumpAndSettle();
    expect(deleted, isTrue);
    expect(tester.takeException(), isNull);
  });
}
