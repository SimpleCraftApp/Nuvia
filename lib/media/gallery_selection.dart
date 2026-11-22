import 'gallery_client.dart';

/// Retains identity fingerprints across page eviction without retaining media rows.
class GallerySelection {
  final _items = <String, MediaIdentity>{};
  String? anchor;
  bool get isEmpty => _items.isEmpty;
  int get count => _items.length;

  bool contains(MediaIdentity item) => _items[item.uri] == item;

  void toggle(MediaIdentity item) {
    if (contains(item)) {
      _items.remove(item.uri);
      if (anchor == item.uri) anchor = null;
    } else {
      _items[item.uri] = item;
      anchor = item.uri;
    }
  }

  void addAll(Iterable<MediaIdentity> items, {bool replace = false}) {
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
    for (final uri in uris) {
      _items.remove(uri);
      if (uri == anchor) anchor = null;
    }
  }

  void clear() {
    _items.clear();
    anchor = null;
  }
}
