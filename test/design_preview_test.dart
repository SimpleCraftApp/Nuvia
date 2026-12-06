import 'dart:io';
import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/app.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/app/theme.dart';
import 'package:nuvia/media/gallery_client.dart';
import 'package:nuvia/media/gallery_options.dart';
import 'package:nuvia/widgets/navigation_dock.dart';
import 'package:nuvia/widgets/v4_picker.dart';

import 'widget_test.dart' show FakeGallery, FakePrivacy, mediaRow;

const _capture = bool.fromEnvironment('NUVIA_CAPTURE_DESIGN');

double _contrast(Color a, Color b) {
  final first = a.computeLuminance();
  final second = b.computeLuminance();
  return first > second
      ? (first + .05) / (second + .05)
      : (second + .05) / (first + .05);
}

void main() {
  test('palette keeps text and focus legible across wallpaper extremes', () {
    for (final appearance in Appearance.values) {
      final brightness =
          appearance == Appearance.light ? Brightness.light : Brightness.dark;
      for (final wallpaper in [null, 0xff000000, 0xffffffff, 0xffad52d3]) {
        final colors =
            NuviaTheme.build(
              brightness,
              amoled: appearance == Appearance.amoled,
              accent: wallpaper,
            ).colorScheme;
        for (final surface in [
          colors.surface,
          colors.surfaceContainerLow,
          colors.surfaceContainerHigh,
        ]) {
          expect(
            _contrast(colors.onSurface, surface),
            greaterThanOrEqualTo(4.5),
          );
          expect(
            _contrast(colors.onSurfaceVariant, surface),
            greaterThanOrEqualTo(4.5),
          );
        }
        expect(
          _contrast(colors.onPrimary, colors.primary),
          greaterThanOrEqualTo(4.5),
        );
        expect(
          _contrast(colors.outline, colors.surfaceContainerLow),
          greaterThanOrEqualTo(3),
        );
      }
    }
  });

  testWidgets('compact dock honors reduced motion and large labels', (
    tester,
  ) async {
    await tester.pumpWidget(
      MaterialApp(
        builder:
            (context, child) => MediaQuery(
              data: MediaQuery.of(context).copyWith(
                textScaler: TextScaler.linear(2),
                disableAnimations: true,
              ),
              child: child!,
            ),
        home: Center(
          child: SizedBox(
            width: 240,
            child: Builder(
              builder:
                  (context) => NuviaNavigationDock(
                    selected: 0,
                    onDestinationSelected: (_) {},
                    reducedMotion: NuviaMotion.reduced(context, false),
                  ),
            ),
          ),
        ),
      ),
    );
    final indicator = tester.widget<TweenAnimationBuilder<Rect?>>(
      find.byType(TweenAnimationBuilder<Rect?>),
    );
    expect(indicator.duration, Duration.zero);
    expect(tester.getSize(find.text('Photos')).height, greaterThan(18));
    expect(find.text('Albums'), findsNothing);
    expect(find.text('Settings'), findsNothing);
    final handle = tester.ensureSemantics();
    expect(find.bySemanticsLabel('Albums'), findsOneWidget);
    expect(find.bySemanticsLabel('Settings'), findsOneWidget);
    handle.dispose();
    expect(tester.takeException(), isNull);
  });

  testWidgets('dock morphs continuously through interrupted tab changes', (
    tester,
  ) async {
    var selected = 0;
    tester.view.physicalSize = const Size(390, 844);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    await tester.runAsync(() async {
      final font = FontLoader(NuviaTokens.fontFamily)
        ..addFont(rootBundle.load('assets/fonts/Manrope.ttf'));
      final icons = FontLoader('MaterialIcons')
        ..addFont(rootBundle.load('fonts/MaterialIcons-Regular.otf'));
      final googleSans = FontLoader('Google Sans')
        ..addFont(rootBundle.load('assets/fonts/GoogleSans.ttf'));
      const systemPreview = String.fromEnvironment('NUVIA_PREVIEW_SYSTEM_FONT');
      Future<void>? system;
      if (systemPreview.isNotEmpty) {
        // The Windows widget renderer has no Android system font registry.
        final loader = FontLoader('sans-serif')..addFont(
          File(systemPreview).readAsBytes().then(ByteData.sublistView),
        );
        system = loader.load();
      }
      await Future.wait([
        font.load(),
        icons.load(),
        googleSans.load(),
        if (system != null) system,
      ]);
    });
    final boundary = GlobalKey();
    Future<void> frame(String name) async {
      if (!_capture) return;
      await tester.runAsync(() async {
        final render =
            boundary.currentContext!.findRenderObject()!
                as RenderRepaintBoundary;
        final image = await render.toImage();
        try {
          final png = await image.toByteData(format: ui.ImageByteFormat.png);
          final dir = Directory('build/motion-previews')
            ..createSync(recursive: true);
          File.fromUri(
            dir.uri.resolve('$name.png'),
          ).writeAsBytesSync(png!.buffer.asUint8List());
        } finally {
          image.dispose();
        }
      });
    }

    await tester.pumpWidget(
      MaterialApp(
        theme: NuviaTheme.build(Brightness.dark),
        home: Scaffold(
          bottomNavigationBar: RepaintBoundary(
            key: boundary,
            child: StatefulBuilder(
              builder:
                  (context, setState) => NuviaNavigationDock(
                    selected: selected,
                    reducedMotion: false,
                    onDestinationSelected:
                        (value) => setState(() => selected = value),
                  ),
            ),
          ),
        ),
      ),
    );
    final indicator = find.byKey(const ValueKey('dock-indicator'));
    final start = tester.getRect(indicator);
    expect(
      tester.getSize(find.byKey(const ValueKey('dock-shell'))),
      const Size(273, 62),
    );
    expect(start.size, const Size(115, 48));
    await frame('1-photos');
    await tester.tap(find.byKey(const ValueKey('dock-Settings')));
    await tester.pump();
    expect(tester.getRect(indicator), start);
    await tester.pump(const Duration(milliseconds: 48));
    final interrupted = tester.getRect(indicator);
    await frame('2-48ms-toward-settings');
    expect(interrupted.left, greaterThan(start.left));
    await tester.tap(find.byKey(const ValueKey('dock-Albums')));
    await tester.pump();
    expect(tester.getRect(indicator), interrupted);
    await tester.pumpAndSettle();
    final settled = tester.getRect(indicator);
    await frame('3-settled-on-albums');
    expect(
      settled.center.dx,
      closeTo(
        tester.getCenter(find.byKey(const ValueKey('dock-Albums'))).dx,
        .5,
      ),
    );
    expect(settled.width, lessThan(start.width));
  });

  if (_capture) {
    testWidgets('capture all three themes with synthetic media', (
      tester,
    ) async {
      tester.view.physicalSize = const Size(390, 844);
      tester.view.devicePixelRatio = 1;
      tester.view.padding = const FakeViewPadding(top: 26, bottom: 24);
      addTearDown(tester.view.resetPhysicalSize);
      addTearDown(tester.view.resetDevicePixelRatio);
      addTearDown(tester.view.resetPadding);
      final thumbnails = await tester.runAsync(() async {
        final font = FontLoader(NuviaTokens.fontFamily)
          ..addFont(rootBundle.load('assets/fonts/Manrope.ttf'));
        final icons = FontLoader('MaterialIcons')
          ..addFont(rootBundle.load('fonts/MaterialIcons-Regular.otf'));
        const families = {
          'Google Sans': 'GoogleSans',
          'Roboto': 'Roboto',
          'Varela Round': 'VarelaRound',
          'Fredoka': 'Fredoka',
          'Plus Jakarta Sans': 'PlusJakartaSans',
        };
        await Future.wait([
          font.load(),
          icons.load(),
          for (final family in families.entries)
            (FontLoader(family.key)..addFont(
              rootBundle.load('assets/fonts/${family.value}.ttf'),
            )).load(),
        ]);
        const directory = String.fromEnvironment('NUVIA_PREVIEW_MEDIA');
        if (directory.isNotEmpty) {
          return Future.wait(
            List.generate(
              9,
              (index) => File('$directory/media-$index.jpg').readAsBytes(),
            ),
          );
        }
        return Future.wait(List.generate(9, _syntheticImage));
      });
      const storage = MethodChannel('com.simplecraft.nuvia/storage');
      final messenger =
          TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
      messenger.setMockMethodCallHandler(
        storage,
        (call) async =>
            call.method == 'stats'
                ? {
                  'total': 128000000000,
                  'available': 64000000000,
                  'photos': 31000000000,
                  'videos': 19000000000,
                  'bin': true,
                }
                : null,
      );
      addTearDown(() => messenger.setMockMethodCallHandler(storage, null));
      final gallery = _PreviewGallery(thumbnails!);
      final privacy = FakePrivacy();
      final prefs =
          PreferencesController()
            ..appearance = Appearance.light
            ..galleryGrouping = GalleryGrouping.day
            ..reduceMotion = true;
      final boundary = GlobalKey();
      await tester.pumpWidget(
        RepaintBoundary(
          key: boundary,
          child: NuviaApp(
            preferences: prefs,
            gallery: gallery,
            privacy: privacy,
          ),
        ),
      );
      Future<void> capture(
        String label, {
        bool photos = false,
        bool settle = true,
      }) async {
        if (settle) await tester.pumpAndSettle();
        if (settle) {
          await tester.runAsync(() async {
            final images = tester.widgetList<Image>(find.byType(Image));
            for (final image in images) {
              await precacheImage(image.image, boundary.currentContext!);
            }
          });
        }
        await tester.pump();
        if (photos) expect(find.byType(Image), findsWidgets);
        expect(tester.takeException(), isNull);
        final render =
            boundary.currentContext!.findRenderObject()!
                as RenderRepaintBoundary;
        await tester.runAsync(() async {
          final image = await render.toImage(pixelRatio: 2);
          try {
            final png = await image.toByteData(format: ui.ImageByteFormat.png);
            final output = Directory('build/design-previews')
              ..createSync(recursive: true);
            File(
              '${output.path}/$label.png',
            ).writeAsBytesSync(png!.buffer.asUint8List());
          } finally {
            image.dispose();
          }
        });
      }

      Future<void> openTab(String tab) async {
        final control = find.descendant(
          of: find.byType(NuviaNavigationDock),
          matching: find.byKey(ValueKey('dock-$tab')),
        );
        await tester.tap(control);
        await tester.pumpAndSettle();
      }

      for (final theme in [
        Appearance.light,
        Appearance.dark,
        Appearance.amoled,
      ]) {
        prefs.setAppearance(theme);
        await openTab('Settings');
        await capture('${theme.name}-settings');
        await tester.tap(find.text('Interface font'));
        await tester.pumpAndSettle();
        await capture('${theme.name}-interface-font');
        await tester.tap(
          find.descendant(
            of: find.byType(V4Picker),
            matching: find.text('Google Sans'),
          ),
        );
        await tester.pumpAndSettle();
        await tester.tap(find.text('Interface scale'));
        await tester.pumpAndSettle();
        tester.widget<Slider>(find.byType(Slider)).onChanged!(120);
        await capture('${theme.name}-interface-scale');
        await tester.tap(find.text('Reset'));
        await tester.pumpAndSettle();
        await tester.tap(find.text('Done'));
        await tester.pumpAndSettle();
        await openTab('Photos');
        await capture('${theme.name}-photos', photos: true);
        await tester.tap(find.byTooltip('Gallery options'));
        await capture('${theme.name}-compact-options');
        await tester.tap(find.byTooltip('Close gallery options'));
        await tester.pumpAndSettle();
        if (theme != Appearance.amoled) {
          await openTab('Albums');
          await capture('${theme.name}-albums');
        }
      }
      prefs.setAppearance(Appearance.dark);
      prefs.reduceMotion = false;
      await tester.pumpAndSettle();
      await tester.tap(find.byTooltip('Gallery options'));
      await tester.pump();
      await tester.pump(const Duration(milliseconds: 22));
      await capture('dark-gallery-options-open-022ms', settle: false);
      await tester.pump(const Duration(milliseconds: 49));
      await capture('dark-gallery-options-open-071ms', settle: false);
      await capture('dark-gallery-options');
      await tester.tap(find.byTooltip('Close gallery options'));
      await tester.pump();
      await tester.pump(const Duration(milliseconds: 114));
      await capture('dark-gallery-options-close-114ms', settle: false);
      await tester.pumpAndSettle();
      await tester.longPress(find.byKey(ValueKey(gallery.items.first.uri)));
      await tester.pumpAndSettle();
      expect(find.text('1 selected'), findsOneWidget);
      await capture('dark-selection');
      await tester.binding.handlePopRoute();
      await tester.pumpAndSettle();
      await tester.tap(find.byTooltip('Search photos'));
      await tester.pumpAndSettle();
      await tester.enterText(find.byType(TextField), 'Photo');
      await tester.pump(const Duration(milliseconds: 300));
      await tester.tap(find.byKey(const ValueKey(GalleryMediaType.photos)));
      await capture('dark-search-filters');
      await tester.pumpWidget(const SizedBox());
      prefs.dispose();
      await gallery.events.close();
    });
  }
}

