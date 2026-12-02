import '../l10n/localization.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';

import '../app/fluid_motion.dart';
import '../app/theme.dart';

/// The dates and scroll extent belong to the currently loaded media window.
class GalleryTimelineNavigation extends StatefulWidget {
  const GalleryTimelineNavigation({
    super.key,
    required this.controller,
    required this.current,
    required this.months,
    required this.enabled,
    required this.showDates,
    required this.revision,
    required this.reducedMotion,
    required this.onJump,
    required this.child,
  });

  final ScrollController controller;
  final ValueNotifier<DateTime?> current;
  final Iterable<DateTime> months;
  final bool enabled;
  final bool showDates;
  final Object revision;
  final bool reducedMotion;
  final ValueChanged<DateTime> onJump;
  final Widget child;

  @override
  State<GalleryTimelineNavigation> createState() =>
      _GalleryTimelineNavigationState();
}

class _GalleryTimelineNavigationState extends State<GalleryTimelineNavigation> {
  final _rail = GlobalKey();
  bool _dragging = false;
  bool _scheduled = false;
  int? _pointer;
  Offset? _down;
  double? _target;

  @override
  void didUpdateWidget(GalleryTimelineNavigation oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (!widget.enabled || oldWidget.revision != widget.revision) {
      _dragging = false;
      _pointer = null;
      _down = null;
      _target = null;
    }
  }

  double get _fraction {
    final controller = widget.controller;
    if (!controller.hasClients || !controller.position.hasContentDimensions) {
      return 0;
    }
    final position = controller.position;
    if (position.maxScrollExtent <= position.minScrollExtent) return 0;
    return ((position.pixels - position.minScrollExtent) /
            (position.maxScrollExtent - position.minScrollExtent))
        .clamp(0.0, 1.0);
  }

  void _jump(double fraction) {
    final controller = widget.controller;
    if (!controller.hasClients || !controller.position.hasContentDimensions) {
      return;
    }
    final position = controller.position;
    final target =
        position.minScrollExtent +
        (position.maxScrollExtent - position.minScrollExtent) * fraction;
    if ((target - position.pixels).abs() >= 1) controller.jumpTo(target);
  }

  void _start(PointerDownEvent event) {
    if (_pointer != null) {
      _end(cancelled: true);
      return;
    }
    if (event.buttons != kPrimaryButton) return;
    _pointer = event.pointer;
    _down = event.position;
  }

