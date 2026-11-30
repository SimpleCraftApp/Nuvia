import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'haptics.dart';
import 'package:flutter/rendering.dart';

enum FluidPanelKind { bubble, controls, detail, confirmation }

/// One route owns the barrier, focus and reversed geometry for Nuvia surfaces.
abstract final class NuviaFluidMotion {
  static const open = Duration(milliseconds: 310);
  static const close = Duration(milliseconds: 190);
  static const spring = Cubic(.30, 1.12, .40, 1);
  static const retreat = Cubic(.32, .72, 0, 1);
  static Rect? _recentOrigin;
  static DateTime? _pointerAt;

  static void capture(PointerDownEvent event) {
    final result = HitTestResult();
    RendererBinding.instance.hitTestInView(
      result,
      event.position,
      event.viewId,
    );
    _recentOrigin = null;
    _pointerAt = DateTime.now();
    for (final hit in result.path) {
      final box = hit.target;
      if (box is! RenderBox || !box.attached || !box.hasSize) continue;
      if (box.size.shortestSide < 44 ||
          box.size.height > 112 ||
          box.size.width > 560) {
        continue;
      }
      _recentOrigin = box.localToGlobal(Offset.zero) & box.size;
      break;
    }
    _recentOrigin ??= Rect.fromCenter(
      center: event.position,
      width: 46,
      height: 46,
    );
  }

  static Future<T?> show<T>({
    required BuildContext context,
    required WidgetBuilder builder,
    FluidPanelKind kind = FluidPanelKind.controls,
    BuildContext? anchor,
    bool reduced = false,
    bool drawSurface = true,
  }) {
    NuviaHaptics.feedback(context);
    final navigator = Navigator.of(context, rootNavigator: true);
    final box =
        anchor?.findRenderObject() ??
        FocusManager.instance.primaryFocus?.context?.findRenderObject();
    final recent =
        _pointerAt != null &&
                DateTime.now().difference(_pointerAt!) <
                    const Duration(milliseconds: 950)
            ? _recentOrigin
            : null;
    final origin =
        anchor == null && recent != null
            ? recent
            : (box is RenderBox &&
                    box.attached &&
                    box.hasSize &&
                    box.size.height <= 120
                ? box.localToGlobal(Offset.zero) & box.size
                : recent);
    _recentOrigin = null;
    _pointerAt = null;
    return navigator.push<T>(
      _FluidRoute<T>(
        origin: origin,
        kind: kind,
        label: MaterialLocalizations.of(context).modalBarrierDismissLabel,
        themes: InheritedTheme.capture(from: context, to: navigator.context),
        reduced: reduced || MediaQuery.disableAnimationsOf(context),
        drawSurface: drawSurface,
        builder: builder,
      ),
    );
  }
}

Offset fluidPanelPosition(
  Rect available,
  Size panel,
  Rect? anchor,
  FluidPanelKind kind,
  bool rtl,
) {
  double clamp(double value, double min, double max) =>
      value.clamp(min, math.max(min, max));
  if (kind == FluidPanelKind.confirmation || anchor == null) {
    return available.center - Offset(panel.width / 2, panel.height / 2);
  }
  final x = rtl ? anchor.left : anchor.right - panel.width;
  final below = anchor.bottom + 8;
  final fitsBelow = below + panel.height <= available.bottom;
  final fitsAbove = anchor.top - 8 - panel.height >= available.top;
  final y =
      kind == FluidPanelKind.controls && fitsBelow
          ? math.max(available.top, anchor.top)
          : fitsBelow
          ? below
          : fitsAbove
          ? anchor.top - 8 - panel.height
          : available.center.dy - panel.height / 2;
  return Offset(
    clamp(x, available.left, available.right - panel.width),
    clamp(y, available.top, available.bottom - panel.height),
  );
}

class _FluidRoute<T> extends PopupRoute<T> {
  _FluidRoute({
    required this.origin,
    required this.kind,
    required this.label,
    required this.reduced,
    required this.drawSurface,
    required this.themes,
    required this.builder,
  }) : super(traversalEdgeBehavior: TraversalEdgeBehavior.closedLoop);

  final Rect? origin;
  final FluidPanelKind kind;
  final String label;
  final bool reduced;
  final bool drawSurface;
  final CapturedThemes themes;
  final WidgetBuilder builder;

  @override
  bool get barrierDismissible => true;
  @override
  String get barrierLabel => label;
  @override
  Color get barrierColor => const Color(0x78000000);
  @override
  Duration get transitionDuration =>
      reduced ? Duration.zero : NuviaFluidMotion.open;
  @override
  Duration get reverseTransitionDuration =>
      reduced ? Duration.zero : NuviaFluidMotion.close;

