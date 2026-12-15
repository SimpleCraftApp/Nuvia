// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Bengali Bangla (`bn`).
class AppLocalizationsBn extends AppLocalizations {
  AppLocalizationsBn([String locale = 'bn']) : super(locale);

  @override
  String get createDeviceAlbum => 'অ্যালবাম তৈরি করুন';

  @override
  String get renameDeviceAlbum => 'অ্যালবামের নাম বদলান';

  @override
  String get deviceAlbumName => 'অ্যালবামের নাম';

  @override
  String get albumCreateLocation =>
      'DCIM, Pictures বা Movies-এর মধ্যে একটি মূল ফোল্ডার বেছে নিন।';

  @override
  String get albumRenameLocation => 'অ্যালবামটি যে ফোল্ডারে আছে সেটি বেছে নিন।';

  @override
  String get deviceAlbumCreated => 'অ্যালবাম তৈরি হয়েছে।';

  @override
  String get deviceAlbumRenamed => 'অ্যালবামের নাম বদলানো হয়েছে।';

  @override
  String get deviceAlbumConflict => 'এই নামটি আগে থেকেই আছে।';

  @override
  String get deviceAlbumFailed =>
      'নাম, ফোল্ডার ও স্টোরেজ অ্যাক্সেস যাচাই করুন।';

  @override
  String get moveToDeviceAlbum => 'অ্যালবামে সরান';

  @override
  String get copyToDeviceAlbum => 'অ্যালবামে কপি করুন';

  @override
  String get searchDeviceAlbums => 'অ্যালবাম খুঁজুন';

  @override
  String albumTransferProgress(int current, int total) {
    return '$totalটির মধ্যে $currentটি প্রক্রিয়াধীন';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'শেষ $done · বাদ $skipped · ব্যর্থ $failed · বাকি $remaining · অনিশ্চিত $unknown';
  }

  @override
  String get language => 'ভাষা';

  @override
  String get systemDefault => 'সিস্টেমের ডিফল্ট';

  @override
  String get appDisplayLanguage => 'অ্যাপের ভাষা';

  @override
  String get searchLanguages => 'ভাষা খুঁজুন';

  @override
  String get noMatchingLanguages => 'কোনো ভাষা মেলেনি';

  @override
  String get settings => 'সেটিংস';

  @override
  String get videoPlayback => 'ভিডিও চালানো';

  @override
  String get privacySecurity => 'গোপনীয়তা ও নিরাপত্তা';

  @override
  String get privateVault => 'ব্যক্তিগত ভল্ট';

  @override
  String get privateVaultSettings =>
      'ভোল্ট সার্টিফিকেশন, বিোমিটিক্স এবং স্ক্রিন সুরক্ষা';

  @override
  String get appLock => 'অ্যাপ লক';

  @override
  String get appLockSettings =>
      'অ্যাকাউন্ট, স্বয়ংক্রিয় লক এবং সাম্প্রতিক অ্যাপস';

  @override
  String get storageBackup => 'স্টোরেজ ও ব্যাকআপ';

  @override
  String get recycleBin => 'রিসাইকেল বিন';

  @override
  String get reviewTrashedMedia => 'রেকর্ড এবং পুনরাবৃত্ত মিডিয়া';

  @override
  String get duplicateFinder => 'দ্বিগুণ খোঁজ';

  @override
  String get compareExactFiles => 'সঠিক ম্যাচের জন্য ফাইলের তুলনা';

  @override
  String get encryptedBackup => 'ব্যক্তিগত ভল্টের ব্যাকআপ ও পুনরুদ্ধার';

  @override
  String get backupVaultMedia => 'ব্যক্তিগত ছবি ও ভিডিও নিরাপদে ব্যাকআপ নিন।';

  @override
  String get galleryBackupRestore => 'গ্যালারি ব্যাকআপ ও পুনরুদ্ধার';

  @override
  String get backupGalleryMedia =>
      'গ্যালারির মিডিয়া, পছন্দের তালিকা ও সমর্থিত সেটিংসের ব্যাকআপ নিন।';

  @override
  String get preferences => 'পছন্দ';

  @override
  String get performanceDiagnostics => 'কার্যকারিতা ডিজাইন';

  @override
  String get resetPreferences => 'পুনরায় পছন্দ';

  @override
  String get restoreAppearanceDefaults =>
      'প্রদর্শন এবং গ্যালারি ভুলগুলি পুনরাবৃত্তি';

  @override
  String get photos => 'ছবি';

  @override
  String get albums => 'অ্যালবাম';

  @override
  String get favorites => 'পছন্দের তালিকা';

  @override
  String get mediaManagementAccess => 'মিডিয়া ব্যবস্থাপনার অনুমতি';

  @override
  String get mediaManagementDescription =>
      'বারবার সিস্টেমের নিশ্চিতকরণ ছাড়াই Nuvia-কে ছবি ও ভিডিও পরিচালনার অনুমতি দিন। মিডিয়া মুছতে Nuvia তবু আপনার নিশ্চিতকরণ চাইবে।';

  @override
  String get accessAllowed => 'অনুমোদিত';

  @override
  String get accessNotAllowed => 'অনুমোদিত নয়';

  @override
  String get unavailable => 'অসম্ভব';

  @override
  String get accessRequiresAndroid12 => 'প্রয়োজনীয়তা Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android মিডিয়া ম্যানেজমেন্ট সেটিংস পাওয়া যায় না।';

