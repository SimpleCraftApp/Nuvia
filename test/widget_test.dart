import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/main.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel('com.aylinlabs.nuvia/platform');

  testWidgets('shows the foundation and Android version', (tester) async {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async => 35);
    addTearDown(
      () => TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(channel, null),
    );
    await tester.pumpWidget(const NuviaApp());
    await tester.pumpAndSettle();
    expect(find.text('Nuvia foundation'), findsOneWidget);
    expect(find.text('Android API 35'), findsOneWidget);
    expect(find.byType(MaterialApp), findsOneWidget);
  });
}
