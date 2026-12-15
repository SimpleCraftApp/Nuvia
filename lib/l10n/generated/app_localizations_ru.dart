// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Russian (`ru`).
class AppLocalizationsRu extends AppLocalizations {
  AppLocalizationsRu([String locale = 'ru']) : super(locale);

  @override
  String get createDeviceAlbum => 'Создать альбом';

  @override
  String get renameDeviceAlbum => 'Переименовать альбом';

  @override
  String get deviceAlbumName => 'Название альбома';

  @override
  String get albumCreateLocation =>
      'Выберите родительскую папку в DCIM, Pictures или Movies.';

  @override
  String get albumRenameLocation =>
      'Выберите папку, в которой находится этот альбом.';

  @override
  String get deviceAlbumCreated => 'Альбом создан.';

  @override
  String get deviceAlbumRenamed => 'Альбом переименован.';

  @override
  String get deviceAlbumConflict => 'Это имя уже используется.';

  @override
  String get deviceAlbumFailed => 'Проверьте имя, папку и доступ к хранилищу.';

  @override
  String get moveToDeviceAlbum => 'Переместить в альбом';

  @override
  String get copyToDeviceAlbum => 'Копировать в альбом';

  @override
  String get searchDeviceAlbums => 'Поиск альбомов';

  @override
  String albumTransferProgress(int current, int total) {
    return 'Обработка $current из $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'Готово $done · Пропущено $skipped · Ошибки $failed · Без обработки $remaining · Не подтверждено $unknown';
  }

  @override
  String get language => 'Язык';

  @override
  String get systemDefault => 'Как в системе';

  @override
  String get appDisplayLanguage => 'Язык приложения';

  @override
  String get searchLanguages => 'Поиск языков';

  @override
  String get noMatchingLanguages => 'Языки не найдены';

  @override
  String get settings => 'Настройки';

  @override
  String get videoPlayback => 'Воспроизведение видео';

  @override
  String get privacySecurity => 'Конфиденциальность и безопасность';

  @override
  String get privateVault => 'Личный сейф';

  @override
  String get privateVaultSettings =>
      'Учетные данные хранилища, биометрия и защита экрана';

  @override
  String get appLock => 'Блокировка приложения';

  @override
  String get appLockSettings =>
      'Разблокировка, автоматическая блокировка и последние приложения';

  @override
  String get storageBackup => 'Хранилище и резервные копии';

  @override
  String get recycleBin => 'Корзина';

  @override
  String get reviewTrashedMedia => 'Обзор и восстановление разгромленных СМИ';

  @override
  String get duplicateFinder => 'Дублированный искатель';

  @override
  String get compareExactFiles => 'Сравнение файлов для точных совпадений';

  @override
  String get encryptedBackup => 'Копирование и восстановление личного сейфа';

  @override
  String get backupVaultMedia =>
      'Создавайте защищённые копии личных фото и видео.';

  @override
  String get galleryBackupRestore =>
      'Резервное копирование и восстановление галереи';

  @override
  String get backupGalleryMedia =>
      'Сохраняйте файлы галереи, избранное и поддерживаемые настройки.';

  @override
  String get preferences => 'Предпочтения';

  @override
  String get performanceDiagnostics => 'Диагностика эффективности';

  @override
  String get resetPreferences => 'Сброс предпочтений';

  @override
  String get restoreAppearanceDefaults =>
      'Восстановление внешнего вида и галереи по умолчанию';

  @override
  String get photos => 'Фото';

  @override
  String get albums => 'Альбомы';

  @override
  String get favorites => 'Избранное';

  @override
  String get mediaManagementAccess => 'Разрешение на управление медиафайлами';

  @override
  String get mediaManagementDescription =>
      'Разрешите Nuvia управлять фото и видео без повторных системных запросов. Nuvia по-прежнему запросит подтверждение перед удалением медиафайлов.';

  @override
  String get accessAllowed => 'допускается';

  @override
  String get accessNotAllowed => 'Не допускается';

  @override
  String get unavailable => 'Недоступный';

