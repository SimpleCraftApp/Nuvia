import '../l10n/localization.dart';
import 'dart:async';

import 'package:flutter/material.dart';

import '../app/fluid_motion.dart';
import '../app/theme.dart';
import '../media/gallery_client.dart';
import '../media/gallery_session.dart';

class GalleryFilterBar extends StatelessWidget {
  const GalleryFilterBar({
    super.key,
    this.hideVideos = false,
    required this.session,
    this.onSearchTerm,
    required this.type,
    required this.dates,
    required this.folder,
    required this.favorites,
    required this.onType,
    required this.onDates,
    required this.onFolder,
    required this.onFavorites,
    required this.onReset,
    required this.reducedMotion,
  });

  final bool hideVideos;
  final GallerySession session;
  final ValueChanged<String>? onSearchTerm;
  final GalleryMediaType type;
  final DateTimeRange? dates;
  final AlbumKey? folder;
  final bool favorites;
  final ValueChanged<GalleryMediaType> onType;
  final ValueChanged<DateTimeRange?> onDates;
  final ValueChanged<AlbumKey?> onFolder;
  final ValueChanged<bool> onFavorites;
  final VoidCallback onReset;
  final bool reducedMotion;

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
    final selected = await NuviaFluidMotion.show<AlbumKey>(
      context: context,
      reduced: NuviaMotion.reduced(context, reducedMotion),
      builder:
          (context) => _FolderPicker(
            hideVideos: hideVideos,
            session: session,
            selected: folder,
          ),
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
      final motion = NuviaMotion.chips(
        NuviaMotion.reduced(context, reducedMotion),
      );
      final count =
          [
            type != GalleryMediaType.all,
            range != null,
            folder != null,
            favorites,
          ].where((active) => active).length;
      return Padding(
        padding: const EdgeInsetsDirectional.only(
          start: NuviaTokens.gutter,
          end: NuviaTokens.gap,
          bottom: NuviaTokens.smallGap,
        ),
        child: Row(
          children: [
            Expanded(
              child: SingleChildScrollView(
                scrollDirection: Axis.horizontal,
                child: Row(
                  children: [
                    if (onSearchTerm != null)
                      Padding(
                        padding: const EdgeInsetsDirectional.only(
                          end: NuviaTokens.gap,
                        ),
                        child: PopupMenuButton<String>(
                          tooltip: context.l10n.searchFilesAndFolders,
                          icon: const Icon(Icons.filter_list),
                          onSelected: onSearchTerm,
                          itemBuilder:
                              (_) => [
                                for (final term
                                    in <String, String>{
                                      'size>100MB':
                                          '${context.l10n.size} > 100 MB',
                                      if (!hideVideos)
                                        'duration>5m':
                                            '${context.l10n.videoDuration} > 5:00',
                                      'is:4k': '4K · ≥ 3840 px',
                                      'is:landscape':
                                          context.l10n.filterLandscape,
                                      'is:portrait':
                                          context.l10n.filterPortrait,
                                      'ext:jpg': 'JPEG (.jpg)',
                                      'ext:png': 'PNG',
                                      'ext:webp': 'WebP',
                                      'width>=1920':
                                          '${context.l10n.filterWidth} ≥ 1920 px',
                                      'height>=1080':
                                          '${context.l10n.filterHeight} ≥ 1080 px',
                                    }.entries)
                                  PopupMenuItem(
                                    value: term.key,
                                    child: Text(term.value),
                                  ),
                              ],
                        ),
                      ),
                    for (final value in GalleryMediaType.values)
                      if (!hideVideos || value != GalleryMediaType.videos)
                        Padding(
                          padding: const EdgeInsetsDirectional.only(
                            end: NuviaTokens.gap,
                          ),
                          child: _TypeFilter(
                            key: ValueKey(value),
                            label:
                                value == GalleryMediaType.all
                                    ? context.l10n.all
                                    : value.label(context.l10n),
                            selected: type == value,
                            onTap: () => onType(value),
                          ),
                        ),
                    FilterChip(
                      chipAnimationStyle: motion,
                      avatar: const Icon(Icons.favorite_border, size: 16),
                      label: Text(context.l10n.favoritesOnly),
                      selected: favorites,
                      onSelected: onFavorites,
                    ),
                    const SizedBox(width: NuviaTokens.gap),
                    InputChip(
                      chipAnimationStyle: motion,
                      avatar: const Icon(
                        Icons.calendar_today_outlined,
                        size: 16,
                      ),
                      label: Text(
                        range == null
                            ? context.l10n.dateRange
                            : '${strings.formatShortDate(range.start)} – ${strings.formatShortDate(range.end)}',
                      ),
                      onPressed: () => _chooseDates(context),
                      onDeleted: range == null ? null : () => onDates(null),
                      deleteButtonTooltipMessage: context.l10n.clearDateRange,
                      selected: range != null,
                    ),
                    const SizedBox(width: NuviaTokens.gap),
                    InputChip(
                      chipAnimationStyle: motion,
                      avatar: const Icon(Icons.folder_outlined, size: 16),
                      label: Text(
                        folder == null
                            ? context.l10n.folder
                            : context.l10n.folderSelected,
                      ),
                      onPressed: () => _chooseFolder(context),
                      onDeleted: folder == null ? null : () => onFolder(null),
                      deleteButtonTooltipMessage: context.l10n.clearFolder,
                      selected: folder != null,
                    ),
                  ],
                ),
              ),
            ),
            if (count > 0)
              IconButton(
                tooltip: context.l10n.resetActiveFilters(count),
                onPressed: onReset,
                icon: Badge(
                  label: Text('$count'),
                  child: const Icon(Icons.filter_alt_off_outlined),
                ),
              ),
          ],
        ),
      );
    },
  );
}

