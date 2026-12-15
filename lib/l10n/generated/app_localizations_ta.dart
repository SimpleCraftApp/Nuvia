// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Tamil (`ta`).
class AppLocalizationsTa extends AppLocalizations {
  AppLocalizationsTa([String locale = 'ta']) : super(locale);

  @override
  String get createDeviceAlbum => 'ஆல்பம் உருவாக்கு';

  @override
  String get renameDeviceAlbum => 'ஆல்பத்தின் பெயரை மாற்று';

  @override
  String get deviceAlbumName => 'ஆல்பத்தின் பெயர்';

  @override
  String get albumCreateLocation =>
      'DCIM, Pictures அல்லது Movies பகுதியில் ஒரு மூலக் கோப்புறையைத் தேர்ந்தெடுக்கவும்.';

  @override
  String get albumRenameLocation =>
      'இந்த ஆல்பம் உள்ள கோப்புறையைத் தேர்ந்தெடுக்கவும்.';

  @override
  String get deviceAlbumCreated => 'ஆல்பம் உருவாக்கப்பட்டது.';

  @override
  String get deviceAlbumRenamed => 'ஆல்பத்தின் பெயர் மாற்றப்பட்டது.';

  @override
  String get deviceAlbumConflict => 'இந்தப் பெயர் ஏற்கெனவே உள்ளது.';

  @override
  String get deviceAlbumFailed =>
      'பெயர், கோப்புறை, சேமிப்பக அணுகலைச் சரிபார்க்கவும்.';

  @override
  String get moveToDeviceAlbum => 'ஆல்பத்துக்கு நகர்த்து';

  @override
  String get copyToDeviceAlbum => 'ஆல்பத்துக்கு நகலெடு';

  @override
  String get searchDeviceAlbums => 'ஆல்பங்களைத் தேடு';

  @override
  String albumTransferProgress(int current, int total) {
    return '$total இல் $current செயலாக்கப்படுகிறது';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'முடிந்தவை $done · தவிர்த்தவை $skipped · தோல்வி $failed · மீதம் $remaining · உறுதியாகாதவை $unknown';
  }

  @override
  String get language => 'மொழி';

  @override
  String get systemDefault => 'கணினி இயல்புநிலை';

  @override
  String get appDisplayLanguage => 'செயலியின் மொழி';

  @override
  String get searchLanguages => 'மொழிகளைத் தேடு';

  @override
  String get noMatchingLanguages => 'மொழிகள் எதுவும் பொருந்தவில்லை';

  @override
  String get settings => 'அமைப்புகள்';

  @override
  String get videoPlayback => 'காணொளி இயக்கம்';

  @override
  String get privacySecurity => 'தனியுரிமையும் பாதுகாப்பும்';

  @override
  String get privateVault => 'தனிப்பட்ட பெட்டகம்';

  @override
  String get privateVaultSettings =>
      'Vault credential, biometrics மற்றும் திரை பாதுகாப்பு';

  @override
  String get appLock => 'செயலி பூட்டு';

  @override
  String get appLockSettings =>
      'Unlocking, automatic lock and recent apps -தொடர்ந்து படிக்கவும்';

  @override
  String get storageBackup => 'சேமிப்பும் காப்புப்பிரதியும்';

  @override
  String get recycleBin => 'மறுசுழற்சித் தொட்டி';

  @override
  String get reviewTrashedMedia =>
      'முகப்பு குறிச்சொற்கள் Reviews and Restore Destroyed ஊடகம்';

  @override
  String get duplicateFinder => 'Duplicate கண்டுபிடிப்பு';

  @override
  String get compareExactFiles =>
      'முகப்பு குறிச்சொற்கள் Compare files for exact matches';

  @override
  String get encryptedBackup =>
      'தனிப்பட்ட பெட்டகக் காப்புப்பிரதியும் மீட்டெடுப்பும்';

  @override
  String get backupVaultMedia =>
      'தனிப்பட்ட படங்களையும் வீடியோக்களையும் பாதுகாப்பாகக் காப்பெடுக்கவும்.';

  @override
  String get galleryBackupRestore =>
      'காட்சியகக் காப்புப்பிரதியும் மீட்டெடுப்பும்';

  @override
  String get backupGalleryMedia =>
      'காட்சியகக் கோப்புகள், பிடித்தவை மற்றும் ஆதரிக்கப்படும் அமைப்புகளைக் காப்பெடுக்கவும்.';

  @override
  String get preferences => 'preference விருப்பங்கள்';

  @override
  String get performanceDiagnostics => 'Performance சிகிச்சை';

  @override
  String get resetPreferences => 'Preferences திரும்பப் பெற';

  @override
  String get restoreAppearanceDefaults =>
      'முகப்பு குறிச்சொற்கள் Return appearance and gallery defaults';

  @override
  String get photos => 'படங்கள்';

  @override
  String get albums => 'ஆல்பங்கள்';

  @override
  String get favorites => 'பிடித்தவை';

  @override
  String get mediaManagementAccess => 'ஊடக மேலாண்மை அனுமதி';

  @override
  String get mediaManagementDescription =>
      'சிஸ்டம் மீண்டும் மீண்டும் உறுதிப்படுத்தல் கேட்காமல் படங்களையும் காணொளிகளையும் நிர்வகிக்க Nuvia வை அனுமதியுங்கள். ஊடகத்தை நீக்கும் முன் Nuvia தொடர்ந்து உறுதிப்படுத்தக் கேட்கும்.';

