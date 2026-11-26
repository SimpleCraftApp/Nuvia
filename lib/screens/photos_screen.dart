import 'dart:async';

import 'package:flutter/material.dart';

import '../app/preferences.dart';
import '../media/gallery_client.dart';
import '../media/gallery_layout.dart';
import '../media/gallery_options.dart';
import '../media/gallery_session.dart';
import '../media/gallery_widgets.dart';
import '../widgets/common.dart';
import 'gallery_filter_bar.dart';

class PhotosScreen extends StatefulWidget {
  const PhotosScreen({
    super.key,
    required this.session,
    required this.preferences,
    this.active = true,
    this.onVaultPull,
  });

  final GallerySession session;
  final PreferencesController preferences;
  final bool active;
  final VoidCallback? onVaultPull;

  @override
  State<PhotosScreen> createState() => _PhotosScreenState();
}

class _PhotosScreenState extends State<PhotosScreen> {
  final _searchField = TextEditingController();
  Timer? _debounce;
  bool _searching = false;
  String _search = '';
  GalleryMediaType _type = GalleryMediaType.all;
  DateTimeRange? _dates;
  AlbumKey? _folder;
  bool _favorites = false;

  PreferencesController get preferences => widget.preferences;

  @override
  void dispose() {
    _debounce?.cancel();
    _searchField.dispose();
    super.dispose();
  }

  void _queueSearch(String value) {
    _debounce?.cancel();
    final query = value.trim();
    setState(() {
      if (query.isEmpty) _search = '';
    });
    if (query.isNotEmpty) {
      _debounce = Timer(const Duration(milliseconds: 280), () {
        if (mounted) setState(() => _search = query);
      });
    }
  }

  void _clearSearch({bool close = false}) {
    _debounce?.cancel();
    if (close) FocusManager.instance.primaryFocus?.unfocus();
    _searchField.clear();
    setState(() {
      _search = '';
      if (close) _searching = false;
    });
  }

  @override
  Widget build(BuildContext context) {
    final end = _dates?.end;
    final filter = (
      search: _search,
      type: _type,
      from: _dates?.start.millisecondsSinceEpoch,
      until:
          end == null
              ? null
              : DateTime(
                end.year,
                end.month,
                end.day + 1,
              ).millisecondsSinceEpoch,
      album: _folder,
      favorites: _favorites,
    );
    return SafeArea(
      child: Column(
        children: [
          if (_searching)
            Padding(
              padding: const EdgeInsets.fromLTRB(8, 8, 8, 0),
              child: Row(
                children: [
                  IconButton(
                    tooltip: 'Close search',
                    icon: const Icon(Icons.arrow_back),
                    onPressed: () => _clearSearch(close: true),
                  ),
                  Expanded(
                    child: TextField(
                      controller: _searchField,
                      autofocus: true,
                      maxLength: 200,
                      textInputAction: TextInputAction.search,
                      onChanged: _queueSearch,
                      onSubmitted: (value) {
                        _debounce?.cancel();
                        setState(() => _search = value.trim());
                      },
                      decoration: InputDecoration(
                        hintText: 'Search files and folders',
                        border: const OutlineInputBorder(),
                        isDense: true,
                        counterText: '',
                        suffixIcon:
                            _searchField.text.isEmpty
                                ? null
                                : IconButton(
                                  tooltip: 'Clear search',
                                  icon: const Icon(Icons.close),
                                  onPressed: () => _clearSearch(),
                                ),
                      ),
                    ),
                  ),
                  IconButton(
                    tooltip: 'Organize gallery',
                    icon: const Icon(Icons.tune_outlined),
                    onPressed: () => _showOptions(context),
                  ),
                ],
              ),
            )
          else
            ScreenHeader(
              title: 'Nuvia',
              subtitle: 'Your moments, together',
              actions: [
                IconButton(
                  tooltip: 'Search photos',
                  icon: const Icon(Icons.search_outlined),
                  onPressed: () => setState(() => _searching = true),
                ),
                IconButton(
                  tooltip: 'Organize gallery',
                  icon: const Icon(Icons.tune_outlined),
                  onPressed: () => _showOptions(context),
                ),
              ],
            ),
          GalleryFilterBar(
            session: widget.session,
            type: _type,
            dates: _dates,
            folder: _folder,
            favorites: _favorites,
            onType: (value) => setState(() => _type = value),
            onDates: (value) => setState(() => _dates = value),
            onFolder: (value) => setState(() => _folder = value),
            onFavorites: (value) => setState(() => _favorites = value),
          ),
          Expanded(
            child: GalleryGate(
              session: widget.session,
              child: MediaTimeline(
                session: widget.session,
                density: preferences.density,
                sort: preferences.gallerySort,
                grouping: preferences.galleryGrouping,
                columns: preferences.galleryColumns,
                onColumnsChanged: preferences.setGalleryColumns,
                filter: filter,
                active: widget.active,
                onVaultPull:
                    !_searching && filter == allGalleryItems
                        ? widget.onVaultPull
                        : null,
              ),
            ),
          ),
        ],
      ),
    );
  }

  void _showOptions(BuildContext context) {
    final maxColumns = availableColumns(MediaQuery.sizeOf(context).width);
    showModalBottomSheet<void>(
      context: context,
      useSafeArea: true,
      isScrollControlled: true,
      showDragHandle: true,
      builder:
          (context) => ListenableBuilder(
            listenable: preferences,
            builder: (context, _) {
              final style = Theme.of(context).textTheme;
              return SafeArea(
                top: false,
                child: SingleChildScrollView(
                  padding: const EdgeInsets.fromLTRB(20, 0, 20, 20),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Organize gallery', style: style.titleLarge),
                      const SizedBox(height: 12),
                      DropdownButtonFormField<GallerySort>(
                        value: preferences.gallerySort,
                        isExpanded: true,
                        decoration: const InputDecoration(labelText: 'Sort by'),
                        items: [
                          for (final sort in GallerySort.values)
                            DropdownMenuItem(
                              value: sort,
                              child: Text(
                                sort.label,
                                overflow: TextOverflow.ellipsis,
                              ),
                            ),
                        ],
                        onChanged: (sort) {
                          if (sort != null) preferences.setGallerySort(sort);
                        },
                      ),
                      const SizedBox(height: 16),
                      Text('Group by', style: style.titleSmall),
                      if (!preferences.gallerySort.isDate)
                        const Text('Available when sorting by date.'),
                      Wrap(
                        spacing: 8,
                        children: [
                          for (final grouping in GalleryGrouping.values)
                            ChoiceChip(
                              label: Text(grouping.label),
                              selected:
                                  preferences.gallerySort.isDate &&
                                  preferences.galleryGrouping == grouping,
                              onSelected:
                                  preferences.gallerySort.isDate
                                      ? (_) => preferences.setGalleryGrouping(
                                        grouping,
                                      )
                                      : null,
                            ),
                        ],
                      ),
                      const SizedBox(height: 12),
                      Text('Grid columns', style: style.titleSmall),
                      Wrap(
                        spacing: 8,
                        children: [
                          for (var count = 2; count <= maxColumns; count++)
                            ChoiceChip(
                              label: Text('$count'),
                              selected:
                                  preferences.galleryColumns.clamp(
                                    2,
                                    maxColumns,
                                  ) ==
                                  count,
                              onSelected:
                                  (_) => preferences.setGalleryColumns(count),
                            ),
                        ],
                      ),
                    ],
                  ),
                ),
              );
            },
          ),
    );
  }
}
