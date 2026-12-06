import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/screens/media_management_preference.dart';

const channel = MethodChannel('com.simplecraft.nuvia/storage');

Future<void> showPreference(WidgetTester tester) async {
  await tester.pumpWidget(
    const MaterialApp(
      home: Scaffold(body: MediaManagementPreference(active: true)),
    ),
  );
  await tester.pumpAndSettle();
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  final messenger =
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
  tearDown(() => messenger.setMockMethodCallHandler(channel, null));

  testWidgets('system Settings return refreshes grant and revocation', (
    tester,
  ) async {
    var granted = false;
    final calls = <String>[];
    messenger.setMockMethodCallHandler(channel, (call) async {
      calls.add(call.method);
      return switch (call.method) {
        'mediaManagementAccess' => {
          'granted': granted,
          'settingsAvailable': true,
          'supported': true,
        },
        'openMediaManagementSettings' => true,
        _ => throw StateError(call.method),
      };
    });
    await showPreference(tester);
    expect(find.text('Not allowed'), findsOneWidget);
    await tester.tap(find.text('Media management access'));
    await tester.pumpAndSettle();
    expect(calls, ['mediaManagementAccess', 'openMediaManagementSettings']);
    expect(find.text('Not allowed'), findsOneWidget);

    Future<void> returnFromSettings() async {
      tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.paused);
      tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.resumed);
      await tester.pumpAndSettle();
    }

    granted = true;
    await returnFromSettings();
    expect(find.text('Allowed'), findsOneWidget);
    granted = false;
    await returnFromSettings();
    expect(find.text('Not allowed'), findsOneWidget);
    expect(calls.where((call) => call == 'act'), isEmpty);
  });

  testWidgets('unavailable system screen disables enrollment', (tester) async {
    var supported = true;
    var settingsAvailable = true;
    var opens = 0;
    messenger.setMockMethodCallHandler(channel, (call) async {
      if (call.method == 'openMediaManagementSettings') {
        opens++;
        settingsAvailable = false;
        return false;
      }
      return {
        'granted': false,
        'settingsAvailable': settingsAvailable,
        'supported': supported,
      };
    });
    await showPreference(tester);
    final row = find.text('Media management access');
    await tester.tap(row);
    await tester.pumpAndSettle();
    expect(
      find.text('Android media management settings are unavailable.'),
      findsOneWidget,
    );
    expect(find.text('Unavailable'), findsOneWidget);
    await tester.tap(row);
    expect(opens, 1);

    supported = false;
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.paused);
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.resumed);
    await tester.pumpAndSettle();
    expect(find.text('Requires Android 12'), findsOneWidget);
  });
}
