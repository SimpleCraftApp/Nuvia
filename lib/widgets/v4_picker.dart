import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../app/fluid_motion.dart';
import '../app/preferences.dart';
import '../app/theme.dart';

Future<T?> showV4Picker<T>({
  required BuildContext anchor,
  required WidgetBuilder builder,
  PreferencesController? preferences,
  bool waitForClose = false,
}) => NuviaFluidMotion.show<T>(
  context: anchor,
  anchor: anchor,
  kind: FluidPanelKind.picker,
  waitForClose: waitForClose,
  reduced: NuviaMotion.reduced(anchor, preferences?.reduceMotion ?? false),
  minimal:
      preferences?.motion == AppMotion.minimal &&
      !WidgetsBinding
          .instance
          .platformDispatcher
          .accessibilityFeatures
          .disableAnimations,
  builder: builder,
);

class V4Picker extends StatelessWidget {
  const V4Picker({
    super.key,
    required this.title,
    required this.child,
    this.actions = const [],
    this.dismiss = true,
  });
  final String title;
  final Widget child;
  final List<Widget> actions;
  final bool dismiss;

  @override
  Widget build(BuildContext context) => LayoutBuilder(
    builder: (context, constraints) {
      final floor = MediaQuery.textScalerOf(
        context,
      ).scale(actions.isEmpty ? 135 : 200);
      return SingleChildScrollView(
        primary: false,
        child: ConstrainedBox(
          constraints: BoxConstraints(
            maxHeight: math.max(constraints.maxHeight, floor),
          ),
          child: _content(context),
        ),
      );
    },
  );

  Widget _content(BuildContext context) => Column(
    mainAxisSize: MainAxisSize.min,
    crossAxisAlignment: CrossAxisAlignment.stretch,
    children: [
      _V4Reveal(
        index: 0,
        child: Padding(
          padding: const EdgeInsetsDirectional.fromSTEB(16, 4, 8, 2),
          child: Row(
            children: [
              Expanded(
                child: Semantics(
                  header: true,
                  child: Text(
                    title,
                    style: Theme.of(context).textTheme.titleLarge,
                  ),
                ),
              ),
              if (dismiss)
                IconButton(
                  tooltip: MaterialLocalizations.of(context).closeButtonTooltip,
                  onPressed: () => Navigator.pop(context),
                  icon: const Icon(Icons.close_rounded),
                ),
            ],
          ),
        ),
      ),
      Flexible(
        child: SingleChildScrollView(
          primary: false,
          padding: const EdgeInsets.fromLTRB(14, 2, 14, 14),
          child: child,
        ),
      ),
      if (actions.isNotEmpty) ...[
        const Divider(height: 1),
        Padding(
          padding: const EdgeInsets.fromLTRB(8, 6, 10, 8),
          child: OverflowBar(
            alignment: MainAxisAlignment.end,
            overflowAlignment: OverflowBarAlignment.end,
            spacing: 4,
            children: actions,
          ),
        ),
      ],
    ],
  );
}

class _V4Reveal extends StatelessWidget {
  const _V4Reveal({required this.index, required this.child});

  final int index;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final motion = ModalRoute.of(context)?.animation;
    if (motion == null || MediaQuery.disableAnimationsOf(context)) return child;
    final start = .22 + index.clamp(0, 5) * .055;
    return AnimatedBuilder(
      animation: motion,
      child: child,
      builder: (_, content) {
        final value = Interval(
          start,
          start + .46,
          curve: Curves.easeOutCubic,
        ).transform(motion.value);
        return Opacity(
          opacity: value,
          child: Transform.translate(
            offset: Offset(0, (1 - value) * 7),
            child: content,
          ),
        );
      },
    );
  }
}

class V4Choices<T> extends StatefulWidget {
  const V4Choices({
    super.key,
    required this.current,
    required this.choices,
    this.tile,
    this.onChoose,
    this.labelStyle,
    this.grid = false,
    this.columns = 2,
  });

  final T current;
  final Map<T, String> choices;
  final Widget Function(BuildContext, T)? tile;
  final ValueChanged<T>? onChoose;
  final bool grid;
  final int columns;
  final TextStyle? Function(BuildContext, T)? labelStyle;

  @override
  State<V4Choices<T>> createState() => _V4ChoicesState<T>();
}

class _V4ChoicesState<T> extends State<V4Choices<T>> {
  late T _selected = widget.current;
  int _revision = 0;
  final _layout = GlobalKey();
  final _targets = <T, GlobalKey>{};
  Rect? _marker;