  @override
  String get accessAllowed => 'அனுமதி';

  @override
  String get accessNotAllowed => 'அனுமதிக்கப்படவில்லை';

  @override
  String get unavailable => 'அநியாயமான';

  @override
  String get accessRequiresAndroid12 => 'தேவை Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android மின்னஞ்சல் மேலாண்மை அமைப்புகள் கிடைக்கவில்லை.';

  @override
  String get movingToBin => 'போகும் போது bin...';

  @override
  String get deleting => 'நீக்க...';

  @override
  String get restoring => 'மீண்டும்...';

  @override
  String get movedToBin => 'மறுசுழற்சித் தொட்டிக்கு நகர்த்தப்பட்டது.';

  @override
  String get permanentlyDeleted => 'நிரந்தரமாக நீக்கப்பட்டது.';

  @override
  String get restored => 'மீட்டமைக்கப்பட்டது.';

  @override
  String get noChangesMade => 'மாற்றங்கள் செய்யப்படவில்லை';

  @override
  String get trashFailed =>
      'தேர்ந்தெடுக்கப்பட்ட பொருட்களை கையெழுத்துக்கு மாற்ற முடியவில்லை.';

  @override
  String get deleteFailed => 'தேர்ந்தெடுக்கப்பட்ட பொருட்களை நீக்க முடியவில்லை.';

  @override
  String get restoreFailed =>
      'தேர்ந்தெடுக்கப்பட்ட பொருட்களை திரும்பப் பெற முடியவில்லை.';

  @override
  String get confirmEmptyBin => 'மறுசுழற்சித் தொட்டி மறைக்க வேண்டுமா?';

  @override
  String get confirmDeletePermanently => 'நிரந்தரமாக நீக்கவா?';

  @override
  String get confirmMoveToBin => 'மறுசுழற்சித் தொட்டிக்கு நகர்த்தவா?';

  @override
  String get deletePermanently => 'நிரந்தரமாக நீக்கு';

  @override
  String get moveToBin => 'தொட்டிக்கு நகர்த்து';

  @override
  String get restore => 'மீட்டமை';

  @override
  String get cancel => 'ரத்துசெய்';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'மறுசுழற்சித் தொட்டியில் அணுகக்கூடிய ஊடகங்களை நிரந்தரமாக நீக்குங்கள். ஒவ்வொரு உறுதிப்படுத்தலிலும் $limitString உருப்படிகள் வரை நீக்கலாம். அவற்றை மீட்டெடுக்க முடியாது.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'இந்த உருப்படிகள் நிரந்தரமாக நீக்கப்படும். மறுசுழற்சித் தொட்டியிலிருந்து இவற்றை மீட்டெடுக்க முடியாது.',
      one:
          'இந்த உருப்படி நிரந்தரமாக நீக்கப்படும். மறுசுழற்சித் தொட்டியிலிருந்து இதை மீட்டெடுக்க முடியாது.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'காலாவதியாகும் முன் இந்த உருப்படிகளை மறுசுழற்சித் தொட்டியிலிருந்து மீட்டெடுக்கலாம்.',
      one:
          'காலாவதியாகும் முன் இந்த உருப்படியை மறுசுழற்சித் தொட்டியிலிருந்து மீட்டெடுக்கலாம்.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'முடிவு $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString தேர்ந்தெடுக்கப்பட்டது';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString படங்கள்',
      one: '$countString படம்',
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
      other: '$countString காணொளிகள்',
      one: '$countString காணொளி',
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
      other: '$countString உருப்படிகள்',
      one: '$countString உருப்படி',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'தனிச்சிறப்பு நிறம்';

  @override
  String get customColor => 'Custom குளிர்';

  @override
  String get general => 'பொது';

  @override
  String get interfaceFont => 'இடைமுக எழுத்துரு';

  @override
  String get interfaceScale => 'இடைமுக அளவு';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'பொத்தான்கள், உரை மற்றும் பிற இடைமுகக் கூறுகளின் அளவை மாற்றுங்கள்.';

  @override
  String get navigationBar => 'வழிசெலுத்தல் பட்டை';

  @override
  String get glassSizeAndPosition => 'கண்ணாடி விளைவு, அளவு மற்றும் இடம்';

  @override
  String get theme => 'தோற்றம்';

  @override
  String get galleryAppearance => 'கேலரியின் தோற்றம்';

  @override
  String get animations => 'அசைவூட்டங்கள்';

  @override
  String get interfaceMotion => 'இடைமுக அசைவூட்டம்';

  @override
  String get hapticFeedback => 'தொடு அதிர்வு';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'தட்டும்போதும் பிற செயல்களின்போதும் மெலிதான அதிர்வை உணருங்கள்.';

  @override
  String get gallery => 'கேலரி';

  @override
  String get photoGrid => 'புகைப்படம் grid';

  @override
  String get columnsPerRow => 'பகுதிகள் per row';

  @override
  String get albumGrid => 'ஆல்பம் grid';

  @override
  String get albumCoverSize => 'பதிவிறக்கம் Cover Size';

  @override
  String get defaultTab => 'பொத்தானை Tab';

  @override
  String get opensOnLaunch => 'திறப்பு திறப்பு திறப்பு';

  @override
  String get defaultSorting => 'Default வடிவமைப்பு';

  @override
  String get timelineGrouping => 'Timeline குழு';

  @override
  String get galleryLabels => 'Gallery அடையாளங்கள்';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'முகப்பு குறிச்சொற்கள் Filenames, badges and date headings';