  @override
  String get accessRequiresAndroid12 => 'Требуется Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android настройки управления мультимедиа недоступны.';

  @override
  String get movingToBin => 'Переезд в Бин...';

  @override
  String get deleting => 'Удаление...';

  @override
  String get restoring => 'Восстановление...';

  @override
  String get movedToBin => 'Перемещено в корзину.';

  @override
  String get permanentlyDeleted => 'Удалено навсегда.';

  @override
  String get restored => 'Восстановлено.';

  @override
  String get noChangesMade => 'Никаких изменений.';

  @override
  String get trashFailed =>
      'Не удалось переместить выбранные предметы в корзину.';

  @override
  String get deleteFailed => 'Не удалось удалить выбранные элементы.';

  @override
  String get restoreFailed => 'Не удалось восстановить выбранные предметы.';

  @override
  String get confirmEmptyBin => 'Пустая корзина?';

  @override
  String get confirmDeletePermanently => 'Удалить навсегда?';

  @override
  String get confirmMoveToBin => 'Переместить в корзину?';

  @override
  String get deletePermanently => 'Удалить навсегда';

  @override
  String get moveToBin => 'В корзину';

  @override
  String get restore => 'Восстановить';

  @override
  String get cancel => 'Отмена';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Удалите доступные медиафайлы из корзины навсегда. За одно подтверждение можно удалить до $limitString элементов. Восстановить их нельзя.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Эти элементы будут удалены навсегда. Восстановить их из корзины не удастся.',
      many:
          'Эти элементы будут удалены навсегда. Восстановить их из корзины не удастся.',
      few:
          'Эти элементы будут удалены навсегда. Восстановить их из корзины не удастся.',
      one:
          'Этот элемент будет удалён навсегда. Восстановить его из корзины не удастся.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Эти элементы можно восстановить из корзины до истечения срока хранения.',
      many:
          'Эти элементы можно восстановить из корзины до истечения срока хранения.',
      few:
          'Эти элементы можно восстановить из корзины до истечения срока хранения.',
      one:
          'Этот элемент можно восстановить из корзины до истечения срока хранения.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Экспедиция $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString Избранный';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString фото',
      many: '$countString фото',
      few: '$countString фото',
      one: '$countString фото',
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
      other: '$countString видео',
      many: '$countString видео',
      few: '$countString видео',
      one: '$countString видео',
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
      other: '$countString элемента',
      many: '$countString элементов',
      few: '$countString элемента',
      one: '$countString элемент',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Цвет акцента';

  @override
  String get customColor => 'Пользовательский цвет';

  @override
  String get general => 'Основное';

  @override
  String get interfaceFont => 'Шрифт интерфейса';

  @override
  String get interfaceScale => 'Масштаб интерфейса';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Отрегулируйте размер элементов интерфейса.';

  @override
  String get navigationBar => 'Панель навигации';

  @override
  String get glassSizeAndPosition => 'Стекло, размер и положение';

  @override
  String get theme => 'Тема';

  @override
  String get galleryAppearance => 'Появление галереи';

  @override
  String get animations => 'Анимации';

  @override
  String get interfaceMotion => 'Интерфейс движения';

  @override
  String get hapticFeedback => 'Тактильный отклик';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Чувствуйте тонкие вибрации во время взаимодействия.';

  @override
  String get gallery => 'Галерея';

  @override
  String get photoGrid => 'Фоторепортаж';

  @override
  String get columnsPerRow => 'Колонны в ряд';

  @override
  String get albumGrid => 'Альбом: Grid';

  @override
  String get albumCoverSize => 'Размер обложки альбома';

  @override
  String get defaultTab => 'Закладка по умолчанию';

  @override
  String get opensOnLaunch => 'Открытие на старте';

  @override
  String get defaultSorting => 'сортировка по умолчанию';

  @override
  String get timelineGrouping => 'Группировка по временной линии';

  @override
  String get galleryLabels => 'Галерея этикеток';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'Файловые имена, значки и заголовки дат';

  @override
  String get moveToRecycleBin => 'Переместить в корзину';

