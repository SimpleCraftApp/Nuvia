// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Korean (`ko`).
class AppLocalizationsKo extends AppLocalizations {
  AppLocalizationsKo([String locale = 'ko']) : super(locale);

  @override
  String get createDeviceAlbum => '앨범 만들기';

  @override
  String get renameDeviceAlbum => '앨범 이름 바꾸기';

  @override
  String get deviceAlbumName => '앨범 이름';

  @override
  String get albumCreateLocation => 'DCIM, Pictures 또는 Movies 안의 상위 폴더를 선택하세요.';

  @override
  String get albumRenameLocation => '이 앨범이 들어 있는 상위 폴더를 선택하세요.';

  @override
  String get deviceAlbumCreated => '앨범을 만들었습니다.';

  @override
  String get deviceAlbumRenamed => '앨범 이름을 바꿨습니다.';

  @override
  String get deviceAlbumConflict => '같은 이름이 이미 있습니다.';

  @override
  String get deviceAlbumFailed => '이름, 폴더, 저장공간 액세스를 확인하세요.';

  @override
  String get moveToDeviceAlbum => '앨범으로 이동';

  @override
  String get copyToDeviceAlbum => '앨범에 복사';

  @override
  String get searchDeviceAlbums => '앨범 검색';

  @override
  String albumTransferProgress(int current, int total) {
    return '$total개 중 $current번째 처리 중';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return '완료 $done개 · 건너뜀 $skipped개 · 실패 $failed개 · 미처리 $remaining개 · 확인 불가 $unknown개';
  }

  @override
  String get language => '언어';

  @override
  String get systemDefault => '시스템 기본값';

  @override
  String get appDisplayLanguage => '앱 표시 언어';

  @override
  String get searchLanguages => '언어 검색';

  @override
  String get noMatchingLanguages => '일치하는 언어가 없습니다';

  @override
  String get settings => '설정';

  @override
  String get videoPlayback => '비디오 플레이백';

  @override
  String get privacySecurity => '개인정보 보호 및 보안';

  @override
  String get privateVault => '개인 보관함';

  @override
  String get privateVaultSettings => 'Vault 인증, 생화학 및 스크린 보호';

  @override
  String get appLock => '앱 잠금';

  @override
  String get appLockSettings => '잠금 해제, 자동 잠금 및 최근 앱';

  @override
  String get storageBackup => '스토리지 & 백업';

  @override
  String get recycleBin => '휴지통';

  @override
  String get reviewTrashedMedia => '검토 및 낭비 된 미디어 복구';

  @override
  String get duplicateFinder => '듀플링 찾기';

  @override
  String get compareExactFiles => '정확한 경기에 대한 파일 비교';

  @override
  String get encryptedBackup => '개인 보관함 백업 및 복원';

  @override
  String get backupVaultMedia => '개인 사진과 동영상을 안전하게 백업합니다.';

  @override
  String get galleryBackupRestore => '갤러리 백업 및 복원';

  @override
  String get backupGalleryMedia => '갤러리 미디어, 즐겨찾기 및 지원되는 설정을 백업합니다.';

  @override
  String get preferences => '우선순위';

  @override
  String get performanceDiagnostics => '성과 진단';

  @override
  String get resetPreferences => '재설정 옵션';

  @override
  String get restoreAppearanceDefaults => '갤러리 장애물 및 외관 복구';

  @override
  String get photos => '사진';

  @override
  String get albums => '앨범';

  @override
  String get favorites => '즐겨찾기';

  @override
  String get mediaManagementAccess => '미디어 관리 권한';

  @override
  String get mediaManagementDescription =>
      '시스템의 반복 확인 없이 Nuvia가 사진과 동영상을 관리하도록 허용합니다. 미디어를 삭제하기 전에는 Nuvia가 계속해서 확인을 요청합니다.';

  @override
  String get accessAllowed => '허용된';

  @override
  String get accessNotAllowed => '허용되지 않음';

  @override
  String get unavailable => '불가능성';

  @override
  String get accessRequiresAndroid12 => '요구 사항 Android 12';

  @override
  String get mediaManagementUnavailable => 'Android 미디어 관리 설정을 사용할 수 없습니다.';

