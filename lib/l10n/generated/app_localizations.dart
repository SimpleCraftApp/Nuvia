import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/intl.dart' as intl;

import 'app_localizations_en.dart';

// ignore_for_file: type=lint

/// Callers can lookup localized strings with an instance of AppLocalizations
/// returned by `AppLocalizations.of(context)`.
///
/// Applications need to include `AppLocalizations.delegate()` in their app's
/// `localizationDelegates` list, and the locales they support in the app's
/// `supportedLocales` list. For example:
///
/// ```dart
/// import 'generated/app_localizations.dart';
///
/// return MaterialApp(
///   localizationsDelegates: AppLocalizations.localizationsDelegates,
///   supportedLocales: AppLocalizations.supportedLocales,
///   home: MyApplicationHome(),
/// );
/// ```
///
/// ## Update pubspec.yaml
///
/// Please make sure to update your pubspec.yaml to include the following
/// packages:
///
/// ```yaml
/// dependencies:
///   # Internationalization support.
///   flutter_localizations:
///     sdk: flutter
///   intl: any # Use the pinned version from flutter_localizations
///
///   # Rest of dependencies
/// ```
///
/// ## iOS Applications
///
/// iOS applications define key application metadata, including supported
/// locales, in an Info.plist file that is built into the application bundle.
/// To configure the locales supported by your app, you’ll need to edit this
/// file.
///
/// First, open your project’s ios/Runner.xcworkspace Xcode workspace file.
/// Then, in the Project Navigator, open the Info.plist file under the Runner
/// project’s Runner folder.
///
/// Next, select the Information Property List item, select Add Item from the
/// Editor menu, then select Localizations from the pop-up menu.
///
/// Select and expand the newly-created Localizations item then, for each
/// locale your application supports, add a new item and select the locale
/// you wish to add from the pop-up menu in the Value field. This list should
/// be consistent with the languages listed in the AppLocalizations.supportedLocales
/// property.
abstract class AppLocalizations {
  AppLocalizations(String locale)
    : localeName = intl.Intl.canonicalizedLocale(locale.toString());

  final String localeName;

  static AppLocalizations? of(BuildContext context) {
    return Localizations.of<AppLocalizations>(context, AppLocalizations);
  }

  static const LocalizationsDelegate<AppLocalizations> delegate =
      _AppLocalizationsDelegate();

  /// A list of this localizations delegate along with the default localizations
  /// delegates.
  ///
  /// Returns a list of localizations delegates containing this delegate along with
  /// GlobalMaterialLocalizations.delegate, GlobalCupertinoLocalizations.delegate,
  /// and GlobalWidgetsLocalizations.delegate.
  ///
  /// Additional delegates can be added by appending to this list in
  /// MaterialApp. This list does not have to be used at all if a custom list
  /// of delegates is preferred or required.
  static const List<LocalizationsDelegate<dynamic>> localizationsDelegates =
      <LocalizationsDelegate<dynamic>>[
        delegate,
        GlobalMaterialLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
      ];

  /// A list of this localizations delegate's supported locales.
  static const List<Locale> supportedLocales = <Locale>[Locale('en')];

  /// No description provided for @language.
  ///
  /// In en, this message translates to:
  /// **'Language'**
  String get language;

  /// No description provided for @systemDefault.
  ///
  /// In en, this message translates to:
  /// **'System default'**
  String get systemDefault;

  /// No description provided for @appDisplayLanguage.
  ///
  /// In en, this message translates to:
  /// **'App display language'**
  String get appDisplayLanguage;

  /// No description provided for @searchLanguages.
  ///
  /// In en, this message translates to:
  /// **'Search languages'**
  String get searchLanguages;

  /// No description provided for @noMatchingLanguages.
  ///
  /// In en, this message translates to:
  /// **'No matching languages'**
  String get noMatchingLanguages;

  /// No description provided for @settings.
  ///
  /// In en, this message translates to:
  /// **'Settings'**
  String get settings;

  /// No description provided for @videoPlayback.
  ///
  /// In en, this message translates to:
  /// **'Video playback'**
  String get videoPlayback;

