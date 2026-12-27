import '../l10n/localization.dart';
import 'package:flutter/services.dart';

import 'gallery_options.dart';

enum AccessMode { none, limited, full }

typedef GalleryAccess = ({AccessMode mode, bool settings});

typedef GalleryWindow = ({List<MediaItem> before, List<MediaItem> after});

typedef AlbumKey = ({String volume, String? bucket});

enum GalleryMediaType {
  all,
  photos,
  videos,
  gif,
  webp;

  String label(AppLocalizations text) => switch (this) {
    all => text.allMedia,
    photos => text.photos,
    videos => text.videos,
    gif => text.gifs,
    webp => text.webp,
  };
}

typedef GalleryFilter =
    ({
      String search,
      GalleryMediaType type,
      int? from,
      int? until,
      AlbumKey? album,
      bool favorites,
    });

const GalleryFilter allGalleryItems = (
  search: '',
  type: GalleryMediaType.all,
  from: null,
  until: null,
  album: null,
  favorites: false,
);

const GalleryFilter favoriteGalleryItems = (
  search: '',
  type: GalleryMediaType.all,
  from: null,
  until: null,
  album: null,
  favorites: true,
);

typedef MediaIdentity = ({String uri, int? added, int? generation});
typedef SelectionPageItem =
    ({MediaIdentity identity, int id, bool video, Object? orderValue});
typedef SelectionDates = ({bool capture, int? from, int? until});

String selectedMediaLabel(AppLocalizations strings, Iterable<bool> video) {
  var photos = 0;
  var videos = 0;
  for (final isVideo in video) {
    if (isVideo) {
      videos++;
    } else {
      photos++;
    }
  }
  if (videos == 0) return strings.photoCount(photos);
  if (photos == 0) return strings.videoCount(videos);
  return strings.itemCount(photos + videos);
}

enum MediaAction {
  share(100),
  trash(2000),
  delete(2000);

  const MediaAction(this.limit);
  final int limit;
}

typedef MediaActionResult =
    ({
      String status,
      List<String> changed,
      int skipped,
      int failed,
      int shared,
    });

enum ThumbnailPriority { visible, ahead, nearby, other }

class MediaItem {
  MediaItem.fromMap(Map<Object?, Object?> map)
    : uri = map['uri'] as String,
      id = map['id'] as int,
      orderValue = map['orderValue'],
      added = map['added'] as int?,
      generation = map['generation'] as int?,
      generationModified = map['generationModified'] as int? ?? 0,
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
      albumName = map['albumName'] as String?,
      favorite = map['favorite'] == true;

  final String uri;
  final int id;
  final Object? orderValue;
  final int? added;
  final int? generation;
  final int generationModified;
  MediaIdentity get identity => (
    uri: uri,
    added: added,
    generation: generation,
  );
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
  final bool favorite;

  // WebP MIME alone does not distinguish still and animated files.
  bool get gif => mime == 'image/gif';
}

class DeviceAlbum {
  DeviceAlbum.fromMap(Map<Object?, Object?> map)
    : key = (volume: map['volume'] as String, bucket: map['bucket'] as String?),
      name = map['name'] as String,
      count = map['count'] as int,
      path = map['path'] as String?,
      cover = switch (map['cover']) {
        final Map<Object?, Object?> cover => MediaItem.fromMap(cover),
        _ => null,
      };

  final AlbumKey key;
  final String name;
  final int count;
  final String? path;
  final MediaItem? cover;
}

class GalleryClient {
  const GalleryClient();

  static const _methods = MethodChannel('com.simplecraft.nuvia/gallery');
  static const _events = EventChannel('com.simplecraft.nuvia/gallery_changes');
  static const pageSize = 80;
  static const selectionPageSize = 800;

  Future<Map<String, Object?>?> albumOperation(
    String method,
    int request,
    Map<String, Object?> arguments,
  ) => _methods.invokeMapMethod<String, Object?>(method, {
    'request': request,
    ...arguments,
  });

  Future<List<int>?> albumProgress(int request) =>
      _methods.invokeListMethod<int>('albumProgress', {'request': request});