  @override
  String get movingToBin => '벤에 가서...';

  @override
  String get deleting => '삭제...';

  @override
  String get restoring => '복원...';

  @override
  String get movedToBin => '재활용으로 이동합니다.';

  @override
  String get permanentlyDeleted => '영구적으로 삭제됩니다.';

  @override
  String get restored => '복원한 것';

  @override
  String get noChangesMade => '변경되지 않았다.';

  @override
  String get trashFailed => '선택한 항목을 바닥으로 옮길 수 없었습니다.';

  @override
  String get deleteFailed => '선택한 항목을 삭제할 수 없습니다.';

  @override
  String get restoreFailed => '선택한 항목을 복구할 수 없었습니다.';

  @override
  String get confirmEmptyBin => '빈 재활용 빈?';

  @override
  String get confirmDeletePermanently => '영구 삭제할까요?';

  @override
  String get confirmMoveToBin => '휴지통으로 이동할까요?';

  @override
  String get deletePermanently => '영구 삭제';

  @override
  String get moveToBin => '휴지통으로 이동';

  @override
  String get restore => '복원';

  @override
  String get cancel => '취소';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return '영구적으로 확인 당 $limitString 항목까지 액세스 가능한 낭비 미디어를 삭제합니다. 이 물건은 복원할 수 없습니다.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '이 항목들은 영구 삭제되며 휴지통에서 복원할 수 없습니다.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '보관 기간이 끝나기 전에 휴지통에서 이 항목들을 복원할 수 있습니다.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return '사라진 $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 선택';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '사진 $countString장',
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
      other: '동영상 $countString개',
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
      other: '항목 $countString개',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => '강조 색상';

  @override
  String get customColor => '사용자 지정 색상';

  @override
  String get general => '일반';

  @override
  String get interfaceFont => '인터페이스 글꼴';

  @override
  String get interfaceScale => '인터페이스 배율';

  @override
  String get adjustTheSizeOfInterfaceElements => '인터페이스 요소의 크기를 조정합니다.';

  @override
  String get navigationBar => '탐색 모음';

  @override
  String get glassSizeAndPosition => '유리 효과, 크기 및 위치';

  @override
  String get theme => '테마';

  @override
  String get galleryAppearance => '갤러리 모양';

  @override
  String get animations => '애니메이션';

  @override
  String get interfaceMotion => '인터페이스 동작';

  @override
  String get hapticFeedback => '햅틱 피드백';

  @override
  String get feelSubtleVibrationsDuringInteractions => '조작할 때 가볍게 진동합니다.';

  @override
  String get gallery => '갤러리';

  @override
  String get photoGrid => '사진 그리드';

  @override
  String get columnsPerRow => '롤러에 따라 롤러';

  @override
  String get albumGrid => '앨범 그리드';

  @override
  String get albumCoverSize => '앨범 커버 크기';

  @override
  String get defaultTab => '기본 탭';

  @override
  String get opensOnLaunch => '출발에 오픈';

  @override
  String get defaultSorting => '가상 분류';

  @override
  String get timelineGrouping => '타이밍 그룹화';

  @override
  String get galleryLabels => '갤러리 라벨';

  @override
  String get filenamesBadgesAndDateHeadings => '파일 이름, 표지판 및 날짜 주소';

  @override
  String get moveToRecycleBin => '휴지통으로 이동';

  @override
  String get searchPhotos => '사진 검색';

  @override
  String get closeSearch => '가까운 검색';

  @override
  String get clearSearch => '명확한 검색';

  @override
  String get galleryOptions => '갤러리 선택';

  @override
  String get closeGalleryOptions => '근처 갤러리 옵션';

  @override
  String get sortBy => '분류에 의해';

  @override
  String get sortDetails => '세부 사항 분류';

  @override
  String get groupBy => '그룹에 의해';

  @override
  String get gridColumns => '네트워크 컬러';

  @override
  String get selectAll => '모든 선택';

  @override
  String removeMedia(String items) {
    return '삭제 $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString개 선택됨',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size 이용 가능';
  }

  @override
  String storagePhotoSize(String size) {
    return '사진 $size';
  }

  @override
  String storageVideoSize(String size) {
    return '비디오 $size';
  }

