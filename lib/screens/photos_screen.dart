import 'dart:async';

import 'package:flutter/material.dart';
import '../app/haptics.dart';

import '../app/preferences.dart';
import '../app/fluid_motion.dart';
import '../app/theme.dart';
import '../media/gallery_client.dart';
import '../media/gallery_layout.dart';
import '../media/gallery_options.dart';
import '../media/gallery_session.dart';
import '../media/gallery_widgets.dart';
import '../widgets/common.dart';
import '../widgets/nuvia_wordmark.dart';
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
  final _searchFocus = FocusNode();
  Timer? _debounce;
  bool _searching = false;
  bool _wordmarkPlayed = false;
  String _search = '';
  GalleryMediaType _type = GalleryMediaType.all;
  DateTimeRange? _dates;
  AlbumKey? _folder;
  bool _favorites = false;
  final _heading = GlobalKey();
  Rect? _searchOrigin;

  PreferencesController get preferences => widget.preferences;

  @override
  void didUpdateWidget(PhotosScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (!widget.active && oldWidget.active) _searchFocus.unfocus();
  }

  @override
  void dispose() {
    _debounce?.cancel();
    _searchField.dispose();
    _searchFocus.dispose();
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
    if (close) _searchFocus.unfocus();
    _searchField.clear();
    setState(() {
      _search = '';
      if (close) _searching = false;
    });
  }

  @override
  Widget build(BuildContext context) {
    final reduced = NuviaMotion.reduced(context, preferences.reduceMotion);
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
      bottom: false,
      child: Column(
        children: [
          ClipRect(
            key: _heading,
            child: AnimatedSwitcher(
              duration: NuviaMotion.duration(reduced, NuviaMotion.reflow),
              reverseDuration: NuviaMotion.duration(reduced, NuviaMotion.touch),
              transitionBuilder:
                  (child, animation) =>
                      child.key == const ValueKey('photos-search') &&
                              _searchOrigin != null &&
                              !reduced
                          ? ClipRRect(
                            clipper: _SearchReveal(_searchOrigin!, animation),
                            child: child,
                          )
                          : FadeTransition(opacity: animation, child: child),
              switchInCurve: Curves.easeOutCubic,
              switchOutCurve: Curves.easeOutCubic,
              layoutBuilder:
                  (current, outgoing) => Stack(
                    alignment: Alignment.center,
                    children: [
                      for (final previous in outgoing)
                        ExcludeSemantics(child: IgnorePointer(child: previous)),
                      if (current != null) current,
                    ],
                  ),
              child: _searching ? _searchBar(context) : _header(context),
            ),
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
            reducedMotion: preferences.reduceMotion,
            onReset:
                () => setState(() {
                  _type = GalleryMediaType.all;
                  _dates = null;
                  _folder = null;
                  _favorites = false;
                }),
          ),
          Expanded(
            child: GalleryGate(
              session: widget.session,
              child: MediaTimeline(
                session: widget.session,
                density: preferences.density,
                sort: preferences.gallerySort,
                grouping: preferences.galleryGrouping,
                labels: preferences.labels,
                columns: preferences.galleryColumns,
                onColumnsChanged: preferences.setGalleryColumns,
                filter: filter,
                active: widget.active,
                reducedMotion: preferences.reduceMotion,
                onBackWithoutSelection:
                    _searching ? () => _clearSearch(close: true) : null,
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

  Widget _header(BuildContext context) => ScreenHeader(
    key: const ValueKey('photos-header'),
    title: 'Nuvia',
    titleWidget: NuviaWordmark(
      animate: widget.active && !_wordmarkPlayed,
      reduced: NuviaMotion.reduced(context, preferences.reduceMotion),
      onStarted: () => _wordmarkPlayed = true,
    ),
    actions: [
      Builder(
        builder:
            (button) => IconButton(
              tooltip: 'Search photos',
              icon: const Icon(Icons.search_outlined),
              onPressed: () {
                final control = button.findRenderObject();
                final heading = _heading.currentContext?.findRenderObject();
                setState(() {
                  _searchOrigin =
                      control is RenderBox && heading is RenderBox
                          ? control.localToGlobal(
                                Offset.zero,
                                ancestor: heading,
                              ) &
                              control.size
                          : null;
                  _searching = true;
                });
              },
            ),
      ),
      IconButton.filledTonal(
        tooltip: 'Gallery options',
        icon: _optionsIcon(context),
        onPressed: () => _showOptions(context),
      ),
    ],
  );

  Widget _searchBar(BuildContext context) => Padding(
    key: const ValueKey('photos-search'),
    padding: const EdgeInsets.fromLTRB(8, 6, 8, 4),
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
            focusNode: _searchFocus,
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
              isDense: true,
              counterText: '',
              suffixIcon:
                  _searchField.text.isEmpty
                      ? null
                      : IconButton(
                        tooltip: 'Clear search',
                        icon: const Icon(Icons.close),
                        onPressed: _clearSearch,
                      ),
            ),
          ),
        ),
        IconButton(
          tooltip: 'Gallery options',
          icon: _optionsIcon(context),
          onPressed: () => _showOptions(context),
        ),
      ],
    ),
  );

  Widget _optionsIcon(BuildContext context) => Badge(
    isLabelVisible:
        preferences.gallerySort != GallerySort.addedNewest ||
        preferences.galleryGrouping != GalleryGrouping.none ||
        preferences.galleryColumns != 3,
    backgroundColor: Theme.of(context).colorScheme.primary,
    child: const Icon(Icons.tune_outlined),
  );

  void _showOptions(BuildContext context) {
    final maxColumns = availableColumns(MediaQuery.sizeOf(context).width);
    NuviaFluidMotion.show<void>(
      context: context,
      reduced: NuviaMotion.reduced(context, preferences.reduceMotion),
      builder:
          (context) => ListenableBuilder(
            listenable: preferences,
            builder: (context, _) {
              final style = Theme.of(context).textTheme;
              final reduced = NuviaMotion.reduced(
                context,
                preferences.reduceMotion,
              );
              return SafeArea(
                top: false,
                child: SingleChildScrollView(
                  padding: const EdgeInsets.fromLTRB(20, 8, 14, 18),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Expanded(
                            child: Text(
                              'Gallery options',
                              style: style.titleLarge,
                            ),
                          ),
                          IconButton(
                            tooltip: 'Close gallery options',
                            onPressed: () => Navigator.pop(context),
                            icon: RotationTransition(
                              turns: (ModalRoute.of(context)?.animation ??
                                      const AlwaysStoppedAnimation(1.0))
                                  .drive(Tween(begin: -.125, end: 0.0)),
                              child: const Icon(Icons.close),
                            ),
                          ),
                        ],
                      ),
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
                      _GallerySegments(
                        labels: [
                          for (final group in GalleryGrouping.values)
                            group.label,
                        ],
                        selected:
                            preferences.gallerySort.isDate
                                ? preferences.galleryGrouping.index
                                : -1,
                        reduced: reduced,
                        onSelect:
                            preferences.gallerySort.isDate
                                ? (index) => preferences.setGalleryGrouping(
                                  GalleryGrouping.values[index],
                                )
                                : null,
                      ),
                      const SizedBox(height: 14),
                      Text('Grid columns', style: style.titleSmall),
                      _GallerySegments(
                        labels: [
                          for (var count = 2; count <= maxColumns; count++)
                            '$count',
                        ],
                        selected:
                            preferences.galleryColumns.clamp(2, maxColumns) - 2,
                        reduced: reduced,
                        onSelect:
                            (index) => preferences.setGalleryColumns(2 + index),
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

class _GallerySegments extends StatelessWidget {
  const _GallerySegments({
    required this.labels,
    required this.selected,
    required this.reduced,
    required this.onSelect,
  });

  final List<String> labels;
  final int selected;
  final bool reduced;
  final ValueChanged<int>? onSelect;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final duration =
        reduced ? Duration.zero : const Duration(milliseconds: 170);
    final labelStyle = Theme.of(context).textTheme.labelLarge;
    final direction = Directionality.of(context);
    void choose(int index) {
      if (index == selected) return;
      NuviaHaptics.feedback(context);
      onSelect?.call(index);
    }

    return Padding(
      padding: const EdgeInsets.only(top: 5),
      child: LayoutBuilder(
        builder: (context, size) {
          final usable = size.maxWidth - 8;
          final width = usable / labels.length;
          final fits =
              width >= 48 &&
              labels.every((label) {
                final painter = TextPainter(
                  text: TextSpan(text: label, style: labelStyle),
                  textDirection: direction,
                  textScaler: MediaQuery.textScalerOf(context),
                  maxLines: 1,
                )..layout();
                final fits = painter.width + 12 <= width;
                painter.dispose();
                return fits;
              });
          if (!fits) {
            return Wrap(
              spacing: 8,
              children: [
                for (var index = 0; index < labels.length; index++)
                  ChoiceChip(
                    label: Text(labels[index]),
                    selected: index == selected,
                    onSelected: onSelect == null ? null : (_) => choose(index),
                  ),
              ],
            );
          }
          return Material(
            color: colors.surfaceContainer,
            borderRadius: BorderRadius.circular(12),
            child: Padding(
              padding: const EdgeInsets.all(4),
              child: Stack(
                children: [
                  AnimatedPositionedDirectional(
                    duration: duration,
                    curve: Curves.easeOutCubic,
                    start: width * selected.clamp(0, labels.length - 1),
                    top: 0,
                    bottom: 0,
                    width: width,
                    child: AnimatedOpacity(
                      duration: duration,
                      opacity: selected < 0 ? 0 : 1,
                      child: DecoratedBox(
                        decoration: BoxDecoration(
                          color: colors.secondaryContainer,
                          borderRadius: BorderRadius.circular(9),
                        ),
                      ),
                    ),
                  ),
                  Row(
                    children: [
                      for (var index = 0; index < labels.length; index++)
                        Expanded(
                          child: Semantics(
                            selected: index == selected,
                            button: true,
                            child: InkWell(
                              borderRadius: BorderRadius.circular(9),
                              onTap:
                                  onSelect == null ? null : () => choose(index),
                              child: ConstrainedBox(
                                constraints: const BoxConstraints(
                                  minHeight: 48,
                                ),
                                child: Center(
                                  child: Text(
                                    labels[index],
                                    style: labelStyle?.copyWith(
                                      color:
                                          onSelect == null
                                              ? colors.onSurfaceVariant
                                              : index == selected
                                              ? colors.onSecondaryContainer
                                              : colors.onSurface,
                                    ),
                                  ),
                                ),
                              ),
                            ),
                          ),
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

class _SearchReveal extends CustomClipper<RRect> {
  _SearchReveal(this.origin, this.progress) : super(reclip: progress);
  final Rect origin;
  final Animation<double> progress;

  @override
  RRect getClip(Size size) => RRect.fromRectAndRadius(
    Rect.lerp(origin, Offset.zero & size, progress.value)!,
    Radius.circular(16 * (1 - progress.value)),
  );

  @override
  bool shouldReclip(_SearchReveal oldClipper) => origin != oldClipper.origin;
}
