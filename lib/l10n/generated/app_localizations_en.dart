// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for English (`en`).
class AppLocalizationsEn extends AppLocalizations {
  AppLocalizationsEn([String locale = 'en']) : super(locale);

  @override
  String get language => 'Language';

  @override
  String get systemDefault => 'System default';

  @override
  String get appDisplayLanguage => 'App display language';

  @override
  String get searchLanguages => 'Search languages';

  @override
  String get noMatchingLanguages => 'No matching languages';

  @override
  String get settings => 'Settings';

  @override
  String get videoPlayback => 'Video playback';

  @override
  String get privacySecurity => 'Privacy & security';

  @override
  String get privateVault => 'Private Vault';

  @override
  String get privateVaultSettings =>
      'Vault credential, biometrics and screen protection';

  @override
  String get appLock => 'App Lock';

  @override
  String get appLockSettings => 'Unlocking, automatic lock and recent apps';

  @override
  String get storageBackup => 'Storage & backup';

  @override
  String get recycleBin => 'Recycle Bin';

  @override
  String get reviewTrashedMedia => 'Review and restore trashed media';

  @override
  String get duplicateFinder => 'Duplicate finder';

  @override
  String get compareExactFiles => 'Compare files for exact matches';

  @override
  String get encryptedBackup => 'Encrypted backup';

  @override
  String get backupVaultMedia => 'Back up, verify or transfer your vault';

  @override
  String get preferences => 'Preferences';

  @override
  String get performanceDiagnostics => 'Performance diagnostics';

  @override
  String get resetPreferences => 'Reset preferences';

  @override
  String get restoreAppearanceDefaults =>
      'Restore appearance and gallery defaults';

  @override
  String get photos => 'Photos';

  @override
  String get albums => 'Albums';

  @override
  String get favorites => 'Favorites';

  @override
  String get mediaManagementAccess => 'Media management access';

  @override
  String get mediaManagementDescription =>
      'Allow Nuvia to manage photos and videos without repeated system confirmation prompts. Nuvia will still ask before deleting your media.';

  @override
  String get accessAllowed => 'Allowed';

  @override
  String get accessNotAllowed => 'Not allowed';

  @override
  String get unavailable => 'Unavailable';

  @override
  String get accessRequiresAndroid12 => 'Requires Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android media management settings are unavailable.';

  @override
  String get movingToBin => 'Moving to bin…';

  @override
  String get deleting => 'Deleting…';

  @override
  String get restoring => 'Restoring…';

  @override
  String get movedToBin => 'Moved to Recycle Bin.';

  @override
  String get permanentlyDeleted => 'Permanently deleted.';

  @override
  String get restored => 'Restored.';

  @override
  String get noChangesMade => 'No changes made.';

  @override
  String get trashFailed => 'Couldn’t move the selected items to the bin.';

  @override
  String get deleteFailed => 'Couldn’t delete the selected items.';

  @override
  String get restoreFailed => 'Couldn’t restore the selected items.';

  @override
  String get confirmEmptyBin => 'Empty Recycle Bin?';

  @override
  String get confirmDeletePermanently => 'Delete permanently?';

  @override
  String get confirmMoveToBin => 'Move to Recycle Bin?';

  @override
  String get deletePermanently => 'Delete permanently';

  @override
  String get moveToBin => 'Move to bin';

  @override
  String get restore => 'Restore';