  @override
  Widget buildPage(
    BuildContext context,
    Animation<double> animation,
    Animation<double> secondaryAnimation,
  ) {
    return LayoutBuilder(
      builder: (context, constraints) {
        final media = MediaQuery.of(context);
        final viewport = Offset.zero & constraints.biggest;
        final safe = Rect.fromLTRB(
          media.padding.left + 12,
          media.padding.top + 12,
          viewport.right - media.padding.right - 12,
          math.max(
            media.padding.top + 13,
            viewport.bottom -
                math.max(media.padding.bottom, media.viewInsets.bottom) -
                12,
          ),
        );
        final rtl = Directionality.of(context) == TextDirection.rtl;
        final location = _FluidLayout(
          available: safe,
          anchor: origin,
          kind: kind,
          rtl: rtl,
        );
        Widget content = MediaQuery(
          data: media
              .removePadding(
                removeLeft: true,
                removeTop: true,
                removeRight: true,
                removeBottom: true,
              )
              .removeViewInsets(removeBottom: true),
          child: Builder(builder: builder),
        );
        if (drawSurface) {
          content = Material(
            color: Theme.of(context).colorScheme.surfaceContainerLow,
            borderRadius: BorderRadius.circular(20),
            child: content,
          );
        } else {
          final theme = Theme.of(context);
          content = Theme(
            data: theme.copyWith(
              dialogTheme: theme.dialogTheme.copyWith(
                insetPadding: EdgeInsets.zero,
              ),
            ),
            child: content,
          );
        }
        content = Semantics(
          scopesRoute: true,
          explicitChildNodes: true,
          child: content,
        );
        final clipper = _FluidClipper(location, animation);
        return themes.wrap(
          CustomSingleChildLayout(
            delegate: location,
            child:
                reduced
                    ? content
                    : CustomPaint(
                      painter:
                          drawSurface
                              ? _FluidSurfacePainter(
                                clipper,
                                Theme.of(
                                  context,
                                ).colorScheme.surfaceContainerLow,
                              )
                              : null,
                      child: ClipRRect(
                        clipper: clipper,
                        child: AnimatedBuilder(
                          animation: animation,
                          child: content,
                          builder:
                              (context, child) => Opacity(
                                opacity: const Interval(
                                  .09,
                                  .60,
                                  curve: Curves.easeOut,
                                ).transform(animation.value),
                                child: child,
                              ),
                        ),
                      ),
                    ),
          ),
        );
      },
    );
  }
}

class _FluidLayout extends SingleChildLayoutDelegate {
  _FluidLayout({
    required this.available,
    required this.anchor,
    required this.kind,
    required this.rtl,
  });
  final Rect available;
  final Rect? anchor;
  final FluidPanelKind kind;
  final bool rtl;

  @override
  BoxConstraints getConstraintsForChild(BoxConstraints constraints) {
    final preferred = switch (kind) {
      FluidPanelKind.bubble => 280.0,
      FluidPanelKind.controls => 420.0,
      FluidPanelKind.detail => 540.0,
      FluidPanelKind.confirmation => 440.0,
    };
    final width = math.min(preferred, math.max(1.0, available.width));
    return BoxConstraints(
      minWidth: width,
      maxWidth: width,
      maxHeight: math.max(
        1.0,
        available.height * (kind == FluidPanelKind.detail ? .94 : .84),
      ),
    );
  }

  @override
  Offset getPositionForChild(Size size, Size childSize) =>
      fluidPanelPosition(available, childSize, anchor, kind, rtl);
  @override
  bool shouldRelayout(_FluidLayout oldDelegate) =>
      oldDelegate.available != available ||
      oldDelegate.anchor != anchor ||
      oldDelegate.kind != kind ||
      oldDelegate.rtl != rtl;
}

class _FluidClipper extends CustomClipper<RRect> {
  _FluidClipper(this.layout, this.animation) : super(reclip: animation);
  final _FluidLayout layout;
  final Animation<double> animation;

  @override
  RRect getClip(Size size) {
    final offset = layout.getPositionForChild(Size.zero, size);
    final target = Offset.zero & size;
    final origin =
        layout.anchor?.shift(-offset) ??
        Rect.fromCenter(
          center: target.center,
          width: size.width * .84,
          height: size.height * .88,
        );
    final t = NuviaFluidMotion.spring.transform(animation.value);
    return RRect.fromRectAndRadius(
      Rect.lerp(origin, target, t)!,
      Radius.circular(
        (origin.shortestSide / 2).clamp(12, 28) +
            (20 - (origin.shortestSide / 2).clamp(12, 28)) * t,
      ),
    );
  }

  @override
  bool shouldReclip(_FluidClipper oldClipper) =>
      layout.shouldRelayout(oldClipper.layout);
}

class _FluidSurfacePainter extends CustomPainter {
  _FluidSurfacePainter(this.clipper, this.color)
    : super(repaint: clipper.animation);
  final _FluidClipper clipper;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    if (clipper.animation.status == AnimationStatus.completed) return;
    final surface = clipper.getClip(size);
    final outline = Path()..addRRect(surface);
    canvas.drawShadow(outline, const Color(0x55000000), 7, false);
    canvas.drawRRect(surface, Paint()..color = color);
  }

  @override
  bool shouldRepaint(_FluidSurfacePainter oldDelegate) =>
      oldDelegate.color != color || clipper.shouldReclip(oldDelegate.clipper);
}