  @override
  String get searchPhotos => 'Поиск фото';

  @override
  String get closeSearch => 'Близкий поиск';

  @override
  String get clearSearch => 'Четкий поиск';

  @override
  String get galleryOptions => 'Галерея Варианты';

  @override
  String get closeGalleryOptions => 'Закрытые галереи';

  @override
  String get sortBy => 'Сортировать по';

  @override
  String get sortDetails => 'Сортировать детали';

  @override
  String get groupBy => 'Группа';

  @override
  String get gridColumns => 'Сетчатые колонны';

  @override
  String get selectAll => 'Выберите все';

  @override
  String removeMedia(String items) {
    return 'Удалить $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Выбрано $countString элемента',
      many: 'Выбрано $countString элементов',
      few: 'Выбрано $countString элемента',
      one: 'Выбран $countString элемент',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size Доступно';
  }

  @override
  String storagePhotoSize(String size) {
    return 'Фотографии $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'Видео $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'Использовано $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return 'Занято $used из $total · доступно $available';
  }

  @override
  String cacheCleared(String size) {
    return 'Кэш очищен. $size освобожден на диске.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk на диске · $memory в памяти';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size в проверенных экземплярах';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString файла · по $size',
      many: '$countString файлов · по $size',
      few: '$countString файла · по $size',
      one: '$countString файл · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => 'Не удалось сохранить настройку.';

  @override
  String get playbackSpeed => 'Скорость воспроизведения';

  @override
  String get removeLocationOnShare => 'Удалить местоположение на Share';

  @override
  String get videoDefaults => 'Видео по умолчанию';

  @override
  String get unavailableTapToTryAgain =>
      'Недоступно. Нажмите, чтобы попробовать еще раз.';

  @override
  String get loading => 'Загрузка...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Делится JPEG копиями с удаленными метаданными. Другие форматы блокируются.';

  @override
  String get autoplayVideos => 'Автовоспроизведение видео';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Играть при открытии в публичной галерее';

  @override
  String get startMuted => 'Начало приглушено';

  @override
  String get openVideosWithSoundOff => 'Открытые видео со звуком';

  @override
  String get rememberPosition => 'Запомните позицию';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Воспроизведите последние публичные видео, где вы остановились';

  @override
  String get cropToFill => 'Растение для заполнения';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Заполните экран вместо установки всей рамы';

  @override
  String get repeatVideos => 'Повторять видео';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Повторите текущее видео, когда оно закончится';

  @override
  String feedbackInstructions(String address) {
    return 'Откройте приложение электронной почты и напишите $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Версия $version · Постройка $build';
  }

  @override
  String get sendFeedback => 'Отправить обратную связь';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'Электронная почта недоступна на этом устройстве.';

  @override
  String get close => 'Закрыть';

  @override
  String get madeWithBySimpleCraft => 'Сделано с ❤️ командой SimpleCraft.';

  @override
  String get aboutNuvia => 'О Nuvia';

  @override
  String get nuviaLogo => 'Логотип Nuvia';

  @override
  String get openSourceLicenses => 'Лицензии Open Source';

  @override
  String get cancelOperation => 'Отмена операции';

  @override
  String get clearSelection => 'Ясный выбор';

  @override
  String get shareSelected => 'Акция выбрана';

  @override
  String get removeSelectedMedia => 'Удалить выбранные медиа';

  @override
  String get organizeSelection => 'Организовать отбор';

  @override
  String get selectionActions => 'Меры по отбору';

  @override
  String get loadingGallery => 'Загрузочная галерея';

  @override
  String get loadingYourGallery => 'Загрузить свою галерею';

  @override
  String get galleryIsUnavailable => 'Галерея недоступна';

  @override
  String get tryCheckingMediaAccessAgain => 'Проверить доступ к СМИ еще раз.';

  @override
  String get retry => 'ретрит';

  @override
  String get allowAccessToYourMedia => 'Разрешить доступ к вашим медиа';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia показывает фотографии и видео, которые вы разрешаете на этом устройстве.';

  @override
  String get openSettings => 'Открыть настройки';

  @override
  String get allowAccess => 'Разрешить доступ';

  @override
  String get limitedLibraryAccess => 'Ограниченный доступ к библиотеке';

  @override
  String get manageAccess => 'Управление доступом';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Закончите или отмените действие Android.';

  @override
  String get couldNotCancelThisAction => 'Не смог отменить это действие.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Выберите конечную точку в текущем окне прокрутки.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'Никакие доступные предметы не соответствуют этому выбору.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'Не удалось завершить выбор СМИ. Попробуй еще раз.';

  @override
  String get mediaManagementIsUnavailable => 'Управление СМИ недоступно.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Восстановите эти предметы до истечения срока их действия.';

  @override
  String get requiresAndroid11OrLater =>
      'Требуется Android 11 или более поздней версии.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'После удаления навсегда восстановление невозможно.';

  @override
  String get sharing => 'Делиться...';

  @override
  String get noChangesMade2 => 'Никаких изменений';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Ничего общего. Только поддерживаемые JPEG фотографии могут быть переданы без местоположения. Проверьте доступ и доступное пространство';

  @override
  String get noMediaWasChanged => 'СМИ не менялись.';

  @override
  String get couldnTShareTheSelectedItems =>
      'Мы не можем поделиться выбранными предметами.';

  @override
  String get chooseUpTo2000ItemsAtA =>
      'Выберите до 2000 предметов одновременно.';

  @override
  String get favoritesAreUpToDate => 'Фавориты в курсе.';

  @override
  String get couldNotUpdateFavorites => 'Обновить фаворитов не удалось.';

  @override
  String get copyToPrivateVault => 'Копировать в личный сейф';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Создавайте проверенные зашифрованные копии. Оригиналы остаются в вашей галерее.';

  @override
  String get moveToPrivateVault => 'Переместить в личный сейф';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Проверяйте зашифрованные копии, а затем удаляйте оригиналы из галереи с согласия Android.';

  @override
  String get addToFavorites => 'Добавить в избранное';

  @override
  String get removeFromFavorites => 'Удалить из любимых';

  @override
  String get selectAllMatchingItems => 'Выберите все соответствующие элементы';

  @override
  String get selectRangeInThisWindow => 'Выберите диапазон в этом окне';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android доступ к оригиналу был запрещен. Оригиналы были сохранены.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'Частный сейф открыть не удалось. Попробуй еще раз.';

  @override
  String get selecting => 'Выбрать...';

  @override
  String get tapTheLastItemInTheRange => 'Нажмите последний пункт в диапазоне';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'Этот месяц находится за пределами загруженного графика.';

  @override
  String get thisItemIsNoLongerAvailable => 'Этот пункт больше не доступен.';

  @override
  String get couldNotLoadMedia => 'Невозможно загрузить медиа';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Попробуйте обновить свою библиотеку.';

  @override
  String get noFavoritesYet => 'Любимых пока нет';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Нажмите на сердце у медиа-зрителя, чтобы добавить фаворита.';

  @override
  String get noMatchingMedia => 'Подходящие медиафайлы не найдены';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Попробуйте другой поиск или измените фильтры.';

  @override
  String get noPhotosOrVideosYet => 'Фото и видео пока нет';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'Средства массовой информации, к которым вы можете получить доступ, появятся здесь автоматически.';

  @override
  String get selectDateGroup => 'Выберите дату группы';

  @override
  String get retryLoadingMedia => 'Средства повторной загрузки';

  @override
  String get video => 'Видео';

  @override
  String get photo => 'Фото';

  @override
  String get fastScroll => 'Быстрая прокрутка';

  @override
  String get jumpToDate => 'Прыгнуть на сегодняшний день';

  @override
  String get jumpToLoadedDates => 'Перейти к загруженным датам';

  @override
  String get dateTakenNewestFirst => 'Дата взята · Новейшая первая';

  @override
  String get dateTakenOldestFirst => 'Дата взята · Самый старый первый';

  @override
  String get dateAddedNewestFirst => 'Дата добавлена · Новейшая первая';

  @override
  String get dateAddedOldestFirst => 'Дата добавлена · Самый старый первый';

  @override
  String get filenameAToZ => 'Файловое имя: A to Z';

  @override
  String get filenameZToA => 'Файловое имя: Z to A';

  @override
  String get fileSizeLargestFirst => 'Размер файла · Самый большой первый';

  @override
  String get fileSizeSmallestFirst => 'Размер файла: самый маленький первый';

  @override
  String get none => 'Никто';

  @override
  String get day => 'День';

  @override
  String get month => 'месяц';

  @override
  String get year => 'Год';

  @override
  String get unknownDate => 'Неизвестная дата';

  @override
  String get today => 'Сегодня';

  @override
  String get yesterday => 'Вчера';

  @override
  String get allMedia => 'Все медиафайлы';

  @override
  String get videos => 'Видео';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'Не удалось подготовить следующий пусковой замер.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'Требуется тестовая сборка в режиме профилирования.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Измерения Android отсутствуют.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'Измерение. Вернитесь в галерею, чтобы захватить сеанс прокрутки.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Начните сеанс, просмотрите галерею, затем вернитесь сюда, чтобы остановиться и скопировать отчет.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'Отчеты содержат время, память и количество запросов.';

  @override
  String get stop => 'Стоп!';

  @override
  String get start => 'Начинать';

  @override
  String get reset => 'Сброс';

  @override
  String get done => 'Готово';

  @override
  String get performanceReportCopied => 'Отчет о результатах скопирован';

  @override
  String get copyReport => 'Отчет о копировании';

  @override
  String get nextLaunchArmed => 'Следующий запуск вооруженный';

  @override
  String get recordNextLaunch => 'Запись следующего запуска';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Дождитесь «Следующего запуска вооруженным». Для холодного запуска откройте Android Настройки → Приложения → Nuvia → Силовая остановка, затем снова откройте Nuvia от иконки пусковой установки. Храните данные приложения.';

  @override
  String get launchReportCopied => 'Запуск скопирован';

  @override
  String get copyLaunchReport => 'Копия отчета о запуске';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Рамочные бюджетные оценки и дедлайны окна Android отделены от обновления дисплея и представлены FPS.';

  @override
  String get yourGallery => 'Ваша галерея';

  @override
  String get recentPhotos => 'Последние фото';

  @override
  String get tuesday18August => 'Вторник, 18 августа';

  @override
  String get followSystem => 'Система контроля';

  @override
  String get light => 'Свет';

  @override
  String get dark => 'темный';

  @override
  String get amoledBlack => 'AMOLED Черный';

  @override
  String get fullAnimations => 'Полная анимация';

  @override
  String get reducedMotion => 'Уменьшенное движение';

  @override
  String get minimalAnimations => 'Минимальная анимация';

  @override
  String get lastUsedTab => 'Последняя использованная вкладка';

  @override
  String get obsidian => 'обыкновенный';

  @override
  String get azure => 'Лазурный';

  @override
  String get orchid => 'Орхидея';

  @override
  String get copper => 'медь';

  @override
  String get rose => 'Роза';

  @override
  String get wallpaper => 'обои';

  @override
  String get selected => 'выбранный';

  @override
  String get wallpaperAccent => 'Акцент на обоях';

  @override
  String get apply => 'Применять';

  @override
  String get hexColor => 'Шестицветный';

  @override
  String get sixDigitsFrom09AndAF => 'Шесть цифр от 0-9 и A-F';

  @override
  String get comfortable => 'уютный';

  @override
  String get compact => 'компактный';

  @override
  String get groupPhotosByDate => 'Групповые фотографии по дате';

  @override
  String get appliesWhenSortedByDate => 'Применяется при сортировке по дате';

  @override
  String get filenames => 'Файловые имена';

  @override
  String get videoDuration => 'Продолжительность видео';

  @override
  String get animatedMediaBadges => 'Анимированные значки СМИ';

  @override
  String get dateHeadings => 'Заголовки с датами';

  @override
  String get resetGalleryPreferences => 'Перезагрузить предпочтения галереи?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Восстановите настройки внешнего вида по умолчанию, языка, запуска и галереи. Ваши носители, фавориты, хранилище, резервные копии и настройки безопасности сохранены.';

  @override
  String get preferencesCouldNotBeReset =>
      'Предпочтения не могут быть сброшены.';

  @override
  String get preferenceStorageIsUnavailable =>
      'Предпочтительное хранилище недоступно.';

  @override
  String get all => 'Все';

  @override
  String get favoritesOnly => 'Только фавориты';

  @override
  String get dateRange => 'Диапазон дат';

  @override
  String get clearDateRange => 'Ясный диапазон дат';

  @override
  String get folder => 'папка';

  @override
  String get folderSelected => 'Отобранная папка';

  @override
  String get clearFolder => 'Чистая папка';

  @override
  String get chooseFolder => 'Выберите папку';

  @override
  String get retryLoadingFolders => 'Загрузка папок Retry';

  @override
  String get noAccessibleFolders => 'Нет доступных папок';

  @override
  String get private => 'частный';

  @override
  String get couldNotLoadAlbums => 'Не удалось загрузить альбомы';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'Попробуйте еще раз обновить свои альбомы.';

  @override
  String get noAlbumsYet => 'Альбомов пока нет';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Альбомы устройств появятся здесь автоматически.';

  @override
  String get deviceAlbums => 'Альбомы Device';

  @override
  String get about => 'О нас';

  @override
  String get writeToSimpleCraft => 'Написать в SimpleCraft';

  @override
  String get privacyPolicy => 'Политика конфиденциальности';

  @override
  String get privacyPolicyLaunchFailed =>
      'Не удалось открыть политику конфиденциальности. Попробуйте открыть адрес в браузере.';

  @override
  String get versionAndLicenses => 'Версия и лицензии';

  @override
  String get tinted => 'подкрашенный';

  @override
  String get frostedGlass => 'Замороженное стекло';

  @override
  String get soft => 'мягкий';

  @override
  String get balanced => 'сбалансированный';

  @override
  String get strong => 'сильный';

  @override
  String get auto => 'Автомат';

  @override
  String get disableBottomBarAutoHide =>
      'Отключите нижнюю панель авто спрячьте';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Держите навигационную панель видимой во время прокрутки.';

  @override
  String get glass => 'Стекло';

  @override
  String get glassStyle => 'Стеклянный стиль';

  @override
  String get glassStrength => 'Сила стекла';

  @override
  String get glassColor => 'Цвет стекла';

  @override
  String get glassBlur => 'Стекло размыто';

  @override
  String get glassOpacity => 'непрозрачность стекла';

  @override
  String get shapeAndPosition => 'Форма и положение';

  @override
  String get roundEnds => 'Заканчивается раунд';

  @override
  String get glassHeight => 'Высота стекла';

  @override
  String get glassWidth => 'Ширина стекла';

  @override
  String get barPosition => 'Позиция бара';

  @override
  String get resetToDefaults => 'Перезагрузка до дефолтов';

  @override
  String get iconChoicesUnavailable => 'Выбор иконок недоступен';

  @override
  String get nuviaIcon => 'Значок Nuvia';

  @override
  String get iconChangeFailed => 'Смена иконы провалилась';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'Ваша пусковая установка может занять некоторое время для обновления.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'Не удалось изменить иконку пусковой установки. Попробуй еще раз.';

  @override
  String get appIconOnYourHomeScreen =>
      'Иконка приложения на вашем домашнем экране';

  @override
  String get searchFilesAndFolders => 'Поиск файлов и папок';

  @override
  String get newest => 'новейший';

  @override
  String get oldest => 'старейший';

  @override
  String get name => 'Имя';

  @override
  String get size => 'Размер';

  @override
  String get availableWhenSortingByDate => 'Доступен при сортировке по дате.';

  @override
  String get deviceStorage => 'Память устройства';

  @override
  String get retryStorageOverview => 'Обзор систем хранения данных';

  @override
  String get readingInternalStorage => 'Чтение внутреннего хранилища...';

  @override
  String get freeUpSpace => 'Свободное пространство';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'Хранение отсутствует. Проверьте доступ к СМИ и попробуйте еще раз.';

  @override
  String get compareOriginalFiles => 'Сравнение оригинальных файлов?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia считывает исходные байты, включая встраиваемое местоположение, для проверки точных совпадений. Все остается на этом устройстве.';

  @override
  String get scanFiles => 'Сканирование файлов';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'Для точного сравнения требуется доступ к исходному файлу.';

  @override
  String get scanCancelled => 'Сканирование отменено.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'Сравнить эти файлы не удалось. Проверьте доступ к СМИ и попробуйте еще раз.';

  @override
  String get clearRemovableCache => 'Чистый съемный тайник?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Прочищает просроченные временные файлы и декодированный миниатюрный кэш. Средства массовой информации, резервные копии, предпочтения и данные хранилища сохраняются.';

  @override
  String get clearCache => 'Чистый кэш';

  @override
  String get couldNotClearTheCache => 'Не удалось очистить кэш.';

  @override
  String get keepOriginal => 'Держите оригинал';

  @override
  String get selectUpTo2000ItemsAtA =>
      'Выберите до 2000 предметов одновременно.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'Не удалось выбрать корзину. Попробуй еще раз.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'Этот пункт недоступен. Возможно, он истек или изменился.';

  @override
  String get expiryUnavailable => 'Срок действия недоступен';

  @override
  String get expiringToday => 'Сегодня истекает срок';

  @override
  String get cancelSelection => 'Отменить выбор';

  @override
  String get manageRecycleBin => 'Управляйте корзиной';

  @override
  String get selectItems => 'Выберите элементы';

  @override
  String get emptyRecycleBin => 'Очистить корзину';

  @override
  String get recycleBinUnavailable => 'Bin недоступен';

  @override
  String get recycleBinRequiresAndroid11 => 'Требуется Android 11';

  @override
  String get nothingToRestore => 'Нечего восстанавливать';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Фотографии и видеозаписи, размещенные здесь, могут быть восстановлены до истечения срока их действия.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'Это устройство не может показать корзину Android в Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Показ СМИ Android сделан доступным для Nuvia. Android управляет истечением срока действия.';

  @override
  String get loadMore => 'Загружать больше';

  @override
  String get largeFiles => 'Большие файлы';

  @override
  String get refresh => 'освежить';

  @override
  String get largePhotosAndVideos => 'Большие фото и видео';

  @override
  String get reviewFilesOf10MiBOrMore => 'Файлы обзора 10 МБ или более';

  @override
  String get compareOriginalFilesOnDemand =>
      'Сравнение оригинальных файлов по запросу';

  @override
  String get reviewMediaHeldByAndroid =>
      'Средства массовой информации, проведенные Android';

  @override
  String get clearApplicationCache => 'Четкий кэш приложения';

  @override
  String get checkingRemovableCache => 'Проверка съемного кэша...';

  @override
  String get exactMatches => 'Точные матчи';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Сравните общедоступные фотографии и видео. Оригинал на группу всегда сохраняется.';

  @override
  String get findDuplicates => 'Найти дубликаты';

  @override
  String get cancelScan => 'Отменить сканирование';

  @override
  String get noExactDuplicatesFound => 'Точные дубликаты не найдены';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Показать 256 копий. Просмотрите их, а затем сканируйте снова.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'Рециркульная корзина требует Android 11 или более поздней версии.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Возврат после постоянного удаления.';

  @override
  String get largestFilesFirst => 'Самые большие файлы сначала';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Выберите элементы для перехода в корзину.';

  @override
  String get noAccessibleFilesHere => 'Доступных файлов здесь нет';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Это действие поддерживает до $countString пунктов. Выберите меньший набор.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Акционерный лист открыт для $countString позиций';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString перешел в корзину';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString навсегда удален';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString Недоступно';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString не может быть завершена или проверена';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Добавлено в избранное: $countString.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString Избранные из Фаворитов.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString недоступен.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Выбор... $countString найден';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, любимый';
  }

