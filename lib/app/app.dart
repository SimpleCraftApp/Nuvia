import 'dart:async';

import 'package:flutter/material.dart';
import 'adaptive_window.dart';
import 'package:flutter/foundation.dart' show kProfileMode;
import 'package:flutter/services.dart';
import '../l10n/localization.dart';
import '../media/gallery_client.dart';
import '../media/gallery_session.dart';
import '../screens/albums_screen.dart';
import '../screens/photos_screen.dart';
import '../screens/settings_screen.dart';
import '../widgets/navigation_dock.dart';
import '../widgets/gallery_dock_visibility.dart';
import '../widgets/tab_swipe.dart';
import 'preferences.dart';
import 'interface_preferences.dart';
import 'performance_diagnostics.dart';
import 'privacy.dart';
import 'theme.dart';
import 'fluid_motion.dart';
import 'haptics.dart';

class NuviaApp extends StatefulWidget {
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
  State<NuviaApp> createState() => _NuviaAppState();
}

class _NuviaAppState extends State<NuviaApp> with WidgetsBindingObserver {
  (int?, InterfaceFont, double)? _style;
  bool? _amoled;
  ThemeData? _light;
  ThemeData? _dark;

  PreferencesController get preferences => widget.preferences;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      unawaited(preferences.refreshLanguage());
    }
  }

  @override
  void didChangeLocales(List<Locale>? locales) {
    unawaited(preferences.refreshLanguage());
  }

  void _resolveThemes(
    int? accent,
    InterfaceFont font,
    double scale,
    bool amoled,
  ) {
    final style = (accent, font, scale);
    final changed = style != _style;
    if (changed) {
      _light = NuviaTheme.build(
        Brightness.light,
        accent: accent,
        font: font,
        scale: scale,
      );
      _style = style;
    }
    if (changed || amoled != _amoled) {
      _dark = NuviaTheme.build(
        Brightness.dark,
        amoled: amoled,
        accent: accent,
        font: font,
        scale: scale,
      );
      _amoled = amoled;
    }
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: preferences,
    builder: (context, _) {
      final accent = preferences.accent;
      final font = preferences.interfaceFont;
      final scale = preferences.interfaceScale / 100;
      _resolveThemes(
        accent,
        font,
        scale,
        preferences.appearance == Appearance.amoled,
      );
      return MaterialApp(
        title: 'Nuvia',
        locale: nuviaLocale(preferences.language),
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
                child: NuviaDisplayRegion(child: child!),
              ),
            ),
          );
        },
        localizationsDelegates: AppLocalizations.localizationsDelegates,
        supportedLocales: nuviaSupportedLocales,
        localeListResolutionCallback: resolveNuviaLocale,
        debugShowCheckedModeBanner: false,
        themeAnimationDuration: NuviaMotion.duration(
          NuviaMotion.reduced(context, preferences.reduceMotion),
          NuviaMotion.theme,
        ),
        themeAnimationCurve: NuviaMotion.settle,
        theme: _light,
        darkTheme: _dark,
        themeMode: switch (preferences.appearance) {
          Appearance.system => ThemeMode.system,
          Appearance.light => ThemeMode.light,
          Appearance.dark || Appearance.amoled => ThemeMode.dark,
        },
        home: NuviaShell(
          preferences: preferences,
          gallery: widget.gallery,
          privacy: widget.privacy,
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
  final _position = ValueNotifier<double?>(null);
  void _selectTab(int index, {bool swipe = false}) {
    _position.value = null;
    if (index == selected) return;
    _dockVisibility.show();
    NuviaHaptics.feedback(context);
    _direction =
        (index > selected) != (Directionality.of(context) == TextDirection.rtl)
            ? 1
            : -1;
    widget.preferences.rememberTab(index);
    setState(() {
      selected = index;
      _visited.add(index);
    });
    if (swipe ||
        NuviaMotion.reduced(context, widget.preferences.reduceMotion)) {
      _arrival.value = 1;
    } else {
      _arrival.forward(from: _arrival.isAnimating ? 0.55 : 0);
    }
  }

  final _dockVisibility = GalleryDockVisibility();
  int _backupRevision = 0;

  Future<void> _openLocalBackup() async {
    try {
      const platform = MethodChannel('com.simplecraft.nuvia/platform');
      final changed = await platform.invokeMethod<bool>('openLocalBackup');
      if (!mounted || changed != true) return;
      await widget.preferences.load();
      if (mounted) setState(() => _backupRevision++);
    } on PlatformException {
      // The existing gallery and preferences remain available.
    } on MissingPluginException {
      // Desktop previews have no Android backup screen.
    }
  }

  late int selected = widget.preferences.startupIndex;
  late final _visited = <int>{selected};
  late final _library = GallerySession(widget.gallery);
  late final _privacy = VaultEntryController(widget.privacy);

  @override
  void initState() {
    super.initState();
    widget.preferences.rememberTab(selected);
    _library.addListener(_showDockWithoutLibrary);
    // Entrance presentation is optional. Native authorization remains on the
    // original path and the first frame need not compete with a Vault read.
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      unawaited(_privacy.refresh());
      if (kProfileMode) {
        PerformanceDiagnostics.instance.noteLaunch('flutterFirstFrame');
      }
    });
  }

  void _showDockWithoutLibrary() {
    if (!_library.allowed && !_library.checking) _dockVisibility.show();
  }

  @override
  void dispose() {
    _library.removeListener(_showDockWithoutLibrary);
    _position.dispose();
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
                (context, _) => TabSwipe(
                  progress: _position,
                  reduced: reduced,
                  select: (index) => _selectTab(index, swipe: true),
                  visit: (index) {
                    _dockVisibility.show();
                    if (!_visited.contains(index)) {
                      setState(() => _visited.add(index));
                    }
                  },
                  index: selected,
                  children: [
                    if (!_visited.contains(0))
                      const SizedBox()
                    else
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
                    if (!_visited.contains(1))
                      const SizedBox()
                    else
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
                    if (!_visited.contains(2))
                      const SizedBox()
                    else
                      SettingsScreen(
                        active: selected == 2,
                        onBackup: () => unawaited(widget.privacy.backups()),
                        onGalleryBackup: () => unawaited(_openLocalBackup()),
                        backupRevision: _backupRevision,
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
          child: ValueListenableBuilder<double?>(
            valueListenable: _position,
            builder:
                (context, page, _) => NuviaNavigationDock(
                  progress: page,
                  preferences: widget.preferences.navigation,
                  selected: selected,
                  reducedMotion: reduced,
                  onDestinationSelected: _selectTab,
                ),
          ),
        ),
      ),
    );
  }
}
