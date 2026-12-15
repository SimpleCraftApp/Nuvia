// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Hindi (`hi`).
class AppLocalizationsHi extends AppLocalizations {
  AppLocalizationsHi([String locale = 'hi']) : super(locale);

  @override
  String get createDeviceAlbum => 'एल्बम बनाएँ';

  @override
  String get renameDeviceAlbum => 'एल्बम का नाम बदलें';

  @override
  String get deviceAlbumName => 'एल्बम का नाम';

  @override
  String get albumCreateLocation =>
      'DCIM, Pictures या Movies में कोई मुख्य फ़ोल्डर चुनें।';

  @override
  String get albumRenameLocation => 'वह फ़ोल्डर चुनें जिसमें यह एल्बम है।';

  @override
  String get deviceAlbumCreated => 'एल्बम बनाया गया।';

  @override
  String get deviceAlbumRenamed => 'एल्बम का नाम बदला गया।';

  @override
  String get deviceAlbumConflict => 'यह नाम पहले से मौजूद है।';

  @override
  String get deviceAlbumFailed => 'नाम, फ़ोल्डर और स्टोरेज की अनुमति जाँचें।';

  @override
  String get moveToDeviceAlbum => 'एल्बम में ले जाएँ';

  @override
  String get copyToDeviceAlbum => 'एल्बम में कॉपी करें';

  @override
  String get searchDeviceAlbums => 'एल्बम खोजें';

  @override
  String albumTransferProgress(int current, int total) {
    return '$total में से $current पर काम जारी है';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'पूरे $done · छोड़े गए $skipped · विफल $failed · बाकी $remaining · अपुष्ट $unknown';
  }

  @override
  String get language => 'भाषा';

  @override
  String get systemDefault => 'सिस्टम की भाषा';

  @override
  String get appDisplayLanguage => 'ऐप में इस्तेमाल होने वाली भाषा';

  @override
  String get searchLanguages => 'भाषा खोजें';

  @override
  String get noMatchingLanguages => 'कोई भाषा नहीं मिली';

  @override
  String get settings => 'सेटिंग्स';

  @override
  String get videoPlayback => 'वीडियो प्लेबैक';

  @override
  String get privacySecurity => 'गोपनीयता और सुरक्षा';

  @override
  String get privateVault => 'निजी तिजोरी';

  @override
  String get privateVaultSettings =>
      'तिजोरी का पिन या पैटर्न, बायोमेट्रिक और स्क्रीन सुरक्षा';

  @override
  String get appLock => 'ऐप लॉक';

  @override
  String get appLockSettings => 'अनलॉक, अपने-आप लॉक और हाल के ऐप';

  @override
  String get storageBackup => 'स्टोरेज और बैकअप';

  @override
  String get recycleBin => 'रीसायकल बिन';

  @override
  String get reviewTrashedMedia =>
      'बिन में रखे फ़ोटो और वीडियो देखें या वापस लाएँ';

  @override
  String get duplicateFinder => 'डुप्लिकेट खोजें';

  @override
  String get compareExactFiles => 'बिल्कुल एक जैसी फ़ाइलें ढूँढें';

  @override
  String get encryptedBackup => 'निजी तिजोरी का बैकअप और बहाली';

  @override
  String get backupVaultMedia => 'निजी फ़ोटो और वीडियो का सुरक्षित बैकअप लें।';

  @override
  String get galleryBackupRestore => 'गैलरी का बैकअप और बहाली';

  @override
  String get backupGalleryMedia =>
      'गैलरी की फ़ाइलों, पसंदीदा आइटम और समर्थित सेटिंग का बैकअप लें।';

  @override
  String get preferences => 'पसंद';

  @override
  String get performanceDiagnostics => 'परफ़ॉर्मेंस की जाँच';

  @override
  String get resetPreferences => 'पसंद रीसेट करें';

  @override
  String get restoreAppearanceDefaults =>
      'गैलरी और उसकी दिखावट की डिफ़ॉल्ट सेटिंग्स वापस लाएँ';

  @override
  String get photos => 'फ़ोटो';

  @override
  String get albums => 'एल्बम';

  @override
  String get favorites => 'पसंदीदा';

  @override
  String get mediaManagementAccess => 'मीडिया प्रबंधित करने की अनुमति';

  @override
  String get mediaManagementDescription =>
      'फ़ोटो और वीडियो प्रबंधित करने के लिए Nuvia को अनुमति दें, ताकि Android बार-बार पुष्टि न माँगे। आपका मीडिया हटाने से पहले Nuvia फिर भी पूछेगा।';

  @override
  String get accessAllowed => 'अनुमति है';

  @override
  String get accessNotAllowed => 'अनुमति नहीं है';

  @override
  String get unavailable => 'उपलब्ध नहीं';

  @override
  String get accessRequiresAndroid12 => 'Android 12 चाहिए';

  @override
  String get mediaManagementUnavailable =>
      'Android की मीडिया प्रबंधन सेटिंग्स उपलब्ध नहीं हैं।';

  @override
  String get movingToBin => 'बिन में भेज रहे हैं…';