  /// No description provided for @privacySecurity.
  ///
  /// In en, this message translates to:
  /// **'Privacy & security'**
  String get privacySecurity;

  /// No description provided for @privateVault.
  ///
  /// In en, this message translates to:
  /// **'Private Vault'**
  String get privateVault;

  /// No description provided for @privateVaultSettings.
  ///
  /// In en, this message translates to:
  /// **'Vault credential, biometrics and screen protection'**
  String get privateVaultSettings;

  /// No description provided for @appLock.
  ///
  /// In en, this message translates to:
  /// **'App Lock'**
  String get appLock;

  /// No description provided for @appLockSettings.
  ///
  /// In en, this message translates to:
  /// **'Unlocking, automatic lock and recent apps'**
  String get appLockSettings;

  /// No description provided for @storageBackup.
  ///
  /// In en, this message translates to:
  /// **'Storage & backup'**
  String get storageBackup;

  /// No description provided for @recycleBin.
  ///
  /// In en, this message translates to:
  /// **'Recycle Bin'**
  String get recycleBin;

  /// No description provided for @reviewTrashedMedia.
  ///
  /// In en, this message translates to:
  /// **'Review and restore trashed media'**
  String get reviewTrashedMedia;

  /// No description provided for @duplicateFinder.
  ///
  /// In en, this message translates to:
  /// **'Duplicate finder'**
  String get duplicateFinder;

  /// No description provided for @compareExactFiles.
  ///
  /// In en, this message translates to:
  /// **'Compare files for exact matches'**
  String get compareExactFiles;

  /// No description provided for @encryptedBackup.
  ///
  /// In en, this message translates to:
  /// **'Encrypted backup'**
  String get encryptedBackup;

  /// No description provided for @backupVaultMedia.
  ///
  /// In en, this message translates to:
  /// **'Back up, verify or transfer your vault'**
  String get backupVaultMedia;

  /// No description provided for @preferences.
  ///
  /// In en, this message translates to:
  /// **'Preferences'**
  String get preferences;

  /// No description provided for @performanceDiagnostics.
  ///
  /// In en, this message translates to:
  /// **'Performance diagnostics'**
  String get performanceDiagnostics;

  /// No description provided for @resetPreferences.
  ///
  /// In en, this message translates to:
  /// **'Reset preferences'**
  String get resetPreferences;

  /// No description provided for @restoreAppearanceDefaults.
  ///
  /// In en, this message translates to:
  /// **'Restore appearance and gallery defaults'**
  String get restoreAppearanceDefaults;

  /// No description provided for @photos.
  ///
  /// In en, this message translates to:
  /// **'Photos'**
  String get photos;

  /// No description provided for @albums.
  ///
  /// In en, this message translates to:
  /// **'Albums'**
  String get albums;

  /// No description provided for @favorites.
  ///
  /// In en, this message translates to:
  /// **'Favorites'**
  String get favorites;

  /// No description provided for @mediaManagementAccess.
  ///
  /// In en, this message translates to:
  /// **'Media management access'**
  String get mediaManagementAccess;

  /// No description provided for @mediaManagementDescription.
  ///
  /// In en, this message translates to:
  /// **'Allow Nuvia to manage photos and videos without repeated system confirmation prompts. Nuvia will still ask before deleting your media.'**
  String get mediaManagementDescription;

  /// No description provided for @accessAllowed.
  ///
  /// In en, this message translates to:
  /// **'Allowed'**
  String get accessAllowed;

  /// No description provided for @accessNotAllowed.
  ///
  /// In en, this message translates to:
  /// **'Not allowed'**
  String get accessNotAllowed;

  /// No description provided for @unavailable.
  ///
  /// In en, this message translates to:
  /// **'Unavailable'**
  String get unavailable;

  /// No description provided for @accessRequiresAndroid12.
  ///
  /// In en, this message translates to:
  /// **'Requires Android 12'**
  String get accessRequiresAndroid12;

  /// No description provided for @mediaManagementUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Android media management settings are unavailable.'**
  String get mediaManagementUnavailable;

  /// No description provided for @movingToBin.
  ///
  /// In en, this message translates to:
  /// **'Moving to bin…'**
  String get movingToBin;

