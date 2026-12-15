// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Arabic (`ar`).
class AppLocalizationsAr extends AppLocalizations {
  AppLocalizationsAr([String locale = 'ar']) : super(locale);

  @override
  String get createDeviceAlbum => 'إنشاء ألبوم';

  @override
  String get renameDeviceAlbum => 'إعادة تسمية الألبوم';

  @override
  String get deviceAlbumName => 'اسم الألبوم';

  @override
  String get albumCreateLocation =>
      'اختر مجلدًا أصليًا في DCIM أو Pictures أو Movies.';

  @override
  String get albumRenameLocation => 'اختر المجلد الذي يحتوي على الألبوم.';

  @override
  String get deviceAlbumCreated => 'تم إنشاء الألبوم.';

  @override
  String get deviceAlbumRenamed => 'تم تغيير اسم الألبوم.';

  @override
  String get deviceAlbumConflict => 'هذا الاسم مستخدم بالفعل.';

  @override
  String get deviceAlbumFailed => 'تحقّق من الاسم والمجلد وأذونات التخزين.';

  @override
  String get moveToDeviceAlbum => 'نقل إلى ألبوم';

  @override
  String get copyToDeviceAlbum => 'نسخ إلى ألبوم';

  @override
  String get searchDeviceAlbums => 'البحث في الألبومات';

  @override
  String albumTransferProgress(int current, int total) {
    return 'معالجة $current من $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'المكتملة $done · المتخطاة $skipped · الفاشلة $failed · المتبقية $remaining · غير المؤكدة $unknown';
  }

  @override
  String get language => 'اللغة';

  @override
  String get systemDefault => 'الإعداد الافتراضي للنظام';

  @override
  String get appDisplayLanguage => 'لغة عرض التطبيق';

  @override
  String get searchLanguages => 'البحث عن لغة';

  @override
  String get noMatchingLanguages => 'لا توجد لغات مطابقة';

  @override
  String get settings => 'الإعدادات';

  @override
  String get videoPlayback => 'أشرطة الفيديو playback';

  @override
  String get privacySecurity => 'الخصوصية والأمان';

  @override
  String get privateVault => 'الخزنة الخاصة';

  @override
  String get privateVaultSettings => 'الهوية و البيومترية و حماية الشاشة';

  @override
  String get appLock => 'قفل التطبيق';

  @override
  String get appLockSettings => 'إلغاء القفل، قفل تلقائي، وتطبيقات حديثة';

  @override
  String get storageBackup => 'التخزين & النسخ الاحتياطي';

  @override
  String get recycleBin => 'سلة المحذوفات';

  @override
  String get reviewTrashedMedia => 'مراجعة واستعادة وسائل الإعلام المكسورة';

  @override
  String get duplicateFinder => 'البحث المزدوج';

  @override
  String get compareExactFiles => 'مقارنة الملفات للحصول على المباريات الدقيقة';

  @override
  String get encryptedBackup => 'نسخ الخزنة الخاصة احتياطيًا واستعادتها';

  @override
  String get backupVaultMedia => 'احتفظ بنسخة آمنة من صورك وفيديوهاتك الخاصة.';

  @override
  String get galleryBackupRestore => 'النسخ الاحتياطي للمعرض واستعادته';

  @override
  String get backupGalleryMedia =>
      'انسخ وسائط المعرض والمفضلة والإعدادات المدعومة احتياطيًا.';

  @override
  String get preferences => 'تفضيلات';

  @override
  String get performanceDiagnostics => 'أداء التشخيص';

  @override
  String get resetPreferences => 'إعادة تعيين التفضيلات';

  @override
  String get restoreAppearanceDefaults => 'استعادة المظهر والمعارض الافتراضية';

  @override
  String get photos => 'الصور';

  @override
  String get albums => 'الألبومات';

  @override
  String get favorites => 'المفضلة';

  @override
  String get mediaManagementAccess => 'إذن إدارة الوسائط';

  @override
  String get mediaManagementDescription =>
      'اسمح لـ Nuvia بإدارة الصور والفيديوهات دون طلبات تأكيد متكررة من النظام. سيبقى Nuvia يطلب التأكيد قبل حذف وسائطك.';

  @override
  String get accessAllowed => 'السماح';

  @override
  String get accessNotAllowed => 'غير مسموح';

  @override
  String get unavailable => 'غير متوفر';

  @override
  String get accessRequiresAndroid12 => 'متطلبات Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android إعدادات إدارة وسائل الإعلام غير متوفرة.';

  @override
  String get movingToBin => 'انتقلت إلى بن...';

  @override
  String get deleting => 'إزالة ...';

  @override
  String get restoring => 'استعادة...';

  @override
  String get movedToBin => 'انتقل إلى إعادة التدوير بن.';