  @override
  String storageOtherSize(String size) {
    return '다른 사용 $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$total 중 $used 사용 중 · $available 사용 가능';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache 삭제되었습니다. $size 디스크에 무료입니다.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk 디스크 · $memory 메모리';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size 인증된 복사본';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '파일 $countString개 · 각 $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => '이 선호도를 저장할 수는 없었다.';

  @override
  String get playbackSpeed => 'Playback 속도';

  @override
  String get removeLocationOnShare => 'Share에 위치를 제거';

  @override
  String get videoDefaults => '비디오 오류';

  @override
  String get unavailableTapToTryAgain => '접근할 수 없는 다시 시도하도록 탭합니다.';

  @override
  String get loading => '충전...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      '삭제된 메타 데이터와 함께 JPEG 개의 복사본을 공유합니다. 다른 형식은 차단됩니다.';

  @override
  String get autoplayVideos => 'Autoplay 비디오';

  @override
  String get playWhenOpenedInThePublicGallery => '공공 갤러리에서 열릴 때 플레이';

  @override
  String get startMuted => '시작 모티드';

  @override
  String get openVideosWithSoundOff => '오픈 비디오와 소리 끄기';

  @override
  String get rememberPosition => '위치를 기억하기';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      '당신이 떠난 최근의 공개 비디오를 다시 볼 수 있습니다';

  @override
  String get cropToFill => '식물은 채우기';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      '전체 프레임을 맞추는 대신 화면을 채우십시오';

  @override
  String get repeatVideos => '반복 비디오';

  @override
  String get replayTheCurrentVideoWhenItEnds => '현재 비디오를 재생할 때 끝나면';

  @override
  String feedbackInstructions(String address) {
    return '이메일 앱을 열고 $address로 글을 쓰십시오.';
  }

  @override
  String aboutVersion(String version, String build) {
    return '버전 $version · 건설 $build';
  }

  @override
  String get sendFeedback => 'Feedback 보내기';

  @override
  String get emailIsUnavailableOnThisDevice => '이메일은 이 장치에서 사용할 수 없습니다.';

  @override
  String get close => '닫기';

  @override
  String get madeWithBySimpleCraft => 'SimpleCraft가 ❤️를 담아 만들었습니다.';

  @override
  String get aboutNuvia => 'Nuvia 정보';

  @override
  String get nuviaLogo => 'Nuvia 로고';

  @override
  String get openSourceLicenses => '오픈소스 라이센스';

  @override
  String get cancelOperation => '운영 취소';

  @override
  String get clearSelection => '명확한 선택';

  @override
  String get shareSelected => '선택된 공유';

  @override
  String get removeSelectedMedia => '선택한 미디어 삭제';

  @override
  String get organizeSelection => '선택의 조직';

  @override
  String get selectionActions => '선택 행동';

  @override
  String get loadingGallery => '로딩 갤러리';

  @override
  String get loadingYourGallery => '당신의 갤러리를 업로드';

  @override
  String get galleryIsUnavailable => '갤러리는 사용할 수 없습니다';

  @override
  String get tryCheckingMediaAccessAgain => '미디어 접근을 다시 확인하십시오.';

  @override
  String get retry => '리트리';

  @override
  String get allowAccessToYourMedia => '귀하의 미디어에 대한 액세스를 허용';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia 이 장치에서 허용하는 사진과 비디오를 표시합니다.';

  @override
  String get openSettings => '설정 열기';

  @override
  String get allowAccess => '액세스 허용';

  @override
  String get limitedLibraryAccess => '도서관 접근 제한';

  @override
  String get manageAccess => '액세스 관리';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      '현재 Android 행동을 종료하거나 취소합니다.';

  @override
  String get couldNotCancelThisAction => '이 행동을 취소할 수는 없었다.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      '현재 스크롤 창 내에서 최종 포인트를 선택합니다.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      '이 선택과 일치하는 액세스 가능한 항목은 없습니다.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      '미디어를 선택하는 것을 끝낼 수는 없습니다. 다시 한번 시도해 보세요.';

  @override
  String get mediaManagementIsUnavailable => '미디어 관리가 불가능합니다.';

  @override
  String get restoreTheseItemsBeforeTheyExpire => '그들이 만료되기 전에 이러한 항목을 복원합니다.';

  @override
  String get requiresAndroid11OrLater => 'Android 11 또는 그 이후에 필요합니다.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      '복구는 영구 삭제 후 사용할 수 없습니다.';

  @override
  String get sharing => '공유...';

  @override
  String get noChangesMade2 => '변경되지 않음';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      '아무것도 공유하지 않습니다. 지원된 JPEG 사진만 위치 없이 공유할 수 있습니다. 액세스 및 사용 가능한 공간 확인';

  @override
  String get noMediaWasChanged => '언론은 변하지 않았다.';

  @override
  String get couldnTShareTheSelectedItems => '선택한 항목을 공유 할 수 없습니다.';

  @override
  String get chooseUpTo2000ItemsAtA => '한 번에 최대 2,000 개의 항목을 선택합니다.';

  @override
  String get favoritesAreUpToDate => '좋아하는 것은 현재까지입니다.';

  @override
  String get couldNotUpdateFavorites => 'Favorites 업데이트 할 수 없습니다.';

  @override
  String get copyToPrivateVault => 'Private Vault에 대한 리뷰 보기';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      '확인된 암호화된 복사본을 만드십시오. 원본은 당신의 갤러리에 남아 있습니다.';

  @override
  String get moveToPrivateVault => 'Private Vault로 이동하기';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      '암호화 된 복사본을 확인하고 Android의 동의로 갤러리에서 원본을 제거합니다.';

  @override
  String get addToFavorites => 'Favorites에 추가';

  @override
  String get removeFromFavorites => 'Favorites에서 제거';

  @override
  String get selectAllMatchingItems => '모든 일치하는 항목을 선택합니다';

  @override
  String get selectRangeInThisWindow => '이 창에서 범위를 선택합니다';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android 원본에 대한 액세스가 거부되었습니다. 원본은 유지되었습니다.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      '개인 밸브는 열 수 없었다. 다시 한번 시도해 보세요.';

  @override
  String get selecting => '선택하는 ...';

  @override
  String get tapTheLastItemInTheRange => '범위에서 마지막 항목을 입력합니다';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline => '그 달은 충전된 타임 라인 이외에 있습니다.';

  @override
  String get thisItemIsNoLongerAvailable => '이 항목은 더 이상 사용할 수 없습니다.';

  @override
  String get couldNotLoadMedia => '미디어를 충전할 수는 없었다';

  @override
  String get tryAgainToRefreshYourLibrary => '다시 도서관을 새롭게 해보세요.';

  @override
  String get noFavoritesYet => '아직 좋아하지 않음';

  @override
  String get tapTheHeartInTheMediaViewerTo => '미디어 시청자에서 마음을 눌러 좋아하는 것을 추가합니다.';

  @override
  String get noMatchingMedia => '일치하는 미디어가 없습니다';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      '다른 검색을 시도하거나 필터를 변경합니다.';

  @override
  String get noPhotosOrVideosYet => '아직 사진이나 비디오가 없습니다';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      '당신이 접근할 수 있는 미디어는 여기서 자동으로 나타납니다.';

  @override
  String get selectDateGroup => '선택 날짜 그룹';

  @override
  String get retryLoadingMedia => '리트리 로딩 미디어';

  @override
  String get video => '동영상';

  @override
  String get photo => '사진';

  @override
  String get fastScroll => '빠른 스크롤';

  @override
  String get jumpToDate => '날짜로 점프';

  @override
  String get jumpToLoadedDates => '충전된 날짜로 이동';

  @override
  String get dateTakenNewestFirst => '날짜 취해 · 최신 첫 번째';

  @override
  String get dateTakenOldestFirst => '날짜 · 가장 오래된 첫 번째';

  @override
  String get dateAddedNewestFirst => '날짜 추가 · 최신 첫 번째';

  @override
  String get dateAddedOldestFirst => '날짜 추가 · 가장 오래된 첫 번째';

  @override
  String get filenameAToZ => '필레인 이름 · A to Z';

  @override
  String get filenameZToA => '필레인 이름 · Z to A';

  @override
  String get fileSizeLargestFirst => '파일 크기 · 가장 큰 먼저';

  @override
  String get fileSizeSmallestFirst => '파일 크기 · 최소 첫 번째';

  @override
  String get none => '아무것도';

  @override
  String get day => '하루';

  @override
  String get month => '한 달';

  @override
  String get year => '1년간';

  @override
  String get unknownDate => '알려지지 않은 날짜';

  @override
  String get today => '오늘은';

  @override
  String get yesterday => '어제의';

  @override
  String get allMedia => '모든 미디어';

  @override
  String get videos => '동영상';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement => '다음 발사 측정을 준비할 수는 없었다.';

  @override
  String get aProfileTestingBuildIsRequired => '프로필 테스트 구축이 필요합니다.';

  @override
  String get androidMeasurementsAreUnavailable => 'Android 측정은 사용할 수 없습니다.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      '측정하기 갤러리로 돌아가서 스크롤링 세션을 캡처합니다.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      '세션을 시작하고, 갤러리를 탐색하고, 여기로 돌아가서 멈추고 보고서를 복사합니다.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      '보고서는 타이밍, 메모리 및 요청 계산을 포함합니다.';

  @override
  String get stop => '멈추기';

  @override
  String get start => '시작하기';

  @override
  String get reset => '재설정';

  @override
  String get done => '완료';

  @override
  String get performanceReportCopied => '성과 보고서 복사';

  @override
  String get copyReport => '복사 보고서';

  @override
  String get nextLaunchArmed => '다음 발사 무장';

  @override
  String get recordNextLaunch => '다음 발사 기록';

  @override
  String get waitForNextLaunchArmedForACold =>
      '차가운 출발을 위해, Android 설정 → 앱 → Nuvia → 강력한 중지를 열고, 출발 아이콘에서 Nuvia을 다시 열어보십시오. 앱 데이터를 유지하세요.';

  @override
  String get launchReportCopied => '출발 보고서 복사';

  @override
  String get copyLaunchReport => '출발 보고서 복사본';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      '프레임 예산 추정 및 Android 창 기간은 디스플레이 업그레이드 및 프레젠테이션 FPS에서 분리됩니다.';

  @override
  String get yourGallery => '당신의 갤러리';

  @override
  String get recentPhotos => '최근 사진';

  @override
  String get tuesday18August => '화요일, 8월 18일';

  @override
  String get followSystem => '시스템 설정 사용';

  @override
  String get light => '라이트';

  @override
  String get dark => '다크';

  @override
  String get amoledBlack => 'AMOLED 블랙';

  @override
  String get fullAnimations => '전체 애니메이션';

  @override
  String get reducedMotion => '움직임 감소';

  @override
  String get minimalAnimations => '최소 애니메이션';

  @override
  String get lastUsedTab => '마지막 사용된 탭';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => '하늘색';

  @override
  String get orchid => '오르키드';

  @override
  String get copper => '구리';

  @override
  String get rose => '장미';

  @override
  String get wallpaper => '벽지';

  @override
  String get selected => '선택한';

  @override
  String get wallpaperAccent => '벽지 강조';

  @override
  String get apply => '적용';

  @override
  String get hexColor => '헥스 색상';

  @override
  String get sixDigitsFrom09AndAF => '6 개의 숫자, 0–9 및 A–F';

  @override
  String get comfortable => '편안한';

  @override
  String get compact => '컴팩트';

  @override
  String get groupPhotosByDate => '그룹 사진 날짜에 따라';

  @override
  String get appliesWhenSortedByDate => '날짜에 따라 분류할 때 적용됩니다';

  @override
  String get filenames => '필리핀 이름';

  @override
  String get videoDuration => '비디오 기간';

  @override
  String get animatedMediaBadges => '애니메이션 미디어 바지';

  @override
  String get dateHeadings => '날짜 주소';

  @override
  String get resetGalleryPreferences => '재설정 갤러리 선호도?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      '기본 모양, 언어, 스타트업 및 갤러리 표시 설정을 복원합니다. 미디어, 좋아하는, vault, 백업 및 보안 설정이 유지됩니다.';

  @override
  String get preferencesCouldNotBeReset => '선호도는 다시 설정할 수 없습니다.';

  @override
  String get preferenceStorageIsUnavailable => '우선 저장소는 사용할 수 없습니다.';

  @override
  String get all => '모든 것';

  @override
  String get favoritesOnly => '오직 선호자만';

  @override
  String get dateRange => '날짜 범위';

  @override
  String get clearDateRange => '명확한 날짜 범위';

  @override
  String get folder => '폴더';

  @override
  String get folderSelected => '선택된 폴더';

  @override
  String get clearFolder => '명확한 포스터';

  @override
  String get chooseFolder => '폴더 선택';

  @override
  String get retryLoadingFolders => 'Retry 충전 파일';

  @override
  String get noAccessibleFolders => '접근할 수 없는 파일';

  @override
  String get private => '개인용';

  @override
  String get couldNotLoadAlbums => '앨범을 올릴 수 없었다';

  @override
  String get tryAgainToRefreshYourAlbums => '다시 앨범을 새롭게 해보세요.';

  @override
  String get noAlbumsYet => '아직 앨범 없음';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      '장치 앨범은 여기에서 자동으로 나타납니다.';

  @override
  String get deviceAlbums => '장치 앨범';

  @override
  String get about => '에 대 한';

  @override
  String get writeToSimpleCraft => 'SimpleCraft에 글을 쓰기';

  @override
  String get privacyPolicy => '개인정보 처리방침';

  @override
  String get privacyPolicyLaunchFailed =>
      '개인정보 처리방침을 열 수 없습니다. 브라우저에서 주소를 열어 보세요.';

  @override
  String get versionAndLicenses => '버전 및 라이센스';

  @override
  String get tinted => '팅크';

  @override
  String get frostedGlass => '얼어붙은 유리';

  @override
  String get soft => '부드러운';

  @override
  String get balanced => '균형';

  @override
  String get strong => '강력한';

  @override
  String get auto => '자동차';

  @override
  String get disableBottomBarAutoHide => '밑바닥 바 자동차 숨기기';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      '스크롤하는 동안 네비게이션 바를 눈에 띄게 유지합니다.';

  @override
  String get glass => '유리';

  @override
  String get glassStyle => '유리 스타일';

  @override
  String get glassStrength => '유리 강도';

  @override
  String get glassColor => '유리 색상';

  @override
  String get glassBlur => '유리 블루';

  @override
  String get glassOpacity => '유리 오파시티';

  @override
  String get shapeAndPosition => '형태와 위치';

  @override
  String get roundEnds => '라운드 끝';

  @override
  String get glassHeight => '유리 높이';

  @override
  String get glassWidth => '유리 광장';

  @override
  String get barPosition => '바 위치';

  @override
  String get resetToDefaults => '다시 가짜로 돌아가기';

  @override
  String get iconChoicesUnavailable => '아이콘 선택이 없음';

  @override
  String get nuviaIcon => 'Nuvia 아이콘';

  @override
  String get iconChangeFailed => '아이콘 변경 실패';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      '당신의 라우터는 업데이트하는 데 잠시 걸릴 수 있습니다.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      '라운터 아이콘을 바꿀 수는 없습니다. 다시 한번 시도해 보세요.';

  @override
  String get appIconOnYourHomeScreen => '홈 화면의 앱 아이콘';

  @override
  String get searchFilesAndFolders => '검색 파일 및 폴더';

  @override
  String get newest => '최신';

  @override
  String get oldest => '가장 오래된';

  @override
  String get name => '이름';

  @override
  String get size => '크기';

  @override
  String get availableWhenSortingByDate => '날짜에 따라 분류할 때 사용할 수 있습니다.';

  @override
  String get deviceStorage => '기기 저장공간';

  @override
  String get retryStorageOverview => '리트리 스토리지 리뷰';

  @override
  String get readingInternalStorage => '내부 저장소 읽기 ...';

  @override
  String get freeUpSpace => '자유 공간';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      '저장소는 사용할 수 없습니다. 미디어 액세스를 확인하고 다시 시도하십시오.';

  @override
  String get compareOriginalFiles => '원본 파일을 비교할 수 있나요?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia은 정확한 경기를 확인하기 위해 원본 바이트를 읽습니다. 모든 것이 이 장치에 남아있다.';

  @override
  String get scanFiles => '스캔 파일';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      '원본 파일 액세스는 정확한 비교를 위해 필요합니다.';

  @override
  String get scanCancelled => '스캔 취소';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      '이 파일을 비교할 수는 없습니다. 미디어 액세스를 확인하고 다시 시도하십시오.';

  @override
  String get clearRemovableCache => '깨끗하게 삭제할 수 있는 캐시?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Clears는 일시적인 파일이 만료되고 소형 캐시를 해독했습니다. 미디어, 백업, 선호도 및 vault 데이터가 보관됩니다.';

  @override
  String get clearCache => '명확한 캐시';

  @override
  String get couldNotClearTheCache => '캐시를 정리할 수 없었다.';

  @override
  String get keepOriginal => '원본 유지';

  @override
  String get selectUpTo2000ItemsAtA => '한 번에 최대 2,000 개의 항목을 선택합니다.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      '재활용 벤을 선택할 수 없습니다. 다시 한번 시도해 보세요.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      '이 항목은 사용할 수 없습니다. 그것은 종료되거나 변경 될 수 있습니다.';

  @override
  String get expiryUnavailable => '만료 불가능';

  @override
  String get expiringToday => '오늘의 종료';

  @override
  String get cancelSelection => '선택 취소';

  @override
  String get manageRecycleBin => '재활용 벤 관리';

  @override
  String get selectItems => '선택 항목';

  @override
  String get emptyRecycleBin => '빈 재활용 빈';

  @override
  String get recycleBinUnavailable => '재활용이 불가능';

  @override
  String get recycleBinRequiresAndroid11 => '재활용 빈 필요 Android 11';

  @override
  String get nothingToRestore => '복원할 것이 없음';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      '여기에 옮겨진 사진과 비디오는 만료되기 전에 복구 될 수 있습니다.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      '이 기기에서는 Nuvia에 Android 휴지통을 표시할 수 없습니다.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      '미디어를 보여주는 Android는 Nuvia에서 사용할 수 있습니다. Android 관리가 종료되었습니다.';

  @override
  String get loadMore => '더 충전';

  @override
  String get largeFiles => '큰 파일';

  @override
  String get refresh => '새롭게';

  @override
  String get largePhotosAndVideos => '큰 사진과 비디오';

  @override
  String get reviewFilesOf10MiBOrMore => '10 MiB 또는 그 이상의 검토 파일';

  @override
  String get compareOriginalFilesOnDemand => '원본 파일을 수요에 따라 비교';

  @override
  String get reviewMediaHeldByAndroid => '리뷰 미디어에 의해 유지 Android';

  @override
  String get clearApplicationCache => '명확한 애플리케이션 캐시';

  @override
  String get checkingRemovableCache => '삭제할 수 있는 캐시를 확인할 수 있습니다.';

  @override
  String get exactMatches => '정확한 경기';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      '접근 가능한 공공 사진과 비디오를 비교합니다. 그룹 당 원본은 언제나 유지됩니다.';

  @override
  String get findDuplicates => '복제본 찾기';

  @override
  String get cancelScan => '스캔 취소';

  @override
  String get noExactDuplicatesFound => '정확한 복제본 찾을 수 없음';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      '256 개의 복사본을 표시합니다. 이것을 검토하고 다시 스캔하십시오.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      '재활용 빈은 Android 11 또는 그 이후가 필요합니다.';

  @override
  String get reclaimableAfterPermanentRemoval => '영구적 인 제거 후 재판이 가능합니다.';

  @override
  String get largestFilesFirst => '가장 큰 파일 먼저';

  @override
  String get selectItemsToMoveToTheRecycleBin => '항목을 선택하여 재활용 벤으로 이동합니다.';

  @override
  String get noAccessibleFilesHere => '여기에 접근할 수 있는 파일이 없습니다';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '이 행동은 최대 $countString 항목을 지원합니다. 작은 세트를 선택합니다.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Share sheet opened for $countString 항목';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 재활용 벤으로 이동';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 영구적으로 삭제';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 불가능';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 완료되거나 확인할 수 없었습니다';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 좋아하는 사람에게 추가되었습니다.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 좋아하는 것에서 삭제됨.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString 사용할 수 없습니다.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '선택... $countString 발견';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, 좋아하는';
  }

