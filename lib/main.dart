import 'package:flutter/material.dart';
import 'app/app.dart';
import 'app/preferences.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final preferences = PreferencesController();
  await preferences.load();
  runApp(NuviaApp(preferences: preferences));
}
