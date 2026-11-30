import 'dart:async';

import 'package:flutter/material.dart';

import '../app/preferences.dart';
import '../app/theme.dart';
import '../media/gallery_client.dart';
import '../media/gallery_session.dart';
import '../media/gallery_options.dart';
import '../media/gallery_widgets.dart';
import '../widgets/common.dart';

class AlbumsScreen extends StatefulWidget {
  const AlbumsScreen({
    super.key,
    required this.session,
    required this.density,
    required this.active,
    this.preferences,
    this.onOpenVault,
    this.reducedMotion = false,
  });
  final GallerySession session;
  final PreferencesController? preferences;
  final GalleryDensity density;
  final bool active;
  final VoidCallback? onOpenVault;
  final bool reducedMotion;

  @override
  State<AlbumsScreen> createState() => _AlbumsScreenState();
}

class _AlbumsScreenState extends State<AlbumsScreen> {
  List<DeviceAlbum> _albums = [];
  int _revision = -1;
  int _permissionsRevision = 0;
  int? _request;
  bool _failed = false;
  Timer? _warmup;

  @override
  void initState() {
    super.initState();
    widget.session.addListener(_sync);
    widget.session.firstThumbnailReady.addListener(_sync);
    _sync();
  }

  @override
  void didUpdateWidget(AlbumsScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.active != oldWidget.active) _sync();
  }

  void _cancel() {
    _warmup?.cancel();
    _warmup = null;
    final request = _request;
    _request = null;
    if (request != null) {
      unawaited(ignoreGalleryError(widget.session.client.cancelQuery(request)));
    }
  }

  void _sync() {
    final session = widget.session;
    final accessChanged = _permissionsRevision != session.permissionsRevision;
    _permissionsRevision = session.permissionsRevision;
    if (session.retainingFullLibrary) return;
    if (!session.allowed || session.checking || accessChanged) {
      _cancel();
      setState(() {
        _albums = [];
        _revision = -1;
        _failed = false;
      });
      if (!session.allowed || session.checking) return;
    }
    if (_revision == session.revision) return;
    if (widget.active) {
      unawaited(_load());
    } else if (_revision < 0 &&
        session.access?.mode == AccessMode.full &&
        session.firstThumbnailReady.value &&
        _warmup == null) {
      // Let the visible Photos frame finish before enumerating device folders.
      _warmup = Timer(const Duration(milliseconds: 280), () {
        _warmup = null;
        if (mounted &&
            !session.checking &&
            session.access?.mode == AccessMode.full &&
            _revision != session.revision) {
          unawaited(_load());
        }
      });
    }
  }

  Future<void> _load() async {
    _cancel();
    final session = widget.session;
    final request = session.requestId();
    setState(() {
      _revision = session.revision;
      _request = request;
      _failed = false;
    });
    try {
      final albums = await session.client.albums(request);
      if (mounted && _request == request) setState(() => _albums = albums);
    } on Exception {
      if (mounted && _request == request) {
        setState(() {
          _albums = [];
          _failed = true;
        });
      }
    } finally {
      if (mounted && _request == request) setState(() => _request = null);
    }
  }

  @override
  void dispose() {
    widget.session.removeListener(_sync);
    widget.session.firstThumbnailReady.removeListener(_sync);
    _cancel();
    super.dispose();
  }

  void _open(DeviceAlbum album, {bool select = false}) =>
      _openCollection(album.name, album: album.key, select: select);

  void _openFavorites() =>
      _openCollection('Favorites', filter: favoriteGalleryItems);

  void _openCollection(
    String title, {
    AlbumKey? album,
    GalleryFilter filter = allGalleryItems,
    bool select = false,
  }) {
    final reduced = NuviaMotion.reduced(context, widget.reducedMotion);
    final duration = NuviaMotion.duration(reduced, NuviaMotion.control);
    Navigator.of(context).push(
      PageRouteBuilder<void>(
        transitionDuration: duration,
        reverseTransitionDuration: duration,
        pageBuilder:
            (context, _, _) => Scaffold(
              appBar: AppBar(title: Text(title)),
              body: SafeArea(
                top: false,
                child: GalleryGate(
                  session: widget.session,
                  child: MediaTimeline(
                    session: widget.session,
                    density: widget.density,
                    album: album,
                    sort:
                        widget.preferences?.gallerySort ??
                        GallerySort.addedNewest,
                    grouping:
                        widget.preferences?.galleryGrouping ??
                        GalleryGrouping.none,
                    columns: widget.preferences?.galleryColumns,
                    labels:
                        widget.preferences?.labels ??
                        MediaTimeline.defaultLabels,
                    filter: filter,
                    selectAlbum: select,
                    reducedMotion: widget.reducedMotion,
                  ),
                ),
              ),
            ),
        transitionsBuilder:
            (context, animation, _, child) =>
                reduced
                    ? child
                    : SlideTransition(
                      textDirection: Directionality.of(context),
                      position: animation.drive(
                        Tween(
                          begin: const Offset(.12, 0),
                          end: Offset.zero,
                        ).chain(CurveTween(curve: NuviaMotion.settle)),
                      ),
                      child: child,
                    ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) => SafeArea(
    bottom: false,
    child: Column(
      children: [
        const ScreenHeader(title: 'Albums'),
        _collections(context),
        Expanded(child: GalleryGate(session: widget.session, child: _body())),
      ],
    ),
  );

  Widget _collections(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final entries = [
      if (widget.session.allowed && !widget.session.checking)
        _CollectionShortcut(
          title: 'Favorites',
          icon: Icons.favorite_border,
          color: colors.primaryContainer,
          onTap: _openFavorites,
        ),
      if (widget.onOpenVault != null)
        _CollectionShortcut(
          title: 'Private',
          icon: Icons.lock_outline,
          color: colors.surfaceContainerLow,
          onTap: widget.onOpenVault!,
        ),
    ];
    if (entries.isEmpty) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.fromLTRB(
        NuviaTokens.gutter,
        4,
        NuviaTokens.gutter,
        13,
      ),
      child: LayoutBuilder(
        builder: (context, constraints) {
          final textScale = MediaQuery.textScalerOf(context).scale(14) / 14;
          final across = constraints.maxWidth >= 300 * textScale;
          if (across) {
            return Row(
              children: [
                for (final (index, entry) in entries.indexed) ...[
                  if (index != 0) const SizedBox(width: NuviaTokens.gap),
                  Expanded(child: entry),
                ],
              ],
            );
          }
          return Column(
            children: [
              for (final (index, entry) in entries.indexed) ...[
                if (index != 0) const SizedBox(height: NuviaTokens.smallGap),
                entry,
              ],
            ],
          );
        },
      ),
    );
  }

  Widget _body() {
    if (_albums.isEmpty) {
      if (_request != null) return const GalleryLoadingState();
      if (_failed) {
        return GalleryStatus(
          title: 'Could not load albums',
          message: 'Try again to refresh your albums.',
          action: 'Retry',
          onAction: _load,
        );
      }
      return const GalleryEmptyState(
        icon: Icons.collections_outlined,
        title: 'No albums yet',
        message: 'Device albums will appear here automatically.',
      );
    }
    return LayoutBuilder(
      builder: (context, constraints) {
        final compact = widget.density == GalleryDensity.compact;
        final columns = (constraints.maxWidth / (compact ? 120 : 165))
            .floor()
            .clamp(2, 8);
        final theme = Theme.of(context);
        final titleHeight = MediaQuery.textScalerOf(context).scale(14) * 1.32;
        final footHeight = MediaQuery.textScalerOf(context).scale(12) * 1.4;
        final width =
            (constraints.maxWidth -
                2 * NuviaTokens.gutter -
                (columns - 1) * 10) /
            columns;
        return CustomScrollView(
          key: const PageStorageKey('albums-scroll'),
          slivers: [
            SliverToBoxAdapter(
              child: Padding(
                padding: const EdgeInsets.fromLTRB(
                  NuviaTokens.gutter,
                  3,
                  NuviaTokens.gutter,
                  10,
                ),
                child: Semantics(
                  header: true,
                  child: Text(
                    'Device albums',
                    style: theme.textTheme.labelLarge?.copyWith(
                      color: theme.colorScheme.onSurfaceVariant,
                    ),
                  ),
                ),
              ),
            ),
            SliverPadding(
              padding: EdgeInsets.fromLTRB(
                NuviaTokens.gutter,
                0,
                NuviaTokens.gutter,
                12 + MediaQuery.paddingOf(context).bottom,
              ),
              sliver: SliverGrid.builder(
                gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                  crossAxisCount: columns,
                  crossAxisSpacing: 10,
                  mainAxisSpacing: 16,
                  mainAxisExtent: width / 1.22 + titleHeight + footHeight + 12,
                ),
                itemCount: _albums.length,
                itemBuilder: (context, index) {
                  final album = _albums[index];
                  return AlbumTile(
                    key: ValueKey(album.key),
                    title: album.name,
                    count: album.count,
                    onTap: () => _open(album),
                    onLongPress: () => _open(album, select: true),
                    thumbnail: MediaThumbnail(
                      key: ValueKey(widget.session.permissionsRevision),
                      session: widget.session,
                      item: album.cover,
                      edge: 320,
                      active: widget.active,
                    ),
                  );
                },
              ),
            ),
          ],
        );
      },
    );
  }
}

