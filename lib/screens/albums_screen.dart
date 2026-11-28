import 'dart:async';

import 'package:flutter/material.dart';

import '../app/preferences.dart';
import '../app/theme.dart';
import '../media/gallery_client.dart';
import '../media/gallery_session.dart';
import '../media/gallery_widgets.dart';
import '../widgets/common.dart';

class AlbumsScreen extends StatefulWidget {
  const AlbumsScreen({
    super.key,
    required this.session,
    required this.density,
    required this.active,
    this.onOpenVault,
  });
  final GallerySession session;
  final GalleryDensity density;
  final bool active;
  final VoidCallback? onOpenVault;

  @override
  State<AlbumsScreen> createState() => _AlbumsScreenState();
}

class _AlbumsScreenState extends State<AlbumsScreen> {
  List<DeviceAlbum> _albums = [];
  int _revision = -1;
  int? _request;
  bool _failed = false;

  @override
  void initState() {
    super.initState();
    widget.session.addListener(_sync);
    _sync();
  }

  @override
  void didUpdateWidget(AlbumsScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.active != oldWidget.active) _sync();
  }

  void _cancel() {
    final request = _request;
    _request = null;
    if (request != null) {
      unawaited(ignoreGalleryError(widget.session.client.cancelQuery(request)));
    }
  }

  void _sync() {
    final session = widget.session;
    if (!session.allowed || session.checking) {
      _cancel();
      setState(() {
        _albums = [];
        _revision = -1;
        _failed = false;
      });
      return;
    }
    if (widget.active && _revision != session.revision) unawaited(_load());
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
    _cancel();
    super.dispose();
  }

  void _open(DeviceAlbum album, {bool select = false}) {
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder:
            (context) => Scaffold(
              appBar: AppBar(title: Text(album.name)),
              body: SafeArea(
                top: false,
                child: GalleryGate(
                  session: widget.session,
                  child: MediaTimeline(
                    session: widget.session,
                    density: widget.density,
                    album: album.key,
                    selectAlbum: select,
                  ),
                ),
              ),
            ),
      ),
    );
  }

  void _openFavorites() {
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder:
            (context) => Scaffold(
              appBar: AppBar(title: const Text('Favorites')),
              body: SafeArea(
                top: false,
                child: GalleryGate(
                  session: widget.session,
                  child: MediaTimeline(
                    session: widget.session,
                    density: widget.density,
                    filter: favoriteGalleryItems,
                  ),
                ),
              ),
            ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) => SafeArea(
    child: Column(
      children: [
        const ScreenHeader(title: 'Albums'),
        if (widget.onOpenVault != null) _privateFolder(context),
        if (widget.session.allowed && !widget.session.checking)
          ListTile(
            leading: const Icon(Icons.favorite_border),
            title: const Text('Favorites'),
            trailing: const Icon(Icons.chevron_right),
            onTap: _openFavorites,
          ),
        Expanded(child: GalleryGate(session: widget.session, child: _body())),
      ],
    ),
  );

  Widget _privateFolder(BuildContext context) {
    final style = Theme.of(context);
    const shape = BorderRadius.all(Radius.circular(NuviaTokens.mediaRadius));
    return Padding(
      padding: const EdgeInsets.fromLTRB(14, 2, 14, 6),
      child: Material(
        color: style.colorScheme.surfaceContainerLow,
        borderRadius: shape,
        child: ListTile(
          shape: RoundedRectangleBorder(borderRadius: shape),
          leading: Icon(
            Icons.folder_outlined,
            color: style.colorScheme.onSurfaceVariant,
          ),
          title: Text('Private', style: style.textTheme.titleSmall),
          trailing: const Icon(Icons.chevron_right),
          onTap: widget.onOpenVault,
        ),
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
        final scale = MediaQuery.textScalerOf(context).scale(14) / 14;
        return GridView.builder(
          key: const PageStorageKey('albums-scroll'),
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
          gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
            crossAxisCount: columns,
            crossAxisSpacing: 12,
            mainAxisSpacing: 14,
            mainAxisExtent:
                (constraints.maxWidth - 28 - (columns - 1) * 12) / columns +
                46 * scale,
          ),
          itemCount: _albums.length,
          itemBuilder: (context, index) {
            final album = _albums[index];
            return InkWell(
              key: ValueKey(album.key),
              onTap: () => _open(album),
              onLongPress: () => _open(album, select: true),
              child: AlbumTile(
                title: album.name,
                count: album.count,
                thumbnail: MediaThumbnail(
                  key: ValueKey(widget.session.revision),
                  session: widget.session,
                  item: album.cover,
                  edge: 320,
                ),
              ),
            );
          },
        );
      },
    );
  }
}

class AlbumTile extends StatelessWidget {
  const AlbumTile({
    super.key,
    required this.title,
    required this.count,
    required this.thumbnail,
  });
  final String title;
  final int count;
  final Widget thumbnail;
  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      Expanded(
        child: ClipRRect(
          borderRadius: const BorderRadius.all(
            Radius.circular(NuviaTokens.mediaRadius),
          ),
          child: SizedBox.expand(child: thumbnail),
        ),
      ),
      const SizedBox(height: 8),
      Text(
        title,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
        style: Theme.of(context).textTheme.titleSmall,
      ),
      Text(
        count == 1 ? '1 item' : '$count items',
        style: Theme.of(context).textTheme.bodySmall?.copyWith(
          color: Theme.of(context).colorScheme.onSurfaceVariant,
        ),
      ),
    ],
  );
}
