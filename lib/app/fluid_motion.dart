import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'haptics.dart';
import 'package:flutter/rendering.dart';

enum FluidPanelKind {
  bubble,
  controls,
  galleryOptions,
  detail,
  confirmation,
  picker,
  mediaConfirmation,
}

/// One route owns the barrier, focus and reversed geometry for Nuvia surfaces.
abstract final class NuviaFluidMotion {
  static const open = Duration(milliseconds: 310);
  static const close = Duration(milliseconds: 190);
  static const spring = Cubic(.23, .86, .36, 1.06);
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
    bool minimal = false,
    VoidCallback? onClosed,
    bool waitForClose = false,
  }) {
    NuviaHaptics.feedback(context);
    final navigator = Navigator.of(context, rootNavigator: true);
    Rect? inOverlay(Rect? global) {
      if (global == null) return null;
      final overlay = navigator.overlay?.context.findRenderObject();
      return overlay is RenderBox && overlay.attached
          ? global.shift(overlay.globalToLocal(Offset.zero))
          : global;
    }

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
    final route = _FluidRoute<T>(
      origin: inOverlay(origin),
      kind: kind,
      label: MaterialLocalizations.of(context).modalBarrierDismissLabel,
      themes: InheritedTheme.capture(from: context, to: navigator.context),
      reduced: reduced || MediaQuery.disableAnimationsOf(context),
      drawSurface: drawSurface,
      minimal: minimal && !MediaQuery.accessibleNavigationOf(context),
      liveAnchor:
          anchor == null
              ? null
              : () {
                if (!anchor.mounted) return null;
                final render = anchor.findRenderObject();
                return render is RenderBox && render.attached && render.hasSize
                    ? inOverlay(render.localToGlobal(Offset.zero) & render.size)
                    : null;
              },
      builder: builder,
    );
    final result = navigator.push<T>(route);
    if (onClosed != null) route.completed.whenComplete(onClosed);
    return waitForClose ? route.completed : result;
  }

  static PageRoute<T> page<T>(WidgetBuilder builder, {required bool reduced}) =>
      PageRouteBuilder<T>(
        transitionDuration:
            reduced ? Duration.zero : const Duration(milliseconds: 300),
        reverseTransitionDuration:
            reduced ? Duration.zero : const Duration(milliseconds: 245),
        pageBuilder: (context, _, _) => builder(context),
        transitionsBuilder:
            (context, animation, _, child) =>
                reduced
                    ? child
                    : SlideTransition(
                      textDirection: Directionality.of(context),
                      position: animation.drive(
                        Tween(
                          begin: const Offset(.16, 0),
                          end: Offset.zero,
                        ).chain(CurveTween(curve: Curves.easeOutCubic)),
                      ),
                      child: child,
                    ),
      );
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
  if (kind == FluidPanelKind.picker ||
      kind == FluidPanelKind.mediaConfirmation) {
    return Offset(
      clamp(x, available.left, available.right - panel.width),
      clamp(anchor.top - 6, available.top, available.bottom - panel.height),
    );
  }
  final below = anchor.bottom + 8;
  final fitsBelow = below + panel.height <= available.bottom;
  final fitsAbove = anchor.top - 8 - panel.height >= available.top;
  final y =
      kind == FluidPanelKind.galleryOptions ||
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
    required this.minimal,
    required this.liveAnchor,
    required this.themes,
    required this.builder,
  }) : super(traversalEdgeBehavior: TraversalEdgeBehavior.closedLoop);

  final Rect? origin;
  final FluidPanelKind kind;
  final String label;
  final bool reduced;
  final bool drawSurface;
  final bool minimal;
  final Rect? Function()? liveAnchor;
  bool get v4 =>
      kind == FluidPanelKind.picker || kind == FluidPanelKind.mediaConfirmation;
  final CapturedThemes themes;
  final WidgetBuilder builder;

  @override
  bool get barrierDismissible => true;
  @override
  String get barrierLabel => label;
  @override
  Color get barrierColor =>
      kind == FluidPanelKind.galleryOptions
          ? const Color(0x4208090D)
          : const Color(0x78000000);
  @override
  Duration get transitionDuration =>
      reduced && !minimal
          ? Duration.zero
          : minimal
          ? const Duration(milliseconds: 110)
          : v4
          ? const Duration(milliseconds: 380)
          : kind == FluidPanelKind.galleryOptions
          ? const Duration(milliseconds: 288)
          : NuviaFluidMotion.open;
  @override
  Duration get reverseTransitionDuration =>
      reduced && !minimal
          ? Duration.zero
          : minimal
          ? const Duration(milliseconds: 85)
          : v4
          ? const Duration(milliseconds: 260)
          : kind == FluidPanelKind.galleryOptions
          ? const Duration(milliseconds: 208)
          : NuviaFluidMotion.close;

  CurvedAnimation? _geometry;

  CurvedAnimation _track(Animation<double> animation) =>
      _geometry ??= CurvedAnimation(
        parent: animation,
        curve: v4 ? const Cubic(.2, .9, .2, 1) : NuviaFluidMotion.spring,
        reverseCurve:
            v4
                ? const FlippedCurve(Cubic(.5, 0, .15, 1))
                : const FlippedCurve(NuviaFluidMotion.retreat),
      );

  @override
  void dispose() {
    _geometry?.dispose();
    super.dispose();
  }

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
            borderRadius: BorderRadius.circular(location.radius),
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
        final clipper =
            reduced
                ? null
                : _FluidClipper(
                  location,
                  _track(animation),
                  v4 ? liveAnchor : null,
                );
        return themes.wrap(
          CustomSingleChildLayout(
            delegate: location,
            child:
                reduced
                    ? (minimal
                        ? FadeTransition(opacity: animation, child: content)
                        : content)
                    : CustomPaint(
                      painter:
                          drawSurface
                              ? _FluidSurfacePainter(
                                clipper!,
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
  double get radius => switch (kind) {
    FluidPanelKind.picker || FluidPanelKind.mediaConfirmation => 24,
    FluidPanelKind.galleryOptions => 22,
    _ => 20,
  };

  @override
  BoxConstraints getConstraintsForChild(BoxConstraints constraints) {
    final preferred = switch (kind) {
      FluidPanelKind.bubble => 280.0,
      FluidPanelKind.galleryOptions => 266.0,
      FluidPanelKind.controls => 420.0,
      FluidPanelKind.detail => 540.0,
      FluidPanelKind.confirmation => 440.0,
      FluidPanelKind.picker => 344.0,
      FluidPanelKind.mediaConfirmation => 338.0,
    };
    final width = math.min(preferred, math.max(1.0, available.width));
    return BoxConstraints(
      minWidth: width,
      maxWidth: width,
      maxHeight: math.max(
        1.0,
        available.height *
            (radius == 24 || kind == FluidPanelKind.detail ? .94 : .84),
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
  _FluidClipper(this.layout, this.animation, this.liveAnchor)
    : super(reclip: animation);
  final _FluidLayout layout;
  final Animation<double> animation;
  final Rect? Function()? liveAnchor;
  Rect? _returnOrigin;

  @override
  RRect getClip(Size size) {
    final offset = layout.getPositionForChild(Size.zero, size);
    final target = Offset.zero & size;
    if (animation.status == AnimationStatus.reverse && _returnOrigin == null) {
      _returnOrigin = liveAnchor?.call() ?? layout.anchor;
    }
    final origin =
        (_returnOrigin ?? layout.anchor)?.shift(-offset) ??
        Rect.fromCenter(
          center: target.center,
          width: size.width * .84,
          height: size.height * .88,
        );
    final t = animation.value;
    final startRadius =
        layout.kind == FluidPanelKind.galleryOptions
            ? 13.0
            : layout.kind == FluidPanelKind.picker
            ? 0.0
            : (origin.shortestSide / 2).clamp(12.0, 28.0);
    return RRect.fromRectAndRadius(
      Rect.lerp(origin, target, t)!,
      Radius.circular(startRadius + (layout.radius - startRadius) * t),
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
