// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for English (`en`).
class AppLocalizationsEn extends AppLocalizations {
  AppLocalizationsEn([String locale = 'en']) : super(locale);

  @override
  String get createDeviceAlbum => 'Create album';

  @override
  String get renameDeviceAlbum => 'Rename album';

  @override
  String get deviceAlbumName => 'Album name';

  @override
  String get albumCreateLocation =>
      'Choose a parent folder in DCIM, Pictures or Movies.';

  @override
  String get albumRenameLocation =>
      'Choose the folder that contains this album.';

  @override
  String get deviceAlbumCreated => 'Album created.';

  @override
  String get deviceAlbumRenamed => 'Album renamed.';

  @override
  String get deviceAlbumConflict => 'That name already exists.';

  @override
  String get deviceAlbumFailed => 'Check the name, folder and storage access.';

  @override
  String get moveToDeviceAlbum => 'Move to album';

  @override
  String get copyToDeviceAlbum => 'Copy to album';

  @override
  String get searchDeviceAlbums => 'Search albums';

  @override
  String albumTransferProgress(int current, int total) {
    return 'Processing $current of $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return '$done completed · $skipped skipped · $failed failed · $remaining unprocessed · $unknown uncertain';
  }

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
  String get encryptedBackup => 'Private Vault backup & restore';

  @override
  String get backupVaultMedia =>
      'Securely back up your private photos and videos.';

  @override
  String get galleryBackupRestore => 'Gallery backup & restore';

  @override
  String get backupGalleryMedia =>
      'Back up your gallery media, Favorites and supported settings.';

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

  @override
  String get cancelOperation => 'Cancel operation';

  @override
  String get clearSelection => 'Clear selection';

  @override
  String get shareSelected => 'Share selected';

  @override
  String get removeSelectedMedia => 'Remove selected media';

  @override
  String get organizeSelection => 'Organize selection';

  @override
  String get selectionActions => 'Selection actions';

  @override
  String get loadingGallery => 'Loading gallery';

  @override
  String get loadingYourGallery => 'Loading your gallery';

  @override
  String get galleryIsUnavailable => 'Gallery is unavailable';

  @override
  String get tryCheckingMediaAccessAgain => 'Try checking media access again.';

  @override
  String get retry => 'Retry';

  @override
  String get allowAccessToYourMedia => 'Allow access to your media';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia shows the photos and videos you allow on this device.';

  @override
  String get openSettings => 'Open Settings';

  @override
  String get allowAccess => 'Allow access';

  @override
  String get limitedLibraryAccess => 'Limited library access';

  @override
  String get manageAccess => 'Manage access';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Finish or cancel the current Android action.';

  @override
  String get couldNotCancelThisAction => 'Could not cancel this action.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Choose an endpoint within the current scroll window.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'No accessible items match this selection.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'Could not finish selecting media. Try again.';

  @override
  String get mediaManagementIsUnavailable => 'Media management is unavailable.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Restore these items before they expire.';

  @override
  String get requiresAndroid11OrLater => 'Requires Android 11 or later.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'Recovery is unavailable after permanent deletion.';

  @override
  String get sharing => 'Sharing…';

  @override
  String get noChangesMade2 => 'No changes made';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Nothing shared. Only supported JPEG photos can be shared without location. Check access and available space';

  @override
  String get noMediaWasChanged => 'No media was changed.';

  @override
  String get couldnTShareTheSelectedItems =>
      'Couldn’t share the selected items.';

  @override
  String get chooseUpTo2000ItemsAtA => 'Choose up to 2,000 items at a time.';

  @override
  String get favoritesAreUpToDate => 'Favorites are up to date.';

  @override
  String get couldNotUpdateFavorites => 'Could not update Favorites.';

  @override
  String get copyToPrivateVault => 'Copy to Private Vault';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Create verified encrypted copies. Originals stay in your gallery.';

  @override
  String get moveToPrivateVault => 'Move to Private Vault';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Verify encrypted copies, then remove originals from the gallery with Android consent.';

