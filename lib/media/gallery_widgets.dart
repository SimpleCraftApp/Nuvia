import 'dart:async';
import 'dart:math' as math;
import 'dart:typed_data';

import 'package:flutter/material.dart';

import '../app/preferences.dart';
import '../widgets/common.dart';
import 'gallery_client.dart';
import 'gallery_layout.dart';
import 'gallery_options.dart';
import 'gallery_session.dart';

class GalleryGate extends StatelessWidget {
  const GalleryGate({super.key, required this.session, required this.child});

  final GallerySession session;
  final Widget child;

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: session,
    builder: (context, _) {
      final blocked = session.checking || session.failed || !session.allowed;
      final Widget? status;
      if (session.checking) {
        status = const GalleryLoadingState();
      } else if (session.failed) {
        status = GalleryStatus(
          title: 'Gallery is unavailable',
          message: 'Try checking media access again.',
          action: 'Retry',
          onAction: () => session.refresh(verify: true),
        );
      } else if (!session.allowed) {
        status = GalleryStatus(
          title: 'Allow access to your media',
          message:
              'Nuvia shows the photos and videos you allow on this device.',
          action:
              session.access?.settings == true
                  ? 'Open Settings'
                  : 'Allow access',
          onAction: session.manageAccess,
        );
      } else {
        status = null;
      }
      return Stack(
        fit: StackFit.expand,
        children: [
          Offstage(
            offstage: blocked,
            child: TickerMode(
              enabled: !blocked,
              child: Column(
                children: [
                  if (!blocked && session.access?.mode == AccessMode.limited)
                    Material(
                      color: Theme.of(context).colorScheme.surfaceContainerLow,
                      child: ListTile(
                        dense: true,
                        leading: const Icon(Icons.info_outline),
                        title: const Text('Limited library access'),
                        onTap: session.manageAccess,
                        trailing: const Icon(Icons.chevron_right),
                        subtitle: const Text('Manage access'),
                      ),
                    ),
                  Expanded(
                    key: const ValueKey('gallery-content'),
                    child: child,
                  ),
                ],
              ),
            ),
          ),
          if (status != null) status,
        ],
      );
    },
  );
}

class GalleryStatus extends StatelessWidget {
  const GalleryStatus({
    super.key,
    required this.title,
    required this.message,
    this.action,
    this.onAction,
  });

  final String title;
  final String message;
  final String? action;
  final VoidCallback? onAction;

  @override
  Widget build(BuildContext context) => Center(
    child: SingleChildScrollView(
      padding: const EdgeInsets.all(24),
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 320),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Text(
              title,
              textAlign: TextAlign.center,
              style: Theme.of(context).textTheme.titleMedium,
            ),
            const SizedBox(height: 6),
            Text(message, textAlign: TextAlign.center),
            if (action != null) ...[
              const SizedBox(height: 10),
              FilledButton.tonal(onPressed: onAction, child: Text(action!)),
            ],
          ],
        ),
      ),
    ),
  );
}

class MediaThumbnail extends StatefulWidget {
  const MediaThumbnail({
    super.key,
    required this.session,
    required this.item,
    required this.edge,
  });

  final GallerySession session;
  final MediaItem item;
  final int edge;

  @override
  State<MediaThumbnail> createState() => _MediaThumbnailState();
}

class _MediaThumbnailState extends State<MediaThumbnail> {
  int? _request;
  MemoryImage? _image;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void didUpdateWidget(MediaThumbnail oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.item.uri != widget.item.uri ||
        oldWidget.item.modified != widget.item.modified ||
        oldWidget.edge != widget.edge) {
      _release();
      _load();
    }
  }

  Future<void> _load() async {
    final request = widget.session.requestId();
    _request = request;
    Uint8List? bytes;
    try {
      bytes = await widget.session.client.thumbnail(
        request,
        widget.item,
        widget.edge,
      );
    } on Exception {
      // A missing, inaccessible or unsupported item keeps its fallback icon.
    }
    if (!mounted || _request != request) return;
    _request = null;
    if (bytes != null && bytes.isNotEmpty) {
      setState(() => _image = MemoryImage(bytes!));
    }
  }

  void _release() {
    final pending = _request;
    _request = null;
    if (pending != null) {
      unawaited(
        ignoreGalleryError(widget.session.client.cancelThumbnail(pending)),
      );
    }
    final image = _image;
    _image = null;
    if (image != null) unawaited(image.evict());
  }

  @override
  void dispose() {
    _release();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final fallback = ColoredBox(
      color: Theme.of(context).colorScheme.surfaceContainer,
      child: Center(
        child: Icon(
          widget.item.video ? Icons.videocam_outlined : Icons.image_outlined,
        ),
      ),
    );
    final image = _image;
    if (image == null) return fallback;
    return Image(
      image: image,
      fit: BoxFit.cover,
      width: double.infinity,
      height: double.infinity,
      excludeFromSemantics: true,
      errorBuilder: (_, _, _) => fallback,
    );
  }
}

