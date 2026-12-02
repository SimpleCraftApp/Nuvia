import '../l10n/localization.dart';
import 'package:flutter/material.dart';

import '../app/fluid_motion.dart';
import '../widgets/v4_picker.dart';

enum PublicMediaChange { trash, delete, restore }

String mediaChangeProgress(BuildContext context, PublicMediaChange change) =>
    switch (change) {
      PublicMediaChange.trash => context.l10n.movingToBin,
      PublicMediaChange.delete => context.l10n.deleting,
      PublicMediaChange.restore => context.l10n.restoring,
    };

String mediaChangeCompleted(BuildContext context, PublicMediaChange change) =>
    switch (change) {
      PublicMediaChange.trash => context.l10n.movedToBin,
      PublicMediaChange.delete => context.l10n.permanentlyDeleted,
      PublicMediaChange.restore => context.l10n.restored,
    };

String mediaChangeError(BuildContext context, PublicMediaChange change) =>
    switch (change) {
      PublicMediaChange.trash => context.l10n.trashFailed,
      PublicMediaChange.delete => context.l10n.deleteFailed,
      PublicMediaChange.restore => context.l10n.restoreFailed,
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
  final strings = anchor.l10n;
  final deleting = change == PublicMediaChange.delete;
  final title =
      emptyBin
          ? strings.confirmEmptyBin
          : deleting
          ? strings.confirmDeletePermanently
          : strings.confirmMoveToBin;
  final body =
      emptyBin
          ? strings.emptyBinDescription(2000)
          : deleting
          ? strings.deleteMediaDescription(count)
          : strings.trashMediaDescription(count);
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
                child: Text(strings.cancel),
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
                child: Text(
                  deleting ? strings.deletePermanently : strings.moveToBin,
                ),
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