  @override
  String get addToFavorites => 'Add to Favorites';

  @override
  String get removeFromFavorites => 'Remove from Favorites';

  @override
  String get selectAllMatchingItems => 'Select all matching items';

  @override
  String get selectRangeInThisWindow => 'Select range in this window';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android access to the original was denied. Originals were kept.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'Private Vault could not open. Try again.';

  @override
  String get selecting => 'Selecting…';

  @override
  String get tapTheLastItemInTheRange => 'Tap the last item in the range';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'That month is outside the loaded timeline.';

  @override
  String get thisItemIsNoLongerAvailable => 'This item is no longer available.';

  @override
  String get couldNotLoadMedia => 'Could not load media';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Try again to refresh your library.';

  @override
  String get noFavoritesYet => 'No favorites yet';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Tap the heart in the media viewer to add a favorite.';

  @override
  String get noMatchingMedia => 'No matching media';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Try a different search or change your filters.';

  @override
  String get noPhotosOrVideosYet => 'No photos or videos yet';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'Media you can access will appear here automatically.';

  @override
  String get selectDateGroup => 'Select date group';

  @override
  String get retryLoadingMedia => 'Retry loading media';

  @override
  String get video => 'Video';

  @override
  String get photo => 'Photo';

  @override
  String get fastScroll => 'Fast scroll';

  @override
  String get jumpToDate => 'Jump to date';

  @override
  String get jumpToLoadedDates => 'Jump to loaded dates';

  @override
  String get dateTakenNewestFirst => 'Date taken · Newest first';

  @override
  String get dateTakenOldestFirst => 'Date taken · Oldest first';

  @override
  String get dateAddedNewestFirst => 'Date added · Newest first';

  @override
  String get dateAddedOldestFirst => 'Date added · Oldest first';

  @override
  String get filenameAToZ => 'Filename · A to Z';

  @override
  String get filenameZToA => 'Filename · Z to A';

  @override
  String get fileSizeLargestFirst => 'File size · Largest first';

  @override
  String get fileSizeSmallestFirst => 'File size · Smallest first';

  @override
  String get none => 'None';

  @override
  String get day => 'Day';

  @override
  String get month => 'Month';

  @override
  String get year => 'Year';

  @override
  String get unknownDate => 'Unknown date';

  @override
  String get today => 'Today';

  @override
  String get yesterday => 'Yesterday';

  @override
  String get allMedia => 'All media';

  @override
  String get videos => 'Videos';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'Could not prepare the next launch measurement.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'A profile testing build is required.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android measurements are unavailable.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'Measuring. Return to the gallery to capture a scrolling session.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Start a session, browse the gallery, then return here to stop and copy the report.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'Reports contain timing, memory and request counts.';

  @override
  String get stop => 'Stop';

  @override
  String get start => 'Start';

  @override
  String get reset => 'Reset';

  @override
  String get done => 'Done';

  @override
  String get performanceReportCopied => 'Performance report copied';

  @override
  String get copyReport => 'Copy report';

  @override
  String get nextLaunchArmed => 'Next launch armed';

  @override
  String get recordNextLaunch => 'Record next launch';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Wait for “Next launch armed.” For a cold launch, open Android Settings → Apps → Nuvia → Force stop, then reopen Nuvia from its launcher icon. Keep app data.';

  @override
  String get launchReportCopied => 'Launch report copied';

  @override
  String get copyLaunchReport => 'Copy launch report';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Frame-budget estimates and Android window deadlines are separate from display refresh and presented FPS.';

  @override
  String get yourGallery => 'Your gallery';

  @override
  String get recentPhotos => 'Recent photos';

  @override
  String get tuesday18August => 'Tuesday, 18 August';

  @override
  String get followSystem => 'Follow system';

  @override
  String get light => 'Light';

  @override
  String get dark => 'Dark';

  @override
  String get amoledBlack => 'AMOLED black';