class _CollectionShortcut extends StatelessWidget {
  const _CollectionShortcut({
    required this.title,
    required this.icon,
    required this.color,
    required this.onTap,
  });

  final String title;
  final IconData icon;
  final Color color;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    const radius = BorderRadius.all(Radius.circular(NuviaTokens.controlRadius));
    return Material(
      color: color,
      borderRadius: radius,
      child: InkWell(
        borderRadius: radius,
        onTap: onTap,
        child: ConstrainedBox(
          constraints: const BoxConstraints(minHeight: NuviaTokens.touch),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            child: Row(
              children: [
                Icon(icon, size: 20, color: theme.colorScheme.primary),
                const SizedBox(width: NuviaTokens.gap),
                Expanded(child: Text(title, style: theme.textTheme.titleSmall)),
                Icon(
                  Icons.chevron_right,
                  size: 18,
                  color: theme.colorScheme.onSurfaceVariant,
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class AlbumTile extends StatelessWidget {
  const AlbumTile({
    super.key,
    required this.title,
    required this.count,
    required this.thumbnail,
    required this.onTap,
    required this.onLongPress,
  });
  final String title;
  final int count;
  final Widget thumbnail;
  final VoidCallback onTap;
  final VoidCallback onLongPress;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final total = count == 1 ? '1 item' : '$count items';
    const radius = BorderRadius.all(Radius.circular(NuviaTokens.mediaRadius));
    return Semantics(
      label: '$title, $total',
      button: true,
      onTap: onTap,
      onLongPress: onLongPress,
      excludeSemantics: true,
      child: Material(
        type: MaterialType.transparency,
        borderRadius: radius,
        child: Stack(
          fit: StackFit.expand,
          children: [
            Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Expanded(
                  child: ClipRRect(
                    borderRadius: radius,
                    child: SizedBox.expand(child: thumbnail),
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.only(top: 6, bottom: 3),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        title,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: theme.textTheme.titleSmall,
                      ),
                      Text(
                        total,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: theme.textTheme.bodySmall?.copyWith(
                          color: theme.colorScheme.onSurfaceVariant,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
            Material(
              type: MaterialType.transparency,
              child: InkWell(
                borderRadius: radius,
                onTap: onTap,
                onLongPress: onLongPress,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
