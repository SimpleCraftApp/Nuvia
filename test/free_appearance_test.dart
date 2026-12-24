import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/preferences.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  test('All metal accents persist and load without a second service', () async {
    const channel = MethodChannel('appearance-test');
    final messenger =
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
    final values = <String, Object?>{};
    messenger.setMockMethodCallHandler(channel, (call) async {
      if (call.method == 'savePreference') {
        final arguments = call.arguments as Map;
        values[arguments['key'] as String] = arguments['value'];
        return true;
      }
      return values;
    });
    addTearDown(() => messenger.setMockMethodCallHandler(channel, null));
    final preferences = PreferencesController(channel: channel);
    for (final entry
        in const {-3: 0xead0a0, -4: 0xe0b596, -5: 0xe7c3bd}.entries) {
      await preferences.setMetalAccent(entry.key);
      expect(values['metalAccent'], entry.key);
      expect(preferences.accent, 0xff000000 | entry.value);
      final restored = PreferencesController(channel: channel);
      await restored.load();
      expect(restored.accent, preferences.accent);
      restored.dispose();
    }
    preferences.dispose();
  });
}
