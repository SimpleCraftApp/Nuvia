import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/intl.dart' as intl;

import 'app_localizations_ar.dart';
import 'app_localizations_bn.dart';
import 'app_localizations_de.dart';
import 'app_localizations_en.dart';
import 'app_localizations_es.dart';
import 'app_localizations_fr.dart';
import 'app_localizations_hi.dart';
import 'app_localizations_id.dart';
import 'app_localizations_it.dart';
import 'app_localizations_ja.dart';
import 'app_localizations_ko.dart';
import 'app_localizations_pt.dart';
import 'app_localizations_ru.dart';
import 'app_localizations_ta.dart';
import 'app_localizations_zh.dart';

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
  static const List<Locale> supportedLocales = <Locale>[
    Locale('ar'),
    Locale('bn'),
    Locale('de'),
    Locale('en'),
    Locale('es'),
    Locale('fr'),
    Locale('hi'),
    Locale('id'),
    Locale('it'),
    Locale('ja'),
    Locale('ko'),
    Locale('pt'),
    Locale('pt', 'BR'),
    Locale('ru'),
    Locale('ta'),
    Locale('zh'),
    Locale.fromSubtags(languageCode: 'zh', scriptCode: 'Hans'),
    Locale.fromSubtags(languageCode: 'zh', scriptCode: 'Hant'),
  ];

  /// No description provided for @createDeviceAlbum.
  ///
  /// In en, this message translates to:
  /// **'Create album'**
  String get createDeviceAlbum;

  /// No description provided for @renameDeviceAlbum.
  ///
  /// In en, this message translates to:
  /// **'Rename album'**
  String get renameDeviceAlbum;

  /// No description provided for @deviceAlbumName.
  ///
  /// In en, this message translates to:
  /// **'Album name'**
  String get deviceAlbumName;

  /// No description provided for @albumCreateLocation.
  ///
  /// In en, this message translates to:
  /// **'Choose a parent folder in DCIM, Pictures or Movies.'**
  String get albumCreateLocation;

  /// No description provided for @albumRenameLocation.
  ///
  /// In en, this message translates to:
  /// **'Choose the folder that contains this album.'**
  String get albumRenameLocation;

  /// No description provided for @deviceAlbumCreated.
  ///
  /// In en, this message translates to:
  /// **'Album created.'**
  String get deviceAlbumCreated;

  /// No description provided for @deviceAlbumRenamed.
  ///
  /// In en, this message translates to:
  /// **'Album renamed.'**
  String get deviceAlbumRenamed;

  /// No description provided for @deviceAlbumConflict.
  ///
  /// In en, this message translates to:
  /// **'That name already exists.'**
  String get deviceAlbumConflict;

  /// No description provided for @deviceAlbumFailed.
  ///
  /// In en, this message translates to:
  /// **'Check the name, folder and storage access.'**
  String get deviceAlbumFailed;

  /// No description provided for @moveToDeviceAlbum.
  ///
  /// In en, this message translates to:
  /// **'Move to album'**
  String get moveToDeviceAlbum;

  /// No description provided for @copyToDeviceAlbum.
  ///
  /// In en, this message translates to:
  /// **'Copy to album'**
  String get copyToDeviceAlbum;

  /// No description provided for @searchDeviceAlbums.
  ///
  /// In en, this message translates to:
  /// **'Search albums'**
  String get searchDeviceAlbums;

  /// No description provided for @albumTransferProgress.
  ///
  /// In en, this message translates to:
  /// **'Processing {current} of {total}'**
  String albumTransferProgress(int current, int total);

  /// No description provided for @albumTransferResult.
  ///
  /// In en, this message translates to:
  /// **'{done} completed · {skipped} skipped · {failed} failed · {remaining} unprocessed · {unknown} uncertain'**
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  );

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
  /// **'Private Vault backup & restore'**
  String get encryptedBackup;

  /// No description provided for @backupVaultMedia.
  ///
  /// In en, this message translates to:
  /// **'Securely back up your private photos and videos.'**
  String get backupVaultMedia;

  /// No description provided for @galleryBackupRestore.
  ///
  /// In en, this message translates to:
  /// **'Gallery backup & restore'**
  String get galleryBackupRestore;

  /// No description provided for @backupGalleryMedia.
  ///
  /// In en, this message translates to:
  /// **'Back up your gallery media, Favorites and supported settings.'**
  String get backupGalleryMedia;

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

  /// No description provided for @cancelOperation.
  ///
  /// In en, this message translates to:
  /// **'Cancel operation'**
  String get cancelOperation;

  /// No description provided for @clearSelection.
  ///
  /// In en, this message translates to:
  /// **'Clear selection'**
  String get clearSelection;

  /// No description provided for @shareSelected.
  ///
  /// In en, this message translates to:
  /// **'Share selected'**
  String get shareSelected;

  /// No description provided for @removeSelectedMedia.
  ///
  /// In en, this message translates to:
  /// **'Remove selected media'**
  String get removeSelectedMedia;

  /// No description provided for @organizeSelection.
  ///
  /// In en, this message translates to:
  /// **'Organize selection'**
  String get organizeSelection;

  /// No description provided for @selectionActions.
  ///
  /// In en, this message translates to:
  /// **'Selection actions'**
  String get selectionActions;

  /// No description provided for @loadingGallery.
  ///
  /// In en, this message translates to:
  /// **'Loading gallery'**
  String get loadingGallery;

  /// No description provided for @loadingYourGallery.
  ///
  /// In en, this message translates to:
  /// **'Loading your gallery'**
  String get loadingYourGallery;

  /// No description provided for @galleryIsUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Gallery is unavailable'**
  String get galleryIsUnavailable;

  /// No description provided for @tryCheckingMediaAccessAgain.
  ///
  /// In en, this message translates to:
  /// **'Try checking media access again.'**
  String get tryCheckingMediaAccessAgain;

  /// No description provided for @retry.
  ///
  /// In en, this message translates to:
  /// **'Retry'**
  String get retry;

  /// No description provided for @allowAccessToYourMedia.
  ///
  /// In en, this message translates to:
  /// **'Allow access to your media'**
  String get allowAccessToYourMedia;

  /// No description provided for @nuviaShowsThePhotosAndVideosYouAllow.
  ///
  /// In en, this message translates to:
  /// **'Nuvia shows the photos and videos you allow on this device.'**
  String get nuviaShowsThePhotosAndVideosYouAllow;

  /// No description provided for @openSettings.
  ///
  /// In en, this message translates to:
  /// **'Open Settings'**
  String get openSettings;

  /// No description provided for @allowAccess.
  ///
  /// In en, this message translates to:
  /// **'Allow access'**
  String get allowAccess;

  /// No description provided for @limitedLibraryAccess.
  ///
  /// In en, this message translates to:
  /// **'Limited library access'**
  String get limitedLibraryAccess;

  /// No description provided for @manageAccess.
  ///
  /// In en, this message translates to:
  /// **'Manage access'**
  String get manageAccess;

  /// No description provided for @finishOrCancelTheCurrentAndroidAction.
  ///
  /// In en, this message translates to:
  /// **'Finish or cancel the current Android action.'**
  String get finishOrCancelTheCurrentAndroidAction;

  /// No description provided for @couldNotCancelThisAction.
  ///
  /// In en, this message translates to:
  /// **'Could not cancel this action.'**
  String get couldNotCancelThisAction;

  /// No description provided for @chooseAnEndpointWithinTheCurrentScrollWindow.
  ///
  /// In en, this message translates to:
  /// **'Choose an endpoint within the current scroll window.'**
  String get chooseAnEndpointWithinTheCurrentScrollWindow;

  /// No description provided for @noAccessibleItemsMatchThisSelection.
  ///
  /// In en, this message translates to:
  /// **'No accessible items match this selection.'**
  String get noAccessibleItemsMatchThisSelection;

  /// No description provided for @couldNotFinishSelectingMediaTryAgain.
  ///
  /// In en, this message translates to:
  /// **'Could not finish selecting media. Try again.'**
  String get couldNotFinishSelectingMediaTryAgain;

  /// No description provided for @mediaManagementIsUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Media management is unavailable.'**
  String get mediaManagementIsUnavailable;

  /// No description provided for @restoreTheseItemsBeforeTheyExpire.
  ///
  /// In en, this message translates to:
  /// **'Restore these items before they expire.'**
  String get restoreTheseItemsBeforeTheyExpire;

  /// No description provided for @requiresAndroid11OrLater.
  ///
  /// In en, this message translates to:
  /// **'Requires Android 11 or later.'**
  String get requiresAndroid11OrLater;

  /// No description provided for @recoveryIsUnavailableAfterPermanentDeletion.
  ///
  /// In en, this message translates to:
  /// **'Recovery is unavailable after permanent deletion.'**
  String get recoveryIsUnavailableAfterPermanentDeletion;

  /// No description provided for @sharing.
  ///
  /// In en, this message translates to:
  /// **'Sharing…'**
  String get sharing;

  /// No description provided for @noChangesMade2.
  ///
  /// In en, this message translates to:
  /// **'No changes made'**
  String get noChangesMade2;

  /// No description provided for @nothingSharedOnlySupportedJPEGPhotosCanBe.
  ///
  /// In en, this message translates to:
  /// **'Nothing shared. Only supported JPEG photos can be shared without location. Check access and available space'**
  String get nothingSharedOnlySupportedJPEGPhotosCanBe;

  /// No description provided for @noMediaWasChanged.
  ///
  /// In en, this message translates to:
  /// **'No media was changed.'**
  String get noMediaWasChanged;

  /// No description provided for @couldnTShareTheSelectedItems.
  ///
  /// In en, this message translates to:
  /// **'Couldn’t share the selected items.'**
  String get couldnTShareTheSelectedItems;

  /// No description provided for @chooseUpTo2000ItemsAtA.
  ///
  /// In en, this message translates to:
  /// **'Choose up to 2,000 items at a time.'**
  String get chooseUpTo2000ItemsAtA;

  /// No description provided for @favoritesAreUpToDate.
  ///
  /// In en, this message translates to:
  /// **'Favorites are up to date.'**
  String get favoritesAreUpToDate;

  /// No description provided for @couldNotUpdateFavorites.
  ///
  /// In en, this message translates to:
  /// **'Could not update Favorites.'**
  String get couldNotUpdateFavorites;

  /// No description provided for @copyToPrivateVault.
  ///
  /// In en, this message translates to:
  /// **'Copy to Private Vault'**
  String get copyToPrivateVault;

  /// No description provided for @createVerifiedEncryptedCopiesOriginalsStayInYour.
  ///
  /// In en, this message translates to:
  /// **'Create verified encrypted copies. Originals stay in your gallery.'**
  String get createVerifiedEncryptedCopiesOriginalsStayInYour;

  /// No description provided for @moveToPrivateVault.
  ///
  /// In en, this message translates to:
  /// **'Move to Private Vault'**
  String get moveToPrivateVault;

  /// No description provided for @verifyEncryptedCopiesThenRemoveOriginalsFromThe.
  ///
  /// In en, this message translates to:
  /// **'Verify encrypted copies, then remove originals from the gallery with Android consent.'**
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe;

  /// No description provided for @addToFavorites.
  ///
  /// In en, this message translates to:
  /// **'Add to Favorites'**
  String get addToFavorites;

  /// No description provided for @removeFromFavorites.
  ///
  /// In en, this message translates to:
  /// **'Remove from Favorites'**
  String get removeFromFavorites;

  /// No description provided for @selectAllMatchingItems.
  ///
  /// In en, this message translates to:
  /// **'Select all matching items'**
  String get selectAllMatchingItems;

  /// No description provided for @selectRangeInThisWindow.
  ///
  /// In en, this message translates to:
  /// **'Select range in this window'**
  String get selectRangeInThisWindow;

  /// No description provided for @androidAccessToTheOriginalWasDeniedOriginals.
  ///
  /// In en, this message translates to:
  /// **'Android access to the original was denied. Originals were kept.'**
  String get androidAccessToTheOriginalWasDeniedOriginals;

  /// No description provided for @privateVaultCouldNotOpenTryAgain.
  ///
  /// In en, this message translates to:
  /// **'Private Vault could not open. Try again.'**
  String get privateVaultCouldNotOpenTryAgain;

  /// No description provided for @selecting.
  ///
  /// In en, this message translates to:
  /// **'Selecting…'**
  String get selecting;

  /// No description provided for @tapTheLastItemInTheRange.
  ///
  /// In en, this message translates to:
  /// **'Tap the last item in the range'**
  String get tapTheLastItemInTheRange;

  /// No description provided for @thatMonthIsOutsideTheLoadedTimeline.
  ///
  /// In en, this message translates to:
  /// **'That month is outside the loaded timeline.'**
  String get thatMonthIsOutsideTheLoadedTimeline;

  /// No description provided for @thisItemIsNoLongerAvailable.
  ///
  /// In en, this message translates to:
  /// **'This item is no longer available.'**
  String get thisItemIsNoLongerAvailable;

  /// No description provided for @couldNotLoadMedia.
  ///
  /// In en, this message translates to:
  /// **'Could not load media'**
  String get couldNotLoadMedia;

  /// No description provided for @tryAgainToRefreshYourLibrary.
  ///
  /// In en, this message translates to:
  /// **'Try again to refresh your library.'**
  String get tryAgainToRefreshYourLibrary;

  /// No description provided for @noFavoritesYet.
  ///
  /// In en, this message translates to:
  /// **'No favorites yet'**
  String get noFavoritesYet;

  /// No description provided for @tapTheHeartInTheMediaViewerTo.
  ///
  /// In en, this message translates to:
  /// **'Tap the heart in the media viewer to add a favorite.'**
  String get tapTheHeartInTheMediaViewerTo;

  /// No description provided for @noMatchingMedia.
  ///
  /// In en, this message translates to:
  /// **'No matching media'**
  String get noMatchingMedia;

  /// No description provided for @tryADifferentSearchOrChangeYourFilters.
  ///
  /// In en, this message translates to:
  /// **'Try a different search or change your filters.'**
  String get tryADifferentSearchOrChangeYourFilters;

  /// No description provided for @noPhotosOrVideosYet.
  ///
  /// In en, this message translates to:
  /// **'No photos or videos yet'**
  String get noPhotosOrVideosYet;

  /// No description provided for @mediaYouCanAccessWillAppearHereAutomatically.
  ///
  /// In en, this message translates to:
  /// **'Media you can access will appear here automatically.'**
  String get mediaYouCanAccessWillAppearHereAutomatically;

  /// No description provided for @selectDateGroup.
  ///
  /// In en, this message translates to:
  /// **'Select date group'**
  String get selectDateGroup;

  /// No description provided for @retryLoadingMedia.
  ///
  /// In en, this message translates to:
  /// **'Retry loading media'**
  String get retryLoadingMedia;

  /// No description provided for @video.
  ///
  /// In en, this message translates to:
  /// **'Video'**
  String get video;

  /// No description provided for @photo.
  ///
  /// In en, this message translates to:
  /// **'Photo'**
  String get photo;

  /// No description provided for @fastScroll.
  ///
  /// In en, this message translates to:
  /// **'Fast scroll'**
  String get fastScroll;

  /// No description provided for @jumpToDate.
  ///
  /// In en, this message translates to:
  /// **'Jump to date'**
  String get jumpToDate;

  /// No description provided for @jumpToLoadedDates.
  ///
  /// In en, this message translates to:
  /// **'Jump to loaded dates'**
  String get jumpToLoadedDates;

  /// No description provided for @dateTakenNewestFirst.
  ///
  /// In en, this message translates to:
  /// **'Date taken · Newest first'**
  String get dateTakenNewestFirst;

  /// No description provided for @dateTakenOldestFirst.
  ///
  /// In en, this message translates to:
  /// **'Date taken · Oldest first'**
  String get dateTakenOldestFirst;

  /// No description provided for @dateAddedNewestFirst.
  ///
  /// In en, this message translates to:
  /// **'Date added · Newest first'**
  String get dateAddedNewestFirst;

  /// No description provided for @dateAddedOldestFirst.
  ///
  /// In en, this message translates to:
  /// **'Date added · Oldest first'**
  String get dateAddedOldestFirst;

  /// No description provided for @filenameAToZ.
  ///
  /// In en, this message translates to:
  /// **'Filename · A to Z'**
  String get filenameAToZ;

  /// No description provided for @filenameZToA.
  ///
  /// In en, this message translates to:
  /// **'Filename · Z to A'**
  String get filenameZToA;

  /// No description provided for @fileSizeLargestFirst.
  ///
  /// In en, this message translates to:
  /// **'File size · Largest first'**
  String get fileSizeLargestFirst;

  /// No description provided for @fileSizeSmallestFirst.
  ///
  /// In en, this message translates to:
  /// **'File size · Smallest first'**
  String get fileSizeSmallestFirst;

  /// No description provided for @none.
  ///
  /// In en, this message translates to:
  /// **'None'**
  String get none;

  /// No description provided for @day.
  ///
  /// In en, this message translates to:
  /// **'Day'**
  String get day;

  /// No description provided for @month.
  ///
  /// In en, this message translates to:
  /// **'Month'**
  String get month;

  /// No description provided for @year.
  ///
  /// In en, this message translates to:
  /// **'Year'**
  String get year;

  /// No description provided for @unknownDate.
  ///
  /// In en, this message translates to:
  /// **'Unknown date'**
  String get unknownDate;

  /// No description provided for @today.
  ///
  /// In en, this message translates to:
  /// **'Today'**
  String get today;

  /// No description provided for @yesterday.
  ///
  /// In en, this message translates to:
  /// **'Yesterday'**
  String get yesterday;

  /// No description provided for @allMedia.
  ///
  /// In en, this message translates to:
  /// **'All media'**
  String get allMedia;

  /// No description provided for @videos.
  ///
  /// In en, this message translates to:
  /// **'Videos'**
  String get videos;

  /// No description provided for @gifs.
  ///
  /// In en, this message translates to:
  /// **'GIFs'**
  String get gifs;

  /// No description provided for @webp.
  ///
  /// In en, this message translates to:
  /// **'WebP'**
  String get webp;

  /// No description provided for @couldNotPrepareTheNextLaunchMeasurement.
  ///
  /// In en, this message translates to:
  /// **'Could not prepare the next launch measurement.'**
  String get couldNotPrepareTheNextLaunchMeasurement;

  /// No description provided for @aProfileTestingBuildIsRequired.
  ///
  /// In en, this message translates to:
  /// **'A profile testing build is required.'**
  String get aProfileTestingBuildIsRequired;

  /// No description provided for @androidMeasurementsAreUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Android measurements are unavailable.'**
  String get androidMeasurementsAreUnavailable;

  /// No description provided for @measuringReturnToTheGalleryToCaptureA.
  ///
  /// In en, this message translates to:
  /// **'Measuring. Return to the gallery to capture a scrolling session.'**
  String get measuringReturnToTheGalleryToCaptureA;

  /// No description provided for @startASessionBrowseTheGalleryThenReturn.
  ///
  /// In en, this message translates to:
  /// **'Start a session, browse the gallery, then return here to stop and copy the report.'**
  String get startASessionBrowseTheGalleryThenReturn;

  /// No description provided for @reportsContainTimingMemoryAndRequestCounts.
  ///
  /// In en, this message translates to:
  /// **'Reports contain timing, memory and request counts.'**
  String get reportsContainTimingMemoryAndRequestCounts;

  /// No description provided for @stop.
  ///
  /// In en, this message translates to:
  /// **'Stop'**
  String get stop;

  /// No description provided for @start.
  ///
  /// In en, this message translates to:
  /// **'Start'**
  String get start;

  /// No description provided for @reset.
  ///
  /// In en, this message translates to:
  /// **'Reset'**
  String get reset;

  /// No description provided for @done.
  ///
  /// In en, this message translates to:
  /// **'Done'**
  String get done;

  /// No description provided for @performanceReportCopied.
  ///
  /// In en, this message translates to:
  /// **'Performance report copied'**
  String get performanceReportCopied;

  /// No description provided for @copyReport.
  ///
  /// In en, this message translates to:
  /// **'Copy report'**
  String get copyReport;

  /// No description provided for @nextLaunchArmed.
  ///
  /// In en, this message translates to:
  /// **'Next launch armed'**
  String get nextLaunchArmed;

  /// No description provided for @recordNextLaunch.
  ///
  /// In en, this message translates to:
  /// **'Record next launch'**
  String get recordNextLaunch;

  /// No description provided for @waitForNextLaunchArmedForACold.
  ///
  /// In en, this message translates to:
  /// **'Wait for “Next launch armed.” For a cold launch, open Android Settings → Apps → Nuvia → Force stop, then reopen Nuvia from its launcher icon. Keep app data.'**
  String get waitForNextLaunchArmedForACold;

  /// No description provided for @launchReportCopied.
  ///
  /// In en, this message translates to:
  /// **'Launch report copied'**
  String get launchReportCopied;

  /// No description provided for @copyLaunchReport.
  ///
  /// In en, this message translates to:
  /// **'Copy launch report'**
  String get copyLaunchReport;

  /// No description provided for @frameBudgetEstimatesAndAndroidWindowDeadlinesAre.
  ///
  /// In en, this message translates to:
  /// **'Frame-budget estimates and Android window deadlines are separate from display refresh and presented FPS.'**
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre;

  /// No description provided for @yourGallery.
  ///
  /// In en, this message translates to:
  /// **'Your gallery'**
  String get yourGallery;

  /// No description provided for @recentPhotos.
  ///
  /// In en, this message translates to:
  /// **'Recent photos'**
  String get recentPhotos;

  /// No description provided for @tuesday18August.
  ///
  /// In en, this message translates to:
  /// **'Tuesday, 18 August'**
  String get tuesday18August;

  /// No description provided for @followSystem.
  ///
  /// In en, this message translates to:
  /// **'Follow system'**
  String get followSystem;

  /// No description provided for @light.
  ///
  /// In en, this message translates to:
  /// **'Light'**
  String get light;

  /// No description provided for @dark.
  ///
  /// In en, this message translates to:
  /// **'Dark'**
  String get dark;

  /// No description provided for @amoledBlack.
  ///
  /// In en, this message translates to:
  /// **'AMOLED black'**
  String get amoledBlack;

  /// No description provided for @fullAnimations.
  ///
  /// In en, this message translates to:
  /// **'Full animations'**
  String get fullAnimations;

  /// No description provided for @reducedMotion.
  ///
  /// In en, this message translates to:
  /// **'Reduced motion'**
  String get reducedMotion;

  /// No description provided for @minimalAnimations.
  ///
  /// In en, this message translates to:
  /// **'Minimal animations'**
  String get minimalAnimations;

  /// No description provided for @lastUsedTab.
  ///
  /// In en, this message translates to:
  /// **'Last used tab'**
  String get lastUsedTab;

  /// No description provided for @obsidian.
  ///
  /// In en, this message translates to:
  /// **'Obsidian'**
  String get obsidian;

  /// No description provided for @azure.
  ///
  /// In en, this message translates to:
  /// **'Azure'**
  String get azure;

  /// No description provided for @orchid.
  ///
  /// In en, this message translates to:
  /// **'Orchid'**
  String get orchid;

  /// No description provided for @copper.
  ///
  /// In en, this message translates to:
  /// **'Copper'**
  String get copper;

  /// No description provided for @rose.
  ///
  /// In en, this message translates to:
  /// **'Rose'**
  String get rose;

  /// No description provided for @wallpaper.
  ///
  /// In en, this message translates to:
  /// **'Wallpaper'**
  String get wallpaper;

  /// No description provided for @selected.
  ///
  /// In en, this message translates to:
  /// **'Selected'**
  String get selected;

  /// No description provided for @wallpaperAccent.
  ///
  /// In en, this message translates to:
  /// **'Wallpaper accent'**
  String get wallpaperAccent;

  /// No description provided for @apply.
  ///
  /// In en, this message translates to:
  /// **'Apply'**
  String get apply;

  /// No description provided for @hexColor.
  ///
  /// In en, this message translates to:
  /// **'Hex color'**
  String get hexColor;

  /// No description provided for @sixDigitsFrom09AndAF.
  ///
  /// In en, this message translates to:
  /// **'Six digits, from 0–9 and A–F'**
  String get sixDigitsFrom09AndAF;

  /// No description provided for @comfortable.
  ///
  /// In en, this message translates to:
  /// **'Comfortable'**
  String get comfortable;

  /// No description provided for @compact.
  ///
  /// In en, this message translates to:
  /// **'Compact'**
  String get compact;

  /// No description provided for @groupPhotosByDate.
  ///
  /// In en, this message translates to:
  /// **'Group photos by date'**
  String get groupPhotosByDate;

  /// No description provided for @appliesWhenSortedByDate.
  ///
  /// In en, this message translates to:
  /// **'Applies when sorted by date'**
  String get appliesWhenSortedByDate;

  /// No description provided for @filenames.
  ///
  /// In en, this message translates to:
  /// **'Filenames'**
  String get filenames;

  /// No description provided for @videoDuration.
  ///
  /// In en, this message translates to:
  /// **'Video duration'**
  String get videoDuration;

  /// No description provided for @animatedMediaBadges.
  ///
  /// In en, this message translates to:
  /// **'Animated media badges'**
  String get animatedMediaBadges;

  /// No description provided for @dateHeadings.
  ///
  /// In en, this message translates to:
  /// **'Date headings'**
  String get dateHeadings;

  /// No description provided for @resetGalleryPreferences.
  ///
  /// In en, this message translates to:
  /// **'Reset gallery preferences?'**
  String get resetGalleryPreferences;

  /// No description provided for @restoreDefaultAppearanceLanguageStartupAndGalleryDisplay.
  ///
  /// In en, this message translates to:
  /// **'Restore default appearance, language, startup and gallery display settings. Your media, favorites, vault, backups and security settings are kept.'**
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay;

  /// No description provided for @preferencesCouldNotBeReset.
  ///
  /// In en, this message translates to:
  /// **'Preferences could not be reset.'**
  String get preferencesCouldNotBeReset;

  /// No description provided for @preferenceStorageIsUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Preference storage is unavailable.'**
  String get preferenceStorageIsUnavailable;

  /// No description provided for @all.
  ///
  /// In en, this message translates to:
  /// **'All'**
  String get all;

  /// No description provided for @favoritesOnly.
  ///
  /// In en, this message translates to:
  /// **'Favorites only'**
  String get favoritesOnly;

  /// No description provided for @dateRange.
  ///
  /// In en, this message translates to:
  /// **'Date range'**
  String get dateRange;

  /// No description provided for @clearDateRange.
  ///
  /// In en, this message translates to:
  /// **'Clear date range'**
  String get clearDateRange;

  /// No description provided for @folder.
  ///
  /// In en, this message translates to:
  /// **'Folder'**
  String get folder;

  /// No description provided for @folderSelected.
  ///
  /// In en, this message translates to:
  /// **'Folder selected'**
  String get folderSelected;

  /// No description provided for @clearFolder.
  ///
  /// In en, this message translates to:
  /// **'Clear folder'**
  String get clearFolder;

  /// No description provided for @chooseFolder.
  ///
  /// In en, this message translates to:
  /// **'Choose folder'**
  String get chooseFolder;

  /// No description provided for @retryLoadingFolders.
  ///
  /// In en, this message translates to:
  /// **'Retry loading folders'**
  String get retryLoadingFolders;

  /// No description provided for @noAccessibleFolders.
  ///
  /// In en, this message translates to:
  /// **'No accessible folders'**
  String get noAccessibleFolders;

  /// No description provided for @private.
  ///
  /// In en, this message translates to:
  /// **'Private'**
  String get private;

  /// No description provided for @couldNotLoadAlbums.
  ///
  /// In en, this message translates to:
  /// **'Could not load albums'**
  String get couldNotLoadAlbums;

  /// No description provided for @tryAgainToRefreshYourAlbums.
  ///
  /// In en, this message translates to:
  /// **'Try again to refresh your albums.'**
  String get tryAgainToRefreshYourAlbums;

  /// No description provided for @noAlbumsYet.
  ///
  /// In en, this message translates to:
  /// **'No albums yet'**
  String get noAlbumsYet;

  /// No description provided for @deviceAlbumsWillAppearHereAutomatically.
  ///
  /// In en, this message translates to:
  /// **'Device albums will appear here automatically.'**
  String get deviceAlbumsWillAppearHereAutomatically;

  /// No description provided for @deviceAlbums.
  ///
  /// In en, this message translates to:
  /// **'Device albums'**
  String get deviceAlbums;

  /// No description provided for @about.
  ///
  /// In en, this message translates to:
  /// **'About'**
  String get about;

  /// No description provided for @writeToSimpleCraft.
  ///
  /// In en, this message translates to:
  /// **'Write to SimpleCraft'**
  String get writeToSimpleCraft;

  /// No description provided for @privacyPolicy.
  ///
  /// In en, this message translates to:
  /// **'Privacy Policy'**
  String get privacyPolicy;

  /// No description provided for @privacyPolicyLaunchFailed.
  ///
  /// In en, this message translates to:
  /// **'Couldn’t open the Privacy Policy. Try opening the address in a browser.'**
  String get privacyPolicyLaunchFailed;

  /// No description provided for @versionAndLicenses.
  ///
  /// In en, this message translates to:
  /// **'Version and licenses'**
  String get versionAndLicenses;

  /// No description provided for @tinted.
  ///
  /// In en, this message translates to:
  /// **'Tinted'**
  String get tinted;

  /// No description provided for @frostedGlass.
  ///
  /// In en, this message translates to:
  /// **'Frosted glass'**
  String get frostedGlass;

  /// No description provided for @soft.
  ///
  /// In en, this message translates to:
  /// **'Soft'**
  String get soft;

  /// No description provided for @balanced.
  ///
  /// In en, this message translates to:
  /// **'Balanced'**
  String get balanced;

  /// No description provided for @strong.
  ///
  /// In en, this message translates to:
  /// **'Strong'**
  String get strong;

  /// No description provided for @auto.
  ///
  /// In en, this message translates to:
  /// **'Auto'**
  String get auto;

  /// No description provided for @disableBottomBarAutoHide.
  ///
  /// In en, this message translates to:
  /// **'Disable bottom bar auto hide'**
  String get disableBottomBarAutoHide;

  /// No description provided for @keepTheNavigationBarVisibleWhileScrolling.
  ///
  /// In en, this message translates to:
  /// **'Keep the navigation bar visible while scrolling.'**
  String get keepTheNavigationBarVisibleWhileScrolling;

  /// No description provided for @glass.
  ///
  /// In en, this message translates to:
  /// **'Glass'**
  String get glass;

  /// No description provided for @glassStyle.
  ///
  /// In en, this message translates to:
  /// **'Glass style'**
  String get glassStyle;

  /// No description provided for @glassStrength.
  ///
  /// In en, this message translates to:
  /// **'Glass strength'**
  String get glassStrength;

  /// No description provided for @glassColor.
  ///
  /// In en, this message translates to:
  /// **'Glass color'**
  String get glassColor;

  /// No description provided for @glassBlur.
  ///
  /// In en, this message translates to:
  /// **'Glass blur'**
  String get glassBlur;

  /// No description provided for @glassOpacity.
  ///
  /// In en, this message translates to:
  /// **'Glass opacity'**
  String get glassOpacity;

  /// No description provided for @shapeAndPosition.
  ///
  /// In en, this message translates to:
  /// **'Shape and position'**
  String get shapeAndPosition;

  /// No description provided for @roundEnds.
  ///
  /// In en, this message translates to:
  /// **'Round ends'**
  String get roundEnds;

  /// No description provided for @glassHeight.
  ///
  /// In en, this message translates to:
  /// **'Glass height'**
  String get glassHeight;

  /// No description provided for @glassWidth.
  ///
  /// In en, this message translates to:
  /// **'Glass width'**
  String get glassWidth;

  /// No description provided for @barPosition.
  ///
  /// In en, this message translates to:
  /// **'Bar position'**
  String get barPosition;

  /// No description provided for @resetToDefaults.
  ///
  /// In en, this message translates to:
  /// **'Reset to defaults'**
  String get resetToDefaults;

  /// No description provided for @iconChoicesUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Icon choices unavailable'**
  String get iconChoicesUnavailable;

  /// No description provided for @nuviaIcon.
  ///
  /// In en, this message translates to:
  /// **'Nuvia Icon'**
  String get nuviaIcon;

  /// No description provided for @iconChangeFailed.
  ///
  /// In en, this message translates to:
  /// **'Icon change failed'**
  String get iconChangeFailed;

  /// No description provided for @yourLauncherMayTakeAMomentToUpdate.
  ///
  /// In en, this message translates to:
  /// **'Your launcher may take a moment to update.'**
  String get yourLauncherMayTakeAMomentToUpdate;

  /// No description provided for @couldnTChangeTheLauncherIconTryAgain.
  ///
  /// In en, this message translates to:
  /// **'Couldn’t change the launcher icon. Try again.'**
  String get couldnTChangeTheLauncherIconTryAgain;

  /// No description provided for @appIconOnYourHomeScreen.
  ///
  /// In en, this message translates to:
  /// **'App icon on your Home screen'**
  String get appIconOnYourHomeScreen;

  /// No description provided for @searchFilesAndFolders.
  ///
  /// In en, this message translates to:
  /// **'Search files and folders'**
  String get searchFilesAndFolders;

  /// No description provided for @newest.
  ///
  /// In en, this message translates to:
  /// **'Newest'**
  String get newest;

  /// No description provided for @oldest.
  ///
  /// In en, this message translates to:
  /// **'Oldest'**
  String get oldest;

  /// No description provided for @name.
  ///
  /// In en, this message translates to:
  /// **'Name'**
  String get name;

  /// No description provided for @size.
  ///
  /// In en, this message translates to:
  /// **'Size'**
  String get size;

  /// No description provided for @availableWhenSortingByDate.
  ///
  /// In en, this message translates to:
  /// **'Available when sorting by date.'**
  String get availableWhenSortingByDate;

  /// No description provided for @deviceStorage.
  ///
  /// In en, this message translates to:
  /// **'Device storage'**
  String get deviceStorage;

  /// No description provided for @retryStorageOverview.
  ///
  /// In en, this message translates to:
  /// **'Retry storage overview'**
  String get retryStorageOverview;

  /// No description provided for @readingInternalStorage.
  ///
  /// In en, this message translates to:
  /// **'Reading internal storage…'**
  String get readingInternalStorage;

  /// No description provided for @freeUpSpace.
  ///
  /// In en, this message translates to:
  /// **'Free up space'**
  String get freeUpSpace;

  /// No description provided for @storageIsUnavailableCheckMediaAccessAndTry.
  ///
  /// In en, this message translates to:
  /// **'Storage is unavailable. Check media access and try again.'**
  String get storageIsUnavailableCheckMediaAccessAndTry;

  /// No description provided for @compareOriginalFiles.
  ///
  /// In en, this message translates to:
  /// **'Compare original files?'**
  String get compareOriginalFiles;

  /// No description provided for @nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen.
  ///
  /// In en, this message translates to:
  /// **'Nuvia reads original bytes, including embedded location when present, to verify exact matches. Everything stays on this device.'**
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen;

  /// No description provided for @scanFiles.
  ///
  /// In en, this message translates to:
  /// **'Scan files'**
  String get scanFiles;

  /// No description provided for @originalFileAccessIsRequiredForAnExact.
  ///
  /// In en, this message translates to:
  /// **'Original-file access is required for an exact comparison.'**
  String get originalFileAccessIsRequiredForAnExact;

  /// No description provided for @scanCancelled.
  ///
  /// In en, this message translates to:
  /// **'Scan cancelled.'**
  String get scanCancelled;

  /// No description provided for @couldNotCompareTheseFilesCheckMediaAccess.
  ///
  /// In en, this message translates to:
  /// **'Could not compare these files. Check media access and try again.'**
  String get couldNotCompareTheseFilesCheckMediaAccess;

  /// No description provided for @clearRemovableCache.
  ///
  /// In en, this message translates to:
  /// **'Clear removable cache?'**
  String get clearRemovableCache;

  /// No description provided for @clearsExpiredTemporaryFilesAndDecodedThumbnailCache.
  ///
  /// In en, this message translates to:
  /// **'Clears expired temporary files and decoded thumbnail cache. Media, backups, preferences and vault data are kept.'**
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache;

  /// No description provided for @clearCache.
  ///
  /// In en, this message translates to:
  /// **'Clear cache'**
  String get clearCache;

  /// No description provided for @couldNotClearTheCache.
  ///
  /// In en, this message translates to:
  /// **'Could not clear the cache.'**
  String get couldNotClearTheCache;

  /// No description provided for @keepOriginal.
  ///
  /// In en, this message translates to:
  /// **'Keep original'**
  String get keepOriginal;

  /// No description provided for @selectUpTo2000ItemsAtA.
  ///
  /// In en, this message translates to:
  /// **'Select up to 2,000 items at a time.'**
  String get selectUpTo2000ItemsAtA;

  /// No description provided for @couldNotSelectTheRecycleBinTryAgain.
  ///
  /// In en, this message translates to:
  /// **'Could not select the Recycle Bin. Try again.'**
  String get couldNotSelectTheRecycleBinTryAgain;

  /// No description provided for @thisItemIsUnavailableItMayHaveExpired.
  ///
  /// In en, this message translates to:
  /// **'This item is unavailable. It may have expired or changed.'**
  String get thisItemIsUnavailableItMayHaveExpired;

  /// No description provided for @expiryUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Expiry unavailable'**
  String get expiryUnavailable;

  /// No description provided for @expiringToday.
  ///
  /// In en, this message translates to:
  /// **'Expiring today'**
  String get expiringToday;

  /// No description provided for @cancelSelection.
  ///
  /// In en, this message translates to:
  /// **'Cancel selection'**
  String get cancelSelection;

  /// No description provided for @manageRecycleBin.
  ///
  /// In en, this message translates to:
  /// **'Manage Recycle Bin'**
  String get manageRecycleBin;

  /// No description provided for @selectItems.
  ///
  /// In en, this message translates to:
  /// **'Select items'**
  String get selectItems;

  /// No description provided for @emptyRecycleBin.
  ///
  /// In en, this message translates to:
  /// **'Empty Recycle Bin'**
  String get emptyRecycleBin;

  /// No description provided for @recycleBinUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Recycle Bin unavailable'**
  String get recycleBinUnavailable;

  /// No description provided for @recycleBinRequiresAndroid11.
  ///
  /// In en, this message translates to:
  /// **'Recycle Bin requires Android 11'**
  String get recycleBinRequiresAndroid11;

  /// No description provided for @nothingToRestore.
  ///
  /// In en, this message translates to:
  /// **'Nothing to restore'**
  String get nothingToRestore;

  /// No description provided for @photosAndVideosMovedHereCanBeRestored.
  ///
  /// In en, this message translates to:
  /// **'Photos and videos moved here can be restored before they expire.'**
  String get photosAndVideosMovedHereCanBeRestored;

  /// No description provided for @thisDeviceCannotShowAndroidSRecycleBin.
  ///
  /// In en, this message translates to:
  /// **'This device cannot show Android’s Recycle Bin in Nuvia.'**
  String get thisDeviceCannotShowAndroidSRecycleBin;

  /// No description provided for @showsMediaAndroidMakesAvailableToNuviaAndroid.
  ///
  /// In en, this message translates to:
  /// **'Shows media Android makes available to Nuvia. Android manages expiry.'**
  String get showsMediaAndroidMakesAvailableToNuviaAndroid;

  /// No description provided for @loadMore.
  ///
  /// In en, this message translates to:
  /// **'Load more'**
  String get loadMore;

  /// No description provided for @largeFiles.
  ///
  /// In en, this message translates to:
  /// **'Large files'**
  String get largeFiles;

  /// No description provided for @refresh.
  ///
  /// In en, this message translates to:
  /// **'Refresh'**
  String get refresh;

  /// No description provided for @largePhotosAndVideos.
  ///
  /// In en, this message translates to:
  /// **'Large photos and videos'**
  String get largePhotosAndVideos;

  /// No description provided for @reviewFilesOf10MiBOrMore.
  ///
  /// In en, this message translates to:
  /// **'Review files of 10 MiB or more'**
  String get reviewFilesOf10MiBOrMore;

  /// No description provided for @compareOriginalFilesOnDemand.
  ///
  /// In en, this message translates to:
  /// **'Compare original files on demand'**
  String get compareOriginalFilesOnDemand;

  /// No description provided for @reviewMediaHeldByAndroid.
  ///
  /// In en, this message translates to:
  /// **'Review media held by Android'**
  String get reviewMediaHeldByAndroid;

  /// No description provided for @clearApplicationCache.
  ///
  /// In en, this message translates to:
  /// **'Clear application cache'**
  String get clearApplicationCache;

  /// No description provided for @checkingRemovableCache.
  ///
  /// In en, this message translates to:
  /// **'Checking removable cache…'**
  String get checkingRemovableCache;

  /// No description provided for @exactMatches.
  ///
  /// In en, this message translates to:
  /// **'Exact matches'**
  String get exactMatches;

  /// No description provided for @compareAccessiblePublicPhotosAndVideosOneOriginal.
  ///
  /// In en, this message translates to:
  /// **'Compare accessible public photos and videos. One original per group is always kept.'**
  String get compareAccessiblePublicPhotosAndVideosOneOriginal;

  /// No description provided for @findDuplicates.
  ///
  /// In en, this message translates to:
  /// **'Find duplicates'**
  String get findDuplicates;

  /// No description provided for @cancelScan.
  ///
  /// In en, this message translates to:
  /// **'Cancel scan'**
  String get cancelScan;

  /// No description provided for @noExactDuplicatesFound.
  ///
  /// In en, this message translates to:
  /// **'No exact duplicates found'**
  String get noExactDuplicatesFound;

  /// No description provided for @showing256CopiesReviewTheseThenScanAgain.
  ///
  /// In en, this message translates to:
  /// **'Showing 256 copies. Review these, then scan again.'**
  String get showing256CopiesReviewTheseThenScanAgain;

  /// No description provided for @recycleBinRequiresAndroid11OrLater.
  ///
  /// In en, this message translates to:
  /// **'Recycle Bin requires Android 11 or later.'**
  String get recycleBinRequiresAndroid11OrLater;

  /// No description provided for @reclaimableAfterPermanentRemoval.
  ///
  /// In en, this message translates to:
  /// **'Reclaimable after permanent removal.'**
  String get reclaimableAfterPermanentRemoval;

  /// No description provided for @largestFilesFirst.
  ///
  /// In en, this message translates to:
  /// **'Largest files first'**
  String get largestFilesFirst;

  /// No description provided for @selectItemsToMoveToTheRecycleBin.
  ///
  /// In en, this message translates to:
  /// **'Select items to move to the Recycle Bin.'**
  String get selectItemsToMoveToTheRecycleBin;

  /// No description provided for @noAccessibleFilesHere.
  ///
  /// In en, this message translates to:
  /// **'No accessible files here'**
  String get noAccessibleFilesHere;

  /// No description provided for @mediaActionLimit.
  ///
  /// In en, this message translates to:
  /// **'This action supports up to {count} items. Select a smaller set.'**
  String mediaActionLimit(int count);

  /// No description provided for @sharedItems.
  ///
  /// In en, this message translates to:
  /// **'Share sheet opened for {count} items'**
  String sharedItems(int count);

  /// No description provided for @trashedItems.
  ///
  /// In en, this message translates to:
  /// **'{count} moved to Recycle Bin'**
  String trashedItems(int count);

  /// No description provided for @deletedItems.
  ///
  /// In en, this message translates to:
  /// **'{count} permanently deleted'**
  String deletedItems(int count);

  /// No description provided for @unavailableItems.
  ///
  /// In en, this message translates to:
  /// **'{count} unavailable'**
  String unavailableItems(int count);

  /// No description provided for @unverifiedItems.
  ///
  /// In en, this message translates to:
  /// **'{count} could not be completed or verified'**
  String unverifiedItems(int count);

  /// No description provided for @addedFavorites.
  ///
  /// In en, this message translates to:
  /// **'{count} added to Favorites.'**
  String addedFavorites(int count);

  /// No description provided for @removedFavorites.
  ///
  /// In en, this message translates to:
  /// **'{count} removed from Favorites.'**
  String removedFavorites(int count);

  /// No description provided for @favoritesWithSkipped.
  ///
  /// In en, this message translates to:
  /// **'{result} {count} unavailable.'**
  String favoritesWithSkipped(String result, int count);

  /// No description provided for @selectionScanProgress.
  ///
  /// In en, this message translates to:
  /// **'Selecting… {count} found'**
  String selectionScanProgress(int count);

  /// No description provided for @favoriteMediaLabel.
  ///
  /// In en, this message translates to:
  /// **'{name}, favorite'**
  String favoriteMediaLabel(String name);

  /// No description provided for @jumpToYear.
  ///
  /// In en, this message translates to:
  /// **'Jump to {year}'**
  String jumpToYear(String year);

  /// No description provided for @daysUntilExpiry.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, one{1 day left} other{{count} days left}}'**
  String daysUntilExpiry(int count);

  /// No description provided for @mediaExpiryLabel.
  ///
  /// In en, this message translates to:
  /// **'{name}, {expiry}'**
  String mediaExpiryLabel(String name, String expiry);

  /// No description provided for @scanMediaProgress.
  ///
  /// In en, this message translates to:
  /// **'{count} media entries checked'**
  String scanMediaProgress(int count);

  /// No description provided for @scanUnreadable.
  ///
  /// In en, this message translates to:
  /// **'{count} candidates could not be read.'**
  String scanUnreadable(int count);

  /// No description provided for @duplicateMatch.
  ///
  /// In en, this message translates to:
  /// **'Match {number}'**
  String duplicateMatch(int number);

  /// No description provided for @launchStatus.
  ///
  /// In en, this message translates to:
  /// **'Launch status: {status}'**
  String launchStatus(String status);

  /// No description provided for @launchComplete.
  ///
  /// In en, this message translates to:
  /// **'Complete'**
  String get launchComplete;

  /// No description provided for @launchRecording.
  ///
  /// In en, this message translates to:
  /// **'Recording'**
  String get launchRecording;

  /// No description provided for @launchIncomplete.
  ///
  /// In en, this message translates to:
  /// **'Incomplete'**
  String get launchIncomplete;

  /// No description provided for @launchInterrupted.
  ///
  /// In en, this message translates to:
  /// **'Interrupted'**
  String get launchInterrupted;

  /// No description provided for @launchLegacy.
  ///
  /// In en, this message translates to:
  /// **'Earlier report'**
  String get launchLegacy;

  /// No description provided for @resetActiveFilters.
  ///
  /// In en, this message translates to:
  /// **'Reset filters ({count} active)'**
  String resetActiveFilters(int count);

  /// No description provided for @internalStorage.
  ///
  /// In en, this message translates to:
  /// **'Internal storage'**
  String get internalStorage;

  /// No description provided for @folderSourceCount.
  ///
  /// In en, this message translates to:
  /// **'{volume} · {count}'**
  String folderSourceCount(String volume, int count);

  /// No description provided for @rateUs.
  ///
  /// In en, this message translates to:
  /// **'Rate us'**
  String get rateUs;

  /// No description provided for @playListingUnavailable.
  ///
  /// In en, this message translates to:
  /// **'The Nuvia listing is unavailable.'**
  String get playListingUnavailable;

  /// No description provided for @proHeadline.
  ///
  /// In en, this message translates to:
  /// **'A better gallery, |together.|'**
  String get proHeadline;

  /// No description provided for @proIntro.
  ///
  /// In en, this message translates to:
  /// **'If Nuvia is part of your day, help us keep it beautiful, fast and private.'**
  String get proIntro;

  /// No description provided for @proIndependent.
  ///
  /// In en, this message translates to:
  /// **'Support independent development'**
  String get proIndependent;

  /// No description provided for @proIndependentBody.
  ///
  /// In en, this message translates to:
  /// **'Help SimpleCraft continue improving Nuvia.'**
  String get proIndependentBody;

  /// No description provided for @proAdFree.
  ///
  /// In en, this message translates to:
  /// **'Always ad-free'**
  String get proAdFree;

  /// No description provided for @proAdFreeBody.
  ///
  /// In en, this message translates to:
  /// **'Enjoy your memories without interruptions.'**
  String get proAdFreeBody;

  /// No description provided for @proPersonalization.
  ///
  /// In en, this message translates to:
  /// **'Exclusive personalization'**
  String get proPersonalization;

  /// No description provided for @proPersonalizationBody.
  ///
  /// In en, this message translates to:
  /// **'Special supporter icons and accent colors.'**
  String get proPersonalizationBody;

  /// No description provided for @proRecognition.
  ///
  /// In en, this message translates to:
  /// **'Pro supporter badge'**
  String get proRecognition;

  /// No description provided for @proRecognitionBody.
  ///
  /// In en, this message translates to:
  /// **'A small symbol of our appreciation.'**
  String get proRecognitionBody;

  /// No description provided for @proSupport.
  ///
  /// In en, this message translates to:
  /// **'Support Nuvia'**
  String get proSupport;

  /// No description provided for @proUnavailable.
  ///
  /// In en, this message translates to:
  /// **'Purchases are not available yet.'**
  String get proUnavailable;

  /// No description provided for @proPurchaseInfo.
  ///
  /// In en, this message translates to:
  /// **'One-time purchase · No subscription'**
  String get proPurchaseInfo;

  /// No description provided for @proRestore.
  ///
  /// In en, this message translates to:
  /// **'Restore purchases'**
  String get proRestore;

  /// No description provided for @proChecking.
  ///
  /// In en, this message translates to:
  /// **'Checking purchase…'**
  String get proChecking;

  /// No description provided for @proCheckout.
  ///
  /// In en, this message translates to:
  /// **'Opening Google Play…'**
  String get proCheckout;

  /// No description provided for @proPending.
  ///
  /// In en, this message translates to:
  /// **'Payment pending. Benefits unlock after payment completes.'**
  String get proPending;

  /// No description provided for @proRestoring.
  ///
  /// In en, this message translates to:
  /// **'Restoring purchases…'**
  String get proRestoring;

  /// No description provided for @proRestored.
  ///
  /// In en, this message translates to:
  /// **'Purchase restored.'**
  String get proRestored;

  /// No description provided for @proNoPurchase.
  ///
  /// In en, this message translates to:
  /// **'No Nuvia Pro purchase found.'**
  String get proNoPurchase;

  /// No description provided for @proCanceled.
  ///
  /// In en, this message translates to:
  /// **'Purchase canceled.'**
  String get proCanceled;

  /// No description provided for @proFailed.
  ///
  /// In en, this message translates to:
  /// **'Google Play billing is unavailable. Try again later.'**
  String get proFailed;

  /// No description provided for @proFinalizing.
  ///
  /// In en, this message translates to:
  /// **'Finishing your purchase…'**
  String get proFinalizing;

  /// No description provided for @proUnconfirmed.
  ///
  /// In en, this message translates to:
  /// **'Google Play could not confirm ownership.'**
  String get proUnconfirmed;

  /// No description provided for @proThanks.
  ///
  /// In en, this message translates to:
  /// **'Thank you for your support.'**
  String get proThanks;

  /// No description provided for @proThanksBody.
  ///
  /// In en, this message translates to:
  /// **'You’re helping us continue creating beautiful, private and thoughtfully crafted software.'**
  String get proThanksBody;

  /// No description provided for @proSignoff.
  ///
  /// In en, this message translates to:
  /// **'With appreciation, SimpleCraft.'**
  String get proSignoff;

  /// No description provided for @proRewardChampagne.
  ///
  /// In en, this message translates to:
  /// **'Champagne'**
  String get proRewardChampagne;

  /// No description provided for @proRewardBronze.
  ///
  /// In en, this message translates to:
  /// **'Bronze'**
  String get proRewardBronze;

  /// No description provided for @proRewardRose.
  ///
  /// In en, this message translates to:
  /// **'Rose champagne'**
  String get proRewardRose;

  /// No description provided for @similarPhotos.
  ///
  /// In en, this message translates to:
  /// **'Similar photos'**
  String get similarPhotos;

  /// No description provided for @similarReview.
  ///
  /// In en, this message translates to:
  /// **'Review each photo. Similar images may differ.'**
  String get similarReview;

  /// No description provided for @noSimilarPhotos.
  ///
  /// In en, this message translates to:
  /// **'No similar photos found'**
  String get noSimilarPhotos;

  /// No description provided for @filterLandscape.
  ///
  /// In en, this message translates to:
  /// **'Landscape'**
  String get filterLandscape;

  /// No description provided for @filterPortrait.
  ///
  /// In en, this message translates to:
  /// **'Portrait'**
  String get filterPortrait;

  /// No description provided for @filterWidth.
  ///
  /// In en, this message translates to:
  /// **'Width'**
  String get filterWidth;

  /// No description provided for @filterHeight.
  ///
  /// In en, this message translates to:
  /// **'Height'**
  String get filterHeight;

  /// No description provided for @referencePhoto.
  ///
  /// In en, this message translates to:
  /// **'Keep for comparison'**
  String get referencePhoto;
}

