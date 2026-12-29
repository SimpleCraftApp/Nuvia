import 'package:flutter/material.dart';
import 'package:flutter/gestures.dart';

/// Local hit-test exclusions. Descendant listeners see pointer down before
/// the shell recognizer participates in the gesture arena.
class TabSwipeBlock extends StatelessWidget {
  const TabSwipeBlock({super.key, required this.child, this.blocked = true});
  final Widget child;
  final bool blocked;
  @override
  Widget build(BuildContext context) => Listener(
    behavior: HitTestBehavior.translucent,
    onPointerDown: (event) {
      if (blocked) {
        context.findAncestorStateOfType<_TabSwipeState>()?.exclude(
          event.pointer,
        );
      }
    },
    child: child,
  );
}

class TabSwipe extends StatefulWidget {
  const TabSwipe({
    super.key,
    required this.index,
    required this.children,
    required this.progress,
    required this.visit,
    required this.select,
    required this.reduced,
  });
  final int index;
  final List<Widget> children;
  final ValueNotifier<double?> progress;
  final ValueChanged<int> visit, select;
  final bool reduced;
  @override
  State<TabSwipe> createState() => _TabSwipeState();
}

class _TabSwipeState extends State<TabSwipe>
    with SingleTickerProviderStateMixin {
  late final AnimationController settle;
  @override
  void initState() {
    super.initState();
    settle = AnimationController.unbounded(vsync: this)..addListener(() {
      widget.progress.value = settle.value;
    });
  }

  final fingers = <int>{};
  int? excluded;
  int? neighbor;
  bool dragging = false;
  double width = 1, sign = 1;
  void exclude(int id) => excluded = id;
  void reset() {
    settle.stop();
    dragging = false;
    neighbor = null;
    widget.progress.value = null;
  }

  @override
  void dispose() {
    settle.dispose();
    super.dispose();
  }

  @override
  void didUpdateWidget(TabSwipe old) {
    super.didUpdateWidget(old);
    if (old.index != widget.index) {
      settle.stop();
      dragging = false;
      neighbor = null;
    }
  }

  void update(DragUpdateDetails d) {
    if (!dragging || fingers.length != 1) return;
    final current = widget.index;
    final next = ((widget.progress.value ?? current.toDouble()) -
            sign * d.delta.dx / width)
        .clamp(
          (current - 1).clamp(0, 2).toDouble(),
          (current + 1).clamp(0, 2).toDouble(),
        );
    if (next == (widget.progress.value ?? current.toDouble())) return;
    final target =
        next > current
            ? current + 1
            : next < current
            ? current - 1
            : current;
    if (neighbor != target) {
      neighbor = target;
      widget.visit(target);
    }
    widget.progress.value = next;
  }

  Future<void> finish(double velocity, {bool cancel = false}) async {
    if (!dragging) return;
    dragging = false;
    final current = widget.index;
    final position = widget.progress.value;
    if (position == null) {
      reset();
      return;
    }
    final delta = position - current;
    final speed = -velocity * sign;
    final commit =
        !cancel &&
        delta.abs() > .025 &&
        (speed.abs() > 550 ? speed * delta > 0 : delta.abs() > .34);
    final target = commit ? current + delta.sign.toInt() : current;
    if (!widget.reduced) {
      settle.value = position;
      try {
        await settle
            .animateTo(
              target.toDouble(),
              duration: Duration(
                milliseconds: (100 + 120 * (target - position).abs()).round(),
              ),
              curve: Curves.easeOutCubic,
            )
            .orCancel;
      } on TickerCanceled {
        return;
      }
    }
    if (!mounted) return;
    reset();
    if (commit) widget.select(target);
  }

  @override
  Widget build(BuildContext context) {
    final rtl = Directionality.of(context) == TextDirection.rtl;
    final edges = MediaQuery.systemGestureInsetsOf(context);
    return LayoutBuilder(
      builder: (context, c) {
        width = c.maxWidth;
        sign = rtl ? -1 : 1;
        return Listener(
          onPointerDown: (e) {
            fingers.add(e.pointer);
            if (fingers.length > 1) {
              reset();
              exclude(e.pointer);
            }
          },
          onPointerUp: (e) => fingers.remove(e.pointer),
          onPointerCancel: (e) {
            fingers.remove(e.pointer);
            reset();
          },
          child: RawGestureDetector(
            behavior: HitTestBehavior.opaque,
            gestures: {
              _TabDrag: GestureRecognizerFactoryWithHandlers<_TabDrag>(
                () => _TabDrag(),
                (r) {
                  r.allowed =
                      (e) =>
                          !settle.isAnimating &&
                          excluded != e.pointer &&
                          fingers.isEmpty &&
                          e.localPosition.dx >
                              edges.left.clamp(24.0, double.infinity) &&
                          width - e.localPosition.dx >
                              edges.right.clamp(24.0, double.infinity);
                  r.onStart = (_) {
                    dragging = fingers.length == 1;
                  };
                  r.onUpdate = update;
                  r.onEnd = (d) => finish(d.velocity.pixelsPerSecond.dx);
                  r.onCancel = () => finish(0, cancel: true);
                },
              ),
            },
            child: ClipRect(
              child: ValueListenableBuilder<double?>(
                valueListenable: widget.progress,
                builder: (context, pos, _) {
                  final page = pos ?? widget.index.toDouble();
                  return Stack(
                    fit: StackFit.expand,
                    children: [
                      for (final (i, child) in widget.children.indexed)
                        Offstage(
                          offstage: i != widget.index && (i - page).abs() >= 1,
                          child: ExcludeSemantics(
                            excluding: i != widget.index,
                            child: IgnorePointer(
                              ignoring: i != widget.index || pos != null,
                              child: FractionalTranslation(
                                translation: Offset((i - page) * sign, 0),
                                child: TickerMode(
                                  enabled: i == widget.index,
                                  child: RepaintBoundary(child: child),
                                ),
                              ),
                            ),
                          ),
                        ),
                    ],
                  );
                },
              ),
            ),
          ),
        );
      },
    );
  }
}

class _TabDrag extends HorizontalDragGestureRecognizer {
  late bool Function(PointerDownEvent) allowed;
  @override
  bool isPointerAllowed(PointerEvent event) =>
      event is PointerDownEvent &&
      event.kind == PointerDeviceKind.touch &&
      allowed(event) &&
      super.isPointerAllowed(event);
}
