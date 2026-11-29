import 'package:flutter/rendering.dart';
import 'package:flutter/widgets.dart';

/// Geometry only. The native viewer obtains its own authorized preview.
Map<String, double>? viewerOrigin(
  BuildContext context, {
  required double cornerRadius,
  required bool reducedMotion,
}) {
  if (reducedMotion || MediaQuery.viewInsetsOf(context).bottom > 0) return null;
  final box = context.findRenderObject();
  if (box is! RenderBox || !box.attached || !box.hasSize || box.size.isEmpty) {
    return null;
  }
  final origin = box.localToGlobal(Offset.zero);
  final end = box.localToGlobal(box.size.bottomRight(Offset.zero));
  if (!origin.isFinite || !end.isFinite) return null;
  final view = View.of(context);
  final scale = view.devicePixelRatio;
  final rect = Rect.fromPoints(origin * scale, end * scale);
  var viewport = Offset.zero & view.physicalSize;
  final scrolling = RenderAbstractViewport.maybeOf(box);
  if (scrolling != null) {
    final clip = MatrixUtils.transformRect(
      scrolling.getTransformTo(null),
      scrolling.paintBounds,
    );
    viewport = viewport.intersect(
      Rect.fromPoints(clip.topLeft * scale, clip.bottomRight * scale),
    );
  }
  final visible = rect.intersect(viewport);
  if (visible.width < rect.width - 1 || visible.height < rect.height - 1) {
    return null;
  }
  return {
    'left': rect.left,
    'top': rect.top,
    'right': rect.right,
    'bottom': rect.bottom,
    'radius': cornerRadius * scale,
  };
}