class _AppLocalizationsDelegate
    extends LocalizationsDelegate<AppLocalizations> {
  const _AppLocalizationsDelegate();

  @override
  Future<AppLocalizations> load(Locale locale) {
    return SynchronousFuture<AppLocalizations>(lookupAppLocalizations(locale));
  }

  @override
  bool isSupported(Locale locale) => <String>[
    'ar',
    'bn',
    'de',
    'en',
    'es',
    'fr',
    'hi',
    'id',
    'it',
    'ja',
    'ko',
    'pt',
    'ru',
    'ta',
    'zh',
  ].contains(locale.languageCode);

  @override
  bool shouldReload(_AppLocalizationsDelegate old) => false;
}

AppLocalizations lookupAppLocalizations(Locale locale) {
  // Lookup logic when language+script codes are specified.
  switch (locale.languageCode) {
    case 'zh':
      {
        switch (locale.scriptCode) {
          case 'Hans':
            return AppLocalizationsZhHans();
          case 'Hant':
            return AppLocalizationsZhHant();
        }
        break;
      }
  }

  // Lookup logic when language+country codes are specified.
  switch (locale.languageCode) {
    case 'pt':
      {
        switch (locale.countryCode) {
          case 'BR':
            return AppLocalizationsPtBr();
        }
        break;
      }
  }

  // Lookup logic when only language code is specified.
  switch (locale.languageCode) {
    case 'ar':
      return AppLocalizationsAr();
    case 'bn':
      return AppLocalizationsBn();
    case 'de':
      return AppLocalizationsDe();
    case 'en':
      return AppLocalizationsEn();
    case 'es':
      return AppLocalizationsEs();
    case 'fr':
      return AppLocalizationsFr();
    case 'hi':
      return AppLocalizationsHi();
    case 'id':
      return AppLocalizationsId();
    case 'it':
      return AppLocalizationsIt();
    case 'ja':
      return AppLocalizationsJa();
    case 'ko':
      return AppLocalizationsKo();
    case 'pt':
      return AppLocalizationsPt();
    case 'ru':
      return AppLocalizationsRu();
    case 'ta':
      return AppLocalizationsTa();
    case 'zh':
      return AppLocalizationsZh();
  }

  throw FlutterError(
    'AppLocalizations.delegate failed to load unsupported locale "$locale". This is likely '
    'an issue with the localizations generation tool. Please file an issue '
    'on GitHub with a reproducible sample app and the gen-l10n configuration '
    'that was used.',
  );
}
