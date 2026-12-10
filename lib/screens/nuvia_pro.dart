import 'package:flutter/material.dart';

import '../l10n/localization.dart';
import '../app/theme.dart';
import '../app/pro_support.dart';
import '../widgets/nuvia_wordmark.dart';
import 'about_nuvia.dart';

Color _champagne(BuildContext context) =>
    Theme.of(context).brightness == Brightness.dark
        ? const Color(0xffead0a0)
        : const Color(0xff765322);

class ProBadge extends StatelessWidget {
  const ProBadge({super.key, this.compact = false, this.reduceMotion = false});
  final bool compact;
  final bool reduceMotion;

  @override
  Widget build(BuildContext context) => ValueListenableBuilder(
    valueListenable: ProSupport.status,
    builder: (context, status, _) => _badge(context, status.owned),
  );

  Widget _badge(BuildContext context, bool owned) {
    final strings = context.l10n;
    final gold = _champagne(context);
    final label = owned ? strings.proRecognition : strings.proSupport;
    return Tooltip(
      message: label,
      excludeFromSemantics: true,
      child: Semantics(
        container: true,
        label: label,
        button: true,
        child: InkWell(
          borderRadius: BorderRadius.circular(24),
          onTap:
              () => Navigator.of(context).push<void>(
                PageRouteBuilder<void>(
                  pageBuilder: (_, __, ___) => const NuviaProPage(),
                  transitionDuration: NuviaMotion.duration(
                    NuviaMotion.reduced(context, reduceMotion),
                    NuviaMotion.navigation,
                  ),
                  reverseTransitionDuration: NuviaMotion.duration(
                    NuviaMotion.reduced(context, reduceMotion),
                    NuviaMotion.reflow,
                  ),
                  transitionsBuilder:
                      (_, animation, __, child) => FadeTransition(
                        opacity: animation.drive(
                          CurveTween(curve: NuviaMotion.settle),
                        ),
                        child: SlideTransition(
                          position: animation.drive(
                            Tween(
                              begin: const Offset(0, .025),
                              end: Offset.zero,
                            ).chain(CurveTween(curve: NuviaMotion.settle)),
                          ),
                          child: child,
                        ),
                      ),
                ),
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
                      owned && compact
                          ? '✓ PRO'
                          : compact
                          ? 'PRO'
                          : 'Nuvia Pro',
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

class SupporterEmblem extends StatelessWidget {
  const SupporterEmblem({super.key});

  @override
  Widget build(BuildContext context) {
    final gold = _champagne(context);
    return ExcludeSemantics(
      child: SizedBox.square(
        dimension: 76,
        child: DecoratedBox(
          decoration: BoxDecoration(
            shape: BoxShape.circle,
            color: gold.withValues(alpha: .08),
            border: Border.all(color: gold.withValues(alpha: .38)),
          ),
          child: Center(child: NuviaVeilMark(color: gold)),
        ),
      ),
    );
  }
}

class NuviaProPage extends StatefulWidget {
  const NuviaProPage({super.key});

  @override
  State<NuviaProPage> createState() => _NuviaProPageState();
}

class _NuviaProPageState extends State<NuviaProPage> {
  @override
  void initState() {
    super.initState();
    ProSupport.request('open');
  }

  @override
  Widget build(BuildContext context) => ValueListenableBuilder(
    valueListenable: ProSupport.status,
    builder: (context, status, _) => _page(context, status),
  );

  Widget _page(BuildContext context, ProStatus status) {
    final strings = context.l10n;
    final theme = Theme.of(context);
    final gold = _champagne(context);
    final muted = theme.colorScheme.onSurfaceVariant;
    final title = theme.textTheme.displaySmall?.copyWith(
      fontWeight: FontWeight.w700,
      height: 1.08,
    );
    final headline = strings.proHeadline;
    final headlineParts = headline.split('|');
    final benefits = [
      (
        Icons.favorite_border_rounded,
        strings.proIndependent,
        strings.proIndependentBody,
      ),
      (Icons.block_rounded, strings.proAdFree, strings.proAdFreeBody),
      (
        Icons.palette_outlined,
        strings.proPersonalization,
        strings.proPersonalizationBody,
      ),
      (
        Icons.verified_outlined,
        strings.proRecognition,
        strings.proRecognitionBody,
      ),
    ];
    return Scaffold(
      appBar: AppBar(
        title: const Text('Nuvia Pro'),
        elevation: 0,
        scrolledUnderElevation: 0,
        surfaceTintColor: Colors.transparent,
        backgroundColor: theme.scaffoldBackgroundColor,
      ),
      body:
          status.owned
              ? _appreciation(context, status)
              : SafeArea(
                top: false,
                child: Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 528),
                    child: ListView(
                      padding: const EdgeInsetsDirectional.fromSTEB(
                        24,
                        22,
                        24,
                        28,
                      ),
                      children: [
                        const Center(child: SupporterEmblem()),
                        const SizedBox(height: 22),
                        Semantics(
                          header: true,
                          child: Text.rich(
                            TextSpan(
                              children: [
                                if (headlineParts.length != 3)
                                  TextSpan(text: headline)
                                else
                                  for (final (index, part)
                                      in headlineParts.indexed)
                                    TextSpan(
                                      text: part,
                                      style:
                                          index == 1
                                              ? TextStyle(color: gold)
                                              : null,
                                    ),
                              ],
                            ),
                            style: title,
                            textAlign: TextAlign.center,
                          ),
                        ),
                        const SizedBox(height: 14),
                        Text(
                          strings.proIntro,
                          textAlign: TextAlign.center,
                          style: theme.textTheme.bodyLarge?.copyWith(
                            color: muted,
                            height: 1.45,
                          ),
                        ),
                        const SizedBox(height: 30),
                        for (final (icon, label, body) in benefits)
                          Padding(
                            padding: const EdgeInsets.only(bottom: 15),
                            child: Row(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Container(
                                  width: 36,
                                  height: 36,
                                  decoration: BoxDecoration(
                                    color: gold.withValues(alpha: .09),
                                    borderRadius: BorderRadius.circular(11),
                                  ),
                                  child: Icon(icon, color: gold, size: 19),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        label,
                                        style: theme.textTheme.titleSmall
                                            ?.copyWith(
                                              fontWeight: FontWeight.w700,
                                            ),
                                      ),
                                      const SizedBox(height: 3),
                                      Text(
                                        body,
                                        style: theme.textTheme.bodyMedium
                                            ?.copyWith(color: muted),
                                      ),
                                    ],
                                  ),
                                ),
                              ],
                            ),
                          ),
                        const SizedBox(height: 12),
                        FilledButton(
                          onPressed:
                              status.canBuy
                                  ? () => ProSupport.request(
                                    'purchase',
                                    status.price,
                                  )
                                  : null,
                          style: FilledButton.styleFrom(
                            minimumSize: const Size(0, 52),
                            backgroundColor: const Color(0xffead0a0),
                            foregroundColor: const Color(0xff322313),
                            disabledBackgroundColor: gold.withValues(
                              alpha: .18,
                            ),
                            disabledForegroundColor: gold,
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(16),
                            ),
                          ),
                          child: Text(
                            status.canBuy
                                ? "${strings.proSupport} · ${status.price}"
                                : strings.proSupport,
                          ),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          _message(context, status),
                          textAlign: TextAlign.center,
                          style: theme.textTheme.bodySmall?.copyWith(
                            color: muted,
                          ),
                        ),
                        const SizedBox(height: 12),
                        Text(
                          strings.proPurchaseInfo,
                          textAlign: TextAlign.center,
                          style: theme.textTheme.bodySmall?.copyWith(
                            color: muted,
                          ),
                        ),
                        const SizedBox(height: 6),
                        Wrap(
                          alignment: WrapAlignment.center,
                          spacing: 4,
                          children: [
                            TextButton(
                              onPressed:
                                  status.canRestore
                                      ? () => ProSupport.request('restore')
                                      : null,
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

  String _message(BuildContext context, ProStatus status) {
    final t = context.l10n;
    return switch (status.phase) {
      'Ready' => '',
      'Initializing' || 'Verifying' => t.proChecking,
      'Purchasing' => t.proCheckout,
      'Pending' => t.proPending,
      'Restoring' => t.proRestoring,
      'Restored' => t.proRestored,
      'NoPurchase' => t.proNoPurchase,
      'Canceled' => t.proCanceled,
      'Failed' => t.proFailed,
      'AcknowledgmentPending' => t.proFinalizing,
      'OwnershipUnconfirmed' => t.proUnconfirmed,
      'Unavailable' when status.configured => t.proFailed,
      _ => t.proUnavailable,
    };
  }

  Widget _appreciation(BuildContext context, ProStatus status) {
    final t = context.l10n;
    final theme = Theme.of(context);
    final muted = theme.colorScheme.onSurfaceVariant;
    return SafeArea(
      top: false,
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 528),
          child: ListView(
            padding: const EdgeInsets.all(24),
            children: [
              const Center(child: SupporterEmblem()),
              const SizedBox(height: 22),
              Semantics(
                header: true,
                child: Text(
                  t.proThanks,
                  textAlign: TextAlign.center,
                  style: theme.textTheme.displaySmall?.copyWith(
                    fontWeight: FontWeight.w700,
                    height: 1.08,
                  ),
                ),
              ),
              const SizedBox(height: 14),
              Text(
                t.proThanksBody,
                textAlign: TextAlign.center,
                style: theme.textTheme.bodyLarge?.copyWith(color: muted),
              ),
              const SizedBox(height: 16),
              Text(
                t.proRecognition,
                textAlign: TextAlign.center,
                style: theme.textTheme.titleSmall,
              ),
              const SizedBox(height: 6),
              Text(
                t.proSignoff,
                textAlign: TextAlign.center,
                style: theme.textTheme.bodySmall?.copyWith(
                  color: muted,
                  fontStyle: FontStyle.italic,
                ),
              ),
              if (const {
                'Restoring',
                'Restored',
                'AcknowledgmentPending',
                'OwnershipUnconfirmed',
              }.contains(status.phase))
                Padding(
                  padding: const EdgeInsets.only(top: 12),
                  child: Semantics(
                    liveRegion: true,
                    child: Text(
                      _message(context, status),
                      textAlign: TextAlign.center,
                    ),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}
