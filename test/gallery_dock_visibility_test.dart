import 'package:flutter/material.dart';
import 'package:flutter/semantics.dart' show SemanticsNode;
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/navigation_preferences.dart';
import 'package:nuvia/widgets/gallery_dock_visibility.dart';

void main() {
  test('dock hysteresis ignores small reversals and restores at the start', () {
    final dock = GalleryDockVisibility();
    addTearDown(dock.dispose);
    void scroll(double delta, {bool top = false, bool scrollable = true}) =>
        dock.userScroll(delta, atStart: top, scrollable: scrollable);
    scroll(20);
    scroll(-1);
    scroll(21);
    expect(dock.value, isFalse);
    scroll(20);
    expect(dock.value, isTrue);
    scroll(-10);
    scroll(1);
    scroll(-9);
    expect(dock.value, isTrue);
    scroll(-11);
    expect(dock.value, isFalse);
    scroll(45);
    scroll(1, top: true);
    expect(dock.value, isFalse);
    scroll(45, scrollable: false);
    expect(dock.value, isFalse);
  });

  test('auto-hide setting round trips and old maps default to enabled', () {
    const defaults = NavigationPreferences.defaults;
    final old = defaults.toMap()..remove('disableAutoHide');
    expect(NavigationPreferences.fromMap(old).disableAutoHide, isFalse);
    final chosen = defaults
        .change('height', 113)
        .change('disableAutoHide', true);
    final restored = NavigationPreferences.fromMap(chosen.toMap());
    expect(restored.disableAutoHide, isTrue);
    expect(restored.height, 113);
    expect(defaults.disableAutoHide, isFalse);
  });

  testWidgets(
    'dock reverses from its current position and keeps layout fixed',
    (tester) async {
      final dock = GalleryDockVisibility();
      addTearDown(dock.dispose);
      final semantics = tester.ensureSemantics();
      var taps = 0;
      Future<void> mount({bool reduced = false, bool enabled = true}) =>
          tester.pumpWidget(
            MaterialApp(
              home: Scaffold(
                bottomNavigationBar: AdaptiveGalleryDock(
                  visibility: dock,
                  enabled: enabled,
                  reduced: reduced,
                  child: SizedBox(
                    height: 80,
                    child: TextButton(
                      onPressed: () => taps++,
                      child: const Text('Test dock destination'),
                    ),
                  ),
                ),
                body: const SizedBox.expand(key: ValueKey('gallery-viewport')),
              ),
            ),
          );
      final opacity = find.byKey(const ValueKey('adaptive-dock-opacity'));
      final viewport = find.byKey(const ValueKey('gallery-viewport'));
      final button = find.text('Test dock destination');
      await mount();
      final oldViewport = tester.getSize(viewport);
      final oldSpot = tester.getCenter(button);
      dock.userScroll(50, atStart: false, scrollable: true);
      await tester.pump();
      await tester.pump(const Duration(milliseconds: 35));
      final frame = tester.widget<Opacity>(opacity).opacity;
      expect(frame, inExclusiveRange(0.0, 1.0));
      dock.userScroll(-22, atStart: false, scrollable: true);
      await tester.pump();
      expect(tester.widget<Opacity>(opacity).opacity, closeTo(frame, .04));
      await tester.pumpAndSettle();
      expect(tester.widget<Opacity>(opacity).opacity, 1);
      dock.userScroll(50, atStart: false, scrollable: true);
      await tester.pumpAndSettle();
      expect(tester.widget<Opacity>(opacity).opacity, 0);
      bool hasDestination(SemanticsNode node) {
        if (node.label.contains('Test dock destination')) return true;
        var found = false;
        node.visitChildren((child) {
          found = hasDestination(child);
          return !found;
        });
        return found;
      }

      final root =
          tester
              .binding
              .renderViews
              .single
              .owner!
              .semanticsOwner!
              .rootSemanticsNode!;
      expect(hasDestination(root), isFalse);
      await tester.tapAt(oldSpot);
      expect(taps, 0);
      expect(tester.getSize(viewport), oldViewport);
      await mount(enabled: false);
      expect(tester.widget<Opacity>(opacity).opacity, 1);
      await tester.tap(button);
      expect(taps, 1);
      dock.show();
      await mount(reduced: true);
      dock.userScroll(50, atStart: false, scrollable: true);
      await tester.pump();
      expect(tester.widget<Opacity>(opacity).opacity, 0);
      semantics.dispose();
    },
  );

  testWidgets('only actual drags drive dock visibility', (tester) async {
    final dock = GalleryDockVisibility();
    final scroll = ScrollController();
    addTearDown(dock.dispose);
    addTearDown(scroll.dispose);
    await tester.pumpWidget(
      MaterialApp(
        home: Scaffold(
          body: GalleryDockScrollRegion(
            visibility: dock,
            enabled: () => true,
            child: ListView.builder(
              controller: scroll,
              itemExtent: 60,
              itemCount: 60,
              itemBuilder: (_, index) => Text('Item $index'),
            ),
          ),
        ),
      ),
    );
    scroll.jumpTo(200);
    await tester.pumpAndSettle();
    expect(dock.value, isFalse);
    await tester.drag(find.byType(ListView), const Offset(0, -150));
    await tester.pumpAndSettle();
    expect(dock.value, isTrue);
    await tester.drag(find.byType(ListView), const Offset(0, 75));
    await tester.pumpAndSettle();
    expect(dock.value, isFalse);
  });
}
