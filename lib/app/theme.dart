import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import 'interface_preferences.dart';

abstract final class NuviaTokens {
  static const fontFamily = 'Manrope';
  static const gutter = 18.0;
  static const gap = 8.0;
  static const smallGap = 4.0;
  static const icon = 22.0;
  static const touch = 48.0;
  static const mediaRadius = 8.0;
  static const thumbnailRadius = 4.0;
  static const mediaScrim = Color(0xd9000000);
  static const onMedia = Colors.white;
  static const controlRadius = 10.0;
  static const panelRadius = 20.0;
  static const hairline = 1.0;
  static const dockMaxWidth = 320.0;
  static const dockInset = 7.0;
  static const dockHeight = 62.0;
  static const flat = 0.0;

  static TextStyle weight(TextStyle style, int value) {
    final bounded =
        style.fontFamily == InterfaceFont.googleSans.family
            ? value.clamp(400, 700)
            : value;
    return style.copyWith(
      fontVariations:
          style.fontFamily == InterfaceFont.system.family
              ? const []
              : [FontVariation('wght', bounded.toDouble())],
      fontWeight: FontWeight.values[(bounded / 100).round() - 1],
    );
  }
}

abstract final class NuviaMotion {
  static const touch = Duration(milliseconds: 100);
  static const control = Duration(milliseconds: 160);
  static const reflow = Duration(milliseconds: 180);
  static const navigation = Duration(milliseconds: 245);
  static const sheetOpen = Duration(milliseconds: 245);
  static const sheetClose = Duration(milliseconds: 180);
  static const theme = Duration(milliseconds: 180);
  static const settle = Cubic(.2, .76, .23, 1);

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
    InterfaceFont font = InterfaceFont.manrope,
    double scale = 1,
  }) {
    final dark = brightness == Brightness.dark;
    final canvas =
        amoled && dark
            ? Colors.black
            : dark
            ? const Color(0xff111216)
            : const Color(0xfff4f5f6);
    final raised =
        dark ? Color(amoled ? 0xff101114 : 0xff1a1c21) : Colors.white;
    final recessed =
        dark
            ? Color(amoled ? 0xff1b1d23 : 0xff24262d)
            : const Color(0xffe7e9ed);
    final elevated =
        dark
            ? Color(amoled ? 0xff262931 : 0xff2c3039)
            : const Color(0xffe2e6eb);
    final ink = Color(dark ? 0xfff5f5f7 : 0xff17191d);
    final muted = Color(dark ? 0xffb1b4be : 0xff4c535e);
    final border = Color(
      dark ? (amoled ? 0xff2f3239 : 0xff363941) : 0xffd8dbe0,
    );
    final outline = Color(dark ? 0xff777c87 : 0xff6d727c);
    final neutral = Color(dark ? 0xffdbe0e7 : 0xff252b34);
    var primary = accent == null ? neutral : Color(accent);
    // Keep the chosen hue while ensuring accent text and controls stay readable.
    final pole = dark ? Colors.white : Colors.black;
    while (dark
        ? primary.computeLuminance() < .43
        : primary.computeLuminance() > .13) {
      primary = Color.lerp(primary, pole, .12)!;
    }
    final onPrimary = dark ? const Color(0xff1b2028) : Colors.white;
    final selected =
        accent == null
            ? elevated
            : Color.lerp(elevated, primary, dark ? .17 : .13)!;
    final secondary = Color(dark ? 0xffc8cbd3 : 0xff4c535e);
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
      error: Color(dark ? 0xffffb4ad : 0xff942f2a),
      onError: Color(dark ? 0xff3b2222 : 0xffffffff),
      errorContainer: Color(dark ? 0xff3b2222 : 0xfff9e5e3),
      onErrorContainer: Color(dark ? 0xffffb4ad : 0xff942f2a),
      shadow: Colors.black,
      surfaceTint: Colors.transparent,
    );
    final base = ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      fontFamily: font.family,
      fontFamilyFallback: const ["sans-serif"],
      materialTapTargetSize: MaterialTapTargetSize.padded,
      splashFactory: InkRipple.splashFactory,
    );
    final text = base.textTheme.apply(bodyColor: ink, displayColor: ink);
    TextStyle? scaled(TextStyle? style) {
      final size = style?.fontSize;
      return size == null ? style : style!.copyWith(fontSize: size * scale);
    }

    final touch = NuviaInterfaceScale.touch(scale);
    TextStyle type(
      TextStyle? style,
      double size,
      int weight, {
      double tracking = 0,
      double height = 1.32,
    }) => NuviaTokens.weight(
      style!.copyWith(
        fontSize: size * scale,
        height: height,
        letterSpacing: tracking * scale,
      ),
      weight,
    );

    final typography = text.copyWith(
      displayLarge: scaled(text.displayLarge),
      displayMedium: scaled(text.displayMedium),
      displaySmall: scaled(text.displaySmall),
      headlineLarge: scaled(text.headlineLarge),
      headlineSmall: scaled(text.headlineSmall),
      headlineMedium: type(
        text.headlineMedium,
        32,
        790,
        tracking: -1.12,
        height: 1.12,
      ),
      titleLarge: type(text.titleLarge, 23, 790, tracking: -.69, height: 1.18),
      titleMedium: type(text.titleMedium, 15, 800),
      titleSmall: type(text.titleSmall, 14, 760),
      bodyLarge: type(text.bodyLarge, 16, 500, height: 1.4),
      bodyMedium: type(text.bodyMedium, 14, 550, height: 1.4),
      bodySmall: type(text.bodySmall, 12, 550, height: 1.4),
      labelLarge: type(text.labelLarge, 13, 750),
      labelMedium: type(text.labelMedium, 12, 780),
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
      extensions: [NuviaInterfaceScale(scale)],
      scaffoldBackgroundColor: canvas,
      canvasColor: canvas,
      textTheme: typography,
      iconTheme: IconThemeData(size: NuviaTokens.icon * scale, color: muted),
      appBarTheme: AppBarTheme(toolbarHeight: (56 * scale).clamp(48.0, 68.0)),
      iconButtonTheme: IconButtonThemeData(
        style: IconButton.styleFrom(
          minimumSize: Size.square(touch),
          iconSize: NuviaTokens.icon * scale,
          foregroundColor: muted,
          shape: control,
        ),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(minimumSize: Size(48, touch)),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: Size(64 * scale, touch),
          shape: control,
          textStyle: typography.labelLarge,
        ),
      ),
      listTileTheme: ListTileThemeData(
        contentPadding: EdgeInsets.symmetric(
          horizontal: NuviaTokens.gutter * scale,
        ),
        minLeadingWidth: NuviaTokens.icon * scale,
        horizontalTitleGap: 12 * scale,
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
        iconTheme: IconThemeData(color: muted, size: 16 * scale),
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
        contentPadding: EdgeInsets.symmetric(
          horizontal: NuviaTokens.gutter * scale,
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
        insetPadding: EdgeInsets.symmetric(
          horizontal: 28 * scale,
          vertical: 20 * scale,
        ),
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
