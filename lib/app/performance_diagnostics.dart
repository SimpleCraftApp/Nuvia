import '../l10n/localization.dart';
import 'dart:async';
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
      'flutterKeepAliveImageCacheBytes':
          PaintingBinding.instance.imageCache.currentSizeBytes,
      'flutterLiveImages': PaintingBinding.instance.imageCache.liveImageCount,
      'flutterPendingImages':
          PaintingBinding.instance.imageCache.pendingImageCount,
    };
  }
}

enum _DiagnosticsError { launchSetup, unavailable, profileRequired }

class PerformanceDiagnostics extends ChangeNotifier
    with WidgetsBindingObserver {
  PerformanceDiagnostics._();

  static final instance = PerformanceDiagnostics._();
  static const _channel = MethodChannel('com.simplecraft.nuvia/performance');

  _PerformanceSession? _session;
  bool busy = false;
  bool get recording => _session != null;
  String? report;
  _DiagnosticsError? _error;
  bool launchArmed = false;
  bool _launchRecording = false;
  bool _refreshingLaunch = false;
  final _earlyMilestones = <String>{};
  String? _sequence;
  Map<Object?, Object?>? launchTiming;
  final _sentLaunchMilestones = <String>{};
  final _queuedLaunchMilestones = <String>{};

  bool get waitingForVisibleThumbnail =>
      (_launchRecording || _refreshingLaunch) &&
      !_sentLaunchMilestones.contains('firstVisibleThumbnail');

  void initializeLaunchRecording() {
    WidgetsBinding.instance.addObserver(this);
    unawaited(refreshLaunch());
    noteLaunchAfterFrame('flutterFirstFrame');
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      unawaited(
        refreshLaunch().then((_) => noteLaunchAfterFrame('flutterFirstFrame')),
      );
    }
  }

  void _restoreLaunch(Map<String, Object?>? state) {
    final sequence = state?['sessionId'] as String?;
    if (_sequence != sequence) {
      _sentLaunchMilestones.clear();
      _queuedLaunchMilestones.clear();
    }
    _sequence = sequence;
    launchArmed = state?['armed'] == true;
    _launchRecording = state?['recording'] == true;
    launchTiming = state?['timing'] as Map<Object?, Object?>?;
    notifyListeners();
  }

  Future<void> refreshLaunch() async {
    if (_refreshingLaunch) return;
    _refreshingLaunch = true;
    try {
      _restoreLaunch(
        await _channel.invokeMapMethod<String, Object?>('launchState'),
      );
    } on PlatformException {
      // The gallery stays usable if a diagnostic session is unavailable.
    } on MissingPluginException {
      // This method is only registered in Android profile builds.
    } finally {
      _refreshingLaunch = false;
      final early = _earlyMilestones.toList(growable: false);
      _earlyMilestones.clear();
      if (_launchRecording) {
        for (final milestone in early) {
          noteLaunch(milestone);
        }
      }
    }
  }

  Future<void> armLaunch() async {
    if (busy) return;
    busy = true;
    _error = null;
    notifyListeners();
    try {
      _restoreLaunch(
        await _channel.invokeMapMethod<String, Object?>('armLaunch'),
      );
    } on PlatformException {
      _error = _DiagnosticsError.launchSetup;
    } on MissingPluginException {
      _error = _DiagnosticsError.profileRequired;
    } finally {
      busy = false;
      notifyListeners();
    }
  }

  void noteLaunchAfterFrame(String milestone) {
    if ((!_launchRecording && !_refreshingLaunch) ||
        _sentLaunchMilestones.contains(milestone) ||
        !_queuedLaunchMilestones.add(milestone)) {
      return;
    }
    final current = _sequence;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (current == _sequence || current == null) {
        _queuedLaunchMilestones.remove(milestone);
        noteLaunch(milestone);
      }
    });
    WidgetsBinding.instance.ensureVisualUpdate();
  }

  void noteLaunch(String milestone) {
    if (_refreshingLaunch) {
      _earlyMilestones.add(milestone);
      return;
    }
    if (!_launchRecording || !_sentLaunchMilestones.add(milestone)) return;
    final sequence = _sequence;
    final arguments = {'name': milestone, 'sessionId': sequence};
    unawaited(
      _channel
          .invokeMethod<bool>('markLaunch', arguments)
          .then<void>(
            (accepted) {
              if (accepted != true && _sequence == sequence) {
                _sentLaunchMilestones.remove(milestone);
              }
            },
            onError: (Object _, StackTrace _) {
              if (_sequence == sequence) {
                _sentLaunchMilestones.remove(milestone);
              }
            },
          ),
    );
  }

  Future<void> toggle(FlutterView view) async {
    if (busy) return;
    busy = true;
    _error = null;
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
        final data = {'schema': 6, ...running.report(), 'android': android};
        report = const JsonEncoder.withIndent('  ').convert(data);
      }
    } on PlatformException {
      _error = _DiagnosticsError.unavailable;
    } on MissingPluginException {
      _error = _DiagnosticsError.profileRequired;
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
    _error = null;
    notifyListeners();
    try {
      await _channel.invokeMethod<void>('reset');
      _restoreLaunch(null);
    } on PlatformException {
      _error = _DiagnosticsError.unavailable;
    } on MissingPluginException {
      _error = _DiagnosticsError.profileRequired;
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

class PerformanceDiagnosticsScreen extends StatefulWidget {
  const PerformanceDiagnosticsScreen({super.key});

  @override
  State<PerformanceDiagnosticsScreen> createState() =>
      _PerformanceDiagnosticsScreenState();
}

class _PerformanceDiagnosticsScreenState
    extends State<PerformanceDiagnosticsScreen> {
  final diagnostics = PerformanceDiagnostics.instance;

  @override
  void initState() {
    super.initState();
    unawaited(diagnostics.refreshLaunch());
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(context.l10n.performanceDiagnostics)),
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
                      ? context.l10n.measuringReturnToTheGalleryToCaptureA
                      : context.l10n.startASessionBrowseTheGalleryThenReturn,
                ),
                const SizedBox(height: 12),
                Text(context.l10n.reportsContainTimingMemoryAndRequestCounts),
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
                      child: Text(
                        diagnostics.recording
                            ? context.l10n.stop
                            : context.l10n.start,
                      ),
                    ),
                    OutlinedButton(
                      onPressed:
                          diagnostics.busy ||
                                  (!diagnostics.recording &&
                                      report == null &&
                                      !diagnostics.launchArmed &&
                                      diagnostics.launchTiming == null)
                              ? null
                              : diagnostics.reset,
                      child: Text(context.l10n.reset),
                    ),
                    if (report != null)
                      OutlinedButton(
                        onPressed: () async {
                          await Clipboard.setData(ClipboardData(text: report));
                          if (context.mounted) {
                            ScaffoldMessenger.of(context).showSnackBar(
                              SnackBar(
                                content: Text(
                                  context.l10n.performanceReportCopied,
                                ),
                              ),
                            );
                          }
                        },
                        child: Text(context.l10n.copyReport),
                      ),
                  ],
                ),
                const SizedBox(height: 16),
                OutlinedButton(
                  onPressed:
                      diagnostics.launchArmed || diagnostics.busy
                          ? null
                          : diagnostics.armLaunch,
                  child: Text(
                    diagnostics.launchArmed
                        ? context.l10n.nextLaunchArmed
                        : context.l10n.recordNextLaunch,
                  ),
                ),
                if (diagnostics.launchArmed)
                  Text(context.l10n.waitForNextLaunchArmedForACold),
                if (diagnostics.launchTiming case final startup?) ...[
                  Text(
                    context.l10n.launchStatus(switch (startup['status']) {
                      'complete' => context.l10n.launchComplete,
                      'recording' => context.l10n.launchRecording,
                      'incomplete' => context.l10n.launchIncomplete,
                      'interrupted' => context.l10n.launchInterrupted,
                      _ => context.l10n.launchLegacy,
                    }),
                  ),
                  OutlinedButton(
                    onPressed: () async {
                      await diagnostics.refreshLaunch();
                      await Clipboard.setData(
                        ClipboardData(
                          text: const JsonEncoder.withIndent('  ').convert({
                            'schema': 3,
                            'startup': diagnostics.launchTiming ?? startup,
                          }),
                        ),
                      );
                      if (context.mounted) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          SnackBar(
                            content: Text(context.l10n.launchReportCopied),
                          ),
                        );
                      }
                    },
                    child: Text(context.l10n.copyLaunchReport),
                  ),
                ],
                if (diagnostics._error case final error?) ...[
                  const SizedBox(height: 16),
                  Text(switch (error) {
                    _DiagnosticsError.launchSetup =>
                      context.l10n.couldNotPrepareTheNextLaunchMeasurement,
                    _DiagnosticsError.unavailable =>
                      context.l10n.androidMeasurementsAreUnavailable,
                    _DiagnosticsError.profileRequired =>
                      context.l10n.aProfileTestingBuildIsRequired,
                  }),
                ],
                if (report != null) ...[
                  const SizedBox(height: 16),
                  Text(
                    context
                        .l10n
                        .frameBudgetEstimatesAndAndroidWindowDeadlinesAre,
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
