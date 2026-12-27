import 'dart:convert';
import 'gallery_client.dart';

/// Device-local presentation state. Missing buckets retain their slots across
/// removable volume ejects and partial permission grants.
class AlbumOrder {
  final _pins = <String>{};
  final _manual = <String>[];
  static String id(AlbumKey key) => jsonEncode([key.volume, key.bucket]);
  bool pinned(AlbumKey key) => _pins.contains(id(key));
  bool get customized => _pins.isNotEmpty || _manual.isNotEmpty;

  AlbumOrder([Object? saved]) {
    if (saved is! String || saved.isEmpty) return;
    try {
      final data = jsonDecode(saved);
      if (data is List && data.length == 2 && data.every((v) => v is List)) {
        _pins.addAll((data.first as List).whereType<String>());
        _manual.addAll((data.last as List).whereType<String>().toSet());
      }
    } on FormatException {
      return;
    }
  }
  String encode() => jsonEncode([_pins.toList(), _manual]);

  List<DeviceAlbum> apply(List<DeviceAlbum> albums) {
    if (!customized) return albums;
    final remaining = {for (final a in albums) id(a.key): a};
    final sorted = [
      for (final key in _manual)
        if (remaining.remove(key) case final album?) album,
      ...remaining.values,
    ];
    return [
      ...sorted.where((a) => pinned(a.key)),
      ...sorted.where((a) => !pinned(a.key)),
    ];
  }

  void toggle(AlbumKey key) {
    if (!_pins.remove(id(key))) _pins.add(id(key));
  }

  void reorder(List<DeviceAlbum> ordered) {
    final keys = ordered.map((a) => id(a.key)).toSet();

    final next = keys.iterator;
    for (var i = 0; i < _manual.length; i++) {
      if (keys.contains(_manual[i]) && next.moveNext()) {
        _manual[i] = next.current;
      }
    }
    while (next.moveNext()) {
      _manual.add(next.current);
    }
  }

  void rename(AlbumKey from, AlbumKey to) {
    final old = id(from), fresh = id(to);
    if (old == fresh) return;
    if (_pins.remove(old)) _pins.add(fresh);
    if (_manual.contains(old)) {
      _manual.remove(fresh);
      _manual[_manual.indexOf(old)] = fresh;
    }
  }
}
