import 'package:flutter/material.dart';
import '../app/preferences.dart';
import '../widgets/common.dart';

class AlbumsScreen extends StatelessWidget {
  const AlbumsScreen({super.key, required this.density});
  final GalleryDensity density;
  @override
  Widget build(BuildContext context) => SafeArea(
    child: Column(
      children: [
        const ScreenHeader(
          title: 'Albums',
          subtitle: 'A little more organised',
        ),
        Expanded(
          child: CustomScrollView(
            key: const PageStorageKey('albums-scroll'),
            slivers: const [
              SliverFillRemaining(
                hasScrollBody: false,
                child: GalleryEmptyState(
                  icon: Icons.collections_outlined,
                  title: 'Your albums, in one place',
                  message:
                      'Albums will appear here when device media is connected in a future update.',
                ),
              ),
            ],
          ),
        ),
      ],
    ),
  );
}

/// Presentation-only album tile, ready for a future media source.
class AlbumTile extends StatelessWidget {
  const AlbumTile({
    super.key,
    required this.title,
    required this.count,
    required this.thumbnail,
  });
  final String title;
  final int count;
  final Widget thumbnail;
  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      Expanded(
        child: ClipRRect(
          borderRadius: BorderRadius.circular(8),
          child: SizedBox.expand(child: thumbnail),
        ),
      ),
      const SizedBox(height: 8),
      Text(
        title,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
        style: Theme.of(context).textTheme.titleSmall,
      ),
      Text('$count items', style: Theme.of(context).textTheme.bodySmall),
    ],
  );
}
