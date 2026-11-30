enum GlassStyle { tinted, frosted }

enum GlassStrength { soft, balanced, strong }

enum GlassColor { auto, light, dark }

class NavigationPreferences {
  const NavigationPreferences({
    this.style = GlassStyle.frosted,
    this.strength = GlassStrength.balanced,
    this.color = GlassColor.auto,
    this.blur = 35,
    this.opacity = 30,
    this.height = 90,
    this.width = 70,
    this.position = 8,
    this.roundEnds = true,
    this.disableAutoHide = false,
  });

  static const defaults = NavigationPreferences();

  factory NavigationPreferences.fromMap(Map<Object?, Object?> data) {
    int number(String key, int fallback, int min, int max) {
      final value = data[key];
      return value is int ? value.clamp(min, max) : fallback;
    }

    T choice<T extends Enum>(String key, List<T> choices, T fallback) =>
        choices.where((value) => value.name == data[key]).firstOrNull ??
        fallback;

    return NavigationPreferences(
      style: choice('style', GlassStyle.values, defaults.style),
      strength: choice('strength', GlassStrength.values, defaults.strength),
      color: choice('color', GlassColor.values, defaults.color),
      blur: number('blur', defaults.blur, 0, 100),
      opacity: number('opacity', defaults.opacity, 0, 100),
      height: number('height', defaults.height, 70, 150),
      width: number('width', defaults.width, 50, 100),
      position: number('position', defaults.position, 0, 32),
      disableAutoHide: data['disableAutoHide'] == true,
      roundEnds:
          data['roundEnds'] is bool
              ? data['roundEnds'] as bool
              : defaults.roundEnds,
    );
  }

  final GlassStyle style;
  final GlassStrength strength;
  final GlassColor color;
  final int blur;
  final int opacity;
  final int height;
  final int width;
  final int position;
  final bool roundEnds;
  final bool disableAutoHide;

  Map<String, Object> toMap() => {
    'style': style.name,
    'strength': strength.name,
    'color': color.name,
    'blur': blur,
    'opacity': opacity,
    'height': height,
    'width': width,
    'position': position,
    'roundEnds': roundEnds,
    'disableAutoHide': disableAutoHide,
  };

  NavigationPreferences change(String key, Object value) =>
      NavigationPreferences.fromMap({...toMap(), key: value});
}
