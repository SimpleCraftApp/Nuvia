import 'package:flutter/material.dart';

import '../l10n/localization.dart';
import 'about_nuvia.dart';

Color _champagne(BuildContext context) =>
    Theme.of(context).brightness == Brightness.dark
        ? const Color(0xffead0a0)
        : const Color(0xff765322);

class ProBadge extends StatelessWidget {
  const ProBadge({super.key, this.compact = false});
  final bool compact;

  @override
  Widget build(BuildContext context) {
    final strings = context.l10n;
    final gold = _champagne(context);
    return Tooltip(
      message: strings.proSupport,
      excludeFromSemantics: true,
      child: Semantics(
        label: strings.proSupport,
        button: true,
        child: InkWell(
          borderRadius: BorderRadius.circular(24),
          onTap:
              () => Navigator.of(context).push<void>(
                MaterialPageRoute(builder: (_) => const NuviaProPage()),
              ),
          child: ConstrainedBox(
            constraints: const BoxConstraints(minHeight: 48, minWidth: 48),
            child: Center(
              widthFactor: 1,
              child: ExcludeSemantics(
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    color: gold.withValues(alpha: 0.10),
                    borderRadius: BorderRadius.circular(24),
                  ),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 10,
                      vertical: 4,
                    ),
                    child: Text(
                      compact ? 'PRO' : 'Nuvia Pro',
                      maxLines: 1,
                      style: Theme.of(context).textTheme.labelMedium?.copyWith(
                        color: gold,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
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

class NuviaProPage extends StatelessWidget {
  const NuviaProPage({super.key});

  @override
  Widget build(BuildContext context) {
    final strings = context.l10n;
    final theme = Theme.of(context);
    final gold = _champagne(context);
    final benefits = [
      (
        Icons.favorite_border_rounded,
        strings.proIndependent,
        strings.proIndependentBody,
      ),
      (Icons.music_off_outlined, strings.proAdFree, strings.proAdFreeBody),
      (
        Icons.palette_outlined,
        strings.proPersonalization,
        strings.proPersonalizationBody,
      ),
      (
        Icons.workspace_premium_outlined,
        strings.proRecognition,
        strings.proRecognitionBody,
      ),
    ];
    return Scaffold(
      appBar: AppBar(title: const Text('Nuvia Pro')),
      body: SafeArea(
        top: false,
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 580),
            child: ListView(
              padding: const EdgeInsetsDirectional.fromSTEB(24, 28, 24, 24),
              children: [
                Align(
                  alignment: AlignmentDirectional.centerStart,
                  child: Icon(
                    Icons.workspace_premium_outlined,
                    size: 32,
                    color: gold,
                  ),
                ),
                const SizedBox(height: 20),
                Semantics(
                  header: true,
                  child: Text(
                    strings.proHeadline,
                    style: theme.textTheme.headlineLarge,
                  ),
                ),
                const SizedBox(height: 16),
                Text(strings.proIntro, style: theme.textTheme.bodyLarge),
                const SizedBox(height: 12),
                Text(strings.proPurpose, style: theme.textTheme.bodyMedium),
                const SizedBox(height: 24),
                for (final (icon, title, body) in benefits) ...[
                  const Divider(height: 1),
                  Padding(
                    padding: const EdgeInsets.symmetric(vertical: 14),
                    child: Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Icon(icon, color: gold, size: 22),
                        const SizedBox(width: 14),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(title, style: theme.textTheme.titleMedium),
                              const SizedBox(height: 4),
                              Text(body, style: theme.textTheme.bodyMedium),
                            ],
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
                const Divider(height: 1),
                const SizedBox(height: 24),
                FilledButton(onPressed: null, child: Text(strings.proSupport)),
                const SizedBox(height: 8),
                Text(strings.proUnavailable, textAlign: TextAlign.center),
                const SizedBox(height: 12),
                Text(strings.proPurchaseInfo, textAlign: TextAlign.center),
                const SizedBox(height: 8),
                Text(strings.proOptional, textAlign: TextAlign.center),
                const SizedBox(height: 12),
                Wrap(
                  alignment: WrapAlignment.center,
                  children: [
                    TextButton(
                      onPressed: null,
                      child: Text(strings.proRestore),
                    ),
                    TextButton(
                      onPressed: () => openPrivacyPolicy(context),
                      child: Text(strings.privacyPolicy),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
