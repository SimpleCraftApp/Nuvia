import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

class ProStatus {
  const ProStatus({
    this.phase = 'Unavailable',
    this.owned = false,
    this.configured = false,
    this.price,
  });
  final String phase;
  final bool owned;
  final bool configured;
  final String? price;

  bool get canBuy =>
      configured &&
      !owned &&
      price != null &&
      const {'Ready', 'NoPurchase', 'Canceled', 'Failed'}.contains(phase);

  bool get canRestore =>
      configured &&
      !const {
        'Initializing',
        'Purchasing',
        'Verifying',
        'Restoring',
      }.contains(phase);
}

abstract final class ProSupport {
  static const channel = MethodChannel('com.simplecraft.nuvia/pro');
  static final status = ValueNotifier(const ProStatus());
  static int _revision = 0;

  static void attach() {
    channel.setMethodCallHandler((call) async {
      if (call.method == 'stateChanged') {
        _revision++;
        _read(call.arguments);
      }
    });
    request('state');
  }

  static void detach() {
    _revision++;
    channel.setMethodCallHandler(null);
    status.value = const ProStatus();
  }

  static Future<void> request(String method, [String? price]) async {
    final revision = _revision;
    try {
      final result = await channel.invokeMethod<Object?>(
        method,
        price == null ? null : {'price': price},
      );
      if (revision == _revision) _read(result);
    } on PlatformException {
      // A failed platform call does not change verified ownership.
    } on MissingPluginException {
      // Standalone previews and widget tests have no Play connection.
    }
  }

  static void _read(Object? result) {
    if (result is! Map) return;
    status.value = ProStatus(
      phase: result['phase'] as String? ?? 'Unavailable',
      owned: result['owned'] == true,
      configured: result['configured'] == true,
      price: result['price'] as String?,
    );
  }
}

const proAccents = {-3: 0xead0a0, -4: 0xe0b596, -5: 0xe7c3bd};