  @override
  String get fullAnimations => 'Full animations';

  @override
  String get reducedMotion => 'Reduced motion';

  @override
  String get minimalAnimations => 'Minimal animations';

  @override
  String get lastUsedTab => 'Last used tab';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => 'Azure';

  @override
  String get orchid => 'Orchid';

  @override
  String get copper => 'Copper';

  @override
  String get rose => 'Rose';

  @override
  String get wallpaper => 'Wallpaper';

  @override
  String get selected => 'Selected';

  @override
  String get wallpaperAccent => 'Wallpaper accent';

  @override
  String get apply => 'Apply';

  @override
  String get hexColor => 'Hex color';

  @override
  String get sixDigitsFrom09AndAF => 'Six digits, from 0–9 and A–F';

  @override
  String get comfortable => 'Comfortable';

  @override
  String get compact => 'Compact';

  @override
  String get groupPhotosByDate => 'Group photos by date';

  @override
  String get appliesWhenSortedByDate => 'Applies when sorted by date';

  @override
  String get filenames => 'Filenames';

  @override
  String get videoDuration => 'Video duration';

  @override
  String get animatedMediaBadges => 'Animated media badges';

  @override
  String get dateHeadings => 'Date headings';

  @override
  String get resetGalleryPreferences => 'Reset gallery preferences?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Restore default appearance, language, startup and gallery display settings. Your media, favorites, vault, backups and security settings are kept.';

  @override
  String get preferencesCouldNotBeReset => 'Preferences could not be reset.';

  @override
  String get preferenceStorageIsUnavailable =>
      'Preference storage is unavailable.';

  @override
  String get all => 'All';

  @override
  String get favoritesOnly => 'Favorites only';

  @override
  String get dateRange => 'Date range';

  @override
  String get clearDateRange => 'Clear date range';

  @override
  String get folder => 'Folder';

  @override
  String get folderSelected => 'Folder selected';

  @override
  String get clearFolder => 'Clear folder';

  @override
  String get chooseFolder => 'Choose folder';

  @override
  String get retryLoadingFolders => 'Retry loading folders';

  @override
  String get noAccessibleFolders => 'No accessible folders';

  @override
  String get private => 'Private';

  @override
  String get couldNotLoadAlbums => 'Could not load albums';

  @override
  String get tryAgainToRefreshYourAlbums => 'Try again to refresh your albums.';

  @override
  String get noAlbumsYet => 'No albums yet';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Device albums will appear here automatically.';

  @override
  String get deviceAlbums => 'Device albums';

  @override
  String get about => 'About';

  @override
  String get writeToSimpleCraft => 'Write to SimpleCraft';

  @override
  String get privacyPolicy => 'Privacy Policy';

  @override
  String get privacyPolicyLaunchFailed =>
      'Couldn’t open the Privacy Policy. Try opening the address in a browser.';

  @override
  String get versionAndLicenses => 'Version and licenses';

  @override
  String get tinted => 'Tinted';

  @override
  String get frostedGlass => 'Frosted glass';

  @override
  String get soft => 'Soft';

  @override
  String get balanced => 'Balanced';

  @override
  String get strong => 'Strong';

  @override
  String get auto => 'Auto';

  @override
  String get disableBottomBarAutoHide => 'Disable bottom bar auto hide';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Keep the navigation bar visible while scrolling.';

  @override
  String get glass => 'Glass';

  @override
  String get glassStyle => 'Glass style';

  @override
  String get glassStrength => 'Glass strength';

  @override
  String get glassColor => 'Glass color';

  @override
  String get glassBlur => 'Glass blur';

  @override
  String get glassOpacity => 'Glass opacity';

  @override
  String get shapeAndPosition => 'Shape and position';

  @override
  String get roundEnds => 'Round ends';

  @override
  String get glassHeight => 'Glass height';

  @override
  String get glassWidth => 'Glass width';

  @override
  String get barPosition => 'Bar position';

