import 'package:flutter/services.dart';

import 'gallery_options.dart';

enum AccessMode { none, limited, full }

typedef GalleryAccess = ({AccessMode mode, bool settings});

typedef GalleryWindow = ({List<MediaItem> before, List<MediaItem> after});

typedef AlbumKey = ({String volume, String? bucket});

class MediaItem {
  MediaItem.fromMap(Map<Object?, Object?> map)
    : uri = map['uri'] as String,
      id = map['id'] as int,
      orderValue = map['orderValue'],
      added = map['added'] as int?,
      video = map['video'] as bool,
      name = map['name'] as String? ?? '',
      mime = map['mime'] as String?,
      modified = map['modified'] as int? ?? 0,
      duration = map['duration'] as int?,
      dateTaken = map['taken'] as int?,
      width = map['width'] as int?,
      height = map['height'] as int?,
      size = map['size'] as int?,
      orientation = map['orientation'] as int?,
      albumName = map['albumName'] as String?;

  final String uri;
  final int id;
  final Object? orderValue;
  final int? added;
  final bool video;
  final String name;
  final String? mime;
  final int modified;
  final int? duration;
  final int? dateTaken;
  final int? width;
  final int? height;
  final int? size;
  final int? orientation;
  final String? albumName;

  // WebP MIME alone does not distinguish still and animated files.
  bool get gif => mime == 'image/gif';
}

class DeviceAlbum {
  DeviceAlbum.fromMap(Map<Object?, Object?> map)
    : key = (volume: map['volume'] as String, bucket: map['bucket'] as String?),
      name = map['name'] as String,
      count = map['count'] as int,
      cover = MediaItem.fromMap(map['cover'] as Map<Object?, Object?>);

  final AlbumKey key;
  final String name;
  final int count;
  final MediaItem cover;
}

class GalleryClient {
  const GalleryClient();

  static const _methods = MethodChannel('com.aylinlabs.nuvia/gallery');
  static const _events = EventChannel('com.aylinlabs.nuvia/gallery_changes');
  static const pageSize = 80;

  Stream<void> get changes =>
      _events.receiveBroadcastStream().map<void>((_) {});

  Future<GalleryAccess> access({bool request = false}) async {
    final value = await _methods.invokeMapMethod<String, Object?>(
      request ? 'requestAccess' : 'access',
    );
    return (
      mode: switch (value?['mode']) {
        'full' => AccessMode.full,
        'limited' => AccessMode.limited,
        _ => AccessMode.none,
      },
      settings: value?['settings'] == true,
    );
  }

  Future<void> settings() => _methods.invokeMethod<void>('settings');

  Future<void> clearThumbnails() =>
      _methods.invokeMethod<void>('clearThumbnails');

  Map<String, Object?> _query(
    int request,
    GallerySort sort,
    MediaItem? pivot,
    AlbumKey? album,
  ) => {
    'request': request,
    'limit': pageSize,
    'sort': sort.name,
    if (pivot != null) ...{
      'id': pivot.id,
      'orderValue': pivot.orderValue,
      'video': pivot.video,
    },
    if (album != null) ...{'volume': album.volume, 'bucket': album.bucket},
  };

  Future<List<MediaItem>> page(
    int request, {
    MediaItem? after,
    AlbumKey? album,
    GallerySort sort = GallerySort.addedNewest,
    bool before = false,
  }) async {
    final rows = await _methods.invokeListMethod<Map<Object?, Object?>>(
      'page',
      {..._query(request, sort, after, album), 'before': before},
    );
    return (rows ?? []).map(MediaItem.fromMap).toList(growable: false);
  }

  Future<GalleryWindow> window(
    int request,
    MediaItem pivot, {
    required GallerySort sort,
    AlbumKey? album,
  }) async {
    final rows = await _methods.invokeMapMethod<String, List<Object?>>(
      'window',
      _query(request, sort, pivot, album),
    );
    List<MediaItem> items(String side) => (rows?[side] ?? [])
        .cast<Map<Object?, Object?>>()
        .map(MediaItem.fromMap)
        .toList(growable: false);
    return (before: items('before'), after: items('after'));
  }

  Future<List<DeviceAlbum>> albums(int request) async {
    final rows = await _methods.invokeListMethod<Map<Object?, Object?>>(
      'albums',
      {'request': request},
    );
    return (rows ?? []).map(DeviceAlbum.fromMap).toList(growable: false);
  }

  Future<Uint8List?> thumbnail(int request, MediaItem item, int edge) =>
      _methods.invokeMethod<Uint8List>('thumbnail', {
        'request': request,
        'uri': item.uri,
        'modified': item.modified,
        'edge': edge,
      });

  Future<void> cancelQuery(int request) =>
      _methods.invokeMethod<void>('cancelQuery', {'request': request});

  Future<void> cancelThumbnail(int request) =>
      _methods.invokeMethod<void>('cancelThumbnail', {'request': request});

  Future<void> open(
    MediaItem item, {
    GallerySort sort = GallerySort.addedNewest,
    AlbumKey? album,
  }) => _methods.invokeMethod<void>('open', {
    'uri': item.uri,
    'sort': sort.name,
    'orderValue': item.orderValue,
    if (album != null) ...{'volume': album.volume, 'bucket': album.bucket},
  });
}
