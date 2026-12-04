import 'dart:ui' show DisplayFeatureState, DisplayFeatureType;

import 'package:flutter/material.dart';

/// Keeps the Navigator mounted while a separating hinge changes its usable pane.
class NuviaDisplayRegion extends StatelessWidget {
  const NuviaDisplayRegion({super.key, required this.child});

  final Widget child;

  static Rect usablePane(MediaQueryData media, TextDirection direction) {
    final viewport = Offset.zero & media.size;
    final avoid = media.displayFeatures
        .where(
          (feature) =>
              feature.type == DisplayFeatureType.hinge ||
              (feature.type == DisplayFeatureType.fold &&
                  feature.state == DisplayFeatureState.postureHalfOpened),
        )
        .map((feature) => feature.bounds);
    return DisplayFeatureSubScreen.subScreensInBounds(viewport, avoid).fold(
      Rect.zero,
      (best, pane) {
        final area = pane.width * pane.height;
        final bestArea = best.width * best.height;
        final earlier =
            pane.top < best.top ||
            (pane.top == best.top &&
                (direction == TextDirection.rtl
                    ? pane.right > best.right
                    : pane.left < best.left));
        return area > bestArea || (area == bestArea && earlier) ? pane : best;
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final media = MediaQuery.of(context);
    final viewport = Offset.zero & media.size;
    final pane = usablePane(media, Directionality.of(context));
    final visible = pane.isEmpty ? viewport : pane;
    return ColoredBox(
      color: Theme.of(context).colorScheme.surface,
      child: Stack(
        fit: StackFit.expand,
        children: [
          Positioned.fromRect(
            rect: visible,
            child: MediaQuery(
              data: media
                  .removeDisplayFeatures(visible)
                  .copyWith(size: visible.size),
              child: child,
            ),
          ),
        ],
      ),
    );
  }
}