  @override
  String get resetToDefaults => 'Reset to defaults';

  @override
  String get iconChoicesUnavailable => 'Icon choices unavailable';

  @override
  String get nuviaIcon => 'Nuvia Icon';

  @override
  String get iconChangeFailed => 'Icon change failed';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'Your launcher may take a moment to update.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'Couldn’t change the launcher icon. Try again.';

  @override
  String get appIconOnYourHomeScreen => 'App icon on your Home screen';

  @override
  String get searchFilesAndFolders => 'Search files and folders';

  @override
  String get newest => 'Newest';

  @override
  String get oldest => 'Oldest';

  @override
  String get name => 'Name';

  @override
  String get size => 'Size';

  @override
  String get availableWhenSortingByDate => 'Available when sorting by date.';

  @override
  String get deviceStorage => 'Device storage';

  @override
  String get retryStorageOverview => 'Retry storage overview';

  @override
  String get readingInternalStorage => 'Reading internal storage…';

  @override
  String get freeUpSpace => 'Free up space';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'Storage is unavailable. Check media access and try again.';

  @override
  String get compareOriginalFiles => 'Compare original files?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia reads original bytes, including embedded location when present, to verify exact matches. Everything stays on this device.';

  @override
  String get scanFiles => 'Scan files';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'Original-file access is required for an exact comparison.';

  @override
  String get scanCancelled => 'Scan cancelled.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'Could not compare these files. Check media access and try again.';

  @override
  String get clearRemovableCache => 'Clear removable cache?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Clears expired temporary files and decoded thumbnail cache. Media, backups, preferences and vault data are kept.';

  @override
  String get clearCache => 'Clear cache';

  @override
  String get couldNotClearTheCache => 'Could not clear the cache.';

  @override
  String get keepOriginal => 'Keep original';

  @override
  String get selectUpTo2000ItemsAtA => 'Select up to 2,000 items at a time.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'Could not select the Recycle Bin. Try again.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'This item is unavailable. It may have expired or changed.';

  @override
  String get expiryUnavailable => 'Expiry unavailable';

  @override
  String get expiringToday => 'Expiring today';

  @override
  String get cancelSelection => 'Cancel selection';

  @override
  String get manageRecycleBin => 'Manage Recycle Bin';

  @override
  String get selectItems => 'Select items';

  @override
  String get emptyRecycleBin => 'Empty Recycle Bin';

  @override
  String get recycleBinUnavailable => 'Recycle Bin unavailable';

  @override
  String get recycleBinRequiresAndroid11 => 'Recycle Bin requires Android 11';

  @override
  String get nothingToRestore => 'Nothing to restore';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Photos and videos moved here can be restored before they expire.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'This device cannot show Android’s Recycle Bin in Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Shows media Android makes available to Nuvia. Android manages expiry.';

  @override
  String get loadMore => 'Load more';

  @override
  String get largeFiles => 'Large files';

  @override
  String get refresh => 'Refresh';

  @override
  String get largePhotosAndVideos => 'Large photos and videos';

  @override
  String get reviewFilesOf10MiBOrMore => 'Review files of 10 MiB or more';

  @override
  String get compareOriginalFilesOnDemand => 'Compare original files on demand';

  @override
  String get reviewMediaHeldByAndroid => 'Review media held by Android';

  @override
  String get clearApplicationCache => 'Clear application cache';

  @override
  String get checkingRemovableCache => 'Checking removable cache…';

  @override
  String get exactMatches => 'Exact matches';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Compare accessible public photos and videos. One original per group is always kept.';

  @override
  String get findDuplicates => 'Find duplicates';

  @override
  String get cancelScan => 'Cancel scan';

  @override
  String get noExactDuplicatesFound => 'No exact duplicates found';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Showing 256 copies. Review these, then scan again.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'Recycle Bin requires Android 11 or later.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Reclaimable after permanent removal.';

  @override
  String get largestFilesFirst => 'Largest files first';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Select items to move to the Recycle Bin.';

