import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import '../media/gallery_options.dart';

enum Appearance { system, light, dark, amoled }

enum GalleryDensity { comfortable, compact }

/// Local Android preferences. The channel is injectable for widget tests.
class PreferencesController extends ChangeNotifier {
  PreferencesController({MethodChannel? channel})
    : _channel = channel ?? const MethodChannel('com.aylinlabs.nuvia/platform');

  final MethodChannel _channel;
  Appearance appearance = Appearance.system;
  GalleryDensity density = GalleryDensity.comfortable;
  bool reduceMotion = false;
  bool dynamicColor = false;
  int? systemAccent;
  GallerySort gallerySort = GallerySort.addedNewest;
  GalleryGrouping galleryGrouping = GalleryGrouping.none;
  int galleryColumns = 3;

  Future<void> load() async {
    try {
      final values = await _channel.invokeMapMethod<String, dynamic>(
        'loadPreferences',
      );
      if (values == null) return;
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
      final columns = values['galleryColumns'];
      galleryColumns = columns is int ? columns.clamp(2, 5) : 3;
      reduceMotion = values['reduceMotion'] == true;
      dynamicColor = values['dynamicColor'] == true;
      systemAccent = values['systemAccent'] as int?;
      notifyListeners();
    } on PlatformException {
      // Defaults remain usable when platform storage is unavailable.
    } on MissingPluginException {
      // Defaults also support desktop previews and widget tests.
    }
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
    reduceMotion = value;
    notifyListeners();
    _save('reduceMotion', value);
  }

  void setDynamicColor(bool value) {
    dynamicColor = value;
    notifyListeners();
    _save('dynamicColor', value);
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