  @override
  String get permanentlyDeleted => 'إلغاء دائم';

  @override
  String get restored => 'استعادة .';

  @override
  String get noChangesMade => 'لا تغييرات تم إجراؤها.';

  @override
  String get trashFailed => 'لم يكن بإمكانه تحريك العناصر المختارة إلى البن.';

  @override
  String get deleteFailed => 'لا يمكن إزالة العناصر المختارة.';

  @override
  String get restoreFailed => 'لا يمكن استرداد العناصر المختارة.';

  @override
  String get confirmEmptyBin => 'إعادة التدوير الفارغ؟';

  @override
  String get confirmDeletePermanently => 'هل تريد الحذف نهائيًا؟';

  @override
  String get confirmMoveToBin => 'هل تريد النقل إلى سلة المحذوفات؟';

  @override
  String get deletePermanently => 'حذف نهائي';

  @override
  String get moveToBin => 'نقل إلى سلة المحذوفات';

  @override
  String get restore => 'استعادة';

  @override
  String get cancel => 'إلغاء';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'إزالة وسائل الإعلام المكسورة المتاحة بشكل دائم، ما يصل إلى $limitString عنصرًا لكل تأكيد. هذه العناصر لا يمكن استعادة.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'ستُحذف هذه العناصر نهائيًا ولن تتمكن من استعادتها من سلة المحذوفات.',
      many:
          'ستُحذف هذه العناصر نهائيًا ولن تتمكن من استعادتها من سلة المحذوفات.',
      few:
          'ستُحذف هذه العناصر نهائيًا ولن تتمكن من استعادتها من سلة المحذوفات.',
      two:
          'سيُحذف هذان العنصران نهائيًا ولن تتمكن من استعادتهما من سلة المحذوفات.',
      one: 'سيُحذف هذا العنصر نهائيًا ولن تتمكن من استعادته من سلة المحذوفات.',
      zero:
          'ستُحذف هذه العناصر نهائيًا ولن تتمكن من استعادتها من سلة المحذوفات.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'يمكنك استعادة هذه العناصر من سلة المحذوفات قبل انتهاء مهلة الاحتفاظ بها.',
      many:
          'يمكنك استعادة هذه العناصر من سلة المحذوفات قبل انتهاء مهلة الاحتفاظ بها.',
      few:
          'يمكنك استعادة هذه العناصر من سلة المحذوفات قبل انتهاء مهلة الاحتفاظ بها.',
      two:
          'يمكنك استعادة هذين العنصرين من سلة المحذوفات قبل انتهاء مهلة الاحتفاظ بهما.',
      one:
          'يمكنك استعادة هذا العنصر من سلة المحذوفات قبل انتهاء مهلة الاحتفاظ به.',
      zero:
          'يمكنك استعادة هذه العناصر من سلة المحذوفات قبل انتهاء مهلة الاحتفاظ بها.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'انتهاء الصلاحية $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString تم اختيار';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString صورة',
      many: '$countString صورة',
      few: '$countString صور',
      two: 'صورتان',
      one: 'صورة واحد',
      zero: '$countString صور',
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
      other: '$countString فيديو',
      many: '$countString فيديو',
      few: '$countString فيديوهات',
      two: 'فيديوهان',
      one: 'فيديو واحد',
      zero: '$countString فيديوهات',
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
      other: '$countString عنصر',
      many: '$countString عنصرًا',
      few: '$countString عناصر',
      two: 'عنصران',
      one: 'عنصر واحد',
      zero: '$countString عناصر',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'لون التمييز';

  @override
  String get customColor => 'الألوان المخصصة';

  @override
  String get general => 'عام';

  @override
  String get interfaceFont => 'خط الواجهة';

  @override
  String get interfaceScale => 'حجم الواجهة';

  @override
  String get adjustTheSizeOfInterfaceElements => 'اضبط حجم عناصر الواجهة.';

  @override
  String get navigationBar => 'شريط التنقل';

  @override
  String get glassSizeAndPosition => 'تأثير الزجاج والحجم والموضع';

  @override
  String get theme => 'المظهر';

  @override
  String get galleryAppearance => 'مظهر المعرض';

  @override
  String get animations => 'الرسوم المتحركة';

  @override
  String get interfaceMotion => 'حركة الواجهة';

  @override
  String get hapticFeedback => 'الاستجابة اللمسية';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'اهتزاز خفيف عند التفاعل.';

  @override
  String get gallery => 'معرض';

  @override
  String get photoGrid => 'صورة شبكة';

  @override
  String get columnsPerRow => 'الأقواس على التوالي';

  @override
  String get albumGrid => 'ألبوم الشبكة';

  @override
  String get albumCoverSize => 'ألبوم تغطية حجم';

  @override
  String get defaultTab => 'علامة التبويب';