  /// No description provided for @deleting.
  ///
  /// In en, this message translates to:
  /// **'Deleting…'**
  String get deleting;

  /// No description provided for @restoring.
  ///
  /// In en, this message translates to:
  /// **'Restoring…'**
  String get restoring;

  /// No description provided for @movedToBin.
  ///
  /// In en, this message translates to:
  /// **'Moved to Recycle Bin.'**
  String get movedToBin;

  /// No description provided for @permanentlyDeleted.
  ///
  /// In en, this message translates to:
  /// **'Permanently deleted.'**
  String get permanentlyDeleted;

  /// No description provided for @restored.
  ///
  /// In en, this message translates to:
  /// **'Restored.'**
  String get restored;

  /// No description provided for @noChangesMade.
  ///
  /// In en, this message translates to:
  /// **'No changes made.'**
  String get noChangesMade;

  /// No description provided for @trashFailed.
  ///
  /// In en, this message translates to:
  /// **'Couldn’t move the selected items to the bin.'**
  String get trashFailed;

  /// No description provided for @deleteFailed.
  ///
  /// In en, this message translates to:
  /// **'Couldn’t delete the selected items.'**
  String get deleteFailed;

  /// No description provided for @restoreFailed.
  ///
  /// In en, this message translates to:
  /// **'Couldn’t restore the selected items.'**
  String get restoreFailed;

  /// No description provided for @confirmEmptyBin.
  ///
  /// In en, this message translates to:
  /// **'Empty Recycle Bin?'**
  String get confirmEmptyBin;

  /// No description provided for @confirmDeletePermanently.
  ///
  /// In en, this message translates to:
  /// **'Delete permanently?'**
  String get confirmDeletePermanently;

  /// No description provided for @confirmMoveToBin.
  ///
  /// In en, this message translates to:
  /// **'Move to Recycle Bin?'**
  String get confirmMoveToBin;

  /// No description provided for @deletePermanently.
  ///
  /// In en, this message translates to:
  /// **'Delete permanently'**
  String get deletePermanently;

  /// No description provided for @moveToBin.
  ///
  /// In en, this message translates to:
  /// **'Move to bin'**
  String get moveToBin;

  /// No description provided for @restore.
  ///
  /// In en, this message translates to:
  /// **'Restore'**
  String get restore;

  /// No description provided for @cancel.
  ///
  /// In en, this message translates to:
  /// **'Cancel'**
  String get cancel;

  /// No description provided for @emptyBinDescription.
  ///
  /// In en, this message translates to:
  /// **'Permanently delete accessible trashed media, up to {limit} items per confirmation. These items cannot be restored.'**
  String emptyBinDescription(int limit);

  /// No description provided for @deleteMediaDescription.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, one{This item will be permanently deleted and cannot be restored from the Recycle Bin.} other{These items will be permanently deleted and cannot be restored from the Recycle Bin.}}'**
  String deleteMediaDescription(int count);

  /// No description provided for @trashMediaDescription.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, one{You can restore this item from the Recycle Bin before it expires.} other{You can restore these items from the Recycle Bin before they expire.}}'**
  String trashMediaDescription(int count);

  /// No description provided for @expiresOn.
  ///
  /// In en, this message translates to:
  /// **'Expires {date}'**
  String expiresOn(String date);

  /// No description provided for @selectionCount.
  ///
  /// In en, this message translates to:
  /// **'{count} selected'**
  String selectionCount(int count);

  /// No description provided for @photoCount.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, one{1 photo} other{{count} photos}}'**
  String photoCount(int count);

  /// No description provided for @videoCount.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, one{1 video} other{{count} videos}}'**
  String videoCount(int count);

  /// No description provided for @itemCount.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, one{1 item} other{{count} items}}'**
  String itemCount(int count);

  /// No description provided for @accentColor.
  ///
  /// In en, this message translates to:
  /// **'Accent color'**
  String get accentColor;

  /// No description provided for @customColor.
  ///
  /// In en, this message translates to:
  /// **'Custom color'**
  String get customColor;

  /// No description provided for @general.
  ///
  /// In en, this message translates to:
  /// **'General'**
  String get general;

