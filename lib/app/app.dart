import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import '../media/gallery_client.dart';
import '../media/gallery_session.dart';
import '../screens/albums_screen.dart';
import '../screens/photos_screen.dart';
import '../screens/settings_screen.dart';
import 'preferences.dart';
import 'privacy.dart';
import 'theme.dart';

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
      final accent = preferences.dynamicColor ? preferences.systemAccent : null;
      return MaterialApp(
        title: 'Nuvia',
        localizationsDelegates: GlobalMaterialLocalizations.delegates,
        supportedLocales: [
          const Locale('en'),
          for (final code in kMaterialSupportedLanguages)
            if (code != 'en') Locale(code),
          const Locale.fromSubtags(languageCode: 'zh', scriptCode: 'Hant'),
          const Locale('pt', 'PT'),
        ],
        debugShowCheckedModeBanner: false,
        theme: NuviaTheme.build(Brightness.light, accent: accent),
        darkTheme: NuviaTheme.build(
          Brightness.dark,
          amoled: preferences.appearance == Appearance.amoled,
          accent: accent,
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

class _NuviaShellState extends State<NuviaShell> {
  int selected = 0;
  late final _library = GallerySession(widget.gallery);
  late final _privacy = VaultEntryController(widget.privacy);

  @override
  void initState() {
    super.initState();
    unawaited(_privacy.refresh());
  }

  @override
  void dispose() {
    _library.dispose();
    _privacy.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final reduced =
        widget.preferences.reduceMotion ||
        MediaQuery.disableAnimationsOf(context);
    return Scaffold(
      body: ListenableBuilder(
        listenable: _privacy,
        builder:
            (context, _) => IndexedStack(
              index: selected,
              children: [
                PhotosScreen(
                  session: _library,
                  preferences: widget.preferences,
                  active: selected == 0,
                  onVaultPull:
                      _privacy.enablesPull
                          ? () => unawaited(_privacy.open(hidden: true))
                          : null,
                ),
                AlbumsScreen(
                  session: _library,
                  density: widget.preferences.density,
                  active: selected == 1,
                  onOpenVault:
                      _privacy.showsFolder
                          ? () => unawaited(_privacy.open())
                          : null,
                ),
                SettingsScreen(
                  preferences: widget.preferences,
                  onAppLockSettings:
                      () => unawaited(widget.privacy.appLockSettings()),
                  onPrivacySettings:
                      () => unawaited(_privacy.open(settings: true)),
                ),
              ],
            ),
      ),
      bottomNavigationBar: SafeArea(
        top: false,
        child: Container(
          decoration: BoxDecoration(
            color: scheme.surfaceContainerLow,
            border: Border(
              top: BorderSide(
                color: scheme.outlineVariant.withValues(alpha: .4),
              ),
            ),
          ),
          child: Row(
            children: List.generate(3, (index) {
              final item =
                  [
                    (
                      Icons.photo_library_outlined,
                      Icons.photo_library_rounded,
                      'Photos',
                    ),
                    (
                      Icons.grid_view_outlined,
                      Icons.grid_view_rounded,
                      'Albums',
                    ),
                    (Icons.tune_outlined, Icons.tune_rounded, 'Settings'),
                  ][index];
              final active = selected == index;
              return Expanded(
                child: Semantics(
                  selected: active,
                  button: true,
                  excludeSemantics: true,
                  onTap: () => setState(() => selected = index),
                  label: item.$3,
                  child: InkWell(
                    onTap: () => setState(() => selected = index),
                    child: SizedBox(
                      height: 64,
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          AnimatedContainer(
                            duration:
                                reduced
                                    ? Duration.zero
                                    : const Duration(milliseconds: 180),
                            curve: Curves.easeOut,
                            padding: const EdgeInsets.symmetric(
                              horizontal: 12,
                              vertical: 3,
                            ),
                            decoration: BoxDecoration(
                              color:
                                  active
                                      ? scheme.primary.withValues(alpha: .10)
                                      : Colors.transparent,
                              borderRadius: BorderRadius.circular(8),
                            ),
                            child: Icon(
                              active ? item.$2 : item.$1,
                              size: 22,
                              color:
                                  active
                                      ? scheme.primary
                                      : scheme.onSurfaceVariant,
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            item.$3,
                            style: Theme.of(
                              context,
                            ).textTheme.labelSmall?.copyWith(
                              color:
                                  active
                                      ? scheme.onSurface
                                      : scheme.onSurfaceVariant,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),
              );
            }),
          ),
        ),
      ),
    );
  }
}
