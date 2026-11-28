import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';

const _channel = MethodChannel('com.aylinlabs.nuvia/storage');
typedef _Row = Map<Object?, Object?>;

String storageBytes(int bytes) {
  if (bytes < 1000) return '$bytes B';
  var amount = bytes.toDouble();
  for (final unit in ['KB', 'MB', 'GB', 'TB', 'PB']) {
    amount /= 1000;
    if (amount < 1000 || unit == 'PB') {
      return '${amount.toStringAsFixed(amount < 10 ? 1 : 0)} $unit';
    }
  }
  return '$bytes B';
}

Future<bool> _confirm(
  BuildContext context,
  String title,
  String body,
  String action,
) async =>
    await showDialog<bool>(
      context: context,
      builder:
          (dialog) => AlertDialog(
            title: Text(title),
            content: Text(body),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(dialog, false),
                child: const Text('Cancel'),
              ),
              FilledButton(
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
    final accent = colors.primary;
    final otherColor = Color.lerp(colors.secondary, colors.onSurface, .35)!;
    final videoColor = Color.lerp(colors.primary, colors.surface, .4)!;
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
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        color: Color.alphaBlend(
          accent.withValues(alpha: .11),
          colors.surfaceContainerLow,
        ),
        border: Border.all(
          color: Color.alphaBlend(
            accent.withValues(alpha: .32),
            colors.outlineVariant,
          ),
        ),
        borderRadius: BorderRadius.circular(NuviaTokens.panelRadius),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'DEVICE STORAGE',
            style: theme.textTheme.labelSmall?.copyWith(
              letterSpacing: 1.4,
              color: colors.onSurfaceVariant,
            ),
          ),
          const SizedBox(height: 9),
          if (data != null && total > 0) ...[
            Wrap(
              crossAxisAlignment: WrapCrossAlignment.end,
              spacing: 6,
              children: [
                Text(
                  storageBytes(used),
                  style: theme.textTheme.headlineMedium?.copyWith(
                    fontSize: 32,
                    fontWeight: FontWeight.w800,
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.only(bottom: 3),
                  child: Text('of ${storageBytes(total)} used'),
                ),
              ],
            ),
            const SizedBox(height: 12),
            Semantics(
              label: '${storageBytes(available)} available',
              child: ClipRRect(
                borderRadius: BorderRadius.circular(5),
                child: SizedBox(
                  height: 7,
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
                label(accent, 'Photos ${storageBytes(photos)}'),
                label(videoColor, 'Videos ${storageBytes(videos)}'),
                if (reliable)
                  label(otherColor, 'Other used ${storageBytes(other)}'),
              ],
            ),
            const SizedBox(height: 6),
            Text(
              '${storageBytes(available)} available. Media totals cover files Nuvia can access on internal storage.',
              style: theme.textTheme.bodySmall,
            ),
          ] else if (_failed)
            TextButton.icon(
              onPressed: _load,
              icon: const Icon(Icons.refresh),
              label: const Text('Retry storage overview'),
            )
          else
            const Text('Reading internal storage…'),
          const SizedBox(height: 12),
          SizedBox(
            width: double.infinity,
            child: FilledButton(
              onPressed: () async {
                await StorageTools._open(context, _View.tools);
                if (mounted && widget.active) await _load();
              },
              style: FilledButton.styleFrom(shape: const StadiumBorder()),
              child: const Text('Free up space'),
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
  bool _loading = false;
  bool _more = false;
  bool _bin = false;
  bool _scanned = false;
  bool _limited = false;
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
        _rows.clear();
        _groups.clear();
        _scanned = false;
        _more = false;
      });
      if (_scanning) unawaited(_cancel());
    } else if (state == AppLifecycleState.resumed && !_busy) {
      unawaited(_load());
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
              _error =
                  'Storage is unavailable. Check media access and try again.',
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

  Future<void> _scan() async {
    final proceed = await _confirm(
      context,
      'Compare original files?',
      'Nuvia reads original bytes, including embedded location when present, to verify exact matches. Everything stays on this device.',
      'Scan files',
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
      if (await _channel.invokeMethod<bool>('originalAccess') != true) {
        if (mounted) {
          setState(
            () =>
                _error =
                    'Original-file access is required for an exact comparison.',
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
      final result = await _channel.invokeMapMethod<Object?, Object?>('scan');
      if (mounted && result != null) {
        setState(() {
          final groups = result['groups'] as List;
          _groups.addAll(groups.map((g) => (g as List).cast<_Row>().toList()));
          _skipped = result['skipped'] as int;
          _limited = result['limited'] == true;
          _scanned = true;
        });
      }
    } on PlatformException catch (e) {
      if (mounted) {
        setState(
          () =>
              _error =
                  e.code == 'cancelled'
                      ? 'Scan cancelled.'
                      : 'Could not compare these files. Check media access and try again.',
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
          'Clear removable cache?',
          'Clears expired temporary files and decoded thumbnail cache. Media, backups, preferences and vault data are kept.',
          'Clear cache',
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
          'Cache cleared. ${storageBytes(freed)} freed on disk.',
        );
      }
    } on Exception {
      if (mounted) _message(context, 'Could not clear the cache.');
    } finally {
      if (mounted) {
        setState(() => _busy = false);
        await _load();
      }
    }
  }

  Iterable<_Row> get _items =>
      widget.view == _View.duplicates
          ? _groups.expand((group) => group.skip(1))
          : _rows;

  Future<void> _act(String action) async {
    final empty = action == 'empty';
    final deleting = action == 'delete' || empty;
    final items = _items.where((r) => _selected.contains(r['uri'])).toList();
    final count = items.length;
    final title =
        empty
            ? 'Empty Recycle Bin?'
            : deleting
            ? 'Permanently delete $count?'
            : action == 'restore'
            ? 'Restore $count items?'
            : 'Move $count to Recycle Bin?';
    final body =
        empty
            ? 'Android will ask to permanently delete accessible trashed media, up to 2,000 items per confirmation. This cannot be undone.'
            : deleting
            ? 'These files cannot be recovered after Android confirms deletion.'
            : action == 'restore'
            ? 'Android will return the selected files to your gallery.'
            : 'Android controls retention. Space is reclaimed when the files are permanently removed.';
    if (!await _confirm(
          context,
          title,
          body,
          deleting ? 'Delete permanently' : 'Continue',
        ) ||
        !mounted) {
      return;
    }
    setState(() => _busy = true);
    try {
      final done = await _channel.invokeMethod<bool>('act', {
        'action': action,
        'items': items,
      });
      if (mounted) {
        _message(
          context,
          done == true
              ? 'Android approved the change. Review the refreshed collection.'
              : 'Cancelled.',
        );
      }
    } on Exception {
      if (mounted) {
        _message(
          context,
          'Media changed or access expired. Review the current files.',
        );
      }
    } finally {
      if (mounted) {
        setState(() {
          _busy = false;
          _selected.clear();
          _groups.clear();
          _scanned = false;
        });
        await _load();
      }
    }
  }

  Widget _file(_Row row, {bool keep = false}) {
    final uri = row['uri'] as String;
    final size = storageBytes(row['size'] as int);
    final expiry = row['expires'] as int?;
    final path = '${row['volume']} / ${row['folder']}';
    final date =
        expiry == null || expiry <= 0
            ? null
            : DateTime.fromMillisecondsSinceEpoch(expiry * 1000);
    final subtitle = [
      size,
      if (keep) 'Keep original',
      if (date != null)
        'Expires ${MaterialLocalizations.of(context).formatCompactDate(date)}',
      path,
    ].join(' · ');
    final title = Text(
      row['name'] as String,
      maxLines: 2,
      overflow: TextOverflow.ellipsis,
    );
    if (keep || !_bin) {
      return ListTile(
        leading: Icon(keep ? Icons.verified_outlined : Icons.photo_outlined),
        title: title,
        subtitle: Text(subtitle),
      );
    }
    return CheckboxListTile(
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

  @override
  Widget build(BuildContext context) {
    final title = switch (widget.view) {
      _View.tools => 'Free up space',
      _View.large => 'Large files',
      _View.bin => 'Recycle Bin',
      _View.duplicates => 'Duplicate finder',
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
            tooltip: 'Refresh',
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
            title: const Text('Large photos and videos'),
            subtitle: const Text('Review files of 10 MiB or more'),
            onTap: () => StorageTools._open(context, _View.large),
          ),
          ListTile(
            leading: const Icon(Icons.file_copy_outlined),
            title: const Text('Duplicate finder'),
            subtitle: const Text('Compare original files on demand'),
            onTap: () => StorageTools.openDuplicates(context),
          ),
          ListTile(
            leading: const Icon(Icons.delete_outline),
            title: const Text('Recycle Bin'),
            subtitle: const Text('Review media held by Android'),
            onTap: () => StorageTools.openBin(context),
          ),
          ListTile(
            leading: const Icon(Icons.cleaning_services_outlined),
            title: const Text('Clear application cache'),
            subtitle: Text(
              cache == null
                  ? 'Checking removable cache…'
                  : '${storageBytes(disk)} on disk · ${storageBytes(memory)} in memory',
            ),
            onTap:
                cache == null || _busy || (disk == 0 && memory == 0)
                    ? null
                    : _cacheClear,
          ),
        ]);
      case _View.duplicates:
        tiles.add(
          ListTile(
            title: const Text('Exact matches'),
            subtitle: Text(
              _scanning
                  ? '$_progress media entries checked'
                  : 'Compare accessible public photos and videos. One original per group is always kept.',
            ),
          ),
        );
        if (!_busy && !_scanned) {
          tiles.add(
            TextButton.icon(
              onPressed: _scan,
              icon: const Icon(Icons.search),
              label: const Text('Find duplicates'),
            ),
          );
        }
        if (_scanning) {
          tiles.add(
            TextButton(onPressed: _cancel, child: const Text('Cancel scan')),
          );
        }
        if (_scanned) {
          final duplicates = _items.toList();
          final reclaimable = duplicates.fold<int>(
            0,
            (n, item) => n + (item['size'] as int),
          );
          tiles.add(
            ListTile(
              title: Text(
                duplicates.isEmpty
                    ? 'No exact duplicates found'
                    : '${storageBytes(reclaimable)} in verified copies',
              ),
              subtitle: Text(
                [
                  if (_skipped > 0) '$_skipped candidates could not be read.',
                  if (_limited)
                    'Showing 256 copies. Review these, then scan again.',
                  if (!_bin) 'System trash requires Android 11 or later.',
                  if (duplicates.isNotEmpty)
                    'Reclaimable after permanent removal.',
                ].join(' '),
              ),
            ),
          );
          for (var i = 0; i < _groups.length; i++) {
            final group = _groups[i];
            tiles.add(
              ExpansionTile(
                key: PageStorageKey(group.first['uri']),
                title: Text('Match ${i + 1}'),
                subtitle: Text(
                  '${group.length} files · ${storageBytes(group.first['size'] as int)} each',
                ),
                children: [
                  _file(group.first, keep: true),
                  for (final row in group.skip(1)) _file(row),
                ],
              ),
            );
          }
        }
      case _View.bin:
      case _View.large:
        if (widget.view == _View.bin && !_loading && !_bin) {
          tiles.add(
            const ListTile(
              title: Text('Recycle Bin requires Android 11 or later.'),
            ),
          );
        } else {
          tiles.add(
            ListTile(
              title: Text(
                widget.view == _View.bin
                    ? 'System-managed trash'
                    : 'Largest files first',
              ),
              subtitle: Text(
                widget.view == _View.bin
                    ? 'Android shows only trashed media available to Nuvia. Retention follows the system.'
                    : _bin
                    ? 'Select items to move to the system Recycle Bin.'
                    : 'System trash requires Android 11 or later.',
              ),
            ),
          );
          if (_rows.isEmpty && !_loading && _error == null) {
            tiles.add(const ListTile(title: Text('No accessible files here')));
          }
          if (widget.view == _View.bin && _rows.isNotEmpty) {
            tiles.add(
              TextButton(
                onPressed: _busy ? null : () => _act('empty'),
                child: const Text('Empty Recycle Bin'),
              ),
            );
          }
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
                    child: const Text('Load more'),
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
                    Text('${_selected.length} selected'),
                    if (widget.view == _View.bin) ...[
                      OutlinedButton(
                        onPressed: _busy ? null : () => _act('delete'),
                        child: const Text('Delete permanently'),
                      ),
                      FilledButton(
                        onPressed: _busy ? null : () => _act('restore'),
                        child: const Text('Restore'),
                      ),
                    ] else
                      FilledButton(
                        onPressed:
                            _busy
                                ? null
                                : () => _act(
                                  widget.view == _View.duplicates
                                      ? 'duplicates'
                                      : 'trash',
                                ),
                        child: const Text('Move to bin'),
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