  @override
  String jumpToYear(String year) {
    return '$year로 이동합니다';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString일 남음',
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

    return '$countString 미디어 입력 확인';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 명의 후보가 읽을 수 없었습니다.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return '경기 $numberString';
  }

  @override
  String launchStatus(String status) {
    return '출발 상태 : $status';
  }

  @override
  String get launchComplete => '완전한';

  @override
  String get launchRecording => '녹음하기';

  @override
  String get launchIncomplete => '불완전한';

  @override
  String get launchInterrupted => '중단된';

  @override
  String get launchLegacy => '이전 보고서';

  @override
  String resetActiveFilters(int count) {
    return '재설정 필터 ($count 활성화)';
  }

  @override
  String get internalStorage => '내부 저장소';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => '앱 평가하기';

  @override
  String get playListingUnavailable => 'Nuvia 스토어 페이지를 사용할 수 없습니다.';

  @override
  String get proHeadline => '|함께| 만드는 더 나은 갤러리.';

  @override
  String get proIntro =>
      'Nuvia가 일상의 일부라면, 아름답고 빠르며 개인정보를 존중하는 갤러리를 만드는 데 힘을 보태 주세요.';

  @override
  String get proIndependent => '독립 개발 후원';

  @override
  String get proIndependentBody => 'SimpleCraft가 Nuvia를 계속 개선할 수 있게 도와주세요.';