  void _drag(PointerMoveEvent event) {
    if (_pointer != event.pointer || _down == null) return;
    final box = _rail.currentContext?.findRenderObject();
    if (box is! RenderBox || box.size.height <= 48) return;
    if (!_dragging) {
      if ((event.position.dy - _down!.dy).abs() < kTouchSlop) return;
      setState(() => _dragging = true);
    }
    final y = box.globalToLocal(event.position).dy;
    _target = ((y - 24) / (box.size.height - 48)).clamp(0.0, 1.0);
    if (_scheduled) return;
    _scheduled = true;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _scheduled = false;
      final target = _target;
      _target = null;
      if (mounted && widget.enabled && target != null) _jump(target);
    });
    WidgetsBinding.instance.ensureVisualUpdate();
  }

  void _end({bool cancelled = false}) {
    _pointer = null;
    _down = null;
    if (!_dragging) return;
    if (cancelled) _target = null;
    setState(() => _dragging = false);
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final strings = MaterialLocalizations.of(context);
    final reduced = NuviaMotion.reduced(context, widget.reducedMotion);
    return Stack(
      fit: StackFit.expand,
      children: [
        widget.child,
        if (widget.enabled)
          PositionedDirectional(
            top: 28,
            bottom:
                NuviaTokens.dockHeight +
                MediaQuery.viewPaddingOf(context).bottom +
                20,
            end: 8,
            width: 48,
            child: RepaintBoundary(
              child: AnimatedBuilder(
                animation: widget.controller,
                builder:
                    (context, _) => LayoutBuilder(
                      builder: (context, bounds) {
                        final fraction = _fraction;
                        final y =
                            (bounds.maxHeight - 48).clamp(
                              0.0,
                              double.infinity,
                            ) *
                            fraction;
                        return Stack(
                          key: _rail,
                          clipBehavior: Clip.none,
                          children: [
                            if (_dragging)
                              Positioned.fill(
                                child: IgnorePointer(
                                  child: Center(
                                    child: Container(
                                      width: 18,
                                      decoration: BoxDecoration(
                                        color: scheme.surfaceContainerHighest,
                                        borderRadius: BorderRadius.circular(12),
                                      ),
                                    ),
                                  ),
                                ),
                              ),
                            Positioned(
                              top: y,
                              left: 0,
                              right: 0,
                              height: 48,
                              child: Semantics(
                                slider: true,
                                label: context.l10n.fastScroll,
                                value: '${(fraction * 100).round()}%',
                                increasedValue:
                                    '${((fraction + .1).clamp(0.0, 1.0) * 100).round()}%',
                                decreasedValue:
                                    '${((fraction - .1).clamp(0.0, 1.0) * 100).round()}%',
                                onIncrease:
                                    () =>
                                        _jump((fraction + .1).clamp(0.0, 1.0)),
                                onDecrease:
                                    () =>
                                        _jump((fraction - .1).clamp(0.0, 1.0)),
                                onTap:
                                    widget.months.length > 1
                                        ? () => _chooseDate(context)
                                        : null,
                                child: Tooltip(
                                  message:
                                      widget.months.length > 1
                                          ? context.l10n.jumpToDate
                                          : context.l10n.fastScroll,
                                  triggerMode: TooltipTriggerMode.manual,
                                  child: Listener(
                                    behavior: HitTestBehavior.opaque,
                                    onPointerDown: _start,
                                    onPointerMove: _drag,
                                    onPointerUp: (event) {
                                      if (_pointer != event.pointer) return;
                                      final openDates =
                                          !_dragging &&
                                          widget.months.length > 1;
                                      _end();
                                      if (openDates) _chooseDate(context);
                                    },
                                    onPointerCancel: (event) {
                                      if (_pointer == event.pointer) {
                                        _end(cancelled: true);
                                      }
                                    },
                                    child: Center(
                                      child: AnimatedContainer(
                                        duration: NuviaMotion.duration(
                                          reduced,
                                          NuviaMotion.control,
                                        ),
                                        curve: Curves.easeOutCubic,
                                        width: _dragging ? 28 : 6,
                                        height: _dragging ? 48 : 26,
                                        decoration: BoxDecoration(
                                          color:
                                              _dragging
                                                  ? scheme.primaryContainer
                                                  : scheme.outline,
                                          borderRadius: BorderRadius.circular(
                                            14,
                                          ),
                                        ),
                                        child:
                                            _dragging
                                                ? Icon(
                                                  Icons.unfold_more,
                                                  size: 18,
                                                  color:
                                                      scheme.onPrimaryContainer,
                                                )
                                                : null,
                                      ),
                                    ),
                                  ),
                                ),
                              ),
                            ),
                            if (_dragging)
                              PositionedDirectional(
                                end: 48,
                                top: y + 8,
                                child: IgnorePointer(
                                  child: ValueListenableBuilder<DateTime?>(
                                    valueListenable: widget.current,
                                    builder:
                                        (context, month, _) => DecoratedBox(
                                          decoration: BoxDecoration(
                                            color:
                                                scheme.surfaceContainerHighest,
                                            borderRadius: BorderRadius.circular(
                                              12,
                                            ),
                                          ),
                                          child: Padding(
                                            padding: const EdgeInsets.symmetric(
                                              horizontal: 12,
                                              vertical: 6,
                                            ),
                                            child: Text(
                                              widget.showDates && month != null
                                                  ? strings.formatMonthYear(
                                                    month,
                                                  )
                                                  : '${(fraction * 100).round()}%',
                                            ),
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
          ),
      ],
    );
  }

  Future<void> _chooseDate(BuildContext context) async {
    final dates = widget.months.toList(growable: false);
    final strings = MaterialLocalizations.of(context);
    final selected = await NuviaFluidMotion.show<DateTime>(
      context: context,
      reduced: NuviaMotion.reduced(context, widget.reducedMotion),
      builder:
          (context) => SafeArea(
            top: false,
            child: ListView.builder(
              itemCount: dates.length + 1,
              itemBuilder: (context, index) {
                if (index == 0) {
                  return ListTile(
                    title: Text(
                      context.l10n.jumpToLoadedDates,
                      style: Theme.of(context).textTheme.titleLarge,
                    ),
                  );
                }
                final month = dates[index - 1];
                final showYear =
                    index == 1 || dates[index - 2].year != month.year;
                return Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    if (showYear)
                      ListTile(
                        leading: const Icon(Icons.calendar_today_outlined),
                        title: Text(
                          context.l10n.jumpToYear(strings.formatYear(month)),
                        ),
                        onTap: () => Navigator.pop(context, month),
                      ),
                    ListTile(
                      contentPadding: const EdgeInsetsDirectional.only(
                        start: 48,
                        end: 16,
                      ),
                      title: Text(strings.formatMonthYear(month)),
                      selected: month == widget.current.value,
                      trailing:
                          month == widget.current.value
                              ? const Icon(Icons.check)
                              : null,
                      onTap: () => Navigator.pop(context, month),
                    ),
                  ],
                );
              },
            ),
          ),
    );
    if (context.mounted && selected != null) widget.onJump(selected);
  }
}
