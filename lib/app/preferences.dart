import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import '../l10n/localization.dart';
import '../media/gallery_options.dart';
import '../media/album_order.dart';
import '../media/gallery_client.dart';
import 'interface_preferences.dart';
import 'navigation_preferences.dart';

enum Appearance { system, light, dark, amoled }

enum GalleryDensity { comfortable, compact }

enum AppMotion { system, full, reduced, minimal }

enum StartupTab { photos, albums, last }

enum GalleryLabel { filenames, durations, animatedBadges, headings }

/// Local Android preferences. The channel is injectable for widget tests.
const metalAccents = {-3: 0xead0a0, -4: 0xe0b596, -5: 0xe7c3bd};

class PreferencesController extends ChangeNotifier {
  PreferencesController({MethodChannel? channel})
    : _channel =
          channel ?? const MethodChannel('com.simplecraft.nuvia/platform');

  final MethodChannel _channel;
  Appearance appearance = Appearance.system;
  GalleryDensity density = GalleryDensity.comfortable;
  bool reduceMotion = false;
  bool hapticFeedback = true;
  bool dynamicColor = false;
  AppMotion motion = AppMotion.system;
  StartupTab startup = StartupTab.photos;
  int lastTab = 0;
  String language = systemLanguageTag;
  int _languageRevision = 0;
  bool _savingLanguage = false;
  int accentRgb = -1;
  int? metalAccent;
  Set<GalleryLabel> labels = {
    GalleryLabel.durations,
    GalleryLabel.animatedBadges,
    GalleryLabel.headings,
  };
  int? systemAccent;
  int? get accent =>
      metalAccents.containsKey(metalAccent)
          ? 0xff000000 | metalAccents[metalAccent]!
          : dynamicColor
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
  AlbumOrder albumOrder = AlbumOrder();
  bool rememberMediaFilter = false;
  bool hidePublicVideos = false;
  GalleryMediaType defaultMediaFilter = GalleryMediaType.all;
  GalleryMediaType _current = GalleryMediaType.all;
  GalleryMediaType allowedType(GalleryMediaType type) =>
      hidePublicVideos && type == GalleryMediaType.videos
          ? GalleryMediaType.all
          : type;
  GalleryMediaType get mediaFilter => allowedType(_current);

  void saveAlbumOrder(AlbumOrder value) {
    albumOrder = value;
    _save('albumOrder', value.encode());
    notifyListeners();
  }

  void chooseMediaFilter(GalleryMediaType type) {
    _current = type;
    if (rememberMediaFilter) _save('lastMediaFilter', type.name);
    notifyListeners();
  }

  void setRememberMediaFilter(bool remember) {
    rememberMediaFilter = remember;
    _save('rememberMediaFilter', remember);
    chooseMediaFilter(remember ? _current : defaultMediaFilter);
  }

  void setDefaultMediaFilter(GalleryMediaType type) {
    defaultMediaFilter = type;
    _save('defaultMediaFilter', type.name);
    if (rememberMediaFilter) {
      rememberMediaFilter = false;
      _save('rememberMediaFilter', false);
    }
    chooseMediaFilter(type);
  }

  void setHidePublicVideos(bool value) {
    hidePublicVideos = value;
    _save('hidePublicVideos', value);
    notifyListeners();
  }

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
    albumOrder = AlbumOrder(values['albumOrder']);
    hidePublicVideos = values['hidePublicVideos'] == true;
    rememberMediaFilter = values['rememberMediaFilter'] == true;
    GalleryMediaType readType(String key) =>
        GalleryMediaType.values
            .where((v) => v.name == values[key])
            .firstOrNull ??
        GalleryMediaType.all;
    defaultMediaFilter = readType('defaultMediaFilter');
    _current =
        rememberMediaFilter ? readType('lastMediaFilter') : defaultMediaFilter;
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
    language = _supportedLanguage(values['language']);
    startup =
        StartupTab.values
            .where((v) => v.name == values['startup'])
            .firstOrNull ??
        StartupTab.photos;
    lastTab = values['lastTab'] == 1 ? 1 : 0;
    metalAccent = values['metalAccent'] as int?;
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
    if (value) metalAccent = null;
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

  String _supportedLanguage(Object? value) =>
      value is String && nuviaLocale(value) != null ? value : systemLanguageTag;

  Future<void> refreshLanguage() async {
    if (_savingLanguage) return;
    final request = ++_languageRevision;
    try {
      final tag = await _channel.invokeMethod<String>('languagePreference');
      if (tag == null || request != _languageRevision) return;
      final supported = _supportedLanguage(tag);
      if (language == supported) return;
      language = supported;
      notifyListeners();
    } on PlatformException {
      // Keep the current language when Android cannot read the preference.
    } on MissingPluginException {
      // Local previews have no Android preference store.
    }
  }

  Future<void> setLanguage(String value) async {
    if (value == language ||
        (value != systemLanguageTag && nuviaLocale(value) == null)) {
      return;
    }
    final request = ++_languageRevision;
    _savingLanguage = true;
    try {
      await _channel.invokeMethod<void>('savePreference', {
        'key': 'language',
        'value': value,
      });
    } on PlatformException {
      return;
    } on MissingPluginException {
      // The preview can still apply an in-memory selection.
    } finally {
      if (request == _languageRevision) _savingLanguage = false;
    }
    if (request != _languageRevision) return;
    language = value;
    notifyListeners();
  }

  Future<void> setMetalAccent(int id) async {
    if (!metalAccents.containsKey(id)) return;
    try {
      await _channel.invokeMethod<void>('savePreference', {
        'key': 'metalAccent',
        'value': id,
      });
      metalAccent = id;
      notifyListeners();
    } on PlatformException {
      // Keep the previous accent if writing fails.
    } on MissingPluginException {
      // No accent selection can be persisted.
    }
  }

  void setAccent(int rgb) {
    metalAccent = null;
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