  @override
  String get moveToRecycleBin => 'மறுசுழற்சித் தொட்டிக்கு நகர்த்து';

  @override
  String get searchPhotos => 'படங்களைத் தேடு';

  @override
  String get closeSearch => 'நெருங்கிய தேடல்';

  @override
  String get clearSearch => 'தெளிவான தேடல்';

  @override
  String get galleryOptions => 'Gallery தேர்வுகள்';

  @override
  String get closeGalleryOptions => 'முகப்பு Gallery Options';

  @override
  String get sortBy => 'வடிவமைப்பு by';

  @override
  String get sortDetails => 'விவரங்கள் Sort Details';

  @override
  String get groupBy => 'குழு by';

  @override
  String get gridColumns => 'வடிகட்டி Columns';

  @override
  String get selectAll => 'தேர்ந்தெடுக்க All';

  @override
  String removeMedia(String items) {
    return 'பதிவிறக்கம் செய்க $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString உருப்படிகள் தேர்ந்தெடுக்கப்பட்டன',
      one: '$countString உருப்படி தேர்ந்தெடுக்கப்பட்டது',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size கிடைக்கும்';
  }

  @override
  String storagePhotoSize(String size) {
    return 'புகைப்படங்கள் $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'வீடியோக்கள் $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'மற்றவை $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$total இல் $used பயன்படுத்தப்பட்டுள்ளது · $available காலியாக உள்ளது';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache cleared. $size டிஸ்கில் வெளியிடப்பட்டது.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk டிஸ்கில் · $memory நினைவகம்';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size உறுதிப்படுத்தப்பட்ட பதிப்புகளில்';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString கோப்புகள் · தலா $size',
      one: '$countString கோப்பு · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference =>
      'இந்த அமைப்பைச் சேமிக்க முடியவில்லை.';

  @override
  String get playbackSpeed => 'இயக்க வேகம்';

  @override
  String get removeLocationOnShare => 'Share இல் இடத்தை நீக்கவும்';

  @override
  String get videoDefaults => 'Video தவறுகள்';

  @override
  String get unavailableTapToTryAgain =>
      'முயற்சி செய்யாதது முயற்சி செய்யாதது முயற்சி செய்யுங்கள்';

  @override
  String get loading => 'பதிவிறக்கம்...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Share JPEG copies with metadata removed. மற்ற வடிவங்கள் தடை செய்யப்படுகின்றன.';

  @override
  String get autoplayVideos => 'காணொளிகளைத் தானாக இயக்கு';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'விளையாட்டு விளையாட திறந்த போது பொது கேலரி';

  @override
  String get startMuted => 'முதலமைச்சர் MUTED';

  @override
  String get openVideosWithSoundOff => 'திறந்த வீடியோக்கள் with sound off';

  @override
  String get rememberPosition => 'நிலையை நினைவில்';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'முகப்பு குறிச்சொற்கள் Recent public videos where you left off';

  @override
  String get cropToFill => 'குளிர்பானம் முழுவதும்';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'முகப்பு குறிச்சொற்கள் Fill the screen instead of fit the whole frame';

  @override
  String get repeatVideos => 'மீண்டும் Video';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'இறுதி முடிந்தவுடன் தற்போதைய வீடியோவை மீண்டும்';

  @override
  String feedbackInstructions(String address) {
    return 'உங்கள் மின்னஞ்சல் பயன்பாட்டைத் திறந்து $address இல் எழுதுங்கள்.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'பதிப்பு $version · கட்டப்பட்டது $build';
  }

  @override
  String get sendFeedback => 'Feedback அனுப்பவும்';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'இந்தச் சாதனத்தில் மின்னஞ்சல் வசதி இல்லை.';

  @override
  String get close => 'மூடு';

  @override
  String get madeWithBySimpleCraft => 'SimpleCraft ❤️ உடன் உருவாக்கியது.';

  @override
  String get aboutNuvia => 'Nuvia பற்றி';

  @override
  String get nuviaLogo => 'Nuvia சின்னம்';

  @override
  String get openSourceLicenses => 'open source உரிமம்';

  @override
  String get cancelOperation => 'அந்நிய செலாவணி';

  @override
  String get clearSelection => 'தெளிவான தேர்வு';

  @override
  String get shareSelected => 'தேர்ந்தெடுக்கப்பட்ட';

  @override
  String get removeSelectedMedia => 'தேர்ந்தெடுக்கப்பட்ட மென்பொருள்';

  @override
  String get organizeSelection => 'Selection தேர்வு';

  @override
  String get selectionActions => 'Selection நடவடிக்கை';

  @override
  String get loadingGallery => 'பதிவிறக்கம் Gallery';

  @override
  String get loadingYourGallery => 'பதிவிறக்கம் Your Gallery';

  @override
  String get galleryIsUnavailable => 'Gallery கிடைக்கவில்லை';

  @override
  String get tryCheckingMediaAccessAgain =>
      'மீண்டும் ஊடகம் Access ஐ சரிபார்க்க முயற்சி செய்யவும்.';

  @override
  String get retry => 'திரும்பி';

  @override
  String get allowAccessToYourMedia => 'உங்களுடைய ஊடகம் Access';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia நீங்கள் இந்த சாதனத்தில் அனுமதிக்கும் புகைப்படங்கள் மற்றும் வீடியோக்களை காட்டுகிறது.';

  @override
  String get openSettings => 'அமைப்புகளைத் திற';

  @override
  String get allowAccess => 'அனுமதி Access';

  @override
  String get limitedLibraryAccess => 'Librarian Access வடிவமைப்பு';

  @override
  String get manageAccess => 'அணுகல் Management';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'இறுதியாக அல்லது தற்போதைய Android நடவடிக்கை நிறுத்தவும்.';

  @override
  String get couldNotCancelThisAction => 'இந்த நடவடிக்கை நிறுத்த முடியாது.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'தற்போதைய ஸ்கூல் விண்டோவில் ஒரு இறுதி புள்ளி தேர்வு செய்யவும்.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'இந்த தேர்வுக்கு பொருந்தும் பொருட்கள் கிடையாது.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'தேர்வு முடிவு செய்ய முடியாது.இன்னும் முயற்சி செய்யுங்கள்.';

  @override
  String get mediaManagementIsUnavailable =>
      'மென்பொருள் மேலாண்மை கிடைக்கவில்லை.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'இத்தகைய பொருட்கள் முடிவுக்கு வருவதற்கு முன்பே இந்த பொருட்கள் மீட்கவும்.';

  @override
  String get requiresAndroid11OrLater => 'தேவை Android 11 அல்லது அதற்கு மேல்.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'நிரந்தரமாக நீக்கிய பிறகு மீட்டெடுக்க முடியாது.';

  @override
  String get sharing => 'பகிர்ந்து...';

  @override
  String get noChangesMade2 => 'எந்த மாற்றமும் இல்லை';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'எதுவும் பகிர்ந்து கொள்ள முடியாது. மட்டுமே ஆதரவு JPEG புகைப்படங்கள் இடமில்லை பகிர்ந்து கொள்ள முடியும்';

  @override
  String get noMediaWasChanged => 'எந்த மாற்றமும் இல்லை.';

  @override
  String get couldnTShareTheSelectedItems =>
      'தேர்ந்தெடுக்கப்பட்ட பொருட்களை பகிர்ந்து கொள்ள முடியாது.';

  @override
  String get chooseUpTo2000ItemsAtA =>
      'அதே நேரத்தில் 2,000 க்கும் மேற்பட்ட பொருட்கள் தேர்வு செய்யவும்.';

  @override
  String get favoritesAreUpToDate => 'Favorites இப்போது கிடைக்கும்.';

  @override
  String get couldNotUpdateFavorites => 'Favorites இல் பதிவேற்ற முடியாது.';

  @override
  String get copyToPrivateVault => 'தனிப்பட்ட பெட்டகத்துக்கு நகலெடு';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'சரிபார்க்கப்பட்ட மறைகுறியாக்கப்பட்ட நகல்களை உருவாக்குங்கள். அசல் கோப்புகள் உங்கள் கேலரியில் இருக்கும்.';

  @override
  String get moveToPrivateVault => 'தனிப்பட்ட பெட்டகத்துக்கு நகர்த்து';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'குறியீட்டு பதிப்புகளை சரிபார்க்கவும், பின்னர் Android ஒப்புதல் மூலம் ஆவணங்களை வெளியேற்றவும்.';

  @override
  String get addToFavorites => 'Add to விருப்பங்கள்';

  @override
  String get removeFromFavorites => 'Favorites பற்றிய தகவல்கள்';

  @override
  String get selectAllMatchingItems => 'தேர்ந்தெடுக்கவும் All matching items';

  @override
  String get selectRangeInThisWindow =>
      'Select range in this window இந்த விண்டோவில்';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android முதலீட்டுக்கு அணுகல் நிராகரிக்கப்பட்டது.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'கையெழுத்து திறக்க முடியவில்லை.இன்னும் முயற்சி செய்யுங்கள்.';

  @override
  String get selecting => 'தேர்வு...';

  @override
  String get tapTheLastItemInTheRange => 'முந்தைய கட்டுரைதொடர்புடைய முடிவுகள்';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'அந்த மாதம் அழுத்தமான நேரத்தை விட அதிகமாக உள்ளது.';

  @override
  String get thisItemIsNoLongerAvailable => 'இந்த விஷயம் இனி கிடைக்கவில்லை.';

  @override
  String get couldNotLoadMedia => 'மென்பொருள் சேமிக்க முடியாது';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'மீண்டும் உங்கள் புத்தகத்தை புதுப்பிக்க முயற்சி செய்யுங்கள்.';

  @override
  String get noFavoritesYet => 'Favorites இப்போது இல்லை';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'மென்பொருள் பார்வையாளரின் இதயத்தில் கிளிக் செய்யவும் ஒரு விருப்பத்தை சேர்க்கவும்.';

  @override
  String get noMatchingMedia => 'பொருந்தும் ஊடகம் இல்லை';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'ஒரு வேறு தேடல் முயற்சி அல்லது உங்கள் வடிகட்டிகள் மாற்ற.';

  @override
  String get noPhotosOrVideosYet =>
      'இல்லை புகைப்படங்கள் அல்லது வீடியோக்கள் இன்னும்';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'நீங்கள் அணுக முடியும் மென்பொருள் இங்கே தானாகவே காண்பிக்கப்படும்.';

  @override
  String get selectDateGroup => 'தேர்ந்தெடுக்க Date Group';

  @override
  String get retryLoadingMedia => 'பதிவிறக்கம் Loading ஊடகம்';

  @override
  String get video => 'காணொளி';

  @override
  String get photo => 'படம்';

  @override
  String get fastScroll => 'விரைவான scroll';

  @override
  String get jumpToDate => 'விரைவில் விரைவில்';

  @override
  String get jumpToLoadedDates => 'பதிவிறக்கம் செய்க Updates';

  @override
  String get dateTakenNewestFirst => 'முகப்பு குறிச்சொற்கள் Latest First';

  @override
  String get dateTakenOldestFirst => 'முகப்பு குறிச்சொற்கள் Oldest first';

  @override
  String get dateAddedNewestFirst => 'முகப்பு குறிச்சொற்கள் Latest first';

  @override
  String get dateAddedOldestFirst => 'முகப்பு குறிச்சொற்கள் Oldest first';

  @override
  String get filenameAToZ => 'வடிவமைப்பு A to Z';

  @override
  String get filenameZToA => 'பெயர் · Z to A';

  @override
  String get fileSizeLargestFirst => 'முகப்பு குறிச்சொற்கள் Biggest First';

  @override
  String get fileSizeSmallestFirst => 'முகப்பு குறிச்சொற்கள் Smallest first';

  @override
  String get none => 'எந்த';

  @override
  String get day => 'நாள்';

  @override
  String get month => 'சந்திரன்';

  @override
  String get year => 'வருடம்';

  @override
  String get unknownDate => 'அறியப்படாத நாள்';

  @override
  String get today => 'இன்று';

  @override
  String get yesterday => 'நேற்று';

  @override
  String get allMedia => 'அனைத்து ஊடகங்களும்';

  @override
  String get videos => 'காணொளிகள்';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'அடுத்த அணுகுமுறையை அணுக முடியாது.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'சுயவிவர முறையில் உருவாக்கிய சோதனைப் பதிப்பு தேவை.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android மதிப்பீடுகள் கிடைக்கவில்லை.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'மீண்டும் ஒரு ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல் ஸ்கூல்';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Start a session, browse the gallery, then return here to stop and copy the report.தொடர்ந்து படிக்கவும்.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'பதிவுகள் நேரம், நினைவகம் மற்றும் கோரிக்கை எண்ணிக்கை உள்ளன.';

  @override
  String get stop => 'நிறுத்த';

  @override
  String get start => 'முதலீடு';

  @override
  String get reset => 'மீண்டும்';

  @override
  String get done => 'முடிந்தது';

  @override
  String get performanceReportCopied => 'Performance Report பதிப்புரிமை';

  @override
  String get copyReport => 'பதிப்பு Report';

  @override
  String get nextLaunchArmed => 'அடுத்த கட்டுரைArmed';

  @override
  String get recordNextLaunch => 'அடுத்த பதிவிறக்கம் Next launch';

  @override
  String get waitForNextLaunchArmedForACold =>
      'ஒரு குளிர் தொடக்க, திறக்க Android அமைப்புகள் → Apps → Nuvia → Force stop, பின்னர் அதன் தொடக்க அடையாளத்தில் Nuvia மீண்டும் திறக்க.';

  @override
  String get launchReportCopied => 'பதிப்பு பதிப்பு பதிப்பு பதிப்பு பதிப்பு';

  @override
  String get copyLaunchReport => 'பதிவிறக்கம் Start Report';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Frame-budget estimates and Android window deadlines are separate from display refresh and presented FPS.தொடர்ந்து படிக்கவும்.';

  @override
  String get yourGallery => 'உங்கள் Gallery';

  @override
  String get recentPhotos => 'புகைப்படங்கள் Recent படங்கள்';

  @override
  String get tuesday18August => 'Tuesday, 18 ஆகஸ்ட்';

  @override
  String get followSystem => 'சிஸ்டம் அமைப்பைப் பின்பற்று';

  @override
  String get light => 'ஒளி';

  @override
  String get dark => 'குளிர்';

  @override
  String get amoledBlack => 'AMOLED மாளிகை';

  @override
  String get fullAnimations => 'முழு animations';

  @override
  String get reducedMotion => 'சிறிய நடவடிக்கை';

  @override
  String get minimalAnimations => 'Minimum அனிமேஷன்';

  @override
  String get lastUsedTab => 'முந்தைய கட்டுரைTab';

  @override
  String get obsidian => 'அப்சிடியன்';

  @override
  String get azure => 'வான்நீலம்';

  @override
  String get orchid => 'ஆரோக்கியம்';

  @override
  String get copper => 'கோபம்';

  @override
  String get rose => 'ரோஜா';

  @override
  String get wallpaper => 'கையெழுத்து';

  @override
  String get selected => 'தேர்ந்தெடுக்க';

  @override
  String get wallpaperAccent => 'கையெழுத்து accent';

  @override
  String get apply => 'பயன்பாடு';

  @override
  String get hexColor => 'Hex குளிர்';

  @override
  String get sixDigitsFrom09AndAF => '6 எண்கள், 0–9 மற்றும் A–F';

  @override
  String get comfortable => 'அழகு Comfort';

  @override
  String get compact => 'கோபம் compact';

  @override
  String get groupPhotosByDate => 'முகப்பு குறிச்சொற்கள் Group படங்கள் by date';

  @override
  String get appliesWhenSortedByDate => 'அந்நிய செலாவணி அந்நிய செலாவணி';

  @override
  String get filenames => 'Filenames பெயர்';

  @override
  String get videoDuration => 'Video காலம்';

  @override
  String get animatedMediaBadges => 'அனிமேஷன் ஊடகம் badges';

  @override
  String get dateHeadings => 'Date தலைப்புகள்';

  @override
  String get resetGalleryPreferences => 'Reset Gallery விருப்பங்கள்';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Restore default appearance, language, startup and gallery display அமைப்புகள்.உங்கள் மென்பொருள், விருப்பங்கள், vault, backups and security அமைப்புகள் are kept.';

  @override
  String get preferencesCouldNotBeReset =>
      'preferences திரும்பப் பெற முடியாது.';

  @override
  String get preferenceStorageIsUnavailable =>
      'அமைப்புகளைச் சேமிக்க முடியவில்லை.';

  @override
  String get all => 'அனைத்தும்';

  @override
  String get favoritesOnly => 'Favorites மட்டுமே';

  @override
  String get dateRange => 'Date விகிதம்';

  @override
  String get clearDateRange => 'தெளிவான Date Range';

  @override
  String get folder => 'முகப்பு Folder';

  @override
  String get folderSelected => 'தேர்ந்தெடுக்கப்பட்ட கோப்பு';

  @override
  String get clearFolder => 'தெளிவான கோப்பு';

  @override
  String get chooseFolder => 'தேர்ந்தெடுக்கவும் folder';

  @override
  String get retryLoadingFolders => 'பதிவிறக்கம் Retry Loading Folders';

  @override
  String get noAccessibleFolders => 'அணுக முடியாத பதிவுகள்';

  @override
  String get private => 'தனியார்';

  @override
  String get couldNotLoadAlbums => 'ஆல்பங்கள் பதிவிறக்க முடியாது';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'மீண்டும் உங்கள் ஆல்பங்களை புதுப்பிக்க முயற்சி.';

  @override
  String get noAlbumsYet => 'No ஆல்பங்கள் இப்போது';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'இணையதளங்கள் இங்கே தானாகவே காண்பிக்கப்படும்.';

  @override
  String get deviceAlbums => 'Device ஆல்பங்கள்';

  @override
  String get about => 'பற்றி';

  @override
  String get writeToSimpleCraft => 'எழுதுவது SimpleCraft';

  @override
  String get privacyPolicy => 'தனியுரிமைக் கொள்கை';

  @override
  String get privacyPolicyLaunchFailed =>
      'தனியுரிமைக் கொள்கையைத் திறக்க முடியவில்லை. முகவரியை உலாவியில் திறந்து பாருங்கள்.';

  @override
  String get versionAndLicenses => 'பதிப்பு & licenses';

  @override
  String get tinted => 'குழப்பம்';

  @override
  String get frostedGlass => 'குளிர்ந்த கண்ணாடி';

  @override
  String get soft => 'மென்மையான';

  @override
  String get balanced => 'Balanced சக்தி';

  @override
  String get strong => 'வலுவான';

  @override
  String get auto => 'கார்';

  @override
  String get disableBottomBarAutoHide => 'கார்ப்பரேட் கீழே குழப்பம்';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'navigation bar பார்வையாளராக இருங்கள்.';

  @override
  String get glass => 'கண்ணாடி';

  @override
  String get glassStyle => 'Glass வடிவமைப்பு';

  @override
  String get glassStrength => 'கண்ணாடி Strength';

  @override
  String get glassColor => 'குளிர்பானம்';

  @override
  String get glassBlur => 'கண்ணாடி Blur';

  @override
  String get glassOpacity => 'கண்ணாடி Opacity';

  @override
  String get shapeAndPosition => 'வடிவமைப்பு and position';

  @override
  String get roundEnds => 'சுற்று முடிவு';

  @override
  String get glassHeight => 'கண்ணாடி உயரம்';

  @override
  String get glassWidth => 'கண்ணாடி அகலம்';

  @override
  String get barPosition => 'Bar நிலையம்';

  @override
  String get resetToDefaults => 'மீண்டும் default';

  @override
  String get iconChoicesUnavailable => 'தேர்தல் ஆணையம் தேர்தல் ஆணையம்';

  @override
  String get nuviaIcon => 'Nuvia ஐகான்';

  @override
  String get iconChangeFailed => 'மாற்றம் மாற்றம் மாற்றம்';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'உங்கள் பதிவிறக்கம் ஒரு நிமிடம் புதுப்பிக்க முடியும்.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'மாற்றம் செய்ய முடியாது.தொடர்ந்து முயற்சி செய்யுங்கள்.';

  @override
  String get appIconOnYourHomeScreen => 'முகப்புத் திரையில் செயலியின் ஐகான்';

  @override
  String get searchFilesAndFolders => 'தேடல் கோப்புகள் & Folders';

  @override
  String get newest => 'புதிய';

  @override
  String get oldest => 'பழைய';

  @override
  String get name => 'பெயர்';

  @override
  String get size => 'அளவு';

  @override
  String get availableWhenSortingByDate => 'அந்நிய செலாவணி அந்நிய செலாவணி';

  @override
  String get deviceStorage => 'சாதனச் சேமிப்பகம்';

  @override
  String get retryStorageOverview => 'Retry Storage பற்றிய தகவல்கள்';

  @override
  String get readingInternalStorage => 'Internal Storage பற்றிய தகவல்கள்...';

  @override
  String get freeUpSpace => 'இலவச இடங்கள்';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'சேமிப்பு கிடைக்கவில்லை.ஊடகம் access check and try again.';

  @override
  String get compareOriginalFiles => 'முதன்மை கட்டுரைகள் ஒப்பிடுகதா?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia உண்மையான போட்டிகளை சரிபார்க்க ஆரம்ப பைட்டுகளை ஓதுகிறது.எல்லாமே இந்த சாதனத்தில் இருக்கின்றன.';

  @override
  String get scanFiles => 'Scan கோப்புகள்';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'ஆங்கிலத்தில் இதை Single Orgasm, Multiple Orgasm என்றும் கூறுகிறார்கள்.';

  @override
  String get scanCancelled => 'Scan நிறுத்தப்பட்டது';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'இந்த கோப்புகளை ஒப்பிட முடியாது.ஊடகம் access check and try again.';

  @override
  String get clearRemovableCache => 'தெளிவான காட்சி காட்சி?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Clears expired temporary files and decoded mini cache.ஊடகம், backups, preferences and vault data are kept.தொடர்ந்து படிக்கவும்';

  @override
  String get clearCache => 'தெளிவான cache';

  @override
  String get couldNotClearTheCache => 'காங்கிரஸ் கட்சி தெளிக்க முடியவில்லை.';

  @override
  String get keepOriginal => 'முதன்மைக் கட்டுரைகள்';

  @override
  String get selectUpTo2000ItemsAtA =>
      'ஒரே நேரத்தில் 2,000 க்கும் மேற்பட்ட பொருட்கள் தேர்ந்தெடுக்கவும்.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'தேர்ந்தெடுக்க முடியாது மறுசுழற்சித் தொட்டி. try again.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      '* விடைத்தாளில் தேர்வு எண், பெயர் அல்லது வேறு குறியீடு எழுதக் கூடாது.';

  @override
  String get expiryUnavailable => 'இறுதி காலம் Unavailable';

  @override
  String get expiringToday => 'இன்று முடிவு';

  @override
  String get cancelSelection => 'தேர்வு cancellation';

  @override
  String get manageRecycleBin => 'பதிவிறக்கம் மறுசுழற்சித் தொட்டி';

  @override
  String get selectItems => 'தேர்வு பொருட்கள்';

  @override
  String get emptyRecycleBin => 'மறுசுழற்சித் தொட்டியைக் காலியாக்கு';

  @override
  String get recycleBinUnavailable => 'மறுசுழற்சித் தொட்டி கிடைக்கவில்லை';

  @override
  String get recycleBinRequiresAndroid11 => 'புதுப்பிக்க Bin தேவை Android 11';

  @override
  String get nothingToRestore => 'மீட்பு எதுவும் இல்லை';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'இதில் மாற்றப்பட்ட புகைப்படங்கள் மற்றும் வீடியோக்கள் முடிவுக்கு வருவதற்கு முன்பே மீட்க முடியும்.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'இந்த சாதனம் Android\'s மறுசுழற்சித் தொட்டி Nuvia இல் காட்ட முடியாது.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'காட்டுகிறது மென்பொருள் Android Nuvia. Android மேலாளர்கள் முடிவு செய்கிறது.';

  @override
  String get loadMore => 'மேலும் load';

  @override
  String get largeFiles => 'பெரிய கோப்புகள்';

  @override
  String get refresh => 'குளிர்';

  @override
  String get largePhotosAndVideos => 'பெரிய புகைப்படங்கள் மற்றும் வீடியோக்கள்';

  @override
  String get reviewFilesOf10MiBOrMore => 'பதிவிறக்கம் செய்க 10 MiB or more';

  @override
  String get compareOriginalFilesOnDemand =>
      'முதன்மை கட்டுரை: Compare original files on demand';

  @override
  String get reviewMediaHeldByAndroid => 'பதிவிறக்கம் செய்க Android';

  @override
  String get clearApplicationCache => 'தெளிவான பயன்பாடு cache';

  @override
  String get checkingRemovableCache => 'கண்காணிப்பு Cache...';

  @override
  String get exactMatches => 'சரியான விளையாட்டுகள்';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'ஆங்கிலத்தில் இதை Single Orgasm, Multiple Orgasm என்றும் கூறுகிறார்கள்.';

  @override
  String get findDuplicates => 'duplicate கிடைக்கும்';

  @override
  String get cancelScan => 'ஸ்கேன் ஸ்கேன்';

  @override
  String get noExactDuplicatesFound => 'சரியான duplicates காணப்படவில்லை';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      '256 பதிப்புகள் காட்டுகிறது.இவை மீண்டும் சரிபார்க்கவும், பின்னர் மீண்டும் ஸ்கேன் செய்யவும்.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'மறுசுழற்சித் தொட்டி தேவை Android 11 அல்லது அதற்கு மேல்.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'நிலையான அழுத்தத்தை பின்பற்றுவது.';

  @override
  String get largestFilesFirst => 'முதன்முதலாக பெரிய கோப்புகள்';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Select items to move to the மறுசுழற்சித் தொட்டி என்பதை கிளிக் செய்யவும்.';

  @override
  String get noAccessibleFilesHere => 'இங்கே கிளிக் செய்ய முடியாத கோப்புகள்';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'இந்த நடவடிக்கை $countString பொருட்கள் வரை ஆதரிக்கிறது.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Share sheet opened for $countString பொருட்கள்';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString மறுசுழற்சித் தொட்டி க்கு மாற்றப்பட்டது';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString முழுமையாக நீக்கப்பட்டது';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString கிடைக்கவில்லை';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString முழுமையாக அல்லது உறுதிப்படுத்தப்படவில்லை';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString உருப்படிகள் பிடித்தவையில் சேர்க்கப்பட்டன.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString எடுக்கப்பட்டது Favorites.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString கிடைக்கவில்லை.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'தேர்ந்தெடுக்க... $countString காணப்பட்டவை';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, பிடித்த';
  }