  @override
  String get deleting => 'हटा रहे हैं…';

  @override
  String get restoring => 'वापस ला रहे हैं…';

  @override
  String get movedToBin => 'रीसायकल बिन में भेज दिया।';

  @override
  String get permanentlyDeleted => 'हमेशा के लिए हटा दिया।';

  @override
  String get restored => 'वापस ला दिया।';

  @override
  String get noChangesMade => 'कोई बदलाव नहीं हुआ।';

  @override
  String get trashFailed => 'चुने हुए आइटम बिन में नहीं भेजे जा सके।';

  @override
  String get deleteFailed => 'चुने हुए आइटम नहीं हटाए जा सके।';

  @override
  String get restoreFailed => 'चुने हुए आइटम वापस नहीं लाए जा सके।';

  @override
  String get confirmEmptyBin => 'रीसायकल बिन खाली करें?';

  @override
  String get confirmDeletePermanently => 'हमेशा के लिए हटाएँ?';

  @override
  String get confirmMoveToBin => 'रीसायकल बिन में भेजें?';

  @override
  String get deletePermanently => 'हमेशा के लिए हटाएँ';

  @override
  String get moveToBin => 'बिन में भेजें';

  @override
  String get restore => 'वापस लाएँ';

  @override
  String get cancel => 'रद्द करें';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'बिन के उन आइटम को हमेशा के लिए हटाएँ जिन तक ऐप की पहुँच है। हर पुष्टि पर ज़्यादा से ज़्यादा $limitString आइटम हटेंगे। इन्हें वापस नहीं लाया जा सकेगा।';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'ये आइटम हमेशा के लिए हट जाएँगे। इन्हें रीसायकल बिन से वापस नहीं ला पाएँगे।',
      one:
          'यह आइटम हमेशा के लिए हट जाएगा। इसे रीसायकल बिन से वापस नहीं ला पाएँगे।',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'इन आइटम को हटाने की समय-सीमा पूरी होने से पहले आप इन्हें रीसायकल बिन से वापस ला सकते हैं।',
      one:
          'इस आइटम को हटाने की समय-सीमा पूरी होने से पहले आप इसे रीसायकल बिन से वापस ला सकते हैं।',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return '$date को हट जाएगा';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString चुने गए';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString फ़ोटो',
      one: '$countString फ़ोटो',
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
      other: '$countString वीडियो',
      one: '$countString वीडियो',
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
      other: '$countString आइटम',
      one: '$countString आइटम',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'हाइलाइट का रंग';

  @override
  String get customColor => 'अपना रंग चुनें';

  @override
  String get general => 'सामान्य';

  @override
  String get interfaceFont => 'ऐप का फ़ॉन्ट';

  @override
  String get interfaceScale => 'ऐप के तत्वों का आकार';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'बटन, लेबल और अन्य तत्वों का आकार बदलें।';

  @override
  String get navigationBar => 'नेविगेशन बार';

  @override
  String get glassSizeAndPosition => 'ग्लास इफ़ेक्ट, आकार और जगह';

  @override
  String get theme => 'थीम';

  @override
  String get galleryAppearance => 'गैलरी की दिखावट';

  @override
  String get animations => 'ऐनिमेशन';

  @override
  String get interfaceMotion => 'ऐप की गतिविधियों के ऐनिमेशन';

  @override
  String get hapticFeedback => 'छूने पर कंपन';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'कुछ कार्रवाइयों पर हल्का कंपन महसूस करें।';

  @override
  String get gallery => 'गैलरी';

  @override
  String get photoGrid => 'फ़ोटो ग्रिड';

  @override
  String get columnsPerRow => 'हर पंक्ति में कॉलम';

  @override
  String get albumGrid => 'एल्बम ग्रिड';

  @override
  String get albumCoverSize => 'एल्बम कवर का आकार';

  @override
  String get defaultTab => 'शुरुआती टैब';

  @override
  String get opensOnLaunch => 'ऐप खुलने पर दिखता है';

  @override
  String get defaultSorting => 'छँटाई का डिफ़ॉल्ट क्रम';

  @override
  String get timelineGrouping => 'टाइमलाइन का समूह';

  @override
  String get galleryLabels => 'गैलरी के लेबल';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'फ़ाइल के नाम, बैज और तारीख की हेडिंग';

  @override
  String get moveToRecycleBin => 'रीसायकल बिन में भेजें';

  @override
  String get searchPhotos => 'फ़ोटो खोजें';

  @override
  String get closeSearch => 'खोज बंद करें';

  @override
  String get clearSearch => 'खोज साफ़ करें';

  @override
  String get galleryOptions => 'गैलरी के विकल्प';

  @override
  String get closeGalleryOptions => 'गैलरी के विकल्प बंद करें';

  @override
  String get sortBy => 'छँटाई का आधार';

  @override
  String get sortDetails => 'छँटाई की जानकारी';

  @override
  String get groupBy => 'समूह बनाने का आधार';

  @override
  String get gridColumns => 'ग्रिड के कॉलम';

  @override
  String get selectAll => 'सभी चुनें';

