import 'dart:async';

import 'package:flutter/material.dart';

import '../media/gallery_client.dart';
import '../media/gallery_session.dart';

class GalleryFilterBar extends StatelessWidget {
  const GalleryFilterBar({
    super.key,
    required this.session,
    required this.type,
    required this.dates,
    required this.folder,
    required this.favorites,
    required this.onType,
    required this.onDates,
    required this.onFolder,
    required this.onFavorites,
  });

  final GallerySession session;
  final GalleryMediaType type;
  final DateTimeRange? dates;
  final AlbumKey? folder;
  final bool favorites;
  final ValueChanged<GalleryMediaType> onType;
  final ValueChanged<DateTimeRange?> onDates;
  final ValueChanged<AlbumKey?> onFolder;
  final ValueChanged<bool> onFavorites;

  Future<void> _chooseDates(BuildContext context) async {
    final today = DateUtils.dateOnly(DateTime.now());
    final selected = await showDateRangePicker(
      context: context,
      firstDate: DateTime(1970),
      lastDate: DateTime(today.year + 5, 12, 31),
      initialDateRange: dates,
    );
    if (context.mounted && selected != null) onDates(selected);
  }

  Future<void> _chooseFolder(BuildContext context) async {
    final selected = await showModalBottomSheet<AlbumKey>(
      context: context,
      useSafeArea: true,
      showDragHandle: true,
      builder: (context) => _FolderPicker(session: session, selected: folder),
    );
    if (context.mounted && selected != null) onFolder(selected);
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: session,
    builder: (context, _) {
      if (!session.allowed || session.checking) return const SizedBox.shrink();
      final strings = MaterialLocalizations.of(context);
      final range = dates;
      return SingleChildScrollView(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.symmetric(horizontal: 12),
        child: Row(
          children: [
            for (final value in GalleryMediaType.values)
              Padding(
                padding: const EdgeInsetsDirectional.only(end: 6),
                child: ChoiceChip(
                  label: Text(value.label),
                  selected: type == value,
                  onSelected: (_) => onType(value),
                ),
              ),
            const SizedBox(width: 4),
            InputChip(
              avatar: const Icon(Icons.calendar_today_outlined, size: 16),
              label: Text(
                range == null
                    ? 'Date range'
                    : '${strings.formatShortDate(range.start)} – ${strings.formatShortDate(range.end)}',
              ),
              onPressed: () => _chooseDates(context),
              onDeleted: range == null ? null : () => onDates(null),
              deleteButtonTooltipMessage: 'Clear date range',
              selected: range != null,
            ),
            const SizedBox(width: 6),
            InputChip(
              avatar: const Icon(Icons.folder_outlined, size: 16),
              label: Text(folder == null ? 'Folder' : 'Folder selected'),
              onPressed: () => _chooseFolder(context),
              onDeleted: folder == null ? null : () => onFolder(null),
              deleteButtonTooltipMessage: 'Clear folder',
              selected: folder != null,
            ),
            const SizedBox(width: 6),
            FilterChip(
              label: const Text('Favorites only'),
              selected: favorites,
              onSelected: onFavorites,
            ),
          ],
        ),
      );
    },
  );
}

class _FolderPicker extends StatefulWidget {
  const _FolderPicker({required this.session, required this.selected});
  final GallerySession session;
  final AlbumKey? selected;

  @override
  State<_FolderPicker> createState() => _FolderPickerState();
}

class _FolderPickerState extends State<_FolderPicker> {
  int? _request;
  List<DeviceAlbum>? _folders;
  bool _failed = false;
  int _revision = -1;

  @override
  void initState() {
    super.initState();
    widget.session.addListener(_sync);
    _sync();
  }

  void _sync() {
    final session = widget.session;
    if (!session.allowed || session.checking) {
      _cancel();
      setState(() {
        _folders = null;
        _revision = -1;
        _failed = false;
      });
    } else if (_revision != session.revision) {
      unawaited(_load());
    }
  }

  Future<void> _load() async {
    final session = widget.session;
    if (!session.allowed || session.checking) return;
    _cancel();
    final request = session.requestId();
    setState(() {
      _request = request;
      _revision = session.revision;
      _failed = false;
    });
    try {
      final folders = await widget.session.client.albums(request);
      if (mounted && _request == request) setState(() => _folders = folders);
    } on Exception {
      if (mounted && _request == request) setState(() => _failed = true);
    } finally {
      if (mounted && _request == request) setState(() => _request = null);
    }
  }

  void _cancel() {
    final request = _request;
    _request = null;
    if (request != null) {
      unawaited(ignoreGalleryError(widget.session.client.cancelQuery(request)));
    }
  }

  @override
  void dispose() {
    widget.session.removeListener(_sync);
    _cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final folders = _folders ?? const <DeviceAlbum>[];
    return SafeArea(
      child: Column(
        children: [
          ListTile(
            title: Text(
              'Choose folder',
              style: Theme.of(context).textTheme.titleLarge,
            ),
          ),
          if (_failed)
            TextButton(
              onPressed: _load,
              child: const Text('Retry loading folders'),
            )
          else if (widget.session.checking || _request != null)
            const Expanded(child: Center(child: CircularProgressIndicator()))
          else if (folders.isEmpty)
            const Expanded(child: Center(child: Text('No accessible folders')))
          else
            Expanded(
              child: ListView.builder(
                itemCount: folders.length,
                itemBuilder: (context, index) {
                  final folder = folders[index];
                  return ListTile(
                    title: Text(folder.name),
                    subtitle: Text(
                      folder.key.volume == 'external_primary'
                          ? 'Internal storage · ${folder.count}'
                          : '${folder.key.volume} · ${folder.count}',
                    ),
                    trailing:
                        folder.key == widget.selected
                            ? const Icon(Icons.check)
                            : null,
                    onTap: () => Navigator.pop(context, folder.key),
                  );
                },
              ),
            ),
        ],
      ),
    );
  }
}