  /// No description provided for @interfaceFont.
  ///
  /// In en, this message translates to:
  /// **'Interface font'**
  String get interfaceFont;

  /// No description provided for @interfaceScale.
  ///
  /// In en, this message translates to:
  /// **'Interface scale'**
  String get interfaceScale;

  /// No description provided for @adjustTheSizeOfInterfaceElements.
  ///
  /// In en, this message translates to:
  /// **'Adjust the size of interface elements.'**
  String get adjustTheSizeOfInterfaceElements;

  /// No description provided for @navigationBar.
  ///
  /// In en, this message translates to:
  /// **'Navigation Bar'**
  String get navigationBar;

  /// No description provided for @glassSizeAndPosition.
  ///
  /// In en, this message translates to:
  /// **'Glass, size and position'**
  String get glassSizeAndPosition;

  /// No description provided for @theme.
  ///
  /// In en, this message translates to:
  /// **'Theme'**
  String get theme;

  /// No description provided for @galleryAppearance.
  ///
  /// In en, this message translates to:
  /// **'Gallery appearance'**
  String get galleryAppearance;

  /// No description provided for @animations.
  ///
  /// In en, this message translates to:
  /// **'Animations'**
  String get animations;

  /// No description provided for @interfaceMotion.
  ///
  /// In en, this message translates to:
  /// **'Interface motion'**
  String get interfaceMotion;

  /// No description provided for @hapticFeedback.
  ///
  /// In en, this message translates to:
  /// **'Haptic feedback'**
  String get hapticFeedback;

  /// No description provided for @feelSubtleVibrationsDuringInteractions.
  ///
  /// In en, this message translates to:
  /// **'Feel subtle vibrations during interactions.'**
  String get feelSubtleVibrationsDuringInteractions;

  /// No description provided for @gallery.
  ///
  /// In en, this message translates to:
  /// **'Gallery'**
  String get gallery;

  /// No description provided for @photoGrid.
  ///
  /// In en, this message translates to:
  /// **'Photo grid'**
  String get photoGrid;

  /// No description provided for @columnsPerRow.
  ///
  /// In en, this message translates to:
  /// **'Columns per row'**
  String get columnsPerRow;

  /// No description provided for @albumGrid.
  ///
  /// In en, this message translates to:
  /// **'Album grid'**
  String get albumGrid;

  /// No description provided for @albumCoverSize.
  ///
  /// In en, this message translates to:
  /// **'Album cover size'**
  String get albumCoverSize;

  /// No description provided for @defaultTab.
  ///
  /// In en, this message translates to:
  /// **'Default tab'**
  String get defaultTab;

  /// No description provided for @opensOnLaunch.
  ///
  /// In en, this message translates to:
  /// **'Opens on launch'**
  String get opensOnLaunch;

  /// No description provided for @defaultSorting.
  ///
  /// In en, this message translates to:
  /// **'Default sorting'**
  String get defaultSorting;

  /// No description provided for @timelineGrouping.
  ///
  /// In en, this message translates to:
  /// **'Timeline grouping'**
  String get timelineGrouping;

  /// No description provided for @galleryLabels.
  ///
  /// In en, this message translates to:
  /// **'Gallery labels'**
  String get galleryLabels;

  /// No description provided for @filenamesBadgesAndDateHeadings.
  ///
  /// In en, this message translates to:
  /// **'Filenames, badges and date headings'**
  String get filenamesBadgesAndDateHeadings;

  /// No description provided for @moveToRecycleBin.
  ///
  /// In en, this message translates to:
  /// **'Move to Recycle Bin'**
  String get moveToRecycleBin;

  /// No description provided for @searchPhotos.
  ///
  /// In en, this message translates to:
  /// **'Search photos'**
  String get searchPhotos;

  /// No description provided for @closeSearch.
  ///
  /// In en, this message translates to:
  /// **'Close search'**
  String get closeSearch;

  /// No description provided for @clearSearch.
  ///
  /// In en, this message translates to:
  /// **'Clear search'**
  String get clearSearch;

  /// No description provided for @galleryOptions.
  ///
  /// In en, this message translates to:
  /// **'Gallery options'**
  String get galleryOptions;