  @override
  String get noAccessibleFilesHere => 'No accessible files here';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'This action supports up to $countString items. Select a smaller set.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Share sheet opened for $countString items';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString moved to Recycle Bin';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString permanently deleted';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString unavailable';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString could not be completed or verified';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString added to Favorites.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString removed from Favorites.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString unavailable.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Selecting… $countString found';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, favorite';
  }

  @override
  String jumpToYear(String year) {
    return 'Jump to $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString days left',
      one: '1 day left',
    );
    return '$_temp0';
  }

  @override
  String mediaExpiryLabel(String name, String expiry) {
    return '$name, $expiry';
  }

  @override
  String scanMediaProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString media entries checked';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString candidates could not be read.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Match $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'Launch status: $status';
  }

  @override
  String get launchComplete => 'Complete';

  @override
  String get launchRecording => 'Recording';

  @override
  String get launchIncomplete => 'Incomplete';

  @override
  String get launchInterrupted => 'Interrupted';

  @override
  String get launchLegacy => 'Earlier report';

  @override
  String resetActiveFilters(int count) {
    return 'Reset filters ($count active)';
  }

  @override
  String get internalStorage => 'Internal storage';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'Rate us';

  @override
  String get playListingUnavailable => 'The Nuvia listing is unavailable.';

  @override
  String get proHeadline => 'A better gallery, |together.|';

  @override
  String get proIntro =>
      'If Nuvia is part of your day, help us keep it beautiful, fast and private.';

  @override
  String get proIndependent => 'Support independent development';

  @override
  String get proIndependentBody => 'Help SimpleCraft continue improving Nuvia.';

  @override
  String get proAdFree => 'Always ad-free';

  @override
  String get proAdFreeBody => 'Enjoy your memories without interruptions.';

  @override
  String get proPersonalization => 'Exclusive personalization';

  @override
  String get proPersonalizationBody =>
      'Special supporter icons and accent colors.';

  @override
  String get proRecognition => 'Pro supporter badge';

  @override
  String get proRecognitionBody => 'A small symbol of our appreciation.';

  @override
  String get proSupport => 'Support Nuvia';

  @override
  String get proUnavailable => 'Purchases are not available yet.';

  @override
  String get proPurchaseInfo => 'One-time purchase · No subscription';

  @override
  String get proRestore => 'Restore purchases';

  @override
  String get proChecking => 'Checking purchase…';

  @override
  String get proCheckout => 'Opening Google Play…';

  @override
  String get proPending =>
      'Payment pending. Benefits unlock after payment completes.';

  @override
  String get proRestoring => 'Restoring purchases…';

  @override
  String get proRestored => 'Purchase restored.';

  @override
  String get proNoPurchase => 'No Nuvia Pro purchase found.';

  @override
  String get proCanceled => 'Purchase canceled.';

  @override
  String get proFailed =>
      'Google Play billing is unavailable. Try again later.';

  @override
  String get proFinalizing => 'Finishing your purchase…';

  @override
  String get proUnconfirmed => 'Google Play could not confirm ownership.';

  @override
  String get proThanks => 'Thank you for your support.';

  @override
  String get proThanksBody =>
      'You’re helping us continue creating beautiful, private and thoughtfully crafted software.';

  @override
  String get proSignoff => 'With appreciation, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Champagne';

  @override
  String get proRewardBronze => 'Bronze';

  @override
  String get proRewardRose => 'Rose champagne';

  @override
  String get similarPhotos => 'Similar photos';

  @override
  String get similarReview => 'Review each photo. Similar images may differ.';

  @override
  String get noSimilarPhotos => 'No similar photos found';

  @override
  String get filterLandscape => 'Landscape';

  @override
  String get filterPortrait => 'Portrait';

  @override
  String get filterWidth => 'Width';

  @override
  String get filterHeight => 'Height';

  @override
  String get referencePhoto => 'Keep for comparison';
}
