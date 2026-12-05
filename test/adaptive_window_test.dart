import 'dart:ui' show DisplayFeature, DisplayFeatureState, DisplayFeatureType;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/adaptive_window.dart';
import 'package:nuvia/app/app.dart';
import 'package:nuvia/app/fluid_motion.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/media/gallery_layout.dart';
import 'package:nuvia/widgets/v4_picker.dart';

import 'widget_test.dart' show FakeGallery, FakePrivacy, media;

void main() {
  test(
    'effective density uses pane width and keeps the compact preference',
    () {
      expect(
        [
          350.0,
          1080.0,
          140.0,
          350.0,
        ].map((width) => effectiveGalleryColumns(width, 3)),
        [3, 7, 1, 3],
      );
      expect(pinchGalleryPreference(1080, 3, 1), 4);
      expect(pinchGalleryPreference(140, 3, 1), 3);
      expect(effectiveGalleryColumns(1400, 5), 9);
    },
  );

  test('separating hinge and tabletop fold choose one usable pane', () {
    const media = MediaQueryData(
      size: Size(1000, 1000),
      displayFeatures: [
        DisplayFeature(
          bounds: Rect.fromLTRB(490, 0, 510, 1000),
          type: DisplayFeatureType.hinge,
          state: DisplayFeatureState.unknown,
        ),
      ],
    );
    expect(
      NuviaDisplayRegion.usablePane(media, TextDirection.rtl),
      const Rect.fromLTRB(510, 0, 1000, 1000),
    );
    expect(
      NuviaDisplayRegion.usablePane(
        media.copyWith(
          displayFeatures: const [
            DisplayFeature(
              bounds: Rect.fromLTRB(0, 350, 1000, 350),
              type: DisplayFeatureType.fold,
              state: DisplayFeatureState.postureHalfOpened,
            ),
          ],
        ),
        TextDirection.ltr,
      ),
      const Rect.fromLTRB(0, 350, 1000, 1000),
    );
  });

  testWidgets('an open Fluid route stays mounted in the new hinge pane', (
    tester,
  ) async {
    await tester.binding.setSurfaceSize(const Size(1000, 1000));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    final window = ValueNotifier<List<DisplayFeature>>([]);
    addTearDown(window.dispose);
    const anchorKey = ValueKey('anchor');
    const fieldKey = ValueKey('field');
    await tester.pumpWidget(
      MaterialApp(
        builder:
            (context, child) => ValueListenableBuilder(
              valueListenable: window,
              builder:
                  (context, features, _) => MediaQuery(
                    data: MediaQuery.of(
                      context,
                    ).copyWith(displayFeatures: features),
                    child: NuviaDisplayRegion(child: child!),
                  ),
            ),
        home: Scaffold(
          body: Center(
            child: Builder(
              builder:
                  (context) => TextButton(
                    key: anchorKey,
                    onPressed:
                        () => NuviaFluidMotion.show<void>(
                          context: context,
                          anchor: context,
                          kind: FluidPanelKind.picker,
                          builder:
                              (_) => const V4Picker(
                                title: 'Title',
                                child: TextField(key: fieldKey),
                              ),
                        ),
                    child: const Text('Open'),
                  ),
            ),
          ),
        ),
      ),
    );
    final anchor = find.byKey(anchorKey);
    final field = find.byKey(fieldKey);
    await tester.tap(anchor);
    await tester.pumpAndSettle();
    await tester.enterText(field, 'test');
    final fieldState = tester.element(field);
    window.value = const [
      DisplayFeature(
        bounds: Rect.fromLTRB(340, 0, 360, 1000),
        type: DisplayFeatureType.hinge,
        state: DisplayFeatureState.unknown,
      ),
    ];
    await tester.pumpAndSettle();
    expect(tester.element(field), same(fieldState));
    expect(find.text('test'), findsOneWidget);
    expect(tester.getTopLeft(field).dx, greaterThan(360));
    expect(tester.getBottomRight(field).dx, lessThanOrEqualTo(1000));
    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();
    expect(anchor.hitTestable(), findsOneWidget);
    expect(tester.takeException(), isNull);
  });

  testWidgets(
    'Photos keeps selection and density preference through window changes',
    (tester) async {
      const channel = MethodChannel('adaptive-preferences-test');
      final saved = <String>[];
      final messenger = tester.binding.defaultBinaryMessenger;
      messenger.setMockMethodCallHandler(channel, (call) async {
        if (call.method == 'loadPreferences') return {'galleryColumns': 3};
        if (call.method == 'savePreference') {
          saved.add((call.arguments as Map)['key'] as String);
        }
        return null;
      });
      addTearDown(() => messenger.setMockMethodCallHandler(channel, null));
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.reset);
      tester.view.physicalSize = const Size(400, 640);
      final gallery =
          FakeGallery()..items = [for (var i = 70; i > 0; i--) media(i)];
      addTearDown(gallery.events.close);
      final preferences = PreferencesController(channel: channel);
      await tester.pumpWidget(
        NuviaApp(
          preferences: preferences,
          gallery: gallery,
          privacy: FakePrivacy(),
        ),
      );
      await tester.pumpAndSettle();
      final tile = find.byKey(ValueKey(gallery.items.first.uri));
      final initialSize = tester.getSize(tile);
      final timeline = find.byKey(const PageStorageKey('media-timeline'));
      final state = tester.element(timeline);
      await tester.longPress(tile);
      await tester.pumpAndSettle();
      expect(find.text('1 selected'), findsOneWidget);

      for (final size in const [
        Size(880, 880),
        Size(1024, 768),
        Size(640, 400),
        Size(280, 420),
        Size(400, 640),
      ]) {
        tester.view.physicalSize = size;
        await tester.pumpAndSettle();
        expect(tester.element(timeline), same(state));
        expect(find.text('1 selected'), findsOneWidget);
        expect(preferences.galleryColumns, 3);
        expect(tester.takeException(), isNull);
      }
      expect(tester.getSize(tile), initialSize);
      expect(saved, isNot(contains('galleryColumns')));
      expect(gallery.pageCalls, 1);
    },
  );
}