  @override
  String jumpToYear(String year) {
    return '$year க்கு செல்லவும்';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'இன்னும் $countString நாட்கள்',
      one: 'இன்னும் $countString நாள்',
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

    return '$countString மின்னஞ்சல் பதிவுகள் சரிபார்க்கப்பட்டது';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString உருப்படிகளைப் படிக்க முடியவில்லை.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'பொருத்தம் $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'தொடக்க நிலை: $status';
  }

  @override
  String get launchComplete => 'முழுமையான';

  @override
  String get launchRecording => 'பதிவு';

  @override
  String get launchIncomplete => 'முழுமையான';

  @override
  String get launchInterrupted => 'நிறுத்த';

  @override
  String get launchLegacy => 'முந்தைய பதிவு';

  @override
  String resetActiveFilters(int count) {
    return 'புதுப்பிக்கப்பட்ட வடிகட்டிகள் ($count active)';
  }

  @override
  String get internalStorage => 'Internal சேமிப்பு';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'செயலியை மதிப்பிடுங்கள்';

  @override
  String get playListingUnavailable => 'Nuvia கடைப் பக்கம் கிடைக்கவில்லை.';

  @override
  String get proHeadline => '|ஒன்றாக|, ஒரு சிறந்த கேலரி.';

  @override
  String get proIntro =>
      'Nuvia உங்கள் அன்றாட வாழ்வின் ஒரு பகுதியாக இருந்தால், அதை அழகாகவும் வேகமாகவும் தனியுரிமையுடனும் வைத்திருக்க உதவுங்கள்.';

