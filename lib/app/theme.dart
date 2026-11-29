import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

abstract final class NuviaTokens {
  static const fontFamily = 'Manrope';
  static const gutter = 16.0;
  static const gap = 8.0;
  static const smallGap = 4.0;
  static const icon = 22.0;
  static const touch = 48.0;
  static const mediaRadius = 12.0;
  static const thumbnailRadius = 7.0;
  static const mediaScrim = Color(0xd9000000);
  static const onMedia = Colors.white;
  static const controlRadius = 14.0;
  static const panelRadius = 20.0;
  static const hairline = 1.0;
  static const dockMaxWidth = 392.0;
  static const flat = 0.0;

  static TextStyle weight(TextStyle style, int value) => style.copyWith(
    fontVariations: [FontVariation('wght', value.toDouble())],
    fontWeight: FontWeight.values[value ~/ 100 - 1],
  );
}

abstract final class NuviaMotion {
  static const touch = Duration(milliseconds: 100);
  static const control = Duration(milliseconds: 160);
  static const reflow = Duration(milliseconds: 180);
  static const navigation = Duration(milliseconds: 240);
  static const sheetOpen = Duration(milliseconds: 240);
  static const sheetClose = Duration(milliseconds: 180);
  static const theme = Duration(milliseconds: 180);
  static const settle = Curves.easeOutCubic;

  static bool reduced(BuildContext context, bool preference) =>
      preference || MediaQuery.disableAnimationsOf(context);

  static AnimationStyle sheet(bool reduced) =>
      reduced
          ? AnimationStyle.noAnimation
          : AnimationStyle(duration: sheetOpen, reverseDuration: sheetClose);

  static ChipAnimationStyle chips(bool reduced) {
    final animation =
        reduced
            ? AnimationStyle.noAnimation
            : AnimationStyle(duration: control, reverseDuration: control);
    return ChipAnimationStyle(
      selectAnimation: animation,
      avatarDrawerAnimation: animation,
      deleteDrawerAnimation: animation,
      enableAnimation: animation,
    );
  }

  static Future<T?> dialog<T>({
    required BuildContext context,
    required WidgetBuilder builder,
  }) {
    final navigator = Navigator.of(context, rootNavigator: true);
    return navigator.push<T>(
      _NuviaDialogRoute<T>(
        context: context,
        builder: builder,
        themes: InheritedTheme.capture(from: context, to: navigator.context),
        barrierColor:
            DialogTheme.of(context).barrierColor ??
            Theme.of(context).dialogTheme.barrierColor ??
            Colors.black54,
        reduced: reduced(context, false),
      ),
    );
  }

  static Duration duration(bool reduced, Duration normal) =>
      reduced ? Duration.zero : normal;
}

class _NuviaDialogRoute<T> extends DialogRoute<T> {
  _NuviaDialogRoute({
    required super.context,
    required super.builder,
    required super.themes,
    required super.barrierColor,
    required this.reduced,
  }) : super(traversalEdgeBehavior: TraversalEdgeBehavior.closedLoop);

  final bool reduced;

  @override
  Duration get transitionDuration =>
      NuviaMotion.duration(reduced, NuviaMotion.control);

  @override
  Duration get reverseTransitionDuration =>
      NuviaMotion.duration(reduced, NuviaMotion.touch);

  @override
  Widget buildTransitions(
    BuildContext context,
    Animation<double> animation,
    Animation<double> secondaryAnimation,
    Widget child,
  ) =>
      reduced
          ? child
          : SlideTransition(
            position: animation.drive(
              Tween(
                begin: const Offset(0, 0.018),
                end: Offset.zero,
              ).chain(CurveTween(curve: NuviaMotion.settle)),
            ),
            child: super.buildTransitions(
              context,
              animation,
              secondaryAnimation,
              child,
            ),
          );
}