  Future<({int changed, Set<String> available})> setBatchFavorites(
    int request,
    List<MediaIdentity> items,
    bool favorite,
  ) async {
    final result = await _methods.invokeMapMethod<String, Object?>(
      'setBatchFavorites',
      {
        'request': request,
        'favorite': favorite,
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
    return (
      changed: result?['changed'] as int? ?? 0,
      available:
          (result?['available'] as List<Object?>? ?? const [])
              .whereType<String>()
              .toSet(),
    );
  }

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
    GalleryFilter filter,
  ) => {
    'request': request,
    'limit': pageSize,
    'sort': sort.name,
    if (pivot != null) ...{
      'id': pivot.id,
      'orderValue': pivot.orderValue,
      'video': pivot.video,
    },
    ..._filterArgs(album, filter),
  };

  Map<String, Object?> _filterArgs(AlbumKey? album, GalleryFilter filter) {
    final folder = album ?? filter.album;
    return {
      if (folder != null) ...{'volume': folder.volume, 'bucket': folder.bucket},
      if (filter.search.isNotEmpty) 'search': filter.search,
      'type': filter.type.name,
      if (filter.from != null) 'from': filter.from,
      if (filter.until != null) 'until': filter.until,
      if (filter.favorites) 'favorites': true,
    };
  }

  Future<List<MediaItem>> page(
    int request, {
    MediaItem? after,
    AlbumKey? album,
    GallerySort sort = GallerySort.addedNewest,
    bool before = false,
    GalleryFilter filter = allGalleryItems,
  }) async {
    final rows = await _methods.invokeListMethod<Map<Object?, Object?>>(
      'page',
      {..._query(request, sort, after, album, filter), 'before': before},
    );
    return (rows ?? []).map(MediaItem.fromMap).toList(growable: false);
  }

  Future<List<SelectionPageItem>> selectionPage(
    int request, {
    SelectionPageItem? after,
    AlbumKey? album,
    required GalleryFilter filter,
    SelectionDates? section,
  }) async {
    final rows = await _methods.invokeListMethod<Map<Object?, Object?>>(
      'selectionPage',
      {
        'request': request,
        ..._filterArgs(album, filter),
        if (after != null) ...{
          'id': after.id,
          'video': after.video,
          'orderValue': after.orderValue,
        },
        if (section != null) ...{
          'section': true,
          'sectionCapture': section.capture,
          'sectionFrom': section.from,
          'sectionUntil': section.until,
        },
      },
    );
    return (rows ?? [])
        .map(
          (row) => (
            identity: (
              uri: row['uri'] as String,
              added: row['added'] as int?,
              generation: row['generation'] as int?,
            ),
            id: row['id'] as int,
            video: row['video'] as bool,
            orderValue: row['orderValue'],
          ),
        )
        .toList(growable: false);
  }

  Future<bool> supportsTrash() async {
    final value = await _methods.invokeMapMethod<String, Object?>(
      'mediaActions',
    );
    return value?['trash'] == true;
  }

  Future<MediaActionResult> manageMedia(
    int request,
    MediaAction action,
    List<MediaIdentity> items,
  ) async {
    final value = await _methods.invokeMapMethod<String, Object?>(
      'manageMedia',
      {
        'request': request,
        'action': action.name,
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
    return (
      status: value!['status'] as String,
      changed: (value['changed'] as List<Object?>).cast<String>(),
      skipped: value['skipped'] as int,
      failed: value['failed'] as int,
      shared: value['shared'] as int,
    );
  }

  Future<bool> cancelMediaAction(int request) async =>
      await _methods.invokeMethod<bool>('cancelMediaAction', {
        'request': request,
      }) ??
      false;

  Future<GalleryWindow> window(
    int request,
    MediaItem pivot, {
    required GallerySort sort,
    AlbumKey? album,
    GalleryFilter filter = allGalleryItems,
  }) async {
    final rows = await _methods.invokeMapMethod<String, List<Object?>>(
      'window',
      _query(request, sort, pivot, album, filter),
    );
    List<MediaItem> items(String side) => (rows?[side] ?? [])
        .cast<Map<Object?, Object?>>()
        .map(MediaItem.fromMap)
        .toList(growable: false);
    return (before: items('before'), after: items('after'));
  }

  Future<List<DeviceAlbum>> albums(
    int request, {
    bool hideVideos = false,
  }) async {
    final rows = await _methods.invokeListMethod<Map<Object?, Object?>>(
      'albums',
      {'request': request, if (hideVideos) 'hideVideos': true},
    );
    return (rows ?? []).map(DeviceAlbum.fromMap).toList(growable: false);
  }

  Future<Uint8List?> thumbnail(
    int request,
    MediaItem item,
    int edge, {
    ThumbnailPriority priority = ThumbnailPriority.visible,
  }) => _methods.invokeMethod<Uint8List>('thumbnail', {
    'request': request,
    'uri': item.uri,
    'size': item.size,
    'mime': item.mime,
    'modified': item.modified,
    'generationModified': item.generationModified,
    'priority': priority.index,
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
    GalleryFilter filter = allGalleryItems,
    int? thumbnailEdge,
    Map<String, double>? origin,
  }) => _methods.invokeMethod<void>('open', {
    'uri': item.uri,
    if (origin != null) 'viewerOrigin': origin,
    if (thumbnailEdge != null) ...{
      'modified': item.modified,
      'generationModified': item.generationModified,
      'thumbnailEdge': thumbnailEdge,
    },
    'sort': sort.name,
    'orderValue': item.orderValue,
    ..._filterArgs(album, filter),
  });
}