class _PreviewGallery extends FakeGallery {
  _PreviewGallery(this.images) {
    final today = DateTime.now();
    items = List.generate(18, (i) {
      final row = mediaRow(i + 1, video: i == 5);
      row['added'] =
          DateTime(
            today.year,
            today.month - (i >= 12 ? 2 : 0),
            today.day - i ~/ 9,
            10,
          ).millisecondsSinceEpoch ~/
          1000;
      return MediaItem.fromMap(row);
    });
    deviceAlbums = [
      for (final (index, name)
          in ['Weekend', 'Coast', 'Camera', 'Walks'].indexed)
        DeviceAlbum.fromMap({
          'name': name,
          'volume': 'external_primary',
          'bucket': '$index',
          'count': 7 + 8 * index,
          'cover': mediaRow(index + 1),
        }),
    ];
  }

  final List<Uint8List> images;

  @override
  Future<Uint8List?> thumbnail(
    int request,
    MediaItem item,
    int edge, {
    ThumbnailPriority priority = ThumbnailPriority.visible,
  }) async => images[(item.id - 1) % images.length];
}

Future<Uint8List> _syntheticImage(int index) async {
  const skies = [
    0xffb7cfd5,
    0xffe3b89f,
    0xff9fb8ad,
    0xffdacaaa,
    0xff91b4c0,
    0xffd5a89d,
    0xffaec2b4,
    0xffc6b5ce,
    0xffbccad6,
  ];
  const ground = [
    0xff395d62,
    0xff943f37,
    0xff2c5848,
    0xff76644a,
    0xff2c5368,
    0xff663949,
    0xff546344,
    0xff3a3f61,
    0xff3f526c,
  ];
  final recorder = ui.PictureRecorder();
  final canvas = Canvas(recorder);
  final paint = Paint()..color = Color(skies[index]);
  canvas.drawRect(const Rect.fromLTWH(0, 0, 196, 196), paint);
  paint.color = const Color(0xffffecce);
  canvas.drawCircle(
    Offset(38.0 + (index * 23 % 114), 35.0 + index * 3),
    23,
    paint,
  );
  paint.color = Color.lerp(Color(skies[index]), Color(ground[index]), .58)!;
  canvas.drawPath(
    Path()
      ..moveTo(0, 118)
      ..lineTo(52, 64.0 + index * 4)
      ..lineTo(117, 119)
      ..lineTo(158, 90.0 - index * 3)
      ..lineTo(196, 116)
      ..lineTo(196, 196)
      ..lineTo(0, 196)
      ..close(),
    paint,
  );
  paint.color = Color(ground[index]);
  canvas.drawPath(
    Path()
      ..moveTo(0, 138)
      ..quadraticBezierTo(67, 172.0 - index * 5, 196, 127.0 + index * 3)
      ..lineTo(196, 196)
      ..lineTo(0, 196)
      ..close(),
    paint,
  );
  final picture = recorder.endRecording();
  final image = await picture.toImage(196, 196);
  final png = await image.toByteData(format: ui.ImageByteFormat.png);
  image.dispose();
  picture.dispose();
  return png!.buffer.asUint8List();
}