  @override
  String get proIndependent => 'சுயாதீன மேம்பாட்டை ஆதரியுங்கள்';

  @override
  String get proIndependentBody =>
      'Nuvia-வைத் தொடர்ந்து மேம்படுத்த SimpleCraft-க்கு உதவுங்கள்.';

  @override
  String get proAdFree => 'எப்போதும் விளம்பரமின்றி';

  @override
  String get proAdFreeBody => 'இடையூறின்றி உங்கள் நினைவுகளை ரசிக்கலாம்.';

  @override
  String get proPersonalization => 'பிரத்யேகத் தனிப்பயனாக்கம்';

  @override
  String get proPersonalizationBody =>
      'ஆதரவாளர்களுக்கான சிறப்பு ஐகான்களும் சிறப்பு நிறங்களும்.';

  @override
  String get proRecognition => 'Pro ஆதரவாளர் பேட்ஜ்';

  @override
  String get proRecognitionBody => 'எங்கள் நன்றியின் சிறிய அடையாளம்.';

  @override
  String get proSupport => 'Nuvia-வை ஆதரியுங்கள்';

  @override
  String get proUnavailable => 'வாங்கும் வசதி இன்னும் கிடைக்கவில்லை.';

  @override
  String get proPurchaseInfo => 'ஒருமுறை வாங்கினால் போதும் · சந்தா இல்லை';

