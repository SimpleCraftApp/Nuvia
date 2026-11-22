import 'dart:async';

import 'package:flutter/widgets.dart';

import 'gallery_client.dart';

/// Shared permission and library revision for Photos, Albums and album routes.
class GallerySession extends ChangeNotifier with WidgetsBindingObserver {
  GallerySession(this.client) {
    WidgetsBinding.instance.addObserver(this);
    _subscription = client.changes.listen(
      (_) => refresh(),
      onError: (Object _, StackTrace _) {},
    );
    refresh();
  }

  final GalleryClient client;
  late final StreamSubscription<void> _subscription;
  GalleryAccess? access;
  bool checking = true;
  bool failed = false;
  bool requesting = false;
  int revision = 0;
  int _sequence = 0;
  int _check = 0;
  bool _disposed = false;
  bool _suspended = false;

  int requestId() => ++_sequence;
  bool get allowed => access != null && access!.mode != AccessMode.none;

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.paused ||
        state == AppLifecycleState.hidden) {
      _suspended = true;
      if (!requesting && access?.mode == AccessMode.limited && !checking) {
        checking = true;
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
    requesting = request;
    if (verify || request || access == null) {
      checking = true;
      notifyListeners();
    }
    try {
      if (verify || request) await client.clearThumbnails();
      final next = await client.access(request: request);
      if (_disposed || token != _check) return;
      access = next;
      failed = false;
    } on Exception {
      if (_disposed || token != _check) return;
      access = null;
      failed = true;
    }
    if (_disposed || token != _check) return;
    checking = false;
    requesting = false;
    revision++;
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
  MediaFeed(this.session, this.album) {
    session.addListener(_sync);
    _sync();
  }

  final GallerySession session;
  final AlbumKey? album;
  final items = <MediaItem>[];
  final _seen = <String>{};
  int _revision = -1;
  int? _request;
  bool _disposed = false;
  bool more = true;
  bool failed = false;
  bool get loading => _request != null;

  void _sync() {
    if (!session.allowed || session.checking) {
      _cancel();
      _revision = -1;
      items.clear();
      _seen.clear();
      more = true;
      failed = false;
      notifyListeners();
    } else if (_revision != session.revision) {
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

  Future<void> next() async {
    if (!loading && more) await _read(replace: items.isEmpty);
  }

  Future<void> _read({required bool replace}) async {
    if (!session.allowed || session.checking || _disposed) return;
    final request = session.requestId();
    _request = request;
    failed = false;
    notifyListeners();
    try {
      final page = await session.client.page(
        request,
        after: replace ? null : items.last,
        album: album,
      );
      if (_request != request) return;
      if (replace) {
        items.clear();
        _seen.clear();
      }
      items.addAll(page.where((item) => _seen.add(item.uri)));
      more = page.length == GalleryClient.pageSize;
    } on Exception {
      if (_request != request) return;
      failed = true;
      if (replace) {
        items.clear();
        _seen.clear();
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
