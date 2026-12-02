import '../l10n/localization.dart';
import 'package:flutter/material.dart';

import '../app/interface_preferences.dart';
import '../app/theme.dart';

class ScreenHeader extends StatelessWidget {
  const ScreenHeader({
    super.key,
    required this.title,
    this.subtitle,
    this.titleWidget,
    this.actions = const [],
  });
  final String title;
  final String? subtitle;
  final Widget? titleWidget;
  final List<Widget> actions;
  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsetsDirectional.fromSTEB(
      NuviaTokens.gutter,
      10,
      12,
      8,
    ),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.center,
      children: [
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              titleWidget ??
                  Semantics(
                    header: true,
                    child: Text(
                      title,
                      style: Theme.of(context).textTheme.headlineMedium,
                    ),
                  ),
              if (subtitle != null) ...[
                const SizedBox(height: 3),
                Text(
                  subtitle!,
                  style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: Theme.of(context).colorScheme.onSurfaceVariant,
                  ),
                ),
              ],
            ],
          ),
        ),
        ...actions,
      ],
    ),
  );
}

class GalleryEmptyState extends StatelessWidget {
  const GalleryEmptyState({
    super.key,
    required this.icon,
    required this.title,
    required this.message,
  });
  final IconData icon;
  final String title;
  final String message;
  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Center(
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 32, vertical: 32),
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 340),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(icon, size: 28, color: scheme.onSurfaceVariant),
              const SizedBox(height: 14),
              Text(
                title,
                textAlign: TextAlign.center,
                style: Theme.of(context).textTheme.titleMedium,
              ),
              const SizedBox(height: 6),
              Text(
                message,
                textAlign: TextAlign.center,
                style: Theme.of(context).textTheme.bodySmall?.copyWith(
                  color: scheme.onSurfaceVariant,
                  height: 1.45,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Settings row that stacks long values at larger text sizes.
class SettingsRow extends StatelessWidget {
  const SettingsRow({
    super.key,
    required this.icon,
    required this.title,
    this.subtitle,
    this.value,
    this.trailing,
    this.onTap,
    this.onOpen,
  });
  final IconData icon;
  final String title;
  final String? subtitle;
  final String? value;
  final Widget? trailing;
  final VoidCallback? onTap;
  final ValueChanged<BuildContext>? onOpen;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final colors = theme.colorScheme;
    final factor = NuviaInterfaceScale.of(context);
    final scaled = MediaQuery.textScalerOf(context).scale(16) > 20;
    final narrow = MediaQuery.sizeOf(context).width < 360;
    final stacked = value != null && (scaled || narrow || value!.length > 14);
    return InkWell(
      onTap: onOpen == null ? onTap : () => onOpen!(context),
      child: ConstrainedBox(
        constraints: BoxConstraints(minHeight: (56 * factor).clamp(48.0, 68.0)),
        child: Padding(
          padding: EdgeInsetsDirectional.fromSTEB(0, 7 * factor, 0, 7 * factor),
          child: Row(
            children: [
              Icon(icon, size: 19 * factor, color: colors.onSurfaceVariant),
              SizedBox(width: 10 * factor),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(title, style: theme.textTheme.titleSmall),
                    if (subtitle != null)
                      Text(
                        subtitle!,
                        style: theme.textTheme.bodySmall?.copyWith(
                          color: colors.onSurfaceVariant,
                        ),
                      ),
                    if (stacked)
                      Text(
                        value!,
                        style: theme.textTheme.labelLarge?.copyWith(
                          color: colors.primary,
                        ),
                      ),
                  ],
                ),
              ),
              if (value != null && !stacked) ...[
                const SizedBox(width: 6),
                ConstrainedBox(
                  constraints: BoxConstraints(
                    maxWidth: MediaQuery.sizeOf(context).width * .28,
                  ),
                  child: Text(
                    value!,
                    textAlign: TextAlign.end,
                    style: theme.textTheme.labelLarge?.copyWith(
                      color: colors.primary,
                    ),
                  ),
                ),
              ],
              if (trailing != null)
                trailing!
              else if (onTap != null || onOpen != null)
                Icon(
                  Icons.chevron_right_rounded,
                  size: 15,
                  color: colors.onSurfaceVariant,
                ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Reusable grid for real media or albums once a data source is connected.
class GalleryGrid extends StatelessWidget {
  const GalleryGrid({
    super.key,
    required this.itemCount,
    required this.itemBuilder,
    this.columns = 3,
  });
  final int itemCount;
  final IndexedWidgetBuilder itemBuilder;
  final int columns;
  @override
  Widget build(BuildContext context) => GridView.builder(
    padding: const EdgeInsets.symmetric(horizontal: 2),
    gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
      crossAxisCount: columns,
      crossAxisSpacing: 2,
      mainAxisSpacing: 2,
    ),
    itemCount: itemCount,
    itemBuilder: itemBuilder,
  );
}

/// Shared loading presentation for a future asynchronous media source.
class GalleryLoadingState extends StatelessWidget {
  const GalleryLoadingState({super.key});

  @override
  Widget build(BuildContext context) => Semantics(
    label: context.l10n.loadingGallery,
    child: Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          const SizedBox.square(
            dimension: 24,
            child: CircularProgressIndicator(strokeWidth: 2),
          ),
          const SizedBox(height: NuviaTokens.gap),
          Text(
            context.l10n.loadingYourGallery,
            style: Theme.of(context).textTheme.bodyMedium,
          ),
        ],
      ),
    ),
  );
}

/// Displays a supplied thumbnail without loading or decoding original media.
class MediaTile extends StatelessWidget {
  const MediaTile({super.key, required this.thumbnail, required this.label});
  final Widget thumbnail;
  final String label;

  @override
  Widget build(BuildContext context) => Semantics(
    label: label,
    child: ClipRect(child: SizedBox.expand(child: thumbnail)),
  );
}

class SettingsSection extends StatelessWidget {
  const SettingsSection({
    super.key,
    required this.title,
    required this.children,
  });

  final String title;
  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Padding(
      padding: const EdgeInsets.fromLTRB(
        NuviaTokens.gutter,
        12,
        NuviaTokens.gutter,
        8,
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Semantics(
            header: true,
            child: Text(title, style: theme.textTheme.titleSmall),
          ),
          const SizedBox(height: 6),
          const Divider(),
          Material(
            type: MaterialType.transparency,
            child: Column(
              children: [
                for (final child in children) ...[child, const Divider()],
              ],
            ),
          ),
        ],
      ),
    );
  }
}