  @override
  String get proRestore => 'வாங்கியவற்றை மீட்டெடு';

  @override
  String get proChecking => 'வாங்கியதைச் சரிபார்க்கிறது…';

  @override
  String get proCheckout => 'Google Play திறக்கிறது…';

  @override
  String get proPending =>
      'பணம் செலுத்துவது நிலுவையில் உள்ளது. செலுத்திய பின் பலன்கள் கிடைக்கும்.';

  @override
  String get proRestoring => 'வாங்கியவற்றை மீட்டெடுக்கிறது…';

  @override
  String get proRestored => 'வாங்கியது மீட்டெடுக்கப்பட்டது.';

  @override
  String get proNoPurchase => 'Nuvia Pro வாங்கிய பதிவு எதுவும் கிடைக்கவில்லை.';

  @override
  String get proCanceled => 'வாங்குவது ரத்து செய்யப்பட்டது.';

  @override
  String get proFailed =>
      'Google Play கட்டணச் சேவை கிடைக்கவில்லை. பிறகு மீண்டும் முயலுங்கள்.';

  @override
  String get proFinalizing => 'வாங்குவதை நிறைவு செய்கிறது…';

  @override
  String get proUnconfirmed => 'வாங்கியதை Google Play உறுதிசெய்ய முடியவில்லை.';