  @override
  String get proAdFree => '언제나 광고 없이';

  @override
  String get proAdFreeBody => '방해 없이 소중한 추억을 즐기세요.';

  @override
  String get proPersonalization => '후원자 전용 꾸미기';

  @override
  String get proPersonalizationBody => '후원자를 위한 특별한 아이콘과 강조 색상.';

  @override
  String get proRecognition => 'Pro 후원자 배지';

  @override
  String get proRecognitionBody => '감사의 마음을 담은 작은 표시입니다.';

  @override
  String get proSupport => 'Nuvia 후원하기';

  @override
  String get proUnavailable => '아직 구매할 수 없습니다.';

  @override
  String get proPurchaseInfo => '한 번만 구매 · 구독 없음';

  @override
  String get proRestore => '구매 복원';

  @override
  String get proChecking => '구매 확인 중…';

  @override
  String get proCheckout => 'Google Play를 여는 중…';

  @override
  String get proPending => '결제 대기 중입니다. 결제가 완료되면 혜택이 활성화됩니다.';

  @override
  String get proRestoring => '구매 복원 중…';

  @override
  String get proRestored => '구매를 복원했습니다.';

  @override
  String get proNoPurchase => 'Nuvia Pro 구매 내역을 찾지 못했습니다.';

  @override
  String get proCanceled => '구매를 취소했습니다.';