  @override
  String get movingToBin => 'বেনের দিকে যেতে...';

  @override
  String get deleting => 'মুছে ফেলা...';

  @override
  String get restoring => 'পুনরায়...';

  @override
  String get movedToBin => 'রিসাইকেল বিনে সরানো হয়েছে।';

  @override
  String get permanentlyDeleted => 'স্থায়ীভাবে মুছে ফেলা হয়েছে।';

  @override
  String get restored => 'ফিরিয়ে আনা হয়েছে।';

  @override
  String get noChangesMade => 'কোনো পরিবর্তন করা হয়নি।';

  @override
  String get trashFailed =>
      'নির্বাচিত পণ্যগুলি বাইরের দিকে স্থানান্তর করতে পারতেন না।';

  @override
  String get deleteFailed => 'নির্বাচিত পণ্যগুলি মুছে ফেলতে পারেনি।';

  @override
  String get restoreFailed => 'নির্বাচিত পণ্যগুলি পুনরাবৃত্তি করতে পারেনি।';

  @override
  String get confirmEmptyBin => 'পুনরাবৃত্তি পুনরাবৃত্তি?';

  @override
  String get confirmDeletePermanently => 'স্থায়ীভাবে মুছবেন?';

  @override
  String get confirmMoveToBin => 'রিসাইকেল বিনে সরাবেন?';

  @override
  String get deletePermanently => 'স্থায়ীভাবে মুছুন';

  @override
  String get moveToBin => 'বিনে সরান';

  @override
  String get restore => 'ফিরিয়ে আনুন';

  @override
  String get cancel => 'বাতিল করুন';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'প্রতি নিশ্চিতকরণে রিসাইকেল বিন থেকে অ্যাক্সেসযোগ্য সর্বোচ্চ $limitStringটি আইটেম স্থায়ীভাবে মুছুন। এগুলো আর ফেরানো যাবে না।';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'এই আইটেমগুলো স্থায়ীভাবে মুছে ফেলা হবে। রিসাইকেল বিন থেকে এগুলো ফেরানো যাবে না।',
      one:
          'এই আইটেমটি স্থায়ীভাবে মুছে ফেলা হবে। রিসাইকেল বিন থেকে এটি ফেরানো যাবে না।',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'মেয়াদ শেষ হওয়ার আগে রিসাইকেল বিন থেকে এই আইটেমগুলো ফেরাতে পারবেন।',
      one: 'মেয়াদ শেষ হওয়ার আগে রিসাইকেল বিন থেকে এই আইটেমটি ফেরাতে পারবেন।',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'শেষ হয় $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString নির্বাচিত';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countStringটি ছবি',
      one: '$countStringটি ছবি',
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
      other: '$countStringটি ভিডিও',
      one: '$countStringটি ভিডিও',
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
      other: '$countStringটি আইটেম',
      one: '$countStringটি আইটেম',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'হাইলাইটের রং';

  @override
  String get customColor => 'কাস্টম রঙ';

  @override
  String get general => 'সাধারণ';

  @override
  String get interfaceFont => 'ইন্টারফেসের ফন্ট';

  @override
  String get interfaceScale => 'ইন্টারফেসের আকার';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'ইন্টারফেসের বোতাম ও অন্যান্য উপাদানের আকার বদলান।';

  @override
  String get navigationBar => 'নেভিগেশন বার';

  @override
  String get glassSizeAndPosition => 'গ্লাস ইফেক্ট, আকার ও অবস্থান';

  @override
  String get theme => 'থিম';

  @override
  String get galleryAppearance => 'গ্যালারির চেহারা';

  @override
  String get animations => 'অ্যানিমেশন';

  @override
  String get interfaceMotion => 'ইন্টারফেসের অ্যানিমেশন';

  @override
  String get hapticFeedback => 'স্পর্শে কম্পন';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'ট্যাপ ও অন্যান্য ক্রিয়ায় হালকা কম্পন অনুভব করুন।';

  @override
  String get gallery => 'গ্যালারি';

  @override
  String get photoGrid => 'ছবি grid';

  @override
  String get columnsPerRow => 'পরবর্তী কোম্পানি Columns';

  @override
  String get albumGrid => 'অ্যালবাম grid';

  @override
  String get albumCoverSize => 'অ্যালবামের আকার';

  @override
  String get defaultTab => 'ডিফল্ট ট্যাব';

  @override
  String get opensOnLaunch => 'শুরুতে খোলা';

  @override
  String get defaultSorting => 'ভুল সার্টিফিকেশন';

  @override
  String get timelineGrouping => 'টাইমলাইন গ্রুপিং';

  @override
  String get galleryLabels => 'গ্যালারি ট্যাগ';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'ফাইল নাম, ব্যান্ডেজ এবং ডেটা ঠিকানা';

  @override
  String get moveToRecycleBin => 'রিসাইকেল বিনে সরান';

  @override
  String get searchPhotos => 'ছবি খুঁজুন';

  @override
  String get closeSearch => 'কাছাকাছি অনুসন্ধান';

  @override
  String get clearSearch => 'পরিষ্কার অনুসন্ধান';

  @override
  String get galleryOptions => 'গ্যালারি বিকল্প';

  @override
  String get closeGalleryOptions => 'গ্যালারি বিকল্পগুলি';

  @override
  String get sortBy => 'Sort দ্বারা';

