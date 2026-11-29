import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../app/theme.dart';

class NuviaNavigationDock extends StatelessWidget {
  const NuviaNavigationDock({
    super.key,
    required this.selected,
    required this.onDestinationSelected,
    required this.reducedMotion,
  });

  final int selected;
  final ValueChanged<int> onDestinationSelected;
  final bool reducedMotion;

  static const _labels = ['Photos', 'Albums', 'Settings'];
  static const _activeWidths = [115.0, 111.0, 122.0];

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final dark = theme.brightness == Brightness.dark;
    final amoled = theme.colorScheme.surface == Colors.black;
    final shell = Color(
      amoled
          ? 0xff181a1f
          : dark
          ? 0xff202228
          : 0xff272a30,
    );
    final inactive = Color(dark ? 0xffc8cbd3 : 0xffd3d6de);
    final fill = Color(dark ? 0xffdbe0e7 : 0xffe1e5ec);
    const onActive = Color(0xff1b2028);
    final duration = NuviaMotion.duration(
      reducedMotion,
      NuviaMotion.navigation,
    );

    return RepaintBoundary(
      child: SafeArea(
        top: false,
        minimum: const EdgeInsets.fromLTRB(13, 4, 13, 8),
        child: Align(
          alignment: Alignment.bottomCenter,
          heightFactor: 1,
          child: ConstrainedBox(
            constraints: const BoxConstraints(
              maxWidth: NuviaTokens.dockMaxWidth,
            ),
            child: SizedBox(
              width: double.infinity,
              height: NuviaTokens.dockHeight,
              child: Material(
                key: const ValueKey('dock-shell'),
                color: shell,
                shape: const StadiumBorder(),
                elevation: 4,
                shadowColor: Colors.black45,
                child: Padding(
                  padding: const EdgeInsets.all(NuviaTokens.dockInset),
                  child: LayoutBuilder(
                    builder: (context, constraints) {
                      final width = constraints.maxWidth;
                      final active = math.min(
                        _activeWidths[selected],
                        math.max(0.0, width - 2 * NuviaTokens.touch),
                      );
                      final other = (width - active) / 2;
                      final rtl =
                          Directionality.of(context) == TextDirection.rtl;
                      var start = 0.0;
                      final bounds = <Rect>[];
                      for (final index in _labels.indexed.map(
                        (entry) => entry.$1,
                      )) {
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
                      final indicator = bounds[selected];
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
                          for (final (index, label) in _labels.indexed)
                            AnimatedPositioned.fromRect(
                              key: ValueKey(label),
                              rect: bounds[index],
                              duration: duration,
                              curve: NuviaMotion.settle,
                              child: _Destination(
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

class _Destination extends StatelessWidget {
  const _Destination({
    required this.label,
    required this.index,
    required this.selected,
    required this.color,
    required this.duration,
    required this.onTap,
  });

  final String label;
  final int index;
  final bool selected;
  final Color color;
  final Duration duration;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => Semantics(
    key: ValueKey('dock-$label'),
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
                    final labelWidth = math.max(0.0, constraints.maxWidth - 37);
                    final labelHeight = MediaQuery.textScalerOf(
                      context,
                    ).scale(12);
                    final canShow = labelWidth >= 32 && labelHeight <= 34;
                    return Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        TweenAnimationBuilder<Color?>(
                          tween: ColorTween(end: color),
                          duration: duration,
                          builder:
                              (context, ink, _) => CustomPaint(
                                size: const Size.square(23),
                                painter: _NavigationGlyph(index, ink!),
                              ),
                        ),
                        if (canShow && amount > 0) ...[
                          SizedBox(width: 7 * amount),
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
                                    overflow: TextOverflow.ellipsis,
                                    style: NuviaTokens.weight(
                                      TextStyle(
                                        color: color,
                                        fontSize: 12,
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
