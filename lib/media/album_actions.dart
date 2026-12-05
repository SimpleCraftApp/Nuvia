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
  if (status == 'complete' || status == 'unknown') await session.refresh();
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
    final request = session.requestId();
    var query = '';
    final picked = await NuviaFluidMotion.show<Object>(
      context: context,
      reduced: NuviaMotion.reduced(context, reduced),
      builder:
          (sheet) => _DestinationList(
            title: move ? strings.moveToDeviceAlbum : strings.copyToDeviceAlbum,
            source: source,
            load: () => session.client.albums(request),
            matches:
                (item) =>
                    item.path != null &&
                    (item.name.toLowerCase().contains(query) ||
                        item.path!.toLowerCase().contains(query)),
            search: (value) => query = value.trim().toLowerCase(),
          ),
    );
    unawaited(ignoreGalleryError(session.client.cancelQuery(request)));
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
    required this.load,
    required this.matches,
    required this.search,
  });
  final String title;
  final AlbumKey? source;
  final Future<List<DeviceAlbum>> Function() load;
  final bool Function(DeviceAlbum) matches;
  final ValueChanged<String> search;

  @override
  State<_DestinationList> createState() => _DestinationListState();
}

class _DestinationListState extends State<_DestinationList> {
  late final _albums = widget.load();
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
                  onTap: () => Navigator.pop(context, true),
                ),
              ],
            ),
            FutureBuilder<List<DeviceAlbum>>(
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