class MediaTimeline extends StatefulWidget {
  const MediaTimeline({
    super.key,
    required this.session,
    required this.density,
    this.album,
    this.sort = GallerySort.addedNewest,
    this.grouping = GalleryGrouping.none,
    this.filter = allGalleryItems,
    this.columns,
    this.onColumnsChanged,
  });

  final GallerySession session;
  final GalleryDensity density;
  final AlbumKey? album;
  final GallerySort sort;
  final GalleryGrouping grouping;
  final GalleryFilter filter;
  final int? columns;
  final ValueChanged<int>? onColumnsChanged;

  @override
  State<MediaTimeline> createState() => _MediaTimelineState();
}

class _MediaTimelineState extends State<MediaTimeline> {
  late final MediaFeed _feed = MediaFeed(
    widget.session,
    widget.album,
    sort: widget.sort,
    filter: widget.filter,
  );
  final _scroll = ScrollController(keepScrollOffset: false);
  final _pointers = <int, Offset>{};
  GalleryLayout? _layout;
  ScrollHoldController? _hold;
  double? _pinchDistance;
  double _rowFraction = 0;
  int? _pinchColumns;
  bool _suppressTap = false;
  bool _restoring = false;
  bool _resetToStart = false;

  @override
  void initState() {
    super.initState();
    _scroll.addListener(_onScroll);
  }

