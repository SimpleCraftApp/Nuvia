import 'package:flutter/material.dart';
import 'package:nuvia/app/theme.dart';
import 'package:nuvia/screens/nuvia_pro.dart';
import 'package:nuvia/widgets/nuvia_wordmark.dart';

void main() {
  const appearance = String.fromEnvironment('NUVIA_PRO_PREVIEW_THEME');
  runApp(
    MaterialApp(
      theme: NuviaTheme.build(
        appearance == 'light' ? Brightness.light : Brightness.dark,
        amoled: appearance == 'amoled',
      ),
      home: const _SupporterDesignPreview(),
    ),
  );
}

class _SupporterDesignPreview extends StatelessWidget {
  const _SupporterDesignPreview();

  static const palettes = [
    ('Champagne', Color(0xffead0a0), Color(0xff362b20)),
    ('Bronze', Color(0xffe0b596), Color(0xff37251f)),
    ('Rose champagne', Color(0xffe7c3bd), Color(0xff3a292e)),
  ];

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final muted = theme.colorScheme.onSurfaceVariant;
    return Scaffold(
      appBar: AppBar(
        title: const Text('Nuvia Pro · Design preview'),
        scrolledUnderElevation: 0,
        surfaceTintColor: Colors.transparent,
        backgroundColor: theme.scaffoldBackgroundColor,
      ),
      body: SafeArea(
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 510),
            child: ListView(
              padding: const EdgeInsets.all(24),
              children: [
                TweenAnimationBuilder<double>(
                  duration: NuviaMotion.duration(
                    NuviaMotion.reduced(context, false),
                    NuviaMotion.navigation,
                  ),
                  curve: NuviaMotion.settle,
                  tween: Tween(begin: .94, end: 1),
                  builder:
                      (_, value, child) =>
                          Transform.scale(scale: value, child: child),
                  child: const Center(child: SupporterEmblem()),
                ),
                const SizedBox(height: 22),
                Text(
                  'Thank you for your support.',
                  textAlign: TextAlign.center,
                  style: theme.textTheme.displaySmall?.copyWith(
                    height: 1.08,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                const SizedBox(height: 14),
                Text(
                  'You’re helping us continue creating beautiful, private and thoughtfully crafted software.',
                  textAlign: TextAlign.center,
                  style: theme.textTheme.bodyLarge?.copyWith(color: muted),
                ),
                const SizedBox(height: 16),
                Text(
                  'Pro supporter',
                  textAlign: TextAlign.center,
                  style: theme.textTheme.titleSmall,
                ),
                const SizedBox(height: 6),
                Text(
                  'With appreciation, SimpleCraft.',
                  textAlign: TextAlign.center,
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: muted,
                    fontStyle: FontStyle.italic,
                  ),
                ),
                const SizedBox(height: 30),
                Text(
                  'Proposed supporter icons and accents',
                  style: theme.textTheme.titleMedium,
                ),
                const SizedBox(height: 16),
                for (final (label, foreground, background) in palettes)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 12),
                    child: Row(
                      children: [
                        Container(
                          width: 52,
                          height: 52,
                          decoration: BoxDecoration(
                            color: background,
                            borderRadius: BorderRadius.circular(14),
                          ),
                          child: Center(
                            child: NuviaVeilMark(color: foreground),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(child: Text(label)),
                        DecoratedBox(
                          decoration: BoxDecoration(
                            color: foreground,
                            shape: BoxShape.circle,
                          ),
                          child: const SizedBox.square(dimension: 20),
                        ),
                      ],
                    ),
                  ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
