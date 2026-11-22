import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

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
}
