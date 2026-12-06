import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

enum VaultEntrance {
  folder,
  hidden,
  both;

  bool get showsFolder => this != hidden;
  bool get enablesPull => this != folder;
}

class PrivacyClient {
  const PrivacyClient();

  static const _channel = MethodChannel('com.simplecraft.nuvia/privacy');

  Future<void> backups() => _channel.invokeMethod<void>('vaultBackups');

  Future<void> appLockSettings() =>
      _channel.invokeMethod<void>('appLockSettings');

  Future<VaultEntrance?> entrance() async {
    final mode = await _channel.invokeMethod<String>('entryMode');
    return switch (mode) {
      'folder' => VaultEntrance.folder,
      'hidden' => VaultEntrance.hidden,
      'both' => VaultEntrance.both,
      _ => null,
    };
  }

  Future<void> open({bool settings = false, bool hidden = false}) =>
      _channel.invokeMethod<void>(
        settings
            ? 'privacySettings'
            : hidden
            ? 'openHiddenVault'
            : 'openVault',
      );
}

class VaultEntryController extends ChangeNotifier {
  VaultEntryController(this.client);

  final PrivacyClient client;
  VaultEntrance? _entrance;
  bool get showsFolder => _entrance?.showsFolder == true;
  bool get enablesPull => _entrance?.enablesPull == true;
  bool _opening = false;
  bool _disposed = false;

  Future<void> refresh() async {
    try {
      final next = await client.entrance();
      if (_disposed || _entrance == next) return;
      _entrance = next;
      notifyListeners();
    } on Exception {
      // Keep the last known presentation when the platform is unavailable.
    }
  }

  Future<void> open({bool settings = false, bool hidden = false}) async {
    if (_disposed || _opening || (hidden && !enablesPull)) return;
    _opening = true;
    try {
      await client.open(settings: settings, hidden: hidden);
      if (!_disposed) await refresh();
    } on Exception {
      // The gallery remains usable if Android cannot open the private screen.
    } finally {
      _opening = false;
    }
  }

  @override
  void dispose() {
    _disposed = true;
    super.dispose();
  }
}
