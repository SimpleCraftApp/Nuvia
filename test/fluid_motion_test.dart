import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/fluid_motion.dart';

void main() {
  test('positions a bubble within safe bounds above a lower control', () {
    const safe = Rect.fromLTRB(12, 26, 380, 740);
    const anchor = Rect.fromLTWH(324, 618, 48, 48);
    final origin = fluidPanelPosition(
      safe,
      const Size(240, 180),
      anchor,
      FluidPanelKind.bubble,
      false,
    );
    expect(origin, const Offset(132, 430));
    expect(safe.contains(origin), isTrue);
  });

  for (final reduced in [false, true]) {
    testWidgets(
      'opening and dismissing retains its origin when reduced=$reduced',
      (tester) async {
        await tester.pumpWidget(
          MaterialApp(
            home: Scaffold(
              body: Builder(
                builder:
                    (context) => Center(
                      child: FilledButton(
                        onPressed:
                            () => NuviaFluidMotion.show<void>(
                              context: context,
                              anchor: context,
                              reduced: reduced,
                              builder:
                                  (context) => const SizedBox(
                                    height: 140,
                                    child: Text('Contextual controls'),
                                  ),
                            ),
                        child: const Text('Open controls'),
                      ),
                    ),
              ),
            ),
          ),
        );
        final anchor = find.text('Open controls');
        final before = tester.getCenter(anchor);
        await tester.tap(anchor);
        await tester.pump();
        if (!reduced) await tester.pump(const Duration(milliseconds: 75));
        await tester.binding.handlePopRoute();
        await tester.pumpAndSettle();
        expect(find.text('Contextual controls'), findsNothing);
        expect(tester.getCenter(anchor), before);
        await tester.tap(anchor);
        await tester.pumpAndSettle();
        expect(find.text('Contextual controls'), findsOneWidget);
        await tester.tapAt(const Offset(4, 4));
        await tester.pumpAndSettle();
        expect(find.text('Contextual controls'), findsNothing);
        expect(tester.takeException(), isNull);
      },
    );
  }
}
