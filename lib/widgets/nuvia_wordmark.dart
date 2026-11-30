import 'dart:ui' as ui;

import 'package:flutter/material.dart';

import '../app/fluid_motion.dart';

class NuviaWordmark extends StatefulWidget {
  const NuviaWordmark({
    super.key,
    required this.animate,
    required this.reduced,
    required this.onStarted,
  });

  final bool animate;
  final bool reduced;
  final VoidCallback onStarted;

  @override
  State<NuviaWordmark> createState() => _NuviaWordmarkState();
}

class _NuviaWordmarkState extends State<NuviaWordmark>
    with SingleTickerProviderStateMixin {
  late final controller = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 1050),
    value: 1,
  );
  bool started = false;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    _start();
  }

  @override
  void didUpdateWidget(NuviaWordmark oldWidget) {
    super.didUpdateWidget(oldWidget);
    _start();
  }

  void _start() {
    if (widget.reduced && controller.isAnimating) controller.value = 1;
    if (started || !widget.animate) return;
    started = true;
    widget.onStarted();
    if (!widget.reduced) controller.forward(from: 0);
  }

  @override
  void dispose() {
    controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Semantics(
    header: true,
    label: 'Nuvia',
    child: RepaintBoundary(
      child: CustomPaint(
        size: const Size(132, 43),
        painter: _WordmarkPainter(
          controller,
          Theme.of(context).colorScheme.onSurface,
        ),
      ),
    ),
  );
}

class _WordmarkPainter extends CustomPainter {
  _WordmarkPainter(this.progress, this.ink) : super(repaint: progress);
  final Animation<double> progress;
  final Color ink;
  static const _left = Rect.fromLTWH(14, 14, 21.5, 100);
  static const _right = Rect.fromLTWH(65.5, 14, 21.5, 100);
  static const _radius = Radius.circular(10.75);
  static const _a = Offset(24.75, 24.75);
  static const _b = Offset(76.25, 103.25);
  static final _pillMask =
      Path()
        ..addRRect(RRect.fromRectAndRadius(_left, _radius))
        ..addRRect(RRect.fromRectAndRadius(_right, _radius));
  static final _strokeMask =
      Path()
        ..addRRect(RRect.fromRectAndRadius(_left, _radius))
        ..addRRect(RRect.fromRectAndRadius(_right, _radius));
  static final _sheenMask =
      (() {
        final capsule =
            Path()..addRRect(
              RRect.fromRectAndRadius(
                Rect.fromLTWH(0, -10.75, (_b - _a).distance, 21.5),
                _radius,
              ),
            );
        final matrix =
            Matrix4.identity()
              ..translate(_a.dx, _a.dy)
              ..rotateZ((_b - _a).direction);
        return Path.combine(
          PathOperation.union,
          _strokeMask,
          capsule.transform(matrix.storage),
        );
      })();

