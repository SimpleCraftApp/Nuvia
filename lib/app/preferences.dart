import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import '../media/gallery_options.dart';
import 'interface_preferences.dart';
import 'navigation_preferences.dart';

enum Appearance { system, light, dark, amoled }

enum GalleryDensity { comfortable, compact }

enum AppMotion { system, full, reduced, minimal }

enum StartupTab { photos, albums, last }

enum GalleryLabel { filenames, durations, animatedBadges, headings }

/// Local Android preferences. The channel is injectable for widget tests.
class PreferencesController extends ChangeNotifier {
  PreferencesController({MethodChannel? channel})
    : _channel = channel ?? const MethodChannel('com.aylinlabs.nuvia/platform');

  final MethodChannel _channel;
  Appearance appearance = Appearance.system;
  GalleryDensity density = GalleryDensity.comfortable;
  bool reduceMotion = false;
  bool hapticFeedback = true;
  bool dynamicColor = false;
  AppMotion motion = AppMotion.system;
  StartupTab startup = StartupTab.photos;
  int lastTab = 0;
  bool english = false;
  int accentRgb = -1;
  Set<GalleryLabel> labels = {
    GalleryLabel.durations,
    GalleryLabel.animatedBadges,
    GalleryLabel.headings,
  };
  int? systemAccent;
  int? get accent =>
      dynamicColor
          ? systemAccent
          : accentRgb < 0
          ? null
          : 0xff000000 | accentRgb;
  int get startupIndex => switch (startup) {
    StartupTab.photos => 0,
    StartupTab.albums => 1,
    StartupTab.last => lastTab,
  };
  GallerySort gallerySort = GallerySort.addedNewest;
  GalleryGrouping galleryGrouping = GalleryGrouping.none;
  int galleryColumns = 3;
  NavigationPreferences navigation = NavigationPreferences.defaults;
  InterfaceFont interfaceFont = InterfaceFont.manrope;
  int interfaceScale = 100;

  Future<void> load() async {
    try {
      final values = await _channel.invokeMapMethod<String, dynamic>(
        'loadPreferences',
      );
      if (values == null) return;
      _restore(values);
    } on PlatformException {
      // Local defaults keep the gallery usable if the platform is unavailable.
    } on MissingPluginException {
      // Desktop previews have no native store.
    }
  }

  void _restore(Map<String, dynamic> values) {
    appearance =
        Appearance.values
            .where((v) => v.name == values['appearance'])
            .firstOrNull ??
        Appearance.system;
    density =
        GalleryDensity.values
            .where((v) => v.name == values['density'])
            .firstOrNull ??
        GalleryDensity.comfortable;
    gallerySort =
        GallerySort.values
            .where((sort) => sort.name == values['gallerySort'])
            .firstOrNull ??
        GallerySort.addedNewest;
    galleryGrouping =
        GalleryGrouping.values
            .where((group) => group.name == values['galleryGrouping'])
            .firstOrNull ??
        GalleryGrouping.none;
    interfaceFont = InterfaceFont.restore(values['interfaceFont']);
    interfaceScale = restoreInterfaceScale(values['interfaceScale']);
    final dock = values['navigationBar'];
    navigation =
        dock is Map
            ? NavigationPreferences.fromMap(dock)
            : NavigationPreferences.defaults;
    final columns = values['galleryColumns'];
    galleryColumns = columns is int ? columns.clamp(2, 5) : 3;
    reduceMotion = values['reduceMotion'] == true;
    hapticFeedback = values['hapticFeedback'] != false;
    dynamicColor = values['dynamicColor'] == true;
    systemAccent = values['systemAccent'] as int?;
    motion =
        AppMotion.values.where((v) => v.name == values['motion']).firstOrNull ??
        (reduceMotion ? AppMotion.reduced : AppMotion.system);
    reduceMotion = motion == AppMotion.reduced || motion == AppMotion.minimal;
    english = values['language'] == 'en';
    startup =
        StartupTab.values
            .where((v) => v.name == values['startup'])
            .firstOrNull ??
        StartupTab.photos;
    lastTab = values['lastTab'] == 1 ? 1 : 0;
    final rgb = values['accentRgb'];
    accentRgb = rgb is int && rgb >= 0 && rgb <= 0xffffff ? rgb : -1;
    labels = {
      if (values['showFilenames'] == true) GalleryLabel.filenames,
      if (values['showDurations'] != false) GalleryLabel.durations,
      if (values['showAnimatedBadges'] != false) GalleryLabel.animatedBadges,
      if (values['showHeadings'] != false) GalleryLabel.headings,
    };
    notifyListeners();
  }

