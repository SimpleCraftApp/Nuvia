import 'package:flutter/material.dart';
import '../app/preferences.dart';
import '../media/gallery_layout.dart';
import '../media/gallery_options.dart';
import '../media/gallery_session.dart';
import '../media/gallery_widgets.dart';
import '../widgets/common.dart';

class PhotosScreen extends StatelessWidget {
  const PhotosScreen({
    super.key,
    required this.session,
    required this.preferences,
  });

  final GallerySession session;
  final PreferencesController preferences;

  @override
  Widget build(BuildContext context) => SafeArea(
    child: Column(
      children: [
        ScreenHeader(
          title: 'Nuvia',
          subtitle: 'Your moments, together',
          actions: [
            _FutureAction(
              label: 'Search photos',
              icon: Icons.search_outlined,
              message: 'Search will be available in a future update.',
            ),
            IconButton(
              tooltip: 'Organize gallery',
              icon: const Icon(Icons.tune_outlined),
              onPressed: () => _showOptions(context),
            ),
          ],
        ),
        Expanded(
          child: GalleryGate(
            session: session,
            child: MediaTimeline(
              session: session,
              density: preferences.density,
              sort: preferences.gallerySort,
              grouping: preferences.galleryGrouping,
              columns: preferences.galleryColumns,
              onColumnsChanged: preferences.setGalleryColumns,
            ),
          ),
        ),
      ],
    ),
  );
  void _showOptions(BuildContext context) {
    final maxColumns = availableColumns(MediaQuery.sizeOf(context).width);
    showModalBottomSheet<void>(
      context: context,
      useSafeArea: true,
      isScrollControlled: true,
      showDragHandle: true,
      builder:
          (context) => ListenableBuilder(
            listenable: preferences,
            builder: (context, _) {
              final style = Theme.of(context).textTheme;
              return SafeArea(
                top: false,
                child: SingleChildScrollView(
                  padding: const EdgeInsets.fromLTRB(20, 0, 20, 20),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Organize gallery', style: style.titleLarge),
                      const SizedBox(height: 12),
                      DropdownButtonFormField<GallerySort>(
                        value: preferences.gallerySort,
                        isExpanded: true,
                        decoration: const InputDecoration(labelText: 'Sort by'),
                        items: [
                          for (final sort in GallerySort.values)
                            DropdownMenuItem(
                              value: sort,
                              child: Text(
                                sort.label,
                                overflow: TextOverflow.ellipsis,
                              ),
                            ),
                        ],
                        onChanged: (sort) {
                          if (sort != null) preferences.setGallerySort(sort);
                        },
                      ),
                      const SizedBox(height: 16),
                      Text('Group by', style: style.titleSmall),
                      if (!preferences.gallerySort.isDate)
                        const Text('Available when sorting by date.'),
                      Wrap(
                        spacing: 8,
                        children: [
                          for (final grouping in GalleryGrouping.values)
                            ChoiceChip(
                              label: Text(grouping.label),
                              selected:
                                  preferences.gallerySort.isDate &&
                                  preferences.galleryGrouping == grouping,
                              onSelected:
                                  preferences.gallerySort.isDate
                                      ? (_) => preferences.setGalleryGrouping(
                                        grouping,
                                      )
                                      : null,
                            ),
                        ],
                      ),
                      const SizedBox(height: 12),
                      Text('Grid columns', style: style.titleSmall),
                      Wrap(
                        spacing: 8,
                        children: [
                          for (var count = 2; count <= maxColumns; count++)
                            ChoiceChip(
                              label: Text('$count'),
                              selected:
                                  preferences.galleryColumns.clamp(
                                    2,
                                    maxColumns,
                                  ) ==
                                  count,
                              onSelected:
                                  (_) => preferences.setGalleryColumns(count),
                            ),
                        ],
                      ),
                    ],
                  ),
                ),
              );
            },
          ),
    );
  }
}

class _FutureAction extends StatelessWidget {
  const _FutureAction({
    required this.label,
    required this.icon,
    required this.message,
  });
  final String label;
  final IconData icon;
  final String message;

  @override
  Widget build(BuildContext context) => PopupMenuButton<void>(
    tooltip: label,
    icon: Icon(icon),
    itemBuilder:
        (context) => [
          PopupMenuItem<void>(
            enabled: false,
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 220),
              child: Text(
                message,
                style: Theme.of(context).textTheme.bodySmall,
              ),
            ),
          ),
        ],
  );
}