  @override
  String get cancel => 'Cancel';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Permanently delete accessible trashed media, up to $limitString items per confirmation. These items cannot be restored.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'These items will be permanently deleted and cannot be restored from the Recycle Bin.',
      one:
          'This item will be permanently deleted and cannot be restored from the Recycle Bin.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'You can restore these items from the Recycle Bin before they expire.',
      one: 'You can restore this item from the Recycle Bin before it expires.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Expires $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString selected';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString photos',
      one: '1 photo',
    );
    return '$_temp0';
  }

  @override
  String videoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString videos',
      one: '1 video',
    );
    return '$_temp0';
  }

  @override
  String itemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString items',
      one: '1 item',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Accent color';

  @override
  String get customColor => 'Custom color';

  @override
  String get general => 'General';

  @override
  String get interfaceFont => 'Interface font';

  @override
  String get interfaceScale => 'Interface scale';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Adjust the size of interface elements.';

  @override
  String get navigationBar => 'Navigation Bar';

  @override
  String get glassSizeAndPosition => 'Glass, size and position';

  @override
  String get theme => 'Theme';

  @override
  String get galleryAppearance => 'Gallery appearance';

  @override
  String get animations => 'Animations';

  @override
  String get interfaceMotion => 'Interface motion';

  @override
  String get hapticFeedback => 'Haptic feedback';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Feel subtle vibrations during interactions.';

  @override
  String get gallery => 'Gallery';

  @override
  String get photoGrid => 'Photo grid';

  @override
  String get columnsPerRow => 'Columns per row';

  @override
  String get albumGrid => 'Album grid';

  @override
  String get albumCoverSize => 'Album cover size';

  @override
  String get defaultTab => 'Default tab';

  @override
  String get opensOnLaunch => 'Opens on launch';

  @override
  String get defaultSorting => 'Default sorting';

  @override
  String get timelineGrouping => 'Timeline grouping';

  @override
  String get galleryLabels => 'Gallery labels';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'Filenames, badges and date headings';

  @override
  String get moveToRecycleBin => 'Move to Recycle Bin';

  @override
  String get searchPhotos => 'Search photos';

  @override
  String get closeSearch => 'Close search';

  @override
  String get clearSearch => 'Clear search';

  @override
  String get galleryOptions => 'Gallery options';

  @override
  String get closeGalleryOptions => 'Close gallery options';

  @override
  String get sortBy => 'Sort by';

  @override
  String get sortDetails => 'Sort details';

  @override
  String get groupBy => 'Group by';

  @override
  String get gridColumns => 'Grid columns';

  @override
  String get selectAll => 'Select all';

  @override
  String removeMedia(String items) {
    return 'Remove $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString selected items',
      one: '1 selected item',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size available';
  }

  @override
  String storagePhotoSize(String size) {
    return 'Photos $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'Videos $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'Other used $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$used of $total used · $available available';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache cleared. $size freed on disk.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk on disk · $memory in memory';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size in verified copies';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString files · $size each',
      one: '1 file · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => 'Could not save this preference.';

  @override
  String get playbackSpeed => 'Playback speed';

  @override
  String get removeLocationOnShare => 'Remove location on share';

  @override
  String get videoDefaults => 'Video defaults';

  @override
  String get unavailableTapToTryAgain => 'Unavailable. Tap to try again.';

  @override
  String get loading => 'Loading…';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Shares JPEG copies with metadata removed. Other formats are blocked.';

  @override
  String get autoplayVideos => 'Autoplay videos';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Play when opened in the public gallery';

  @override
  String get startMuted => 'Start muted';

  @override
  String get openVideosWithSoundOff => 'Open videos with sound off';

  @override
  String get rememberPosition => 'Remember position';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Resume recent public videos where you left off';

  @override
  String get cropToFill => 'Crop to fill';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Fill the screen instead of fitting the entire frame';

  @override
  String get repeatVideos => 'Repeat videos';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Replay the current video when it ends';

  @override
  String feedbackInstructions(String address) {
    return 'Open your email app and write to $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Version $version · Build $build';
  }

  @override
  String get sendFeedback => 'Send feedback';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'Email is unavailable on this device.';

  @override
  String get close => 'Close';

  @override
  String get madeWithBySimpleCraft => 'Made with ❤️ by SimpleCraft.';

  @override
  String get aboutNuvia => 'About Nuvia';

  @override
  String get nuviaLogo => 'Nuvia logo';

  @override
  String get openSourceLicenses => 'Open source licenses';
}