  @override
  String jumpToYear(String year) {
    return 'Перейти к $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Осталось $countString дня',
      many: 'Осталось $countString дней',
      few: 'Осталось $countString дня',
      one: 'Остался $countString день',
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

    return '$countString Проверка данных СМИ';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Не удалось прочитать: $countString.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Группа $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'Статус запуска: $status';
  }

  @override
  String get launchComplete => 'Полностью';

  @override
  String get launchRecording => 'Запись';

  @override
  String get launchIncomplete => 'неполный';

  @override
  String get launchInterrupted => 'Прерванный';

  @override
  String get launchLegacy => 'Ранее доклад';

  @override
  String resetActiveFilters(int count) {
    return 'Сброс фильтров ($count активных)';
  }

  @override
  String get internalStorage => 'Внутреннее хранение';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume — $countString';
  }

  @override
  String get rateUs => 'Оцените приложение';

  @override
  String get playListingUnavailable => 'Страница Nuvia недоступна.';

  @override
  String get proHeadline => '|Вместе| сделаем галерею лучше.';

  @override
  String get proIntro =>
      'Если Nuvia стала частью вашего дня, помогите нам сохранить её красивой, быстрой и приватной.';

  @override
  String get proIndependent => 'Поддержите независимую разработку';

  @override
  String get proIndependentBody => 'Помогите SimpleCraft улучшать Nuvia.';

  @override
  String get proAdFree => 'Всегда без рекламы';

  @override
  String get proAdFreeBody => 'Просматривайте свои воспоминания без перерывов.';

  @override
  String get proPersonalization => 'Эксклюзивное оформление';

  @override
  String get proPersonalizationBody =>
      'Особые значки и акцентные цвета для тех, кто нас поддерживает.';

  @override
  String get proRecognition => 'Значок поддержки Pro';

  @override
  String get proRecognitionBody => 'Небольшой знак нашей благодарности.';

  @override
  String get proSupport => 'Поддержать Nuvia';

  @override
  String get proUnavailable => 'Покупки пока недоступны.';

  @override
  String get proPurchaseInfo => 'Разовая покупка · Без подписки';

  @override
  String get proRestore => 'Восстановить покупки';

  @override
  String get proChecking => 'Проверяем покупку…';

  @override
  String get proCheckout => 'Открываем Google Play…';

  @override
  String get proPending =>
      'Ожидаем оплату. Преимущества станут доступны после оплаты.';

  @override
  String get proRestoring => 'Восстанавливаем покупки…';

  @override
  String get proRestored => 'Покупка восстановлена.';

  @override
  String get proNoPurchase => 'Покупка Nuvia Pro не найдена.';

  @override
  String get proCanceled => 'Покупка отменена.';

  @override
  String get proFailed => 'Платежи Google Play недоступны. Попробуйте позже.';

  @override
  String get proFinalizing => 'Завершаем покупку…';

  @override
  String get proUnconfirmed => 'Google Play не удалось подтвердить покупку.';

  @override
  String get proThanks => 'Спасибо за вашу поддержку.';

  @override
  String get proThanksBody =>
      'Вы помогаете нам создавать красивые и продуманные приложения, которые берегут вашу приватность.';

  @override
  String get proSignoff => 'С благодарностью, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Шампань';

  @override
  String get proRewardBronze => 'Бронза';

  @override
  String get proRewardRose => 'Розовое шампанское';

  @override
  String get similarPhotos => 'Похожие фото';

  @override
  String get similarReview => 'Проверьте каждое фото. Снимки могут отличаться.';

  @override
  String get noSimilarPhotos => 'Похожие фото не найдены';

  @override
  String get filterLandscape => 'Альбомная';

  @override
  String get filterPortrait => 'Книжная';

  @override
  String get filterWidth => 'Ширина';

  @override
  String get filterHeight => 'Высота';

  @override
  String get referencePhoto => 'Оставить для сравнения';
}
