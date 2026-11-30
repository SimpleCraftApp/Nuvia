import 'package:flutter/rendering.dart' show ScrollDirection;
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/app/performance_diagnostics.dart';
import 'package:nuvia/media/gallery_client.dart';
import 'package:nuvia/media/gallery_widgets.dart';

void main() {
  test(
    'visible tiles take priority and reversing changes the prefetch side',
    () {
      ThumbnailPriority rank(double start, ScrollDirection direction) =>
          galleryThumbnailPriority(
            start: start,
            end: start + 100,
            viewportStart: 200,
            viewportSize: 400,
            direction: direction,
          );
      expect(rank(150, ScrollDirection.forward), ThumbnailPriority.visible);
      expect(rank(100, ScrollDirection.forward), ThumbnailPriority.ahead);
      expect(rank(600, ScrollDirection.reverse), ThumbnailPriority.ahead);
      expect(rank(600, ScrollDirection.forward), ThumbnailPriority.nearby);
      expect(rank(100, ScrollDirection.reverse), ThumbnailPriority.nearby);
      expect(rank(850, ScrollDirection.reverse), ThumbnailPriority.other);
    },
  );

  test(
    'profile timing percentiles use only the most recent bounded samples',
    () {
      final stats = PerformanceTimingWindow(4);
      expect(stats.summary()['p95Ms'], isNull);
      for (final duration in [1000, 1, 2, 3, 4]) {
        stats.add(Duration(milliseconds: duration));
      }
      expect(stats.summary(), {
        'count': 5,
        'sampled': 4,
        'p50Ms': 2.0,
        'p95Ms': 4.0,
        'p99Ms': 4.0,
      });
    },
  );
}
