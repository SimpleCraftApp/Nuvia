import 'package:flutter/material.dart';

import '../app/theme.dart';

/// Accumulates travel in one direction before changing the dock target.
class GalleryDockVisibility extends ValueNotifier<bool> {
  GalleryDockVisibility() : super(false);

  double _travel = 0;

  void show() {
    _travel = 0;
    value = false;
  }

  void userScroll(
    double delta, {
    required bool atStart,
    required bool scrollable,
  }) {
    if (atStart || !scrollable) {
      show();
      return;
    }
    if (!delta.isFinite || delta.abs() < .5) return;
    _travel = (_travel.sign == delta.sign ? _travel : 0) + delta;
    if ((!value && _travel >= 40) || (value && _travel <= -18)) {
      _travel = 0;
      value = !value;
    }
  }

  void endScroll() => _travel = 0;
}

/// Programmatic jumps and layout changes do not start a user scroll.
class GalleryDockScrollRegion extends StatefulWidget {
  const GalleryDockScrollRegion({
    super.key,
    required this.visibility,
    required this.enabled,
    required this.child,
  });

  final GalleryDockVisibility? visibility;
  final bool Function() enabled;
  final Widget child;

  @override
  State<GalleryDockScrollRegion> createState() =>
      _GalleryDockScrollRegionState();
}

class _GalleryDockScrollRegionState extends State<GalleryDockScrollRegion> {
  bool _drag = false;

  bool _scroll(ScrollNotification event) {
    if (event.depth != 0 || event.metrics.axis != Axis.vertical) return false;
    final visibility = widget.visibility;
    if (visibility == null || !widget.enabled()) {
      _drag = false;
      visibility?.endScroll();
      return false;
    }
    if (event is ScrollStartNotification) {
      _drag = event.dragDetails != null;
      visibility.endScroll();
    } else if (event is ScrollUpdateNotification) {
      _drag |= event.dragDetails != null;
      if (_drag && !event.metrics.outOfRange) {
        visibility.userScroll(
          event.scrollDelta ?? 0,
          atStart: event.metrics.extentBefore <= 2,
          scrollable:
              event.metrics.maxScrollExtent - event.metrics.minScrollExtent > 2,
        );
      }
    } else if (event is ScrollEndNotification) {
      _drag = false;
      visibility.endScroll();
    }
    return false;
  }

  @override
  Widget build(BuildContext context) =>
      NotificationListener<ScrollMetricsNotification>(
        onNotification: (event) {
          if (event.depth == 0 &&
              widget.enabled() &&
              (event.metrics.extentBefore <= 2 ||
                  event.metrics.maxScrollExtent -
                          event.metrics.minScrollExtent <=
                      2)) {
            widget.visibility?.show();
          }
          return false;
        },
        child: NotificationListener<ScrollNotification>(
          onNotification: _scroll,
          child: widget.child,
        ),
      );
}

class AdaptiveGalleryDock extends StatefulWidget {
  const AdaptiveGalleryDock({
    super.key,
    required this.visibility,
    required this.enabled,
    required this.reduced,
    required this.child,
  });

  final GalleryDockVisibility visibility;
  final bool enabled;
  final bool reduced;
  final Widget child;

  @override
  State<AdaptiveGalleryDock> createState() => _AdaptiveGalleryDockState();
}

class _AdaptiveGalleryDockState extends State<AdaptiveGalleryDock>
    with SingleTickerProviderStateMixin {
  late final _motion = AnimationController(
    vsync: this,
    duration: NuviaMotion.control,
  );
  bool _hidden = false;

  @override
  void initState() {
    super.initState();
    widget.visibility.addListener(_update);
  }

  @override
  void didUpdateWidget(AdaptiveGalleryDock oldWidget) {
    super.didUpdateWidget(oldWidget);
    _update();
  }

  void _update() {
    final hidden = widget.enabled && widget.visibility.value;
    if (_hidden == hidden && (!widget.reduced || !_motion.isAnimating)) return;
    _hidden = hidden;
    final target = hidden ? 1.0 : 0.0;
    if (widget.reduced || !widget.enabled) {
      _motion.value = target;
    } else {
      _motion.animateTo(target, curve: NuviaMotion.settle);
    }
  }

  @override
  void dispose() {
    widget.visibility.removeListener(_update);
    _motion.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => AnimatedBuilder(
    animation: _motion,
    child: widget.child,
    builder:
        (context, child) => IgnorePointer(
          ignoring: _hidden,
          child: ExcludeFocus(
            excluding: _hidden,
            child: ExcludeSemantics(
              excluding: _hidden,
              child: FractionalTranslation(
                translation: Offset(0, _motion.value * 1.08),
                child: Opacity(
                  key: const ValueKey('adaptive-dock-opacity'),
                  opacity: 1 - _motion.value,
                  child: child,
                ),
              ),
            ),
          ),
        ),
  );
}
