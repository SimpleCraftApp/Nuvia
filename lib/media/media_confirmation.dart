import 'package:flutter/material.dart';

import '../app/fluid_motion.dart';
import '../widgets/v4_picker.dart';

enum PublicMediaChange { trash, delete, restore }

String mediaChangeProgress(PublicMediaChange change) => switch (change) {
  PublicMediaChange.trash => 'Moving to bin…',
  PublicMediaChange.delete => 'Deleting…',
  PublicMediaChange.restore => 'Restoring…',
};

String mediaChangeCompleted(PublicMediaChange change) => switch (change) {
  PublicMediaChange.trash => 'Moved to Recycle Bin.',
  PublicMediaChange.delete => 'Permanently deleted.',
  PublicMediaChange.restore => 'Restored.',
};

String mediaChangeError(PublicMediaChange change) => switch (change) {
  PublicMediaChange.trash => 'Couldn’t move the selected items to the bin.',
  PublicMediaChange.delete => 'Couldn’t delete the selected items.',
  PublicMediaChange.restore => 'Couldn’t restore the selected items.',
};

Future<bool> confirmPublicMedia(
  BuildContext anchor, {
  required PublicMediaChange change,
  required int count,
  List<Widget> previews = const [],
  String? expiry,
  bool emptyBin = false,
  bool reduced = false,
}) async {
  final deleting = change == PublicMediaChange.delete;
  final title =
      emptyBin
          ? 'Empty Recycle Bin?'
          : deleting
          ? 'Delete permanently?'
          : 'Move to Recycle Bin?';
  final body =
      emptyBin
          ? 'Permanently delete accessible trashed media, up to 2,000 items per confirmation. These items cannot be restored.'
          : deleting
          ? count == 1
              ? 'This item will be permanently deleted and cannot be restored from the Recycle Bin.'
              : 'These items will be permanently deleted and cannot be restored from the Recycle Bin.'
          : count == 1
          ? 'You can restore this item from the Recycle Bin before it expires.'
          : 'You can restore these items from the Recycle Bin before they expire.';
  return await NuviaFluidMotion.show<bool>(
        context: anchor,
        anchor: anchor,
        kind: FluidPanelKind.mediaConfirmation,
        reduced: reduced,
        builder: (context) {
          final scheme = Theme.of(context).colorScheme;
          return V4Picker(
            title: title,
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(context, false),
                child: const Text('Cancel'),
              ),
              FilledButton(
                style:
                    deleting
                        ? FilledButton.styleFrom(
                          backgroundColor: scheme.errorContainer,
                          foregroundColor: scheme.onErrorContainer,
                        )
                        : null,
                onPressed: () => Navigator.pop(context, true),
                child: Text(deleting ? 'Delete permanently' : 'Move to bin'),
              ),
            ],
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                DecoratedBox(
                  decoration: BoxDecoration(
                    color:
                        deleting
                            ? scheme.errorContainer
                            : scheme.primaryContainer,
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Padding(
                    padding: const EdgeInsets.all(10),
                    child: Icon(
                      deleting
                          ? Icons.delete_forever_outlined
                          : Icons.delete_outline,
                      color:
                          deleting
                              ? scheme.onErrorContainer
                              : scheme.onPrimaryContainer,
                    ),
                  ),
                ),
                if (previews.isNotEmpty) ...[
                  const SizedBox(height: 10),
                  Wrap(spacing: 5, runSpacing: 4, children: previews),
                ],
                const SizedBox(height: 12),
                Text(body),
                if (expiry != null) ...[
                  const SizedBox(height: 8),
                  Text(expiry, style: Theme.of(context).textTheme.bodySmall),
                ],
              ],
            ),
          );
        },
      ) ??
      false;
}

Widget mediaConfirmationTile(Widget thumbnail, {required bool video}) =>
    ClipRRect(
      borderRadius: BorderRadius.circular(8),
      child: SizedBox.square(
        dimension: 51,
        child: Stack(
          fit: StackFit.expand,
          children: [
            thumbnail,
            if (video)
              const PositionedDirectional(
                end: 3,
                bottom: 3,
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    color: Colors.black87,
                    shape: BoxShape.circle,
                  ),
                  child: Padding(
                    padding: EdgeInsets.all(2),
                    child: Icon(
                      Icons.play_arrow_rounded,
                      size: 13,
                      color: Colors.white,
                    ),
                  ),
                ),
              ),
          ],
        ),
      ),
    );
