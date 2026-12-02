import '../l10n/localization.dart';
import 'package:flutter/material.dart';
import '../app/theme.dart';
import 'package:flutter/services.dart';
import '../widgets/common.dart';
import '../widgets/v4_picker.dart';

class AboutSection extends StatefulWidget {
  const AboutSection({super.key});
  @override
  State<AboutSection> createState() => _AboutSectionState();
}

class _AboutSectionState extends State<AboutSection> {
  static const channel = MethodChannel('com.aylinlabs.nuvia/platform');
  late final info = _readInfo();

  Future<Map<String, dynamic>> _readInfo() async {
    try {
      return await channel.invokeMapMethod<String, dynamic>('aboutNuvia') ?? {};
    } on Exception {
      return {};
    }
  }

  Future<void> _feedback() async {
    try {
      if (await channel.invokeMethod<bool>('composeFeedback') == true) return;
    } on Exception {
      // Show the configured address when there is no email handler.
    }
    final address = (await info)['support'] as String?;
    if (!mounted) return;
    await NuviaMotion.dialog<void>(
      context: context,
      builder:
          (context) => AlertDialog(
            title: Text(context.l10n.sendFeedback),
            content:
                address == null
                    ? Text(context.l10n.emailIsUnavailableOnThisDevice)
                    : SelectableText(
                      context.l10n.feedbackInstructions(address),
                    ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(context),
                child: Text(context.l10n.close),
              ),
            ],
          ),
    );
  }

  Future<void> _about(BuildContext anchor) async {
    final details = await info;
    if (!anchor.mounted) return;
    final icon = details['icon'];
    final version = details['version'];
    final build = details['build'];
    await showV4Picker<void>(
      anchor: anchor,
      builder:
          (context) => V4Picker(
            title: context.l10n.aboutNuvia,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const SizedBox(height: 10),
                if (icon is Uint8List)
                  Image.memory(
                    icon,
                    width: 62,
                    height: 62,
                    semanticLabel: context.l10n.nuviaLogo,
                  ),
                const SizedBox(height: 7),
                Text('Nuvia', style: Theme.of(context).textTheme.headlineSmall),
                if (version != null)
                  Text(
                    context.l10n.aboutVersion(
                      version.toString(),
                      build.toString(),
                    ),
                  ),
                const SizedBox(height: 9),
                Text(context.l10n.madeWithBySimpleCraft),
                const SizedBox(height: 14),
                const Divider(height: 1),
                SettingsRow(
                  icon: Icons.description_outlined,
                  title: context.l10n.openSourceLicenses,
                  onTap:
                      () => showLicensePage(
                        context: context,
                        applicationName: 'Nuvia',
                        applicationVersion: version as String?,
                        applicationIcon:
                            icon is Uint8List
                                ? Image.memory(icon, width: 48, height: 48)
                                : null,
                      ),
                ),
                const Divider(height: 1),
                SettingsRow(
                  icon: Icons.chat_bubble_outline_rounded,
                  title: context.l10n.sendFeedback,
                  onTap: _feedback,
                ),
              ],
            ),
          ),
    );
  }

  @override
  Widget build(BuildContext context) => SettingsSection(
    title: context.l10n.about,
    children: [
      SettingsRow(
        icon: Icons.chat_bubble_outline_rounded,
        title: context.l10n.sendFeedback,
        subtitle: context.l10n.writeToSimpleCraft,
        onTap: _feedback,
      ),
      SettingsRow(
        icon: Icons.privacy_tip_outlined,
        title: context.l10n.privacyInformation,
        onTap: () {
          NuviaMotion.dialog<void>(
            context: context,
            builder:
                (context) => AlertDialog(
                  title: Text(context.l10n.yourPrivacy),
                  content: SingleChildScrollView(
                    child: Text(
                      context.l10n.nuviaBrowsesThePhotosAndVideosAndroidAllows,
                    ),
                  ),
                  actions: [
                    TextButton(
                      onPressed: () => Navigator.pop(context),
                      child: Text(context.l10n.close),
                    ),
                  ],
                ),
          );
        },
      ),
      FutureBuilder<Map<String, dynamic>>(
        future: info,
        builder:
            (context, snapshot) => SettingsRow(
              icon: Icons.info_outline_rounded,
              title: context.l10n.aboutNuvia,
              subtitle: context.l10n.versionAndLicenses,
              value: snapshot.data?['version'] as String?,
              onOpen: _about,
            ),
      ),
    ],
  );
}