  @override
  String removeMedia(String items) {
    return '$items हटाएँ';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString चुने गए आइटम',
      one: '$countString चुना गया आइटम',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size उपलब्ध';
  }

  @override
  String storagePhotoSize(String size) {
    return 'फ़ोटो $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'वीडियो $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'अन्य उपयोग $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$total में से $used इस्तेमाल हुआ · $available उपलब्ध';
  }

  @override
  String cacheCleared(String size) {
    return 'कैश साफ़ हो गया। स्टोरेज में $size जगह खाली हुई।';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return 'स्टोरेज में $disk · मेमोरी में $memory';
  }

  @override
  String verifiedCopiesSize(String size) {
    return 'जाँची गई कॉपियों का आकार $size';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString फ़ाइलें · हर फ़ाइल $size',
      one: '$countString फ़ाइल · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => 'यह सेटिंग सेव नहीं हो सकी।';

  @override
  String get playbackSpeed => 'चलाने की रफ़्तार';

  @override
  String get removeLocationOnShare => 'शेयर करते समय स्थान की जानकारी हटाएँ';

  @override
  String get videoDefaults => 'वीडियो की डिफ़ॉल्ट सेटिंग्स';

  @override
  String get unavailableTapToTryAgain =>
      'उपलब्ध नहीं। फिर कोशिश करने के लिए टैप करें।';

  @override
  String get loading => 'लोड हो रहा है…';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'JPEG की कॉपी से मेटाडेटा हटाकर शेयर करता है। दूसरे फ़ॉर्मैट शेयर नहीं किए जाते।';

  @override
  String get autoplayVideos => 'वीडियो अपने-आप चलाएँ';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'सामान्य गैलरी में खोलने पर वीडियो चलाएँ';

  @override
  String get startMuted => 'बिना आवाज़ शुरू करें';

  @override
  String get openVideosWithSoundOff => 'आवाज़ बंद करके वीडियो खोलें';

  @override
  String get rememberPosition => 'वीडियो का पिछला स्थान याद रखें';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'हाल के सामान्य वीडियो वहीं से चलाएँ जहाँ छोड़े थे';

  @override
  String get cropToFill => 'स्क्रीन भरने के लिए काटें';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'पूरा फ़्रेम दिखाने के बजाय स्क्रीन भरें';

  @override
  String get repeatVideos => 'वीडियो दोहराएँ';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'वीडियो खत्म होने पर उसे फिर चलाएँ';

  @override
  String feedbackInstructions(String address) {
    return 'अपना ईमेल ऐप खोलें और $address पर लिखें।';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'वर्शन $version · बिल्ड $build';
  }

  @override
  String get sendFeedback => 'सुझाव भेजें';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'इस डिवाइस पर ईमेल उपलब्ध नहीं है।';

  @override
  String get close => 'बंद करें';

  @override
  String get madeWithBySimpleCraft => 'SimpleCraft ने ❤️ से बनाया।';

  @override
  String get aboutNuvia => 'Nuvia के बारे में';

  @override
  String get nuviaLogo => 'Nuvia का लोगो';

  @override
  String get openSourceLicenses => 'ओपन सोर्स लाइसेंस';

  @override
  String get cancelOperation => 'कार्रवाई रद्द करें';

  @override
  String get clearSelection => 'चयन हटाएँ';

  @override
  String get shareSelected => 'चुने हुए आइटम शेयर करें';

  @override
  String get removeSelectedMedia => 'चुना हुआ मीडिया हटाएँ';

  @override
  String get organizeSelection => 'चुने हुए आइटम व्यवस्थित करें';

  @override
  String get selectionActions => 'चुने हुए आइटम की कार्रवाइयाँ';

  @override
  String get loadingGallery => 'गैलरी लोड हो रही है';

  @override
  String get loadingYourGallery => 'आपकी गैलरी लोड हो रही है';

  @override
  String get galleryIsUnavailable => 'गैलरी उपलब्ध नहीं है';

  @override
  String get tryCheckingMediaAccessAgain => 'मीडिया की अनुमति फिर जाँचें।';

  @override
  String get retry => 'फिर कोशिश करें';

  @override
  String get allowAccessToYourMedia => 'अपने मीडिया की अनुमति दें';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia सिर्फ़ वे फ़ोटो और वीडियो दिखाता है जिनकी अनुमति आपने इस डिवाइस पर दी है।';

  @override
  String get openSettings => 'सेटिंग्स खोलें';

  @override
  String get allowAccess => 'अनुमति दें';

  @override
  String get limitedLibraryAccess => 'गैलरी की सीमित अनुमति';

  @override
  String get manageAccess => 'अनुमति प्रबंधित करें';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Android की मौजूदा कार्रवाई पूरी करें या रद्द करें।';

  @override
  String get couldNotCancelThisAction => 'यह कार्रवाई रद्द नहीं हो सकी।';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'इस हिस्से में आखिरी आइटम चुनें।';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'इस चयन से मेल खाने वाला कोई उपलब्ध आइटम नहीं है।';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'मीडिया का चयन पूरा नहीं हो सका। फिर कोशिश करें।';

  @override
  String get mediaManagementIsUnavailable => 'मीडिया प्रबंधन उपलब्ध नहीं है।';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'समय-सीमा पूरी होने से पहले ये आइटम वापस लाएँ।';

  @override
  String get requiresAndroid11OrLater => 'Android 11 या नया वर्शन चाहिए।';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'हमेशा के लिए हटाने के बाद आइटम वापस नहीं लाए जा सकते।';

  @override
  String get sharing => 'शेयर हो रहा है…';

  @override
  String get noChangesMade2 => 'कोई बदलाव नहीं हुआ';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'कुछ शेयर नहीं हुआ। बिना स्थान की जानकारी के सिर्फ़ समर्थित JPEG फ़ोटो शेयर हो सकती हैं। अनुमति और खाली जगह जाँचें';

  @override
  String get noMediaWasChanged => 'किसी मीडिया में बदलाव नहीं किया गया।';

  @override
  String get couldnTShareTheSelectedItems => 'चुने हुए आइटम शेयर नहीं हो सके।';

  @override
  String get chooseUpTo2000ItemsAtA =>
      'एक बार में ज़्यादा से ज़्यादा 2,000 आइटम चुनें।';

  @override
  String get favoritesAreUpToDate => 'पसंदीदा सूची अपडेट है।';

  @override
  String get couldNotUpdateFavorites => 'पसंदीदा सूची अपडेट नहीं हो सकी।';

  @override
  String get copyToPrivateVault => 'निजी तिजोरी में कॉपी करें';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'जाँची हुई एन्क्रिप्ट की गई कॉपियाँ बनाएँ। मूल फ़ाइलें गैलरी में रहेंगी।';

  @override
  String get moveToPrivateVault => 'निजी तिजोरी में ले जाएँ';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'एन्क्रिप्ट की गई कॉपियों की जाँच करें। फिर Android की अनुमति से मूल फ़ाइलें गैलरी से हटाएँ।';

  @override
  String get addToFavorites => 'पसंदीदा में जोड़ें';

  @override
  String get removeFromFavorites => 'पसंदीदा से हटाएँ';

  @override
  String get selectAllMatchingItems => 'मेल खाने वाले सभी आइटम चुनें';

  @override
  String get selectRangeInThisWindow => 'इस हिस्से में कई आइटम एक साथ चुनें';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android ने मूल फ़ाइल की अनुमति नहीं दी। मूल फ़ाइलें सुरक्षित हैं।';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'निजी तिजोरी नहीं खुल सकी। फिर कोशिश करें।';

  @override
  String get selecting => 'चुन रहे हैं…';

  @override
  String get tapTheLastItemInTheRange => 'आखिरी आइटम पर टैप करें';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'वह महीना लोड की गई टाइमलाइन में नहीं है।';

  @override
  String get thisItemIsNoLongerAvailable => 'यह आइटम अब उपलब्ध नहीं है।';

  @override
  String get couldNotLoadMedia => 'मीडिया लोड नहीं हो सका';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'गैलरी रीफ़्रेश करने के लिए फिर कोशिश करें।';

  @override
  String get noFavoritesYet => 'अब तक कोई पसंदीदा आइटम नहीं';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'पसंदीदा में जोड़ने के लिए मीडिया व्यूअर में दिल पर टैप करें।';

  @override
  String get noMatchingMedia => 'मेल खाने वाला मीडिया नहीं मिला';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'कुछ और खोजें या फ़िल्टर बदलें।';

  @override
  String get noPhotosOrVideosYet => 'अभी कोई फ़ोटो या वीडियो नहीं है';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'जिस मीडिया की अनुमति है, वह यहाँ अपने-आप दिखेगा।';

  @override
  String get selectDateGroup => 'इस तारीख के आइटम चुनें';

  @override
  String get retryLoadingMedia => 'मीडिया लोड करने की फिर कोशिश करें';

  @override
  String get video => 'वीडियो';

  @override
  String get photo => 'फ़ोटो';

  @override
  String get fastScroll => 'तेज़ स्क्रोल';

  @override
  String get jumpToDate => 'तारीख पर जाएँ';

  @override
  String get jumpToLoadedDates => 'लोड की गई तारीखों पर जाएँ';

  @override
  String get dateTakenNewestFirst => 'खींचने की तारीख · नई पहले';

  @override
  String get dateTakenOldestFirst => 'खींचने की तारीख · पुरानी पहले';

  @override
  String get dateAddedNewestFirst => 'जोड़ने की तारीख · नई पहले';

  @override
  String get dateAddedOldestFirst => 'जोड़ने की तारीख · पुरानी पहले';

  @override
  String get filenameAToZ => 'फ़ाइल का नाम · बढ़ते क्रम में';

  @override
  String get filenameZToA => 'फ़ाइल का नाम · घटते क्रम में';

  @override
  String get fileSizeLargestFirst => 'फ़ाइल का आकार · बड़ी पहले';

  @override
  String get fileSizeSmallestFirst => 'फ़ाइल का आकार · छोटी पहले';

  @override
  String get none => 'कोई नहीं';

  @override
  String get day => 'दिन';

  @override
  String get month => 'महीना';

  @override
  String get year => 'साल';

  @override
  String get unknownDate => 'तारीख मालूम नहीं';

  @override
  String get today => 'आज';

  @override
  String get yesterday => 'कल';

  @override
  String get allMedia => 'सभी मीडिया';

  @override
  String get videos => 'वीडियो';

  @override
  String get gifs => 'GIF';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'अगली बार ऐप खोलने का समय मापने की तैयारी नहीं हो सकी।';

  @override
  String get aProfileTestingBuildIsRequired =>
      'प्रोफ़ाइल टेस्टिंग बिल्ड चाहिए।';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android की माप उपलब्ध नहीं हैं।';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'माप जारी है। स्क्रोलिंग रिकॉर्ड करने के लिए गैलरी पर लौटें।';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'सत्र शुरू करें, गैलरी देखें, फिर रोकने और रिपोर्ट कॉपी करने के लिए यहाँ लौटें।';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'रिपोर्ट में समय, मेमोरी और अनुरोधों की संख्या होती है।';

  @override
  String get stop => 'रोकें';

  @override
  String get start => 'शुरू करें';

  @override
  String get reset => 'रीसेट करें';

  @override
  String get done => 'हो गया';

  @override
  String get performanceReportCopied => 'परफ़ॉर्मेंस रिपोर्ट कॉपी हो गई';

  @override
  String get copyReport => 'रिपोर्ट कॉपी करें';

  @override
  String get nextLaunchArmed => 'अगली शुरुआत रिकॉर्ड करने के लिए तैयार है';

  @override
  String get recordNextLaunch => 'अगली शुरुआत रिकॉर्ड करें';

  @override
  String get waitForNextLaunchArmedForACold =>
      '“अगली शुरुआत रिकॉर्ड करने के लिए तैयार है” का इंतज़ार करें। पूरी तरह बंद ऐप फिर से खोलने के लिए Android सेटिंग्स → ऐप → Nuvia → ज़बरदस्ती रोकें चुनें। फिर Nuvia के आइकन से ऐप खोलें। ऐप का डेटा न मिटाएँ।';

  @override
  String get launchReportCopied => 'शुरुआत की रिपोर्ट कॉपी हो गई';

  @override
  String get copyLaunchReport => 'शुरुआत की रिपोर्ट कॉपी करें';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'फ़्रेम के लिए अनुमानित समय और Android विंडो की समय-सीमा, स्क्रीन के रीफ़्रेश रेट और दिखाई गई FPS से अलग हैं।';

  @override
  String get yourGallery => 'आपकी गैलरी';

  @override
  String get recentPhotos => 'हाल की फ़ोटो';

  @override
  String get tuesday18August => 'मंगलवार, 18 अगस्त';

  @override
  String get followSystem => 'सिस्टम के अनुसार';

  @override
  String get light => 'हल्की';

  @override
  String get dark => 'गहरी';

  @override
  String get amoledBlack => 'AMOLED काली';

  @override
  String get fullAnimations => 'पूरे ऐनिमेशन';

  @override
  String get reducedMotion => 'कम ऐनिमेशन';

  @override
  String get minimalAnimations => 'बहुत कम ऐनिमेशन';

  @override
  String get lastUsedTab => 'पिछला इस्तेमाल किया गया टैब';

  @override
  String get obsidian => 'ऑब्सिडियन';

  @override
  String get azure => 'आसमानी';

  @override
  String get orchid => 'बैंगनी';

  @override
  String get copper => 'तांबई';

  @override
  String get rose => 'गुलाबी';

  @override
  String get wallpaper => 'वॉलपेपर';

  @override
  String get selected => 'चुना गया';

  @override
  String get wallpaperAccent => 'वॉलपेपर से हाइलाइट का रंग';

  @override
  String get apply => 'लागू करें';

  @override
  String get hexColor => 'हेक्स रंग कोड';

  @override
  String get sixDigitsFrom09AndAF => 'छह वर्ण, 0–9 या A–F';

  @override
  String get comfortable => 'खुला हुआ';

  @override
  String get compact => 'सघन';

  @override
  String get groupPhotosByDate => 'फ़ोटो को तारीख के हिसाब से समूह में रखें';

  @override
  String get appliesWhenSortedByDate =>
      'तारीख के आधार पर छाँटने पर लागू होता है';

  @override
  String get filenames => 'फ़ाइल के नाम';

  @override
  String get videoDuration => 'वीडियो की अवधि';

  @override
  String get animatedMediaBadges => 'ऐनिमेटेड मीडिया के बैज';

  @override
  String get dateHeadings => 'तारीख की हेडिंग';

  @override
  String get resetGalleryPreferences => 'गैलरी की पसंद रीसेट करें?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'दिखावट, भाषा, शुरुआत और गैलरी की डिफ़ॉल्ट सेटिंग्स वापस लाएँ। आपका मीडिया, पसंदीदा, तिजोरी, बैकअप और सुरक्षा सेटिंग्स सुरक्षित रहेंगी।';

  @override
  String get preferencesCouldNotBeReset => 'पसंद रीसेट नहीं हो सकी।';

  @override
  String get preferenceStorageIsUnavailable =>
      'सेटिंग्स का स्टोरेज उपलब्ध नहीं है।';

  @override
  String get all => 'सभी';

  @override
  String get favoritesOnly => 'सिर्फ़ पसंदीदा';

  @override
  String get dateRange => 'तारीख की सीमा';

  @override
  String get clearDateRange => 'तारीख की सीमा हटाएँ';

  @override
  String get folder => 'फ़ोल्डर';

  @override
  String get folderSelected => 'फ़ोल्डर चुना गया';

  @override
  String get clearFolder => 'फ़ोल्डर का चयन हटाएँ';

  @override
  String get chooseFolder => 'फ़ोल्डर चुनें';

  @override
  String get retryLoadingFolders => 'फ़ोल्डर लोड करने की फिर कोशिश करें';

  @override
  String get noAccessibleFolders => 'कोई उपलब्ध फ़ोल्डर नहीं';

  @override
  String get private => 'निजी';

  @override
  String get couldNotLoadAlbums => 'एल्बम लोड नहीं हो सके';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'एल्बम रीफ़्रेश करने के लिए फिर कोशिश करें।';

  @override
  String get noAlbumsYet => 'अभी कोई एल्बम नहीं';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'डिवाइस के एल्बम यहाँ अपने-आप दिखेंगे।';

  @override
  String get deviceAlbums => 'डिवाइस के एल्बम';

  @override
  String get about => 'जानकारी';

  @override
  String get writeToSimpleCraft => 'SimpleCraft को लिखें';

  @override
  String get privacyPolicy => 'गोपनीयता नीति';

  @override
  String get privacyPolicyLaunchFailed =>
      'गोपनीयता नीति नहीं खुल सकी। पते को किसी ब्राउज़र में खोलकर देखें।';

  @override
  String get versionAndLicenses => 'वर्शन और लाइसेंस';

  @override
  String get tinted => 'रंगीन';

  @override
  String get frostedGlass => 'धुँधला ग्लास';

  @override
  String get soft => 'हल्का';

  @override
  String get balanced => 'संतुलित';

  @override
  String get strong => 'गहरा';

  @override
  String get auto => 'अपने-आप';

  @override
  String get disableBottomBarAutoHide => 'नीचे का बार अपने-आप छिपने न दें';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'स्क्रोल करते समय नेविगेशन बार दिखता रहे।';

  @override
  String get glass => 'ग्लास इफ़ेक्ट';

  @override
  String get glassStyle => 'ग्लास की शैली';

  @override
  String get glassStrength => 'ग्लास इफ़ेक्ट की तीव्रता';

  @override
  String get glassColor => 'ग्लास का रंग';

  @override
  String get glassBlur => 'ग्लास का धुँधलापन';

  @override
  String get glassOpacity => 'ग्लास की अपारदर्शिता';

  @override
  String get shapeAndPosition => 'आकार और जगह';

  @override
  String get roundEnds => 'गोल किनारे';

  @override
  String get glassHeight => 'ग्लास की ऊँचाई';

  @override
  String get glassWidth => 'ग्लास की चौड़ाई';

  @override
  String get barPosition => 'बार की जगह';

  @override
  String get resetToDefaults => 'डिफ़ॉल्ट पर लौटें';

  @override
  String get iconChoicesUnavailable => 'आइकन के विकल्प उपलब्ध नहीं हैं';

  @override
  String get nuviaIcon => 'Nuvia आइकन';

  @override
  String get iconChangeFailed => 'आइकन नहीं बदल सका';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'लॉन्चर को अपडेट होने में थोड़ा समय लग सकता है।';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'लॉन्चर का आइकन नहीं बदल सका। फिर कोशिश करें।';

  @override
  String get appIconOnYourHomeScreen => 'होम स्क्रीन पर ऐप का आइकन';

  @override
  String get searchFilesAndFolders => 'फ़ाइलें और फ़ोल्डर खोजें';

  @override
  String get newest => 'सबसे नए';

  @override
  String get oldest => 'सबसे पुराने';

  @override
  String get name => 'नाम';

  @override
  String get size => 'आकार';

  @override
  String get availableWhenSortingByDate =>
      'तारीख के आधार पर छाँटने पर उपलब्ध है।';

  @override
  String get deviceStorage => 'डिवाइस का स्टोरेज';

  @override
  String get retryStorageOverview => 'स्टोरेज की जानकारी फिर देखें';

  @override
  String get readingInternalStorage => 'इंटरनल स्टोरेज पढ़ रहे हैं…';

  @override
  String get freeUpSpace => 'जगह खाली करें';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'स्टोरेज उपलब्ध नहीं है। मीडिया की अनुमति जाँचकर फिर कोशिश करें।';

  @override
  String get compareOriginalFiles => 'मूल फ़ाइलों की तुलना करें?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'ठीक एक जैसी फ़ाइलों की पुष्टि के लिए Nuvia मूल डेटा पढ़ता है, जिसमें मौजूद होने पर स्थान की जानकारी भी शामिल है। सब कुछ इसी डिवाइस पर रहता है।';

  @override
  String get scanFiles => 'फ़ाइलें स्कैन करें';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'सटीक तुलना के लिए मूल फ़ाइलों की अनुमति चाहिए।';

  @override
  String get scanCancelled => 'स्कैन रद्द हुआ।';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'फ़ाइलों की तुलना नहीं हो सकी। मीडिया की अनुमति जाँचकर फिर कोशिश करें।';

  @override
  String get clearRemovableCache => 'हटाया जा सकने वाला कैश साफ़ करें?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'समय-सीमा पार कर चुकी अस्थायी फ़ाइलें और थंबनेल का कैश हटाता है। मीडिया, बैकअप, पसंद और तिजोरी का डेटा सुरक्षित रहता है।';

  @override
  String get clearCache => 'कैश साफ़ करें';

  @override
  String get couldNotClearTheCache => 'कैश साफ़ नहीं हो सका।';

  @override
  String get keepOriginal => 'मूल फ़ाइल रखें';

  @override
  String get selectUpTo2000ItemsAtA =>
      'एक बार में ज़्यादा से ज़्यादा 2,000 आइटम चुनें।';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'रीसायकल बिन के आइटम नहीं चुने जा सके। फिर कोशिश करें।';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'यह आइटम उपलब्ध नहीं है। इसकी समय-सीमा पूरी हो गई होगी या यह बदल गया होगा।';

  @override
  String get expiryUnavailable => 'हटाने की तारीख मालूम नहीं';

  @override
  String get expiringToday => 'आज हट जाएगा';

  @override
  String get cancelSelection => 'चयन रद्द करें';

  @override
  String get manageRecycleBin => 'रीसायकल बिन प्रबंधित करें';

  @override
  String get selectItems => 'आइटम चुनें';

  @override
  String get emptyRecycleBin => 'रीसायकल बिन खाली करें';

  @override
  String get recycleBinUnavailable => 'रीसायकल बिन उपलब्ध नहीं है';

  @override
  String get recycleBinRequiresAndroid11 =>
      'रीसायकल बिन के लिए Android 11 चाहिए';

  @override
  String get nothingToRestore => 'वापस लाने के लिए कुछ नहीं है';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'यहाँ भेजे गए फ़ोटो और वीडियो समय-सीमा पूरी होने से पहले वापस ला सकते हैं।';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'इस डिवाइस पर Nuvia में Android का रीसायकल बिन नहीं दिख सकता।';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'वह मीडिया दिखता है जिसे Android Nuvia को उपलब्ध कराता है। हटाने का समय Android तय करता है।';

  @override
  String get loadMore => 'और लोड करें';

  @override
  String get largeFiles => 'बड़ी फ़ाइलें';

  @override
  String get refresh => 'रीफ़्रेश करें';

  @override
  String get largePhotosAndVideos => 'बड़े फ़ोटो और वीडियो';

  @override
  String get reviewFilesOf10MiBOrMore => '10 MiB या उससे बड़ी फ़ाइलें देखें';

  @override
  String get compareOriginalFilesOnDemand =>
      'ज़रूरत पड़ने पर मूल फ़ाइलों की तुलना करें';

  @override
  String get reviewMediaHeldByAndroid =>
      'Android में रखे गए मीडिया की समीक्षा करें';

  @override
  String get clearApplicationCache => 'ऐप का कैश साफ़ करें';

  @override
  String get checkingRemovableCache => 'हटाया जा सकने वाला कैश जाँच रहे हैं…';

  @override
  String get exactMatches => 'बिल्कुल एक जैसी फ़ाइलें';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'उपलब्ध सामान्य फ़ोटो और वीडियो की तुलना करें। हर समूह में एक मूल फ़ाइल रखी जाती है।';

  @override
  String get findDuplicates => 'डुप्लिकेट खोजें';

  @override
  String get cancelScan => 'स्कैन रद्द करें';

  @override
  String get noExactDuplicatesFound => 'बिल्कुल एक जैसी फ़ाइलें नहीं मिलीं';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      '256 कॉपियाँ दिख रही हैं। इन्हें देखें और फिर से स्कैन करें।';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'रीसायकल बिन के लिए Android 11 या नया वर्शन चाहिए।';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'हमेशा के लिए हटाने के बाद यह जगह खाली होगी।';

  @override
  String get largestFilesFirst => 'सबसे बड़ी फ़ाइलें पहले';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'रीसायकल बिन में भेजने के लिए आइटम चुनें।';

  @override
  String get noAccessibleFilesHere => 'यहाँ कोई उपलब्ध फ़ाइल नहीं है';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'इस कार्रवाई में ज़्यादा से ज़्यादा $countString आइटम शामिल हो सकते हैं। कम आइटम चुनें।';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString आइटम के लिए शेयर मेन्यू खुला';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString आइटम रीसायकल बिन में भेजे गए';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString आइटम हमेशा के लिए हटाए गए';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString आइटम उपलब्ध नहीं';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString आइटम पर कार्रवाई पूरी नहीं हुई या उसकी पुष्टि नहीं हो सकी';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString आइटम पसंदीदा में जोड़े गए।';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString आइटम पसंदीदा से हटाए गए।';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString आइटम उपलब्ध नहीं हैं।';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'चुन रहे हैं… $countString मिले';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, पसंदीदा';
  }

