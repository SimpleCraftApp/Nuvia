import 'dart:convert';
import 'dart:ui' show FrameTiming, FlutterView;

import 'package:flutter/material.dart';
import 'package:flutter/scheduler.dart';
import 'package:flutter/services.dart';

class PerformanceTimingWindow {
  PerformanceTimingWindow([this.capacity = 2048]);

  final int capacity;
  final _micros = <int>[];
  int count = 0;

  void add(Duration duration) {
    if (_micros.length < capacity) {
      _micros.add(duration.inMicroseconds);
    } else {
      _micros[count % capacity] = duration.inMicroseconds;
    }
    count++;
  }

  Map<String, Object?> summary() {
    final sorted = _micros.toList()..sort();
    double? percentile(double fraction) =>
        sorted.isEmpty
            ? null
            : sorted[(sorted.length * fraction).ceil() - 1] / 1000;
    return {
      'count': count,
      'sampled': sorted.length,
      'p50Ms': percentile(.50),
      'p95Ms': percentile(.95),
      'p99Ms': percentile(.99),
    };
  }
}

class _PerformanceSession {
  _PerformanceSession(this.view);

  final FlutterView view;
  final ui = PerformanceTimingWindow();
  final raster = PerformanceTimingWindow();
  final display = PerformanceTimingWindow();
  final elapsed = Stopwatch()..start();
  int budgetSamples = 0;
  int overBudget = 0;

  void frames(List<FrameTiming> frames) {
    final rate = view.display.refreshRate;
    final budget = rate > 0 && rate.isFinite ? 1000000 / rate : null;
    for (final frame in frames) {
      ui.add(frame.buildDuration);
      raster.add(frame.rasterDuration);
      if (budget != null) {
        budgetSamples++;
        if (frame.buildDuration.inMicroseconds > budget ||
            frame.rasterDuration.inMicroseconds > budget) {
          overBudget++;
        }
      }
    }
  }

  Map<String, Object?> report() {
    elapsed.stop();
    return {
      'measurementDurationMs': elapsed.elapsedMilliseconds,
      'flutterUi': ui.summary(),
      'flutterRaster': raster.summary(),
      'flutterFrameBudgetSamples': budgetSamples,
      'flutterFramesOverBudgetEstimate': overBudget,
      'flutterOverBudgetPercentEstimate':
          budgetSamples == 0 ? null : 100 * overBudget / budgetSamples,
      'thumbnailRequestToFlutterFrame': display.summary(),
      'flutterDecodedCacheBytes':
          PaintingBinding.instance.imageCache.currentSizeBytes,
    };
  }
}

class PerformanceDiagnostics extends ChangeNotifier {
  PerformanceDiagnostics._();

  static final instance = PerformanceDiagnostics._();
  static const _channel = MethodChannel('com.aylinlabs.nuvia/performance');

  _PerformanceSession? _session;
  bool busy = false;
  bool get recording => _session != null;
  String? report;
  String? error;

  Future<void> toggle(FlutterView view) async {
    if (busy) return;
    busy = true;
    error = null;
    notifyListeners();
    try {
      final running = _session;
      if (running == null) {
        await _channel.invokeMethod<void>('start');
        final session = _PerformanceSession(view);
        report = null;
        _session = session;
        SchedulerBinding.instance.addTimingsCallback(session.frames);
      } else {
        _session = null;
        SchedulerBinding.instance.removeTimingsCallback(running.frames);
        final android = await _channel.invokeMapMethod<String, Object?>('stop');
        final data = {'schema': 1, ...running.report(), 'android': android};
        report = const JsonEncoder.withIndent('  ').convert(data);
      }
    } on PlatformException {
      error = 'Android measurements are unavailable.';
    } on MissingPluginException {
      error = 'A profile testing build is required.';
    } finally {
      busy = false;
      notifyListeners();
    }
  }

  Future<void> reset() async {
    if (busy) return;
    if (_session != null) {
      SchedulerBinding.instance.removeTimingsCallback(_session!.frames);
      _session = null;
    }
    busy = true;
    report = null;
    error = null;
    notifyListeners();
    try {
      await _channel.invokeMethod<void>('reset');
    } on PlatformException {
      error = 'Android measurements are unavailable.';
    } on MissingPluginException {
      error = 'A profile testing build is required.';
    } finally {
      busy = false;
      notifyListeners();
    }
  }

  VoidCallback? thumbnailDisplayTimer() {
    final session = _session;
    if (session == null) return null;
    final start = session.elapsed.elapsed;
    return () {
      if (identical(_session, session)) {
        session.display.add(session.elapsed.elapsed - start);
      }
    };
  }
}

class PerformanceDiagnosticsScreen extends StatelessWidget {
  const PerformanceDiagnosticsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final diagnostics = PerformanceDiagnostics.instance;
    return Scaffold(
      appBar: AppBar(title: const Text('Performance diagnostics')),
      body: SafeArea(
        child: ListenableBuilder(
          listenable: diagnostics,
          builder: (context, _) {
            final report = diagnostics.report;
            return ListView(
              padding: const EdgeInsets.all(20),
              children: [
                Text(
                  diagnostics.recording
                      ? 'Measuring. Return to the gallery to capture a scrolling session.'
                      : 'Start a session, browse the gallery, then return here to stop and copy the report.',
                ),
                const SizedBox(height: 12),
                const Text(
                  'Reports contain timing, memory and request counts.',
                ),
                const SizedBox(height: 12),
                Wrap(
                  spacing: 12,
                  runSpacing: 8,
                  children: [
                    FilledButton(
                      onPressed:
                          diagnostics.busy
                              ? null
                              : () => diagnostics.toggle(View.of(context)),
                      child: Text(diagnostics.recording ? 'Stop' : 'Start'),
                    ),
                    OutlinedButton(
                      onPressed:
                          diagnostics.busy ||
                                  (!diagnostics.recording && report == null)
                              ? null
                              : diagnostics.reset,
                      child: const Text('Reset'),
                    ),
                    if (report != null)
                      OutlinedButton(
                        onPressed: () async {
                          await Clipboard.setData(ClipboardData(text: report));
                          if (context.mounted) {
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(
                                content: Text('Performance report copied'),
                              ),
                            );
                          }
                        },
                        child: const Text('Copy report'),
                      ),
                  ],
                ),
                if (diagnostics.error case final error?) ...[
                  const SizedBox(height: 16),
                  Text(error),
                ],
                if (report != null) ...[
                  const SizedBox(height: 16),
                  const Text(
                    'Frame-budget estimates and Android window deadlines are separate from display refresh and presented FPS.',
                  ),
                  const SizedBox(height: 12),
                  SelectableText(report),
                ],
              ],
            );
          },
        ),
      ),
    );
  }
}