  /// No description provided for @closeGalleryOptions.
  ///
  /// In en, this message translates to:
  /// **'Close gallery options'**
  String get closeGalleryOptions;

  /// No description provided for @sortBy.
  ///
  /// In en, this message translates to:
  /// **'Sort by'**
  String get sortBy;

  /// No description provided for @sortDetails.
  ///
  /// In en, this message translates to:
  /// **'Sort details'**
  String get sortDetails;

  /// No description provided for @groupBy.
  ///
  /// In en, this message translates to:
  /// **'Group by'**
  String get groupBy;

  /// No description provided for @gridColumns.
  ///
  /// In en, this message translates to:
  /// **'Grid columns'**
  String get gridColumns;

  /// No description provided for @selectAll.
  ///
  /// In en, this message translates to:
  /// **'Select all'**
  String get selectAll;

  /// No description provided for @removeMedia.
  ///
  /// In en, this message translates to:
  /// **'Remove {items}'**
  String removeMedia(String items);

  /// No description provided for @selectedItemCount.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, one{1 selected item} other{{count} selected items}}'**
  String selectedItemCount(int count);

  /// No description provided for @sizeWithUnit.
  ///
  /// In en, this message translates to:
  /// **'{amount} {unit}'**
  String sizeWithUnit(String amount, String unit);

  /// No description provided for @storageAvailable.
  ///
  /// In en, this message translates to:
  /// **'{size} available'**
  String storageAvailable(String size);

  /// No description provided for @storagePhotoSize.
  ///
  /// In en, this message translates to:
  /// **'Photos {size}'**
  String storagePhotoSize(String size);

  /// No description provided for @storageVideoSize.
  ///
  /// In en, this message translates to:
  /// **'Videos {size}'**
  String storageVideoSize(String size);

  /// No description provided for @storageOtherSize.
  ///
  /// In en, this message translates to:
  /// **'Other used {size}'**
  String storageOtherSize(String size);

  /// No description provided for @storageUsage.
  ///
  /// In en, this message translates to:
  /// **'{used} of {total} used · {available} available'**
  String storageUsage(String used, String total, String available);

  /// No description provided for @cacheCleared.
  ///
  /// In en, this message translates to:
  /// **'Cache cleared. {size} freed on disk.'**
  String cacheCleared(String size);

  /// No description provided for @cacheBreakdown.
  ///
  /// In en, this message translates to:
  /// **'{disk} on disk · {memory} in memory'**
  String cacheBreakdown(String disk, String memory);

  /// No description provided for @verifiedCopiesSize.
  ///
  /// In en, this message translates to:
  /// **'{size} in verified copies'**
  String verifiedCopiesSize(String size);

  /// No description provided for @duplicateGroupSize.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, one{1 file · {size}} other{{count} files · {size} each}}'**
  String duplicateGroupSize(int count, String size);

  /// No description provided for @couldNotSaveThisPreference.
  ///
  /// In en, this message translates to:
  /// **'Could not save this preference.'**
  String get couldNotSaveThisPreference;

  /// No description provided for @playbackSpeed.
  ///
  /// In en, this message translates to:
  /// **'Playback speed'**
  String get playbackSpeed;

  /// No description provided for @removeLocationOnShare.
  ///
  /// In en, this message translates to:
  /// **'Remove location on share'**
  String get removeLocationOnShare;

  /// No description provided for @videoDefaults.
  ///
  /// In en, this message translates to:
  /// **'Video defaults'**
  String get videoDefaults;

  /// No description provided for @unavailableTapToTryAgain.
  ///
  /// In en, this message translates to:
  /// **'Unavailable. Tap to try again.'**
  String get unavailableTapToTryAgain;

  /// No description provided for @loading.
  ///
  /// In en, this message translates to:
  /// **'Loading…'**
  String get loading;

  /// No description provided for @sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked.
  ///
  /// In en, this message translates to:
  /// **'Shares JPEG copies with metadata removed. Other formats are blocked.'**
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked;

  /// No description provided for @autoplayVideos.
  ///
  /// In en, this message translates to:
  /// **'Autoplay videos'**
  String get autoplayVideos;

