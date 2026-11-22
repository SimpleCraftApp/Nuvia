import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() => runApp(const NuviaApp());

class NuviaApp extends StatelessWidget {
  const NuviaApp({super.key});

  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'Nuvia',
    theme: ThemeData(colorSchemeSeed: Colors.indigo, useMaterial3: true),
    darkTheme: ThemeData(
      colorSchemeSeed: Colors.indigo,
      brightness: Brightness.dark,
      useMaterial3: true,
    ),
    home: const HomeScreen(),
  );
}

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  static const _channel = MethodChannel('com.aylinlabs.nuvia/platform');
  String _platform = 'Checking Android…';

  @override
  void initState() {
    super.initState();
    _loadPlatform();
  }

  Future<void> _loadPlatform() async {
    try {
      final api = await _channel.invokeMethod<int>('androidApiLevel');
      if (mounted) {
        setState(() => _platform = 'Android API ${api ?? 'unknown'}');
      }
    } on PlatformException {
      if (mounted) {
        setState(() => _platform = 'Android information unavailable');
      }
    } on MissingPluginException {
      if (mounted) {
        setState(() => _platform = 'Android information unavailable');
      }
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Nuvia')),
    body: Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(
            'Nuvia foundation',
            style: Theme.of(context).textTheme.headlineSmall,
          ),
          const SizedBox(height: 8),
          Text(_platform),
        ],
      ),
    ),
  );
}
