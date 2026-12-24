import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/media/gallery_timeline_navigation.dart';

void main() {
  testWidgets('fast scroll reports date only while dragging in date groups', (
    tester,
  ) async {
    final controller = ScrollController();
    final date = DateTime(2026, 11);
    final current = ValueNotifier<DateTime?>(date);
    addTearDown(controller.dispose);
    addTearDown(current.dispose);

    Future<void> layout(bool showDates) async {
      await tester.pumpWidget(
        MaterialApp(
          home: Scaffold(
            body: GalleryTimelineNavigation(
              controller: controller,
              current: current,
              months: [date, DateTime(2025, 8)],
              enabled: true,
              showDates: showDates,
              revision: showDates,
              reducedMotion: true,
              onJump: (_) {},
              child: ListView.builder(
                controller: controller,
                itemCount: 100,
                itemExtent: 60,
                itemBuilder: (_, index) => ListTile(title: Text('Item $index')),
              ),
            ),
          ),
        ),
      );
      await tester.pumpAndSettle();
    }

    await layout(true);
    final handle = find.byTooltip('Jump to date');
    expect(tester.getSize(handle), const Size(48, 48));
    expect(
      tester.getRect(find.byType(Scaffold)).right -
          tester.getRect(handle).right,
      4,
    );
    expect(find.text('November 2026'), findsNothing);
    final drag = await tester.startGesture(tester.getCenter(handle));
    await drag.moveBy(const Offset(0, 36));
    await drag.moveBy(const Offset(0, 140));
    await tester.pumpAndSettle();
    expect(find.text('November 2026'), findsOneWidget);
    expect(controller.offset, greaterThan(0));

    await layout(false);
    expect(find.text('November 2026'), findsNothing);
    await drag.cancel();
    await tester.pumpAndSettle();

    final secondDrag = await tester.startGesture(tester.getCenter(handle));
    await secondDrag.moveBy(const Offset(0, 36));
    await secondDrag.moveBy(const Offset(0, 120));
    await tester.pumpAndSettle();
    expect(find.textContaining(RegExp(r'^[0-9]+%$')), findsOneWidget);
    expect(find.text('November 2026'), findsNothing);
    await secondDrag.cancel();
    await tester.pumpAndSettle();
    expect(find.textContaining(RegExp(r'^[0-9]+%$')), findsNothing);
  });
}
