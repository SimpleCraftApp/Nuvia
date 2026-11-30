import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import '../media/gallery_client.dart';
import '../media/gallery_session.dart';
import '../screens/albums_screen.dart';
import '../screens/photos_screen.dart';
import '../screens/settings_screen.dart';
import '../widgets/navigation_dock.dart';
import '../widgets/gallery_dock_visibility.dart';
import 'preferences.dart';
import 'privacy.dart';
import 'theme.dart';
import 'fluid_motion.dart';
import 'haptics.dart';

class NuviaApp extends StatelessWidget {
  const NuviaApp({
    super.key,
    required this.preferences,
    this.gallery = const GalleryClient(),
    this.privacy = const PrivacyClient(),
  });
  final PreferencesController preferences;
  final GalleryClient gallery;
  final PrivacyClient privacy;

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: preferences,
    builder: (context, _) {
      final accent = preferences.accent;
      final font = preferences.interfaceFont;
      final scale = preferences.interfaceScale / 100;
      return MaterialApp(
        title: 'Nuvia',
        locale: preferences.english ? const Locale('en') : null,
        builder: (context, child) {
          final media = MediaQuery.of(context);
          final disable = switch (preferences.motion) {
            AppMotion.minimal || AppMotion.reduced => true,
            _ => media.disableAnimations,
          };
          return MediaQuery(
            data: media.copyWith(disableAnimations: disable),
            child: NuviaHaptics(
              enabled: preferences.hapticFeedback,
              child: Listener(
                onPointerDown: NuviaFluidMotion.capture,
                child: child!,
              ),
            ),
          );
        },
        localizationsDelegates: GlobalMaterialLocalizations.delegates,
        supportedLocales: [
          const Locale('en'),
          for (final code in kMaterialSupportedLanguages)
            if (code != 'en') Locale(code),
          const Locale.fromSubtags(languageCode: 'zh', scriptCode: 'Hant'),
          const Locale('pt', 'PT'),
        ],
        debugShowCheckedModeBanner: false,
        themeAnimationDuration: NuviaMotion.duration(
          NuviaMotion.reduced(context, preferences.reduceMotion),
          NuviaMotion.theme,
        ),
        themeAnimationCurve: NuviaMotion.settle,
        theme: NuviaTheme.build(
          Brightness.light,
          accent: accent,
          font: font,
          scale: scale,
        ),
        darkTheme: NuviaTheme.build(
          Brightness.dark,
          amoled: preferences.appearance == Appearance.amoled,
          accent: accent,
          font: font,
          scale: scale,
        ),
        themeMode: switch (preferences.appearance) {
          Appearance.system => ThemeMode.system,
          Appearance.light => ThemeMode.light,
          Appearance.dark || Appearance.amoled => ThemeMode.dark,
        },
        home: NuviaShell(
          preferences: preferences,
          gallery: gallery,
          privacy: privacy,
        ),
      );
    },
  );
}

class NuviaShell extends StatefulWidget {
  const NuviaShell({
    super.key,
    required this.preferences,
    required this.gallery,
    required this.privacy,
  });
  final PreferencesController preferences;
  final GalleryClient gallery;
  final PrivacyClient privacy;
  @override
  State<NuviaShell> createState() => _NuviaShellState();
}

class _NuviaShellState extends State<NuviaShell>
    with SingleTickerProviderStateMixin {
  late final _arrival = AnimationController(
    vsync: this,
    duration: NuviaMotion.navigation,
    value: 1,
  );
  double _direction = 1;
  final _dockVisibility = GalleryDockVisibility();
  late int selected = widget.preferences.startupIndex;
  late bool _settingsVisited = selected == 2;
  late final _library = GallerySession(widget.gallery);
  late final _privacy = VaultEntryController(widget.privacy);

  @override
  void initState() {
    super.initState();
    widget.preferences.rememberTab(selected);
    _library.addListener(_showDockWithoutLibrary);
    unawaited(_privacy.refresh());
  }

  void _showDockWithoutLibrary() {
    if (!_library.allowed && !_library.checking) _dockVisibility.show();
  }

  @override
  void dispose() {
    _library.removeListener(_showDockWithoutLibrary);
    _arrival.dispose();
    _dockVisibility.dispose();
    _library.dispose();
    _privacy.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final autoHide =
        !widget.preferences.navigation.disableAutoHide &&
        !MediaQuery.accessibleNavigationOf(context);
    final reduced = NuviaMotion.reduced(
      context,
      widget.preferences.reduceMotion,
    );
    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: NuviaTheme.systemBars(scheme),
      child: Scaffold(
        extendBody: true,
        body: AnimatedBuilder(
          animation: _arrival,
          builder: (context, child) {
            final travel =
                reduced
                    ? 0.0
                    : 1 - NuviaMotion.settle.transform(_arrival.value);
            return FractionalTranslation(
              translation: Offset(travel * _direction * 0.025, 0),
              transformHitTests: false,
              child: child,
            );
          },
          child: ListenableBuilder(
            listenable: _privacy,
            builder:
                (context, _) => IndexedStack(
                  index: selected,
                  children: [
                    PhotosScreen(
                      session: _library,
                      preferences: widget.preferences,
                      active: selected == 0,
                      dockVisibility: autoHide ? _dockVisibility : null,
                      onVaultPull:
                          _privacy.enablesPull
                              ? () => unawaited(_privacy.open(hidden: true))
                              : null,
                    ),
                    AlbumsScreen(
                      session: _library,
                      preferences: widget.preferences,
                      density: widget.preferences.density,
                      active: selected == 1,
                      dockVisibility: autoHide ? _dockVisibility : null,
                      reducedMotion: widget.preferences.reduceMotion,
                      onOpenVault:
                          _privacy.showsFolder
                              ? () => unawaited(_privacy.open())
                              : null,
                    ),
                    if (!_settingsVisited)
                      const SizedBox()
                    else
                      SettingsScreen(
                        active: selected == 2,
                        onBackup: () => unawaited(widget.privacy.backups()),
                        preferences: widget.preferences,
                        onAppLockSettings:
                            () => unawaited(widget.privacy.appLockSettings()),
                        onPrivacySettings:
                            () => unawaited(_privacy.open(settings: true)),
                      ),
                  ],
                ),
          ),
        ),
        bottomNavigationBar: AdaptiveGalleryDock(
          visibility: _dockVisibility,
          enabled:
              selected != 2 &&
              autoHide &&
              MediaQuery.viewInsetsOf(context).bottom == 0,
          reduced: reduced,
          child: NuviaNavigationDock(
            preferences: widget.preferences.navigation,
            selected: selected,
            reducedMotion: reduced,
            onDestinationSelected: (index) {
              if (index != selected) {
                _dockVisibility.show();
                NuviaHaptics.feedback(context);
                final rtl = Directionality.of(context) == TextDirection.rtl;
                _direction = (index > selected) != rtl ? 1 : -1;
                widget.preferences.rememberTab(index);
                setState(() {
                  selected = index;
                  if (index == 2) _settingsVisited = true;
                });
                if (reduced) {
                  _arrival.value = 1;
                } else {
                  _arrival.forward(from: _arrival.isAnimating ? 0.55 : 0);
                }
              }
            },
          ),
        ),
      ),
    );
  }
}
