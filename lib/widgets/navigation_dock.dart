import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/foundation.dart';

import 'package:flutter/material.dart';

import '../app/interface_preferences.dart';
import '../app/theme.dart';
import '../app/navigation_preferences.dart';
import '../l10n/localization.dart';

class NuviaNavigationDock extends StatelessWidget {
  const NuviaNavigationDock({
    super.key,
    this.progress,
    required this.selected,
    required this.onDestinationSelected,
    required this.reducedMotion,
    this.preferences = NavigationPreferences.defaults,
  });

  final double? progress;
  final int selected;
  final ValueChanged<int> onDestinationSelected;
  final bool reducedMotion;
  final NavigationPreferences preferences;

  static const _destinationIds = ['Photos', 'Albums', 'Settings'];
  static const _activeWidths = [115.0, 111.0, 122.0];

  @override
  Widget build(BuildContext context) {
    final strings = context.l10n;
    final labels = [strings.photos, strings.albums, strings.settings];
    final theme = Theme.of(context);
    final scale = NuviaInterfaceScale.of(context);
    final dark = switch (preferences.color) {
      GlassColor.auto => theme.brightness == Brightness.dark,
      GlassColor.light => false,
      GlassColor.dark => true,
    };
    final shell = Color(dark ? 0xff202228 : 0xfff1f3f7);
    final inactive = Color(dark ? 0xfff0f2f7 : 0xff1b2028);
    final fill = Color(dark ? 0xffdbe0e7 : 0xffffffff);
    const onActive = Color(0xff1b2028);
    final strength = switch (preferences.strength) {
      GlassStrength.soft => .8,
      GlassStrength.balanced => 1.0,
      GlassStrength.strong => 1.2,
    };
    final blur =
        preferences.style == GlassStyle.frosted &&
                defaultTargetPlatform == TargetPlatform.android &&
                !reducedMotion
            ? preferences.blur * .12 * strength
            : 0.0;
    final tint = shell.withValues(alpha: .70 + preferences.opacity / 100 * .30);
    final shape =
        preferences.roundEnds
            ? const StadiumBorder()
            : const RoundedRectangleBorder(
              borderRadius: BorderRadius.all(Radius.circular(13)),
            );
    final labelStyle = NuviaTokens.weight(
      TextStyle(
        fontSize: 12 * scale,
        fontFamily: theme.textTheme.labelMedium?.fontFamily,
        height: 1.12,
      ),
      800,
    );
    final measure = TextPainter(
      text: TextSpan(text: labels[selected], style: labelStyle),
      textDirection: Directionality.of(context),
      textScaler: MediaQuery.textScalerOf(context),
      locale: Localizations.maybeLocaleOf(context),
      maxLines: 1,
    )..layout();
    final preferredActive = math.max(
      _activeWidths[selected] * scale,
      measure.width.ceilToDouble() + 46 * scale,
    );
    measure.dispose();
    final viewport = MediaQuery.sizeOf(context).width;
    final widthLimit = math.max(
      216.0,
      math.min(viewport, NuviaTokens.dockMaxWidth * scale / .7) *
          preferences.width /
          100,
    );
    final height = math.max(
      NuviaInterfaceScale.touch(scale) + 14,
      NuviaTokens.dockHeight * scale * preferences.height / 100,
    );
    final duration =
        progress != null
            ? Duration.zero
            : NuviaMotion.duration(reducedMotion, NuviaMotion.navigation);

    return RepaintBoundary(
      child: SafeArea(
        top: false,
        minimum: EdgeInsets.fromLTRB(
          13,
          4,
          13,
          MediaQuery.viewPaddingOf(context).bottom + preferences.position,
        ),
        child: Align(
          alignment: Alignment.bottomCenter,
          heightFactor: 1,
          child: ConstrainedBox(
            constraints: BoxConstraints(
              maxWidth: math.max(
                widthLimit,
                math.min(
                  viewport - 26,
                  preferredActive +
                      2 *
                          (NuviaInterfaceScale.touch(scale) +
                              NuviaTokens.dockInset),
                ),
              ),
            ),
            child: SizedBox(
              width: double.infinity,
              height: height,
              child: _GlassSurface(
                key: const ValueKey('dock-shell'),
                shape: shape,
                tint: tint,
                blur: blur,
                child: Padding(
                  padding: const EdgeInsets.all(NuviaTokens.dockInset),
                  child: LayoutBuilder(
                    builder: (context, constraints) {
                      final width = constraints.maxWidth;
                      final active = math.min(
                        preferredActive,
                        math.max(
                          0.0,
                          width - 2 * NuviaInterfaceScale.touch(scale),
                        ),
                      );
                      final other = (width - active) / 2;
                      final rtl =
                          Directionality.of(context) == TextDirection.rtl;
                      var start = 0.0;
                      final bounds = <Rect>[];
                      for (var index = 0; index < labels.length; index++) {
                        final slot = index == selected ? active : other;
                        bounds.add(
                          Rect.fromLTWH(
                            rtl ? width - start - slot : start,
                            0,
                            slot,
                            constraints.maxHeight,
                          ),
                        );
                        start += slot;
                      }
                      final page = progress ?? selected.toDouble();
                      final indicator =
                          Rect.lerp(
                            bounds[page.floor()],
                            bounds[page.ceil()],
                            page - page.floor(),
                          )!;
                      return Stack(
                        children: [
                          Positioned.fill(
                            child: IgnorePointer(
                              child: TweenAnimationBuilder<Rect?>(
                                tween: RectTween(end: indicator),
                                duration: duration,
                                curve: NuviaMotion.settle,
                                builder:
                                    (context, value, child) => Stack(
                                      children: [
                                        Positioned.fromRect(
                                          rect: value!,
                                          child: child!,
                                        ),
                                      ],
                                    ),
                                child: DecoratedBox(
                                  key: const ValueKey('dock-indicator'),
                                  decoration: ShapeDecoration(
                                    shape: const StadiumBorder(),
                                    color: fill,
                                  ),
                                ),
                              ),
                            ),
                          ),
                          for (final (index, label) in labels.indexed)
                            AnimatedPositioned.fromRect(
                              key: ValueKey(_destinationIds[index]),
                              rect: bounds[index],
                              duration: duration,
                              curve: NuviaMotion.settle,
                              child: _Destination(
                                id: _destinationIds[index],
                                label: label,
                                index: index,
                                selected: index == selected,
                                color: index == selected ? onActive : inactive,
                                duration: duration,
                                onTap: () => onDestinationSelected(index),
                              ),
                            ),
                        ],
                      );
                    },
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _GlassSurface extends StatelessWidget {
  const _GlassSurface({
    super.key,
    required this.shape,
    required this.tint,
    required this.blur,
    required this.child,
  });

  final OutlinedBorder shape;
  final Color tint;
  final double blur;
  final Widget child;

  @override
  Widget build(BuildContext context) => Material(
    type: MaterialType.transparency,
    shape: shape,
    clipBehavior: Clip.antiAlias,
    child: Stack(
      fit: StackFit.expand,
      children: [
        if (blur > 0)
          BackdropFilter(
            filter: ui.ImageFilter.blur(sigmaX: blur, sigmaY: blur),
            child: const SizedBox.expand(),
          ),
        DecoratedBox(
          decoration: ShapeDecoration(
            color: tint,
            shape: shape.copyWith(
              side: const BorderSide(color: Color(0x33a7adba)),
            ),
          ),
        ),
        child,
      ],
    ),
  );
}

class _Destination extends StatelessWidget {
  const _Destination({
    required this.label,
    required this.id,
    required this.index,
    required this.selected,
    required this.color,
    required this.duration,
    required this.onTap,
  });

  final String label;
  final String id;
  final int index;
  final bool selected;
  final Color color;
  final Duration duration;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => Semantics(
    key: ValueKey('dock-$id'),
    selected: selected,
    button: true,
    onTap: onTap,
    label: label,
    child: ExcludeSemantics(
      child: Material(
        type: MaterialType.transparency,
        child: InkWell(
          onTap: onTap,
          customBorder: const StadiumBorder(),
          focusColor: Colors.white30,
          child: LayoutBuilder(
            builder:
                (context, constraints) => TweenAnimationBuilder<double>(
                  tween: Tween(end: selected ? 1 : 0),
                  curve: NuviaMotion.settle,
                  duration: duration,
                  builder: (context, amount, child) {
                    final scale = NuviaInterfaceScale.of(context);
                    final labelWidth = math.max(
                      0.0,
                      constraints.maxWidth - 37 * scale,
                    );
                    final labelHeight = MediaQuery.textScalerOf(
                      context,
                    ).scale(12 * scale);
                    final canShow = labelWidth >= 32 && labelHeight <= 34;
                    return Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        TweenAnimationBuilder<Color?>(
                          tween: ColorTween(end: color),
                          duration: duration,
                          builder:
                              (context, ink, _) => CustomPaint(
                                size: Size.square(23 * scale),
                                painter: _NavigationGlyph(index, ink!),
                              ),
                        ),
                        if (canShow && amount > 0) ...[
                          SizedBox(width: 7 * amount * scale),
                          Flexible(
                            child: ClipRect(
                              child: Opacity(
                                opacity: amount,
                                child: Align(
                                  alignment: AlignmentDirectional.centerStart,
                                  widthFactor: amount,
                                  child: Text(
                                    label,
                                    maxLines: 1,
                                    overflow: TextOverflow.fade,
                                    softWrap: false,
                                    style: NuviaTokens.weight(
                                      TextStyle(
                                        color: color,
                                        fontSize: 12 * scale,
                                        fontFamily:
                                            Theme.of(
                                              context,
                                            ).textTheme.labelMedium?.fontFamily,
                                        height: 1.12,
                                      ),
                                      800,
                                    ),
                                  ),
                                ),
                              ),
                            ),
                          ),
                        ],
                      ],
                    );
                  },
                ),
          ),
        ),
      ),
    ),
  );
}

class _NavigationGlyph extends CustomPainter {
  const _NavigationGlyph(this.index, this.color);
  final int index;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    canvas.scale(size.width / 24, size.height / 24);
    final ink =
        Paint()
          ..color = color
          ..style = PaintingStyle.stroke
          ..strokeWidth = 1.7
          ..strokeCap = StrokeCap.round
          ..strokeJoin = StrokeJoin.round;
    switch (index) {
      case 0:
        canvas.drawRRect(
          RRect.fromLTRBR(3, 4, 21, 20, const Radius.circular(3)),
          ink,
        );
        canvas.drawPath(
          Path()
            ..moveTo(4, 16)
            ..lineTo(9, 11)
            ..lineTo(13, 15)
            ..lineTo(17, 10)
            ..lineTo(20, 15),
          ink,
        );
        canvas.drawCircle(const Offset(15, 8), 1.35, ink);
      case 1:
        canvas.drawRRect(
          RRect.fromLTRBR(2.5, 6, 21.5, 21, const Radius.circular(3.6)),
          ink,
        );
        canvas.drawLine(const Offset(6, 2.8), const Offset(18, 2.8), ink);
      case 2:
        canvas.drawCircle(const Offset(12, 12), 8, ink);
        canvas.drawCircle(const Offset(12, 12), 2.7, ink);
        canvas.save();
        canvas.translate(12, 12);
        for (var spoke = 0; spoke < 8; spoke++) {
          canvas.drawLine(const Offset(0, -10.8), const Offset(0, -8.2), ink);
          canvas.rotate(math.pi / 4);
        }
        canvas.restore();
    }
  }

  @override
  bool shouldRepaint(_NavigationGlyph oldDelegate) =>
      index != oldDelegate.index || color != oldDelegate.color;
}
