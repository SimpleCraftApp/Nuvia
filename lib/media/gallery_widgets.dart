import 'dart:async';
import 'dart:typed_data';

import 'package:flutter/material.dart';

import '../app/preferences.dart';
import '../widgets/common.dart';
import 'gallery_client.dart';
import 'gallery_session.dart';

class GalleryGate extends StatelessWidget {
  const GalleryGate({super.key, required this.session, required this.child});

  final GallerySession session;
  final Widget child;

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: session,
    builder: (context, _) {
      if (session.checking) return const GalleryLoadingState();
      if (session.failed) {
        return GalleryStatus(
          title: 'Gallery is unavailable',
          message: 'Try checking media access again.',
          action: 'Retry',
          onAction: () => session.refresh(verify: true),
        );
      }
      if (!session.allowed) {
        return GalleryStatus(
          title: 'Allow access to your media',
          message:
              'Nuvia shows the photos and videos you allow on this device.',
          action:
              session.access?.settings == true
                  ? 'Open Settings'
                  : 'Allow access',
          onAction: session.manageAccess,
        );
      }
      return Column(
        children: [
          if (session.access?.mode == AccessMode.limited)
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
          Expanded(child: child),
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
  });

  final GallerySession session;
  final GalleryDensity density;
  final AlbumKey? album;

  @override
  State<MediaTimeline> createState() => _MediaTimelineState();
}

class _MediaTimelineState extends State<MediaTimeline> {
  late final MediaFeed _feed = MediaFeed(widget.session, widget.album);

  @override
  void dispose() {
    _feed.dispose();
    super.dispose();
  }

  void _open(MediaItem item) async {
    try {
      await widget.session.client.open(item);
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
        if (_feed.loading) return const GalleryLoadingState();
        if (_feed.failed) {
          return GalleryStatus(
            title: 'Could not load media',
            message: 'Try again to refresh your library.',
            action: 'Retry',
            onAction: () => widget.session.refresh(verify: true),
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
          final compact = widget.density == GalleryDensity.compact;
          final columns = (constraints.maxWidth / (compact ? 88 : 120))
              .floor()
              .clamp(compact ? 4 : 3, 10);
          final pixels =
              (constraints.maxWidth /
                      columns *
                      MediaQuery.devicePixelRatioOf(context))
                  .ceil();
          final edge = ((pixels + 63) ~/ 64 * 64).clamp(96, 384);
          return NotificationListener<ScrollNotification>(
            onNotification: (notice) {
              if (notice.metrics.extentAfter < 500 && !_feed.failed) {
                unawaited(_feed.next());
              }
              return false;
            },
            child: CustomScrollView(
              key: const PageStorageKey('media-timeline'),
              physics: const AlwaysScrollableScrollPhysics(),
              slivers: [
                SliverGrid.builder(
                  gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                    crossAxisCount: columns,
                    crossAxisSpacing: 2,
                    mainAxisSpacing: 2,
                  ),
                  itemCount: _feed.items.length,
                  itemBuilder: (context, index) {
                    final item = _feed.items[index];
                    if (index + 12 >= _feed.items.length &&
                        !_feed.loading &&
                        _feed.more &&
                        !_feed.failed) {
                      WidgetsBinding.instance.addPostFrameCallback((_) {
                        if (mounted) unawaited(_feed.next());
                      });
                    }
                    return Semantics(
                      key: ValueKey(item.uri),
                      label:
                          item.name.isEmpty
                              ? (item.video ? 'Video' : 'Photo')
                              : item.name,
                      button: true,
                      child: GestureDetector(
                        behavior: HitTestBehavior.opaque,
                        onTap: () => _open(item),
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
                              Positioned(
                                bottom: 4,
                                right: 4,
                                child: DecoratedBox(
                                  decoration: const BoxDecoration(
                                    color: Colors.black87,
                                    borderRadius: BorderRadius.all(
                                      Radius.circular(4),
                                    ),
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
                                      style: Theme.of(context)
                                          .textTheme
                                          .labelSmall
                                          ?.copyWith(color: Colors.white),
                                    ),
                                  ),
                                ),
                              ),
                          ],
                        ),
                      ),
                    );
                  },
                ),
                if (_feed.loading)
                  const SliverToBoxAdapter(
                    child: Center(
                      child: Padding(
                        padding: EdgeInsets.all(12),
                        child: CircularProgressIndicator(),
                      ),
                    ),
                  ),
                if (_feed.failed)
                  SliverToBoxAdapter(
                    child: TextButton(
                      onPressed: _feed.next,
                      child: const Text('Retry loading more'),
                    ),
                  ),
              ],
            ),
          );
        },
      );
    },
  );
}
