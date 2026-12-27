import '../l10n/localization.dart';
import '../widgets/tab_swipe.dart';
import 'media_confirmation.dart';
import 'album_actions.dart';
import 'dart:async';
import 'dart:math' as math;
import 'dart:ui' show PointerDeviceKind;

import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart'
    show RenderAbstractViewport, ScrollDirection;
import '../app/performance_diagnostics.dart';
import '../app/haptics.dart';
import 'package:flutter/services.dart' show MethodChannel;

import '../app/preferences.dart';
import '../app/fluid_motion.dart';
import '../app/theme.dart';
import '../widgets/selection_bar.dart';
import '../widgets/gallery_dock_visibility.dart';
import '../widgets/common.dart';
import 'gallery_client.dart';
import 'gallery_layout.dart';
import 'gallery_options.dart';
import 'gallery_session.dart';
import 'gallery_timeline_navigation.dart';
import 'gallery_selection.dart';
import 'viewer_origin.dart';
import 'vault_pull.dart';

class GalleryGate extends StatelessWidget {
  const GalleryGate({super.key, required this.session, required this.child});

  final GallerySession session;
  final Widget child;

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: session,
    builder: (context, _) {
      final blocked = session.checking || session.failed || !session.allowed;
      final Widget? status;
      if (session.checking) {
        status =
            session.retainingFullLibrary ? null : const GalleryLoadingState();
      } else if (session.failed) {
        status = GalleryStatus(
          title: context.l10n.galleryIsUnavailable,
          message: context.l10n.tryCheckingMediaAccessAgain,
          action: context.l10n.retry,
          onAction: () => session.refresh(verify: true),
        );
      } else if (!session.allowed) {
        status = GalleryStatus(
          title: context.l10n.allowAccessToYourMedia,
          message: context.l10n.nuviaShowsThePhotosAndVideosYouAllow,
          action:
              session.access?.settings == true
                  ? context.l10n.openSettings
                  : context.l10n.allowAccess,
          onAction: session.manageAccess,
        );
      } else {
        status = null;
      }
      return Stack(
        fit: StackFit.expand,
        children: [
          Offstage(
            offstage: blocked,
            child: TickerMode(
              enabled: !blocked,
              child: Column(
                children: [
                  if (!blocked && session.access?.mode == AccessMode.limited)
                    Material(
                      color: Theme.of(context).colorScheme.surfaceContainerLow,
                      child: ListTile(
                        dense: true,
                        leading: const Icon(Icons.info_outline),
                        title: Text(context.l10n.limitedLibraryAccess),
                        onTap: session.manageAccess,
                        trailing: const Icon(Icons.chevron_right),
                        subtitle: Text(context.l10n.manageAccess),
                      ),
                    ),
                  Expanded(
                    key: const ValueKey('gallery-content'),
                    child: child,
                  ),
                ],
              ),
            ),
          ),
          if (status != null) status,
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

ThumbnailPriority galleryThumbnailPriority({
  required double start,
  required double end,
  required double viewportStart,
  required double viewportSize,
  required ScrollDirection direction,
}) {
  final viewportEnd = viewportStart + viewportSize;
  final before = end <= viewportStart;
  final after = start >= viewportEnd;
  if (!before && !after) return ThumbnailPriority.visible;
  final gap = before ? viewportStart - end : start - viewportEnd;
  if (gap > viewportSize / 2) return ThumbnailPriority.other;
  final toward =
      direction == ScrollDirection.forward && before ||
      direction == ScrollDirection.reverse && after;
  return toward ? ThumbnailPriority.ahead : ThumbnailPriority.nearby;
}

class MediaThumbnail extends StatefulWidget {
  const MediaThumbnail({
    super.key,
    required GallerySession session,
    required this.item,
    required this.edge,
    this.active = true,
  }) : _session = session,
       fit = BoxFit.cover;

  final BoxFit fit;
  const MediaThumbnail.storage({
    this.fit = BoxFit.cover,
    super.key,
    required this.item,
    required this.edge,
  }) : active = true,
       _session = null;

  final GallerySession? _session;
  GalleryClient get _client => _session?.client ?? const GalleryClient();
  final MediaItem item;
  final int edge;
  final bool active;

  @override
  State<MediaThumbnail> createState() => _MediaThumbnailState();
}

class _MediaThumbnailState extends State<MediaThumbnail> {
  int? _request;
  MemoryImage? _image;
  int _schedule = 0;
  ScrollPosition? _waitingForIdle;
  Timer? _prefetch;
  VoidCallback? _measureDisplay;
  int? _libraryRevision;

  @override
  void initState() {
    super.initState();
    _libraryRevision = widget._session?.revision;
    _scheduleLoad();
  }

  @override
  void didUpdateWidget(MediaThumbnail oldWidget) {
    super.didUpdateWidget(oldWidget);
    final revision = widget._session?.revision;
    final refreshed = revision != _libraryRevision;
    final legacyChange =
        widget.item.generationModified == 0 && revision != _libraryRevision;
    _libraryRevision = revision;
    final sameMedia =
        oldWidget.item.uri == widget.item.uri &&
        oldWidget.item.modified == widget.item.modified &&
        oldWidget.item.generationModified == widget.item.generationModified;
    if (!sameMedia || legacyChange || oldWidget.edge != widget.edge) {
      _release(keepImage: sameMedia);
      _scheduleLoad();
    } else if (!widget.active && oldWidget.active) {
      _release(keepImage: true);
    } else if (widget.active && !oldWidget.active && _image == null) {
      _scheduleLoad();
    } else if (refreshed &&
        _image == null &&
        _request == null &&
        _prefetch?.isActive != true) {
      _scheduleLoad();
    }
  }

  void _scheduleLoad() {
    if (!widget.active) return;
    final ticket = ++_schedule;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted || ticket != _schedule) return;
      final position = Scrollable.maybeOf(context)?.position;
      if (position != null &&
          Scrollable.recommendDeferredLoadingForContext(context)) {
        _waitingForIdle = position;
        position.isScrollingNotifier.addListener(_becameIdle);
        if (!position.isScrollingNotifier.value) _becameIdle();
        return;
      }
      final priority = _viewportPriority(position);
      if (priority == ThumbnailPriority.visible) {
        unawaited(_load(priority));
      } else {
        _prefetch = Timer(
          Duration(milliseconds: priority == ThumbnailPriority.ahead ? 24 : 86),
          () {
            if (!mounted || ticket != _schedule) return;
            if (Scrollable.recommendDeferredLoadingForContext(context)) {
              _scheduleLoad();
              return;
            }
            // The cell may now be visible or behind the latest scroll direction.
            unawaited(_load(_viewportPriority(position)));
          },
        );
      }
    });
    WidgetsBinding.instance.ensureVisualUpdate();
  }

  ThumbnailPriority _viewportPriority(ScrollPosition? position) {
    final object = context.findRenderObject();
    final viewport =
        object == null ? null : RenderAbstractViewport.maybeOf(object);
    if (position == null ||
        !position.haveDimensions ||
        object is! RenderBox ||
        !object.attached ||
        !object.hasSize ||
        viewport == null) {
      return ThumbnailPriority.visible;
    }
    final start = viewport.getOffsetToReveal(object, 0).offset;
    final extent =
        position.axis == Axis.vertical ? object.size.height : object.size.width;
    return galleryThumbnailPriority(
      start: start,
      end: start + extent,
      viewportStart: position.pixels,
      viewportSize: position.viewportDimension,
      direction: position.userScrollDirection,
    );
  }

  void _becameIdle() {
    final position = _waitingForIdle;
    if (position == null || position.isScrollingNotifier.value) return;
    position.isScrollingNotifier.removeListener(_becameIdle);
    _waitingForIdle = null;
    _scheduleLoad();
  }

  Future<void> _load(
    ThumbnailPriority priority, {
    bool retryVisible = true,
  }) async {
    final request = GallerySession.nextRequestId();
    _request = request;
    final measure =
        kProfileMode
            ? PerformanceDiagnostics.instance.thumbnailDisplayTimer()
            : null;
    Uint8List? bytes;
    try {
      bytes = await widget._client.thumbnail(
        request,
        widget.item,
        widget.edge,
        priority: priority,
      );
    } on Exception {
      // A missing, inaccessible or unsupported item keeps its fallback icon.
    }
    if (!mounted || _request != request) return;
    _request = null;
    if (bytes != null && bytes.isNotEmpty) {
      final previous = _image;
      _measureDisplay = measure;
      setState(() => _image = MemoryImage(bytes!));
      if (previous != null) unawaited(previous.evict());
    } else if (retryVisible && priority != ThumbnailPriority.visible) {
      // Admission may discard a waiting prefetch. A now-visible cell gets
      // one visible-priority retry, without polling unsupported media.
      final ticket = _schedule;
      _prefetch = Timer(const Duration(milliseconds: 100), () {
        if (!mounted || ticket != _schedule) return;
        final position = Scrollable.maybeOf(context)?.position;
        if (!Scrollable.recommendDeferredLoadingForContext(context) &&
            _viewportPriority(position) == ThumbnailPriority.visible) {
          unawaited(_load(ThumbnailPriority.visible, retryVisible: false));
        }
      });
    }
  }

  void _release({bool keepImage = false}) {
    _schedule++;
    _measureDisplay = null;
    _prefetch?.cancel();
    _waitingForIdle?.isScrollingNotifier.removeListener(_becameIdle);
    _waitingForIdle = null;
    final pending = _request;
    _request = null;
    if (pending != null) {
      unawaited(ignoreGalleryError(widget._client.cancelThumbnail(pending)));
    }
    if (keepImage) return;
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
      key: ValueKey((
        widget.item.uri,
        widget.item.modified,
        widget.item.generationModified,
      )),
      image: image,
      fit: widget.fit,
      width: double.infinity,
      height: double.infinity,
      excludeFromSemantics: true,
      gaplessPlayback: true,
      frameBuilder:
          _measureDisplay != null ||
                  (kProfileMode &&
                      PerformanceDiagnostics
                          .instance
                          .waitingForVisibleThumbnail)
              ? (context, child, frame, _) {
                if (frame != null) {
                  final measure = _measureDisplay;
                  _measureDisplay = null;
                  WidgetsBinding.instance.addPostFrameCallback((_) {
                    if (!mounted || !identical(_image, image)) return;
                    measure?.call();
                    if (kProfileMode &&
                        widget.active &&
                        PerformanceDiagnostics
                            .instance
                            .waitingForVisibleThumbnail &&
                        _viewportPriority(
                              Scrollable.maybeOf(context)?.position,
                            ) ==
                            ThumbnailPriority.visible) {
                      PerformanceDiagnostics.instance.noteLaunch(
                        'firstVisibleThumbnail',
                      );
                    }
                  });
                }
                return child;
              }
              : null,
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
    this.sort = GallerySort.addedNewest,
    this.grouping = GalleryGrouping.none,
    this.labels = defaultLabels,
    this.filter = allGalleryItems,
    this.columns,
    this.onColumnsChanged,
    this.active = true,
    this.selectAlbum = false,
    this.dockVisibility,
    this.onVaultPull,
    this.onBackWithoutSelection,
    this.reducedMotion = false,
  });

