import 'package:flutter/material.dart';

import '../app/theme.dart';

/// The dates and scroll extent belong to the currently loaded media window.
class GalleryTimelineNavigation extends StatelessWidget {
  const GalleryTimelineNavigation({
    super.key,
    required this.controller,
    required this.current,
    required this.months,
    required this.enabled,
    required this.reducedMotion,
    required this.onJump,
    required this.child,
  });

  final ScrollController controller;
  final ValueNotifier<DateTime?> current;
  final Iterable<DateTime> months;
  final bool enabled;
  final bool reducedMotion;
  final ValueChanged<DateTime> onJump;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final strings = MaterialLocalizations.of(context);
    return Stack(
      fit: StackFit.expand,
      children: [
        RawScrollbar(
          controller: controller,
          interactive: enabled,
          thickness: 4,
          radius: const Radius.circular(4),
          thumbColor: scheme.outline,
          mainAxisMargin: 6,
          fadeDuration: NuviaMotion.duration(
            NuviaMotion.reduced(context, reducedMotion),
            NuviaMotion.control,
          ),
          child: child,
        ),
        if (enabled)
          PositionedDirectional(
            bottom: 6,
            end: NuviaTokens.gutter,
            child: RepaintBoundary(
              child: ValueListenableBuilder<DateTime?>(
                valueListenable: current,
                builder:
                    (context, month, _) => Tooltip(
                      message: 'Jump to date',
                      child: FilledButton.tonalIcon(
                        icon: const Icon(Icons.date_range_outlined, size: 17),
                        label: Text(
                          month == null
                              ? 'Timeline'
                              : strings.formatMonthYear(month),
                        ),
                        onPressed: () => _chooseDate(context),
                      ),
                    ),
              ),
            ),
          ),
      ],
    );
  }

  Future<void> _chooseDate(BuildContext context) async {
    final dates = months.toList(growable: false);
    final strings = MaterialLocalizations.of(context);
    final selected = await showModalBottomSheet<DateTime>(
      context: context,
      useSafeArea: true,
      showDragHandle: true,
      sheetAnimationStyle: NuviaMotion.sheet(
        NuviaMotion.reduced(context, reducedMotion),
      ),
      builder:
          (context) => SafeArea(
            top: false,
            child: ListView.builder(
              itemCount: dates.length + 1,
              itemBuilder: (context, index) {
                if (index == 0) {
                  return ListTile(
                    title: Text(
                      'Jump to loaded dates',
                      style: Theme.of(context).textTheme.titleLarge,
                    ),
                  );
                }
                final month = dates[index - 1];
                final showYear =
                    index == 1 || dates[index - 2].year != month.year;
                return Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    if (showYear)
                      ListTile(
                        leading: const Icon(Icons.calendar_today_outlined),
                        title: Text('Jump to ${strings.formatYear(month)}'),
                        onTap: () => Navigator.pop(context, month),
                      ),
                    ListTile(
                      contentPadding: const EdgeInsetsDirectional.only(
                        start: 48,
                        end: 16,
                      ),
                      title: Text(strings.formatMonthYear(month)),
                      selected: month == current.value,
                      trailing:
                          month == current.value
                              ? const Icon(Icons.check)
                              : null,
                      onTap: () => Navigator.pop(context, month),
                    ),
                  ],
                );
              },
            ),
          ),
    );
    if (context.mounted && selected != null) onJump(selected);
  }
}
