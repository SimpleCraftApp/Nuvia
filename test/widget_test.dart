import 'package:nuvia/l10n/localization.dart';
import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/app.dart';
import 'package:nuvia/app/preferences.dart';
import 'package:nuvia/app/privacy.dart';
import 'package:nuvia/media/album_actions.dart';
import 'package:nuvia/media/album_order.dart';
import 'package:nuvia/media/gallery_client.dart';
import 'package:nuvia/media/gallery_layout.dart';
import 'package:nuvia/media/gallery_options.dart';
import 'package:nuvia/media/gallery_session.dart';
import 'package:nuvia/media/gallery_selection.dart';
import 'package:nuvia/media/vault_pull.dart';
import 'package:nuvia/widgets/common.dart';
import 'package:nuvia/widgets/navigation_dock.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel('com.simplecraft.nuvia/platform');
  late Map<String, Object> stored;

  setUp(() {
    stored = {};
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
          if (call.method == 'loadPreferences') return stored;
          if (call.method == 'savePreference') {
            final args = Map<String, dynamic>.from(call.arguments as Map);
            stored[args['key'] as String] = args['value'] as Object;
          }
          return null;
        });
  });

  tearDown(
    () => TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null),
  );

  DeviceAlbum folder(String volume, String bucket) => DeviceAlbum.fromMap({
    'name': 'Folder $bucket',
    'volume': volume,
    'bucket': bucket,
    'count': 1,
  });
  test('album order persists across eject, rename and rediscovery', () async {
    final a = folder('primary', '1'),
        b = folder('sd', '1'),
        c = folder('primary', '3'),
        d = folder('primary', '4');
    final order = AlbumOrder();
    expect(order.apply([a, b, c]), [a, b, c]);
    order.toggle(b.key);
    expect(order.apply([a, b, c]), [b, a, c]);
    order.toggle(c.key);
    order.reorder([c, b, a]);
    final prefs = PreferencesController(channel: channel);
    prefs.saveAlbumOrder(order);
    final loaded = PreferencesController(channel: channel);
    await loaded.load();
    expect(loaded.albumOrder.apply([a, c]), [c, a]);
    expect(loaded.albumOrder.apply([d, a, b, c]), [c, b, a, d]);
    loaded.albumOrder.toggle(b.key);
    expect(loaded.albumOrder.pinned(b.key), isFalse);
    loaded.albumOrder.rename(c.key, d.key);
    expect(loaded.albumOrder.apply([a, d, b]), [d, b, a]);
    expect(AlbumOrder().apply([a, d, b]), [a, d, b]);
  });
  test(
    'media startup defaults, remembered type, reversible exclusion and last tab',
    () async {
      Future<PreferencesController> restart() async {
        final p = PreferencesController(channel: channel);
        await p.load();
        return p;
      }

      final p = await restart();
      p.chooseMediaFilter(GalleryMediaType.videos);
      expect((await restart()).mediaFilter, GalleryMediaType.all);
      p.setDefaultMediaFilter(GalleryMediaType.photos);
      expect((await restart()).mediaFilter, GalleryMediaType.photos);
      p.setRememberMediaFilter(true);
      p.chooseMediaFilter(GalleryMediaType.videos);
      p.setHidePublicVideos(true);
      p.setStartup(StartupTab.last);
      p.rememberTab(1);
      final next = await restart();
      expect(next.startupIndex, 1);
      expect(next.mediaFilter, GalleryMediaType.all);
      next.setHidePublicVideos(false);
      expect(next.mediaFilter, GalleryMediaType.videos);
      next.setRememberMediaFilter(false);
      expect((await restart()).mediaFilter, GalleryMediaType.photos);
    },
  );
  testWidgets('album menu pins, reorders and resets without file operations', (
    tester,
  ) async {
    final one = folder('primary', '1'),
        two = folder('primary', '2'),
        three = folder('sd', '3');
    final gallery = FakeGallery()..deviceAlbums = [one, two, three];
    addTearDown(gallery.events.close);
    final prefs = PreferencesController(channel: channel)
      ..setStartup(StartupTab.albums);
    await tester.pumpWidget(NuviaApp(preferences: prefs, gallery: gallery));
    await tester.pumpAndSettle();
    Future<void> action(String album, String label) async {
      await tester.ensureVisible(find.text(album));
      await tester.pumpAndSettle();
      await tester.longPress(find.text(album), warnIfMissed: false);
      await tester.pumpAndSettle();
      await tester.tap(find.text(label));
      await tester.pumpAndSettle();
    }

    await action('Folder 2', 'Pin album');
    expect(prefs.albumOrder.apply(gallery.deviceAlbums), [two, one, three]);
    await action('Folder 3', 'Pin album');
    await action('Folder 3', 'Reorder albums');
    await tester.tap(find.byTooltip('Move up').hitTestable().at(1));
    await tester.pumpAndSettle();
    expect(prefs.albumOrder.apply(gallery.deviceAlbums), [three, two, one]);
    await tester.pageBack();
    await tester.pumpAndSettle();
    await action('Folder 2', 'Unpin album');
    expect(prefs.albumOrder.pinned(two.key), isFalse);
    await action('Folder 3', 'Reset album order');
    expect(prefs.albumOrder.apply(gallery.deviceAlbums), [one, two, three]);
    expect(gallery.opened, isNull);
  });

  testWidgets(
    'tab drags cancel or commit and album pinch preserves the route',
    (tester) async {
      final gallery =
          FakeGallery()
            ..items = [for (var id = 30; id > 0; id--) media(id)]
            ..deviceAlbums = [folder('primary', '1')];
      addTearDown(gallery.events.close);
      final prefs = PreferencesController(channel: channel);
      await tester.pumpWidget(NuviaApp(preferences: prefs, gallery: gallery));
      await tester.pumpAndSettle();
      final drag = await tester.startGesture(const Offset(630, 320));
      await drag.moveBy(const Offset(-55, 0));
      await tester.pump();
      await drag.moveBy(const Offset(-90, 0));
      await tester.pump();
      final indicator = find.byKey(const ValueKey('dock-indicator'));
      final before = tester.getCenter(indicator);
      var dockBuilds = 0;
      final previousCallback = debugOnRebuildDirtyWidget;
      debugOnRebuildDirtyWidget = (element, built) {
        previousCallback?.call(element, built);
        if (element.widget is NuviaNavigationDock) dockBuilds++;
      };
      try {
        for (var i = 0; i < 6; i++) {
          await drag.moveBy(const Offset(-20, 0));
          await tester.pump(const Duration(milliseconds: 16));
        }
      } finally {
        debugOnRebuildDirtyWidget = previousCallback;
      }
      expect(dockBuilds, 0);
      expect(tester.getCenter(indicator).dx, greaterThan(before.dx));
      await drag.cancel();
      await tester.pumpAndSettle();
      expect(prefs.lastTab, 0);
      await tester.dragFrom(const Offset(630, 320), const Offset(-480, 0));
      await tester.pumpAndSettle();
      expect(prefs.lastTab, 1);
      await tester.tap(find.text('Folder 1'));
      await tester.pumpAndSettle();
      final first = await tester.startGesture(
        const Offset(90, 240),
        pointer: 3,
      );
      final second = await tester.startGesture(
        const Offset(320, 240),
        pointer: 4,
      );
      await tester.pump();
      await second.moveTo(const Offset(215, 240));
      await tester.pump();
      await second.up();
      await first.up();
      await tester.pumpAndSettle();
      expect(prefs.galleryColumns, 4);
      expect(gallery.opened, isNull);
      expect(gallery.album, (volume: 'primary', bucket: '1'));
    },
  );
  testWidgets(
    'hiding videos filters Photos and Favorites and can be reversed',
    (tester) async {
      final gallery = FakeGallery()..items = [media(1)];
      addTearDown(gallery.events.close);
      final prefs = PreferencesController(channel: channel);
      await tester.pumpWidget(NuviaApp(preferences: prefs, gallery: gallery));
      await tester.pumpAndSettle();
      prefs.setHidePublicVideos(true);
      await tester.pumpAndSettle();
      expect(gallery.lastFilter?.type, GalleryMediaType.photos);
      expect(find.text('Videos'), findsNothing);
      await tester.tap(find.byKey(const ValueKey('dock-Albums')));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Favorites').last);
      await tester.pumpAndSettle();
      expect(gallery.lastFilter?.favorites, isTrue);
      expect(gallery.lastFilter?.type, GalleryMediaType.photos);
      prefs.setHidePublicVideos(false);
      await tester.pumpAndSettle();
      expect(gallery.lastFilter?.type, GalleryMediaType.all);
    },
  );

  Future<void> tapSetting(WidgetTester tester, String label) async {
    final row = find.text(label);
    final list =
        find
            .descendant(
              of: find.byKey(const PageStorageKey('settings-scroll')),
              matching: find.byType(Scrollable),
            )
            .first;
    await tester.scrollUntilVisible(row, 260, scrollable: list);
    await tester.pumpAndSettle();
    await Scrollable.ensureVisible(tester.element(row), alignment: .35);
    await tester.pumpAndSettle();
    await tester.tap(row);
    await tester.pumpAndSettle();
  }

  testWidgets(
    'Privacy Policy launches externally and offers its address on failure',
    (tester) async {
      const address =
          'https://simplecraft.simplecraftsupport.workers.dev/nuvia/privacy/';
      var feedbackLaunches = 0;
      var launches = 0;
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(channel, (call) async {
            if (call.method == 'aboutNuvia') {
              return {
                'version': '1.0.0',
                'build': 25,
                'privacyPolicy': address,
              };
            }
            if (call.method == 'composeFeedback') {
              feedbackLaunches++;
              expect(call.arguments, isNull);
              return true;
            }
            if (call.method == 'openPrivacyPolicy') {
              launches++;
              expect(call.arguments, isNull);
              if (launches == 3) throw PlatformException(code: 'launchFailed');
              return launches == 1;
            }
            return null;
          });
      await tester.pumpWidget(
        NuviaApp(preferences: PreferencesController(), gallery: FakeGallery()),
      );
      await tester.pumpAndSettle();
      await tester.tap(find.byKey(const ValueKey('dock-Settings')));
      await tester.pumpAndSettle();

      await tapSetting(tester, 'Privacy Policy');
      expect(launches, 1);
      expect(find.text(address), findsNothing);

      await tapSetting(tester, 'Privacy Policy');
      expect(launches, 2);
      expect(find.text(address), findsOneWidget);
      await tester.tap(find.text('Close'));
      await tester.pumpAndSettle();

      await tapSetting(tester, 'Privacy Policy');
      expect(launches, 3);
      expect(find.text(address), findsOneWidget);
      await tester.tap(find.text('Close'));
      await tester.pumpAndSettle();

      await tapSetting(tester, 'Send feedback');
      expect(feedbackLaunches, 1);
      expect(find.text('Rate us'), findsNothing);

      await tapSetting(tester, 'About Nuvia');
      expect(find.text('Open source licenses'), findsOneWidget);
      expect(find.text('Privacy Policy'), findsOneWidget);
      expect(find.text('Send feedback'), findsOneWidget);
    },
  );

  testWidgets('Vault and gallery backups open their own native routes', (
    tester,
  ) async {
    const privacy = MethodChannel('com.simplecraft.nuvia/privacy');
    final messenger =
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
    final routes = <String>[];
    messenger.setMockMethodCallHandler(privacy, (call) async {
      if (call.method == 'vaultBackups') routes.add(call.method);
      return null;
    });
    addTearDown(() => messenger.setMockMethodCallHandler(privacy, null));
    messenger.setMockMethodCallHandler(channel, (call) async {
      if (call.method == 'openLocalBackup') {
        routes.add(call.method);
        return false;
      }
      return null;
    });

    await tester.pumpWidget(
      NuviaApp(preferences: PreferencesController(), gallery: FakeGallery()),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('dock-Settings')));
    await tester.pumpAndSettle();

    await tapSetting(tester, 'Private Vault backup & restore');
    expect(routes, ['vaultBackups']);
    final vaultRow = tester.widget<SettingsRow>(
      find.ancestor(
        of: find.text('Private Vault backup & restore'),
        matching: find.byType(SettingsRow),
      ),
    );
    expect(
      vaultRow.subtitle,
      'Securely back up your private photos and videos.',
    );
    expect(vaultRow.icon, Icons.lock_outline_rounded);

    await tapSetting(tester, 'Gallery backup & restore');
    expect(routes, ['vaultBackups', 'openLocalBackup']);
    expect(
      find.text(
        'Back up your gallery media, Favorites and supported settings.',
      ),
      findsOneWidget,
    );
  });

  testWidgets('navigation, theme and preferences persist', (tester) async {
    final semantics = tester.ensureSemantics();
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    await tester.pumpWidget(
      NuviaApp(preferences: prefs, gallery: FakeGallery()),
    );
    await tester.pumpAndSettle();
    expect(find.text('No photos or videos yet'), findsOneWidget);
    final photosElement = tester.element(find.text('No photos or videos yet'));
    expect(find.bySemanticsLabel('Photos'), findsWidgets);
    semantics.dispose();
    await tester.tap(find.byKey(const ValueKey('dock-Albums')));
    await tester.pumpAndSettle();
    expect(find.text('No albums yet'), findsOneWidget);
    await tester.tap(find.byKey(const ValueKey('dock-Settings')));
    await tester.pumpAndSettle();
    await tapSetting(tester, 'Theme');
    await tester.pumpAndSettle();
    await tester.tap(find.text('AMOLED black'));
    await tester.pumpAndSettle();
    expect(
      Theme.of(
        tester.element(find.text('Settings').first),
      ).scaffoldBackgroundColor,
      Colors.black,
    );
    expect(stored['appearance'], 'amoled');
    await tapSetting(tester, 'Animations');
    await tester.tap(find.text('Reduced motion'));
    await tester.pumpAndSettle();
    expect(stored['motion'], 'reduced');
    await tester.tap(find.byKey(const ValueKey('dock-Photos')));
    await tester.pumpAndSettle();
    expect(find.text('No photos or videos yet'), findsOneWidget);
    expect(
      tester.element(find.text('No photos or videos yet')),
      same(photosElement),
    );
    final reloaded = PreferencesController(channel: channel);
    await reloaded.load();
    expect(reloaded.appearance, Appearance.amoled);
    expect(reloaded.reduceMotion, isTrue);
  });

  testWidgets('small screens show contextual feedback and settings', (
    tester,
  ) async {
    tester.view.physicalSize = const Size(320, 640);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    await tester.pumpWidget(
      NuviaApp(preferences: prefs, gallery: FakeGallery()),
    );

    await tester.tap(find.byTooltip('Search photos'));
    await tester.pumpAndSettle();
    expect(find.byType(TextField), findsOneWidget);
    expect(find.byType(SnackBar), findsNothing);
    await tester.tap(find.byTooltip('Close search'));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('dock-Settings')));
    await tester.pumpAndSettle();
    await tapSetting(tester, 'Album grid');
    await tester.pumpAndSettle();
    await tester.tap(find.text('Compact'));
    await tester.pumpAndSettle();
    expect(stored['density'], 'compact');
    expect(tester.takeException(), isNull);
  });

  testWidgets(
    'requests access, shows authorized media and reacts to revocation',
    (tester) async {
      final gallery = FakeGallery()..mode = AccessMode.none;
      addTearDown(gallery.events.close);
      gallery.items = [media(2, video: true), media(1)];
      final prefs = PreferencesController(channel: channel);
      await tester.pumpWidget(NuviaApp(preferences: prefs, gallery: gallery));
      await tester.pumpAndSettle();
      expect(find.text('Allow access to your media'), findsOneWidget);
      expect(gallery.pageCalls, 0);
      await tester.tap(find.text('Allow access'));
      await tester.pumpAndSettle();
      expect(find.text('Limited library access'), findsOneWidget);
      expect(find.text('0:12'), findsOneWidget);
      expect(find.byIcon(Icons.videocam_outlined), findsOneWidget);
      final video = find.byWidgetPredicate(
        (widget) => widget.key == ValueKey(gallery.items.first.uri),
      );
      await tester.tap(video);
      expect(gallery.opened, gallery.items.first.uri);
      expect(gallery.openedThumbnailEdge, inInclusiveRange(96, 384));
      gallery.mode = AccessMode.none;
      gallery.events.add(null);
      await tester.pumpAndSettle();
      expect(find.text('Allow access to your media'), findsOneWidget);
      expect(find.text('0:12'), findsNothing);
    },
  );

  testWidgets('debounces search and keeps its filters in the viewer', (
    tester,
  ) async {
    final video = media(1, video: true);
    final pending = Completer<List<MediaItem>>();
    final gallery =
        FakeGallery()
          ..items = [video]
          ..searchDelay = pending.future
          ..delayedSearch = 'pending';
    await tester.pumpWidget(
      NuviaApp(
        preferences: PreferencesController(channel: channel),
        gallery: gallery,
      ),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.byTooltip('Search photos'));
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(TextField), 'pending');
    await tester.pump(const Duration(milliseconds: 300));
    expect(gallery.lastFilter?.search, 'pending');
    await tester.enterText(find.byType(TextField), '  clip_ 100%  ');
    await tester.pump(const Duration(milliseconds: 100));
    expect(gallery.lastFilter?.search, 'pending');
    await tester.pump(const Duration(milliseconds: 200));
    await tester.pumpAndSettle();
    expect(gallery.lastFilter?.search, 'clip_ 100%');
    expect(gallery.cancelled, isNotEmpty);
    pending.complete([]);
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey(GalleryMediaType.videos)));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(ValueKey(video.uri)));
    expect(gallery.openedFilter?.search, 'clip_ 100%');
    expect(gallery.openedFilter?.type, GalleryMediaType.videos);
    await tester.tap(find.byTooltip('Clear search'));
    await tester.pumpAndSettle();
    expect(gallery.lastFilter?.search, '');
    expect(gallery.lastFilter?.type, GalleryMediaType.videos);
  });

  testWidgets('opens the Favorites collection in Albums', (tester) async {
    final favorite = media(1);
    final gallery = FakeGallery()..items = [favorite];
    await tester.pumpWidget(
      NuviaApp(
        preferences: PreferencesController(channel: channel),
        gallery: gallery,
      ),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('dock-Albums')));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Favorites'));
    await tester.pumpAndSettle();
    expect(gallery.lastFilter, favoriteGalleryItems);
    await tester.tap(find.byKey(ValueKey(favorite.uri)));
    expect(gallery.openedFilter, favoriteGalleryItems);
  });

  testWidgets('clears the open folder picker when access is revoked', (
    tester,
  ) async {
    final gallery =
        FakeGallery()
          ..deviceAlbums = [
            DeviceAlbum.fromMap({
              'volume': 'external_primary',
              'bucket': '7',
              'name': 'Test folder',
              'count': 1,
              'cover': mediaRow(1),
            }),
          ];
    addTearDown(gallery.events.close);
    await tester.pumpWidget(
      NuviaApp(
        preferences: PreferencesController(channel: channel),
        gallery: gallery,
      ),
    );
    await tester.pumpAndSettle();
    await tester.ensureVisible(find.text('Folder'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Folder'));
    await tester.pumpAndSettle();
    expect(find.text('Test folder'), findsOneWidget);
    gallery.mode = AccessMode.none;
    gallery.events.add(null);
    await tester.pumpAndSettle();
    expect(find.text('Test folder'), findsNothing);
    expect(find.text('No accessible folders'), findsOneWidget);
  });

  testWidgets('clears the album destination when access is revoked', (
    tester,
  ) async {
    final gallery =
        FakeGallery()
          ..deviceAlbums = [
            DeviceAlbum.fromMap({
              'volume': 'external_primary',
              'bucket': '7',
              'name': 'Test destination',
              'count': 1,
              'cover': mediaRow(1),
              'path': 'Pictures/Test destination/',
            }),
          ];
    addTearDown(gallery.events.close);
    await tester.pumpWidget(
      NuviaApp(
        preferences: PreferencesController(channel: channel),
        gallery: gallery,
      ),
    );
    final session = GallerySession(gallery);
    addTearDown(session.dispose);
    await tester.pumpAndSettle();
    final context = tester.element(find.byType(Scaffold).first);
    unawaited(chooseDeviceAlbum(context, session, move: false));
    await tester.pumpAndSettle();
    expect(find.text('Test destination'), findsOneWidget);

    gallery.mode = AccessMode.none;
    gallery.events.add(null);
    await tester.pumpAndSettle();
    expect(find.text('Test destination'), findsNothing);
    expect(find.text('No albums yet'), findsOneWidget);
  });

  testWidgets(
    'opens a real album from the source and refreshes after deletion',
    (tester) async {
      final photo = media(1);
      final gallery =
          FakeGallery()
            ..items = [photo]
            ..deviceAlbums = [
              DeviceAlbum.fromMap({
                'volume': 'external_primary',
                'bucket': '7',
                'name': 'Camera',
                'count': 1,
                'cover': mediaRow(1),
              }),
            ];
      addTearDown(gallery.events.close);
      await tester.pumpWidget(
        NuviaApp(
          preferences: PreferencesController(channel: channel),
          gallery: gallery,
        ),
      );
      await tester.pumpAndSettle();
      await tester.tap(find.byKey(const ValueKey('dock-Albums')));
      await tester.pumpAndSettle();
      expect(find.text('1 item'), findsOneWidget);
      await tester.tap(find.text('Camera'));
      await tester.pumpAndSettle();
      expect(gallery.album, (volume: 'external_primary', bucket: '7'));
      expect(find.byKey(ValueKey(photo.uri)), findsOneWidget);
      await tester.tap(find.byKey(ValueKey(photo.uri)));
      expect(gallery.openedAlbum, (volume: 'external_primary', bucket: '7'));
      expect(gallery.openedSort, GallerySort.addedNewest);
      gallery.items = [];
      gallery.events.add(null);
      await tester.pumpAndSettle();
      expect(find.text('No photos or videos yet'), findsOneWidget);
    },
  );

  testWidgets('pages with a stable cursor and ignores a stale response', (
    tester,
  ) async {
    final gallery =
        FakeGallery()..items = [for (var i = 85; i > 0; i--) media(i)];
    final session = GallerySession(gallery);
    await tester.pump();
    final feed = MediaFeed(session, null);
    await tester.pump();
    expect(feed.items.length, 80);
    await feed.next();
    expect(gallery.lastAfter, 6);
    expect(
      feed.items.map((row) => row.id),
      orderedEquals([for (var i = 85; i > 0; i--) i]),
    );
    final stale = Completer<List<MediaItem>>();
    gallery.delayedPage = stale.future;
    final old = feed.reload();
    gallery.delayedPage = null;
    gallery.items = [media(99)];
    await session.refresh();
    await tester.pump();
    stale.complete([media(42)]);
    await old;
    expect(feed.items.single.id, 99);
    feed.dispose();
    session.dispose();
    await gallery.events.close();
  });

  testWidgets('hidden feeds coalesce refreshes and clear revoked media', (
    tester,
  ) async {
    final gallery = FakeGallery()..items = [media(1)];
    final session = GallerySession(gallery);
    final feed = MediaFeed(session, null);
    addTearDown(() async {
      feed.dispose();
      session.dispose();
      await gallery.events.close();
    });
    await tester.pump();
    expect(feed.items.single.id, 1);
    final originalCalls = gallery.pageCalls;
    feed.setActive(false);
    gallery.items = [media(2)];
    await session.refresh();
    gallery.items = [media(3)];
    await session.refresh();
    expect(gallery.pageCalls, originalCalls);
    expect(feed.items.single.id, 1);
    feed.setActive(true);
    await tester.pump();
    expect(gallery.pageCalls, originalCalls + 1);
    expect(feed.items.single.id, 3);
    feed.setActive(false);
    feed.changeQuery(GallerySort.takenOldest, allGalleryItems);
    expect(gallery.pageCalls, originalCalls + 1);
    feed.setActive(true);
    await tester.pump();
    expect(feed.items.single.id, 3);
    expect(gallery.pageCalls, originalCalls + 2);
    feed.setActive(false);
    gallery.mode = AccessMode.none;
    await session.refresh(verify: true);
    expect(feed.items, isEmpty);
    expect(gallery.pageCalls, originalCalls + 2);
  });

  testWidgets('rapid dock changes preserve the timeline scroll position', (
    tester,
  ) async {
    final gallery =
        FakeGallery()..items = [for (var id = 100; id > 0; id--) media(id)];
    addTearDown(gallery.events.close);
    await tester.pumpWidget(
      NuviaApp(
        preferences: PreferencesController(channel: channel),
        gallery: gallery,
      ),
    );
    await tester.pumpAndSettle();
    final timeline = find.byKey(const PageStorageKey('media-timeline'));
    await tester.drag(timeline, const Offset(0, -440));
    await tester.pumpAndSettle();
    final scroll = tester.state<ScrollableState>(
      find.descendant(of: timeline, matching: find.byType(Scrollable)).first,
    );
    final before = scroll.position.pixels;
    expect(before, greaterThan(0));
    await tester.tap(find.byKey(const ValueKey('dock-Albums')));
    await tester.pump(const Duration(milliseconds: 30));
    await tester.tap(find.byKey(const ValueKey('dock-Settings')));
    await tester.pump(const Duration(milliseconds: 30));
    await tester.tap(find.byKey(const ValueKey('dock-Photos')));
    await tester.pumpAndSettle();
    expect(scroll.mounted, isTrue);
    expect(scroll.position.pixels, closeTo(before, .5));
  });

  testWidgets('pinch resizes without opening media and saves display choices', (
    tester,
  ) async {
    final gallery =
        FakeGallery()..items = [for (var id = 30; id > 0; id--) media(id)];
    addTearDown(gallery.events.close);
    final prefs = PreferencesController(channel: channel);
    await tester.pumpWidget(NuviaApp(preferences: prefs, gallery: gallery));
    await tester.pumpAndSettle();
    final first = await tester.startGesture(const Offset(90, 240), pointer: 1);
    final second = await tester.startGesture(
      const Offset(320, 240),
      pointer: 2,
    );
    await tester.pump();
    await second.moveTo(const Offset(215, 240));
    await tester.pump();
    await second.up();
    await first.up();
    await tester.pumpAndSettle();
    expect(prefs.galleryColumns, 4);
    expect(gallery.opened, isNull);
    await tester.tap(find.byTooltip('Gallery options'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Month'));
    await tester.pumpAndSettle();
    final panel = find.byKey(const ValueKey('compact-gallery-options'));
    expect(tester.getSize(panel).width, 266);
    await tester.tap(find.descendant(of: panel, matching: find.text('Oldest')));
    await tester.pumpAndSettle();
    expect(gallery.lastSort, GallerySort.addedOldest);
    await tester.tap(find.byTooltip('Sort details'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Filename · A to Z').last);
    await tester.pumpAndSettle();
    expect(gallery.lastSort, GallerySort.nameAscending);
    expect(find.text('Available when sorting by date.'), findsOneWidget);
    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(ValueKey(gallery.items.first.uri)));
    expect(gallery.openedSort, GallerySort.nameAscending);
    expect(gallery.openedAlbum, isNull);
    final reloaded = PreferencesController(channel: channel);
    await reloaded.load();
    expect(reloaded.galleryColumns, 4);
    expect(reloaded.galleryGrouping, GalleryGrouping.month);
    expect(reloaded.gallerySort, GallerySort.nameAscending);
    expect(stored['galleryColumns'], 4);
  });

  testWidgets(
    'viewer receives tile geometry and omits it with reduced motion',
    (tester) async {
      final item = media(1);
      final gallery = FakeGallery()..items = [item];
      addTearDown(gallery.events.close);
      final prefs = PreferencesController(channel: channel);
      await tester.pumpWidget(NuviaApp(preferences: prefs, gallery: gallery));
      await tester.pumpAndSettle();
      final tile = find.byKey(ValueKey(item.uri));
      final rect = tester.getRect(tile);
      final dpr = tester.view.devicePixelRatio;
      await tester.tap(tile);
      expect(gallery.openedOrigin!['left'], closeTo(rect.left * dpr, .5));
      expect(gallery.openedOrigin!['bottom'], closeTo(rect.bottom * dpr, .5));
      prefs.setReduceMotion(true);
      await tester.pumpAndSettle();
      await tester.tap(tile);
      expect(gallery.openedOrigin, isNull);
    },
  );

  testWidgets('keeps the timeline near the visible item when it is deleted', (
    tester,
  ) async {
    final gallery =
        FakeGallery()..items = [for (var id = 250; id > 0; id--) media(id)];
    addTearDown(gallery.events.close);
    await tester.pumpWidget(
      NuviaApp(
        preferences: PreferencesController(channel: channel),
        gallery: gallery,
      ),
    );
    await tester.pumpAndSettle();
    final grid = find.byKey(const PageStorageKey('media-timeline'));
    await tester.drag(grid, const Offset(0, -2600));
    await tester.pumpAndSettle();
    expect(gallery.opened, isNull);
    final position =
        tester
            .state<ScrollableState>(
              find.descendant(of: grid, matching: find.byType(Scrollable)),
            )
            .position;
    expect(position.pixels, greaterThan(800));
    final before = position.pixels;
    gallery.deleteWindowAnchor = true;
    gallery.events.add(null);
    await tester.pumpAndSettle();
    expect(gallery.windowAnchor, isNotNull);
    expect(gallery.windowAnchor!.id, lessThan(249));
    expect(position.pixels, greaterThan(100));
    expect(position.pixels, closeTo(before, 600));
  });

  test(
    'date headers use the sort date and one section spans a loaded boundary',
    () {
      MediaItem fromDate(int id, DateTime date, {bool taken = true}) =>
          MediaItem.fromMap({
            ...mediaRow(id),
            'taken': taken ? date.millisecondsSinceEpoch : null,
            'added': date.millisecondsSinceEpoch ~/ 1000,
          });
      final first = DateTime(2026, 11, 22);
      final second = DateTime(2026, 11, 21, 23, 59);
      final items = [
        for (var id = 81; id > 0; id--) fromDate(id, first, taken: false),
        fromDate(90, second),
        fromDate(91, DateTime(2025, 11, 22)),
      ];
      expect(galleryDate(items.first, GallerySort.takenNewest), first);
      GalleryLayout layout(GalleryGrouping grouping) => GalleryLayout(
        text: lookupAppLocalizations(const Locale('en')),
        items: items,
        width: 360,
        columns: 3,
        grouping: grouping,
        sort: GallerySort.takenNewest,
        headerHeight: 36,
        strings: const DefaultMaterialLocalizations(),
        version: 1,
        today: first,
      );
      expect(
        layout(GalleryGrouping.day).rows.where((row) => row.label != null),
        hasLength(3),
      );
      expect(
        layout(GalleryGrouping.month).rows.where((row) => row.label != null),
        hasLength(2),
      );
      expect(
        layout(
          GalleryGrouping.year,
        ).rows.where((row) => row.label != null).map((row) => row.label),
        ['2026', '2025'],
      );
    },
  );

  test(
    'selection uses creation identities and adds a range within the current window',
    () {
      final entries = [media(3), media(2, video: true), media(1)];
      final selection = GallerySelection()..toggle(entries.first.identity);
      expect(selection.addRange(entries, entries.last), isTrue);
      expect(selection.batch(10), entries.map((item) => item.identity));
      final replaced = (uri: entries.first.uri, added: 11, generation: 30);
      expect(selection.contains(replaced), isFalse);
      selection.toggle(replaced);
      expect(selection.count, 3);
      expect(selection.contains(entries.first.identity), isFalse);
      expect(selection.addRange(entries, entries.last), isFalse);
      selection.removeAll([replaced.uri]);
      expect(selection.count, 2);
    },
  );

  testWidgets(
    'select all uses the full filter and Android back clears selection',
    (tester) async {
      final gallery =
          FakeGallery()
            ..items = [media(1, video: true)]
            ..selectionItems = List.generate(
              GalleryClient.selectionPageSize + 1,
              (i) => media(i + 1, video: true),
            );
      addTearDown(gallery.events.close);
      await tester.pumpWidget(
        NuviaApp(
          preferences: PreferencesController(channel: channel),
          gallery: gallery,
        ),
      );
      await tester.pumpAndSettle();
      await tester.tap(find.byKey(const ValueKey(GalleryMediaType.videos)));
      await tester.pumpAndSettle();
      final tile = find.byKey(ValueKey(gallery.items.first.uri));
      await tester.longPress(tile);
      await tester.pumpAndSettle();
      expect(find.text('1 selected'), findsOneWidget);
      expect(gallery.opened, isNull);
      await tester.tap(find.byTooltip('Organize selection'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Select all matching items'));
      await tester.pumpAndSettle();
      expect(gallery.selectionFilters.map((filter) => filter.type), [
        GalleryMediaType.videos,
        GalleryMediaType.videos,
      ]);
      expect(
        find.text('${GalleryClient.selectionPageSize + 1} selected'),
        findsOneWidget,
      );
      await tester.binding.handlePopRoute();
      await tester.pumpAndSettle();
      expect(find.byTooltip('Clear selection'), findsNothing);
      await tester.tap(tile);
      expect(gallery.opened, gallery.items.first.uri);
    },
  );

  testWidgets(
    'batch deletion awaits app confirmation and keeps unconfirmed items selected',
    (tester) async {
      final gallery = FakeGallery()..items = [media(2), media(1)];
      addTearDown(gallery.events.close);
      await tester.pumpWidget(
        NuviaApp(
          preferences: PreferencesController(channel: channel),
          gallery: gallery,
        ),
      );
      await tester.pumpAndSettle();
      await tester.longPress(find.byKey(ValueKey(gallery.items.first.uri)));
      await tester.tap(find.byKey(ValueKey(gallery.items.last.uri)));
      await tester.pumpAndSettle();
      final share = tester.getRect(find.byIcon(Icons.share_outlined));
      final remove = tester.getRect(find.byTooltip('Remove selected media'));
      final shareButton = tester.getRect(
        find.ancestor(
          of: find.byIcon(Icons.share_outlined),
          matching: find.byType(IconButton),
        ),
      );
      expect(shareButton.contains(share.center), isTrue);
      expect(shareButton.width, greaterThanOrEqualTo(48));
      expect(remove.width, greaterThanOrEqualTo(48));
      expect(remove.left - shareButton.right, 18);

      Future<void> chooseDelete() async {
        await tester.tap(find.byTooltip('Remove selected media'));
        await tester.pumpAndSettle();
        await tester.tap(find.text('Delete permanently'));
        await tester.pumpAndSettle();
      }

      await chooseDelete();
      expect(gallery.actions, isEmpty);
      await tester.tap(find.text('Cancel'));
      await tester.pumpAndSettle();
      expect(gallery.actions, isEmpty);
      expect(find.text('2 selected'), findsOneWidget);

      gallery.actionResult = (
        status: 'cancelled',
        changed: [],
        skipped: 0,
        failed: 0,
        shared: 0,
      );
      await chooseDelete();
      await tester.tap(find.text('Delete permanently'));
      await tester.pumpAndSettle();
      expect(gallery.actions.single.$1, MediaAction.delete);
      expect(gallery.actions.single.$2.length, 2);
      expect(find.text('2 selected'), findsOneWidget);

      gallery.actionResult = (
        status: 'completed',
        changed: [gallery.items.first.uri],
        skipped: 0,
        failed: 1,
        shared: 0,
      );
      await chooseDelete();
      await tester.tap(find.text('Delete permanently'));
      await tester.pumpAndSettle();
      expect(find.text('1 selected'), findsOneWidget);
    },
  );

  testWidgets('vault folder and top pull follow the native entrance mode', (
    tester,
  ) async {
    final privacy = FakePrivacy();
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    await tester.pumpWidget(
      NuviaApp(preferences: prefs, gallery: FakeGallery(), privacy: privacy),
    );
    await tester.pumpAndSettle();
    Future<void> openPrivacy() async {
      await tapSetting(tester, 'Private Vault');
    }

    final empty = find.text('No photos or videos yet');
    await tester.dragFrom(tester.getCenter(empty), const Offset(0, 150));
    expect(privacy.routes, isEmpty);

    await tester.tap(find.byKey(const ValueKey('dock-Albums')));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Private'));
    await tester.pumpAndSettle();
    expect(privacy.routes, ['folder']);

    privacy.next = VaultEntrance.hidden;
    await tester.tap(find.byKey(const ValueKey('dock-Settings')));
    await tester.pumpAndSettle();
    await openPrivacy();
    await tester.tap(find.byKey(const ValueKey('dock-Albums')));
    await tester.pumpAndSettle();
    expect(find.text('Private'), findsNothing);
    await tester.tap(find.byKey(const ValueKey('dock-Photos')));
    await tester.pumpAndSettle();
    final pull = await tester.startGesture(tester.getCenter(empty));
    await pull.moveBy(const Offset(0, 150));
    expect(privacy.routes, ['folder', 'settings']);
    await pull.up();
    await tester.pumpAndSettle();
    expect(privacy.routes, ['folder', 'settings', 'hidden']);

    await tester.tap(find.byTooltip('Search photos'));
    await tester.pumpAndSettle();
    await tester.dragFrom(tester.getCenter(empty), const Offset(0, 150));
    expect(privacy.routes, ['folder', 'settings', 'hidden']);
    await tester.tap(find.byTooltip('Close search'));
    privacy.next = VaultEntrance.both;
    await tester.tap(find.byKey(const ValueKey('dock-Settings')));
    await tester.pumpAndSettle();
    await openPrivacy();
    await tester.tap(find.byKey(const ValueKey('dock-Albums')));
    await tester.pumpAndSettle();
    expect(find.text('Private'), findsOneWidget);
  });

  test(
    'vault pull rejects non-top, short, sideways and multi-touch gestures',
    () {
      final pull = VaultPull();
      const start = Offset(40, 100);
      const end = Offset(45, 250);
      pull.down(1, start, eligible: false);
      expect(pull.up(1, end, eligible: true), isFalse);
      pull.down(1, start, eligible: true);
      expect(pull.up(1, const Offset(40, 190), eligible: true), isFalse);
      pull.down(1, start, eligible: true);
      pull.move(1, const Offset(120, 120));
      expect(pull.up(1, end, eligible: true), isFalse);
      pull.down(1, start, eligible: true);
      pull.down(2, start, eligible: true);
      expect(pull.up(2, end, eligible: true), isFalse);
      expect(pull.up(1, end, eligible: true), isFalse);
      pull.down(1, start, eligible: true);
      expect(pull.up(1, end, eligible: true), isTrue);
    },
  );

  testWidgets('vault pull respects scroll and selection', (tester) async {
    final privacy = FakePrivacy()..mode = VaultEntrance.hidden;
    final gallery = FakeGallery();
    gallery.items = List.generate(45, (i) => media(i + 1));
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    await tester.pumpWidget(
      NuviaApp(preferences: prefs, gallery: gallery, privacy: privacy),
    );
    await tester.pumpAndSettle();
    final timeline = find.byKey(const PageStorageKey('media-timeline'));
    Offset origin() => tester.getTopLeft(timeline) + const Offset(40, 24);

    await tester.dragFrom(origin(), const Offset(0, 160));
    await tester.pumpAndSettle();
    expect(privacy.routes, ['hidden']);

    await tester.longPress(find.byKey(ValueKey(gallery.items.first.uri)));
    await tester.pumpAndSettle();
    await tester.dragFrom(origin(), const Offset(0, 160));
    await tester.pumpAndSettle();
    expect(privacy.routes, ['hidden']);
    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();

    await tester.dragFrom(origin(), const Offset(0, -480));
    await tester.pumpAndSettle();
    await tester.dragFrom(origin(), const Offset(0, 160));
    await tester.pumpAndSettle();
    expect(privacy.routes, ['hidden']);
  });

  testWidgets('a pending vault mode keeps the folder hidden', (tester) async {
    final initial = Completer<VaultEntrance>();
    final privacy = FakePrivacy(initial: initial.future);
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    await tester.pumpWidget(
      NuviaApp(preferences: prefs, gallery: FakeGallery(), privacy: privacy),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('dock-Albums')));
    await tester.pumpAndSettle();
    expect(find.text('Private'), findsNothing);
    initial.complete(VaultEntrance.hidden);
    await tester.pumpAndSettle();
    expect(find.text('Private'), findsNothing);
  });

  testWidgets('back leaves selection before search and reset preserves query', (
    tester,
  ) async {
    final gallery =
        FakeGallery()..items = List.generate(12, (i) => media(i + 1));
    final prefs = PreferencesController(channel: channel)..reduceMotion = true;
    await tester.pumpWidget(
      NuviaApp(preferences: prefs, gallery: gallery, privacy: FakePrivacy()),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.byTooltip('Search photos'));
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(TextField), 'Photo');
    await tester.pump(const Duration(milliseconds: 300));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey(GalleryMediaType.photos)));
    await tester.pumpAndSettle();
    expect(gallery.lastFilter?.type, GalleryMediaType.photos);
    await tester.tap(find.byTooltip('Reset filters (1 active)'));
    await tester.pumpAndSettle();
    expect(gallery.lastFilter?.type, GalleryMediaType.all);
    expect(gallery.lastFilter?.search, 'Photo');
    await tester.longPress(find.byKey(ValueKey(gallery.items.first.uri)));
    await tester.pumpAndSettle();
    expect(find.text('1 selected'), findsOneWidget);
    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();
    expect(find.text('1 selected'), findsNothing);
    expect(find.byType(TextField), findsOneWidget);
    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();
    expect(find.byType(TextField), findsNothing);
  });

  testWidgets('timeline month jump reuses loaded rows', (tester) async {
    final gallery = FakeGallery();
    final recent = DateTime(2025, 9, 1);
    final earlier = DateTime(2024, 4, 1);
    gallery.items = [
      for (var i = 1; i <= 36; i++)
        MediaItem.fromMap({
          ...mediaRow(i),
          'added': (i <= 18 ? recent : earlier).millisecondsSinceEpoch ~/ 1000,
        }),
    ];
    final prefs =
        PreferencesController(channel: channel)
          ..reduceMotion = true
          ..galleryGrouping = GalleryGrouping.month;
    await tester.pumpWidget(
      NuviaApp(preferences: prefs, gallery: gallery, privacy: FakePrivacy()),
    );
    await tester.pumpAndSettle();
    final dateButton = find.byTooltip('Jump to date');
    final timeline = tester.widget<CustomScrollView>(
      find.byKey(const PageStorageKey('media-timeline')),
    );
    expect(timeline.controller!.offset, 0);
    expect(dateButton, findsOneWidget);
    expect(
      find.descendant(of: dateButton, matching: find.byType(Text)),
      findsNothing,
    );

    await tester.tap(dateButton);
    await tester.pumpAndSettle();
    await tester.tap(find.text('Jump to 2024'));
    await tester.pumpAndSettle();
    expect(timeline.controller!.offset, greaterThan(0));
    expect(
      find.descendant(of: dateButton, matching: find.byType(Text)),
      findsNothing,
    );
    expect(gallery.pageCalls, 1);
  });

  test('loads defaults for unknown stored values', () async {
    stored['appearance'] = 'unknown';
    final prefs = PreferencesController(channel: channel);
    await prefs.load();
    expect(prefs.appearance, Appearance.system);
  });
}

Map<Object?, Object?> mediaRow(int id, {bool video = false}) => {
  'uri':
      'content://media/external_primary/${video ? 'video' : 'images'}/media/$id',
  'id': id,
  'added': 10,
  'video': video,
  'name': video ? 'Clip $id' : 'Photo $id',
  'duration': video ? 12000 : null,
};

MediaItem media(int id, {bool video = false}) =>
    MediaItem.fromMap(mediaRow(id, video: video));

class FakeGallery extends GalleryClient {
  AccessMode mode = AccessMode.full;
  final events = StreamController<void>.broadcast(sync: true);
  List<MediaItem> items = [];
  List<MediaItem> selectionItems = [];
  final selectionFilters = <GalleryFilter>[];
  final actions = <(MediaAction, List<MediaIdentity>)>[];
  MediaActionResult actionResult = (
    status: 'completed',
    changed: [],
    skipped: 0,
    failed: 0,
    shared: 0,
  );
  List<DeviceAlbum> deviceAlbums = [];
  String? opened;
  int? openedThumbnailEdge;
  Map<String, double>? openedOrigin;
  GallerySort? openedSort;
  AlbumKey? openedAlbum;
  GalleryFilter? openedFilter;
  GalleryFilter? lastFilter;
  final cancelled = <int>[];
  Future<List<MediaItem>>? searchDelay;
  String? delayedSearch;
  AlbumKey? album;
  int? lastAfter;
  GallerySort? lastSort;
  int pageCalls = 0;
  int albumCalls = 0;
  Future<List<MediaItem>>? delayedPage;
  MediaItem? windowAnchor;
  bool deleteWindowAnchor = false;

  @override
  Stream<void> get changes => events.stream;
  @override
  Future<GalleryAccess> access({bool request = false}) async {
    if (request) mode = AccessMode.limited;
    return (mode: mode, settings: false);
  }

  @override
  Future<void> clearThumbnails() async {}
  @override
  Future<void> cancelQuery(int request) async {
    cancelled.add(request);
  }

  @override
  Future<void> cancelThumbnail(int request) async {}
  @override
  Future<List<DeviceAlbum>> albums(
    int request, {
    bool hideVideos = false,
  }) async {
    albumCalls++;
    return deviceAlbums;
  }

  @override
  Future<Uint8List?> thumbnail(
    int request,
    MediaItem item,
    int edge, {
    ThumbnailPriority priority = ThumbnailPriority.visible,
  }) async => null;
  @override
  Future<void> open(
    MediaItem item, {
    GallerySort sort = GallerySort.addedNewest,
    AlbumKey? album,
    GalleryFilter filter = allGalleryItems,
    int? thumbnailEdge,
    Map<String, double>? origin,
  }) async {
    openedFilter = filter;
    opened = item.uri;
    openedThumbnailEdge = thumbnailEdge;
    openedOrigin = origin;
    openedSort = sort;
    openedAlbum = album;
  }

  @override
  Future<List<MediaItem>> page(
    int request, {
    MediaItem? after,
    AlbumKey? album,
    GallerySort sort = GallerySort.addedNewest,
    bool before = false,
    GalleryFilter filter = allGalleryItems,
  }) async {
    lastFilter = filter;
    pageCalls++;
    if (filter.search == delayedSearch && searchDelay != null) {
      return searchDelay!;
    }
    lastAfter = after?.id;
    lastSort = sort;
    this.album = album;
    final delayed = delayedPage;
    if (delayed != null) return delayed;
    final index =
        after == null ? -1 : items.indexWhere((item) => item.uri == after.uri);
    final candidates =
        before ? items.take(index).toList().reversed : items.skip(index + 1);
    return candidates.take(GalleryClient.pageSize).toList();
  }

  @override
  Future<bool> supportsTrash() async => true;

  @override
  Future<MediaActionResult> manageMedia(
    int request,
    MediaAction action,
    List<MediaIdentity> items,
  ) async {
    actions.add((action, items));
    return actionResult;
  }

  @override
  Future<List<SelectionPageItem>> selectionPage(
    int request, {
    SelectionPageItem? after,
    AlbumKey? album,
    required GalleryFilter filter,
    SelectionDates? section,
  }) async {
    selectionFilters.add(filter);
    final start =
        after == null
            ? 0
            : selectionItems.indexWhere((item) => item.id == after.id) + 1;
    return selectionItems
        .skip(start)
        .take(GalleryClient.selectionPageSize)
        .map(
          (item) => (
            identity: item.identity,
            id: item.id,
            video: item.video,
            orderValue: item.orderValue,
          ),
        )
        .toList();
  }

  @override
  Future<GalleryWindow> window(
    int request,
    MediaItem pivot, {
    required GallerySort sort,
    AlbumKey? album,
    GalleryFilter filter = allGalleryItems,
  }) async {
    lastFilter = filter;
    windowAnchor = pivot;
    final index = items.indexWhere((item) => item.uri == pivot.uri);
    if (deleteWindowAnchor) items.removeAt(index);
    return (
      before:
          items
              .take(index)
              .toList()
              .reversed
              .take(GalleryClient.pageSize)
              .toList(),
      after: items.skip(index).take(GalleryClient.pageSize).toList(),
    );
  }
}

class FakePrivacy extends PrivacyClient {
  FakePrivacy({this.initial});

  final Future<VaultEntrance>? initial;
  VaultEntrance mode = VaultEntrance.folder;
  VaultEntrance? next;
  final routes = <String>[];

  @override
  Future<VaultEntrance> entrance() async {
    final pending = initial;
    return pending == null ? mode : await pending;
  }

  @override
  Future<void> open({bool settings = false, bool hidden = false}) async {
    routes.add(
      settings
          ? 'settings'
          : hidden
          ? 'hidden'
          : 'folder',
    );
    if (settings && next != null) mode = next!;
  }
}
