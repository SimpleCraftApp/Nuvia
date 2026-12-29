import 'dart:async';

import 'package:flutter/material.dart';

import '../app/fluid_motion.dart';
import '../app/theme.dart';
import '../l10n/localization.dart';
import 'gallery_client.dart';
import 'gallery_session.dart';

Future<bool> editDeviceAlbum(
  BuildContext context,
  GallerySession session, {
  DeviceAlbum? album,
  ValueChanged<String>? onRenamed,
  bool reduced = false,
}) async {
  final strings = context.l10n;
  final title =
      album == null ? strings.createDeviceAlbum : strings.renameDeviceAlbum;
  var name = album?.name ?? '';
  final input = await NuviaFluidMotion.show<String>(
    context: context,
    reduced: NuviaMotion.reduced(context, reduced),
    builder:
        (sheet) => SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(24, 12, 24, 20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(title, style: Theme.of(sheet).textTheme.titleLarge),
              const SizedBox(height: 12),
              Text(
                album == null
                    ? strings.albumCreateLocation
                    : strings.albumRenameLocation,
              ),
              if (album?.path case final path?)
                Text(path, textDirection: TextDirection.ltr),
              const SizedBox(height: 12),
              TextFormField(
                initialValue: name,
                decoration: InputDecoration(labelText: strings.deviceAlbumName),
                textCapitalization: TextCapitalization.sentences,
                maxLength: 120,
                onChanged: (value) => name = value,
              ),
              FilledButton(
                onPressed: () {
                  if (name.trim().isNotEmpty) Navigator.pop(sheet, name.trim());
                },
                child: Text(title),
              ),
              TextButton(
                onPressed: () => Navigator.pop(sheet),
                child: Text(strings.cancel),
              ),
            ],
          ),
        ),
  );
  if (input == null || !context.mounted || !session.allowed) return false;
  String? status;
  try {
    final reply = await session.client.albumOperation(
      album == null ? 'createAlbum' : 'renameAlbum',
      session.requestId(),
      {'name': input, 'path': album?.path, 'volume': album?.key.volume},
    );
    status = reply?['status'] as String?;
  } on Exception {
    status = 'failed';
  }
  if (!context.mounted || !session.allowed || status == 'cancelled') {
    return false;
  }
  ScaffoldMessenger.of(context).showSnackBar(
    SnackBar(
      content: Text(switch (status) {
        'complete' =>
          album == null
              ? strings.deviceAlbumCreated
              : strings.deviceAlbumRenamed,
        'conflict' => strings.deviceAlbumConflict,
        _ => strings.deviceAlbumFailed,
      }),
    ),
  );
  if (status == 'complete' && album != null) onRenamed?.call(input);
  return status == 'complete';
}

Future<DeviceAlbum?> chooseDeviceAlbum(
  BuildContext context,
  GallerySession session, {
  required bool move,
  AlbumKey? source,
  bool reduced = false,
}) async {
  final strings = context.l10n;
  while (session.allowed) {
    if (!context.mounted) return null;
    var query = '';
    final picked = await NuviaFluidMotion.show<Object>(
      context: context,
      reduced: NuviaMotion.reduced(context, reduced),
      builder:
          (sheet) => _DestinationList(
            title: move ? strings.moveToDeviceAlbum : strings.copyToDeviceAlbum,
            source: source,
            session: session,
            matches:
                (item) =>
                    item.path != null &&
                    (item.name.toLowerCase().contains(query) ||
                        item.path!.toLowerCase().contains(query)),
            search: (value) => query = value.trim().toLowerCase(),
          ),
    );
    if (!session.allowed || session.checking) return null;
    if (picked is DeviceAlbum) return picked;
    if (picked != true || !context.mounted) return null;
    await editDeviceAlbum(context, session, reduced: reduced);
  }
  return null;
}