class _TypeFilter extends StatelessWidget {
  const _TypeFilter({
    super.key,
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final colors = theme.colorScheme;
    return Semantics(
      selected: selected,
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(5),
        child: ConstrainedBox(
          constraints: const BoxConstraints(minHeight: 48, minWidth: 48),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 3, vertical: 7),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Text(
                  label,
                  style: theme.textTheme.labelMedium?.copyWith(
                    color:
                        selected ? colors.onSurface : colors.onSurfaceVariant,
                  ),
                ),
                const SizedBox(height: 4),
                Container(
                  height: 2,
                  width: 18,
                  decoration: BoxDecoration(
                    color: selected ? colors.primary : Colors.transparent,
                    borderRadius: BorderRadius.circular(2),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _FolderPicker extends StatefulWidget {
  const _FolderPicker({
    required this.hideVideos,
    required this.session,
    required this.selected,
  });
  final bool hideVideos;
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
    if (!session.allowed ||
        (session.checking && !session.retainingFullLibrary)) {
      _cancel();
      setState(() {
        _folders = null;
        _failed = false;
        _revision = -1;
      });
    } else if (!session.checking && _revision != session.revision) {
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
      final folders = await session.client.albums(
        request,
        hideVideos: widget.hideVideos,
      );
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
              context.l10n.chooseFolder,
              style: Theme.of(context).textTheme.titleLarge,
            ),
          ),
          if (_failed)
            TextButton(
              onPressed: _load,
              child: Text(context.l10n.retryLoadingFolders),
            )
          else if (_request != null ||
              (widget.session.checking && _folders == null))
            const Expanded(child: Center(child: CircularProgressIndicator()))
          else if (folders.isEmpty)
            Expanded(
              child: Center(child: Text(context.l10n.noAccessibleFolders)),
            )
          else
            Expanded(
              child: ListView.builder(
                itemCount: folders.length,
                itemBuilder: (context, index) {
                  final folder = folders[index];
                  return ListTile(
                    title: Text(folder.name),
                    subtitle: Text(
                      context.l10n.folderSourceCount(
                        folder.key.volume == 'external_primary'
                            ? context.l10n.internalStorage
                            : folder.key.volume,
                        folder.count,
                      ),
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