  @override
  void paint(Canvas canvas, Size size) {
    final time = progress.value;
    double stage(
      double start,
      double end, [
      Curve curve = Curves.easeOutCubic,
    ]) => curve.transform(((time - start) / (end - start)).clamp(0.0, 1.0));
    canvas.scale(size.width / 393, size.height / 128);

    void stem(Rect rect, double reveal, bool fromBottom, List<Color> colors) {
      if (reveal <= 0) return;
      canvas.save();
      canvas.clipRect(
        Rect.fromLTRB(
          rect.left,
          fromBottom ? rect.bottom - rect.height * reveal : rect.top,
          rect.right,
          fromBottom ? rect.bottom : rect.top + rect.height * reveal,
        ),
      );
      canvas.drawRRect(
        RRect.fromRectAndRadius(rect, _radius),
        Paint()
          ..shader = ui.Gradient.linear(
            rect.topCenter,
            rect.bottomCenter,
            colors,
            colors.length == 3 ? [0, .55, 1] : null,
          ),
      );
      canvas.restore();
    }

    stem(_left, stage(0, .48), true, const [
      Color(0xffa4eac8),
      Color(0xff62c4b2),
      Color(0xff3f8f86),
    ]);
    stem(_right, stage(.10, .54), false, const [
      Color(0xff93e6b8),
      Color(0xff4db782),
    ]);
    final trace = stage(.24, .66);
    if (trace > 0) {
      final end = Offset.lerp(_a, _b, trace)!;
      final shadow =
          Paint()
            ..color = const Color(0x4d0e3b36)
            ..strokeWidth = 21.5
            ..strokeCap = StrokeCap.round;
      canvas.save();
      canvas.clipPath(_pillMask);
      canvas.drawLine(
        _a + const Offset(1.2, 2.6),
        end + const Offset(1.2, 2.6),
        shadow,
      );
      canvas.restore();
      canvas.drawLine(
        _a,
        end,
        Paint()
          ..strokeWidth = 21.5
          ..strokeCap = StrokeCap.round
          ..shader = ui.Gradient.linear(
            const Offset(22, 20),
            const Offset(78, 108),
            const [Color(0xffcbf1dc), Color(0xff93dfb8), Color(0xff6ccf9b)],
            [0, .5, 1],
          ),
      );
    }

    final dot = stage(.47, .75, NuviaFluidMotion.spring);
    if (dot > 0) {
      canvas.drawCircle(
        const Offset(54.5, 29.5),
        5.9 * dot,
        Paint()
          ..shader = ui.Gradient.linear(
            const Offset(54.5, 23.6),
            const Offset(54.5, 35.4),
            const [Color(0xffffce7e), Color(0xfff0903a)],
          ),
      );
    }
    if (time > .77 && time < 1) {
      final x = -30 + 130 * stage(.77, 1, Curves.linear);
      canvas.save();
      canvas.clipPath(_sheenMask);
      canvas.drawRect(
        Rect.fromLTWH(x, 0, 26, 128),
        Paint()
          ..shader = ui.Gradient.linear(
            Offset(x, 0),
            Offset(x + 26, 0),
            const [Color(0x00ffffff), Color(0x35ffffff), Color(0x00ffffff)],
            [0, .5, 1],
          ),
      );
      canvas.restore();
    }

    for (final (index, letter) in _letters.indexed) {
      final reveal = stage(
        .33 + index * .064,
        .73 + index * .064,
        NuviaFluidMotion.spring,
      );
      canvas.save();
      canvas.translate(0, 19 * (1 - reveal));
      canvas.drawPath(
        letter,
        Paint()..color = ink.withValues(alpha: reveal.clamp(0.0, 1.0)),
      );
      canvas.restore();
    }
  }

  @override
  bool shouldRepaint(_WordmarkPainter oldDelegate) =>
      oldDelegate.ink != ink || oldDelegate.progress != progress;
}