  @override
  String get proFailed => 'Google Play 결제를 이용할 수 없습니다. 나중에 다시 시도하세요.';

  @override
  String get proFinalizing => '구매를 마무리하는 중…';

  @override
  String get proUnconfirmed => 'Google Play에서 구매를 확인하지 못했습니다.';

  @override
  String get proThanks => '후원해 주셔서 감사합니다.';

  @override
  String get proThanksBody =>
      '여러분 덕분에 아름답고 개인정보를 존중하는 소프트웨어를 계속 정성껏 만들 수 있습니다.';

  @override
  String get proSignoff => '감사를 담아, SimpleCraft.';

  @override
  String get proRewardChampagne => '샴페인';

  @override
  String get proRewardBronze => '브론즈';

  @override
  String get proRewardRose => '로제 샴페인';

  @override
  String get similarPhotos => '비슷한 사진';

  @override
  String get similarReview => '사진마다 차이가 있을 수 있으니 각각 확인하세요.';

  @override
  String get noSimilarPhotos => '비슷한 사진이 없습니다';

  @override
  String get filterLandscape => '가로 방향';

  @override
  String get filterPortrait => '세로 방향';

  @override
  String get filterWidth => '너비';

  @override
  String get filterHeight => '높이';

  @override
  String get referencePhoto => '비교용으로 유지';
}