class _DestinationList extends StatefulWidget {
  const _DestinationList({
    required this.title,
    required this.source,
    required this.session,
    required this.matches,
    required this.search,
  });
  final String title;
  final AlbumKey? source;
  final GallerySession session;
  final bool Function(DeviceAlbum) matches;
  final ValueChanged<String> search;

  @override
  State<_DestinationList> createState() => _DestinationListState();
}

class _DestinationListState extends State<_DestinationList> {
  Future<List<DeviceAlbum>>? _albums;
  int? _request;
  int _revision = -1;

  @override
  void initState() {
    super.initState();
    widget.session.addListener(_sync);
    _sync();
  }

  void _sync() {
    final session = widget.session;
    if (session.retainingFullLibrary) return;
    if (session.allowed && !session.checking && _revision == session.revision) {
      return;
    }
    final previous = _request;
    if (previous != null) {
      unawaited(ignoreGalleryError(session.client.cancelQuery(previous)));
    }
    setState(() {
      if (!session.allowed || session.checking) {
        _request = null;
        _revision = -1;
        _albums = null;
      } else {
        final request = session.requestId();
        _request = request;
        _revision = session.revision;
        // A permission change can replace this future before the next build.
        _albums = session.client.albums(request)..ignore();
      }
    });
  }

  @override
  void dispose() {
    final session = widget.session;
    session.removeListener(_sync);
    final request = _request;
    if (request != null) {
      unawaited(ignoreGalleryError(session.client.cancelQuery(request)));
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final strings = context.l10n;
    return SafeArea(
      child: SizedBox(
        height: MediaQuery.sizeOf(context).height * .55,
        child: CustomScrollView(
          slivers: [
            SliverList.list(
              children: [
                ListTile(
                  title: Text(widget.title),
                  trailing: IconButton(
                    tooltip: strings.cancel,
                    onPressed: () => Navigator.pop(context),
                    icon: const Icon(Icons.close),
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 4,
                  ),
                  child: TextField(
                    decoration: InputDecoration(
                      labelText: strings.searchDeviceAlbums,
                      prefixIcon: const Icon(Icons.search),
                    ),
                    onChanged: (value) => setState(() => widget.search(value)),
                  ),
                ),
                ListTile(
                  leading: const Icon(Icons.create_new_folder_outlined),
                  title: Text(strings.createDeviceAlbum),
                  onTap:
                      _albums == null
                          ? null
                          : () => Navigator.pop(context, true),
                ),
              ],
            ),
            if (_albums == null)
              SliverToBoxAdapter(
                child:
                    widget.session.checking
                        ? const Center(child: CircularProgressIndicator())
                        : ListTile(title: Text(strings.noAlbumsYet)),
              )
            else
              FutureBuilder<List<DeviceAlbum>>(
                key: ValueKey(_request),
                future: _albums,
                builder: (context, snapshot) {
                  if (snapshot.hasError) {
                    return SliverToBoxAdapter(
                      child: ListTile(title: Text(strings.couldNotLoadAlbums)),
                    );
                  }
                  if (!snapshot.hasData) {
                    return const SliverToBoxAdapter(
                      child: Center(child: CircularProgressIndicator()),
                    );
                  }
                  final matches = snapshot.data!.where(widget.matches).toList();
                  if (matches.isEmpty) {
                    return SliverToBoxAdapter(
                      child: ListTile(title: Text(strings.noAlbumsYet)),
                    );
                  }
                  return SliverList.builder(
                    itemCount: matches.length,
                    itemBuilder: (context, index) {
                      final item = matches[index];
                      return ListTile(
                        leading: const Icon(Icons.folder_outlined),
                        title: Text(item.name),
                        subtitle: Text(
                          '${strings.itemCount(item.count)} · ${item.path}',
                        ),
                        enabled: item.key != widget.source,
                        onTap: () => Navigator.pop(context, item),
                      );
                    },
                  );
                },
              ),
          ],
        ),
      ),
    );
  }
}