abstract final class NuviaTheme {
  static ThemeData build(
    Brightness brightness, {
    bool amoled = false,
    int? accent,
  }) {
    final dark = brightness == Brightness.dark;
    final canvas =
        amoled && dark
            ? Colors.black
            : dark
            ? const Color(0xff0d1210)
            : const Color(0xfff4f7f5);
    final raised =
        dark ? Color(amoled ? 0xff101512 : 0xff161e1a) : Colors.white;
    final recessed =
        dark
            ? Color(amoled ? 0xff18201b : 0xff1c2721)
            : const Color(0xffe8efea);
    final elevated =
        dark
            ? Color(amoled ? 0xff202b24 : 0xff25332b)
            : const Color(0xffe1ebe4);
    final ink = Color(dark ? 0xffeef5f0 : 0xff14221a);
    final muted = Color(dark ? 0xffaab9b0 : 0xff52645a);
    final border = Color(dark ? 0xff36453b : 0xffc9d8cf);
    final outline = Color(dark ? 0xff83988a : 0xff687e70);
    final mint = Color(dark ? 0xff83e5b7 : 0xff1b6649);
    var primary = accent == null ? mint : Color(accent);
    // Keep the chosen hue while ensuring accent text and controls stay readable.
    final pole = dark ? Colors.white : Colors.black;
    while (dark
        ? primary.computeLuminance() < .43
        : primary.computeLuminance() > .13) {
      primary = Color.lerp(primary, pole, .12)!;
    }
    final onPrimary = dark ? const Color(0xff0b1912) : Colors.white;
    final selected = Color.lerp(elevated, primary, dark ? .17 : .13)!;
    final secondary = Color(dark ? 0xffb1d3bf : 0xff466c58);
    final scheme = ColorScheme.fromSeed(
      seedColor: primary,
      brightness: brightness,
    ).copyWith(
      primary: primary,
      onPrimary: onPrimary,
      primaryContainer: selected,
      onPrimaryContainer: ink,
      secondary: secondary,
      onSecondary: onPrimary,
      secondaryContainer: selected,
      onSecondaryContainer: ink,
      surface: canvas,
      onSurface: ink,
      onSurfaceVariant: muted,
      surfaceContainerLowest: canvas,
      surfaceContainerLow: raised,
      surfaceContainer: recessed,
      surfaceContainerHigh: elevated,
      surfaceContainerHighest: elevated,
      outline: outline,
      outlineVariant: border,
      shadow: Colors.black,
      surfaceTint: Colors.transparent,
    );
    final base = ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      fontFamily: NuviaTokens.fontFamily,
      materialTapTargetSize: MaterialTapTargetSize.padded,
      splashFactory: InkRipple.splashFactory,
    );
    final text = base.textTheme.apply(bodyColor: ink, displayColor: ink);
    TextStyle type(
      TextStyle? style,
      double size,
      int weight, {
      double tracking = 0,
      double height = 1.32,
    }) => NuviaTokens.weight(
      style!.copyWith(fontSize: size, height: height, letterSpacing: tracking),
      weight,
    );

