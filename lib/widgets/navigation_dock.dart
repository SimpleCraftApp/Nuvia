import 'package:flutter/material.dart';

import '../app/theme.dart';

class NuviaNavigationDock extends StatelessWidget {
  const NuviaNavigationDock({
    super.key,
    required this.selected,
    required this.onDestinationSelected,
    required this.reducedMotion,
  });

  final int selected;
  final ValueChanged<int> onDestinationSelected;
  final bool reducedMotion;

  static const _destinations = [
    ('Photos', Icons.photo_library_outlined, Icons.photo_library_rounded),
    ('Albums', Icons.grid_view_outlined, Icons.grid_view_rounded),
    ('Settings', Icons.tune_outlined, Icons.tune_rounded),
  ];

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final colors = theme.colorScheme;
    return RepaintBoundary(
      child: SafeArea(
        top: false,
        minimum: const EdgeInsets.fromLTRB(
          NuviaTokens.gutter,
          NuviaTokens.smallGap,
          NuviaTokens.gutter,
          NuviaTokens.gap,
        ),
        child: Padding(
          padding: const EdgeInsets.only(bottom: NuviaTokens.smallGap),
          child: Align(
            alignment: Alignment.bottomCenter,
            heightFactor: 1,
            child: ConstrainedBox(
              constraints: const BoxConstraints(
                maxWidth: NuviaTokens.dockMaxWidth,
              ),
              child: Material(
                color: colors.surfaceContainerLow,
                shape: StadiumBorder(
                  side: BorderSide(color: colors.outlineVariant),
                ),
                child: Padding(
                  padding: const EdgeInsets.all(NuviaTokens.smallGap),
                  child: Stack(
                    children: [
                      Positioned.fill(
                        child: IgnorePointer(
                          child: AnimatedAlign(
                            alignment: AlignmentDirectional(-1.0 + selected, 0),
                            duration: NuviaMotion.duration(
                              reducedMotion,
                              NuviaMotion.control,
                            ),
                            curve: NuviaMotion.settle,
                            child: FractionallySizedBox(
                              widthFactor: 1 / _destinations.length,
                              heightFactor: 1,
                              child: DecoratedBox(
                                decoration: ShapeDecoration(
                                  shape: const StadiumBorder(),
                                  color: colors.primaryContainer,
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                      Material(
                        type: MaterialType.transparency,
                        child: Row(
                          children: [
                            for (final (index, item) in _destinations.indexed)
                              Expanded(
                                child: _Destination(
                                  label: item.$1,
                                  icon: selected == index ? item.$3 : item.$2,
                                  selected: selected == index,
                                  onTap: () => onDestinationSelected(index),
                                ),
                              ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _Destination extends StatelessWidget {
  const _Destination({
    required this.label,
    required this.icon,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final IconData icon;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final colors = theme.colorScheme;
    const shape = StadiumBorder();
    return Semantics(
      selected: selected,
      button: true,
      onTap: onTap,
      label: label,
      child: ExcludeSemantics(
        child: InkWell(
          onTap: onTap,
          customBorder: shape,
          child: ConstrainedBox(
            constraints: const BoxConstraints(minHeight: NuviaTokens.touch),
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 5),
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(
                    icon,
                    size: NuviaTokens.icon,
                    color: selected ? colors.primary : colors.onSurfaceVariant,
                  ),
                  const SizedBox(height: 2),
                  Text(
                    label,
                    textAlign: TextAlign.center,
                    style: theme.textTheme.labelSmall?.copyWith(
                      color:
                          selected ? colors.onSurface : colors.onSurfaceVariant,
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