  Future<void> _save(String key, Object value) async {
    try {
      await _channel.invokeMethod<void>('savePreference', {
        'key': key,
        'value': value,
      });
    } on PlatformException {
      // Keep the current session usable if persistence fails.
    } on MissingPluginException {
      // A platform implementation is optional for previews.
    }
  }

  Future<void> setInterfaceFont(InterfaceFont value) async {
    if (interfaceFont == value) return;
    interfaceFont = value;
    notifyListeners();
    await _save('interfaceFont', value.name);
  }

  Future<void> setInterfaceScale(int value) async {
    final scale = restoreInterfaceScale(value);
    if (interfaceScale == scale) return;
    interfaceScale = scale;
    notifyListeners();
    await _save('interfaceScale', scale);
  }

  void setNavigation(NavigationPreferences value) {
    navigation = value;
    notifyListeners();
    _save('navigationBar', value.toMap());
  }

  void setAppearance(Appearance value) {
    appearance = value;
    notifyListeners();
    _save('appearance', value.name);
  }

  void setDensity(GalleryDensity value) {
    density = value;
    notifyListeners();
    _save('density', value.name);
  }

  void setReduceMotion(bool value) {
    setMotion(value ? AppMotion.reduced : AppMotion.system);
  }

  void setHapticFeedback(bool value) {
    if (hapticFeedback == value) return;
    hapticFeedback = value;
    _save('hapticFeedback', value);
    notifyListeners();
  }

  void setDynamicColor(bool value) {
    dynamicColor = value;
    notifyListeners();
    _save('dynamicColor', value);
  }

  void setMotion(AppMotion value) {
    motion = value;
    reduceMotion = value == AppMotion.reduced || value == AppMotion.minimal;
    notifyListeners();
    _save('motion', value.name);
  }

  void setEnglish(bool value) {
    english = value;
    notifyListeners();
    _save('language', value ? 'en' : 'system');
  }

  void setAccent(int rgb) {
    accentRgb = rgb;
    dynamicColor = false;
    notifyListeners();
    _save('dynamicColor', false);
    _save('accentRgb', rgb);
  }

  void setStartup(StartupTab value) {
    startup = value;
    notifyListeners();
    _save('startup', value.name);
  }

  void rememberTab(int value) {
    if ((value != 0 && value != 1) || lastTab == value) return;
    lastTab = value;
    _save('lastTab', value);
  }

  void setLabel(GalleryLabel label, bool visible) {
    labels = {...labels};
    if (visible) {
      labels.add(label);
    } else {
      labels.remove(label);
    }
    final key = switch (label) {
      GalleryLabel.filenames => 'showFilenames',
      GalleryLabel.durations => 'showDurations',
      GalleryLabel.animatedBadges => 'showAnimatedBadges',
      GalleryLabel.headings => 'showHeadings',
    };
    notifyListeners();
    _save(key, visible);
  }

  Future<void> resetGalleryPreferences() async {
    await _channel.invokeMethod<void>('resetGalleryPreferences');
    _restore({'systemAccent': systemAccent});
  }

  void setGallerySort(GallerySort value) {
    if (gallerySort == value) return;
    gallerySort = value;
    notifyListeners();
    _save('gallerySort', value.name);
  }

  void setGalleryGrouping(GalleryGrouping value) {
    if (galleryGrouping == value) return;
    galleryGrouping = value;
    notifyListeners();
    _save('galleryGrouping', value.name);
  }

  void setGalleryColumns(int value) {
    final columns = value.clamp(2, 5);
    if (galleryColumns == columns) return;
    galleryColumns = columns;
    notifyListeners();
    _save('galleryColumns', columns);
  }
}