  /// No description provided for @playWhenOpenedInThePublicGallery.
  ///
  /// In en, this message translates to:
  /// **'Play when opened in the public gallery'**
  String get playWhenOpenedInThePublicGallery;

  /// No description provided for @startMuted.
  ///
  /// In en, this message translates to:
  /// **'Start muted'**
  String get startMuted;

  /// No description provided for @openVideosWithSoundOff.
  ///
  /// In en, this message translates to:
  /// **'Open videos with sound off'**
  String get openVideosWithSoundOff;

  /// No description provided for @rememberPosition.
  ///
  /// In en, this message translates to:
  /// **'Remember position'**
  String get rememberPosition;

  /// No description provided for @resumeRecentPublicVideosWhereYouLeftOff.
  ///
  /// In en, this message translates to:
  /// **'Resume recent public videos where you left off'**
  String get resumeRecentPublicVideosWhereYouLeftOff;

  /// No description provided for @cropToFill.
  ///
  /// In en, this message translates to:
  /// **'Crop to fill'**
  String get cropToFill;

  /// No description provided for @fillTheScreenInsteadOfFittingTheEntireFrame.
  ///
  /// In en, this message translates to:
  /// **'Fill the screen instead of fitting the entire frame'**
  String get fillTheScreenInsteadOfFittingTheEntireFrame;

  /// No description provided for @repeatVideos.
  ///
  /// In en, this message translates to:
  /// **'Repeat videos'**
  String get repeatVideos;

  /// No description provided for @replayTheCurrentVideoWhenItEnds.
  ///
  /// In en, this message translates to:
  /// **'Replay the current video when it ends'**
  String get replayTheCurrentVideoWhenItEnds;

  /// No description provided for @feedbackInstructions.
  ///
  /// In en, this message translates to:
  /// **'Open your email app and write to {address}.'**
  String feedbackInstructions(String address);

  /// No description provided for @aboutVersion.
  ///
  /// In en, this message translates to:
  /// **'Version {version} · Build {build}'**
  String aboutVersion(String version, String build);

  /// No description provided for @sendFeedback.
  ///
  /// In en, this message translates to:
  /// **'Send feedback'**
  String get sendFeedback;

  /// No description provided for @emailIsUnavailableOnThisDevice.
  ///
  /// In en, this message translates to:
  /// **'Email is unavailable on this device.'**
  String get emailIsUnavailableOnThisDevice;

  /// No description provided for @close.
  ///
  /// In en, this message translates to:
  /// **'Close'**
  String get close;

  /// No description provided for @madeWithBySimpleCraft.
  ///
  /// In en, this message translates to:
  /// **'Made with ❤️ by SimpleCraft.'**
  String get madeWithBySimpleCraft;

  /// No description provided for @aboutNuvia.
  ///
  /// In en, this message translates to:
  /// **'About Nuvia'**
  String get aboutNuvia;

  /// No description provided for @nuviaLogo.
  ///
  /// In en, this message translates to:
  /// **'Nuvia logo'**
  String get nuviaLogo;

  /// No description provided for @openSourceLicenses.
  ///
  /// In en, this message translates to:
  /// **'Open source licenses'**
  String get openSourceLicenses;
}

class _AppLocalizationsDelegate
    extends LocalizationsDelegate<AppLocalizations> {
  const _AppLocalizationsDelegate();

  @override
  Future<AppLocalizations> load(Locale locale) {
    return SynchronousFuture<AppLocalizations>(lookupAppLocalizations(locale));
  }

  @override
  bool isSupported(Locale locale) =>
      <String>['en'].contains(locale.languageCode);

  @override
  bool shouldReload(_AppLocalizationsDelegate old) => false;
}

AppLocalizations lookupAppLocalizations(Locale locale) {
  // Lookup logic when only language code is specified.
  switch (locale.languageCode) {
    case 'en':
      return AppLocalizationsEn();
  }

  throw FlutterError(
    'AppLocalizations.delegate failed to load unsupported locale "$locale". This is likely '
    'an issue with the localizations generation tool. Please file an issue '
    'on GitHub with a reproducible sample app and the gen-l10n configuration '
    'that was used.',
  );
}
