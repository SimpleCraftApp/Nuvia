import '../l10n/localization.dart';
import 'package:flutter/material.dart';

import '../app/interface_preferences.dart';
import '../app/theme.dart';

class SelectionActionButton extends StatelessWidget {
  const SelectionActionButton({
    super.key,
    required this.label,
    required this.icon,
    required this.onPressed,
    this.emphasized = false,
    this.destructive = false,
  });

  final String label;
  final IconData icon;
  final VoidCallback? onPressed;
  final bool emphasized;
  final bool destructive;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final factor = NuviaInterfaceScale.of(context);
    final touch = NuviaInterfaceScale.touch(factor);
    return SizedBox.square(
      dimension: touch,
      child: IconButton(
        tooltip: label,
        iconSize: 22 * factor,
        style: IconButton.styleFrom(
          minimumSize: Size.square(touch),
          backgroundColor:
              destructive
                  ? colors.errorContainer
                  : emphasized
                  ? colors.surfaceContainerLow
                  : null,
          foregroundColor: destructive ? colors.onErrorContainer : null,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(NuviaTokens.controlRadius),
          ),
        ),
        onPressed: onPressed,
        icon: Icon(icon),
      ),
    );
  }
}

class GallerySelectionBar extends StatelessWidget {
  const GallerySelectionBar({
    super.key,
    required this.label,
    required this.busy,
    required this.onClose,
    required this.onShare,
    required this.onDelete,
    this.onDeleteFrom,
    required this.onOrganize,
  });

  final String label;
  final bool busy;
  final VoidCallback onClose;
  final VoidCallback onShare;
  final VoidCallback onDelete;
  final ValueChanged<BuildContext>? onDeleteFrom;
  final VoidCallback onOrganize;

  void _remove(BuildContext anchor) {
    final anchored = onDeleteFrom;
    if (anchored == null) {
      onDelete();
    } else {
      anchored(anchor);
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final factor = NuviaInterfaceScale.of(context);
    final touch = NuviaInterfaceScale.touch(factor);
    return Padding(
      padding: const EdgeInsets.fromLTRB(8, 2, 8, 6),
      child: Material(
        color: theme.colorScheme.surfaceContainerHigh,
        borderRadius: BorderRadius.circular(NuviaTokens.controlRadius),
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: 7, horizontal: 7),
          child: LayoutBuilder(
            builder: (context, constraints) {
              final labelWidth =
                  MediaQuery.textScalerOf(context).scale(16 * factor) * 5.25;
              final compactWidth = touch * 4 + 8 * 4 + labelWidth;
              final inline = constraints.maxWidth >= compactWidth;
              final shareDeleteGap = (8 + constraints.maxWidth - compactWidth)
                  .clamp(8.0, 18.0);
              return Row(
                children: [
                  SelectionActionButton(
                    label:
                        busy
                            ? context.l10n.cancelOperation
                            : context.l10n.clearSelection,
                    icon: Icons.close,
                    onPressed: onClose,
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Semantics(
                      liveRegion: !busy,
                      child: Text(
                        label,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: theme.textTheme.titleMedium,
                      ),
                    ),
                  ),
                  if (busy)
                    const Padding(
                      padding: EdgeInsets.symmetric(horizontal: 16),
                      child: SizedBox.square(
                        dimension: 18,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      ),
                    )
                  else if (inline) ...[
                    const SizedBox(width: 8),
                    SelectionActionButton(
                      label: context.l10n.shareSelected,
                      icon: Icons.share_outlined,
                      emphasized: true,
                      onPressed: onShare,
                    ),
                    SizedBox(width: shareDeleteGap),
                    Builder(
                      builder:
                          (anchor) => SelectionActionButton(
                            label: anchor.l10n.removeSelectedMedia,
                            icon: Icons.delete_outline,
                            destructive: true,
                            onPressed: () => _remove(anchor),
                          ),
                    ),
                    const SizedBox(width: 8),
                    SelectionActionButton(
                      label: context.l10n.organizeSelection,
                      icon: Icons.more_horiz,
                      onPressed: onOrganize,
                    ),
                  ] else
                    SizedBox.square(
                      dimension: touch,
                      child: PopupMenuButton<int>(
                        tooltip: context.l10n.selectionActions,
                        icon: const Icon(Icons.more_horiz, size: 22),
                        onSelected: (index) {
                          switch (index) {
                            case 0:
                              onShare();
                            case 1:
                              _remove(context);
                            case 2:
                              onOrganize();
                          }
                        },
                        itemBuilder:
                            (context) => [
                              PopupMenuItem(
                                value: 0,
                                child: Text(context.l10n.shareSelected),
                              ),
                              PopupMenuItem(
                                value: 1,
                                child: Text(
                                  context.l10n.removeSelectedMedia,
                                  style: TextStyle(
                                    color: theme.colorScheme.error,
                                  ),
                                ),
                              ),
                              PopupMenuItem(
                                value: 2,
                                child: Text(context.l10n.organizeSelection),
                              ),
                            ],
                      ),
                    ),
                ],
              );
            },
          ),
        ),
      ),
    );
  }
}