  @override
  String get proThanks => 'உங்கள் ஆதரவுக்கு நன்றி.';

  @override
  String get proThanksBody =>
      'அழகான, தனியுரிமையை மதிக்கும் மென்பொருளை அக்கறையுடன் தொடர்ந்து உருவாக்க நீங்கள் உதவுகிறீர்கள்.';

  @override
  String get proSignoff => 'நன்றியுடன், SimpleCraft.';

  @override
  String get proRewardChampagne => 'ஷாம்பெயின்';

  @override
  String get proRewardBronze => 'வெண்கலம்';

  @override
  String get proRewardRose => 'ரோஸ் ஷாம்பெயின்';

  @override
  String get similarPhotos => 'ஒத்த படங்கள்';

  @override
  String get similarReview =>
      'ஒவ்வொரு படத்தையும் சரிபார்க்கவும். வேறுபாடுகள் இருக்கலாம்.';

  @override
  String get noSimilarPhotos => 'ஒத்த படங்கள் இல்லை';

  @override
  String get filterLandscape => 'கிடைமட்டம்';

  @override
  String get filterPortrait => 'செங்குத்து';

  @override
  String get filterWidth => 'அகலம்';

  @override
  String get filterHeight => 'உயரம்';

  @override
  String get referencePhoto => 'ஒப்பிடுவதற்காக வைத்திரு';
}