final _letters = <Path>[
  Path()
    ..moveTo(129.7778, 115.6296)
    ..quadraticBezierTo(119.8519, 115.6296, 112.2222, 111.5556)
    ..quadraticBezierTo(104.5926, 107.4815, 100.2963, 100.2963)
    ..quadraticBezierTo(96.0, 93.1111, 96.0, 83.7778)
    ..lineTo(96.0, 42.0)
    ..lineTo(118.6667, 42.0)
    ..lineTo(118.6667, 83.4815)
    ..quadraticBezierTo(118.6667, 87.1852, 119.9259, 89.8519)
    ..quadraticBezierTo(121.1852, 92.5185, 123.7037, 94.0)
    ..quadraticBezierTo(126.2222, 95.4815, 129.7778, 95.4815)
    ..quadraticBezierTo(134.8148, 95.4815, 137.7778, 92.2963)
    ..quadraticBezierTo(140.7407, 89.1111, 140.7407, 83.4815)
    ..lineTo(140.7407, 42.0)
    ..lineTo(163.4074, 42.0)
    ..lineTo(163.4074, 83.6296)
    ..quadraticBezierTo(163.4074, 93.1111, 159.1111, 100.2963)
    ..quadraticBezierTo(154.8148, 107.4815, 147.2593, 111.5556)
    ..quadraticBezierTo(139.7037, 115.6296, 129.7778, 115.6296)
    ..close(),
  Path()
    ..moveTo(201.2963, 114.0)
    ..lineTo(170.7778, 42.0)
    ..lineTo(195.2222, 42.0)
    ..lineTo(215.963, 102.0)
    ..lineTo(205.2963, 102.0)
    ..lineTo(226.037, 42.0)
    ..lineTo(250.037, 42.0)
    ..lineTo(219.5185, 114.0)
    ..close(),
  Path()
    ..moveTo(259.1852, 114.0)
    ..lineTo(259.1852, 42.0)
    ..lineTo(281.8519, 42.0)
    ..lineTo(281.8519, 114.0)
    ..close()
    ..moveTo(270.5926, 32.0741)
    ..quadraticBezierTo(265.2593, 32.0741, 261.7778, 28.4444)
    ..quadraticBezierTo(258.2963, 24.8148, 258.2963, 19.6296)
    ..quadraticBezierTo(258.2963, 14.2963, 261.7778, 10.7407)
    ..quadraticBezierTo(265.2593, 7.1852, 270.5926, 7.1852)
    ..quadraticBezierTo(275.9259, 7.1852, 279.3333, 10.7407)
    ..quadraticBezierTo(282.7407, 14.2963, 282.7407, 19.6296)
    ..quadraticBezierTo(282.7407, 24.8148, 279.3333, 28.4444)
    ..quadraticBezierTo(275.9259, 32.0741, 270.5926, 32.0741)
    ..close(),
  Path()
    ..moveTo(328.9259, 115.4815)
    ..quadraticBezierTo(319.0, 115.4815, 311.2222, 110.5926)
    ..quadraticBezierTo(303.4444, 105.7037, 298.9259, 97.2593)
    ..quadraticBezierTo(294.4074, 88.8148, 294.4074, 78.0)
    ..quadraticBezierTo(294.4074, 67.1852, 298.9259, 58.7407)
    ..quadraticBezierTo(303.4444, 50.2963, 311.2222, 45.4074)
    ..quadraticBezierTo(319.0, 40.5185, 328.9259, 40.5185)
    ..quadraticBezierTo(336.1852, 40.5185, 342.037, 43.3333)
    ..quadraticBezierTo(347.8889, 46.1481, 351.5926, 51.1111)
    ..quadraticBezierTo(355.2963, 56.0741, 355.7407, 62.4444)
    ..lineTo(355.7407, 93.5556)
    ..quadraticBezierTo(355.2963, 99.9259, 351.6667, 104.8889)
    ..quadraticBezierTo(348.037, 109.8519, 342.1111, 112.6667)
    ..quadraticBezierTo(336.1852, 115.4815, 328.9259, 115.4815)
    ..close()
    ..moveTo(333.5185, 95.037)
    ..quadraticBezierTo(340.7778, 95.037, 345.2222, 90.2222)
    ..quadraticBezierTo(349.6667, 85.4074, 349.6667, 78.0)
    ..quadraticBezierTo(349.6667, 72.963, 347.6667, 69.1111)
    ..quadraticBezierTo(345.6667, 65.2593, 342.037, 63.1111)
    ..quadraticBezierTo(338.4074, 60.963, 333.6667, 60.963)
    ..quadraticBezierTo(328.9259, 60.963, 325.2963, 63.1111)
    ..quadraticBezierTo(321.6667, 65.2593, 319.5185, 69.1111)
    ..quadraticBezierTo(317.3704, 72.963, 317.3704, 78.0)
    ..quadraticBezierTo(317.3704, 82.8889, 319.4444, 86.7407)
    ..quadraticBezierTo(321.5185, 90.5926, 325.2222, 92.8148)
    ..quadraticBezierTo(328.9259, 95.037, 333.5185, 95.037)
    ..close()
    ..moveTo(348.7778, 114.0)
    ..lineTo(348.7778, 94.5926)
    ..lineTo(352.1852, 77.1111)
    ..lineTo(348.7778, 59.6296)
    ..lineTo(348.7778, 42.0)
    ..lineTo(371.0, 42.0)
    ..lineTo(371.0, 114.0)
    ..close(),
];
