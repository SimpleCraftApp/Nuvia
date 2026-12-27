import '../l10n/localization.dart';
import 'dart:async';

import 'package:flutter/material.dart';
import '../app/haptics.dart';
import '../app/interface_preferences.dart';

import '../app/preferences.dart';
import '../app/fluid_motion.dart';
import '../app/theme.dart';
import '../media/gallery_client.dart';
import '../media/gallery_layout.dart';
import '../media/gallery_options.dart';
import '../media/gallery_session.dart';
import '../media/gallery_widgets.dart';
import '../widgets/common.dart';
import '../widgets/gallery_dock_visibility.dart';
import '../widgets/nuvia_wordmark.dart';
import 'gallery_filter_bar.dart';
import '../widgets/tab_swipe.dart';

class PhotosScreen extends StatefulWidget {
  const PhotosScreen({
    super.key,
    required this.session,
    required this.preferences,
    this.active = true,
    this.dockVisibility,
    this.onVaultPull,
  });

  final GallerySession session;
  final PreferencesController preferences;
  final bool active;
  final GalleryDockVisibility? dockVisibility;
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
  bool _optionsOpen = false;
  String _search = '';
  GalleryMediaType get _type => preferences.mediaFilter;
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
      type:
          preferences.hidePublicVideos && _type == GalleryMediaType.all
              ? GalleryMediaType.photos
              : _type,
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
          TabSwipeBlock(
            child: GalleryFilterBar(
              session: widget.session,
              onSearchTerm:
                  _searching
                      ? (term) {
                        final current = _searchField.text.trim();
                        final words = current.split(RegExp(r'\s+'));
                        if (words.contains(term)) return;
                        if (term.startsWith('ext:')) {
                          words.removeWhere(
                            (w) => w.toLowerCase().startsWith('ext:'),
                          );
                        } else if (term == 'is:portrait' ||
                            term == 'is:landscape') {
                          words.removeWhere(
                            (w) => const {
                              'is:portrait',
                              'is:landscape',
                            }.contains(w.toLowerCase()),
                          );
                        }
                        final next = [...words, term].join(' ').trim();
                        if (next.length > 200) return;
                        _searchField.value = TextEditingValue(
                          text: next,
                          selection: TextSelection.collapsed(
                            offset: next.length,
                          ),
                        );
                        _queueSearch(next);
                        _searchFocus.requestFocus();
                      }
                      : null,
              type: _type,
              dates: _dates,
              folder: _folder,
              favorites: _favorites,
              hideVideos: preferences.hidePublicVideos,
              onType: preferences.chooseMediaFilter,
              onDates: (value) => setState(() => _dates = value),
              onFolder: (value) => setState(() => _folder = value),
              onFavorites: (value) => setState(() => _favorites = value),
              reducedMotion: preferences.reduceMotion,
              onReset:
                  () => setState(() {
                    preferences.chooseMediaFilter(GalleryMediaType.all);
                    _dates = null;
                    _folder = null;
                    _favorites = false;
                  }),
            ),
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
                dockVisibility:
                    _searching || _optionsOpen ? null : widget.dockVisibility,
                reducedMotion: preferences.reduceMotion,
                onBackWithoutSelection:
                    _searching ? () => _clearSearch(close: true) : null,
                onVaultPull:
                    !_searching &&
                            _type == GalleryMediaType.all &&
                            _search.isEmpty &&
                            _dates == null &&
                            _folder == null &&
                            !_favorites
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
              tooltip: context.l10n.searchPhotos,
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
                  widget.dockVisibility?.show();
                  _searching = true;
                });
              },
            ),
      ),
      _optionsButton(tonal: true),
    ],
  );

  Widget _searchBar(BuildContext context) => Padding(
    key: const ValueKey('photos-search'),
    padding: const EdgeInsets.fromLTRB(8, 6, 8, 4),
    child: Row(
      children: [
        IconButton(
          tooltip: context.l10n.closeSearch,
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
              hintText: context.l10n.searchFilesAndFolders,
              isDense: true,
              counterText: '',
              suffixIcon:
                  _searchField.text.isEmpty
                      ? null
                      : IconButton(
                        tooltip: context.l10n.clearSearch,
                        icon: const Icon(Icons.close),
                        onPressed: _clearSearch,
                      ),
            ),
          ),
        ),
        _optionsButton(),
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

  Widget _optionsButton({bool tonal = false}) => Builder(
    builder:
        (anchor) => Visibility(
          visible: !_optionsOpen,
          maintainSize: true,
          maintainAnimation: true,
          maintainState: true,
          child: IconButton(
            style:
                tonal
                    ? IconButton.styleFrom(
                      backgroundColor:
                          Theme.of(anchor).colorScheme.surfaceContainerHigh,
                    )
                    : null,
            tooltip: context.l10n.galleryOptions,
            icon: _optionsIcon(anchor),
            onPressed: () => _showOptions(anchor),
          ),
        ),
  );

  void _showOptions(BuildContext anchor) {
    if (_optionsOpen) return;
    widget.dockVisibility?.show();
    final maxColumns = availableColumns(MediaQuery.sizeOf(anchor).width);
    setState(() => _optionsOpen = true);
    NuviaFluidMotion.show<void>(
      context: anchor,
      anchor: anchor,
      kind: FluidPanelKind.galleryOptions,
      onClosed: () {
        if (mounted) setState(() => _optionsOpen = false);
      },
      reduced: NuviaMotion.reduced(anchor, preferences.reduceMotion),
      builder:
          (context) => ListenableBuilder(
            listenable: preferences,
            builder: (context, _) {
              final theme = Theme.of(context);
              final scale = NuviaInterfaceScale.of(context);
              final label = theme.textTheme.labelMedium?.copyWith(
                fontSize: 11 * scale,
                fontWeight: FontWeight.w800,
                color: theme.colorScheme.onSurfaceVariant,
              );
              final reduced = NuviaMotion.reduced(
                context,
                preferences.reduceMotion,
              );
              final animation =
                  ModalRoute.of(context)?.animation ??
                  const AlwaysStoppedAnimation(1.0);
              final sort = preferences.gallerySort;
              final sortIndex = switch (sort) {
                GallerySort.takenNewest || GallerySort.addedNewest => 0,
                GallerySort.takenOldest || GallerySort.addedOldest => 1,
                GallerySort.nameAscending || GallerySort.nameDescending => 2,
                GallerySort.sizeLargest || GallerySort.sizeSmallest => 3,
              };
              Widget reveal(Widget child, double start) => FadeTransition(
                opacity: animation.drive(
                  CurveTween(curve: Interval(start, 1, curve: Curves.easeOut)),
                ),
                child: child,
              );
              return SingleChildScrollView(
                key: const ValueKey('compact-gallery-options'),
                padding: const EdgeInsets.fromLTRB(10, 0, 8, 11),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: Padding(
                            padding: const EdgeInsetsDirectional.only(start: 4),
                            child: Text(
                              context.l10n.galleryOptions,
                              style: theme.textTheme.titleSmall?.copyWith(
                                fontSize: 15 * scale,
                              ),
                            ),
                          ),
                        ),
                        IconButton(
                          tooltip: context.l10n.closeGalleryOptions,
                          constraints: const BoxConstraints.tightFor(
                            width: 48,
                            height: 48,
                          ),
                          style: IconButton.styleFrom(
                            side: BorderSide(
                              color: theme.colorScheme.primary.withValues(
                                alpha: .6,
                              ),
                            ),
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(16),
                            ),
                          ),
                          onPressed: () => Navigator.pop(context),
                          icon: RotationTransition(
                            turns: animation.drive(
                              Tween(begin: -.15, end: 0.0),
                            ),
                            child: const Icon(Icons.close, size: 20),
                          ),
                        ),
                      ],
                    ),
                    reveal(
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Padding(
                            padding: const EdgeInsetsDirectional.only(start: 4),
                            child: Row(
                              children: [
                                Expanded(
                                  child: Text(
                                    context.l10n.sortBy,
                                    style: label,
                                  ),
                                ),
                                PopupMenuButton<GallerySort>(
                                  tooltip: context.l10n.sortDetails,
                                  initialValue: sort,
                                  onSelected: preferences.setGallerySort,
                                  itemBuilder:
                                      (context) => [
                                        for (final option in GallerySort.values)
                                          PopupMenuItem(
                                            value: option,
                                            child: Text(
                                              option.label(context.l10n),
                                            ),
                                          ),
                                      ],
                                  child: SizedBox(
                                    height: 48,
                                    width: 135,
                                    child: Align(
                                      alignment: AlignmentDirectional.centerEnd,
                                      child: Text(
                                        sort.label(context.l10n),
                                        style: label,
                                        maxLines: 2,
                                        overflow: TextOverflow.ellipsis,
                                        textAlign: TextAlign.end,
                                      ),
                                    ),
                                  ),
                                ),
                              ],
                            ),
                          ),
                          _GallerySegments(
                            labels: [
                              context.l10n.newest,
                              context.l10n.oldest,
                              context.l10n.name,
                              context.l10n.size,
                            ],
                            selected: sortIndex,
                            reduced: reduced,
                            onSelect:
                                (index) =>
                                    preferences.setGallerySort(switch (index) {
                                      0 =>
                                        sort.usesCaptureDate
                                            ? GallerySort.takenNewest
                                            : GallerySort.addedNewest,
                                      1 =>
                                        sort.usesCaptureDate
                                            ? GallerySort.takenOldest
                                            : GallerySort.addedOldest,
                                      2 => GallerySort.nameAscending,
                                      _ => GallerySort.sizeLargest,
                                    }),
                          ),
                        ],
                      ),
                      .17,
                    ),
                    const SizedBox(height: 7),
                    reveal(
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(context.l10n.groupBy, style: label),
                          if (!sort.isDate)
                            Text(
                              context.l10n.availableWhenSortingByDate,
                              style: label,
                            ),
                          _GallerySegments(
                            labels: [
                              for (final group in GalleryGrouping.values)
                                group.label(context.l10n),
                            ],
                            selected:
                                sort.isDate
                                    ? preferences.galleryGrouping.index
                                    : -1,
                            reduced: reduced,
                            onSelect:
                                sort.isDate
                                    ? (index) => preferences.setGalleryGrouping(
                                      GalleryGrouping.values[index],
                                    )
                                    : null,
                          ),
                        ],
                      ),
                      .25,
                    ),
                    const SizedBox(height: 7),
                    reveal(
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(context.l10n.gridColumns, style: label),
                          _GallerySegments(
                            labels: [
                              for (var count = 2; count <= maxColumns; count++)
                                '$count',
                            ],
                            selected:
                                preferences.galleryColumns.clamp(
                                  2,
                                  maxColumns,
                                ) -
                                2,
                            reduced: reduced,
                            onSelect:
                                (index) =>
                                    preferences.setGalleryColumns(2 + index),
                          ),
                        ],
                      ),
                      .33,
                    ),
                  ],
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
    final labelStyle = Theme.of(context).textTheme.labelMedium?.copyWith(
      fontWeight: FontWeight.w800,
      fontSize: 11 * NuviaInterfaceScale.of(context),
    );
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
                    materialTapTargetSize: MaterialTapTargetSize.padded,
                    chipAnimationStyle: NuviaMotion.chips(reduced),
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
                    top: 7,
                    bottom: 7,
                    width: width,
                    child: AnimatedOpacity(
                      duration: duration,
                      opacity: selected < 0 ? 0 : 1,
                      child: DecoratedBox(
                        decoration: BoxDecoration(
                          color: colors.primary,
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
                                              ? colors.onPrimary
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
