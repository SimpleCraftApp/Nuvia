import 'package:flutter/material.dart';

void main() => runApp(const SupporterDesignPreview());

class SupporterDesignPreview extends StatelessWidget {
  const SupporterDesignPreview({super.key});

  static const gold = Color(0xffead0a0);

  @override
  Widget build(BuildContext context) => MaterialApp(
    theme: ThemeData.dark().copyWith(scaffoldBackgroundColor: Colors.black),
    home: Scaffold(
      appBar: AppBar(title: const Text('Nuvia Pro · Design preview')),
      body: SafeArea(
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 540),
            child: ListView(
              padding: const EdgeInsets.all(24),
              children: [
                TweenAnimationBuilder<double>(
                  duration:
                      MediaQuery.disableAnimationsOf(context)
                          ? Duration.zero
                          : const Duration(milliseconds: 240),
                  curve: Curves.easeOutCubic,
                  tween: Tween(begin: 0.94, end: 1),
                  builder:
                      (context, value, child) =>
                          Transform.scale(scale: value, child: child),
                  child: const Align(
                    alignment: AlignmentDirectional.centerStart,
                    child: Icon(
                      Icons.workspace_premium_outlined,
                      size: 38,
                      color: gold,
                    ),
                  ),
                ),
                const SizedBox(height: 24),
                const Text(
                  'Thank you for supporting Nuvia.',
                  style: TextStyle(fontSize: 34, fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 16),
                const Text(
                  'Your support helps us continue building software that puts people, privacy and quality first.',
                ),
                const SizedBox(height: 24),
                const Text('Pro supporter', style: TextStyle(color: gold)),
                const SizedBox(height: 12),
                const Text('With appreciation, SimpleCraft.'),
                const SizedBox(height: 28),
                const Divider(),
                const SizedBox(height: 16),
                const Text('Proposed accents'),
                const SizedBox(height: 12),
                const Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    Chip(
                      avatar: CircleAvatar(backgroundColor: gold),
                      label: Text('Champagne'),
                    ),
                    Chip(
                      avatar: CircleAvatar(backgroundColor: Color(0xffbea590)),
                      label: Text('Brushed bronze'),
                    ),
                    Chip(
                      avatar: CircleAvatar(backgroundColor: Color(0xffd9c0bc)),
                      label: Text('Rose champagne'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    ),
  );
}