  @override
  String get sortDetails => 'বিস্তারিত সমাধান';

  @override
  String get groupBy => 'গ্রুপের দ্বারা';

  @override
  String get gridColumns => 'গ্রিড কোম্পানী';

  @override
  String get selectAll => 'সবাই নির্বাচন করুন';

  @override
  String removeMedia(String items) {
    return 'মুছে ফেলুন $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countStringটি আইটেম নির্বাচিত',
      one: '$countStringটি আইটেম নির্বাচিত',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size পাওয়া যায়';
  }

  @override
  String storagePhotoSize(String size) {
    return 'ছবি $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'ভিডিও $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'অন্যান্য ব্যবহৃত $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$total এর মধ্যে $used ব্যবহৃত · $available খালি';
  }

  @override
  String cacheCleared(String size) {
    return 'ডিভাইসের মধ্যে মুক্ত $size।';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk ডিভাইস · $memory মেমিনে';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size সতর্কিত কপি';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countStringটি ফাইল · প্রতিটি $size',
      one: '$countStringটি ফাইল · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => 'এই সেটিংটি সেভ করা যায়নি।';

  @override
  String get playbackSpeed => 'ভিডিও চালানোর গতি';

  @override
  String get removeLocationOnShare => 'শেয়ারের অবস্থান মুছে ফেলুন';

  @override
  String get videoDefaults => 'ভিডিও ডিফল্ট';

  @override
  String get unavailableTapToTryAgain =>
      'খুঁজে পাওয়া যায় না, আবার চেষ্টা করুন।';

  @override
  String get loading => 'লোড...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'শেয়ার JPEG কপি metadata মুছে ফেলছে. অন্যান্য ফর্মটাইটগুলি ব্লক করা হয়.';

  @override
  String get autoplayVideos => 'ভিডিও স্বয়ংক্রিয়ভাবে চালান';

  @override
  String get playWhenOpenedInThePublicGallery => 'খেলা খুলে গ্যালারিতে খুলে';

  @override
  String get startMuted => 'শুরু মুদ্রা';

  @override
  String get openVideosWithSoundOff => 'ভিডিও খোলা, সুনির্দিষ্ট';

  @override
  String get rememberPosition => 'অবস্থান মনে রাখুন';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'সম্প্রতি জনপ্রিয় ভিডিওগুলি ফিরে আসুন যেখানে আপনি বের হয়ে গেছেন';

  @override
  String get cropToFill => 'খাদ্য পূরণ';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'পুরো ফ্রেমটি পূরণ করার পরিবর্তে স্ক্রিনটি পূরণ করুন';

  @override
  String get repeatVideos => 'বারবার ভিডিও';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'শেষ হওয়ার পর চলমান ভিডিওটি পুনরাবৃত্তি করুন';

  @override
  String feedbackInstructions(String address) {
    return 'আপনার ইমেল অ্যাপটি খুলুন এবং $address নামে লিখুন।';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'সংস্করণ $version · নির্মাণ $build';
  }

  @override
  String get sendFeedback => 'Feedback পাঠান';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'এই ডিভাইসে ইমেইল পাওয়া যায় না।';

  @override
  String get close => 'বন্ধ করুন';

  @override
  String get madeWithBySimpleCraft => 'SimpleCraft ❤️ দিয়ে তৈরি করেছে।';

  @override
  String get aboutNuvia => 'Nuvia সম্পর্কে';

  @override
  String get nuviaLogo => 'Nuvia লোগো';

  @override
  String get openSourceLicenses => 'খোলা কোড লাইসেন্স';

  @override
  String get cancelOperation => 'অপারেশন বাতিল';

  @override
  String get clearSelection => 'পরিষ্কার নির্বাচন';

  @override
  String get shareSelected => 'নির্বাচিত শেয়ার';

  @override
  String get removeSelectedMedia => 'নির্বাচিত মিডিয়া মুছে ফেলুন';

  @override
  String get organizeSelection => 'সংগঠিত নির্বাচন';

  @override
  String get selectionActions => 'নির্বাচন কার্যক্রম';

  @override
  String get loadingGallery => 'লোড গ্যালারি';

  @override
  String get loadingYourGallery => 'আপনার গ্যালারি আপলোড করুন';

  @override
  String get galleryIsUnavailable => 'গ্যালারি পাওয়া যায় না';

  @override
  String get tryCheckingMediaAccessAgain => 'আবারও মিডিয়া অ্যাক্সেস চেক করুন।';

  @override
  String get retry => 'ফেরত';

  @override
  String get allowAccessToYourMedia => 'আপনার মিডিয়াতে অ্যাক্সেস করুন';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia এই ডিভাইসে আপনি অনুমতি দেবেন ছবি ও ভিডিওগুলি দেখে।';

  @override
  String get openSettings => 'সেটিংস খুলুন';

  @override
  String get allowAccess => 'অ্যাক্সেস অনুমোদন';

  @override
  String get limitedLibraryAccess => 'সীমিত লাইব্রেরি অ্যাক্সেস';

  @override
  String get manageAccess => 'অ্যাক্সেস ব্যবস্থাপনা';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'বর্তমান Android আক্রমণ বন্ধ বা বাতিল করুন।';

  @override
  String get couldNotCancelThisAction => 'এই পদক্ষেপটি বাতিল করা যাবে না।';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'বর্তমান স্ক্রল উইন্ডোজের মধ্যে একটি শেষ পয়েন্ট নির্বাচন করুন।';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'কোন উপলব্ধ পণ্য এই নির্বাচনের সাথে সংযুক্ত হয় না।';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'মিডিয়া নির্বাচন শেষ হতে পারে না, আবার চেষ্টা করুন।';

  @override
  String get mediaManagementIsUnavailable =>
      'মিডিয়া ব্যবস্থাপনা পাওয়া যায় না।';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'এই পণ্যগুলি শেষ হওয়ার আগে পুনরাবৃত্তি করুন।';

  @override
  String get requiresAndroid11OrLater => 'প্রয়োজন Android 11 বা তারপর।';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'স্থায়ীভাবে মুছে ফেলার পর আর ফেরানো যাবে না।';

  @override
  String get sharing => 'শেয়ার...';

  @override
  String get noChangesMade2 => 'কোনো পরিবর্তন করা হয় না';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'শুধুমাত্র সমর্থিত JPEG ফটো স্থান ছাড়া শেয়ার করা যেতে পারে';

  @override
  String get noMediaWasChanged => 'কোন মিডিয়া পরিবর্তন হয়নি।';

  @override
  String get couldnTShareTheSelectedItems =>
      'নির্বাচিত পণ্যগুলি শেয়ার করতে পারেনি।';

  @override
  String get chooseUpTo2000ItemsAtA => 'একই সময়ে 2000 টি পণ্য নির্বাচন করুন।';

  @override
  String get favoritesAreUpToDate => 'প্রিয়তা এখন পর্যন্ত আছে।';

  @override
  String get couldNotUpdateFavorites => 'আপডেট করতে পারবেন না প্রিয়।';

  @override
  String get copyToPrivateVault => 'ব্যক্তিগত ভল্টে কপি করুন';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'সতর্কিত সক্রিপ্ট কপি তৈরি করুন. মূলগুলি আপনার গ্যালারিতে থাকুন.';

  @override
  String get moveToPrivateVault => 'ব্যক্তিগত ভল্টে সরান';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'সক্রিপ্ট কপিগুলি পরীক্ষা করুন, তারপর Android অনুমতি দিয়ে গ্যালারি থেকে মূলগুলি মুছে ফেলুন।';

  @override
  String get addToFavorites => 'Favorites যোগ করুন';

  @override
  String get removeFromFavorites => 'Favorites থেকে মুছে ফেলুন';

  @override
  String get selectAllMatchingItems => 'সমস্ত উপাদানগুলি নির্বাচন করুন';

  @override
  String get selectRangeInThisWindow => 'এই উইন্ডোতে রেজি নির্বাচন করুন';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android প্রাকৃতিক অ্যাক্সেস অস্বীকার করা হয়. প্রাকৃতিক অ্যাক্সেস সংরক্ষিত করা হয়.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'গোপন বাগান খুলতে পারে না, আবারও চেষ্টা করুন।';

  @override
  String get selecting => 'বেছে নেওয়া...';

  @override
  String get tapTheLastItemInTheRange => 'শেষ পণ্যটি পৃথিবীতে চাপ করুন';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'এই মাসটি টাইমলাইনের বাইরে।';

  @override
  String get thisItemIsNoLongerAvailable => 'এই পণ্য এখন আর পাওয়া যায় না।';

  @override
  String get couldNotLoadMedia => 'গণমাধ্যমগুলি লোড করতে পারবেন না';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'আরেকবার আপনার লাইব্রেরি খুন করতে চেষ্টা করুন।';

  @override
  String get noFavoritesYet => 'এখনো পছন্দ নেই';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'একটি প্রিয় যোগ করার জন্য মিডিয়া দর্শকতে হৃদয় চাপ করুন।';

  @override
  String get noMatchingMedia => 'কোনো মিডিয়া মেলেনি';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'বিভিন্ন অনুসন্ধান বা আপনার ফিল্টার পরিবর্তন করুন।';

  @override
  String get noPhotosOrVideosYet => 'এখনো কোন ছবি বা ভিডিও নেই';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'আপনি যে মিডিয়াটি প্রবেশ করতে পারেন সেখানে স্বয়ংক্রিয়ভাবে প্রদর্শিত হবে।';

  @override
  String get selectDateGroup => 'ডেটা গ্রুপ নির্বাচন করুন';

  @override
  String get retryLoadingMedia => 'লোডিং মিডিয়া ফেরত';

  @override
  String get video => 'ভিডিও';

  @override
  String get photo => 'ছবি';

  @override
  String get fastScroll => 'দ্রুত স্ক্রল';

  @override
  String get jumpToDate => 'দীর্ঘদিনে যাবেন';

  @override
  String get jumpToLoadedDates => 'লোড ডেটা নিয়ে আসুন';

  @override
  String get dateTakenNewestFirst => 'আগের দিন · সর্বশেষ প্রথম দিন';

  @override
  String get dateTakenOldestFirst => 'প্রথমে প্রথমে প্রাচীন';

  @override
  String get dateAddedNewestFirst => 'Date Added · Latest প্রথম';

  @override
  String get dateAddedOldestFirst => 'প্রথমে প্রথমে প্রাচীন';

  @override
  String get filenameAToZ => 'ফিলেনাম · A থেকে Z';

  @override
  String get filenameZToA => 'ফিলেনাম · Z থেকে A';

  @override
  String get fileSizeLargestFirst => 'ফাইলের আকার · সবচেয়ে বড় প্রথম';

  @override
  String get fileSizeSmallestFirst => 'ফাইলের আকার · ছোটমাত্র প্রথম';

  @override
  String get none => 'কোন';

  @override
  String get day => 'দিন';

  @override
  String get month => 'মাস';

  @override
  String get year => 'বছর';

  @override
  String get unknownDate => 'অজানা তারিখ';

  @override
  String get today => 'আজ';

  @override
  String get yesterday => 'গতকাল';

  @override
  String get allMedia => 'সব মিডিয়া';

  @override
  String get videos => 'ভিডিও';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'পরবর্তী মেশিনের জন্য প্রস্তুত করা যাবে না।';

  @override
  String get aProfileTestingBuildIsRequired =>
      'প্রোফাইল মোডের টেস্ট বিল্ড প্রয়োজন।';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android মাত্রা পাওয়া যায় না।';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'গ্যালারিতে ফিরে আসুন একটি স্ক্রলিং সেশন ফেলতে।';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'একটি সেশন শুরু করুন, গ্যালারি অনুসন্ধান করুন, পরে এখানে ফিরে যান এবং রিপোর্টটি কপি করুন।';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'রিপোর্টগুলির মধ্যে সময়মাত্রা, স্মৃতি এবং অনুরোধ সংখ্যা রয়েছে।';

  @override
  String get stop => 'বন্ধ করুন';

  @override
  String get start => 'শুরু';

  @override
  String get reset => 'পুনরাবৃত্তি';

  @override
  String get done => 'সম্পন্ন';

  @override
  String get performanceReportCopied => 'ফলাফল রিপোর্ট কপি';

  @override
  String get copyReport => 'কপি রিপোর্ট';

  @override
  String get nextLaunchArmed => 'পরবর্তী সেনাবাহিনীর আক্রমণ';

  @override
  String get recordNextLaunch => 'পরবর্তী রেকর্ড लॉन्च';

  @override
  String get waitForNextLaunchArmedForACold =>
      'একটি ঠান্ডা চালু করার জন্য, Android সেটিংস → Apps → Nuvia → Force stop খোলা, তারপর তার চালু ইকোন থেকে Nuvia আবার খোলা।';

  @override
  String get launchReportCopied => 'রিপোর্ট কপি';

  @override
  String get copyLaunchReport => 'উদ্বোধন রিপোর্ট কপি';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'ফ্রেম-বিজ্যজেট estimates এবং Android উইন্ডো ফ্রেমগুলি প্রদর্শন ফ্রেম এবং প্রদর্শিত FPS থেকে বিচ্ছিন্ন।';

  @override
  String get yourGallery => 'আপনার গ্যালারি';

  @override
  String get recentPhotos => 'সাম্প্রতিক ছবি';

  @override
  String get tuesday18August => 'মঙ্গলবার, 18 আগস্ট';

  @override
  String get followSystem => 'সিস্টেম অনুযায়ী';

  @override
  String get light => 'আলো';

  @override
  String get dark => 'অন্ধকার';

  @override
  String get amoledBlack => 'AMOLED কালো';

  @override
  String get fullAnimations => 'পুরো অ্যানিমেশন';

  @override
  String get reducedMotion => 'কমে যাওয়া';

  @override
  String get minimalAnimations => 'অন্তত অ্যানিমেশন';

  @override
  String get lastUsedTab => 'সর্বশেষ ব্যবহৃত ট্যাব';

  @override
  String get obsidian => 'অপসিডিয়ান';

  @override
  String get azure => 'আকাশি';

  @override
  String get orchid => 'অর্কিড';

  @override
  String get copper => 'কাপড়';

  @override
  String get rose => 'রস';

  @override
  String get wallpaper => 'ফাউন্ডেশন';

  @override
  String get selected => 'নির্বাচিত';

  @override
  String get wallpaperAccent => 'পৃথিবী accent';

  @override
  String get apply => 'প্রয়োগ';

  @override
  String get hexColor => 'হেক্স রঙ';

  @override
  String get sixDigitsFrom09AndAF => 'ছয় ডিগ্রী, 0–9 এবং A–F';

  @override
  String get comfortable => 'সুবিধা';

  @override
  String get compact => 'কম্প্যাক্ট';

  @override
  String get groupPhotosByDate => 'ফটোগ্রাফি ফটোগ্রাফি তারিখ';

  @override
  String get appliesWhenSortedByDate => 'তারিখ অনুযায়ী তালিকা করা হয়';

  @override
  String get filenames => 'ফিল্টার নাম';

  @override
  String get videoDuration => 'ভিডিও দীর্ঘদিন';

  @override
  String get animatedMediaBadges => 'Animated মিডিয়া ব্যাডজ';

  @override
  String get dateHeadings => 'ডেটিং ডেটিং';

  @override
  String get resetGalleryPreferences => 'পুনরায় গ্যালারি পছন্দ?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'ডিভাইস ডিভাইস, ভাষা, স্টার্টপোর্ট এবং গ্যালারি ডিভাইস সেটগুলি পুনরাবৃত্তি করুন. আপনার মিডিয়া, পছন্দ, ভোল্ট, সাবস্ক্রিপ এবং সুরক্ষা সেটগুলি সংরক্ষণ করা হয়।';

  @override
  String get preferencesCouldNotBeReset => 'পছন্দগুলি পুনরাবৃত্তি করা যাবে না।';

  @override
  String get preferenceStorageIsUnavailable => 'পছন্দ সংরক্ষণ পাওয়া যায় না।';

  @override
  String get all => 'সব';

  @override
  String get favoritesOnly => 'শুধু পছন্দ';

  @override
  String get dateRange => 'ডেটা রেজি';

  @override
  String get clearDateRange => 'দীর্ঘ সময়ের স্পষ্ট';

  @override
  String get folder => 'ফোল্ডার';

  @override
  String get folderSelected => 'নির্বাচিত ফোল্ডার';

  @override
  String get clearFolder => 'পরিষ্কার ফোলার';

  @override
  String get chooseFolder => 'ফোল্ডার নির্বাচন';

  @override
  String get retryLoadingFolders => 'ফোডিং ফোডিং ফোডিং';

  @override
  String get noAccessibleFolders => 'অ্যাক্সেসযোগ্য ফোডার নেই';

  @override
  String get private => 'ব্যক্তিগত';

  @override
  String get couldNotLoadAlbums => 'অ্যালবামগুলি ডাউনলোড করতে পারবেন না';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'আরেকবার আপনার অ্যালবামগুলি আপডেট করার চেষ্টা করুন।';

  @override
  String get noAlbumsYet => 'এখনো কোনো অ্যালবাম নেই';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'ডিভাইস অ্যালবামগুলি এখানে স্বয়ংক্রিয়ভাবে প্রদর্শিত হবে।';

  @override
  String get deviceAlbums => 'ডিভাইস অ্যালবাম';

  @override
  String get about => 'সম্পর্কে';

  @override
  String get writeToSimpleCraft => 'লিখুন SimpleCraft';

  @override
  String get privacyPolicy => 'গোপনীয়তা নীতি';

  @override
  String get privacyPolicyLaunchFailed =>
      'গোপনীয়তা নীতি খোলা যায়নি। ব্রাউজারে ঠিকানাটি খোলার চেষ্টা করুন।';

  @override
  String get versionAndLicenses => 'সংস্করণ ও লাইসেন্স';

  @override
  String get tinted => 'টিন্ট';

  @override
  String get frostedGlass => 'ঠান্ডা গ্লাস';

  @override
  String get soft => 'হালকা';

  @override
  String get balanced => 'বিতর্কিত';

  @override
  String get strong => 'কঠিন';

  @override
  String get auto => 'গাড়ি';

  @override
  String get disableBottomBarAutoHide =>
      'গাড়ি বাইরে বাইরে বাইরে বাইরে বাইরে বাইরে বাইরে';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'স্ক্রলিংয়ের সময় নৌকা বারটি দেখতে রাখুন।';

  @override
  String get glass => 'গ্লাস';

  @override
  String get glassStyle => 'গ্লাস স্টাইল';

  @override
  String get glassStrength => 'গ্লাস শক্তি';

  @override
  String get glassColor => 'গ্লাস রঙ';

  @override
  String get glassBlur => 'গ্লাস ব্লু';

  @override
  String get glassOpacity => 'গ্লাস অপসারণ';

  @override
  String get shapeAndPosition => 'ফর্ম ও অবস্থান';

  @override
  String get roundEnds => 'রুট শেষ';

  @override
  String get glassHeight => 'গ্লাস উচ্চতা';

  @override
  String get glassWidth => 'গ্লাসের দূরত্ব';

  @override
  String get barPosition => 'বার অবস্থান';

  @override
  String get resetToDefaults => 'ফেরত ফেরত ফেরত';

  @override
  String get iconChoicesUnavailable => 'আইকোন নির্বাচন পাওয়া যায় না';

  @override
  String get nuviaIcon => 'Nuvia আইকন';

  @override
  String get iconChangeFailed => 'ইকোন পরিবর্তন ভুল';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'আপডেট করার জন্য আপনার लॉन्चার কিছু সময় লাগতে পারে।';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'নমুনা পরিবর্তন করতে পারবেন না, আবার চেষ্টা করুন।';

  @override
  String get appIconOnYourHomeScreen => 'হোম স্ক্রিনে অ্যাপের আইকন';

  @override
  String get searchFilesAndFolders => 'অনুসন্ধান ফাইল এবং ফোডার';

  @override
  String get newest => 'নতুন';

  @override
  String get oldest => 'সবচেয়ে বয়স্ক';

  @override
  String get name => 'নাম';

  @override
  String get size => 'বড়';

  @override
  String get availableWhenSortingByDate => 'তারিখ অনুযায়ী তালিকা করা হয়।';

  @override
  String get deviceStorage => 'ডিভাইসের স্টোরেজ';

  @override
  String get retryStorageOverview => 'Retry স্টোরেজ সাবধান';

  @override
  String get readingInternalStorage => 'ইন্টারন্যাশনাল স্টোরেজ ...';

  @override
  String get freeUpSpace => 'বিনামূল্যে স্থান';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'মিডিয়া অ্যাক্সেস চেক করুন এবং আবার চেষ্টা করুন।';

  @override
  String get compareOriginalFiles => 'মূল ফাইলের তুলনা?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia সঠিক ম্যাচগুলি সতর্ক করার জন্য মূল বিটগুলি পড়ছে। সবকিছু এই ডিভাইসে থাকে।';

  @override
  String get scanFiles => 'স্ক্যান ফাইল';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'মূল ফাইল অ্যাক্সেস সঠিক তুলনা জন্য প্রয়োজন।';

  @override
  String get scanCancelled => 'স্ক্যান বাতিল করা হয়েছে।';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'এই ফাইলগুলি তুলতে পারবেন না. মিডিয়া অ্যাক্সেস চেক করুন এবং আবার চেষ্টা করুন।';

  @override
  String get clearRemovableCache => 'সঠিক ক্যাশ কি?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'অতিকালীন ফাইলগুলি পরিষ্কার করে এবং ডাউনলোড মিনিট ক্যাশ। মিডিয়া, সাবস্ক্রিপ, পছন্দ এবং ভোল্ট ডেটা সংরক্ষিত হয়।';

  @override
  String get clearCache => 'সঠিক ক্যাশ';

  @override
  String get couldNotClearTheCache => 'ক্যাশটি পরিষ্কার করতে পারিনি।';

  @override
  String get keepOriginal => 'মূল রাখুন';

  @override
  String get selectUpTo2000ItemsAtA => 'একই সময়ে 2000 টি পণ্য নির্বাচন করুন।';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'পুনরায় পুনরায় পুনরায় পুনরায় চেষ্টা করতে পারবেন না।';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'এই পণ্য পাওয়া যায় না. এটি শেষ হতে পারে বা পরিবর্তন করা হয়।';

  @override
  String get expiryUnavailable => 'অস্তিত্ব অসম্ভব';

  @override
  String get expiringToday => 'আজ শেষ';

  @override
  String get cancelSelection => 'বাতিল নির্বাচন';

  @override
  String get manageRecycleBin => 'পুনরাবৃত্তি পরিচালনা';

  @override
  String get selectItems => 'পণ্য নির্বাচন';

  @override
  String get emptyRecycleBin => 'রিসাইকেল বিন খালি করুন';

  @override
  String get recycleBinUnavailable => 'পুনরাবৃত্তি অসম্ভব';

  @override
  String get recycleBinRequiresAndroid11 => 'রেক্সিকেল বিন প্রয়োজন Android 11';

  @override
  String get nothingToRestore => 'পুনরাবৃত্তি করার কিছু নেই';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'এখানে স্থানান্তরিত ছবি এবং ভিডিওগুলি শেষ হওয়ার আগে পুনরাবৃত্তি করা যেতে পারে।';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'এই ডিভাইসটি Android এর রেক্সিকেল বিন Nuviaতে প্রদর্শন করতে পারে না।';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'প্রদর্শন মিডিয়া Android Nuvia. Android পরিচালনা শেষ হয়।';

  @override
  String get loadMore => 'আরো লোড';

  @override
  String get largeFiles => 'বড় ফাইল';

  @override
  String get refresh => 'ফ্রিজ করুন';

  @override
  String get largePhotosAndVideos => 'বড় ছবি ও ভিডিও';

  @override
  String get reviewFilesOf10MiBOrMore => '10 MiB বা তার বেশি ফাইলগুলি পরীক্ষা';

  @override
  String get compareOriginalFilesOnDemand =>
      'মূল ফাইলগুলি অনুসন্ধানে তুলনা করুন';

  @override
  String get reviewMediaHeldByAndroid => 'মিডিয়া অনুসন্ধান Android';

  @override
  String get clearApplicationCache => 'অ্যাপ্লিকেশন ক্যাচ';

  @override
  String get checkingRemovableCache => 'অপসারণযোগ্য ক্যাচ চেক...';

  @override
  String get exactMatches => 'সঠিক ম্যাচ';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'উপলব্ধ পাবলিক ছবি এবং ভিডিও তুলুন. গ্রুপের জন্য একটি মূল সবসময় সংরক্ষিত হয়।';

  @override
  String get findDuplicates => 'Duplicates খুঁজে পেতে';

  @override
  String get cancelScan => 'স্ক্যান বাতিল';

  @override
  String get noExactDuplicatesFound => 'সঠিক কপি পাওয়া যায়নি';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      '256 কপি প্রদর্শন. এইগুলি অনুসন্ধান করুন, তারপর আবার স্ক্যান করুন।';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'পুনরাবৃত্তি Bin প্রয়োজন Android 11 বা তারপর।';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'স্থায়ী অপসারণ পরে আবেদন করা যায়।';

  @override
  String get largestFilesFirst => 'প্রথমত সবচেয়ে বড় ফাইল';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'পণ্যগুলি পুনরায় পুনরায় পুনরায় পুনরায় পুনরায় পুনরায় পুনরায় পুনরায় পুনরায় পুনরায়';

  @override
  String get noAccessibleFilesHere => 'এখানে অ্যাক্সেসযোগ্য ফাইল';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'এই পদক্ষেপটি $countString পণ্য পর্যন্ত সমর্থন করে।';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Share sheet opened for $countString পণ্য';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString পুনরায় বিনিময়ে';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString স্থায়ীভাবে মুছে ফেলেন';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString অসম্ভব';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString সম্পন্ন বা সত্যিই নিশ্চিত করা যায়নি';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countStringটি আইটেম পছন্দের তালিকায় যোগ করা হয়েছে।';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString পছন্দ থেকে মুছে ফেলেছে।';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString পাওয়া যায় না।';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'বেছে নেওয়া... $countString পাওয়া গেছে';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, পছন্দ';
  }

