import 'package:flutter/material.dart';
import '../app/preferences.dart';
import '../media/gallery_session.dart';
import '../media/gallery_widgets.dart';
import '../widgets/common.dart';

class PhotosScreen extends StatelessWidget {
  const PhotosScreen({super.key, required this.session, required this.density});

  final GallerySession session;
  final GalleryDensity density;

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
            _FutureAction(
              label: 'Sort and filter',
              icon: Icons.tune_outlined,
              message:
                  'More sorting options will be available in a future update.',
            ),
          ],
        ),
        Expanded(
          child: GalleryGate(
            session: session,
            child: MediaTimeline(session: session, density: density),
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
