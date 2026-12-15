import '../l10n/localization.dart';
import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:intl/intl.dart';

import '../app/theme.dart';
import '../media/viewer_origin.dart';
import '../media/gallery_client.dart';
import '../media/gallery_widgets.dart';
import '../media/media_confirmation.dart';
import '../widgets/selection_bar.dart';

const _channel = MethodChannel('com.simplecraft.nuvia/storage');
typedef _Row = Map<Object?, Object?>;

String storageBytes(BuildContext context, int bytes) {
  final locale = Localizations.localeOf(context).toLanguageTag();
  final strings = context.l10n;
  if (bytes < 1000) {
    return strings.sizeWithUnit(
      NumberFormat.decimalPattern(locale).format(bytes),
      'B',
    );
  }
  var amount = bytes.toDouble();
  for (final unit in const ['KB', 'MB', 'GB', 'TB', 'PB']) {
    amount /= 1000;
    if (amount < 1000 || unit == 'PB') {
      final digits = amount < 10 ? 1 : 0;
      final number =
          NumberFormat.decimalPattern(locale)
            ..minimumFractionDigits = digits
            ..maximumFractionDigits = digits;
      return strings.sizeWithUnit(number.format(amount), unit);
    }
  }
  return strings.sizeWithUnit(
    NumberFormat.decimalPattern(locale).format(bytes),
    'B',
  );
}

Future<bool> _confirm(
  BuildContext context,
  String title,
  String body,
  String action,
) async =>
    await NuviaMotion.dialog<bool>(
      context: context,
      builder:
          (dialog) => AlertDialog(
            scrollable: true,
            title: Text(title),
            content: Text(body),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(dialog, false),
                child: Text(dialog.l10n.cancel),
              ),
              FilledButton(
                style:
                    action == dialog.l10n.deletePermanently
                        ? FilledButton.styleFrom(
                          backgroundColor:
                              Theme.of(dialog).colorScheme.errorContainer,
                          foregroundColor:
                              Theme.of(dialog).colorScheme.onErrorContainer,
                        )
                        : null,
                onPressed: () => Navigator.pop(dialog, true),
                child: Text(action),
              ),
            ],
          ),
    ) ??
    false;

void _message(BuildContext context, String text) {
  final messenger = ScaffoldMessenger.of(context);
  messenger.hideCurrentSnackBar();
  messenger.showSnackBar(SnackBar(content: Text(text)));
}

enum _View { tools, large, bin, duplicates }

abstract final class StorageTools {
  static Future<void> openBin(BuildContext context) =>
      _open(context, _View.bin);
  static Future<void> openDuplicates(BuildContext context) =>
      _open(context, _View.duplicates);

  static Future<void> _open(BuildContext context, _View view) => Navigator.of(
    context,
  ).push<void>(MaterialPageRoute(builder: (_) => _StoragePage(view: view)));
}

class StorageDashboard extends StatefulWidget {
  const StorageDashboard({super.key, required this.active});
  final bool active;

  @override
  State<StorageDashboard> createState() => _StorageDashboardState();
}