  @override
  String get opensOnLaunch => 'مفتوحة عند الإطلاق';

  @override
  String get defaultSorting => 'التصنيف الافتراضي';

  @override
  String get timelineGrouping => 'جدول زمني';

  @override
  String get galleryLabels => 'معرض العلامات';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'أسماء الفيلات والعلامات والتواريخ';

  @override
  String get moveToRecycleBin => 'نقل إلى سلة المحذوفات';

  @override
  String get searchPhotos => 'البحث عن الصور';

  @override
  String get closeSearch => 'البحث القريب';

  @override
  String get clearSearch => 'البحث الواضح';

  @override
  String get galleryOptions => 'خيارات المعرض';

  @override
  String get closeGalleryOptions => 'خيارات المعرض القريب';

  @override
  String get sortBy => 'تنوع من';

  @override
  String get sortDetails => 'تصنيف التفاصيل';

  @override
  String get groupBy => 'المجموعة بواسطة';

  @override
  String get gridColumns => 'الشبكة الأعمدة';

  @override
  String get selectAll => 'اختيار كل';

  @override
  String removeMedia(String items) {
    return 'إزالة $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'تم تحديد $countString عنصر',
      many: 'تم تحديد $countString عنصرًا',
      few: 'تم تحديد $countString عناصر',
      two: 'تم تحديد عنصران',
      one: 'تم تحديد عنصر واحد',
      zero: 'تم تحديد $countString عناصر',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size متوفر';
  }

  @override
  String storagePhotoSize(String size) {
    return 'صور $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'الفيديوهات $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'غيرها من المستخدمين $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return 'المستخدم $used من $total · المتاح $available';
  }

