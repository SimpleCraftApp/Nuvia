import 'package:flutter/material.dart';

import '../app/preferences.dart';
import '../l10n/localization.dart';
import '../widgets/common.dart';
import '../widgets/v4_picker.dart';

const _autonyms = {
  'en': 'English',
  'hi': 'हिन्दी',
  'bn': 'বাংলা',
  'ta': 'தமிழ்',
  'es': 'Español',
  'pt-BR': 'Português (Brasil)',
  'fr': 'Français',
  'it': 'Italiano',
  'de': 'Deutsch',
  'ru': 'Русский',
  'ar': 'العربية',
  'id': 'Bahasa Indonesia',
  'ja': '日本語',
  'ko': '한국어',
  'zh-Hans': '简体中文',
  'zh-Hant': '繁體中文',
};

const _englishNames = {
  'hi': 'Hindi',
  'bn': 'Bengali',
  'ta': 'Tamil',
  'es': 'Spanish',
  'pt-BR': 'Brazilian Portuguese',
  'fr': 'French',
  'it': 'Italian',
  'de': 'German',
  'ru': 'Russian',
  'id': 'Indonesian',
  'ja': 'Japanese',
  'ko': 'Korean',
  'zh-Hans': 'Simplified Chinese',
  'zh-Hant': 'Traditional Chinese',
  'ar': 'Arabic',
};

class LanguagePreference extends StatelessWidget {
  const LanguagePreference({super.key, required this.preferences});

  final PreferencesController preferences;

  @override
  Widget build(BuildContext context) {
    final strings = context.l10n;
    final choices = {
      systemLanguageTag: strings.systemDefault,
      for (final locale in nuviaSupportedLocales)
        locale.toLanguageTag():
            _autonyms[locale.toLanguageTag()] ?? locale.toLanguageTag(),
    };
    return SettingsRow(
      icon: Icons.language_outlined,
      title: strings.language,
      subtitle: strings.appDisplayLanguage,
      value: choices[preferences.language] ?? strings.systemDefault,
      onOpen: (anchor) async {
        final selected = await showV4Picker<String>(
          anchor: anchor,
          preferences: preferences,
          waitForClose: true,
          builder:
              (_) => _LanguagePicker(
                choices: choices,
                current: preferences.language,
              ),
        );
        if (anchor.mounted && selected != null) {
          await preferences.setLanguage(selected);
        }
      },
    );
  }
}

class _LanguagePicker extends StatefulWidget {
  const _LanguagePicker({required this.choices, required this.current});

  final Map<String, String> choices;
  final String current;

  @override
  State<_LanguagePicker> createState() => _LanguagePickerState();
}

class _LanguagePickerState extends State<_LanguagePicker> {
  String _query = '';

  @override
  Widget build(BuildContext context) {
    final strings = context.l10n;
    final matches = Map.fromEntries(
      widget.choices.entries.where(
        (entry) =>
            entry.value.toLowerCase().contains(_query) ||
            entry.key.toLowerCase().contains(_query) ||
            (_englishNames[entry.key]?.toLowerCase().contains(_query) ?? false),
      ),
    );
    return V4Picker(
      title: strings.language,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          TextField(
            decoration: InputDecoration(
              labelText: strings.searchLanguages,
              prefixIcon: const Icon(Icons.search_rounded),
            ),
            onChanged:
                (value) => setState(() => _query = value.trim().toLowerCase()),
          ),
          const SizedBox(height: 8),
          if (matches.isEmpty)
            Text(strings.noMatchingLanguages)
          else
            V4Choices<String>(current: widget.current, choices: matches),
        ],
      ),
    );
  }
}