  @override
  void didUpdateWidget(MediaTimeline oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.sort != widget.sort || oldWidget.filter != widget.filter) {
      _resetToStart = true;
      _rowFraction = 0;
      _feed.changeQuery(widget.sort, widget.filter);
    }
  }

  @override
  void dispose() {
    _hold?.cancel();
    _scroll.dispose();
    _feed.dispose();
    super.dispose();
  }

  void _onScroll() {
    if (_restoring || !_scroll.hasClients || _layout == null) return;
    final offset = _scroll.offset;
    final row = _layout!.near(offset);
    if (row != null) {
      _feed.anchor = row.items.first;
      _rowFraction = ((offset - row.offset) / row.extent).clamp(-1, .98);
    }
    _feed.atStart = !_feed.previous && offset <= 1;
    _schedulePaging();
  }

  void _schedulePaging() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted ||
          !_scroll.hasClients ||
          _feed.loading ||
          _feed.failed ||
          _restoring ||
          (_suppressTap && _pointers.isNotEmpty)) {
        return;
      }
      final position = _scroll.position;
      if (_feed.previous && position.extentBefore < 180) {
        unawaited(_feed.next(before: true));
      } else if (_feed.more && position.extentAfter < 420) {
        unawaited(_feed.next());
      }
    });
  }

  void _pointerDown(PointerDownEvent event, int columns) {
    if (_pointers.isEmpty) _suppressTap = false;
    _pointers[event.pointer] = event.position;
    if (_pointers.length == 2) {
      setState(() => _suppressTap = true);
      _pinchDistance = _distance;
      _pinchColumns = columns;
      if (_scroll.hasClients) {
        _hold = _scroll.position.hold(() => _hold = null);
      }
    }
  }

  double get _distance =>
      (_pointers.values.first - _pointers.values.skip(1).first).distance;

  void _pointerMove(PointerMoveEvent event, int maxColumns) {
    if (!_pointers.containsKey(event.pointer)) return;
    _pointers[event.pointer] = event.position;
    final previous = _pinchDistance;
    final columns = _pinchColumns;
    if (_pointers.length != 2 ||
        previous == null ||
        columns == null ||
        previous < 12) {
      return;
    }
    final distance = _distance;
    final ratio = distance / previous;
    if (ratio < .8 || ratio > 1.25) {
      final candidate = (columns + (ratio < .8 ? 1 : -1)).clamp(2, maxColumns);
      _pinchDistance = distance;
      _pinchColumns = candidate;
      if (candidate != columns) widget.onColumnsChanged?.call(candidate);
    }
  }

  void _pointerEnd(PointerEvent event) {
    _pointers.remove(event.pointer);
    if (_pointers.length == 2) {
      _pinchDistance = _distance;
    } else if (_pointers.isEmpty) {
      _pinchDistance = null;
      _pinchColumns = null;
      _hold?.cancel();
      if (_suppressTap) setState(() {});
      _schedulePaging();
    }
  }

  GalleryLayout _measure(BuildContext context, double width, int columns) {
    final strings = MaterialLocalizations.of(context);
    final grouping =
        widget.sort.isDate ? widget.grouping : GalleryGrouping.none;
    final height = math.max(
      34.0,
      MediaQuery.textScalerOf(context).scale(13) + 18,
    );
    final now = DateTime.now();
    final old = _layout;
    if (old != null &&
        old.version == _feed.contentVersion &&
        old.width == width &&
        old.columns == columns &&
        old.grouping == grouping &&
        old.sort == widget.sort &&
        old.headerHeight == height &&
        old.strings == strings &&
        DateUtils.isSameDay(old.today, now)) {
      return old;
    }
    final dataChanged = old == null || old.version != _feed.contentVersion;
    final anchor = dataChanged ? _feed.restoreTo : _feed.anchor;
    final layout = GalleryLayout(
      items: _feed.items,
      width: width,
      columns: columns,
      grouping: grouping,
      sort: widget.sort,
      headerHeight: height,
      strings: strings,
      version: _feed.contentVersion,
      today: now,
      relativeLabels: Localizations.localeOf(context).languageCode == 'en',
    );
    _layout = layout;
    if (_resetToStart || anchor != null) {
      final row = layout.byUri[anchor?.uri];
      final target =
          _resetToStart || row == null
              ? 0.0
              : row.offset + row.extent * _rowFraction;
      _resetToStart = false;
      _restoring = true;
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (!mounted || _layout != layout) return;
        _restoring = false;
        if (_scroll.hasClients) {
          final position = _scroll.position;
          final offset = target.clamp(
            position.minScrollExtent,
            position.maxScrollExtent,
          );
          if ((_scroll.offset - offset).abs() > .5) _scroll.jumpTo(offset);
          _onScroll();
        }
      });
    }
    _schedulePaging();
    return layout;
  }

  void _open(MediaItem item) async {
    _onScroll();
    FocusManager.instance.primaryFocus?.unfocus();
    try {
      await widget.session.client.open(
        item,
        sort: widget.sort,
        album: widget.album,
        filter: widget.filter,
      );
    } on Exception {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            'This item is no longer available.',
            style: TextStyle(color: Theme.of(context).colorScheme.onSurface),
          ),
          backgroundColor: Theme.of(context).colorScheme.surfaceContainer,
        ),
      );
      unawaited(widget.session.refresh(verify: true));
    }
  }

  String _duration(int? millis) {
    final seconds = (millis ?? 0) ~/ 1000;
    final hours = seconds ~/ 3600;
    final minutes = (seconds ~/ 60) % 60;
    final tail = (seconds % 60).toString().padLeft(2, '0');
    return hours > 0
        ? '$hours:${minutes.toString().padLeft(2, '0')}:$tail'
        : '$minutes:$tail';
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: _feed,
    builder: (context, _) {
      if (_feed.items.isEmpty) {
        _layout = null;
        if (_feed.loading) return const GalleryLoadingState();
        if (_feed.failed) {
          return GalleryStatus(
            title: 'Could not load media',
            message: 'Try again to refresh your library.',
            action: 'Retry',
            onAction: () => widget.session.refresh(verify: true),
          );
        }
        if (widget.filter == favoriteGalleryItems) {
          return const GalleryEmptyState(
            icon: Icons.favorite_border,
            title: 'No favorites yet',
            message: 'Tap the heart in the media viewer to add a favorite.',
          );
        }
        if (widget.filter != allGalleryItems) {
          return const GalleryEmptyState(
            icon: Icons.search,
            title: 'No matching media',
            message: 'Try a different search or change your filters.',
          );
        }
        return const GalleryEmptyState(
          icon: Icons.photo_library_outlined,
          title: 'No photos or videos yet',
          message: 'Media you can access will appear here automatically.',
        );
      }
      return LayoutBuilder(
        builder: (context, constraints) {
          final width = constraints.maxWidth;
          final maxColumns = availableColumns(width);
          final preferred =
              widget.columns ??
              (width / (widget.density == GalleryDensity.compact ? 88 : 120))
                  .floor()
                  .clamp(widget.density == GalleryDensity.compact ? 4 : 3, 10);
          final columns =
              widget.columns == null
                  ? preferred
                  : math.min(preferred, maxColumns);
          final layout = _measure(context, width, columns);
          final pixels =
              (layout.tile * MediaQuery.devicePixelRatioOf(context)).ceil();
          final edge = ((pixels + 63) ~/ 64 * 64).clamp(96, 384);
          final view = CustomScrollView(
            controller: _scroll,
            key: const PageStorageKey('media-timeline'),
            physics:
                _suppressTap && _pointers.isNotEmpty
                    ? const NeverScrollableScrollPhysics()
                    : const AlwaysScrollableScrollPhysics(),
            slivers: [
              SliverVariedExtentList.builder(
                itemCount: layout.rows.length,
                itemExtentBuilder:
                    (index, _) =>
                        index < layout.rows.length
                            ? layout.rows[index].extent
                            : null,
                itemBuilder: (context, index) {
                  final row = layout.rows[index];
                  final label = row.label;
                  if (label != null) {
                    return Semantics(
                      key: ValueKey(row.section),
                      header: true,
                      child: Align(
                        alignment: AlignmentDirectional.centerStart,
                        child: Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 14),
                          child: Text(
                            label,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: Theme.of(context).textTheme.labelLarge,
                          ),
                        ),
                      ),
                    );
                  }
                  return Row(
                    key: ValueKey('row:${row.items.first.uri}'),
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      for (final item in row.items) ...[
                        if (item != row.items.first)
                          const SizedBox(width: galleryGutter),
                        SizedBox(
                          width: layout.tile,
                          height: layout.tile,
                          child: _tile(context, item, edge),
                        ),
                      ],
                    ],
                  );
                },
              ),
              if (_feed.failed)
                SliverToBoxAdapter(
                  child: TextButton(
                    onPressed: _feed.retry,
                    child: const Text('Retry loading media'),
                  ),
                ),
            ],
          );
          if (widget.onColumnsChanged == null) return view;
          return Listener(
            onPointerDown: (event) => _pointerDown(event, columns),
            onPointerMove: (event) => _pointerMove(event, maxColumns),
            onPointerUp: _pointerEnd,
            onPointerCancel: _pointerEnd,
            child: view,
          );
        },
      );
    },
  );

  Widget _tile(BuildContext context, MediaItem item, int edge) => Semantics(
    key: ValueKey(item.uri),
    label: item.name.isEmpty ? (item.video ? 'Video' : 'Photo') : item.name,
    button: true,
    onTap: () => _open(item),
    excludeSemantics: true,
    child: GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: () {
        if (!_suppressTap) _open(item);
      },
      child: Stack(
        fit: StackFit.expand,
        children: [
          MediaThumbnail(
            key: ValueKey(widget.session.revision),
            session: widget.session,
            item: item,
            edge: edge,
          ),
          if (item.video || item.gif)
            PositionedDirectional(
              bottom: 4,
              end: 4,
              child: DecoratedBox(
                decoration: const BoxDecoration(
                  color: Colors.black87,
                  borderRadius: BorderRadius.all(Radius.circular(4)),
                ),
                child: Padding(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 5,
                    vertical: 2,
                  ),
                  child: Text(
                    item.video
                        ? (item.duration == null
                            ? 'Video'
                            : _duration(item.duration))
                        : 'GIF',
                    style: Theme.of(
                      context,
                    ).textTheme.labelSmall?.copyWith(color: Colors.white),
                  ),
                ),
              ),
            ),
        ],
      ),
    ),
  );
}