  @override
  String cacheCleared(String size) {
    return '$size مجانا على القرص.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk على القرص · $memory في الذاكرة';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size في نسخ مصدقة';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString ملف · $size لكل ملف',
      many: '$countString ملفًا · $size لكل ملف',
      few: '$countString ملفات · $size لكل ملف',
      two: 'ملفان · $size لكل ملف',
      one: 'ملف واحد · $size لكل ملف',
      zero: '$countString ملفات · $size لكل ملف',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => 'لا أستطيع حفظ هذا التفضيل.';

  @override
  String get playbackSpeed => 'سرعة Playback';

  @override
  String get removeLocationOnShare => 'إزالة الموقع على حصة';

  @override
  String get videoDefaults => 'أشرطة الفيديو المفقودة';

  @override
  String get unavailableTapToTryAgain =>
      'غير متوفر . اضغط على محاولة مرة أخرى.';

  @override
  String get loading => 'تحميل...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'يشارك JPEG نسخ مع إزالة البيانات الميتا. يتم حظر النماذج الأخرى.';

  @override
  String get autoplayVideos => 'أشرطة الفيديو Autoplay';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'اللعب عند فتحه في المعرض العام';

  @override
  String get startMuted => 'بدء الموتى';

  @override
  String get openVideosWithSoundOff => 'فتح الفيديوهات مع الصوت';

  @override
  String get rememberPosition => 'تذكر موقفك';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'فيديوهات متعلقة بـ “ أين تركت ”';

  @override
  String get cropToFill => 'الزراعة ملء';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'ملء الشاشة بدلاً من تكييف الإطار بأكمله';

  @override
  String get repeatVideos => 'تكرار الفيديو';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'إعادة تشغيل الفيديو الحالي عندما ينتهي';

  @override
  String feedbackInstructions(String address) {
    return 'افتح تطبيق البريد الإلكتروني الخاص بك واكتب إلى $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'النسخة $version · بناء $build';
  }

  @override
  String get sendFeedback => 'إرسال feedback';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'البريد الإلكتروني غير متوفر على هذا الجهاز.';

  @override
  String get close => 'إغلاق';

  @override
  String get madeWithBySimpleCraft => 'صنعته SimpleCraft بكل ❤️.';

  @override
  String get aboutNuvia => 'حول Nuvia';

  @override
  String get nuviaLogo => 'شعار Nuvia';

  @override
  String get openSourceLicenses => 'ترخيص المصدر المفتوح';

  @override
  String get cancelOperation => 'إلغاء العملية';

  @override
  String get clearSelection => 'اختيار واضح';

  @override
  String get shareSelected => 'المشاركة المختارة';

  @override
  String get removeSelectedMedia => 'إزالة وسائل الإعلام المختارة';

  @override
  String get organizeSelection => 'تنظيم الاختيار';

  @override
  String get selectionActions => 'إجراءات الاختيار';

  @override
  String get loadingGallery => 'مجلة التحميل';

  @override
  String get loadingYourGallery => 'تحميل مجلدك';

  @override
  String get galleryIsUnavailable => 'معرض غير متوفر';

  @override
  String get tryCheckingMediaAccessAgain =>
      'حاول التحقق من الوصول إلى وسائل الإعلام مرة أخرى.';

  @override
  String get retry => 'التراجع';

  @override
  String get allowAccessToYourMedia =>
      'السماح بالوصول إلى وسائل الإعلام الخاصة بك';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia يعرض الصور والفيديوهات التي تسمح بها على هذا الجهاز.';

  @override
  String get openSettings => 'فتح الإعدادات';

  @override
  String get allowAccess => 'السماح بالوصول';

  @override
  String get limitedLibraryAccess => 'الوصول المحدود للمكتبة';

  @override
  String get manageAccess => 'إدارة الوصول';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'إلغاء أو إلغاء الإجراء الحالي Android.';

  @override
  String get couldNotCancelThisAction => 'لا يمكن إلغاء هذا الإجراء.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'اختر نقطة نهاية داخل نافذة الدوران الحالية.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'لا توجد عناصر متوافقة مع هذا الاختيار.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'لا يمكن أن تنتهي اختيار وسائل الإعلام. حاول مرة أخرى.';

  @override
  String get mediaManagementIsUnavailable => 'إدارة وسائل الإعلام غير متوفرة.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'استعادة هذه البنود قبل أن تنتهي.';

  @override
  String get requiresAndroid11OrLater => 'مطلوب Android 11 أو أحدث.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'العودة غير متوفرة بعد حذف دائم.';

  @override
  String get sharing => 'المشاركة...';

  @override
  String get noChangesMade2 => 'لا تغييرات جارية';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'لا شيء مشترك لا يمكن مشاركة سوى JPEG صورة مدعومة دون موقع. التحقق من الوصول والمساحة المتاحة';

  @override
  String get noMediaWasChanged => 'لم تتغير وسائل الإعلام.';

  @override
  String get couldnTShareTheSelectedItems =>
      'لا أستطيع مشاركة العناصر المختارة.';

  @override
  String get chooseUpTo2000ItemsAtA => 'اختر ما يصل إلى 2000 عنصر في وقت واحد.';

  @override
  String get favoritesAreUpToDate => 'المفضلة موجودة حتى الآن.';

  @override
  String get couldNotUpdateFavorites => 'لا يمكن تحديث المفضلة.';

  @override
  String get copyToPrivateVault => 'نسخة من Private Vault';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'إنشاء نسخ مشفرة مصدقة. البقاء الأصلي في معرضك.';

  @override
  String get moveToPrivateVault => 'انتقل إلى Private Vault';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'تحقق من النسخ المشفرة، ثم إزالة الأصلي من المعرض مع Android موافقة.';

  @override
  String get addToFavorites => 'إضافة إلى المفضلة';

  @override
  String get removeFromFavorites => 'إزالة من المفضلة';

  @override
  String get selectAllMatchingItems => 'اختيار جميع العناصر المطابقة';

  @override
  String get selectRangeInThisWindow => 'اختر النطاق في هذا النافذة';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android تم رفض الوصول إلى الأصلي. تم الحفاظ على الأصلي.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'لم تتمكن حفرة خاصة من فتحها. حاول مرة أخرى.';

  @override
  String get selecting => 'واختيار...';

  @override
  String get tapTheLastItemInTheRange => 'اضغط على العنصر الأخير في نطاق';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'هذا الشهر خارج المدة الزمنية المحمولة.';

  @override
  String get thisItemIsNoLongerAvailable => 'هذا البند لم يعد متاحا.';

  @override
  String get couldNotLoadMedia => 'لا يمكن تحميل وسائل الإعلام';

  @override
  String get tryAgainToRefreshYourLibrary => 'حاول إعادة تجديد مكتبتك.';

  @override
  String get noFavoritesYet => 'لا المفضلة بعد';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'اضغط على القلب في مشاهدة وسائل الإعلام لإضافة المفضلة.';

  @override
  String get noMatchingMedia => 'لا توجد وسائط مطابقة';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'حاول البحث بشكل مختلف أو تغيير الفلاتر الخاصة بك.';

  @override
  String get noPhotosOrVideosYet => 'لا صور أو مقاطع فيديو حتى الآن';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'وسوف تظهر وسائل الإعلام التي يمكنك الوصول إليها هنا تلقائيا.';

  @override
  String get selectDateGroup => 'اختيار مجموعة المواعدة';

  @override
  String get retryLoadingMedia => 'الوسائط المتعلقة بالتحميل';

  @override
  String get video => 'فيديو';

  @override
  String get photo => 'صورة';

  @override
  String get fastScroll => 'سريع التمرير';

  @override
  String get jumpToDate => 'قفز إلى التاريخ';

  @override
  String get jumpToLoadedDates => 'قفز إلى التواريخ المحمولة';

  @override
  String get dateTakenNewestFirst => 'تاريخ أخذ · الأخير أولا';

  @override
  String get dateTakenOldestFirst => 'تاريخ أخذ · أقدم أولا';

  @override
  String get dateAddedNewestFirst => 'تاريخ الإضافة · الأخير الأول';

  @override
  String get dateAddedOldestFirst => 'تاريخ الإضافة · أقدم أول';

  @override
  String get filenameAToZ => 'اسم الفيل · A إلى Z';

  @override
  String get filenameZToA => 'اسم الفيل · Z إلى A';

  @override
  String get fileSizeLargestFirst => 'حجم الملف · أكبر أولا';

  @override
  String get fileSizeSmallestFirst => 'حجم الملف · أصغر أولا';

  @override
  String get none => 'لا أحد';

  @override
  String get day => 'اليوم';

  @override
  String get month => 'الشهر';

  @override
  String get year => 'السنة';

  @override
  String get unknownDate => 'تاريخ غير معروف';

  @override
  String get today => 'اليوم';

  @override
  String get yesterday => 'أمس';

  @override
  String get allMedia => 'كل الوسائط';

  @override
  String get videos => 'الفيديوهات';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'لا يمكن إعداد قياس الإطلاق التالي.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'من الضروري إجراء اختبار الملف الشخصي.';

  @override
  String get androidMeasurementsAreUnavailable => 'Android قياسات غير متوفرة.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'القياس . العودة إلى المعرض لالتقاط جلسة التزلج.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'ابدأ جلسة، قم بتصفح المعرض، ثم تعود إلى هنا لوقف ونسخ التقرير.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'وتحتوي التقارير على التوقيت والذاكرة والطلبات.';

  @override
  String get stop => 'توقف';

  @override
  String get start => 'البدء';

  @override
  String get reset => 'إعادة';

  @override
  String get done => 'تم';

  @override
  String get performanceReportCopied => 'تقرير الأداء نسخ';

  @override
  String get copyReport => 'نسخة تقرير';

  @override
  String get nextLaunchArmed => 'التالي إطلاق مسلح';

  @override
  String get recordNextLaunch => 'التسجيل التالي إطلاق';

  @override
  String get waitForNextLaunchArmedForACold =>
      'الانتظار لـ “الإطلاق التالي مسلحة” لبدء الإطلاق البارد، افتح Android الإعدادات → التطبيقات → Nuvia → وقف القوة، ثم افتح Nuvia من أيقونة الإطلاق. احفظ بيانات التطبيقات';

  @override
  String get launchReportCopied => 'تقرير إطلاق نسخة';

  @override
  String get copyLaunchReport => 'نسخة من تقرير الإطلاق';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'تختلف تقديرات الميزانية الإطارية و Android الموعد النهائي للنوافذ عن عرض التجديد و FPS المقدمة.';

  @override
  String get yourGallery => 'معرضك';

  @override
  String get recentPhotos => 'صور حديثة';

  @override
  String get tuesday18August => 'الثلاثاء 18 أغسطس';

  @override
  String get followSystem => 'اتباع إعداد النظام';

  @override
  String get light => 'فاتح';

  @override
  String get dark => 'داكن';

  @override
  String get amoledBlack => 'AMOLED أسود';

  @override
  String get fullAnimations => 'تحفيزات كاملة';

  @override
  String get reducedMotion => 'انخفاض الحركة';

  @override
  String get minimalAnimations => 'الحد الأدنى للتحفيز';

  @override
  String get lastUsedTab => 'أخيرًا استخدمت Tab';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => 'أزرق سماوي';

  @override
  String get orchid => 'الأوركيد';

  @override
  String get copper => 'الفضة';

  @override
  String get rose => 'الوردي';

  @override
  String get wallpaper => 'خلفية';

  @override
  String get selected => 'منتخب';

  @override
  String get wallpaperAccent => 'خلفية التركيز';

  @override
  String get apply => 'تطبيق';

  @override
  String get hexColor => 'Hex الألوان';

  @override
  String get sixDigitsFrom09AndAF => 'ستة أرقام، من 0 إلى 9 و A إلى F';

  @override
  String get comfortable => 'مريحة';

  @override
  String get compact => 'كومباكت';

  @override
  String get groupPhotosByDate => 'صور مجموعة حسب التاريخ';

  @override
  String get appliesWhenSortedByDate => 'ينطبق عند تصنيف حسب التاريخ';

  @override
  String get filenames => 'أفلام';

  @override
  String get videoDuration => 'مدة الفيديو';

  @override
  String get animatedMediaBadges => 'بطاقات الوسائط المتحركة';

  @override
  String get dateHeadings => 'تاريخ العناوين';

  @override
  String get resetGalleryPreferences => 'إعادة تعيين ترحيب المعرض؟';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'استعادة إعدادات المظهر الافتراضي واللغة والبدء في التشغيل وعرض المعرض. يتم الاحتفاظ بوسائل الإعلام الخاصة بك، والمفضلة، والخزائن، والنسخ الاحتياطي، وإعدادات الأمان.';

  @override
  String get preferencesCouldNotBeReset => 'لا يمكن إعادة تعيين المفضلة.';

  @override
  String get preferenceStorageIsUnavailable => 'التخزين المفضل غير متوفر.';

  @override
  String get all => 'كلها';

  @override
  String get favoritesOnly => 'المفضلة فقط';

  @override
  String get dateRange => 'تاريخ نطاق';

  @override
  String get clearDateRange => 'نطاق التاريخ الواضح';

  @override
  String get folder => 'ورقة';

  @override
  String get folderSelected => 'المجلد المختار';

  @override
  String get clearFolder => 'مجلد واضح';

  @override
  String get chooseFolder => 'اختيار المجلد';

  @override
  String get retryLoadingFolders => 'استرداد المجلدات';

  @override
  String get noAccessibleFolders => 'لا ملفات متوفرة';

  @override
  String get private => 'الخصوصية';

  @override
  String get couldNotLoadAlbums => 'لا يمكن تحميل الألبومات';

  @override
  String get tryAgainToRefreshYourAlbums => 'حاول إعادة تجديد ألبوماتك.';

  @override
  String get noAlbumsYet => 'لا ألبومات حتى الآن';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'سيتم عرض ألبومات الأجهزة هنا تلقائيًا.';

  @override
  String get deviceAlbums => 'ألبومات الأجهزة';

  @override
  String get about => 'حول';

  @override
  String get writeToSimpleCraft => 'إرسال رسالة إلى SimpleCraft';

  @override
  String get privacyPolicy => 'سياسة الخصوصية';

  @override
  String get privacyPolicyLaunchFailed =>
      'تعذّر فتح سياسة الخصوصية. جرّب فتح العنوان في متصفح.';

  @override
  String get versionAndLicenses => 'النسخة والترخيص';

  @override
  String get tinted => 'تينت';

  @override
  String get frostedGlass => 'الزجاج المجمد';

  @override
  String get soft => 'ناعمة';

  @override
  String get balanced => 'توازن';

  @override
  String get strong => 'قوي';

  @override
  String get auto => 'السيارة';

  @override
  String get disableBottomBarAutoHide => 'إلغاء التخفيف السريع السريع';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'الحفاظ على شريط الملاحة مرئيًا أثناء التمرير.';

  @override
  String get glass => 'الزجاج';

  @override
  String get glassStyle => 'نمط الزجاج';

  @override
  String get glassStrength => 'قوة الزجاج';

  @override
  String get glassColor => 'زجاج اللون';

  @override
  String get glassBlur => 'زجاجة زرقاء';

  @override
  String get glassOpacity => 'زجاجة اللامبالاة';

  @override
  String get shapeAndPosition => 'الشكل والموقف';

  @override
  String get roundEnds => 'الجولة النهائية';

  @override
  String get glassHeight => 'ارتفاع الزجاج';

  @override
  String get glassWidth => 'زجاجة عرض';

  @override
  String get barPosition => 'موقع البار';

  @override
  String get resetToDefaults => 'عودة إلى الافتراضات';

  @override
  String get iconChoicesUnavailable => 'أيقونة الخيارات غير متوفرة';

  @override
  String get nuviaIcon => 'أيقونة Nuvia';

  @override
  String get iconChangeFailed => 'تغيير الأيقونات فشل';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'قد يستغرق إطلاقك لحظة لتحديث.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'لا يمكن تغيير أيقونة الإطلاق. حاول مرة أخرى.';

  @override
  String get appIconOnYourHomeScreen => 'أيقونة التطبيق على الشاشة الرئيسية';

  @override
  String get searchFilesAndFolders => 'ملفات البحث والمجلدات';

  @override
  String get newest => 'أحدث';

  @override
  String get oldest => 'أقدم';

  @override
  String get name => 'الاسم';

  @override
  String get size => 'حجم';

  @override
  String get availableWhenSortingByDate => 'متوفر عند تصنيف حسب التاريخ.';

  @override
  String get deviceStorage => 'مساحة تخزين الجهاز';

  @override
  String get retryStorageOverview => 'إعادة التخزين نظرة عامة';

  @override
  String get readingInternalStorage => 'قراءة التخزين الداخلي ...';

  @override
  String get freeUpSpace => 'مجانا الفضاء';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'التخزين غير متوفر تحقق من الوصول إلى وسائل الإعلام ومحاولة مرة أخرى.';

  @override
  String get compareOriginalFiles => 'مقارنة الملفات الأصلية.';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia يقرأ بايتات الأصلية، بما في ذلك الموقع المدمج عند الحاضر، للتحقق من المباريات الدقيقة. كل شيء على هذا الجهاز.';

  @override
  String get scanFiles => 'فحص الملفات';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'يتطلب الوصول إلى الملف الأصلي للمقارنة الدقيقة.';

  @override
  String get scanCancelled => 'تم إلغاء الفحص';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'لا يمكن مقارنة هذه الملفات. تحقق من الوصول إلى وسائل الإعلام ومحاولة مرة أخرى.';

  @override
  String get clearRemovableCache => 'التخزين الخفيف القابل لإزالة؟';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'تم إزالة الملفات المؤقتة وتفكيك التخزين الخفيف. يتم الاحتفاظ بالوسائل الإعلامية والنسخ الاحتياطي والترحيب والبيانات الرائعة.';

  @override
  String get clearCache => 'التخزين الواضح';

  @override
  String get couldNotClearTheCache => 'لا أستطيع أن أطهر الكاش.';

  @override
  String get keepOriginal => 'الحفاظ على الأصلي';

  @override
  String get selectUpTo2000ItemsAtA => 'اختر ما يصل إلى 2000 عنصر في وقت واحد.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'لا أستطيع اختيار إعادة التدوير. حاول مرة أخرى.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'هذا البند غير متوفر. قد تنتهي أو تغيرت.';

  @override
  String get expiryUnavailable => 'انتهاء الصلاحية غير متوفر';

  @override
  String get expiringToday => 'انتهاء اليوم';

  @override
  String get cancelSelection => 'إلغاء الاختيار';

  @override
  String get manageRecycleBin => 'إعادة التدوير بن';

  @override
  String get selectItems => 'اختيار العناصر';

  @override
  String get emptyRecycleBin => 'إعادة التدوير الفارغ';

  @override
  String get recycleBinUnavailable => 'إعادة التدوير غير متوفر';

  @override
  String get recycleBinRequiresAndroid11 => 'إعادة التدوير بن يتطلب Android 11';

  @override
  String get nothingToRestore => 'لا شيء لاستعادة';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'يمكن استعادة الصور والفيديوهات التي تم نقلها هنا قبل انتهاء الصلاحية.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'لا يمكن لهذا الجهاز عرض سلة محذوفات Android في Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'عرض الوسائط Android يجعل متاحة على Nuvia. Android إدارات انتهاء الصلاحية.';

  @override
  String get loadMore => 'تحميل المزيد';

  @override
  String get largeFiles => 'ملفات كبيرة';

  @override
  String get refresh => 'التجديد';

  @override
  String get largePhotosAndVideos => 'صور ومقاطع الفيديو الكبيرة';

  @override
  String get reviewFilesOf10MiBOrMore => 'ملفات مراجعة 10 ميغابايت أو أكثر';

  @override
  String get compareOriginalFilesOnDemand => 'مقارنة الملفات الأصلية حسب الطلب';

  @override
  String get reviewMediaHeldByAndroid =>
      'إحصائيات وسائل الإعلام المحافظة على Android';

  @override
  String get clearApplicationCache => 'التخزين التطبيقي الواضح';

  @override
  String get checkingRemovableCache => 'التحقق من التخزين القابل لإزالة ...';

  @override
  String get exactMatches => 'مباريات دقيقة';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'مقارنة الصور والفيديوهات العامة المتاحة. يتم الاحتفاظ دائمًا بأحد الأصليين لكل مجموعة.';

  @override
  String get findDuplicates => 'العثور على المضاعفات';

  @override
  String get cancelScan => 'إلغاء الفحص';

  @override
  String get noExactDuplicatesFound => 'لم يتم العثور على مضاعفات دقيقة';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'عرض 256 نسخة تحقق من هذه، ثم فحص مرة أخرى.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'إعادة التدوير بن يتطلب Android 11 أو أحدث.';

  @override
  String get reclaimableAfterPermanentRemoval => 'استئناف بعد إزالة دائمة.';

  @override
  String get largestFilesFirst => 'أكبر الملفات أولاً';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'اختر العناصر للانتقال إلى نقطة إعادة التدوير.';

  @override
  String get noAccessibleFilesHere => 'لا توجد ملفات متاحة هنا';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'هذا الإجراء يدعم ما يصل إلى $countString العناصر. اختر مجموعة أصغر.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'ورقة مشاركة مفتوحة لـ $countString العناصر';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString نقلت إلى إعادة التدوير بن';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString تم حذفها بشكل دائم';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString غير متوفر';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString لا يمكن إكمالها أو التحقق منها';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString تم إضافته إلى المفضلة.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString تم إزالتها من المفضلة';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString غير متوفر.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'اختار... $countString تم العثور عليه';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name، المفضلة';
  }