class _StorageDashboardState extends State<StorageDashboard>
    with WidgetsBindingObserver {
  _Row? _data;
  bool _failed = false;
  int _request = 0;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    if (widget.active) unawaited(_load());
  }

  @override
  void didUpdateWidget(StorageDashboard oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.active && !oldWidget.active) unawaited(_load());
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed && widget.active) unawaited(_load());
  }

  Future<void> _load() async {
    final request = ++_request;
    try {
      final data = await _channel.invokeMapMethod<Object?, Object?>('stats');
      if (mounted && request == _request) {
        setState(() {
          _data = data;
          _failed = data == null;
        });
      }
    } on Exception {
      if (mounted && request == _request) {
        setState(() {
          _failed = true;
          _data = null;
        });
      }
    }
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final colors = theme.colorScheme;
    final data = _data;
    final accent = colors.onSurface;
    final otherColor = colors.primary;
    final videoColor = colors.outline;
    final total = data?['total'] as int? ?? 0;
    final available = data?['available'] as int? ?? 0;
    final used = (total - available).clamp(0, total).toInt();
    final photos = data?['photos'] as int? ?? 0;
    final videos = data?['videos'] as int? ?? 0;
    final other = used - photos - videos;
    final reliable = other >= 0;
    final segments = <(int, Color)>[
      if (reliable) ...[
        (photos, accent),
        (videos, videoColor),
        (other, otherColor),
      ] else
        (used, accent),
      (
        available,
        Color.alphaBlend(
          colors.onSurface.withValues(alpha: .13),
          colors.surfaceContainerHigh,
        ),
      ),
    ];
    Widget label(Color color, String value) => Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        DecoratedBox(
          decoration: BoxDecoration(color: color, shape: BoxShape.circle),
          child: const SizedBox.square(dimension: 7),
        ),
        const SizedBox(width: 5),
        Flexible(child: Text(value, style: theme.textTheme.bodySmall)),
      ],
    );
    return Container(
      margin: const EdgeInsets.symmetric(
        horizontal: NuviaTokens.gutter,
        vertical: 4,
      ),
      padding: const EdgeInsets.symmetric(vertical: 13),
      decoration: BoxDecoration(
        border: Border.symmetric(
          horizontal: BorderSide(color: colors.outlineVariant),
        ),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(context.l10n.deviceStorage, style: theme.textTheme.titleMedium),
          const SizedBox(height: 9),
          if (data != null && total > 0) ...[
            Semantics(
              label: context.l10n.storageAvailable(
                storageBytes(context, available),
              ),
              child: ClipRRect(
                borderRadius: BorderRadius.circular(3),
                child: SizedBox(
                  height: 9,
                  child: Row(
                    children: [
                      for (final segment in segments)
                        if (segment.$1 > 0)
                          Expanded(
                            flex: (segment.$1 / total * 10000).ceil(),
                            child: ColoredBox(
                              color: segment.$2,
                              child: const SizedBox.expand(),
                            ),
                          ),
                    ],
                  ),
                ),
              ),
            ),
            const SizedBox(height: 10),
            Wrap(
              spacing: 12,
              runSpacing: 5,
              children: [
                label(
                  accent,
                  context.l10n.storagePhotoSize(storageBytes(context, photos)),
                ),
                label(
                  videoColor,
                  context.l10n.storageVideoSize(storageBytes(context, videos)),
                ),
                if (reliable)
                  label(
                    otherColor,
                    context.l10n.storageOtherSize(storageBytes(context, other)),
                  ),
              ],
            ),
            const SizedBox(height: 6),
            Text(
              context.l10n.storageUsage(
                storageBytes(context, used),
                storageBytes(context, total),
                storageBytes(context, available),
              ),
              style: theme.textTheme.bodySmall,
            ),
          ] else if (_failed)
            TextButton.icon(
              onPressed: _load,
              icon: const Icon(Icons.refresh),
              label: Text(context.l10n.retryStorageOverview),
            )
          else
            Text(context.l10n.readingInternalStorage),
          const SizedBox(height: 12),
          OutlinedButton.icon(
            onPressed: () async {
              await StorageTools._open(context, _View.tools);
              if (mounted && widget.active) await _load();
            },
            icon: const Icon(Icons.inventory_2_outlined, size: 18),
            label: Text(context.l10n.freeUpSpace),
            style: OutlinedButton.styleFrom(
              minimumSize: const Size(48, 48),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(NuviaTokens.mediaRadius),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _StoragePage extends StatefulWidget {
  const _StoragePage({required this.view});
  final _View view;
  @override
  State<_StoragePage> createState() => _StoragePageState();
}

class _StoragePageState extends State<_StoragePage>
    with WidgetsBindingObserver {
  final _rows = <_Row>[];
  final _groups = <List<_Row>>[];
  final _selected = <String>{};
  bool _busy = false;
  String? _mediaProgress;
  bool _choosing = false;
  bool _openingBinItem = false;
  bool _loading = false;
  bool _more = false;
  bool _bin = false;
  bool _scanned = false;
  bool _similar = false;
  bool _duplicateMore = false;
  bool _paging = false;
  bool _refreshDuplicatesOnResume = false;
  int _duplicateOffset = 0;
  int _duplicateCount = 0;
  int _duplicateBytes = 0;
  bool _scanning = false;
  int _progress = 0;
  int _skipped = 0;
  int _request = 0;
  int _offset = 0;
  _Row? _cache;
  String? _error;
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    unawaited(_load());
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _timer?.cancel();
    if (widget.view == _View.duplicates) unawaited(_cancel());
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.paused) {
      _request++;
      setState(() {
        _selected.clear();
        _choosing = false;
        _rows.clear();
        _groups.clear();
        _scanned = false;
        _more = false;
      });
      if (_scanning) unawaited(_cancel());
    } else if (state == AppLifecycleState.resumed && !_busy) {
      if (_refreshDuplicatesOnResume) {
        _refreshDuplicatesOnResume = false;
        unawaited(_scan(confirm: false));
      } else {
        unawaited(_load());
      }
    }
  }

  Future<void> _load({bool next = false}) async {
    final request = ++_request;
    setState(() {
      _error = null;
      _loading = true;
      if (!next) {
        _rows.clear();
        _selected.clear();
        _choosing = false;
        _offset = 0;
      }
    });
    try {
      final bin = await _channel.invokeMethod<bool>('binSupported') ?? false;
      _Row? cache;
      List<Object?>? result;
      if (widget.view == _View.tools) {
        cache = await _channel.invokeMapMethod<Object?, Object?>('cache');
      }
      if (widget.view == _View.large || (widget.view == _View.bin && bin)) {
        result = await _channel.invokeListMethod<Object?>('list', {
          'bin': widget.view == _View.bin,
          'offset': _offset,
        });
      }
      if (mounted && request == _request) {
        setState(() {
          _bin = bin;
          _cache = cache;
          final known = _rows.map((r) => r['uri']).toSet();
          if (result != null) {
            _rows.addAll(
              result.whereType<_Row>().where((r) => known.add(r['uri'])),
            );
            _offset += result.length;
          }
          _more = result?.length == 80;
        });
      }
    } on Exception {
      if (mounted && request == _request) {
        setState(
          () =>
              _error = context.l10n.storageIsUnavailableCheckMediaAccessAndTry,
        );
      }
    } finally {
      if (mounted && request == _request) setState(() => _loading = false);
    }
  }

  Future<void> _cancel() async {
    try {
      await _channel.invokeMethod<void>('cancel');
    } on Exception {
      /* The activity may have closed. */
    }
  }

  Future<void> _scan({bool confirm = true}) async {
    if (_busy) return;
    final proceed =
        _similar ||
        !confirm ||
        await _confirm(
          context,
          context.l10n.compareOriginalFiles,
          context.l10n.nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen,
          context.l10n.scanFiles,
        );
    if (!mounted || !proceed) return;
    setState(() {
      _busy = true;
      _error = null;
      _groups.clear();
      _selected.clear();
      _scanned = false;
      _progress = 0;
    });
    try {
      if (!_similar &&
          await _channel.invokeMethod<bool>('originalAccess') != true) {
        if (mounted) {
          setState(
            () => _error = context.l10n.originalFileAccessIsRequiredForAnExact,
          );
        }
        return;
      }
      if (!mounted) return;
      setState(() => _scanning = true);
      _timer = Timer.periodic(const Duration(milliseconds: 700), (_) async {
        try {
          final progress = await _channel.invokeMethod<int>('progress');
          if (mounted && _scanning && progress != null) {
            setState(() => _progress = progress);
          }
        } on Exception {
          /* Cancellation and backgrounding can overlap a progress update. */
        }
      });
      final request = _request;
      final result = await _channel.invokeMapMethod<Object?, Object?>('scan', {
        if (_similar) 'similar': true,
      });
      if (mounted && request == _request && result != null) {
        setState(() {
          _appendMatches(result);
          _scanned = true;
        });
      }
    } on PlatformException catch (e) {
      if (mounted) {
        setState(
          () =>
              _error =
                  e.code == 'cancelled'
                      ? context.l10n.scanCancelled
                      : context.l10n.couldNotCompareTheseFilesCheckMediaAccess,
        );
      }
    } finally {
      _timer?.cancel();
      if (mounted) {
        setState(() {
          _scanning = false;
          _busy = false;
          _loading = false;
        });
      }
    }
  }

  Future<void> _cacheClear() async {
    if (!await _confirm(
          context,
          context.l10n.clearRemovableCache,
          context.l10n.clearsExpiredTemporaryFilesAndDecodedThumbnailCache,
          context.l10n.clearCache,
        ) ||
        !mounted) {
      return;
    }
    setState(() => _busy = true);
    try {
      final freed = await _channel.invokeMethod<int>('clearCache') ?? 0;
      if (mounted) {
        _message(
          context,
          context.l10n.cacheCleared(storageBytes(context, freed)),
        );
      }
    } on Exception {
      if (mounted) _message(context, context.l10n.couldNotClearTheCache);
    } finally {
      if (mounted) {
        setState(() => _busy = false);
        await _load();
      }
    }
  }

  void _appendMatches(Map<Object?, Object?> page) {
    final byKeeper = {for (final group in _groups) group.first['uri']: group};
    for (final entry in page['groups'] as List) {
      final group = (entry as List).cast<_Row>();
      final existing = byKeeper[group.first['uri']];
      if (existing == null) {
        _groups.add(group.toList());
      } else {
        existing.addAll(group.skip(1));
      }
    }
    _duplicateOffset = page['next'] as int;
    _duplicateMore = page['more'] == true;
    _duplicateCount = page['copies'] as int;
    _duplicateBytes = page['bytes'] as int;
    _skipped = page['skipped'] as int;
  }

  Future<void> _nextMatches() async {
    if (_paging || _busy) return;
    final request = _request;
    setState(() => _paging = true);
    try {
      final page = await _channel.invokeMapMethod<Object?, Object?>(
        'duplicatePage',
        {'after': _duplicateOffset},
      );
      if (mounted && request == _request && page != null) {
        setState(() => _appendMatches(page));
      }
    } on PlatformException {
      if (mounted && request == _request) {
        _message(
          context,
          context.l10n.couldNotCompareTheseFilesCheckMediaAccess,
        );
      }
    } finally {
      if (mounted) setState(() => _paging = false);
    }
  }

  Iterable<_Row> get _items =>
      widget.view == _View.duplicates
          ? _groups.expand((group) => group.skip(1))
          : _rows;

  Future<void> _act(String action, {BuildContext? anchor}) async {
    if (_busy) return;
    final request = _request;
    final empty = action == 'empty';
    final change = switch (action) {
      'delete' || 'empty' => PublicMediaChange.delete,
      'restore' => PublicMediaChange.restore,
      _ => PublicMediaChange.trash,
    };
    final items =
        _items.where((row) => _selected.contains(row['uri'])).toList();
    if (!empty && items.isEmpty) return;
    final source = anchor ?? context;
    if (change != PublicMediaChange.restore) {
      final expires =
          items.length == 1 ? items.single['expires'] as int? : null;
      final expiry =
          expires == null || expires <= 0
              ? null
              : MaterialLocalizations.of(source).formatMediumDate(
                DateTime.fromMillisecondsSinceEpoch(expires * 1000),
              );
      final confirmed = await confirmPublicMedia(
        source,
        change: change,
        count: items.length,
        emptyBin: empty,
        expiry: expiry == null ? null : context.l10n.expiresOn(expiry),
        previews: [
          for (final row in items.take(4))
            mediaConfirmationTile(
              MediaThumbnail.storage(item: _mediaItem(row), edge: 128),
              video: row['video'] == true,
            ),
        ],
      );
      if (!confirmed || !mounted || request != _request) return;
    }
    setState(() => _busy = true);
    final progress = Timer(const Duration(milliseconds: 420), () {
      if (mounted &&
          _busy &&
          request == _request &&
          WidgetsBinding.instance.lifecycleState == AppLifecycleState.resumed) {
        setState(() => _mediaProgress = mediaChangeProgress(context, change));
      }
    });
    var changed = false;
    var refresh = false;
    try {
      changed =
          await _channel.invokeMethod<bool>('act', {
            'action': action,
            if (_similar) 'similar': true,
            'items': items,
          }) ==
          true;
      if (mounted) {
        _message(
          context,
          changed
              ? mediaChangeCompleted(context, change)
              : context.l10n.noChangesMade,
        );
      }
    } on PlatformException catch (error) {
      refresh = error.code == 'incomplete' || error.code == 'changed';
      if (mounted) {
        _message(
          context,
          action == 'duplicates' && refresh
              ? context.l10n.couldNotCompareTheseFilesCheckMediaAccess
              : mediaChangeError(context, change),
        );
      }
    } on Exception {
      if (mounted) _message(context, mediaChangeError(context, change));
    } finally {
      progress.cancel();
      if (mounted) {
        setState(() {
          _busy = false;
          _mediaProgress = null;
          if (changed || (action == 'duplicates' && refresh)) {
            _selected.clear();
            _groups.clear();
            _scanned = false;
          }
        });
        if (action == 'duplicates' && changed && !_similar) {
          if (WidgetsBinding.instance.lifecycleState ==
              AppLifecycleState.resumed) {
            await _scan(confirm: false);
          } else {
            _refreshDuplicatesOnResume = true;
          }
        } else if (changed ||
            refresh ||
            (request != _request &&
                WidgetsBinding.instance.lifecycleState ==
                    AppLifecycleState.resumed)) {
          await _load();
        }
      }
    }
  }

  MediaItem _mediaItem(_Row row) {
    final uri = row['uri'] as String;
    return MediaItem.fromMap({
      ...row,
      'id': int.tryParse(Uri.parse(uri).pathSegments.lastOrNull ?? '') ?? 0,
      'video': row['video'] == true,
    });
  }

  Widget _file(_Row row, {bool keep = false, _Row? reference}) {
    final uri = row['uri'] as String;
    final size = storageBytes(context, row['size'] as int);
    final expiry = row['expires'] as int?;
    final path = '${row['volume']} / ${row['folder']}';
    final date =
        expiry == null || expiry <= 0
            ? null
            : DateTime.fromMillisecondsSinceEpoch(expiry * 1000);
    final duration = Duration(milliseconds: row['duration'] as int? ?? 0);
    final width = row['width'] as int?;
    final height = row['height'] as int?;
    final duplicate = widget.view == _View.duplicates;
    final subtitle = [
      size,
      if (duplicate && width != null && height != null) '$width × $height',
      if (duplicate && duration > Duration.zero)
        '${duration.inMinutes}:${(duration.inSeconds % 60).toString().padLeft(2, '0')}',
      if (keep)
        _similar ? context.l10n.referencePhoto : context.l10n.keepOriginal,
      if (date != null)
        context.l10n.expiresOn(
          MaterialLocalizations.of(context).formatCompactDate(date),
        ),
      if (!duplicate || (row['folder'] as String? ?? '').isNotEmpty)
        duplicate ? (row['folder'] as String) : path,
    ].join(' · ');
    final title = Text(
      row['name'] as String,
      maxLines: 2,
      overflow: TextOverflow.ellipsis,
    );
    final thumbnail =
        duplicate
            ? SizedBox.square(
              dimension: 52,
              child: ClipRRect(
                borderRadius: BorderRadius.circular(8),
                child: InkWell(
                  onTap:
                      () => showDialog<void>(
                        context: context,
                        builder:
                            (context) => AlertDialog(
                              title: title,
                              scrollable: true,
                              content: SizedBox(
                                width: 680,
                                child: Wrap(
                                  alignment: WrapAlignment.center,
                                  spacing: 12,
                                  runSpacing: 12,
                                  children: [
                                    for (final photo in [
                                      if (reference != null) reference,
                                      row,
                                    ])
                                      SizedBox(
                                        width: reference == null ? 460 : 316,
                                        child: Column(
                                          mainAxisSize: MainAxisSize.min,
                                          children: [
                                            AspectRatio(
                                              aspectRatio: 1,
                                              child: InteractiveViewer(
                                                maxScale: 4,
                                                child: MediaThumbnail.storage(
                                                  item: _mediaItem(photo),
                                                  edge: 512,
                                                  fit: BoxFit.contain,
                                                ),
                                              ),
                                            ),
                                            Text(
                                              identical(photo, reference)
                                                  ? context.l10n.referencePhoto
                                                  : photo['name'] as String,
                                              maxLines: 2,
                                              overflow: TextOverflow.ellipsis,
                                            ),
                                            Text(
                                              storageBytes(
                                                context,
                                                photo['size'] as int,
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                  ],
                                ),
                              ),
                              actions: [
                                TextButton(
                                  onPressed: () => Navigator.pop(context),
                                  child: Text(context.l10n.close),
                                ),
                              ],
                            ),
                      ),
                  child: MediaThumbnail.storage(
                    item: _mediaItem(row),
                    edge: 112,
                  ),
                ),
              ),
            )
            : null;
    if (keep || !_bin) {
      return ListTile(
        leading:
            thumbnail ??
            Icon(keep ? Icons.verified_outlined : Icons.photo_outlined),
        title: title,
        subtitle: Text(subtitle),
      );
    }
    return CheckboxListTile(
      secondary: thumbnail,
      title: title,
      subtitle: Text(subtitle),
      value: _selected.contains(uri),
      onChanged:
          _busy
              ? null
              : (value) {
                setState(() {
                  if (value == true && _selected.length < 2000) {
                    _selected.add(uri);
                  } else {
                    _selected.remove(uri);
                  }
                });
              },
    );
  }

  void _toggleBin(_Row row) {
    if (_busy) return;
    final uri = row['uri'] as String;
    setState(() {
      _choosing = true;
      if (!_selected.remove(uri) && _selected.length < 2000) _selected.add(uri);
    });
  }

  void _closeBinSelection() => setState(() {
    _choosing = false;
    _selected.clear();
  });

  Future<void> _selectBin() async {
    final request = ++_request;
    setState(() => _busy = true);
    try {
      final result = await _channel.invokeListMethod<Object?>('binSelection');
      if (!mounted || request != _request) return;
      final items = result?.whereType<_Row>().toList() ?? const <_Row>[];
      if (items.length > 2000) {
        _message(context, context.l10n.selectUpTo2000ItemsAtA);
        return;
      }
      setState(() {
        _rows
          ..clear()
          ..addAll(items);
        _selected
          ..clear()
          ..addAll(items.map((row) => row['uri'] as String));
        _more = false;
        _choosing = items.isNotEmpty;
      });
    } on Exception {
      if (mounted && request == _request) {
        _message(context, context.l10n.couldNotSelectTheRecycleBinTryAgain);
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _openBinItem(BuildContext tile, _Row row) async {
    if (_busy || _openingBinItem) return;
    final index = _rows.indexOf(row);
    if (index < 0) return;
    final start = index > 39 ? index - 39 : 0;
    final origin = viewerOrigin(
      tile,
      cornerRadius: 12,
      reducedMotion: NuviaMotion.reduced(tile, false),
    );
    _openingBinItem = true;
    try {
      await _channel.invokeMethod<void>('openBinItem', {
        'item': row,
        if (origin != null) 'viewerOrigin': origin,
        'window': _rows.skip(start).take(80).toList(),
      });
    } on Exception {
      if (mounted) {
        _message(context, context.l10n.thisItemIsUnavailableItMayHaveExpired);
      }
    } finally {
      _openingBinItem = false;
    }
  }

  String _retention(int? seconds) {
    if (seconds == null || seconds <= 0) return context.l10n.expiryUnavailable;
    final expiry = DateTime.fromMillisecondsSinceEpoch(seconds * 1000);
    final days =
        (expiry.difference(DateTime.now()).inSeconds / Duration.secondsPerDay)
            .ceil();
    return days <= 0
        ? context.l10n.expiringToday
        : context.l10n.daysUntilExpiry(days);
  }

  Widget _binTile(_Row row) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    final uri = row['uri'] as String;
    final item = _mediaItem(row);
    final selected = _selected.contains(uri);
    final expiry = _retention(row['expires'] as int?);
    final duration = Duration(milliseconds: item.duration ?? 0);
    final durationLabel =
        '${duration.inMinutes}:${(duration.inSeconds % 60).toString().padLeft(2, '0')}';
    return Semantics(
      label: context.l10n.mediaExpiryLabel(
        context.isolateRtlValue(item.name),
        expiry,
      ),
      selected: _choosing ? selected : null,
      button: true,
      child: ClipRRect(
        borderRadius: BorderRadius.circular(12),
        child: Stack(
          fit: StackFit.expand,
          children: [
            MediaThumbnail.storage(item: item, edge: 192),
            if (item.video)
              PositionedDirectional(
                top: 6,
                start: 6,
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    color: Colors.black87,
                    borderRadius: BorderRadius.circular(8),
                  ),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 6,
                      vertical: 3,
                    ),
                    child:
                        duration == Duration.zero
                            ? const Icon(
                              Icons.videocam_outlined,
                              size: 14,
                              color: Colors.white,
                            )
                            : Text(
                              durationLabel,
                              style: theme.textTheme.labelSmall?.copyWith(
                                color: Colors.white,
                              ),
                            ),
                  ),
                ),
              ),
            if (selected)
              DecoratedBox(
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(12),
                  border: Border.all(color: scheme.primary, width: 2),
                ),
              ),
            if (_choosing)
              PositionedDirectional(
                top: 6,
                end: 6,
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: selected ? scheme.primary : Colors.black54,
                    border: Border.all(
                      color: selected ? scheme.primary : Colors.white70,
                    ),
                  ),
                  child: SizedBox.square(
                    dimension: 23,
                    child:
                        selected
                            ? Icon(
                              Icons.check,
                              color: scheme.onPrimary,
                              size: 16,
                            )
                            : null,
                  ),
                ),
              ),
            Material(
              color: Colors.transparent,
              child: Builder(
                builder:
                    (tile) => InkWell(
                      onTap:
                          _busy
                              ? null
                              : () {
                                if (_choosing) {
                                  _toggleBin(row);
                                } else {
                                  unawaited(_openBinItem(tile, row));
                                }
                              },
                      onLongPress: _busy ? null : () => _toggleBin(row),
                    ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _recycleBin(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    final groups = <int?, List<_Row>>{};
    for (final row in _rows) {
      final expiry = row['expires'] as int?;
      final date =
          expiry == null || expiry <= 0
              ? null
              : DateUtils.dateOnly(
                DateTime.fromMillisecondsSinceEpoch(expiry * 1000),
              ).millisecondsSinceEpoch;
      (groups[date] ??= []).add(row);
    }
    return PopScope<void>(
      canPop: !_choosing,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop && _choosing && !_busy) _closeBinSelection();
      },
      child: Scaffold(
        appBar: AppBar(
          title: Text(
            _mediaProgress ??
                (_choosing
                    ? context.l10n.selectionCount(_selected.length)
                    : context.l10n.recycleBin),
          ),
          leading:
              _choosing
                  ? IconButton(
                    tooltip: context.l10n.cancelSelection,
                    onPressed: _busy ? null : _closeBinSelection,
                    icon: const Icon(Icons.close),
                  )
                  : null,
          actions: [
            if (_choosing)
              TextButton(
                onPressed: _busy || _loading ? null : _selectBin,
                child: Text(context.l10n.selectAll),
              )
            else if (_rows.isNotEmpty)
              PopupMenuButton<String>(
                tooltip: context.l10n.manageRecycleBin,
                enabled: !_busy && !_loading,
                onSelected: (choice) {
                  if (choice == 'select') {
                    setState(() => _choosing = true);
                  } else {
                    unawaited(_act('empty'));
                  }
                },
                itemBuilder:
                    (_) => [
                      PopupMenuItem(
                        value: 'select',
                        child: Text(context.l10n.selectItems),
                      ),
                      PopupMenuItem(
                        value: 'empty',
                        child: Text(context.l10n.emptyRecycleBin),
                      ),
                    ],
              ),
          ],
        ),
        body: SafeArea(
          top: false,
          child:
              _rows.isEmpty && !_loading
                  ? Center(
                    child: SingleChildScrollView(
                      padding: const EdgeInsets.all(28),
                      child: Column(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Icon(
                            Icons.delete_outline,
                            size: 40,
                            color: scheme.primary,
                          ),
                          const SizedBox(height: 16),
                          Text(
                            _error != null
                                ? context.l10n.recycleBinUnavailable
                                : !_bin
                                ? context.l10n.recycleBinRequiresAndroid11
                                : context.l10n.nothingToRestore,
                            style: theme.textTheme.titleLarge,
                            textAlign: TextAlign.center,
                          ),
                          const SizedBox(height: 8),
                          Text(
                            _error ??
                                (_bin
                                    ? context
                                        .l10n
                                        .photosAndVideosMovedHereCanBeRestored
                                    : context
                                        .l10n
                                        .thisDeviceCannotShowAndroidSRecycleBin),
                            style: theme.textTheme.bodyMedium?.copyWith(
                              color: scheme.onSurfaceVariant,
                            ),
                            textAlign: TextAlign.center,
                          ),
                          if (_error != null)
                            TextButton(
                              onPressed: _load,
                              child: Text(context.l10n.retry),
                            ),
                        ],
                      ),
                    ),
                  )
                  : CustomScrollView(
                    slivers: [
                      if (_rows.isNotEmpty)
                        SliverPadding(
                          padding: const EdgeInsets.fromLTRB(16, 4, 16, 12),
                          sliver: SliverToBoxAdapter(
                            child: Text(
                              context
                                  .l10n
                                  .showsMediaAndroidMakesAvailableToNuviaAndroid,
                              style: theme.textTheme.bodySmall?.copyWith(
                                color: scheme.onSurfaceVariant,
                              ),
                            ),
                          ),
                        ),
                      for (final entry in groups.entries) ...[
                        SliverPadding(
                          padding: const EdgeInsets.fromLTRB(16, 12, 16, 7),
                          sliver: SliverToBoxAdapter(
                            child: Text(
                              entry.key == null
                                  ? context.l10n.expiryUnavailable
                                  : context.l10n.expiresOn(
                                    MaterialLocalizations.of(
                                      context,
                                    ).formatShortDate(
                                      DateTime.fromMillisecondsSinceEpoch(
                                        entry.key!,
                                      ),
                                    ),
                                  ),
                              style: theme.textTheme.titleSmall,
                            ),
                          ),
                        ),
                        SliverPadding(
                          padding: const EdgeInsets.symmetric(horizontal: 12),
                          sliver: SliverGrid.builder(
                            gridDelegate:
                                const SliverGridDelegateWithMaxCrossAxisExtent(
                                  maxCrossAxisExtent: 126,
                                  crossAxisSpacing: 4,
                                  mainAxisSpacing: 4,
                                ),
                            itemCount: entry.value.length,
                            itemBuilder:
                                (_, index) => _binTile(entry.value[index]),
                          ),
                        ),
                      ],
                      if (_loading || _more)
                        SliverToBoxAdapter(
                          child: Center(
                            child:
                                _loading
                                    ? const Padding(
                                      padding: EdgeInsets.all(20),
                                      child: CircularProgressIndicator(),
                                    )
                                    : TextButton(
                                      onPressed:
                                          _busy
                                              ? null
                                              : () => _load(next: true),
                                      child: Text(context.l10n.loadMore),
                                    ),
                          ),
                        ),
                    ],
                  ),
        ),
        bottomNavigationBar:
            _selected.isEmpty
                ? null
                : SafeArea(
                  top: false,
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(16, 10, 16, 12),
                    child: Material(
                      color: scheme.surfaceContainerHigh,
                      borderRadius: BorderRadius.circular(
                        NuviaTokens.controlRadius,
                      ),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 8,
                          vertical: 7,
                        ),
                        child: OverflowBar(
                          alignment: MainAxisAlignment.end,
                          spacing: 10,
                          overflowSpacing: 8,
                          children: [
                            Builder(
                              builder:
                                  (anchor) => SelectionActionButton(
                                    label: anchor.l10n.deletePermanently,
                                    icon: Icons.delete_forever_outlined,
                                    destructive: true,
                                    onPressed:
                                        _busy
                                            ? null
                                            : () =>
                                                _act('delete', anchor: anchor),
                                  ),
                            ),
                            FilledButton.icon(
                              style: FilledButton.styleFrom(
                                minimumSize: const Size(0, NuviaTokens.touch),
                              ),
                              onPressed: _busy ? null : () => _act('restore'),
                              icon: const Icon(Icons.restore, size: 22),
                              label: Text(context.l10n.restore),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (widget.view == _View.bin) return _recycleBin(context);
    final title = switch (widget.view) {
      _View.tools => context.l10n.freeUpSpace,
      _View.large => context.l10n.largeFiles,
      _View.bin => context.l10n.recycleBin,
      _View.duplicates => context.l10n.duplicateFinder,
    };
    final cache = _cache;
    final disk = cache?['disk'] as int? ?? 0;
    final memory = cache?['memory'] as int? ?? 0;
    final tiles = <Widget>[];
    if (_error != null) {
      tiles.add(
        ListTile(
          title: Text(_error!),
          trailing: IconButton(
            tooltip: context.l10n.refresh,
            onPressed: _busy ? null : () => _load(),
            icon: const Icon(Icons.refresh),
          ),
        ),
      );
    }
    if (_loading || (_busy && !_scanning)) {
      tiles.add(const LinearProgressIndicator());
    }
    switch (widget.view) {
      case _View.tools:
        tiles.addAll([
          ListTile(
            leading: const Icon(Icons.photo_size_select_large_outlined),
            title: Text(context.l10n.largePhotosAndVideos),
            subtitle: Text(context.l10n.reviewFilesOf10MiBOrMore),
            onTap: () => StorageTools._open(context, _View.large),
          ),
          ListTile(
            leading: const Icon(Icons.file_copy_outlined),
            title: Text(context.l10n.duplicateFinder),
            subtitle: Text(context.l10n.compareOriginalFilesOnDemand),
            onTap: () => StorageTools.openDuplicates(context),
          ),
          ListTile(
            leading: const Icon(Icons.delete_outline),
            title: Text(context.l10n.recycleBin),
            subtitle: Text(context.l10n.reviewMediaHeldByAndroid),
            onTap: () => StorageTools.openBin(context),
          ),
          ListTile(
            leading: const Icon(Icons.cleaning_services_outlined),
            title: Text(context.l10n.clearApplicationCache),
            subtitle: Text(
              cache == null
                  ? context.l10n.checkingRemovableCache
                  : context.l10n.cacheBreakdown(
                    storageBytes(context, disk),
                    storageBytes(context, memory),
                  ),
            ),
            onTap:
                cache == null || _busy || (disk == 0 && memory == 0)
                    ? null
                    : _cacheClear,
          ),
        ]);
      case _View.duplicates:
        tiles.add(
          Wrap(
            alignment: WrapAlignment.center,
            spacing: 8,
            children: [
              for (final similar in [false, true])
                ChoiceChip(
                  label: Text(
                    similar
                        ? context.l10n.similarPhotos
                        : context.l10n.exactMatches,
                  ),
                  selected: _similar == similar,
                  onSelected:
                      _busy || _paging || _similar == similar
                          ? null
                          : (_) {
                            unawaited(_cancel());
                            setState(() {
                              _request++;
                              _similar = similar;
                              _groups.clear();
                              _selected.clear();
                              _error = null;
                              _scanned = false;
                            });
                          },
                ),
            ],
          ),
        );
        tiles.add(
          ListTile(
            title: Text(
              _similar ? context.l10n.similarPhotos : context.l10n.exactMatches,
            ),
            subtitle: Text(
              _scanning
                  ? context.l10n.scanMediaProgress(_progress)
                  : _similar
                  ? context.l10n.similarReview
                  : context
                      .l10n
                      .compareAccessiblePublicPhotosAndVideosOneOriginal,
            ),
          ),
        );
        if (!_busy && !_scanned) {
          tiles.add(
            TextButton.icon(
              onPressed: _scan,
              icon: const Icon(Icons.search),
              label: Text(
                _similar ? context.l10n.scanFiles : context.l10n.findDuplicates,
              ),
            ),
          );
        }
        if (_scanning) {
          tiles.add(const LinearProgressIndicator());
          tiles.add(
            TextButton(
              onPressed: _cancel,
              child: Text(context.l10n.cancelScan),
            ),
          );
        }
        if (_scanned) {
          tiles.add(
            ListTile(
              title: Text(
                _duplicateCount == 0
                    ? (_similar
                        ? context.l10n.noSimilarPhotos
                        : context.l10n.noExactDuplicatesFound)
                    : _similar
                    ? storageBytes(context, _duplicateBytes)
                    : context.l10n.verifiedCopiesSize(
                      storageBytes(context, _duplicateBytes),
                    ),
              ),
              subtitle: Text(
                [
                  if (_skipped > 0) context.l10n.scanUnreadable(_skipped),
                  if (!_bin) context.l10n.recycleBinRequiresAndroid11OrLater,
                  if (_duplicateCount > 0)
                    context.l10n.reclaimableAfterPermanentRemoval,
                ].join(' '),
              ),
            ),
          );
          for (var i = 0; i < _groups.length; i++) {
            final group = _groups[i];
            tiles.add(
              ExpansionTile(
                key: PageStorageKey(group.first['uri']),
                title: Text(
                  _similar
                      ? '${context.l10n.similarPhotos} · ${i + 1}'
                      : context.l10n.duplicateMatch(i + 1),
                ),
                subtitle: Text(
                  storageBytes(context, group.first['size'] as int),
                ),
                children: [
                  _file(group.first, keep: true),
                  for (final row in group.skip(1))
                    _file(row, reference: _similar ? group.first : null),
                ],
              ),
            );
          }
          if (_duplicateMore) {
            tiles.add(
              TextButton(
                onPressed: _paging || _busy ? null : _nextMatches,
                child: Text(context.l10n.loadMore),
              ),
            );
          }
        }
      case _View.bin:
        break;
      case _View.large:
        tiles.add(
          ListTile(
            title: Text(context.l10n.largestFilesFirst),
            subtitle: Text(
              _bin
                  ? context.l10n.selectItemsToMoveToTheRecycleBin
                  : context.l10n.recycleBinRequiresAndroid11OrLater,
            ),
          ),
        );
        if (_rows.isEmpty && !_loading && _error == null) {
          tiles.add(ListTile(title: Text(context.l10n.noAccessibleFilesHere)));
        }
    }
    return Scaffold(
      appBar: AppBar(title: Text(title)),
      body: SafeArea(
        top: false,
        child: Column(
          children: [
            Expanded(
              child: ListView.builder(
                itemCount: tiles.length + _rows.length + (_more ? 1 : 0),
                itemBuilder: (context, i) {
                  if (i < tiles.length) return tiles[i];
                  if (i < tiles.length + _rows.length) {
                    return _file(_rows[i - tiles.length]);
                  }
                  return TextButton(
                    onPressed:
                        _loading || _busy ? null : () => _load(next: true),
                    child: Text(context.l10n.loadMore),
                  );
                },
              ),
            ),
            if (_selected.isNotEmpty)
              Padding(
                padding: const EdgeInsets.all(8),
                child: Wrap(
                  spacing: 8,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  children: [
                    Text(
                      context.l10n.selectionCount(_selected.length),
                      style: Theme.of(context).textTheme.titleMedium,
                    ),
                    FilledButton(
                      onPressed:
                          _busy
                              ? null
                              : () => _act(
                                widget.view == _View.duplicates
                                    ? 'duplicates'
                                    : 'trash',
                              ),
                      child: Text(context.l10n.moveToRecycleBin),
                    ),
                  ],
                ),
              ),
          ],
        ),
      ),
    );
  }
}
