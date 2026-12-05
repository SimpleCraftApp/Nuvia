import 'dart:async';

import 'package:flutter/widgets.dart';

import 'gallery_client.dart';
import 'gallery_options.dart';

/// Shared permission and library revision for Photos, Albums and album routes.
class GallerySession extends ChangeNotifier with WidgetsBindingObserver {
  GallerySession(this.client) {
    WidgetsBinding.instance.addObserver(this);
    _subscription = client.changes.listen((_) {
      if (_suspended || checking) {
        _libraryChanged = true;
      } else {
        unawaited(refresh());
      }
    }, onError: (Object _, StackTrace _) {});
    refresh();
  }

  final GalleryClient client;
  late final StreamSubscription<void> _subscription;
  GalleryAccess? access;
  bool checking = true;
  bool failed = false;
  bool requesting = false;
  int revision = 0;
  int permissionsRevision = 0;
  bool retainingFullLibrary = false;
  bool _libraryChanged = false;
  static int _sequence = 0;
  int _check = 0;
  bool _disposed = false;
  bool _suspended = false;

  static int nextRequestId() => ++_sequence;
  int requestId() => nextRequestId();
  bool get allowed => access != null && access!.mode != AccessMode.none;

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.paused ||
        state == AppLifecycleState.hidden) {
      if (_suspended) return;
      _suspended = true;
      if (!requesting && access?.mode == AccessMode.limited && !checking) {
        checking = true;
        permissionsRevision++;
        notifyListeners();
      }
    } else if (state == AppLifecycleState.resumed && _suspended) {
      _suspended = false;
      if (!requesting) refresh(verify: true);
    }
  }

  Future<void> refresh({bool verify = false, bool request = false}) async {
    if (requesting) return;
    final token = ++_check;
    final previous = access;
    requesting = request;
    final stableFull = verify && !request && previous?.mode == AccessMode.full;
    if (verify || request || previous == null) {
      retainingFullLibrary = stableFull;
      if (!stableFull && previous != null && !checking) permissionsRevision++;
      checking = true;
      notifyListeners();
    }
    try {
      if (request || (verify && !stableFull)) await client.clearThumbnails();
      final next = await client.access(request: request);
      if (_disposed || token != _check) return;
      if (previous?.mode != next.mode && previous != null) {
        retainingFullLibrary = false;
        checking = true;
        permissionsRevision++;
        notifyListeners();
        await client.clearThumbnails();
        if (_disposed || token != _check) return;
      }
      access = next;
      failed = false;
    } on Exception {
      if (_disposed || token != _check) return;
      if (previous != null) permissionsRevision++;
      access = null;
      failed = true;
    }
    final keep =
        stableFull && access?.mode == AccessMode.full && !_libraryChanged;
    _libraryChanged = false;
    retainingFullLibrary = false;
    checking = false;
    requesting = false;
    if (!keep) revision++;
    notifyListeners();
  }

  Future<void> manageAccess() async {
    if (access?.settings == true) {
      try {
        await client.settings();
      } on Exception {
        if (_disposed) return;
        failed = true;
        notifyListeners();
      }
    } else {
      await refresh(request: true);
    }
  }

  @override
  void dispose() {
    _disposed = true;
    WidgetsBinding.instance.removeObserver(this);
    unawaited(_subscription.cancel());
    super.dispose();
  }
}

/// Generation and request tracking prevent pages from an old query from
/// being appended after a refresh, permission change or route disposal.
class MediaFeed extends ChangeNotifier {
  MediaFeed(
    this.session,
    this.album, {
    GallerySort sort = GallerySort.addedNewest,
    GalleryFilter filter = allGalleryItems,
    bool active = true,
  }) : _sort = sort,
       _filter = filter,
       _active = active {
    session.addListener(_sync);
    _sync();
  }

  final GallerySession session;
  final AlbumKey? album;
  static const windowCapacity = GalleryClient.pageSize * 6;
  final items = <MediaItem>[];
  MediaItem? anchor;
  bool atStart = true;
  MediaItem? restoreTo;
  int contentVersion = 0;
  GallerySort _sort;
  GalleryFilter _filter;
  bool _active;
  int _revision = -1;
  int _permissionsRevision = 0;
  int? _request;
  bool _disposed = false;
  bool more = true;
  bool previous = false;
  bool failed = false;
  bool get loading => _request != null;
  bool _retryBefore = false;