  void _measure() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      final layout = _layout.currentContext?.findRenderObject();
      final target = _targets[_selected]?.currentContext?.findRenderObject();
      if (layout is! RenderBox ||
          target is! RenderBox ||
          !layout.attached ||
          !target.attached ||
          !target.hasSize) {
        return;
      }
      final rect =
          target.localToGlobal(Offset.zero, ancestor: layout) & target.size;
      if (rect != _marker) setState(() => _marker = rect);
    });
  }

  Future<void> _choose(T value) async {
    final route = ModalRoute.of(context);
    if (route?.isCurrent != true) return;
    final revision = ++_revision;
    setState(() => _selected = value);
    widget.onChoose?.call(value);
    if (!MediaQuery.disableAnimationsOf(context)) {
      await Future<void>.delayed(const Duration(milliseconds: 210));
    }
    if (mounted && revision == _revision && route?.isCurrent == true) {
      Navigator.pop(context, value);
    }
  }

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final reduced = MediaQuery.disableAnimationsOf(context);
    final children = <Widget>[
      for (final (i, entry) in widget.choices.entries.indexed)
        Semantics(
          key: _targets.putIfAbsent(entry.key, GlobalKey.new),
          selected: entry.key == _selected,
          child: InkWell(
            borderRadius: BorderRadius.circular(13),
            onTap: () => _choose(entry.key),
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 7),
              child: ConstrainedBox(
                constraints: const BoxConstraints(minHeight: 34),
                child: _V4Reveal(
                  index: i + 1,
                  child: _option(context, entry, colors, reduced),
                ),
              ),
            ),
          ),
        ),
    ];
    _measure();
    final marker = _marker;
    return Stack(
      key: _layout,
      children: [
        if (marker != null && widget.choices.containsKey(_selected))
          AnimatedPositioned.fromRect(
            rect: marker,
            duration:
                reduced ? Duration.zero : const Duration(milliseconds: 285),
            curve: const Cubic(.34, 1.4, .52, 1),
            child: IgnorePointer(
              child: DecoratedBox(
                decoration: BoxDecoration(
                  color: colors.primaryContainer,
                  border: Border.all(color: colors.outline),
                  borderRadius: BorderRadius.circular(13),
                ),
              ),
            ),
          ),
        if (!widget.grid)
          Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: children,
          )
        else
          LayoutBuilder(
            builder:
                (context, bounds) => Wrap(
                  spacing: 6,
                  runSpacing: 6,
                  children: [
                    for (final child in children)
                      SizedBox(
                        width:
                            (bounds.maxWidth - 6 * (widget.columns - 1)) /
                            widget.columns,
                        child: child,
                      ),
                  ],
                ),
          ),
      ],
    );
  }

  Widget _option(
    BuildContext context,
    MapEntry<T, String> entry,
    ColorScheme colors,
    bool reduced,
  ) {
    final selected = entry.key == _selected;
    final image = widget.tile?.call(context, entry.key);
    final duration =
        reduced ? Duration.zero : const Duration(milliseconds: 185);
    final check = AnimatedScale(
      duration: duration,
      curve: Curves.easeOutBack,
      scale: selected ? 1 : .55,
      child: AnimatedOpacity(
        duration: duration,
        opacity: selected ? 1 : 0,
        child: Icon(Icons.check_rounded, color: colors.primary, size: 17),
      ),
    );
    final label = Text(
      entry.value,
      textAlign: widget.grid ? TextAlign.center : null,
      style: widget.labelStyle?.call(context, entry.key),
    );
    if (widget.grid) {
      return Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          if (image != null) image,
          const SizedBox(height: 4),
          label,
          check,
        ],
      );
    }
    return Row(
      children: [
        if (image != null) ...[image, const SizedBox(width: 10)],
        Expanded(child: label),
        check,
      ],
    );
  }
}

class V4Range extends StatelessWidget {
  const V4Range({
    super.key,
    required this.value,
    required this.min,
    required this.max,
    required this.divisions,
    required this.unit,
    required this.onChanged,
  });

  final int value, min, max, divisions;
  final String unit;
  final ValueChanged<int> onChanged;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Column(
      children: [
        Text(
          '$value$unit',
          style: Theme.of(context).textTheme.headlineLarge?.copyWith(
            color: scheme.primary,
            fontFeatures: const [FontFeature.tabularFigures()],
          ),
        ),
        SliderTheme(
          data: SliderTheme.of(context).copyWith(
            trackHeight: 5,
            thumbShape: const RoundSliderThumbShape(
              enabledThumbRadius: 10,
              pressedElevation: 5,
            ),
            overlayShape: const RoundSliderOverlayShape(overlayRadius: 19),
          ),
          child: Slider(
            min: min.toDouble(),
            max: max.toDouble(),
            divisions: divisions,
            value: value.toDouble(),
            label: '$value$unit',
            semanticFormatterCallback: (value) => '${value.round()}$unit',
            onChanged: (value) => onChanged(value.round()),
          ),
        ),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 10),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [Text('$min$unit'), Text('$max$unit')],
          ),
        ),
        const SizedBox(height: 14),
      ],
    );
  }
}
