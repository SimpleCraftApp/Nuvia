import 'gallery_client.dart';

/// Retains identity fingerprints across page eviction without retaining media rows.
class GallerySelection {
  final _items = <String, MediaIdentity>{};
  int _revision = 0;
  int get revision => _revision;

  bool finishShare(int started, String status, int shared) {
    if (started != _revision || status != 'shared' || shared <= 0) return false;
    clear();
    return true;
  }

  String? anchor;
  bool get isEmpty => _items.isEmpty;
  int get count => _items.length;

  bool contains(MediaIdentity item) => _items[item.uri] == item;

  void toggle(MediaIdentity item) {
    _revision++;
    if (contains(item)) {
      _items.remove(item.uri);
      if (anchor == item.uri) anchor = null;
    } else {
      _items[item.uri] = item;
      anchor = item.uri;
    }
  }

  void addAll(Iterable<MediaIdentity> items, {bool replace = false}) {
    _revision++;
    if (replace) clear();
    for (final item in items) {
      _items[item.uri] = item;
    }
  }

  bool addRange(List<MediaItem> window, MediaItem endpoint) {
    final start = window.indexWhere(
      (item) => item.uri == anchor && contains(item.identity),
    );
    final end = window.indexWhere((item) => item.uri == endpoint.uri);
    if (start < 0 || end < 0) return false;
    final first = start < end ? start : end;
    final last = start < end ? end : start;
    addAll(window.getRange(first, last + 1).map((item) => item.identity));
    anchor = endpoint.uri;
    return true;
  }

  List<MediaIdentity> batch(int limit) =>
      _items.values.take(limit).toList(growable: false);

  void removeAll(Iterable<String> uris) {
    _revision++;
    for (final uri in uris) {
      _items.remove(uri);
      if (uri == anchor) anchor = null;
    }
  }

  void clear() {
    _revision++;
    _items.clear();
    anchor = null;
  }
}

/// Applies only the public effects reported for this originating selection.
class GalleryVaultTransfer {
  GalleryVaultTransfer(this.request, this.operation, this.items);

  final int request;
  final String operation;
  final List<MediaIdentity> items;
  bool _received = false;

  bool matches(Object? result) =>
      result is Map &&
      result['request'] == request &&
      result['operation'] == operation;

  void reconcile(GallerySelection selection, Object? result) {
    if (_received || !matches(result)) return;
    _received = true;
    final receipt = result as Map;
    final effects = <String>{};
    for (final key in [
      'confirmed',
      if (operation == 'vaultMove') 'unavailable',
    ]) {
      final values = receipt[key];
      if (values is List) effects.addAll(values.whereType<String>());
    }
    selection.removeAll(
      items
          .where(
            (item) => effects.contains(item.uri) && selection.contains(item),
          )
          .map((item) => item.uri)
          .toList(),
    );
  }
}