  @override
  String jumpToYear(String year) {
    return '$year থেকে জেগে আসুন';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'আর $countString দিন বাকি',
      one: 'আর $countString দিন বাকি',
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

    return '$countString মিডিয়া প্রদর্শন চেক করা হয়েছে';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countStringটি আইটেম পড়া যায়নি।';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'মিল $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'চালু অবস্থা: $status';
  }

  @override
  String get launchComplete => 'সম্পূর্ণ';

  @override
  String get launchRecording => 'রেকর্ডিং';

  @override
  String get launchIncomplete => 'অসম্পূর্ণ';

  @override
  String get launchInterrupted => 'বিরত';

  @override
  String get launchLegacy => 'আগের রিপোর্ট';

  @override
  String resetActiveFilters(int count) {
    return 'পুনরায় ফিল্টার ($count সক্রিয়)';
  }

  @override
  String get internalStorage => 'অভ্যন্তরীণ সংরক্ষণ';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'অ্যাপটি রেট করুন';

  @override
  String get playListingUnavailable => 'Nuvia-এর স্টোর পৃষ্ঠা উপলভ্য নয়।';

  @override
  String get proHeadline => '|একসঙ্গে|, আরও ভালো গ্যালারি।';

  @override
  String get proIntro =>
      'Nuvia আপনার দিনের অংশ হলে, একে সুন্দর, দ্রুত ও গোপনীয়তা-সচেতন রাখতে সাহায্য করুন।';

