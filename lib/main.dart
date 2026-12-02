import 'package:flutter/material.dart';
import 'app/performance_diagnostics.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'app/app.dart';
import 'app/preferences.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  if (kProfileMode) PerformanceDiagnostics.instance.initializeLaunchRecording();
  LicenseRegistry.addLicense(() async* {
    const notices = {
      'assets/fonts/OFL.txt': ['Manrope'],
      'assets/fonts/GoogleSans-OFL.txt': ['Google Sans'],
      'assets/fonts/Roboto-OFL.txt': ['Roboto'],
      'assets/fonts/VarelaRound-OFL.txt': ['Varela Round'],
      'assets/fonts/Fredoka-OFL.txt': ['Fredoka'],
      'assets/fonts/PlusJakartaSans-OFL.txt': ['Plus Jakarta Sans'],
      'assets/licenses/Apache-2.0.txt': [
        'AndroidX Biometric',
        'AndroidX SQLite',
        'AndroidX Media3',
        'AndroidX ExifInterface',
        'Guava',
        'Tink',
      ],
      'assets/licenses/SQLCipher-Android.txt': ['SQLCipher for Android'],
      'assets/licenses/SQLCipher.txt': ['SQLCipher'],
    };
    for (final entry in notices.entries) {
      yield LicenseEntryWithLineBreaks(
        entry.value,
        await rootBundle.loadString(entry.key),
      );
    }
  });
  final preferences = PreferencesController();
  await preferences.load();
  runApp(NuviaApp(preferences: preferences));
}