  @override
  String jumpToYear(String year) {
    return '$year पर जाएँ';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString दिन बाकी',
      one: '$countString दिन बाकी',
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

    return '$countString मीडिया आइटम की जाँच हुई';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString संभावित फ़ाइलें पढ़ी नहीं जा सकीं।';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'मिलान $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'ऐप शुरू होने की स्थिति: $status';
  }

  @override
  String get launchComplete => 'पूरी';

  @override
  String get launchRecording => 'रिकॉर्ड हो रही है';

  @override
  String get launchIncomplete => 'अधूरी';

  @override
  String get launchInterrupted => 'बीच में रुकी';

  @override
  String get launchLegacy => 'पुरानी रिपोर्ट';

  @override
  String resetActiveFilters(int count) {
    return 'फ़िल्टर रीसेट करें ($count चालू)';
  }

  @override
  String get internalStorage => 'इंटरनल स्टोरेज';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'ऐप को रेट करें';

  @override
  String get playListingUnavailable => 'Nuvia का स्टोर पेज उपलब्ध नहीं है।';

  @override
  String get proHeadline => '|साथ मिलकर|, एक बेहतर गैलरी।';

  @override
  String get proIntro =>
      'अगर Nuvia आपके दिन का हिस्सा है, तो इसे सुंदर, तेज़ और निजी बनाए रखने में हमारी मदद करें।';

