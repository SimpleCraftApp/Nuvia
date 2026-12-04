import '../l10n/localization.dart';
import 'package:flutter/material.dart';

import 'gallery_client.dart';
import 'gallery_options.dart';

const galleryGutter = 3.0;

int availableColumns(double width) =>
    ((width + galleryGutter) ~/ 74).clamp(2, 5);

/// The compact preference remains 2–5. Wider panes fit more cells at that density.
int effectiveGalleryColumns(double width, int preferred) {
  final extra = width >= 600 ? ((width - 440) ~/ 160).clamp(0, 4) : 0;
  final capacity = ((width + galleryGutter) ~/ 74).clamp(1, 9);
  return (preferred.clamp(2, 5) + extra).clamp(1, capacity);
}

int pinchGalleryPreference(double width, int preferred, int step) {
  assert(step == -1 || step == 1);
  if (step == 0) return preferred;
  final displayed = effectiveGalleryColumns(width, preferred);
  for (var next = preferred + step; next >= 2 && next <= 5; next += step) {
    if (effectiveGalleryColumns(width, next) != displayed) return next;
  }
  return preferred;
}

DateTime? galleryDate(MediaItem item, GallerySort order) {
  final taken = item.dateTaken;
  final added = item.added;
  final timestamp =
      order.usesCaptureDate &&
              taken != null &&
              taken > 0 &&
              taken <= 253402300799999
          ? taken
          : added != null && added > 0 && added <= 253402300799
          ? added * 1000
          : null;
  return timestamp == null
      ? null
      : DateTime.fromMillisecondsSinceEpoch(timestamp);
}

DateTime? gallerySection(DateTime? date, GalleryGrouping grouping) {
  if (date == null) return null;
  return switch (grouping) {
    GalleryGrouping.day => DateTime(date.year, date.month, date.day),
    GalleryGrouping.month => DateTime(date.year, date.month),
    GalleryGrouping.year => DateTime(date.year),
    GalleryGrouping.none => null,
  };
}

String gallerySectionLabel(
  MaterialLocalizations strings,
  AppLocalizations text,
  DateTime? date,
  GalleryGrouping grouping,
  DateTime now, {
  required bool relativeLabels,
}) {
  if (date == null) return text.unknownDate;
  if (grouping == GalleryGrouping.day && relativeLabels) {
    if (DateUtils.isSameDay(now, date)) return text.today;
    final yesterday = DateTime(now.year, now.month, now.day - 1);
    if (DateUtils.isSameDay(yesterday, date)) return text.yesterday;
  }
  return switch (grouping) {
    GalleryGrouping.day => strings.formatFullDate(date),
    GalleryGrouping.month => strings.formatMonthYear(date),
    GalleryGrouping.year => strings.formatYear(date),
    GalleryGrouping.none => '',
  };
}

class GalleryRow {
  const GalleryRow(
    this.offset,
    this.extent,
    this.items, {
    this.label,
    this.section,
    this.month,
  });
  final double offset;
  final double extent;
  final List<MediaItem> items;
  final String? label;
  final DateTime? section;
  final DateTime? month;
}

class GalleryLayout {
  GalleryLayout({
    required AppLocalizations text,
    required List<MediaItem> items,
    required this.width,
    required this.columns,
    required this.grouping,
    required this.sort,
    required this.headerHeight,
    required this.strings,
    required this.version,
    required this.today,
    bool relativeLabels = false,
  }) {
    DateTime? monthOf(MediaItem item) {
      final date = sort.isDate ? galleryDate(item, sort) : null;
      return date == null ? null : DateTime(date.year, date.month);
    }

    var offset = 0.0;
    var index = 0;
    while (index < items.length) {
      var end = items.length;
      if (grouping != GalleryGrouping.none) {
        final section = gallerySection(
          galleryDate(items[index], sort),
          grouping,
        );
        rows.add(
          GalleryRow(
            offset,
            headerHeight,
            const [],
            label: gallerySectionLabel(
              strings,
              text,
              section,
              grouping,
              today,
              relativeLabels: relativeLabels,
            ),
            section: section,
          ),
        );
        offset += headerHeight;
        end = index + 1;
        while (end < items.length &&
            gallerySection(galleryDate(items[end], sort), grouping) ==
                section) {
          end++;
        }
      }
      while (index < end) {
        final next = (index + columns).clamp(index + 1, end);
        final month = monthOf(items[index]);
        final row = GalleryRow(
          offset,
          tile + galleryGutter,
          items.sublist(index, next),
          month: month,
        );
        rows.add(row);
        for (final item in row.items) {
          byUri[item.uri] = row;
          final represented = monthOf(item);
          if (represented != null) {
            monthOffsets.putIfAbsent(represented, () => offset);
          }
        }
        offset += row.extent;
        index = next;
      }
    }
  }

  final double width;
  final int columns;
  final GalleryGrouping grouping;
  final GallerySort sort;
  final double headerHeight;
  final MaterialLocalizations strings;
  final int version;
  final DateTime today;
  final rows = <GalleryRow>[];
  final monthOffsets = <DateTime, double>{};
  final byUri = <String, GalleryRow>{};
  double get tile => (width - galleryGutter * (columns - 1)) / columns;

  GalleryRow? near(double offset) {
    var low = 0;
    var high = rows.length;
    while (low < high) {
      final middle = (low + high) ~/ 2;
      final row = rows[middle];
      if (row.offset + row.extent <= offset) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    while (low < rows.length && rows[low].items.isEmpty) {
      low++;
    }
    return low < rows.length ? rows[low] : null;
  }
}
