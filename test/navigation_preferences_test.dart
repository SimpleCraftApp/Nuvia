import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/navigation_preferences.dart';

void main() {
  test('approved navigation defaults round-trip through the platform map', () {
    const defaults = NavigationPreferences.defaults;
    expect(defaults.toMap(), {
      'style': 'frosted',
      'strength': 'balanced',
      'color': 'auto',
      'blur': 35,
      'opacity': 30,
      'height': 90,
      'width': 70,
      'position': 8,
      'roundEnds': true,
    });
    final edited = defaults.change('color', 'light').change('roundEnds', false);
    expect(
      NavigationPreferences.fromMap(edited.toMap()).toMap(),
      edited.toMap(),
    );
  });

  test(
    'restoring preferences bounds unsafe dimensions and invalid choices',
    () {
      final restored = NavigationPreferences.fromMap({
        'height': -1,
        'width': 200,
        'opacity': -1,
        'blur': 110,
        'position': 39,
        'style': 'unsupported',
      });
      expect(restored.height, 70);
      expect(restored.width, 100);
      expect(restored.opacity, 0);
      expect(restored.blur, 100);
      expect(restored.position, 32);
      expect(restored.style, GlassStyle.frosted);
    },
  );
}