  final GallerySession session;
  final GalleryDensity density;
  final AlbumKey? album;
  final GallerySort sort;
  static const defaultLabels = {
    GalleryLabel.durations,
    GalleryLabel.animatedBadges,
    GalleryLabel.headings,
  };
  final Set<GalleryLabel> labels;
  final GalleryGrouping grouping;
  final GalleryFilter filter;
  final int? columns;
  final ValueChanged<int>? onColumnsChanged;
  final bool active;
  final bool selectAlbum;
  final GalleryDockVisibility? dockVisibility;
  final VoidCallback? onVaultPull;
  final VoidCallback? onBackWithoutSelection;
  final bool reducedMotion;

  @override
  State<MediaTimeline> createState() => _MediaTimelineState();
}

class _MediaTimelineState extends State<MediaTimeline>
    with SingleTickerProviderStateMixin {
  late final AnimationController _gridMotion;
  Map<String, (Offset, double)> _gridOrigins = const {};
  bool _pendingReflow = false;
  bool _pagingScheduled = false;
  double get _remainingReflow =>
      _pendingReflow ? 1 : 1 - NuviaMotion.settle.transform(_gridMotion.value);
  late final MediaFeed _feed = MediaFeed(
    widget.session,
    widget.album,
    sort: widget.sort,
    filter: widget.filter,
    active: widget.active,
  );
  final _scroll = ScrollController(keepScrollOffset: false);
  final _visibleMonth = ValueNotifier<DateTime?>(null);
  final _pointers = <int, Offset>{};
  final _vaultPull = VaultPull();
  GalleryLayout? _layout;
  ScrollHoldController? _hold;
  double? _pinchDistance;
  ({String uri, double y, double fraction})? _pinchAnchor;
  double _rowFraction = 0;
  int? _pinchColumns;
  bool _suppressTap = false;
  bool _restoring = false;
  bool _resetToStart = false;
  final _selection = GallerySelection();
  int? _collectRequest;
  int? _actionRequest;
  int? _albumRequest;
  GalleryVaultTransfer? _vaultTransfer;
  String? _actionProgress;
  int? _favoriteRequest;
  int? _favoriteRevision;
  final _favoriteOverrides = <MediaIdentity, bool>{};
  int _scanned = 0;
  bool _selectingRange = false;
  String? _selectionFeedback;
  bool get _busy =>
      _collectRequest != null ||
      _actionRequest != null ||
      _vaultTransfer != null;
  bool get _inSelection => !_selection.isEmpty || _busy;
  bool get _canSelect =>
      widget.session.allowed && !widget.session.checking && !_busy;

  @override
  void initState() {
    super.initState();
    _gridMotion = AnimationController(
      vsync: this,
      duration: NuviaMotion.reflow,
      value: 1,
    );
    _scroll.addListener(_onScroll);
    widget.session.addListener(_selectionAccessChanged);
    if (widget.selectAlbum) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (mounted && _canSelect) unawaited(_collect());
      });
    }
  }

  @override
  void didUpdateWidget(MediaTimeline oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (!widget.active && oldWidget.active) {
      _feed.setActive(false);
      _gridOrigins = const {};
      _pendingReflow = false;
      _gridMotion.value = 1;
    }
    if (oldWidget.active != widget.active ||
        (oldWidget.onVaultPull == null) != (widget.onVaultPull == null) ||
        oldWidget.sort != widget.sort ||
        oldWidget.filter != widget.filter) {
      _vaultPull.reset();
    }
    if (oldWidget.sort != widget.sort || oldWidget.filter != widget.filter) {
      _cancelCollect();
      _selection.clear();
      _selectingRange = false;
      _resetToStart = true;
      _rowFraction = 0;
      _feed.changeQuery(widget.sort, widget.filter);
    }
    if (widget.active && !oldWidget.active) _feed.setActive(true);
  }

  @override
  void dispose() {
    widget.session.removeListener(_selectionAccessChanged);
    if (_favoriteRequest case final request?) {
      unawaited(ignoreGalleryError(widget.session.client.cancelQuery(request)));
    }
    _cancelCollect();
    _hold?.cancel();
    _gridMotion.dispose();
    _scroll.dispose();
    _visibleMonth.dispose();
    _feed.dispose();
    super.dispose();
  }

  void _selectionAccessChanged() {
    if (_favoriteRevision != widget.session.revision ||
        !widget.session.allowed) {
      _favoriteOverrides.clear();
    }
    if (!widget.session.allowed && _inSelection && !widget.session.checking) {
      _cancelCollect();
      setState(() {
        _selection.clear();
        _selectingRange = false;
      });
    }
  }

  void _cancelCollect() {
    final pending = _collectRequest;
    _collectRequest = null;
    if (pending != null) {
      unawaited(ignoreGalleryError(widget.session.client.cancelQuery(pending)));
    }
  }

  void _clearSelection() {
    if (_vaultTransfer != null) return;
    if (_albumRequest case final request?) {
      unawaited(
        widget.session.client
            .albumOperation('cancelAlbum', request, const {})
            .then<void>((_) {}, onError: (Object _, StackTrace __) {}),
      );
      return;
    }
    widget.dockVisibility?.show();
    if (_favoriteRequest case final request?) {
      unawaited(ignoreGalleryError(widget.session.client.cancelQuery(request)));
      return;
    }
    if (_actionRequest != null) {
      unawaited(_cancelAction(_actionRequest!));
      return;
    }
    _cancelCollect();
    setState(() {
      _selection.clear();
      _selectingRange = false;
    });
  }

  Future<void> _cancelAction(int request) async {
    try {
      final cancelled = await widget.session.client.cancelMediaAction(request);
      if (mounted && _actionRequest == request && !cancelled) {
        _feedback(context.l10n.finishOrCancelTheCurrentAndroidAction);
      }
    } on Exception {
      if (mounted && _actionRequest == request) {
        _feedback(context.l10n.couldNotCancelThisAction);
      }
    }
  }

  void _toggle(
    BuildContext tile,
    MediaItem item,
    int edge, {
    bool enter = false,
  }) {
    if (_suppressTap || !_canSelect) return;
    if (enter) widget.dockVisibility?.show();
    if (!_inSelection && !enter) {
      _open(tile, item, edge);
      return;
    }
    NuviaHaptics.feedback(
      tile,
      enter ? NuviaHaptic.longPress : NuviaHaptic.select,
    );
    FocusManager.instance.primaryFocus?.unfocus();
    if (_selectingRange && !_selection.addRange(_feed.items, item)) {
      _feedback(context.l10n.chooseAnEndpointWithinTheCurrentScrollWindow);
      return;
    }
    setState(() {
      _selectionFeedback = _selectingRange ? null : item.uri;
      if (!_selectingRange) _selection.toggle(item.identity);
      _selectingRange = false;
    });
  }

  Future<void> _collect({SelectionDates? section}) async {
    if (!_canSelect) return;
    final session = widget.session;
    final request = session.requestId();
    final filter = widget.filter;
    final album = widget.album;
    setState(() {
      _collectRequest = request;
      _selectingRange = false;
      _scanned = 0;
    });
    final gathered = <String, MediaIdentity>{};
    SelectionPageItem? cursor;
    try {
      while (mounted && _collectRequest == request) {
        final page = await session.client.selectionPage(
          request,
          after: cursor,
          album: album,
          filter: filter,
          section: section,
        );
        if (!mounted || _collectRequest != request) return;
        for (final row in page) {
          gathered[row.identity.uri] = row.identity;
        }
        if (page.length < GalleryClient.selectionPageSize) {
          setState(
            () => _selection.addAll(gathered.values, replace: section == null),
          );
          if (gathered.isEmpty) {
            _feedback(context.l10n.noAccessibleItemsMatchThisSelection);
          }
          return;
        }
        final next = page.last;
        if (next == cursor) {
          throw const FormatException('Media pagination did not advance');
        }
        cursor = next;
        setState(() => _scanned = gathered.length);
      }
    } on Exception {
      if (mounted && _collectRequest == request) {
        _feedback(context.l10n.couldNotFinishSelectingMediaTryAgain);
      }
    } finally {
      if (mounted && _collectRequest == request) {
        setState(() => _collectRequest = null);
      }
    }
  }

  Future<void> _manage(BuildContext anchor) async {
    final bool trash;
    try {
      trash = await widget.session.client.supportsTrash();
    } on Exception {
      if (mounted) _feedback(context.l10n.mediaManagementIsUnavailable);
      return;
    }
    if (!mounted || !anchor.mounted || !_canSelect || _selection.isEmpty) {
      return;
    }
    final items = _selection.batch(_selection.count.clamp(1, 2000));
    final action = await NuviaFluidMotion.show<MediaAction>(
      context: anchor,
      anchor: anchor,
      kind: FluidPanelKind.picker,
      reduced: NuviaMotion.reduced(context, widget.reducedMotion),
      builder:
          (context) => SafeArea(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Padding(
                  padding: const EdgeInsets.fromLTRB(24, 8, 24, 12),
                  child: Align(
                    alignment: AlignmentDirectional.centerStart,
                    child: Text(
                      context.l10n.removeMedia(
                        _selection.count > items.length
                            ? context.l10n.selectedItemCount(_selection.count)
                            : selectedMediaLabel(
                              context.l10n,
                              items.map((item) => item.uri.contains('/video/')),
                            ),
                      ),
                      style: Theme.of(context).textTheme.titleLarge,
                    ),
                  ),
                ),
                ListTile(
                  leading: const Icon(Icons.delete_outline),
                  title: Text(context.l10n.moveToRecycleBin),
                  enabled: trash,
                  subtitle:
                      trash
                          ? Text(context.l10n.restoreTheseItemsBeforeTheyExpire)
                          : Text(context.l10n.requiresAndroid11OrLater),
                  onTap:
                      trash
                          ? () => Navigator.pop(context, MediaAction.trash)
                          : null,
                ),
                ListTile(
                  leading: const Icon(Icons.delete_forever_outlined),
                  title: Text(context.l10n.deletePermanently),
                  subtitle: Text(
                    context.l10n.recoveryIsUnavailableAfterPermanentDeletion,
                  ),
                  onTap: () => Navigator.pop(context, MediaAction.delete),
                ),
              ],
            ),
          ),
    );
    if (mounted && anchor.mounted && action != null) {
      await _runAction(action, anchor: anchor);
    }
  }

  Future<void> _runAction(MediaAction action, {BuildContext? anchor}) async {
    if (!_canSelect || _selection.isEmpty) return;
    if (_selection.count > action.limit) {
      _feedback(context.l10n.mediaActionLimit(action.limit));
      return;
    }
    final batch = _selection.batch(action.limit);
    final revision = _selection.revision;
    final trash = action == MediaAction.trash;
    final change = trash ? PublicMediaChange.trash : PublicMediaChange.delete;
    if (action != MediaAction.share) {
      final identities = batch.toSet();
      final previews = _feed.items
          .where((item) => identities.contains(item.identity))
          .take(4);
      final confirmed = await confirmPublicMedia(
        anchor ?? context,
        change: change,
        count: batch.length,
        reduced: NuviaMotion.reduced(context, widget.reducedMotion),
        previews: [
          for (final item in previews)
            mediaConfirmationTile(
              MediaThumbnail(session: widget.session, item: item, edge: 128),
              video: item.video,
            ),
        ],
      );
      if (!mounted ||
          confirmed != true ||
          !_canSelect ||
          batch.length != _selection.count ||
          !batch.every(_selection.contains)) {
        return;
      }
    }
    final request = widget.session.requestId();
    setState(() {
      _actionRequest = request;
      _selectingRange = false;
    });
    final progress = Timer(const Duration(milliseconds: 420), () {
      if (mounted &&
          _actionRequest == request &&
          WidgetsBinding.instance.lifecycleState == AppLifecycleState.resumed) {
        setState(
          () =>
              _actionProgress =
                  action == MediaAction.share
                      ? context.l10n.sharing
                      : mediaChangeProgress(context, change),
        );
      }
    });
    try {
      final result = await widget.session.client.manageMedia(
        request,
        action,
        batch,
      );
      if (!mounted || _actionRequest != request) return;
      if (action == MediaAction.share) {
        if (_selection.revision != revision) return;
        if (_selection.finishShare(revision, result.status, result.shared)) {
          widget.dockVisibility?.show();
          if (result.skipped == 0 && result.failed == 0) return;
        }
      } else {
        setState(() => _selection.removeAll(result.changed));
      }
      final changed = result.changed.length;
      final summary = <String>[
        if (result.status == 'shared') context.l10n.sharedItems(result.shared),
        if (changed > 0)
          changed == batch.length
              ? mediaChangeCompleted(context, change)
              : trash
              ? context.l10n.trashedItems(changed)
              : context.l10n.deletedItems(changed),
        if (result.status == 'cancelled') context.l10n.noChangesMade2,
        if (result.status == 'sanitizeFailed')
          context.l10n.nothingSharedOnlySupportedJPEGPhotosCanBe,
        if (result.skipped > 0) context.l10n.unavailableItems(result.skipped),
        if (result.failed > 0) context.l10n.unverifiedItems(result.failed),
      ];
      _feedback(
        summary.isEmpty
            ? context.l10n.noMediaWasChanged
            : '${summary.map((line) => line.replaceFirst(RegExp(r'\.$'), '')).join(' · ')}.',
      );
      if (action != MediaAction.share &&
          (changed > 0 || result.failed > 0 || result.skipped > 0)) {
        unawaited(widget.session.refresh(verify: true));
      }
    } on Exception {
      if (mounted) {
        _feedback(
          action == MediaAction.share
              ? context.l10n.couldnTShareTheSelectedItems
              : mediaChangeError(context, change),
        );
      }
    } finally {
      progress.cancel();
      if (mounted && _actionRequest == request) {
        setState(() {
          _actionRequest = null;
          _actionProgress = null;
        });
      }
    }
  }

  void _feedback(String message) {
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  Future<void> _updateFavorites(bool favorite) async {
    if (_busy || _selection.isEmpty) return;
    final items = _selection.batch(2000);
    if (items.length != _selection.count) {
      _feedback(context.l10n.chooseUpTo2000ItemsAtA);
      return;
    }
    final request = widget.session.requestId();
    setState(() {
      _actionRequest = request;
      _favoriteRequest = request;
    });
    try {
      final result = await widget.session.client.setBatchFavorites(
        request,
        items,
        favorite,
      );
      if (!mounted || _actionRequest != request) return;
      if (widget.session.allowed) {
        setState(() {
          _favoriteRevision = widget.session.revision;
          for (final item in items) {
            if (result.available.contains(item.uri)) {
              _favoriteOverrides[item] = favorite;
            }
          }
        });
      }
      final count = result.changed;
      final skipped = items.length - result.available.length;
      final changed =
          count == 0
              ? context.l10n.favoritesAreUpToDate
              : (favorite
                  ? context.l10n.addedFavorites(count)
                  : context.l10n.removedFavorites(count));
      if (count > 0) NuviaHaptics.feedback(context, NuviaHaptic.confirm);
      _feedback(
        skipped > 0
            ? context.l10n.favoritesWithSkipped(changed, skipped)
            : changed,
      );
      await widget.session.refresh();
    } on Exception {
      if (mounted && _actionRequest == request) {
        NuviaHaptics.feedback(context, NuviaHaptic.error);
        _feedback(context.l10n.couldNotUpdateFavorites);
      }
    } finally {
      if (mounted && _actionRequest == request) {
        setState(() {
          _actionRequest = null;
          _favoriteRequest = null;
        });
      }
    }
  }

  Future<void> _organize() async {
    final canRange = _feed.items.any(
      (item) =>
          item.uri == _selection.anchor && _selection.contains(item.identity),
    );
    final choice = await NuviaFluidMotion.show<String>(
      context: context,
      reduced: NuviaMotion.reduced(context, widget.reducedMotion),
      builder:
          (sheet) => SafeArea(
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Padding(
                    padding: const EdgeInsets.fromLTRB(24, 6, 24, 12),
                    child: Text(
                      context.l10n.organizeSelection,
                      style: Theme.of(sheet).textTheme.titleLarge,
                    ),
                  ),
                  ListTile(
                    leading: const Icon(Icons.lock_outline),
                    title: Text(context.l10n.copyToPrivateVault),
                    subtitle: Text(
                      context
                          .l10n
                          .createVerifiedEncryptedCopiesOriginalsStayInYour,
                    ),
                    enabled: _selection.count <= 100,
                    onTap:
                        _selection.count > 100
                            ? null
                            : () => Navigator.pop(sheet, 'vault'),
                  ),
                  ListTile(
                    leading: const Icon(Icons.drive_file_move_outline),
                    title: Text(context.l10n.moveToPrivateVault),
                    subtitle: Text(
                      context
                          .l10n
                          .verifyEncryptedCopiesThenRemoveOriginalsFromThe,
                    ),
                    enabled: _selection.count <= 100,
                    onTap:
                        _selection.count <= 100
                            ? () => Navigator.pop(sheet, 'vaultMove')
                            : null,
                  ),
                  ListTile(
                    leading: const Icon(Icons.favorite_outline),
                    title: Text(context.l10n.addToFavorites),
                    onTap: () => Navigator.pop(sheet, 'favoriteAdd'),
                  ),
                  ListTile(
                    leading: const Icon(Icons.heart_broken_outlined),
                    title: Text(context.l10n.removeFromFavorites),
                    onTap: () => Navigator.pop(sheet, 'favoriteRemove'),
                  ),
                  ListTile(
                    leading: const Icon(Icons.select_all),
                    title: Text(context.l10n.selectAllMatchingItems),
                    onTap: () => Navigator.pop(sheet, 'all'),
                  ),
                  ListTile(
                    leading: const Icon(Icons.linear_scale),
                    title: Text(context.l10n.selectRangeInThisWindow),
                    enabled: canRange,
                    onTap:
                        canRange ? () => Navigator.pop(sheet, 'range') : null,
                  ),
                  ListTile(
                    leading: const Icon(Icons.drive_file_move_outline),
                    title: Text(context.l10n.moveToDeviceAlbum),
                    enabled: _selection.count <= 100,
                    onTap:
                        _selection.count > 100
                            ? null
                            : () => Navigator.pop(sheet, 'moveAlbum'),
                  ),
                  ListTile(
                    leading: const Icon(Icons.copy_outlined),
                    title: Text(context.l10n.copyToDeviceAlbum),
                    enabled: _selection.count <= 100,
                    onTap:
                        _selection.count > 100
                            ? null
                            : () => Navigator.pop(sheet, 'copyAlbum'),
                  ),
                ],
              ),
            ),
          ),
    );
    if (!mounted || !_canSelect || _selection.isEmpty) return;
    switch (choice) {
      case 'favoriteAdd':
      case 'favoriteRemove':
        await _updateFavorites(choice == 'favoriteAdd');
      case 'vault':
      case 'vaultMove':
        if (_selection.count > 100) return;
        await _transferToVault(choice!);
      case 'moveAlbum':
      case 'copyAlbum':
        if (_selection.count <= 100) {
          await _transferToAlbum(move: choice == 'moveAlbum');
        }
      case 'all':
        await _collect();
      case 'range':
        setState(() => _selectingRange = true);
      default:
        break;
    }
  }

  Future<void> _transferToAlbum({required bool move}) async {
    final origin = widget;
    final session = origin.session;
    final items = _selection.batch(100);
    final target = await chooseDeviceAlbum(
      context,
      session,
      move: move,
      source: origin.album,
      reduced: origin.reducedMotion,
    );
    if (!mounted ||
        target == null ||
        !identical(widget.session, session) ||
        widget.album != origin.album ||
        !_canSelect ||
        !items.every(_selection.contains) ||
        items.length != _selection.count) {
      return;
    }
    if (!move) {
      try {
        final granted = await const MethodChannel(
          'com.simplecraft.nuvia/storage',
        ).invokeMethod<bool>('originalAccess');
        if (!mounted ||
            !identical(widget.session, session) ||
            widget.album != origin.album ||
            !_canSelect ||
            !items.every(_selection.contains) ||
            items.length != _selection.count) {
          return;
        }
        if (granted != true) {
          _feedback(context.l10n.androidAccessToTheOriginalWasDeniedOriginals);
          return;
        }
      } on Exception {
        if (mounted) _feedback(context.l10n.deviceAlbumFailed);
        return;
      }
    }
    final request = session.requestId();
    setState(() {
      _albumRequest = request;
      _actionRequest = request;
      _actionProgress =
          move
              ? context.l10n.moveToDeviceAlbum
              : context.l10n.copyToDeviceAlbum;
    });
    var polling = false;
    final timer = Timer.periodic(const Duration(milliseconds: 500), (_) async {
      if (polling || !mounted || _albumRequest != request) return;
      polling = true;
      try {
        final state = await session.client.albumProgress(request);
        if (mounted &&
            _albumRequest == request &&
            state != null &&
            state[0] > 0) {
          setState(
            () =>
                _actionProgress = context.l10n.albumTransferProgress(
                  state[0],
                  state[1],
                ),
          );
        }
      } on Exception {
        /* The final result owns error reporting. */
      } finally {
        polling = false;
      }
    });
    try {
      final reply = await session.client.albumOperation(
        move ? 'moveAlbumMedia' : 'copyAlbumMedia',
        request,
        {
          'volume': target.key.volume,
          'path': target.path,
          'items': [
            for (final item in items)
              {
                'uri': item.uri,
                'added': item.added,
                'generation': item.generation,
              },
          ],
        },
      );
      if (!mounted ||
          _albumRequest != request ||
          !session.allowed ||
          !identical(widget.session, session) ||
          widget.album != origin.album ||
          widget.filter != origin.filter ||
          widget.sort != origin.sort) {
        return;
      }
      final confirmed =
          (reply?['confirmed'] as List?)?.whereType<String>().toSet() ??
          const <String>{};
      int tally(String key) => (reply?[key] as int?) ?? 0;
      setState(() {
        _selection.removeAll(
          items
              .where(
                (item) =>
                    confirmed.contains(item.uri) && _selection.contains(item),
              )
              .map((item) => item.uri)
              .toList(),
        );
        _selectingRange = false;
        _selectionFeedback = null;
      });
      if (_selection.isEmpty) widget.dockVisibility?.show();
      final strings = context.l10n;
      if (reply?['status'] == 'cancelled' &&
          confirmed.isEmpty &&
          tally('uncertain') == 0) {
        return;
      }
      _feedback(
        reply?['status'] == 'transfer' || reply?['status'] == 'cancelled'
            ? strings.albumTransferResult(
              confirmed.length,
              tally('skipped'),
              tally('failed'),
              tally('unprocessed'),
              tally('uncertain'),
            )
            : strings.deviceAlbumFailed,
      );
    } on Exception {
      if (mounted && _albumRequest == request && session.allowed) {
        _feedback(context.l10n.deviceAlbumFailed);
      }
    } finally {
      timer.cancel();
      if (mounted && _albumRequest == request) {
        setState(() {
          _albumRequest = null;
          _actionRequest = null;
          _actionProgress = null;
        });
      }
    }
  }

  Future<void> _transferToVault(String operation) async {
    final origin = widget;
    final session = origin.session;
    final transfer = GalleryVaultTransfer(
      session.requestId(),
      operation,
      _selection.batch(100),
    );
    final move = operation == 'vaultMove';
    bool ownsSelection() =>
        mounted &&
        identical(_vaultTransfer, transfer) &&
        identical(widget.session, session) &&
        widget.album == origin.album &&
        widget.sort == origin.sort &&
        widget.filter == origin.filter &&
        session.allowed;
    setState(() => _vaultTransfer = transfer);
    try {
      if (move) {
        const storage = MethodChannel('com.simplecraft.nuvia/storage');
        final authorized = await storage.invokeMethod<bool>('originalAccess');
        if (!mounted || !ownsSelection()) return;
        if (authorized != true) {
          _feedback(context.l10n.androidAccessToTheOriginalWasDeniedOriginals);
          return;
        }
        if (transfer.items.length != _selection.count ||
            !transfer.items.every(_selection.contains)) {
          return;
        }
      }
      const channel = MethodChannel('com.simplecraft.nuvia/privacy');
      final result = await channel.invokeMethod<Object?>(operation, {
        'request': transfer.request,
        'sources': [
          for (final item in transfer.items)
            {
              'uri': item.uri,
              'generation': item.generation,
              'added': item.added,
            },
        ],
      });
      if (!mounted || !ownsSelection()) return;
      final status =
          transfer.matches(result) ? (result as Map)['status'] : null;
      if (status == 'launchFailed') {
        _feedback(context.l10n.privateVaultCouldNotOpenTryAgain);
        return;
      }
      final before = _selection.count;
      setState(() {
        transfer.reconcile(_selection, result);
        if (before != _selection.count) {
          _selectingRange = false;
          _selectionFeedback = null;
          if (_selection.isEmpty) widget.dockVisibility?.show();
        }
      });
      if (move && (status != 'cancelled' || _selection.count != before)) {
        unawaited(session.refresh());
      }
    } on Exception {
      if (mounted && ownsSelection()) {
        _feedback(context.l10n.privateVaultCouldNotOpenTryAgain);
      }
    } finally {
      if (mounted && identical(_vaultTransfer, transfer)) {
        setState(() => _vaultTransfer = null);
      }
    }
  }

  Widget _selectionToolbar(BuildContext context) {
    final progress = _collectRequest != null;
    final label =
        progress
            ? (_scanned == 0
                ? context.l10n.selecting
                : context.l10n.selectionScanProgress(_scanned))
            : _actionRequest != null
            ? (_actionProgress ?? context.l10n.selectionCount(_selection.count))
            : _selectingRange
            ? context.l10n.tapTheLastItemInTheRange
            : context.l10n.selectionCount(_selection.count);
    return GallerySelectionBar(
      label: label,
      busy: _busy,
      onClose:
          progress
              ? () {
                _cancelCollect();
                setState(() {});
              }
              : _clearSelection,
      onShare: () => _runAction(MediaAction.share),
      onDelete: () => _manage(context),
      onDeleteFrom: _manage,
      onOrganize: _organize,
    );
  }

  void _selectDateGroup(DateTime? start, GalleryGrouping grouping) {
    final end =
        start == null
            ? null
            : switch (grouping) {
              GalleryGrouping.day => DateTime(
                start.year,
                start.month,
                start.day + 1,
              ),
              GalleryGrouping.month => DateTime(start.year, start.month + 1),
              GalleryGrouping.year => DateTime(start.year + 1),
              GalleryGrouping.none => start,
            };
    unawaited(
      _collect(
        section: (
          capture: widget.sort.usesCaptureDate,
          from: start?.millisecondsSinceEpoch,
          until: end?.millisecondsSinceEpoch,
        ),
      ),
    );
  }

  void _onScroll() {
    if (_restoring || !_scroll.hasClients || _layout == null) return;
    final offset = _scroll.offset;
    final row = _layout!.near(offset);
    _visibleMonth.value = row?.month;
    if (row != null) {
      _feed.anchor = row.items.first;
      _rowFraction = ((offset - row.offset) / row.extent).clamp(-1, .98);
    }
    _feed.atStart = !_feed.previous && offset <= 1;
    _schedulePaging();
  }

  void _schedulePaging() {
    if (_pagingScheduled) return;
    _pagingScheduled = true;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _pagingScheduled = false;
      if (!mounted ||
          !_scroll.hasClients ||
          _feed.loading ||
          _feed.failed ||
          _restoring ||
          _collectRequest != null ||
          (_suppressTap && _pointers.isNotEmpty)) {
        return;
      }
      final position = _scroll.position;
      if (_feed.previous && position.extentBefore < 180) {
        unawaited(_feed.next(before: true));
      } else if (_feed.more && position.extentAfter < 420) {
        unawaited(_feed.next());
      }
    });
  }

  void _pointerDown(PointerDownEvent event) {
    if (_pointers.isEmpty) _suppressTap = false;
    if (event.kind != PointerDeviceKind.touch ||
        widget.onColumnsChanged == null ||
        widget.columns == null) {
      return;
    }
    _pointers[event.pointer] = event.localPosition;
    if (_pointers.length == 2) {
      widget.dockVisibility?.endScroll();
      setState(() => _suppressTap = true);
      _pinchDistance = _distance;
      _pinchColumns = widget.columns;
      if (_scroll.hasClients) {
        _hold = _scroll.position.hold(() => _hold = null);
      }
    }
  }

  double get _distance =>
      (_pointers.values.first - _pointers.values.skip(1).first).distance;

  void _pointerMove(PointerMoveEvent event, double width) {
    if (!_pointers.containsKey(event.pointer)) return;
    _pointers[event.pointer] = event.localPosition;
    final previous = _pinchDistance;
    final columns = _pinchColumns;
    if (_pointers.length != 2 ||
        previous == null ||
        columns == null ||
        previous < 12) {
      return;
    }
    final distance = _distance;
    final ratio = distance / previous;
    if (ratio < .8 || ratio > 1.25) {
      final candidate = pinchGalleryPreference(
        width,
        columns,
        ratio < .8 ? 1 : -1,
      );
      _pinchDistance = distance;
      _pinchColumns = candidate;
      if (candidate != columns) {
        final layout = _layout;
        if (layout != null && _scroll.hasClients) {
          final focal = (_pointers.values.first + _pointers.values.last) / 2;
          final y = _scroll.offset + focal.dy;
          final row = layout.near(y);
          if (row != null) {
            final x =
                Directionality.of(context) == TextDirection.rtl
                    ? width - focal.dx
                    : focal.dx;
            final index = (x / (layout.tile + galleryGutter)).floor().clamp(
              0,
              row.items.length - 1,
            );
            _pinchAnchor = (
              uri: row.items[index].uri,
              y: focal.dy,
              fraction: ((y - row.offset) / row.extent).clamp(0.0, 1.0),
            );
          }
        }
        widget.onColumnsChanged?.call(candidate);
      }
    }
  }

  void _pointerEnd(PointerEvent event) {
    _pointers.remove(event.pointer);
    if (_pointers.length == 2) {
      _pinchDistance = _distance;
    } else if (_pointers.isEmpty) {
      _pinchDistance = null;
      _pinchColumns = null;
      _hold?.cancel();
      if (_suppressTap) setState(() {});
      _schedulePaging();
    }
  }

  GalleryLayout _measure(BuildContext context, double width, int columns) {
    final strings = MaterialLocalizations.of(context);
    final grouping =
        widget.sort.isDate && widget.labels.contains(GalleryLabel.headings)
            ? widget.grouping
            : GalleryGrouping.none;
    final height = math.max(
      _inSelection ? NuviaTokens.touch : 39.0,
      MediaQuery.textScalerOf(context).scale(15) + 20,
    );
    final now = DateTime.now();
    final old = _layout;
    if (old != null &&
        old.version == _feed.contentVersion &&
        old.width == width &&
        old.columns == columns &&
        old.grouping == grouping &&
        old.sort == widget.sort &&
        old.headerHeight == height &&
        old.strings == strings &&
        DateUtils.isSameDay(old.today, now)) {
      return old;
    }
    final dataChanged = old == null || old.version != _feed.contentVersion;
    final anchor = dataChanged ? _feed.restoreTo : _feed.anchor;
    final layout = GalleryLayout(
      text: context.l10n,
      items: _feed.items,
      width: width,
      columns: columns,
      grouping: grouping,
      sort: widget.sort,
      headerHeight: height,
      strings: strings,
      version: _feed.contentVersion,
      today: now,
      relativeLabels: Localizations.localeOf(context).languageCode == 'en',
    );
    _layout = layout;
    final focal = _pinchAnchor;
    _pinchAnchor = null;
    final focalRow = dataChanged ? null : layout.byUri[focal?.uri];
    if (_resetToStart || anchor != null || focalRow != null) {
      final row = layout.byUri[anchor?.uri];
      final target =
          !_resetToStart && focalRow != null && focal != null
              ? (focalRow.offset + focalRow.extent * focal.fraction - focal.y)
                  .clamp(0.0, double.infinity)
              : _resetToStart || row == null
              ? 0.0
              : row.offset + row.extent * _rowFraction;
      final animateGrid =
          old != null &&
          !dataChanged &&
          old.columns != columns &&
          old.width == width &&
          old.grouping == grouping &&
          _scroll.hasClients &&
          widget.active &&
          !NuviaMotion.reduced(context, widget.reducedMotion);
      if (animateGrid) {
        _captureReflow(old, layout, target, Directionality.of(context));
      } else {
        _gridOrigins = const {};
        _pendingReflow = false;
      }
      _resetToStart = false;
      _restoring = true;
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (!mounted || _layout != layout) return;
        _restoring = false;
        if (_scroll.hasClients) {
          final position = _scroll.position;
          final offset = target.clamp(
            position.minScrollExtent,
            position.maxScrollExtent,
          );
          if ((_scroll.offset - offset).abs() > .5) _scroll.jumpTo(offset);
          _onScroll();
          if (_pendingReflow) {
            _pendingReflow = false;
            _gridMotion.forward(from: 0);
          }
        }
      });
    } else {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (mounted && _layout == layout) _onScroll();
      });
    }
    _schedulePaging();
    return layout;
  }

  void _jumpToMonth(DateTime month) {
    if (!_scroll.hasClients) return;
    final target = _layout?.monthOffsets[month];
    if (target == null) {
      _feedback(context.l10n.thatMonthIsOutsideTheLoadedTimeline);
      return;
    }
    final position = _scroll.position;
    _scroll.jumpTo(
      target.clamp(position.minScrollExtent, position.maxScrollExtent),
    );
  }

  void _open(BuildContext tile, MediaItem item, int edge) async {
    if (_suppressTap && _pointers.isNotEmpty) return;
    final origin = viewerOrigin(
      tile,
      cornerRadius: NuviaTokens.thumbnailRadius,
      reducedMotion:
          NuviaMotion.reduced(context, widget.reducedMotion) ||
          _pendingReflow ||
          _gridMotion.isAnimating,
    );
    _onScroll();
    FocusManager.instance.primaryFocus?.unfocus();
    try {
      await widget.session.client.open(
        item,
        sort: widget.sort,
        album: widget.album,
        filter: widget.filter,
        thumbnailEdge: edge,
        origin: origin,
      );
    } on Exception {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            context.l10n.thisItemIsNoLongerAvailable,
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
  Widget build(BuildContext context) {
    final toolbar =
        _inSelection ? _selectionToolbar(context) : const SizedBox();
    final reduced = NuviaMotion.reduced(context, widget.reducedMotion);
    return TabSwipeBlock(
      blocked: _inSelection,
      child: PopScope<Object?>(
        canPop:
            !widget.active ||
            (!_inSelection && widget.onBackWithoutSelection == null),
        onPopInvokedWithResult: (didPop, _) {
          if (didPop || !widget.active) return;
          if (_inSelection) {
            _clearSelection();
          } else {
            widget.onBackWithoutSelection?.call();
          }
        },
        child: Column(
          children: [
            if (reduced)
              toolbar
            else
              AnimatedSize(
                duration: NuviaMotion.control,
                curve: NuviaMotion.settle,
                alignment: Alignment.topCenter,
                child: toolbar,
              ),
            Expanded(child: _vaultSurface(context, _timeline())),
          ],
        ),
      ),
    );
  }

  bool get _canPullForVault =>
      widget.onVaultPull != null &&
      widget.active &&
      !_inSelection &&
      !_restoring &&
      !_feed.previous &&
      !_feed.failed &&
      (_scroll.hasClients
          ? _scroll.position.pixels <= _scroll.position.minScrollExtent + .5
          : _feed.items.isEmpty && !_feed.loading);

  Widget _vaultSurface(BuildContext context, Widget timeline) {
    if (widget.onVaultPull == null) return Listener(child: timeline);
    final safeTop = MediaQuery.viewPaddingOf(context).top;
    return Listener(
      behavior: HitTestBehavior.opaque,
      onPointerDown:
          (event) => _vaultPull.down(
            event.pointer,
            event.position,
            eligible: _canPullForVault && event.position.dy >= safeTop + 24,
          ),
      onPointerMove: (event) => _vaultPull.move(event.pointer, event.position),
      onPointerCancel: (event) => _vaultPull.cancel(event.pointer),
      onPointerUp: (event) {
        if (_vaultPull.up(
          event.pointer,
          event.position,
          eligible: _canPullForVault,
        )) {
          widget.onVaultPull?.call();
        }
      },
      child: timeline,
    );
  }

  Widget _timeline() => ListenableBuilder(
    listenable: _feed,
    builder: (context, _) {
      if (kProfileMode && widget.active && _feed.items.isNotEmpty) {
        PerformanceDiagnostics.instance.noteLaunchAfterFrame('galleryContent');
      }
      if (_feed.items.isEmpty) {
        final visibility = widget.dockVisibility;
        if (widget.active && visibility?.value == true) {
          WidgetsBinding.instance.addPostFrameCallback((_) {
            if (mounted && widget.active && _feed.items.isEmpty) {
              visibility?.show();
            }
          });
        }
        _layout = null;
        if (_feed.loading) return const GalleryLoadingState();
        if (_feed.failed) {
          return GalleryStatus(
            title: context.l10n.couldNotLoadMedia,
            message: context.l10n.tryAgainToRefreshYourLibrary,
            action: context.l10n.retry,
            onAction: () => widget.session.refresh(verify: true),
          );
        }
        if (widget.filter == favoriteGalleryItems) {
          return GalleryEmptyState(
            icon: Icons.favorite_border,
            title: context.l10n.noFavoritesYet,
            message: context.l10n.tapTheHeartInTheMediaViewerTo,
          );
        }
        if (widget.filter != allGalleryItems) {
          return GalleryEmptyState(
            icon: Icons.search,
            title: context.l10n.noMatchingMedia,
            message: context.l10n.tryADifferentSearchOrChangeYourFilters,
          );
        }
        return GalleryEmptyState(
          icon: Icons.photo_library_outlined,
          title: context.l10n.noPhotosOrVideosYet,
          message: context.l10n.mediaYouCanAccessWillAppearHereAutomatically,
        );
      }
      return LayoutBuilder(
        builder: (context, constraints) {
          final width = constraints.maxWidth;
          final preferred =
              widget.columns ??
              (width / (widget.density == GalleryDensity.compact ? 88 : 120))
                  .floor()
                  .clamp(widget.density == GalleryDensity.compact ? 4 : 3, 10);
          final columns =
              widget.columns == null
                  ? preferred
                  : effectiveGalleryColumns(width, preferred);
          final layout = _measure(context, width, columns);
          final pixels =
              (layout.tile * MediaQuery.devicePixelRatioOf(context)).ceil();
          final edge = ((pixels + 63) ~/ 64 * 64).clamp(96, 384);
          final showFastScroll =
              widget.active && !_inSelection && layout.rows.length > 8;
          final showDateJump =
              widget.columns != null &&
              !_inSelection &&
              layout.monthOffsets.length > 1;
          final view = CustomScrollView(
            controller: _scroll,
            key: const PageStorageKey('media-timeline'),
            physics:
                _suppressTap && _pointers.isNotEmpty
                    ? const NeverScrollableScrollPhysics()
                    : const AlwaysScrollableScrollPhysics(),
            slivers: [
              SliverVariedExtentList.builder(
                itemCount: layout.rows.length,
                itemExtentBuilder:
                    (index, _) =>
                        index < layout.rows.length
                            ? layout.rows[index].extent
                            : null,
                itemBuilder: (context, index) {
                  final row = layout.rows[index];
                  final label = row.label;
                  if (label != null) {
                    return Semantics(
                      key: ValueKey(row.section),
                      header: true,
                      child: Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: NuviaTokens.gutter,
                        ),
                        child: Row(
                          children: [
                            Expanded(
                              child: Text(
                                label,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: Theme.of(context).textTheme.labelLarge,
                              ),
                            ),
                            if (!_inSelection &&
                                row.section != null &&
                                layout.grouping == GalleryGrouping.day)
                              Text(
                                MaterialLocalizations.of(
                                  context,
                                ).formatShortMonthDay(row.section!),
                                style: Theme.of(
                                  context,
                                ).textTheme.labelSmall?.copyWith(
                                  color:
                                      Theme.of(
                                        context,
                                      ).colorScheme.onSurfaceVariant,
                                ),
                              ),
                            if (_inSelection)
                              IconButton(
                                tooltip: context.l10n.selectDateGroup,
                                visualDensity: VisualDensity.compact,
                                onPressed:
                                    _canSelect
                                        ? () => _selectDateGroup(
                                          row.section,
                                          layout.grouping,
                                        )
                                        : null,
                                icon: const Icon(Icons.select_all, size: 20),
                              ),
                          ],
                        ),
                      ),
                    );
                  }
                  return Row(
                    key: ValueKey('row:${row.items.first.uri}'),
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      for (final item in row.items) ...[
                        if (item != row.items.first)
                          const SizedBox(width: galleryGutter),
                        SizedBox(
                          width: layout.tile,
                          height: layout.tile,
                          child: _movingTile(context, item, edge),
                        ),
                      ],
                    ],
                  );
                },
              ),
              if (showDateJump)
                const SliverToBoxAdapter(child: SizedBox(height: 54)),
              if (_feed.failed)
                SliverToBoxAdapter(
                  child: TextButton(
                    onPressed: _feed.retry,
                    child: Text(context.l10n.retryLoadingMedia),
                  ),
                ),
              SliverToBoxAdapter(
                child: SizedBox(height: MediaQuery.paddingOf(context).bottom),
              ),
            ],
          );
          final timeline = GalleryTimelineNavigation(
            controller: _scroll,
            current: _visibleMonth,
            months: showDateJump ? layout.monthOffsets.keys : const [],
            enabled: showFastScroll || (widget.active && showDateJump),
            showDates: layout.grouping != GalleryGrouping.none,
            revision: (widget.sort, widget.grouping),
            reducedMotion: widget.reducedMotion,
            onJump: _jumpToMonth,
            child: view,
          );
          final scrollRegion = GalleryDockScrollRegion(
            visibility: widget.dockVisibility,
            enabled:
                () =>
                    widget.active &&
                    !_inSelection &&
                    !_restoring &&
                    !(_suppressTap && _pointers.isNotEmpty),
            child: timeline,
          );
          if (widget.onColumnsChanged == null) return scrollRegion;
          return Listener(
            onPointerDown: _pointerDown,
            onPointerMove: (event) => _pointerMove(event, width),
            onPointerUp: _pointerEnd,
            onPointerCancel: _pointerEnd,
            child: scrollRegion,
          );
        },
      );
    },
  );

  void _captureReflow(
    GalleryLayout old,
    GalleryLayout next,
    double target,
    TextDirection direction,
  ) {
    final position = _scroll.position;
    final scroll = position.pixels;
    final viewport = position.viewportDimension;
    final first = old.near(scroll);
    final upcoming = <String, (Offset, double)>{};
    final remaining = _remainingReflow;
    if (first != null) {
      final start = old.rows.indexOf(first);
      int visible = 0;
      for (var i = start; i < old.rows.length; i++) {
        final row = old.rows[i];
        if (row.offset >= scroll + viewport || visible >= 40) break;
        for (final (column, item) in row.items.indexed) {
          if (visible++ >= 40) break;
          final newRow = next.byUri[item.uri];
          if (newRow == null ||
              newRow.offset < target - newRow.extent ||
              newRow.offset >= target + viewport) {
            continue;
          }
          final newColumn = newRow.items.indexOf(item);
          double x(GalleryLayout grid, int index) =>
              direction == TextDirection.rtl
                  ? grid.width - grid.tile - index * (grid.tile + galleryGutter)
                  : index * (grid.tile + galleryGutter);
          final previous = _gridOrigins[item.uri];
          final oldPosition =
              Offset(x(old, column), row.offset - scroll) +
              (previous?.$1 ?? Offset.zero) * remaining;
          final newPosition = Offset(
            x(next, newColumn),
            newRow.offset - target,
          );
          final oldSize =
              old.tile * (1 + ((previous?.$2 ?? 1) - 1) * remaining);
          upcoming[item.uri] = (oldPosition - newPosition, oldSize / next.tile);
        }
      }
    }
    _gridOrigins = upcoming;
    _pendingReflow = upcoming.isNotEmpty;
  }

  Widget _movingTile(BuildContext context, MediaItem item, int edge) {
    final tile = Builder(builder: (context) => _tile(context, item, edge));
    final from = _gridOrigins[item.uri];
    if (from == null || NuviaMotion.reduced(context, widget.reducedMotion)) {
      return tile;
    }
    return AnimatedBuilder(
      animation: _gridMotion,
      child: tile,
      builder: (_, child) {
        final remaining = _remainingReflow;
        return Transform.translate(
          offset: from.$1 * remaining,
          child: Transform.scale(
            scale: 1 + (from.$2 - 1) * remaining,
            alignment: Alignment.topLeft,
            child: child,
          ),
        );
      },
    );
  }

  Widget _tile(BuildContext context, MediaItem item, int edge) {
    final colors = Theme.of(context).colorScheme;
    final selected = _inSelection && _selection.contains(item.identity);
    final favorite =
        _favoriteOverrides[item.identity] ??
        (item.favorite || widget.filter.favorites);
    final kind = item.video ? context.l10n.video : context.l10n.photo;
    final name = item.name.isEmpty ? kind : item.name;
    const radius = BorderRadius.all(
      Radius.circular(NuviaTokens.thumbnailRadius),
    );
    return Semantics(
      key: ValueKey(item.uri),
      label:
          favorite
              ? context.l10n.favoriteMediaLabel(context.isolateRtlValue(name))
              : name,
      button: true,
      selected: _inSelection ? selected : null,
      onTap: () => _toggle(context, item, edge),
      onLongPress: () => _toggle(context, item, edge, enter: true),
      excludeSemantics: true,
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: () => _toggle(context, item, edge),
        onLongPress: () => _toggle(context, item, edge, enter: true),
        child: Stack(
          fit: StackFit.expand,
          children: [
            ClipRRect(
              borderRadius: radius,
              child: MediaThumbnail(
                key: ValueKey(widget.session.permissionsRevision),
                session: widget.session,
                item: item,
                edge: edge,
                active: widget.active,
              ),
            ),
            if (selected)
              TweenAnimationBuilder<double>(
                tween: Tween(
                  begin: _selectionFeedback == item.uri ? 0.65 : 1,
                  end: 1,
                ),
                duration: NuviaMotion.duration(
                  NuviaMotion.reduced(context, widget.reducedMotion),
                  NuviaMotion.touch,
                ),
                builder:
                    (_, alpha, child) => DecoratedBox(
                      decoration: BoxDecoration(
                        borderRadius: radius,
                        border: Border.all(
                          color: colors.primary.withValues(alpha: alpha),
                          width: 2,
                        ),
                      ),
                    ),
              ),
            if (_inSelection || favorite)
              PositionedDirectional(
                top: 5,
                end: 5,
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    color: selected ? colors.primary : NuviaTokens.mediaScrim,
                    shape: BoxShape.circle,
                  ),
                  child: Padding(
                    padding: const EdgeInsets.all(4),
                    child: Icon(
                      _inSelection
                          ? (selected ? Icons.check : Icons.circle_outlined)
                          : Icons.favorite,
                      size: 15,
                      color: selected ? colors.onPrimary : NuviaTokens.onMedia,
                    ),
                  ),
                ),
              ),
            if (_inSelection && favorite)
              const PositionedDirectional(
                bottom: 5,
                start: 5,
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    color: NuviaTokens.mediaScrim,
                    shape: BoxShape.circle,
                  ),
                  child: Padding(
                    padding: EdgeInsets.all(4),
                    child: Icon(
                      Icons.favorite,
                      size: 15,
                      color: NuviaTokens.onMedia,
                    ),
                  ),
                ),
              ),
            if (widget.labels.contains(GalleryLabel.filenames) &&
                item.name.isNotEmpty)
              PositionedDirectional(
                top: 4,
                start: 4,
                end: _inSelection || favorite ? 28 : 4,
                child: Align(
                  alignment: AlignmentDirectional.topStart,
                  child: DecoratedBox(
                    decoration: BoxDecoration(
                      color: NuviaTokens.mediaScrim,
                      borderRadius: BorderRadius.circular(4),
                    ),
                    child: Padding(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 4,
                        vertical: 2,
                      ),
                      child: Text(
                        item.name,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: Theme.of(context).textTheme.labelSmall?.copyWith(
                          color: NuviaTokens.onMedia,
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            if ((item.video &&
                    widget.labels.contains(GalleryLabel.durations)) ||
                (item.gif &&
                    widget.labels.contains(GalleryLabel.animatedBadges)))
              PositionedDirectional(
                bottom: 5,
                end: 5,
                child: DecoratedBox(
                  decoration: const BoxDecoration(
                    color: NuviaTokens.mediaScrim,
                    borderRadius: BorderRadius.all(
                      Radius.circular(NuviaTokens.smallGap),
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
                              ? context.l10n.video
                              : _duration(item.duration))
                          : 'GIF',
                      maxLines: 1,
                      style: Theme.of(context).textTheme.labelSmall?.copyWith(
                        color: NuviaTokens.onMedia,
                      ),
                    ),
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }
}