    final typography = text.copyWith(
      headlineMedium: type(text.headlineMedium, 27, 800, tracking: -.8),
      titleLarge: type(text.titleLarge, 20, 750, tracking: -.35),
      titleMedium: type(text.titleMedium, 15, 700),
      titleSmall: type(text.titleSmall, 14, 700),
      bodyLarge: type(text.bodyLarge, 16, 500, height: 1.4),
      bodyMedium: type(text.bodyMedium, 14, 550, height: 1.4),
      bodySmall: type(text.bodySmall, 12, 550, height: 1.4),
      labelLarge: type(text.labelLarge, 13, 750),
      labelMedium: type(text.labelMedium, 12, 700),
      labelSmall: type(text.labelSmall, 11, 700),
    );
    const control = RoundedRectangleBorder(
      borderRadius: BorderRadius.all(
        Radius.circular(NuviaTokens.controlRadius),
      ),
    );
    const panel = RoundedRectangleBorder(
      borderRadius: BorderRadius.all(Radius.circular(NuviaTokens.panelRadius)),
    );
    final input = OutlineInputBorder(
      borderRadius: const BorderRadius.all(
        Radius.circular(NuviaTokens.controlRadius),
      ),
      borderSide: BorderSide(color: border),
    );
    return base.copyWith(
      scaffoldBackgroundColor: canvas,
      canvasColor: canvas,
      textTheme: typography,
      iconTheme: IconThemeData(size: NuviaTokens.icon, color: muted),
      iconButtonTheme: IconButtonThemeData(
        style: IconButton.styleFrom(
          minimumSize: const Size.square(NuviaTokens.touch),
          iconSize: NuviaTokens.icon,
          foregroundColor: muted,
          shape: control,
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: const Size(64, NuviaTokens.touch),
          shape: control,
          textStyle: typography.labelLarge,
        ),
      ),
      listTileTheme: ListTileThemeData(
        contentPadding: const EdgeInsets.symmetric(
          horizontal: NuviaTokens.gutter,
        ),
        minLeadingWidth: NuviaTokens.icon,
        horizontalTitleGap: 12,
        iconColor: muted,
        titleTextStyle: typography.titleMedium,
        subtitleTextStyle: typography.bodySmall?.copyWith(color: muted),
      ),
      cardTheme: CardThemeData(
        color: raised,
        surfaceTintColor: Colors.transparent,
        shape: panel,
        elevation: NuviaTokens.flat,
      ),
      chipTheme: base.chipTheme.copyWith(
        backgroundColor: raised,
        selectedColor: selected,
        secondarySelectedColor: selected,
        shape: const StadiumBorder(),
        side: BorderSide(color: border),
        labelStyle: typography.labelMedium?.copyWith(color: ink),
        secondaryLabelStyle: typography.labelMedium?.copyWith(color: ink),
        padding: const EdgeInsets.symmetric(horizontal: NuviaTokens.smallGap),
        iconTheme: IconThemeData(color: muted, size: 16),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: raised,
        border: input,
        enabledBorder: input,
        focusedBorder: input.copyWith(
          borderSide: BorderSide(color: primary, width: 2),
        ),
        hintStyle: typography.bodyMedium?.copyWith(color: muted),
        contentPadding: const EdgeInsets.symmetric(
          horizontal: NuviaTokens.gutter,
          vertical: 12,
        ),
      ),
      bottomSheetTheme: BottomSheetThemeData(
        modalBackgroundColor: raised,
        backgroundColor: raised,
        surfaceTintColor: Colors.transparent,
        shape: const RoundedRectangleBorder(
          borderRadius: BorderRadius.vertical(
            top: Radius.circular(NuviaTokens.panelRadius),
          ),
        ),
        dragHandleColor: outline,
        constraints: const BoxConstraints(maxWidth: 560),
        elevation: NuviaTokens.flat,
        modalElevation: NuviaTokens.flat,
      ),
      dialogTheme: DialogThemeData(
        backgroundColor: raised,
        surfaceTintColor: Colors.transparent,
        shape: panel,
        elevation: NuviaTokens.flat,
        titleTextStyle: typography.titleLarge,
        contentTextStyle: typography.bodyMedium,
      ),
      dividerTheme: DividerThemeData(
        color: border,
        space: NuviaTokens.hairline,
        thickness: NuviaTokens.hairline,
      ),
      switchTheme: SwitchThemeData(
        thumbColor: WidgetStateProperty.resolveWith((states) {
          if (states.contains(WidgetState.disabled)) return null;
          return states.contains(WidgetState.selected) ? onPrimary : outline;
        }),
        trackColor: WidgetStateProperty.resolveWith((states) {
          if (states.contains(WidgetState.disabled)) return null;
          return states.contains(WidgetState.selected) ? primary : recessed;
        }),
        trackOutlineColor: WidgetStateProperty.resolveWith((states) {
          if (states.contains(WidgetState.disabled)) return null;
          return states.contains(WidgetState.selected)
              ? Colors.transparent
              : outline;
        }),
      ),
      snackBarTheme: SnackBarThemeData(
        backgroundColor: elevated,
        contentTextStyle: typography.bodyMedium,
        actionTextColor: primary,
        shape: control,
        elevation: NuviaTokens.flat,
        behavior: SnackBarBehavior.floating,
      ),
    );
  }

  static SystemUiOverlayStyle systemBars(ColorScheme scheme) {
    final icons =
        scheme.brightness == Brightness.dark
            ? Brightness.light
            : Brightness.dark;
    return SystemUiOverlayStyle(
      statusBarColor: Colors.transparent,
      statusBarIconBrightness: icons,
      systemNavigationBarColor: scheme.surface,
      systemNavigationBarDividerColor: Colors.transparent,
      systemNavigationBarIconBrightness: icons,
      systemStatusBarContrastEnforced: false,
      systemNavigationBarContrastEnforced: false,
    );
  }
}