  @override
  String get proIndependent => 'स्वतंत्र विकास में सहयोग करें';

  @override
  String get proIndependentBody =>
      'Nuvia को बेहतर बनाते रहने में SimpleCraft की मदद करें।';

  @override
  String get proAdFree => 'हमेशा विज्ञापन-मुक्त';

  @override
  String get proAdFreeBody => 'बिना रुकावट अपनी यादों का आनंद लें।';

  @override
  String get proPersonalization => 'खास मनपसंद रूप';

  @override
  String get proPersonalizationBody => 'समर्थकों के लिए खास आइकन और उभार रंग।';

  @override
  String get proRecognition => 'Pro समर्थक बैज';

  @override
  String get proRecognitionBody => 'हमारे आभार की एक छोटी-सी निशानी।';

  @override
  String get proSupport => 'Nuvia का समर्थन करें';

  @override
  String get proUnavailable => 'खरीदारी अभी उपलब्ध नहीं है।';

  @override
  String get proPurchaseInfo => 'एक बार की खरीदारी · कोई सदस्यता नहीं';

  @override
  String get proRestore => 'खरीदारियाँ बहाल करें';

  @override
  String get proChecking => 'खरीदारी की पुष्टि हो रही है…';

  @override
  String get proCheckout => 'Google Play खुल रहा है…';