  @override
  String get proIndependent => 'স্বাধীন উন্নয়নে সহায়তা করুন';

  @override
  String get proIndependentBody =>
      'Nuvia-কে আরও উন্নত করতে SimpleCraft-কে সাহায্য করুন।';

  @override
  String get proAdFree => 'সব সময় বিজ্ঞাপনমুক্ত';

  @override
  String get proAdFreeBody => 'কোনো বাধা ছাড়াই স্মৃতি উপভোগ করুন।';

  @override
  String get proPersonalization => 'বিশেষভাবে সাজানোর সুবিধা';

  @override
  String get proPersonalizationBody =>
      'সমর্থকদের জন্য বিশেষ আইকন ও অ্যাকসেন্ট রং।';

  @override
  String get proRecognition => 'Pro সমর্থক ব্যাজ';

  @override
  String get proRecognitionBody => 'আমাদের কৃতজ্ঞতার ছোট্ট নিদর্শন।';

  @override
  String get proSupport => 'Nuvia-কে সমর্থন করুন';

  @override
  String get proUnavailable => 'কেনাকাটা এখনও চালু হয়নি।';

  @override
  String get proPurchaseInfo => 'একবারের কেনাকাটা · কোনো সাবস্ক্রিপশন নেই';

  @override
  String get proRestore => 'কেনাকাটা পুনরুদ্ধার করুন';

