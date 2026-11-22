import 'package:flutter/material.dart';
import '../widgets/common.dart';

class PhotosScreen extends StatelessWidget {
  const PhotosScreen({super.key});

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
              message: 'Search will arrive with your gallery.',
            ),
            _FutureAction(
              label: 'Sort and filter',
              icon: Icons.tune_outlined,
              message: 'Sorting will arrive with your gallery.',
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
                      'Your device photos and videos will appear here in a future update.',
                ),
              ),
            ],
          ),
        ),
      ],
    ),
  );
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