  @override
  String get proPending => 'भुगतान लंबित है। भुगतान पूरा होने पर लाभ मिलेंगे।';

  @override
  String get proRestoring => 'खरीदारियाँ बहाल हो रही हैं…';

  @override
  String get proRestored => 'खरीदारी बहाल हो गई।';

  @override
  String get proNoPurchase => 'Nuvia Pro की कोई खरीदारी नहीं मिली।';

  @override
  String get proCanceled => 'खरीदारी रद्द हो गई।';

  @override
  String get proFailed =>
      'Google Play की भुगतान सेवा उपलब्ध नहीं है। बाद में फिर कोशिश करें।';

  @override
  String get proFinalizing => 'खरीदारी पूरी की जा रही है…';

  @override
  String get proUnconfirmed => 'Google Play खरीदारी की पुष्टि नहीं कर सका।';

  @override
  String get proThanks => 'आपके समर्थन के लिए धन्यवाद।';

  @override
  String get proThanksBody =>
      'आप हमें सुंदर, निजी और बारीकी से तैयार किया गया सॉफ़्टवेयर बनाते रहने में मदद कर रहे हैं।';

  @override
  String get proSignoff => 'आभार सहित, SimpleCraft।';

  @override
  String get proRewardChampagne => 'शैम्पेन';

  @override
  String get proRewardBronze => 'कांस्य';

  @override
  String get proRewardRose => 'गुलाबी शैम्पेन';

  @override
  String get similarPhotos => 'मिलती-जुलती फ़ोटो';

  @override
  String get similarReview => 'हर फ़ोटो देखें। तस्वीरों में अंतर हो सकता है।';

  @override
  String get noSimilarPhotos => 'मिलती-जुलती फ़ोटो नहीं मिलीं';

  @override
  String get filterLandscape => 'लैंडस्केप';

  @override
  String get filterPortrait => 'पोर्ट्रेट';

  @override
  String get filterWidth => 'चौड़ाई';

  @override
  String get filterHeight => 'ऊँचाई';

  @override
  String get referencePhoto => 'तुलना के लिए रखें';
}