  @override
  String get proChecking => 'কেনাকাটা যাচাই করা হচ্ছে…';

  @override
  String get proCheckout => 'Google Play খোলা হচ্ছে…';

  @override
  String get proPending =>
      'পেমেন্ট অপেক্ষমাণ। পেমেন্ট সম্পন্ন হলে সুবিধাগুলো চালু হবে।';

  @override
  String get proRestoring => 'কেনাকাটা পুনরুদ্ধার করা হচ্ছে…';

  @override
  String get proRestored => 'কেনাকাটা পুনরুদ্ধার হয়েছে।';

  @override
  String get proNoPurchase => 'Nuvia Pro কেনার কোনো রেকর্ড পাওয়া যায়নি।';

  @override
  String get proCanceled => 'কেনাকাটা বাতিল হয়েছে।';

  @override
  String get proFailed =>
      'Google Play-এর পেমেন্ট পরিষেবা এখন উপলভ্য নয়। পরে আবার চেষ্টা করুন।';

  @override
  String get proFinalizing => 'কেনাকাটা সম্পন্ন করা হচ্ছে…';

  @override
  String get proUnconfirmed => 'Google Play কেনাকাটা নিশ্চিত করতে পারেনি।';

  @override
  String get proThanks => 'আপনার সহায়তার জন্য ধন্যবাদ।';

  @override
  String get proThanksBody =>
      'আপনার সহায়তায় আমরা সুন্দর, গোপনীয়তা-সচেতন ও যত্নে তৈরি সফটওয়্যার বানিয়ে যেতে পারছি।';

  @override
  String get proSignoff => 'কৃতজ্ঞতাসহ, SimpleCraft।';

  @override
  String get proRewardChampagne => 'শ্যাম্পেন';

  @override
  String get proRewardBronze => 'ব্রোঞ্জ';

  @override
  String get proRewardRose => 'গোলাপি শ্যাম্পেন';

  @override
  String get similarPhotos => 'একই রকম ছবি';

  @override
  String get similarReview =>
      'প্রতিটি ছবি দেখুন। ছবিগুলিতে পার্থক্য থাকতে পারে।';

  @override
  String get noSimilarPhotos => 'একই রকম ছবি পাওয়া যায়নি';

  @override
  String get filterLandscape => 'আড়াআড়ি';

  @override
  String get filterPortrait => 'লম্বালম্বি';

  @override
  String get filterWidth => 'প্রস্থ';

  @override
  String get filterHeight => 'উচ্চতা';

  @override
  String get referencePhoto => 'তুলনার জন্য রাখুন';
}
