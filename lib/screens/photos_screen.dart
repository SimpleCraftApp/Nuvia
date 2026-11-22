import 'package:flutter/material.dart';
import '../widgets/common.dart';

class PhotosScreen extends StatelessWidget {
  const PhotosScreen({super.key});

  void _unavailable(BuildContext context) {
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(
        content: Text('Available when your gallery is connected.'),
      ),
    );
  }

  @override
  Widget build(BuildContext context) => SafeArea(
    child: Column(
      children: [
        ScreenHeader(
          title: 'Nuvia',
          subtitle: 'Your moments, together',
          actions: [
            IconButton(
              tooltip: 'Search photos — coming later',
              onPressed: () => _unavailable(context),
              icon: const Icon(Icons.search_rounded),
            ),
            IconButton(
              tooltip: 'Sort and filter — coming later',
              onPressed: () => _unavailable(context),
              icon: const Icon(Icons.tune_rounded),
            ),
          ],
        ),
        Expanded(
          child: CustomScrollView(
            key: const PageStorageKey('photos-scroll'),
            physics: const AlwaysScrollableScrollPhysics(),
            slivers: [
              SliverFillRemaining(
                hasScrollBody: false,
                child: GalleryEmptyState(
                  icon: Icons.photo_library_outlined,
                  title: 'Your photos belong here',
                  message:
                      'A future update will automatically show photos and videos available on your device.',
                ),
              ),
            ],
          ),
        ),
      ],
    ),
  );
}