  void setActive(bool active) {
    if (active == _active) return;
    _active = active;
    if (active) {
      _sync();
    } else if (loading) {
      _cancel();
      _revision = -1;
    }
  }

  void changeQuery(GallerySort sort, GalleryFilter filter) {
    if (_sort == sort && _filter == filter) return;
    _sort = sort;
    _filter = filter;
    anchor = null;
    atStart = true;
    items.clear();
    contentVersion++;
    if (!_active) _revision = -1;
    reload();
  }

  void _sync() {
    final permissionsChanged =
        _permissionsRevision != session.permissionsRevision;
    _permissionsRevision = session.permissionsRevision;
    if (session.retainingFullLibrary) return;
    if (!session.allowed || session.checking || permissionsChanged) {
      _cancel();
      _revision = -1;
      if (!session.allowed && !session.checking) {
        anchor = null;
        restoreTo = null;
        atStart = true;
      }
      items.clear();
      contentVersion++;
      more = true;
      previous = false;
      failed = false;
      notifyListeners();
      if (!session.allowed || session.checking) return;
    }
    if (_active && _revision != session.revision) {
      _revision = session.revision;
      reload();
    }
  }

  void _cancel() {
    final request = _request;
    _request = null;
    if (request != null) {
      unawaited(ignoreGalleryError(session.client.cancelQuery(request)));
    }
  }

  Future<void> reload() {
    _cancel();
    return _read(replace: true);
  }

  Future<void> retry() => items.isEmpty ? reload() : next(before: _retryBefore);

  Future<void> next({bool before = false}) async {
    if (!loading && (before ? previous : more)) {
      await _read(replace: items.isEmpty, before: before);
    }
  }

  Future<void> _read({required bool replace, bool before = false}) async {
    if (!_active || !session.allowed || session.checking || _disposed) return;
    final request = session.requestId();
    final target = replace && !atStart ? anchor : null;
    _request = request;
    failed = false;
    notifyListeners();
    try {
      final client = session.client;
      final (earlier, later) = switch ((target, before)) {
        (final MediaItem pivot, _) => await client
            .window(request, pivot, sort: _sort, album: album, filter: _filter)
            .then((window) => (window.before, window.after)),
        (null, true) => (
          await client.page(
            request,
            after: items.first,
            album: album,
            sort: _sort,
            filter: _filter,
            before: true,
          ),
          <MediaItem>[],
        ),
        (null, false) => (
          <MediaItem>[],
          await client.page(
            request,
            after: replace ? null : items.last,
            album: album,
            sort: _sort,
            filter: _filter,
          ),
        ),
      };
      if (_request != request) return;
      restoreTo = replace ? target : anchor;
      if (replace) {
        items.clear();
        previous = earlier.length == GalleryClient.pageSize;
        more = later.length == GalleryClient.pageSize;
      } else if (before) {
        previous = earlier.length == GalleryClient.pageSize;
      } else {
        more = later.length == GalleryClient.pageSize;
      }
      final seen = <String>{};
      final updated =
          [
            ...earlier.reversed,
            ...items,
            ...later,
          ].where((item) => seen.add(item.uri)).toList();
      if (replace && target != null && !seen.contains(target.uri)) {
        restoreTo = later.firstOrNull ?? earlier.firstOrNull;
      }
      final extra = updated.length - windowCapacity;
      if (extra > 0) {
        if (before) {
          updated.removeRange(windowCapacity, updated.length);
          more = true;
        } else {
          updated.removeRange(0, extra);
          previous = true;
        }
      }
      items
        ..clear()
        ..addAll(updated);
      contentVersion++;
    } on Exception {
      if (_request != request) return;
      failed = true;
      _retryBefore = before;
      if (replace) {
        items.clear();
        contentVersion++;
      }
    } finally {
      if (_request == request) {
        _request = null;
        notifyListeners();
      }
    }
  }

  @override
  void dispose() {
    _disposed = true;
    session.removeListener(_sync);
    _cancel();
    super.dispose();
  }
}

Future<void> ignoreGalleryError(Future<void> action) async {
  try {
    await action;
  } on Exception {
    // A cancellation can race with release of the Android bridge.
  }
}