  @override
  String jumpToYear(String year) {
    return 'قفز إلى $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'متبقٍ $countString يوم',
      many: 'متبقٍ $countString يومًا',
      few: 'متبقٍ $countString أيام',
      two: 'متبقٍ يومان',
      one: 'متبقٍ يوم واحد',
      zero: 'متبقٍ $countString أيام',
    );
    return '$_temp0';
  }

  @override
  String mediaExpiryLabel(String name, String expiry) {
    return '$name، $expiry';
  }

  @override
  String scanMediaProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString إدخالات وسائل الإعلام تم فحصها';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString المرشحين لم يتم قراءة.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'المباراة $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'حالة الإطلاق: $status';
  }

  @override
  String get launchComplete => 'كاملة';

  @override
  String get launchRecording => 'تسجيل';

  @override
  String get launchIncomplete => 'غير كاملة';

  @override
  String get launchInterrupted => 'انقطاع';

  @override
  String get launchLegacy => 'التقرير السابق';

  @override
  String resetActiveFilters(int count) {
    return 'مرشحات إعادة التثبيت ($count نشطة)';
  }

  @override
  String get internalStorage => 'التخزين الداخلي';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'قيّم التطبيق';

  @override
  String get playListingUnavailable => 'صفحة Nuvia غير متاحة.';

  @override
  String get proHeadline => '|معًا| نحو معرض أفضل.';

  @override
  String get proIntro =>
      'إذا كان Nuvia جزءًا من يومك، ساعدنا في الحفاظ على جماله وسرعته واحترامه لخصوصيتك.';

  @override
  String get proIndependent => 'ادعم التطوير المستقل';

  @override
  String get proIndependentBody => 'ساعد SimpleCraft على مواصلة تحسين Nuvia.';

  @override
  String get proAdFree => 'بلا إعلانات دائمًا';

  @override
  String get proAdFreeBody => 'استمتع بذكرياتك دون مقاطعة.';

  @override
  String get proPersonalization => 'تخصيص حصري';

  @override
  String get proPersonalizationBody => 'أيقونات وألوان تمييز خاصة بالداعمين.';

  @override
  String get proRecognition => 'شارة داعم Pro';

  @override
  String get proRecognitionBody => 'عربون تقدير صغير منّا.';

  @override
  String get proSupport => 'ادعم Nuvia';

  @override
  String get proUnavailable => 'الشراء غير متاح بعد.';

  @override
  String get proPurchaseInfo => 'شراء لمرة واحدة · بلا اشتراك';

  @override
  String get proRestore => 'استعادة المشتريات';

  @override
  String get proChecking => 'جارٍ التحقق من الشراء…';

  @override
  String get proCheckout => 'جارٍ فتح Google Play…';

  @override
  String get proPending => 'الدفع قيد الانتظار. تتاح المزايا بعد اكتماله.';

  @override
  String get proRestoring => 'جارٍ استعادة المشتريات…';

  @override
  String get proRestored => 'تمت استعادة الشراء.';

  @override
  String get proNoPurchase => 'لم يتم العثور على عملية شراء لـ Nuvia Pro.';

  @override
  String get proCanceled => 'تم إلغاء الشراء.';

  @override
  String get proFailed =>
      'خدمة الدفع عبر Google Play غير متاحة. حاول مرة أخرى لاحقًا.';

  @override
  String get proFinalizing => 'جارٍ إتمام الشراء…';

  @override
  String get proUnconfirmed => 'تعذّر على Google Play تأكيد الشراء.';

  @override
  String get proThanks => 'شكرًا لدعمك.';

  @override
  String get proThanksBody =>
      'بفضلك، نستطيع مواصلة صنع برامج جميلة تحترم خصوصيتك ونعتني بتفاصيلها.';

  @override
  String get proSignoff => 'مع خالص التقدير، SimpleCraft.';

  @override
  String get proRewardChampagne => 'شمبانيا';

  @override
  String get proRewardBronze => 'برونزي';

  @override
  String get proRewardRose => 'شمبانيا وردي';

  @override
  String get similarPhotos => 'صور متشابهة';

  @override
  String get similarReview => 'راجع كل صورة، فقد تختلف التفاصيل.';

  @override
  String get noSimilarPhotos => 'لم يتم العثور على صور متشابهة';

  @override
  String get filterLandscape => 'أفقي';

  @override
  String get filterPortrait => 'عمودي';

  @override
  String get filterWidth => 'العرض';

  @override
  String get filterHeight => 'الارتفاع';

  @override
  String get referencePhoto => 'الاحتفاظ للمقارنة';
}
