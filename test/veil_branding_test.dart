import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/theme.dart';
import 'package:nuvia/widgets/nuvia_wordmark.dart';

void main() {
  for (final (name, brightness, amoled) in [
    ('Light', Brightness.light, false),
    ('Dark', Brightness.dark, false),
    ('AMOLED', Brightness.dark, true),
  ]) {
    testWidgets('Home Veil uses the approved foreground in $name', (
      tester,
    ) async {
      final key = GlobalKey();
      await tester.pumpWidget(
        MaterialApp(
          theme: NuviaTheme.build(brightness, amoled: amoled),
          home: Scaffold(
            body: Align(
              alignment: Alignment.topLeft,
              child: RepaintBoundary(
                key: key,
                child: NuviaWordmark(
                  animate: true,
                  reduced: true,
                  onStarted: () {},
                ),
              ),
            ),
          ),
        ),
      );
      final boundary =
          key.currentContext!.findRenderObject()! as RenderRepaintBoundary;
      expect(boundary.size, const Size(132, 43));
      final colors = await tester.runAsync(() async {
        final image = await boundary.toImage(pixelRatio: 2);
        try {
          final pixels =
              (await image.toByteData(format: ui.ImageByteFormat.rawRgba))!;
          return List.generate(
            pixels.lengthInBytes ~/ 4,
            (index) => pixels.getUint32(index * 4),
          ).toSet();
        } finally {
          image.dispose();
        }
      });
      final dark = brightness == Brightness.dark;
      expect(
        colors,
        containsAll(dark ? [0xc7f1dfff, 0x82ceaeff] : [0x153e34ff, 0x286653ff]),
      );
      expect(
        colors,
        contains(0),
      ); // No launcher tile behind the standalone mark.
    });
  }
}
