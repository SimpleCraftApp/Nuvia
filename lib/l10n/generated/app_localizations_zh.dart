// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Chinese (`zh`).
class AppLocalizationsZh extends AppLocalizations {
  AppLocalizationsZh([String locale = 'zh']) : super(locale);

  @override
  String get createDeviceAlbum => '创建相册';

  @override
  String get renameDeviceAlbum => '重命名相册';

  @override
  String get deviceAlbumName => '相册名称';

  @override
  String get albumCreateLocation => '选择 DCIM、Pictures 或 Movies 下的上级文件夹。';

  @override
  String get albumRenameLocation => '选择包含此相册的上级文件夹。';

  @override
  String get deviceAlbumCreated => '已创建相册。';

  @override
  String get deviceAlbumRenamed => '已重命名相册。';

  @override
  String get deviceAlbumConflict => '此名称已存在。';

  @override
  String get deviceAlbumFailed => '请检查名称、文件夹和存储访问权限。';

  @override
  String get moveToDeviceAlbum => '移至相册';

  @override
  String get copyToDeviceAlbum => '复制到相册';

  @override
  String get searchDeviceAlbums => '搜索相册';

  @override
  String albumTransferProgress(int current, int total) {
    return '正在处理第 $current 项，共 $total 项';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return '已完成 $done 项 · 已跳过 $skipped 项 · 失败 $failed 项 · 未处理 $remaining 项 · 未确认 $unknown 项';
  }

  @override
  String get language => '语言';

  @override
  String get systemDefault => '系统默认';

  @override
  String get appDisplayLanguage => '应用显示语言';

  @override
  String get searchLanguages => '搜索语言';

  @override
  String get noMatchingLanguages => '没有匹配的语言';

  @override
  String get settings => '设置';

  @override
  String get videoPlayback => '视频播放';

  @override
  String get privacySecurity => '隐私与安全';

  @override
  String get privateVault => '私密保险库';

  @override
  String get privateVaultSettings => 'Vault 认证、生物学和屏幕保护';

  @override
  String get appLock => '应用锁';

  @override
  String get appLockSettings => '解锁、自动锁和最新应用';

  @override
  String get storageBackup => '存储和备份';

  @override
  String get recycleBin => '回收站';

  @override
  String get reviewTrashedMedia => '查看和恢复废弃的媒体';

  @override
  String get duplicateFinder => '双重查找';

  @override
  String get compareExactFiles => '比较准确比赛的文件';

  @override
  String get encryptedBackup => '私密保险库备份与恢复';

  @override
  String get backupVaultMedia => '安全备份私密照片和视频。';

  @override
  String get galleryBackupRestore => '图库备份与恢复';

  @override
  String get backupGalleryMedia => '备份图库媒体、收藏夹和受支持的设置。';

  @override
  String get preferences => '偏好';

  @override
  String get performanceDiagnostics => '性能诊断';

  @override
  String get resetPreferences => '重新设置偏好';

  @override
  String get restoreAppearanceDefaults => '恢复外观和画廊故障';

  @override
  String get photos => '照片';

  @override
  String get albums => '相册';

  @override
  String get favorites => '收藏夹';

  @override
  String get mediaManagementAccess => '媒体管理权限';

  @override
  String get mediaManagementDescription =>
      '允许 Nuvia 管理照片和视频，无需系统重复确认。删除媒体前，Nuvia 仍会请求确认。';

  @override
  String get accessAllowed => '允许';

  @override
  String get accessNotAllowed => '不允许';

  @override
  String get unavailable => '不可用';

  @override
  String get accessRequiresAndroid12 => '需要 Android 12';

  @override
  String get mediaManagementUnavailable => 'Android 媒体管理设置不适用。';

  @override
  String get movingToBin => '转到本...';

  @override
  String get deleting => '删除...';

  @override
  String get restoring => '恢复...';

  @override
  String get movedToBin => '转移到回收 Bin。';

  @override
  String get permanentlyDeleted => '永久删除。';

  @override
  String get restored => '恢复。';

  @override
  String get noChangesMade => '没有改变。';

  @override
  String get trashFailed => '不能将所选择的物品转移到底部。';

  @override
  String get deleteFailed => '无法删除所选择的项目。';

  @override
  String get restoreFailed => '无法恢复所选择的物品。';

  @override
  String get confirmEmptyBin => '空中回收?';

  @override
  String get confirmDeletePermanently => '永久删除？';

  @override
  String get confirmMoveToBin => '移至回收站？';

  @override
  String get deletePermanently => '永久删除';

  @override
  String get moveToBin => '移至回收站';

  @override
  String get restore => '还原';

  @override
  String get cancel => '取消';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return '永久删除可用的废弃媒体,每次确认,最多 $limitString 件。 这些物品不能恢复。';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '这些项目将被永久删除，无法从回收站还原。',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '在保留期限结束前，可以从回收站还原这些项目。',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return '终止 $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 选择';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString 张照片',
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
      other: '$countString 个视频',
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
      other: '$countString 项',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => '强调色';

  @override
  String get customColor => '定制颜色';

  @override
  String get general => '常规';

  @override
  String get interfaceFont => '界面字体';

  @override
  String get interfaceScale => '界面缩放';

  @override
  String get adjustTheSizeOfInterfaceElements => '调整界面元素的大小。';

  @override
  String get navigationBar => '导航栏';

  @override
  String get glassSizeAndPosition => '玻璃效果、大小和位置';

  @override
  String get theme => '主题';

  @override
  String get galleryAppearance => '图库外观';

  @override
  String get animations => '动画';

  @override
  String get interfaceMotion => '界面动效';

  @override
  String get hapticFeedback => '触觉反馈';

  @override
  String get feelSubtleVibrationsDuringInteractions => '操作时轻微振动。';

  @override
  String get gallery => '画廊';

  @override
  String get photoGrid => '图片网';

  @override
  String get columnsPerRow => '列按行列';

  @override
  String get albumGrid => '专辑网格';

  @override
  String get albumCoverSize => '专辑覆盖大小';

  @override
  String get defaultTab => '默认标签';

  @override
  String get opensOnLaunch => '开启开启';

  @override
  String get defaultSorting => '默认排序';

  @override
  String get timelineGrouping => '时间组合';

  @override
  String get galleryLabels => '画廊标签';

  @override
  String get filenamesBadgesAndDateHeadings => '姓名、标志和日期标题';

  @override
  String get moveToRecycleBin => '移至回收站';

  @override
  String get searchPhotos => '搜索图片';

  @override
  String get closeSearch => '接近搜索';

  @override
  String get clearSearch => '清晰的搜索';

  @override
  String get galleryOptions => '画廊选项';

  @override
  String get closeGalleryOptions => '附近画廊选项';

  @override
  String get sortBy => '序列由';

  @override
  String get sortDetails => '排序细节';

  @override
  String get groupBy => '团体由';

  @override
  String get gridColumns => '网列';

  @override
  String get selectAll => '选择所有';

  @override
  String removeMedia(String items) {
    return '删除 $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '已选择 $countString 项',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size 可用';
  }

  @override
  String storagePhotoSize(String size) {
    return '照片 $size';
  }

  @override
  String storageVideoSize(String size) {
    return '视频 $size';
  }

  @override
  String storageOtherSize(String size) {
    return '其他使用 $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '共 $total，已用 $used · 可用 $available';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache 清除. $size 在磁盘上免费。';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk 在磁盘上 · $memory 在内存中';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size 已验证的副本';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString 个文件 · 每个 $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => '我不能保存这个偏好。';

  @override
  String get playbackSpeed => 'Playback 速度';

  @override
  String get removeLocationOnShare => '取消股票上的位置';

  @override
  String get videoDefaults => '视频错误';

  @override
  String get unavailableTapToTryAgain => '不可用。 点击再次尝试。';

  @override
  String get loading => '充电...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      '共享 JPEG 副本与删除的甲数据。 其他格式被阻止。';

  @override
  String get autoplayVideos => 'Autoplay 视频';

  @override
  String get playWhenOpenedInThePublicGallery => '在公共画廊中打开时播放';

  @override
  String get startMuted => '开始模特';

  @override
  String get openVideosWithSoundOff => '打开视频与音频';

  @override
  String get rememberPosition => '记住位置';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff => '重新播放最近的公共视频,你离开了';

  @override
  String get cropToFill => '种植填补';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame => '填充屏幕而不是整合整个框架';

  @override
  String get repeatVideos => '重复视频';

  @override
  String get replayTheCurrentVideoWhenItEnds => '重新播放当前视频,当它结束时';

  @override
  String feedbackInstructions(String address) {
    return '打开您的电子邮件应用程序并写信到$address。';
  }

  @override
  String aboutVersion(String version, String build) {
    return '版本 $version · 构建 $build';
  }

  @override
  String get sendFeedback => '发送 feedback';

  @override
  String get emailIsUnavailableOnThisDevice => '电子邮件不适用于此设备。';

  @override
  String get close => '关闭';

  @override
  String get madeWithBySimpleCraft => '由 SimpleCraft 用 ❤️ 制作。';

  @override
  String get aboutNuvia => '关于 Nuvia';

  @override
  String get nuviaLogo => 'Nuvia 标志';

  @override
  String get openSourceLicenses => '开源许可证';

  @override
  String get cancelOperation => '取消操作';

  @override
  String get clearSelection => '清晰的选择';

  @override
  String get shareSelected => '分享 选择';

  @override
  String get removeSelectedMedia => '删除所选择的媒体';

  @override
  String get organizeSelection => '组织选择';

  @override
  String get selectionActions => '选择行动';

  @override
  String get loadingGallery => '加载画廊';

  @override
  String get loadingYourGallery => '加载您的画廊';

  @override
  String get galleryIsUnavailable => '画廊不可用';

  @override
  String get tryCheckingMediaAccessAgain => '再次检查媒体访问。';

  @override
  String get retry => '退休';

  @override
  String get allowAccessToYourMedia => '允许访问您的媒体';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow => 'Nuvia 显示您在此设备上允许的照片和视频。';

  @override
  String get openSettings => '打开设置';

  @override
  String get allowAccess => '允许访问';

  @override
  String get limitedLibraryAccess => '图书馆有限访问';

  @override
  String get manageAccess => '管理访问';

  @override
  String get finishOrCancelTheCurrentAndroidAction => '终止或取消现行 Android 行动。';

  @override
  String get couldNotCancelThisAction => '我不能取消这一行动。';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow => '在当前旋转窗口中选择一个终点。';

  @override
  String get noAccessibleItemsMatchThisSelection => '没有可用的项目符合此选项。';

  @override
  String get couldNotFinishSelectingMediaTryAgain => '不能完成选择媒体。 再试一次。';

  @override
  String get mediaManagementIsUnavailable => '媒体管理不适用。';

  @override
  String get restoreTheseItemsBeforeTheyExpire => '恢复这些物品,直到它们耗尽。';

  @override
  String get requiresAndroid11OrLater => '需要 Android 11 或更晚。';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion => '永久删除后无法恢复。';

  @override
  String get sharing => '分享...';

  @override
  String get noChangesMade2 => '没有变更';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      '没有分享。 只有支持的 JPEG 张照片可以分享,没有位置。 检查访问和可用的空间';

  @override
  String get noMediaWasChanged => '没有媒体改变。';

  @override
  String get couldnTShareTheSelectedItems => '我不能分享所选择的项目。';

  @override
  String get chooseUpTo2000ItemsAtA => '选择最多2000个项目。';

  @override
  String get favoritesAreUpToDate => '最受欢迎的是到目前为止。';

  @override
  String get couldNotUpdateFavorites => '无法更新最受欢迎。';

  @override
  String get copyToPrivateVault => '复制到 Private Vault';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      '创建已验证的加密副本。 原创留在您的画廊。';

  @override
  String get moveToPrivateVault => '移动到私人瓦尔特';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      '检查加密的副本,然后用 Android 同意从画廊中删除原件。';

  @override
  String get addToFavorites => '添加到最喜欢';

  @override
  String get removeFromFavorites => '删除最喜欢的';

  @override
  String get selectAllMatchingItems => '選擇所有相匹配項目';

  @override
  String get selectRangeInThisWindow => '在此窗口中选择范围';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android 被拒绝访问原件。 原件保留了。';

  @override
  String get privateVaultCouldNotOpenTryAgain => '私人瓦尔特不能打开。 再试一次。';

  @override
  String get selecting => '选择...';

  @override
  String get tapTheLastItemInTheRange => '在范围内输入最后一个项目';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline => '那個月在充電時刻線之外。';

  @override
  String get thisItemIsNoLongerAvailable => '此項目不再可用。';

  @override
  String get couldNotLoadMedia => '不能加载媒体';

  @override
  String get tryAgainToRefreshYourLibrary => '再次尝试更新图书馆。';

  @override
  String get noFavoritesYet => '还没有最喜欢的';

  @override
  String get tapTheHeartInTheMediaViewerTo => '按一下媒體觀眾的心臟,以添加一個喜歡的。';

  @override
  String get noMatchingMedia => '没有匹配的媒体';

  @override
  String get tryADifferentSearchOrChangeYourFilters => '尝试不同的搜索或更改您的过滤器。';

  @override
  String get noPhotosOrVideosYet => '还没有照片或视频';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      '您可以访问的媒体将自动显示在这里。';

  @override
  String get selectDateGroup => '选择日期组';

  @override
  String get retryLoadingMedia => '退出加载媒体';

  @override
  String get video => '视频';

  @override
  String get photo => '照片';

  @override
  String get fastScroll => '快速滑动';

  @override
  String get jumpToDate => '跳到日期';

  @override
  String get jumpToLoadedDates => '跳到加载日期';

  @override
  String get dateTakenNewestFirst => '日期 · 最新第一';

  @override
  String get dateTakenOldestFirst => '日期 · 最古老的第一';

  @override
  String get dateAddedNewestFirst => '添加日期 · 最新第一';

  @override
  String get dateAddedOldestFirst => '添加日期 · 最古老的第一';

  @override
  String get filenameAToZ => '姓名 A 到 Z';

  @override
  String get filenameZToA => '姓名 · Z 到 A';

  @override
  String get fileSizeLargestFirst => '文件大小 · 最大第一';

  @override
  String get fileSizeSmallestFirst => '文件大小 · 最小 第一';

  @override
  String get none => '没有一个';

  @override
  String get day => '日子';

  @override
  String get month => '月亮';

  @override
  String get year => '年度';

  @override
  String get unknownDate => '未知日期';

  @override
  String get today => '今天';

  @override
  String get yesterday => '昨天';

  @override
  String get allMedia => '全部媒体';

  @override
  String get videos => '视频';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement => '不能准备下一个发射测量。';

  @override
  String get aProfileTestingBuildIsRequired => '需要进行个人资料测试。';

  @override
  String get androidMeasurementsAreUnavailable => 'Android 测量不适用。';

  @override
  String get measuringReturnToTheGalleryToCaptureA => '测量。 回到画廊,拍摄滑动会议。';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      '开始一个会议,浏览画廊,然后回到这里停止并复制报告。';

  @override
  String get reportsContainTimingMemoryAndRequestCounts => '报告包含时间、记忆和请求计算。';

  @override
  String get stop => '停止';

  @override
  String get start => '开始';

  @override
  String get reset => '重新设置';

  @override
  String get done => '完成';

  @override
  String get performanceReportCopied => '性能报告复制';

  @override
  String get copyReport => '复制报告';

  @override
  String get nextLaunchArmed => '接下来的发射武装';

  @override
  String get recordNextLaunch => '记录下一个发射';

  @override
  String get waitForNextLaunchArmedForACold =>
      '等待“下一个发射武装”。 冷发射,打开 Android 设置 → 应用程序 → Nuvia → 力量停止,然后从发射器图标重新打开 Nuvia。 保持应用数据。';

  @override
  String get launchReportCopied => '启动报告复制';

  @override
  String get copyLaunchReport => '启动报告复制';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      '框架预算估计和 Android 窗口截止日期与显示更新和呈现的 FPS 分开。';

  @override
  String get yourGallery => '你的画廊';

  @override
  String get recentPhotos => '最近的照片';

  @override
  String get tuesday18August => '星期二,8月18日';

  @override
  String get followSystem => '跟随系统';

  @override
  String get light => '浅色';

  @override
  String get dark => '深色';

  @override
  String get amoledBlack => 'AMOLED 黑色';

  @override
  String get fullAnimations => '全动画';

  @override
  String get reducedMotion => '减少动作';

  @override
  String get minimalAnimations => '最小动画';

  @override
  String get lastUsedTab => '最后使用的Tab';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => '蔚蓝';

  @override
  String get orchid => '乐队';

  @override
  String get copper => '铜';

  @override
  String get rose => '玫瑰';

  @override
  String get wallpaper => '壁纸';

  @override
  String get selected => '选择';

  @override
  String get wallpaperAccent => '壁纸重点';

  @override
  String get apply => '应用';

  @override
  String get hexColor => '黑色色彩';

  @override
  String get sixDigitsFrom09AndAF => '六个数字,从 0–9 和 A–F';

  @override
  String get comfortable => '舒适';

  @override
  String get compact => '相容';

  @override
  String get groupPhotosByDate => '根据日期组照片';

  @override
  String get appliesWhenSortedByDate => '按日期分类时适用';

  @override
  String get filenames => '菲律宾';

  @override
  String get videoDuration => '视频长度';

  @override
  String get animatedMediaBadges => '动画媒體標誌';

  @override
  String get dateHeadings => '日期 标题';

  @override
  String get resetGalleryPreferences => '重新设置画廊偏好?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      '恢复默认外观、语言、启动和画廊显示设置。 您的媒体、喜爱、语音、备份和安全设置保持。';

  @override
  String get preferencesCouldNotBeReset => '偏好不能重新设置。';

  @override
  String get preferenceStorageIsUnavailable => '优先存储不适用。';

  @override
  String get all => '所有';

  @override
  String get favoritesOnly => '只喜欢';

  @override
  String get dateRange => '日期范围';

  @override
  String get clearDateRange => '清晰日期范围';

  @override
  String get folder => '文件夹';

  @override
  String get folderSelected => '选定的文件夹';

  @override
  String get clearFolder => '清晰的文件';

  @override
  String get chooseFolder => '选择文件夹';

  @override
  String get retryLoadingFolders => '返回充电文件';

  @override
  String get noAccessibleFolders => '没有可用的文件夹';

  @override
  String get private => '私人';

  @override
  String get couldNotLoadAlbums => '不能下载专辑';

  @override
  String get tryAgainToRefreshYourAlbums => '再次尝试更新你的专辑。';

  @override
  String get noAlbumsYet => '还没有专辑';

  @override
  String get deviceAlbumsWillAppearHereAutomatically => '乐器专辑将自动在这里出现。';

  @override
  String get deviceAlbums => '乐器专辑';

  @override
  String get about => '關於';

  @override
  String get writeToSimpleCraft => '写给SimpleCraft';

  @override
  String get privacyPolicy => '隐私政策';

  @override
  String get privacyPolicyLaunchFailed => '无法打开隐私政策。请尝试在浏览器中打开此网址。';

  @override
  String get versionAndLicenses => '版本和许可证';

  @override
  String get tinted => '色彩';

  @override
  String get frostedGlass => '冷冻玻璃';

  @override
  String get soft => '软';

  @override
  String get balanced => '平衡';

  @override
  String get strong => '强大';

  @override
  String get auto => '汽车';

  @override
  String get disableBottomBarAutoHide => '禁用底部酒吧自动隐藏';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling => '在旋转时保持导航栏可见。';

  @override
  String get glass => '玻璃';

  @override
  String get glassStyle => '玻璃风格';

  @override
  String get glassStrength => '玻璃功率';

  @override
  String get glassColor => '玻璃颜色';

  @override
  String get glassBlur => '玻璃蓝色';

  @override
  String get glassOpacity => '玻璃不透明';

  @override
  String get shapeAndPosition => '形状和位置';

  @override
  String get roundEnds => '周围结束';

  @override
  String get glassHeight => '玻璃高';

  @override
  String get glassWidth => '玻璃宽';

  @override
  String get barPosition => '酒吧位置';

  @override
  String get resetToDefaults => '重定向到假设';

  @override
  String get iconChoicesUnavailable => '图标不可用';

  @override
  String get nuviaIcon => 'Nuvia 图标';

  @override
  String get iconChangeFailed => '图标变更失败';

  @override
  String get yourLauncherMayTakeAMomentToUpdate => '您的启动器可能需要一段时间才能更新。';

  @override
  String get couldnTChangeTheLauncherIconTryAgain => '不能改变启动器图标。 再试一次。';

  @override
  String get appIconOnYourHomeScreen => '主屏幕上的应用图标';

  @override
  String get searchFilesAndFolders => '搜索文件和文件夹';

  @override
  String get newest => '最新的';

  @override
  String get oldest => '最古老';

  @override
  String get name => '姓名';

  @override
  String get size => '尺寸';

  @override
  String get availableWhenSortingByDate => '按日期分类时可用。';

  @override
  String get deviceStorage => '设备存储空间';

  @override
  String get retryStorageOverview => 'Retry 存储概述';

  @override
  String get readingInternalStorage => '阅读内部存储...';

  @override
  String get freeUpSpace => '自由空间';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      '存储不可用。 查看媒體接入,然後再試一次。';

  @override
  String get compareOriginalFiles => '比较原始文件?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia 阅读原始比特,包括内置位置,当存在时,以确认准确的比赛。 一切都留在这个设备上。';

  @override
  String get scanFiles => '扫描文件';

  @override
  String get originalFileAccessIsRequiredForAnExact => '原始文件访问需要准确的比较。';

  @override
  String get scanCancelled => '扫描被取消。';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      '我不能比较这些文件。 查看媒體接入,然後再試一次。';

  @override
  String get clearRemovableCache => '清清清清清清清清清清?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Clears 终止临时文件和解码小型存储库。 媒体、备份、偏好和 vault 数据被保存。';

  @override
  String get clearCache => '清晰的缓存';

  @override
  String get couldNotClearTheCache => '无法清理缓存。';

  @override
  String get keepOriginal => '保持原始';

  @override
  String get selectUpTo2000ItemsAtA => '同时选择多达2000个项目。';

  @override
  String get couldNotSelectTheRecycleBinTryAgain => '不能选择回收 Bin。 再试一次。';

  @override
  String get thisItemIsUnavailableItMayHaveExpired => '这个项目不可用。 它可能已经结束或改变了。';

  @override
  String get expiryUnavailable => '终止不可用';

  @override
  String get expiringToday => '今天结束';

  @override
  String get cancelSelection => '取消选择';

  @override
  String get manageRecycleBin => '管理回收 Bin';

  @override
  String get selectItems => '选择项目';

  @override
  String get emptyRecycleBin => '空白回收';

  @override
  String get recycleBinUnavailable => '回收不可用';

  @override
  String get recycleBinRequiresAndroid11 => '回收 Bin 需要 Android 11';

  @override
  String get nothingToRestore => '没有什么可恢复的';

  @override
  String get photosAndVideosMovedHereCanBeRestored => '在此移动的照片和视频可以在它们终止之前恢复。';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      '此设备无法在 Nuvia 中显示 Android 回收站。';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      '顯示媒體 Android 為 Nuvia 提供。 Android 管理员终止。';

  @override
  String get loadMore => '加载更多';

  @override
  String get largeFiles => '大文件';

  @override
  String get refresh => '清新';

  @override
  String get largePhotosAndVideos => '大型照片和视频';

  @override
  String get reviewFilesOf10MiBOrMore => '查看文件 10 MiB 或更多';

  @override
  String get compareOriginalFilesOnDemand => '根据需求比较原始文件';

  @override
  String get reviewMediaHeldByAndroid => '评论 媒体 由 Android';

  @override
  String get clearApplicationCache => '清晰的应用程序缓存';

  @override
  String get checkingRemovableCache => '查看可移除的存储...';

  @override
  String get exactMatches => '精确的比赛';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      '比较可用的公共照片和视频。 每个组都保留一个原始。';

  @override
  String get findDuplicates => '查找 duplicates';

  @override
  String get cancelScan => '取消扫描';

  @override
  String get noExactDuplicatesFound => '没有确切的复制发现';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      '显示 256 个副本。 查看这些,然后再次扫描。';

  @override
  String get recycleBinRequiresAndroid11OrLater => '回收 Bin 需要 Android 11 或更晚。';

  @override
  String get reclaimableAfterPermanentRemoval => '永久移除后可取消。';

  @override
  String get largestFilesFirst => '第一大文件';

  @override
  String get selectItemsToMoveToTheRecycleBin => '选择项目,转到回收 Bin。';

  @override
  String get noAccessibleFilesHere => '没有可访问的文件';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '此操作支持高达 $countString 件。 选择一个较小的组合。';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '共享页面为 $countString 件开放';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 转移到 回收 Bin';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 永久删除';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 不可用';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 未能完成或验证';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 添加到 喜爱。';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 从 喜爱中删除';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString 不可用';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '選擇... $countString 發現';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name 最受欢迎';
  }

  @override
  String jumpToYear(String year) {
    return '跳到$year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '剩余 $countString 天',
    );
    return '$_temp0';
  }

  @override
  String mediaExpiryLabel(String name, String expiry) {
    return '$name , $expiry';
  }

  @override
  String scanMediaProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 媒体输入查看';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString名候选人无法阅读。';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return '比赛 $numberString';
  }

  @override
  String launchStatus(String status) {
    return '启动状态: $status';
  }

  @override
  String get launchComplete => '完整';

  @override
  String get launchRecording => '录制';

  @override
  String get launchIncomplete => '不完整';

  @override
  String get launchInterrupted => '被中断';

  @override
  String get launchLegacy => '早期报告';

  @override
  String resetActiveFilters(int count) {
    return '重新设置过滤器($count活跃)';
  }

  @override
  String get internalStorage => '内部存储';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => '为应用评分';

  @override
  String get playListingUnavailable => 'Nuvia 的商店页面不可用。';

  @override
  String get proHeadline => '|一起|打造更好的图库。';

  @override
  String get proIntro => '如果 Nuvia 已成为你日常的一部分，欢迎帮助我们让它继续保持美观、流畅，并保护隐私。';

  @override
  String get proIndependent => '支持独立开发';

  @override
  String get proIndependentBody => '帮助 SimpleCraft 持续改进 Nuvia。';

  @override
  String get proAdFree => '永久无广告';

  @override
  String get proAdFreeBody => '不受打扰，尽情回顾珍贵回忆。';

  @override
  String get proPersonalization => '专属个性化';

  @override
  String get proPersonalizationBody => '支持者专属图标和强调色。';

  @override
  String get proRecognition => 'Pro 支持者徽章';

  @override
  String get proRecognitionBody => '一份小小的谢意。';

  @override
  String get proSupport => '支持 Nuvia';

  @override
  String get proUnavailable => '暂未开放购买。';

  @override
  String get proPurchaseInfo => '一次性购买 · 无需订阅';

  @override
  String get proRestore => '恢复购买';

  @override
  String get proChecking => '正在验证购买…';

  @override
  String get proCheckout => '正在打开 Google Play…';

  @override
  String get proPending => '付款待处理。付款完成后即可解锁权益。';

  @override
  String get proRestoring => '正在恢复购买…';

  @override
  String get proRestored => '已恢复购买。';

  @override
  String get proNoPurchase => '未找到 Nuvia Pro 的购买记录。';

  @override
  String get proCanceled => '购买已取消。';

  @override
  String get proFailed => 'Google Play 结算暂不可用，请稍后重试。';

  @override
  String get proFinalizing => '正在完成购买…';

  @override
  String get proUnconfirmed => 'Google Play 无法确认购买。';

  @override
  String get proThanks => '感谢你的支持。';

  @override
  String get proThanksBody => '有了你的支持，我们能继续用心打造美观、保护隐私的软件。';

  @override
  String get proSignoff => '谨致谢意，SimpleCraft。';

  @override
  String get proRewardChampagne => '香槟金';

  @override
  String get proRewardBronze => '古铜色';

  @override
  String get proRewardRose => '玫瑰香槟';

  @override
  String get similarPhotos => '相似照片';

  @override
  String get similarReview => '照片可能存在差异，请逐张检查。';

  @override
  String get noSimilarPhotos => '未找到相似照片';

  @override
  String get filterLandscape => '横向';

  @override
  String get filterPortrait => '纵向';

  @override
  String get filterWidth => '宽度';

  @override
  String get filterHeight => '高度';

  @override
  String get referencePhoto => '保留以供比较';
}

/// The translations for Chinese, using the Han script (`zh_Hans`).
class AppLocalizationsZhHans extends AppLocalizationsZh {
  AppLocalizationsZhHans() : super('zh_Hans');

  @override
  String get createDeviceAlbum => '创建相册';

  @override
  String get renameDeviceAlbum => '重命名相册';

  @override
  String get deviceAlbumName => '相册名称';

  @override
  String get albumCreateLocation => '选择 DCIM、Pictures 或 Movies 下的上级文件夹。';

  @override
  String get albumRenameLocation => '选择包含此相册的上级文件夹。';

  @override
  String get deviceAlbumCreated => '已创建相册。';

  @override
  String get deviceAlbumRenamed => '已重命名相册。';

  @override
  String get deviceAlbumConflict => '此名称已存在。';

  @override
  String get deviceAlbumFailed => '请检查名称、文件夹和存储访问权限。';

  @override
  String get moveToDeviceAlbum => '移至相册';

  @override
  String get copyToDeviceAlbum => '复制到相册';

  @override
  String get searchDeviceAlbums => '搜索相册';

  @override
  String albumTransferProgress(int current, int total) {
    return '正在处理第 $current 项，共 $total 项';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return '已完成 $done 项 · 已跳过 $skipped 项 · 失败 $failed 项 · 未处理 $remaining 项 · 未确认 $unknown 项';
  }

  @override
  String get language => '语言';

  @override
  String get systemDefault => '系统默认';

  @override
  String get appDisplayLanguage => '应用显示语言';

  @override
  String get searchLanguages => '搜索语言';

  @override
  String get noMatchingLanguages => '没有匹配的语言';

  @override
  String get settings => '设置';

  @override
  String get videoPlayback => '视频播放';

  @override
  String get privacySecurity => '隐私与安全';

  @override
  String get privateVault => '私密保险库';

  @override
  String get privateVaultSettings => 'Vault 认证、生物学和屏幕保护';

  @override
  String get appLock => '应用锁';

  @override
  String get appLockSettings => '解锁、自动锁和最新应用';

  @override
  String get storageBackup => '存储和备份';

  @override
  String get recycleBin => '回收站';

  @override
  String get reviewTrashedMedia => '查看和恢复废弃的媒体';

  @override
  String get duplicateFinder => '双重查找';

  @override
  String get compareExactFiles => '比较准确比赛的文件';

  @override
  String get encryptedBackup => '私密保险库备份与恢复';

  @override
  String get backupVaultMedia => '安全备份私密照片和视频。';

  @override
  String get galleryBackupRestore => '图库备份与恢复';

  @override
  String get backupGalleryMedia => '备份图库媒体、收藏夹和受支持的设置。';

  @override
  String get preferences => '偏好';

  @override
  String get performanceDiagnostics => '性能诊断';

  @override
  String get resetPreferences => '重新设置偏好';

  @override
  String get restoreAppearanceDefaults => '恢复外观和画廊故障';

  @override
  String get photos => '照片';

  @override
  String get albums => '相册';

  @override
  String get favorites => '收藏夹';

  @override
  String get mediaManagementAccess => '媒体管理权限';

  @override
  String get mediaManagementDescription =>
      '允许 Nuvia 管理照片和视频，无需系统重复确认。删除媒体前，Nuvia 仍会请求确认。';

  @override
  String get accessAllowed => '允许';

  @override
  String get accessNotAllowed => '不允许';

  @override
  String get unavailable => '不可用';

  @override
  String get accessRequiresAndroid12 => '需要 Android 12';

  @override
  String get mediaManagementUnavailable => 'Android 媒体管理设置不适用。';

  @override
  String get movingToBin => '转到本...';

  @override
  String get deleting => '删除...';

  @override
  String get restoring => '恢复...';

  @override
  String get movedToBin => '转移到回收 Bin。';

  @override
  String get permanentlyDeleted => '永久删除。';

  @override
  String get restored => '恢复。';

  @override
  String get noChangesMade => '没有改变。';

  @override
  String get trashFailed => '不能将所选择的物品转移到底部。';

  @override
  String get deleteFailed => '无法删除所选择的项目。';

  @override
  String get restoreFailed => '无法恢复所选择的物品。';

  @override
  String get confirmEmptyBin => '空中回收?';

  @override
  String get confirmDeletePermanently => '永久删除？';

  @override
  String get confirmMoveToBin => '移至回收站？';

  @override
  String get deletePermanently => '永久删除';

  @override
  String get moveToBin => '移至回收站';

  @override
  String get restore => '还原';

  @override
  String get cancel => '取消';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return '永久删除可用的废弃媒体,每次确认,最多 $limitString 件。 这些物品不能恢复。';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '这些项目将被永久删除，无法从回收站还原。',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '在保留期限结束前，可以从回收站还原这些项目。',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return '终止 $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 选择';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString 张照片',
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
      other: '$countString 个视频',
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
      other: '$countString 项',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => '强调色';

  @override
  String get customColor => '定制颜色';

  @override
  String get general => '常规';

  @override
  String get interfaceFont => '界面字体';

  @override
  String get interfaceScale => '界面缩放';

  @override
  String get adjustTheSizeOfInterfaceElements => '调整界面元素的大小。';

  @override
  String get navigationBar => '导航栏';

  @override
  String get glassSizeAndPosition => '玻璃效果、大小和位置';

  @override
  String get theme => '主题';

  @override
  String get galleryAppearance => '图库外观';

  @override
  String get animations => '动画';

  @override
  String get interfaceMotion => '界面动效';

  @override
  String get hapticFeedback => '触觉反馈';

  @override
  String get feelSubtleVibrationsDuringInteractions => '操作时轻微振动。';

  @override
  String get gallery => '画廊';

  @override
  String get photoGrid => '图片网';

  @override
  String get columnsPerRow => '列按行列';

  @override
  String get albumGrid => '专辑网格';

  @override
  String get albumCoverSize => '专辑覆盖大小';

  @override
  String get defaultTab => '默认标签';

  @override
  String get opensOnLaunch => '开启开启';

  @override
  String get defaultSorting => '默认排序';

  @override
  String get timelineGrouping => '时间组合';

  @override
  String get galleryLabels => '画廊标签';

  @override
  String get filenamesBadgesAndDateHeadings => '姓名、标志和日期标题';

  @override
  String get moveToRecycleBin => '移至回收站';

  @override
  String get searchPhotos => '搜索图片';

  @override
  String get closeSearch => '接近搜索';

  @override
  String get clearSearch => '清晰的搜索';

  @override
  String get galleryOptions => '画廊选项';

  @override
  String get closeGalleryOptions => '附近画廊选项';

  @override
  String get sortBy => '序列由';

  @override
  String get sortDetails => '排序细节';

  @override
  String get groupBy => '团体由';

  @override
  String get gridColumns => '网列';

  @override
  String get selectAll => '选择所有';

  @override
  String removeMedia(String items) {
    return '删除 $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '已选择 $countString 项',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size 可用';
  }

  @override
  String storagePhotoSize(String size) {
    return '照片 $size';
  }

  @override
  String storageVideoSize(String size) {
    return '视频 $size';
  }

  @override
  String storageOtherSize(String size) {
    return '其他使用 $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '共 $total，已用 $used · 可用 $available';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache 清除. $size 在磁盘上免费。';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk 在磁盘上 · $memory 在内存中';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size 已验证的副本';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString 个文件 · 每个 $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => '我不能保存这个偏好。';

  @override
  String get playbackSpeed => 'Playback 速度';

  @override
  String get removeLocationOnShare => '取消股票上的位置';

  @override
  String get videoDefaults => '视频错误';

  @override
  String get unavailableTapToTryAgain => '不可用。 点击再次尝试。';

  @override
  String get loading => '充电...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      '共享 JPEG 副本与删除的甲数据。 其他格式被阻止。';

  @override
  String get autoplayVideos => 'Autoplay 视频';

  @override
  String get playWhenOpenedInThePublicGallery => '在公共画廊中打开时播放';

  @override
  String get startMuted => '开始模特';

  @override
  String get openVideosWithSoundOff => '打开视频与音频';

  @override
  String get rememberPosition => '记住位置';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff => '重新播放最近的公共视频,你离开了';

  @override
  String get cropToFill => '种植填补';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame => '填充屏幕而不是整合整个框架';

  @override
  String get repeatVideos => '重复视频';

  @override
  String get replayTheCurrentVideoWhenItEnds => '重新播放当前视频,当它结束时';

  @override
  String feedbackInstructions(String address) {
    return '打开您的电子邮件应用程序并写信到$address。';
  }

  @override
  String aboutVersion(String version, String build) {
    return '版本 $version · 构建 $build';
  }

  @override
  String get sendFeedback => '发送 feedback';

  @override
  String get emailIsUnavailableOnThisDevice => '电子邮件不适用于此设备。';

  @override
  String get close => '关闭';

  @override
  String get madeWithBySimpleCraft => '由 SimpleCraft 用 ❤️ 制作。';

  @override
  String get aboutNuvia => '关于 Nuvia';

  @override
  String get nuviaLogo => 'Nuvia 标志';

  @override
  String get openSourceLicenses => '开源许可证';

  @override
  String get cancelOperation => '取消操作';

  @override
  String get clearSelection => '清晰的选择';

  @override
  String get shareSelected => '分享 选择';

  @override
  String get removeSelectedMedia => '删除所选择的媒体';

  @override
  String get organizeSelection => '组织选择';

  @override
  String get selectionActions => '选择行动';

  @override
  String get loadingGallery => '加载画廊';

  @override
  String get loadingYourGallery => '加载您的画廊';

  @override
  String get galleryIsUnavailable => '画廊不可用';

  @override
  String get tryCheckingMediaAccessAgain => '再次检查媒体访问。';

  @override
  String get retry => '退休';

  @override
  String get allowAccessToYourMedia => '允许访问您的媒体';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow => 'Nuvia 显示您在此设备上允许的照片和视频。';

  @override
  String get openSettings => '打开设置';

  @override
  String get allowAccess => '允许访问';

  @override
  String get limitedLibraryAccess => '图书馆有限访问';

  @override
  String get manageAccess => '管理访问';

  @override
  String get finishOrCancelTheCurrentAndroidAction => '终止或取消现行 Android 行动。';

  @override
  String get couldNotCancelThisAction => '我不能取消这一行动。';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow => '在当前旋转窗口中选择一个终点。';

  @override
  String get noAccessibleItemsMatchThisSelection => '没有可用的项目符合此选项。';

  @override
  String get couldNotFinishSelectingMediaTryAgain => '不能完成选择媒体。 再试一次。';

  @override
  String get mediaManagementIsUnavailable => '媒体管理不适用。';

  @override
  String get restoreTheseItemsBeforeTheyExpire => '恢复这些物品,直到它们耗尽。';

  @override
  String get requiresAndroid11OrLater => '需要 Android 11 或更晚。';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion => '永久删除后无法恢复。';

  @override
  String get sharing => '分享...';

  @override
  String get noChangesMade2 => '没有变更';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      '没有分享。 只有支持的 JPEG 张照片可以分享,没有位置。 检查访问和可用的空间';

  @override
  String get noMediaWasChanged => '没有媒体改变。';

  @override
  String get couldnTShareTheSelectedItems => '我不能分享所选择的项目。';

  @override
  String get chooseUpTo2000ItemsAtA => '选择最多2000个项目。';

  @override
  String get favoritesAreUpToDate => '最受欢迎的是到目前为止。';

  @override
  String get couldNotUpdateFavorites => '无法更新最受欢迎。';

  @override
  String get copyToPrivateVault => '复制到 Private Vault';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      '创建已验证的加密副本。 原创留在您的画廊。';

  @override
  String get moveToPrivateVault => '移动到私人瓦尔特';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      '检查加密的副本,然后用 Android 同意从画廊中删除原件。';

  @override
  String get addToFavorites => '添加到最喜欢';

  @override
  String get removeFromFavorites => '删除最喜欢的';

  @override
  String get selectAllMatchingItems => '選擇所有相匹配項目';

  @override
  String get selectRangeInThisWindow => '在此窗口中选择范围';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android 被拒绝访问原件。 原件保留了。';

  @override
  String get privateVaultCouldNotOpenTryAgain => '私人瓦尔特不能打开。 再试一次。';

  @override
  String get selecting => '选择...';

  @override
  String get tapTheLastItemInTheRange => '在范围内输入最后一个项目';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline => '那個月在充電時刻線之外。';

  @override
  String get thisItemIsNoLongerAvailable => '此項目不再可用。';

  @override
  String get couldNotLoadMedia => '不能加载媒体';

  @override
  String get tryAgainToRefreshYourLibrary => '再次尝试更新图书馆。';

  @override
  String get noFavoritesYet => '还没有最喜欢的';

  @override
  String get tapTheHeartInTheMediaViewerTo => '按一下媒體觀眾的心臟,以添加一個喜歡的。';

  @override
  String get noMatchingMedia => '没有匹配的媒体';

  @override
  String get tryADifferentSearchOrChangeYourFilters => '尝试不同的搜索或更改您的过滤器。';

  @override
  String get noPhotosOrVideosYet => '还没有照片或视频';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      '您可以访问的媒体将自动显示在这里。';

  @override
  String get selectDateGroup => '选择日期组';

  @override
  String get retryLoadingMedia => '退出加载媒体';

  @override
  String get video => '视频';

  @override
  String get photo => '照片';

  @override
  String get fastScroll => '快速滑动';

  @override
  String get jumpToDate => '跳到日期';

  @override
  String get jumpToLoadedDates => '跳到加载日期';

  @override
  String get dateTakenNewestFirst => '日期 · 最新第一';

  @override
  String get dateTakenOldestFirst => '日期 · 最古老的第一';

  @override
  String get dateAddedNewestFirst => '添加日期 · 最新第一';

  @override
  String get dateAddedOldestFirst => '添加日期 · 最古老的第一';

  @override
  String get filenameAToZ => '姓名 A 到 Z';

  @override
  String get filenameZToA => '姓名 · Z 到 A';

  @override
  String get fileSizeLargestFirst => '文件大小 · 最大第一';

  @override
  String get fileSizeSmallestFirst => '文件大小 · 最小 第一';

  @override
  String get none => '没有一个';

  @override
  String get day => '日子';

  @override
  String get month => '月亮';

  @override
  String get year => '年度';

  @override
  String get unknownDate => '未知日期';

  @override
  String get today => '今天';

  @override
  String get yesterday => '昨天';

  @override
  String get allMedia => '全部媒体';

  @override
  String get videos => '视频';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement => '不能准备下一个发射测量。';

  @override
  String get aProfileTestingBuildIsRequired => '需要进行个人资料测试。';

  @override
  String get androidMeasurementsAreUnavailable => 'Android 测量不适用。';

  @override
  String get measuringReturnToTheGalleryToCaptureA => '测量。 回到画廊,拍摄滑动会议。';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      '开始一个会议,浏览画廊,然后回到这里停止并复制报告。';

  @override
  String get reportsContainTimingMemoryAndRequestCounts => '报告包含时间、记忆和请求计算。';

  @override
  String get stop => '停止';

  @override
  String get start => '开始';

  @override
  String get reset => '重新设置';

  @override
  String get done => '完成';

  @override
  String get performanceReportCopied => '性能报告复制';

  @override
  String get copyReport => '复制报告';

  @override
  String get nextLaunchArmed => '接下来的发射武装';

  @override
  String get recordNextLaunch => '记录下一个发射';

  @override
  String get waitForNextLaunchArmedForACold =>
      '等待“下一个发射武装”。 冷发射,打开 Android 设置 → 应用程序 → Nuvia → 力量停止,然后从发射器图标重新打开 Nuvia。 保持应用数据。';

  @override
  String get launchReportCopied => '启动报告复制';

  @override
  String get copyLaunchReport => '启动报告复制';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      '框架预算估计和 Android 窗口截止日期与显示更新和呈现的 FPS 分开。';

  @override
  String get yourGallery => '你的画廊';

  @override
  String get recentPhotos => '最近的照片';

  @override
  String get tuesday18August => '星期二,8月18日';

  @override
  String get followSystem => '跟随系统';

  @override
  String get light => '浅色';

  @override
  String get dark => '深色';

  @override
  String get amoledBlack => 'AMOLED 黑色';

  @override
  String get fullAnimations => '全动画';

  @override
  String get reducedMotion => '减少动作';

  @override
  String get minimalAnimations => '最小动画';

  @override
  String get lastUsedTab => '最后使用的Tab';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => '蔚蓝';

  @override
  String get orchid => '乐队';

  @override
  String get copper => '铜';

  @override
  String get rose => '玫瑰';

  @override
  String get wallpaper => '壁纸';

  @override
  String get selected => '选择';

  @override
  String get wallpaperAccent => '壁纸重点';

  @override
  String get apply => '应用';

  @override
  String get hexColor => '黑色色彩';

  @override
  String get sixDigitsFrom09AndAF => '六个数字,从 0–9 和 A–F';

  @override
  String get comfortable => '舒适';

  @override
  String get compact => '相容';

  @override
  String get groupPhotosByDate => '根据日期组照片';

  @override
  String get appliesWhenSortedByDate => '按日期分类时适用';

  @override
  String get filenames => '菲律宾';

  @override
  String get videoDuration => '视频长度';

  @override
  String get animatedMediaBadges => '动画媒體標誌';

  @override
  String get dateHeadings => '日期 标题';

  @override
  String get resetGalleryPreferences => '重新设置画廊偏好?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      '恢复默认外观、语言、启动和画廊显示设置。 您的媒体、喜爱、语音、备份和安全设置保持。';

  @override
  String get preferencesCouldNotBeReset => '偏好不能重新设置。';

  @override
  String get preferenceStorageIsUnavailable => '优先存储不适用。';

  @override
  String get all => '所有';

  @override
  String get favoritesOnly => '只喜欢';

  @override
  String get dateRange => '日期范围';

  @override
  String get clearDateRange => '清晰日期范围';

  @override
  String get folder => '文件夹';

  @override
  String get folderSelected => '选定的文件夹';

  @override
  String get clearFolder => '清晰的文件';

  @override
  String get chooseFolder => '选择文件夹';

  @override
  String get retryLoadingFolders => '返回充电文件';

  @override
  String get noAccessibleFolders => '没有可用的文件夹';

  @override
  String get private => '私人';

  @override
  String get couldNotLoadAlbums => '不能下载专辑';

  @override
  String get tryAgainToRefreshYourAlbums => '再次尝试更新你的专辑。';

  @override
  String get noAlbumsYet => '还没有专辑';

  @override
  String get deviceAlbumsWillAppearHereAutomatically => '乐器专辑将自动在这里出现。';

  @override
  String get deviceAlbums => '乐器专辑';

  @override
  String get about => '關於';

  @override
  String get writeToSimpleCraft => '写给SimpleCraft';

  @override
  String get privacyPolicy => '隐私政策';

  @override
  String get privacyPolicyLaunchFailed => '无法打开隐私政策。请尝试在浏览器中打开此网址。';

  @override
  String get versionAndLicenses => '版本和许可证';

  @override
  String get tinted => '色彩';

  @override
  String get frostedGlass => '冷冻玻璃';

  @override
  String get soft => '软';

  @override
  String get balanced => '平衡';

  @override
  String get strong => '强大';

  @override
  String get auto => '汽车';

  @override
  String get disableBottomBarAutoHide => '禁用底部酒吧自动隐藏';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling => '在旋转时保持导航栏可见。';

  @override
  String get glass => '玻璃';

  @override
  String get glassStyle => '玻璃风格';

  @override
  String get glassStrength => '玻璃功率';

  @override
  String get glassColor => '玻璃颜色';

  @override
  String get glassBlur => '玻璃蓝色';

  @override
  String get glassOpacity => '玻璃不透明';

  @override
  String get shapeAndPosition => '形状和位置';

  @override
  String get roundEnds => '周围结束';

  @override
  String get glassHeight => '玻璃高';

  @override
  String get glassWidth => '玻璃宽';

  @override
  String get barPosition => '酒吧位置';

  @override
  String get resetToDefaults => '重定向到假设';

  @override
  String get iconChoicesUnavailable => '图标不可用';

  @override
  String get nuviaIcon => 'Nuvia 图标';

  @override
  String get iconChangeFailed => '图标变更失败';

  @override
  String get yourLauncherMayTakeAMomentToUpdate => '您的启动器可能需要一段时间才能更新。';

  @override
  String get couldnTChangeTheLauncherIconTryAgain => '不能改变启动器图标。 再试一次。';

  @override
  String get appIconOnYourHomeScreen => '主屏幕上的应用图标';

  @override
  String get searchFilesAndFolders => '搜索文件和文件夹';

  @override
  String get newest => '最新的';

  @override
  String get oldest => '最古老';

  @override
  String get name => '姓名';

  @override
  String get size => '尺寸';

  @override
  String get availableWhenSortingByDate => '按日期分类时可用。';

  @override
  String get deviceStorage => '设备存储空间';

  @override
  String get retryStorageOverview => 'Retry 存储概述';

  @override
  String get readingInternalStorage => '阅读内部存储...';

  @override
  String get freeUpSpace => '自由空间';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      '存储不可用。 查看媒體接入,然後再試一次。';

  @override
  String get compareOriginalFiles => '比较原始文件?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia 阅读原始比特,包括内置位置,当存在时,以确认准确的比赛。 一切都留在这个设备上。';

  @override
  String get scanFiles => '扫描文件';

  @override
  String get originalFileAccessIsRequiredForAnExact => '原始文件访问需要准确的比较。';

  @override
  String get scanCancelled => '扫描被取消。';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      '我不能比较这些文件。 查看媒體接入,然後再試一次。';

  @override
  String get clearRemovableCache => '清清清清清清清清清清?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Clears 终止临时文件和解码小型存储库。 媒体、备份、偏好和 vault 数据被保存。';

  @override
  String get clearCache => '清晰的缓存';

  @override
  String get couldNotClearTheCache => '无法清理缓存。';

  @override
  String get keepOriginal => '保持原始';

  @override
  String get selectUpTo2000ItemsAtA => '同时选择多达2000个项目。';

  @override
  String get couldNotSelectTheRecycleBinTryAgain => '不能选择回收 Bin。 再试一次。';

  @override
  String get thisItemIsUnavailableItMayHaveExpired => '这个项目不可用。 它可能已经结束或改变了。';

  @override
  String get expiryUnavailable => '终止不可用';

  @override
  String get expiringToday => '今天结束';

  @override
  String get cancelSelection => '取消选择';

  @override
  String get manageRecycleBin => '管理回收 Bin';

  @override
  String get selectItems => '选择项目';

  @override
  String get emptyRecycleBin => '空白回收';

  @override
  String get recycleBinUnavailable => '回收不可用';

  @override
  String get recycleBinRequiresAndroid11 => '回收 Bin 需要 Android 11';

  @override
  String get nothingToRestore => '没有什么可恢复的';

  @override
  String get photosAndVideosMovedHereCanBeRestored => '在此移动的照片和视频可以在它们终止之前恢复。';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      '此设备无法在 Nuvia 中显示 Android 回收站。';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      '顯示媒體 Android 為 Nuvia 提供。 Android 管理员终止。';

  @override
  String get loadMore => '加载更多';

  @override
  String get largeFiles => '大文件';

  @override
  String get refresh => '清新';

  @override
  String get largePhotosAndVideos => '大型照片和视频';

  @override
  String get reviewFilesOf10MiBOrMore => '查看文件 10 MiB 或更多';

  @override
  String get compareOriginalFilesOnDemand => '根据需求比较原始文件';

  @override
  String get reviewMediaHeldByAndroid => '评论 媒体 由 Android';

  @override
  String get clearApplicationCache => '清晰的应用程序缓存';

  @override
  String get checkingRemovableCache => '查看可移除的存储...';

  @override
  String get exactMatches => '精确的比赛';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      '比较可用的公共照片和视频。 每个组都保留一个原始。';

  @override
  String get findDuplicates => '查找 duplicates';

  @override
  String get cancelScan => '取消扫描';

  @override
  String get noExactDuplicatesFound => '没有确切的复制发现';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      '显示 256 个副本。 查看这些,然后再次扫描。';

  @override
  String get recycleBinRequiresAndroid11OrLater => '回收 Bin 需要 Android 11 或更晚。';

  @override
  String get reclaimableAfterPermanentRemoval => '永久移除后可取消。';

  @override
  String get largestFilesFirst => '第一大文件';

  @override
  String get selectItemsToMoveToTheRecycleBin => '选择项目,转到回收 Bin。';

  @override
  String get noAccessibleFilesHere => '没有可访问的文件';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '此操作支持高达 $countString 件。 选择一个较小的组合。';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '共享页面为 $countString 件开放';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 转移到 回收 Bin';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 永久删除';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 不可用';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 未能完成或验证';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 添加到 喜爱。';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 从 喜爱中删除';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString 不可用';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '選擇... $countString 發現';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name 最受欢迎';
  }

  @override
  String jumpToYear(String year) {
    return '跳到$year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '剩余 $countString 天',
    );
    return '$_temp0';
  }

  @override
  String mediaExpiryLabel(String name, String expiry) {
    return '$name , $expiry';
  }

  @override
  String scanMediaProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 媒体输入查看';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString名候选人无法阅读。';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return '比赛 $numberString';
  }

  @override
  String launchStatus(String status) {
    return '启动状态: $status';
  }

  @override
  String get launchComplete => '完整';

  @override
  String get launchRecording => '录制';

  @override
  String get launchIncomplete => '不完整';

  @override
  String get launchInterrupted => '被中断';

  @override
  String get launchLegacy => '早期报告';

  @override
  String resetActiveFilters(int count) {
    return '重新设置过滤器($count活跃)';
  }

  @override
  String get internalStorage => '内部存储';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => '为应用评分';

  @override
  String get playListingUnavailable => 'Nuvia 的商店页面不可用。';

  @override
  String get proHeadline => '|一起|打造更好的图库。';

  @override
  String get proIntro => '如果 Nuvia 已成为你日常的一部分，欢迎帮助我们让它继续保持美观、流畅，并保护隐私。';

  @override
  String get proIndependent => '支持独立开发';

  @override
  String get proIndependentBody => '帮助 SimpleCraft 持续改进 Nuvia。';

  @override
  String get proAdFree => '永久无广告';

  @override
  String get proAdFreeBody => '不受打扰，尽情回顾珍贵回忆。';

  @override
  String get proPersonalization => '专属个性化';

  @override
  String get proPersonalizationBody => '支持者专属图标和强调色。';

  @override
  String get proRecognition => 'Pro 支持者徽章';

  @override
  String get proRecognitionBody => '一份小小的谢意。';

  @override
  String get proSupport => '支持 Nuvia';

  @override
  String get proUnavailable => '暂未开放购买。';

  @override
  String get proPurchaseInfo => '一次性购买 · 无需订阅';

  @override
  String get proRestore => '恢复购买';

  @override
  String get proChecking => '正在验证购买…';

  @override
  String get proCheckout => '正在打开 Google Play…';

  @override
  String get proPending => '付款待处理。付款完成后即可解锁权益。';

  @override
  String get proRestoring => '正在恢复购买…';

  @override
  String get proRestored => '已恢复购买。';

  @override
  String get proNoPurchase => '未找到 Nuvia Pro 的购买记录。';

  @override
  String get proCanceled => '购买已取消。';

  @override
  String get proFailed => 'Google Play 结算暂不可用，请稍后重试。';

  @override
  String get proFinalizing => '正在完成购买…';

  @override
  String get proUnconfirmed => 'Google Play 无法确认购买。';

  @override
  String get proThanks => '感谢你的支持。';

  @override
  String get proThanksBody => '有了你的支持，我们能继续用心打造美观、保护隐私的软件。';

  @override
  String get proSignoff => '谨致谢意，SimpleCraft。';

  @override
  String get proRewardChampagne => '香槟金';

  @override
  String get proRewardBronze => '古铜色';

  @override
  String get proRewardRose => '玫瑰香槟';

  @override
  String get similarPhotos => '相似照片';

  @override
  String get similarReview => '照片可能存在差异，请逐张检查。';

  @override
  String get noSimilarPhotos => '未找到相似照片';

  @override
  String get filterLandscape => '横向';

  @override
  String get filterPortrait => '纵向';

  @override
  String get filterWidth => '宽度';

  @override
  String get filterHeight => '高度';

  @override
  String get referencePhoto => '保留以供比较';
}

/// The translations for Chinese, using the Han script (`zh_Hant`).
class AppLocalizationsZhHant extends AppLocalizationsZh {
  AppLocalizationsZhHant() : super('zh_Hant');

  @override
  String get createDeviceAlbum => '建立相簿';

  @override
  String get renameDeviceAlbum => '重新命名相簿';

  @override
  String get deviceAlbumName => '相簿名稱';

  @override
  String get albumCreateLocation => '選擇 DCIM、Pictures 或 Movies 下的上層資料夾。';

  @override
  String get albumRenameLocation => '選擇包含此相簿的上層資料夾。';

  @override
  String get deviceAlbumCreated => '已建立相簿。';

  @override
  String get deviceAlbumRenamed => '已重新命名相簿。';

  @override
  String get deviceAlbumConflict => '已有同名項目。';

  @override
  String get deviceAlbumFailed => '請檢查名稱、資料夾和儲存空間存取權。';

  @override
  String get moveToDeviceAlbum => '移至相簿';

  @override
  String get copyToDeviceAlbum => '複製到相簿';

  @override
  String get searchDeviceAlbums => '搜尋相簿';

  @override
  String albumTransferProgress(int current, int total) {
    return '正在處理第 $current 個項目，共 $total 個';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return '已完成 $done 個 · 略過 $skipped 個 · 失敗 $failed 個 · 未處理 $remaining 個 · 未確認 $unknown 個';
  }

  @override
  String get language => '語言';

  @override
  String get systemDefault => '系統預設';

  @override
  String get appDisplayLanguage => '應用程式顯示語言';

  @override
  String get searchLanguages => '搜尋語言';

  @override
  String get noMatchingLanguages => '沒有符合條件的語言';

  @override
  String get settings => '設定';

  @override
  String get videoPlayback => '影片播放';

  @override
  String get privacySecurity => '隱私權與安全性';

  @override
  String get privateVault => '私密保險庫';

  @override
  String get privateVaultSettings => 'Vault 認證、生物學和螢幕保護';

  @override
  String get appLock => '應用程式鎖定';

  @override
  String get appLockSettings => '解鎖、自動鎖和最新應用程式';

  @override
  String get storageBackup => '儲存和備份';

  @override
  String get recycleBin => '垃圾桶';

  @override
  String get reviewTrashedMedia => '查看和還原廢棄的媒體';

  @override
  String get duplicateFinder => '雙重查找';

  @override
  String get compareExactFiles => '比較準確比賽的檔案';

  @override
  String get encryptedBackup => '私密保險庫備份與還原';

  @override
  String get backupVaultMedia => '安全備份私密相片和影片。';

  @override
  String get galleryBackupRestore => '相簿備份與還原';

  @override
  String get backupGalleryMedia => '備份相簿媒體、喜好項目和支援的設定。';

  @override
  String get preferences => '偏好';

  @override
  String get performanceDiagnostics => '性能診斷';

  @override
  String get resetPreferences => '重新設定偏好';

  @override
  String get restoreAppearanceDefaults => '還原外觀和畫廊故障';

  @override
  String get photos => '相片';

  @override
  String get albums => '相簿';

  @override
  String get favorites => '喜好項目';

  @override
  String get mediaManagementAccess => '媒體管理權限';

  @override
  String get mediaManagementDescription =>
      '允許 Nuvia 管理相片和影片，系統將不會反覆要求確認。刪除媒體前，Nuvia 仍會要求你確認。';

  @override
  String get accessAllowed => '允許';

  @override
  String get accessNotAllowed => '不允許';

  @override
  String get unavailable => '不可用';

  @override
  String get accessRequiresAndroid12 => '需要 Android 12';

  @override
  String get mediaManagementUnavailable => 'Android 媒體管理設定不適用。';

  @override
  String get movingToBin => '轉到本...';

  @override
  String get deleting => '刪除...';

  @override
  String get restoring => '還原...';

  @override
  String get movedToBin => '轉移到回收 Bin。';

  @override
  String get permanentlyDeleted => '永久刪除。';

  @override
  String get restored => '還原。';

  @override
  String get noChangesMade => '沒有改變。';

  @override
  String get trashFailed => '不能將所選擇的物品轉移到底部。';

  @override
  String get deleteFailed => '無法刪除所選擇的項目。';

  @override
  String get restoreFailed => '無法還原所選擇的物品。';

  @override
  String get confirmEmptyBin => '空中回收?';

  @override
  String get confirmDeletePermanently => '永久刪除？';

  @override
  String get confirmMoveToBin => '移至垃圾桶？';

  @override
  String get deletePermanently => '永久刪除';

  @override
  String get moveToBin => '移至垃圾桶';

  @override
  String get restore => '還原';

  @override
  String get cancel => '取消';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return '永久刪除可用的廢棄媒體,每次確認,最多 $limitString 件。 這些物品不能還原。';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '這些項目將會永久刪除，無法從垃圾桶還原。',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '保留期限結束前，可以從垃圾桶還原這些項目。',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return '終止 $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 選擇';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString 張相片',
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
      other: '$countString 部影片',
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
      other: '$countString 個項目',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => '輔助色彩';

  @override
  String get customColor => '定制顏色';

  @override
  String get general => '一般';

  @override
  String get interfaceFont => '介面字型';

  @override
  String get interfaceScale => '介面縮放';

  @override
  String get adjustTheSizeOfInterfaceElements => '調整介面元素的大小。';

  @override
  String get navigationBar => '導覽列';

  @override
  String get glassSizeAndPosition => '玻璃效果、大小和位置';

  @override
  String get theme => '主題';

  @override
  String get galleryAppearance => '相簿外觀';

  @override
  String get animations => '動畫';

  @override
  String get interfaceMotion => '介面動態效果';

  @override
  String get hapticFeedback => '觸覺回饋';

  @override
  String get feelSubtleVibrationsDuringInteractions => '操作時輕微震動。';

  @override
  String get gallery => '畫廊';

  @override
  String get photoGrid => '圖片網';

  @override
  String get columnsPerRow => '列按行列';

  @override
  String get albumGrid => '專輯網格';

  @override
  String get albumCoverSize => '專輯覆蓋大小';

  @override
  String get defaultTab => '預設標簽';

  @override
  String get opensOnLaunch => '開啟開啟';

  @override
  String get defaultSorting => '預設排序';

  @override
  String get timelineGrouping => '時間組合';

  @override
  String get galleryLabels => '畫廊標簽';

  @override
  String get filenamesBadgesAndDateHeadings => '姓名、標志和日期標題';

  @override
  String get moveToRecycleBin => '移至垃圾桶';

  @override
  String get searchPhotos => '搜索圖片';

  @override
  String get closeSearch => '接近搜索';

  @override
  String get clearSearch => '清晰的搜索';

  @override
  String get galleryOptions => '畫廊選項';

  @override
  String get closeGalleryOptions => '附近畫廊選項';

  @override
  String get sortBy => '序列由';

  @override
  String get sortDetails => '排序細節';

  @override
  String get groupBy => '團體由';

  @override
  String get gridColumns => '網列';

  @override
  String get selectAll => '選擇所有';

  @override
  String removeMedia(String items) {
    return '刪除 $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '已選取 $countString 個項目',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size 可用';
  }

  @override
  String storagePhotoSize(String size) {
    return '相片 $size';
  }

  @override
  String storageVideoSize(String size) {
    return '影片 $size';
  }

  @override
  String storageOtherSize(String size) {
    return '其他使用 $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '共 $total，已使用 $used · 可用 $available';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache 清除. $size 在磁盤上免費。';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk 在磁盤上 · $memory 在內存中';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size 已驗證的副本';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString 個檔案 · 每個 $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => '我不能保存這個偏好。';

  @override
  String get playbackSpeed => 'Playback 速度';

  @override
  String get removeLocationOnShare => '取消股票上的位置';

  @override
  String get videoDefaults => '影片錯誤';

  @override
  String get unavailableTapToTryAgain => '不可用。 點擊再次嘗試。';

  @override
  String get loading => '充電...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      '共享 JPEG 副本與刪除的甲數據。 其他格式被阻止。';

  @override
  String get autoplayVideos => 'Autoplay 影片';

  @override
  String get playWhenOpenedInThePublicGallery => '在公共畫廊中打開時播放';

  @override
  String get startMuted => '開始模特';

  @override
  String get openVideosWithSoundOff => '打開影片與音頻';

  @override
  String get rememberPosition => '記住位置';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff => '重新播放最近的公共影片,你離開了';

  @override
  String get cropToFill => '種植填補';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame => '填充螢幕而不是整合整個框架';

  @override
  String get repeatVideos => '重復影片';

  @override
  String get replayTheCurrentVideoWhenItEnds => '重新播放當前影片,當它結束時';

  @override
  String feedbackInstructions(String address) {
    return '打開您的電子郵件應用程式并寫信到$address。';
  }

  @override
  String aboutVersion(String version, String build) {
    return '版本 $version · 構建 $build';
  }

  @override
  String get sendFeedback => '發送 feedback';

  @override
  String get emailIsUnavailableOnThisDevice => '電子郵件不適用于此裝置。';

  @override
  String get close => '關閉';

  @override
  String get madeWithBySimpleCraft => '由 SimpleCraft 用 ❤️ 製作。';

  @override
  String get aboutNuvia => '關於 Nuvia';

  @override
  String get nuviaLogo => 'Nuvia 標誌';

  @override
  String get openSourceLicenses => '開源許可證';

  @override
  String get cancelOperation => '取消操作';

  @override
  String get clearSelection => '清晰的選擇';

  @override
  String get shareSelected => '分享 選擇';

  @override
  String get removeSelectedMedia => '刪除所選擇的媒體';

  @override
  String get organizeSelection => '組織選擇';

  @override
  String get selectionActions => '選擇行動';

  @override
  String get loadingGallery => '載入畫廊';

  @override
  String get loadingYourGallery => '載入您的畫廊';

  @override
  String get galleryIsUnavailable => '畫廊不可用';

  @override
  String get tryCheckingMediaAccessAgain => '再次檢查媒體訪問。';

  @override
  String get retry => '退休';

  @override
  String get allowAccessToYourMedia => '允許訪問您的媒體';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow => 'Nuvia 顯示您在此裝置上允許的相片和影片。';

  @override
  String get openSettings => '開啟設定';

  @override
  String get allowAccess => '允許訪問';

  @override
  String get limitedLibraryAccess => '圖書館有限訪問';

  @override
  String get manageAccess => '管理訪問';

  @override
  String get finishOrCancelTheCurrentAndroidAction => '終止或取消現行 Android 行動。';

  @override
  String get couldNotCancelThisAction => '我不能取消這一行動。';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow => '在當前旋轉窗口中選擇一個終點。';

  @override
  String get noAccessibleItemsMatchThisSelection => '沒有可用的項目符合此選項。';

  @override
  String get couldNotFinishSelectingMediaTryAgain => '不能完成選擇媒體。 再試一次。';

  @override
  String get mediaManagementIsUnavailable => '媒體管理不適用。';

  @override
  String get restoreTheseItemsBeforeTheyExpire => '還原這些物品,直到它們耗盡。';

  @override
  String get requiresAndroid11OrLater => '需要 Android 11 或更晚。';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion => '永久刪除后無法還原。';

  @override
  String get sharing => '分享...';

  @override
  String get noChangesMade2 => '沒有變更';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      '沒有分享。 只有支持的 JPEG 張相片可以分享,沒有位置。 檢查訪問和可用的空間';

  @override
  String get noMediaWasChanged => '沒有媒體改變。';

  @override
  String get couldnTShareTheSelectedItems => '我不能分享所選擇的項目。';

  @override
  String get chooseUpTo2000ItemsAtA => '選擇最多2000個項目。';

  @override
  String get favoritesAreUpToDate => '最受歡迎的是到目前為止。';

  @override
  String get couldNotUpdateFavorites => '無法更新最受歡迎。';

  @override
  String get copyToPrivateVault => '復制到 Private Vault';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      '創建已驗證的加密副本。 原創留在您的畫廊。';

  @override
  String get moveToPrivateVault => '移動到私人瓦爾特';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      '檢查加密的副本,然后用 Android 同意從畫廊中刪除原件。';

  @override
  String get addToFavorites => '添加到最喜歡';

  @override
  String get removeFromFavorites => '刪除最喜歡的';

  @override
  String get selectAllMatchingItems => '選擇所有相匹配項目';

  @override
  String get selectRangeInThisWindow => '在此窗口中選擇范圍';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android 被拒絕訪問原件。 原件保留了。';

  @override
  String get privateVaultCouldNotOpenTryAgain => '私人瓦爾特不能打開。 再試一次。';

  @override
  String get selecting => '選擇...';

  @override
  String get tapTheLastItemInTheRange => '在范圍內輸入最后一個項目';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline => '那個月在充電時刻線之外。';

  @override
  String get thisItemIsNoLongerAvailable => '此項目不再可用。';

  @override
  String get couldNotLoadMedia => '不能載入媒體';

  @override
  String get tryAgainToRefreshYourLibrary => '再次嘗試更新圖書館。';

  @override
  String get noFavoritesYet => '還沒有最喜歡的';

  @override
  String get tapTheHeartInTheMediaViewerTo => '按一下媒體觀眾的心臟,以添加一個喜歡的。';

  @override
  String get noMatchingMedia => '沒有符合條件的媒體';

  @override
  String get tryADifferentSearchOrChangeYourFilters => '嘗試不同的搜索或更改您的過濾器。';

  @override
  String get noPhotosOrVideosYet => '還沒有相片或影片';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      '您可以訪問的媒體將自動顯示在這里。';

  @override
  String get selectDateGroup => '選擇日期組';

  @override
  String get retryLoadingMedia => '退出載入媒體';

  @override
  String get video => '影片';

  @override
  String get photo => '相片';

  @override
  String get fastScroll => '快速滑動';

  @override
  String get jumpToDate => '跳到日期';

  @override
  String get jumpToLoadedDates => '跳到載入日期';

  @override
  String get dateTakenNewestFirst => '日期 · 最新第一';

  @override
  String get dateTakenOldestFirst => '日期 · 最古老的第一';

  @override
  String get dateAddedNewestFirst => '添加日期 · 最新第一';

  @override
  String get dateAddedOldestFirst => '添加日期 · 最古老的第一';

  @override
  String get filenameAToZ => '姓名 A 到 Z';

  @override
  String get filenameZToA => '姓名 · Z 到 A';

  @override
  String get fileSizeLargestFirst => '檔案大小 · 最大第一';

  @override
  String get fileSizeSmallestFirst => '檔案大小 · 最小 第一';

  @override
  String get none => '沒有一個';

  @override
  String get day => '日子';

  @override
  String get month => '月亮';

  @override
  String get year => '年度';

  @override
  String get unknownDate => '未知日期';

  @override
  String get today => '今天';

  @override
  String get yesterday => '昨天';

  @override
  String get allMedia => '所有媒體';

  @override
  String get videos => '影片';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement => '不能準備下一個發射測量。';

  @override
  String get aProfileTestingBuildIsRequired => '需要進行個人資料測試。';

  @override
  String get androidMeasurementsAreUnavailable => 'Android 測量不適用。';

  @override
  String get measuringReturnToTheGalleryToCaptureA => '測量。 回到畫廊,拍攝滑動會議。';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      '開始一個會議,瀏覽畫廊,然后回到這里停止并復制報告。';

  @override
  String get reportsContainTimingMemoryAndRequestCounts => '報告包含時間、記憶和請求計算。';

  @override
  String get stop => '停止';

  @override
  String get start => '開始';

  @override
  String get reset => '重新設定';

  @override
  String get done => '完成';

  @override
  String get performanceReportCopied => '性能報告復制';

  @override
  String get copyReport => '復制報告';

  @override
  String get nextLaunchArmed => '接下來的發射武裝';

  @override
  String get recordNextLaunch => '記錄下一個發射';

  @override
  String get waitForNextLaunchArmedForACold =>
      '等待“下一個發射武裝”。 冷發射,打開 Android 設定 → 應用程式 → Nuvia → 力量停止,然后從發射器圖標重新打開 Nuvia。 保持應用程式數據。';

  @override
  String get launchReportCopied => '啟動報告復制';

  @override
  String get copyLaunchReport => '啟動報告復制';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      '框架預算估計和 Android 窗口截止日期與顯示更新和呈現的 FPS 分開。';

  @override
  String get yourGallery => '你的畫廊';

  @override
  String get recentPhotos => '最近的相片';

  @override
  String get tuesday18August => '星期二,8月18日';

  @override
  String get followSystem => '跟隨系統';

  @override
  String get light => '淺色';

  @override
  String get dark => '深色';

  @override
  String get amoledBlack => 'AMOLED 黑色';

  @override
  String get fullAnimations => '全動畫';

  @override
  String get reducedMotion => '減少動作';

  @override
  String get minimalAnimations => '最小動畫';

  @override
  String get lastUsedTab => '最后使用的Tab';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => '蔚藍';

  @override
  String get orchid => '樂隊';

  @override
  String get copper => '銅';

  @override
  String get rose => '玫瑰';

  @override
  String get wallpaper => '壁紙';

  @override
  String get selected => '選擇';

  @override
  String get wallpaperAccent => '壁紙重點';

  @override
  String get apply => '套用';

  @override
  String get hexColor => '黑色色彩';

  @override
  String get sixDigitsFrom09AndAF => '六個數字,從 0–9 和 A–F';

  @override
  String get comfortable => '舒適';

  @override
  String get compact => '相容';

  @override
  String get groupPhotosByDate => '根據日期組相片';

  @override
  String get appliesWhenSortedByDate => '按日期分類時適用';

  @override
  String get filenames => '菲律賓';

  @override
  String get videoDuration => '影片長度';

  @override
  String get animatedMediaBadges => '動畫媒體標誌';

  @override
  String get dateHeadings => '日期 標題';

  @override
  String get resetGalleryPreferences => '重新設定畫廊偏好?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      '還原預設外觀、語言、啟動和畫廊顯示設定。 您的媒體、喜愛、語音、備份和安全設定保持。';

  @override
  String get preferencesCouldNotBeReset => '偏好不能重新設定。';

  @override
  String get preferenceStorageIsUnavailable => '優先儲存不適用。';

  @override
  String get all => '所有';

  @override
  String get favoritesOnly => '只喜歡';

  @override
  String get dateRange => '日期范圍';

  @override
  String get clearDateRange => '清晰日期范圍';

  @override
  String get folder => '資料夾';

  @override
  String get folderSelected => '選定的資料夾';

  @override
  String get clearFolder => '清晰的檔案';

  @override
  String get chooseFolder => '選擇資料夾';

  @override
  String get retryLoadingFolders => '返回充電檔案';

  @override
  String get noAccessibleFolders => '沒有可用的資料夾';

  @override
  String get private => '私人';

  @override
  String get couldNotLoadAlbums => '不能下載專輯';

  @override
  String get tryAgainToRefreshYourAlbums => '再次嘗試更新你的專輯。';

  @override
  String get noAlbumsYet => '還沒有專輯';

  @override
  String get deviceAlbumsWillAppearHereAutomatically => '樂器專輯將自動在這里出現。';

  @override
  String get deviceAlbums => '樂器專輯';

  @override
  String get about => '關於';

  @override
  String get writeToSimpleCraft => '寫給SimpleCraft';

  @override
  String get privacyPolicy => '隱私權政策';

  @override
  String get privacyPolicyLaunchFailed => '無法開啟隱私權政策。請嘗試在瀏覽器中開啟此網址。';

  @override
  String get versionAndLicenses => '版本和許可證';

  @override
  String get tinted => '色彩';

  @override
  String get frostedGlass => '冷凍玻璃';

  @override
  String get soft => '軟';

  @override
  String get balanced => '平衡';

  @override
  String get strong => '強大';

  @override
  String get auto => '汽車';

  @override
  String get disableBottomBarAutoHide => '禁用底部酒吧自動隱藏';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling => '在旋轉時保持導航欄可見。';

  @override
  String get glass => '玻璃';

  @override
  String get glassStyle => '玻璃風格';

  @override
  String get glassStrength => '玻璃功率';

  @override
  String get glassColor => '玻璃顏色';

  @override
  String get glassBlur => '玻璃藍色';

  @override
  String get glassOpacity => '玻璃不透明';

  @override
  String get shapeAndPosition => '形狀和位置';

  @override
  String get roundEnds => '周圍結束';

  @override
  String get glassHeight => '玻璃高';

  @override
  String get glassWidth => '玻璃寬';

  @override
  String get barPosition => '酒吧位置';

  @override
  String get resetToDefaults => '重定向到假設';

  @override
  String get iconChoicesUnavailable => '圖標不可用';

  @override
  String get nuviaIcon => 'Nuvia 圖示';

  @override
  String get iconChangeFailed => '圖標變更失敗';

  @override
  String get yourLauncherMayTakeAMomentToUpdate => '您的啟動器可能需要一段時間才能更新。';

  @override
  String get couldnTChangeTheLauncherIconTryAgain => '不能改變啟動器圖標。 再試一次。';

  @override
  String get appIconOnYourHomeScreen => '主畫面上的應用程式圖示';

  @override
  String get searchFilesAndFolders => '搜索檔案和資料夾';

  @override
  String get newest => '最新的';

  @override
  String get oldest => '最古老';

  @override
  String get name => '姓名';

  @override
  String get size => '尺寸';

  @override
  String get availableWhenSortingByDate => '按日期分類時可用。';

  @override
  String get deviceStorage => '裝置儲存空間';

  @override
  String get retryStorageOverview => 'Retry 儲存概述';

  @override
  String get readingInternalStorage => '閱讀內部儲存...';

  @override
  String get freeUpSpace => '自由空間';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      '儲存不可用。 查看媒體接入,然後再試一次。';

  @override
  String get compareOriginalFiles => '比較原始檔案?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia 閱讀原始比特,包括內置位置,當存在時,以確認準確的比賽。 一切都留在這個裝置上。';

  @override
  String get scanFiles => '掃描檔案';

  @override
  String get originalFileAccessIsRequiredForAnExact => '原始檔案訪問需要準確的比較。';

  @override
  String get scanCancelled => '掃描被取消。';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      '我不能比較這些檔案。 查看媒體接入,然後再試一次。';

  @override
  String get clearRemovableCache => '清清清清清清清清清清?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Clears 終止臨時檔案和解碼小型儲存庫。 媒體、備份、偏好和 vault 數據被保存。';

  @override
  String get clearCache => '清晰的緩存';

  @override
  String get couldNotClearTheCache => '無法清理緩存。';

  @override
  String get keepOriginal => '保持原始';

  @override
  String get selectUpTo2000ItemsAtA => '同時選擇多達2000個項目。';

  @override
  String get couldNotSelectTheRecycleBinTryAgain => '不能選擇回收 Bin。 再試一次。';

  @override
  String get thisItemIsUnavailableItMayHaveExpired => '這個項目不可用。 它可能已經結束或改變了。';

  @override
  String get expiryUnavailable => '終止不可用';

  @override
  String get expiringToday => '今天結束';

  @override
  String get cancelSelection => '取消選擇';

  @override
  String get manageRecycleBin => '管理回收 Bin';

  @override
  String get selectItems => '選擇項目';

  @override
  String get emptyRecycleBin => '空白回收';

  @override
  String get recycleBinUnavailable => '回收不可用';

  @override
  String get recycleBinRequiresAndroid11 => '回收 Bin 需要 Android 11';

  @override
  String get nothingToRestore => '沒有什么可還原的';

  @override
  String get photosAndVideosMovedHereCanBeRestored => '在此移動的相片和影片可以在它們終止之前還原。';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      '這部裝置無法在 Nuvia 中顯示 Android 垃圾桶。';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      '顯示媒體 Android 為 Nuvia 提供。 Android 管理員終止。';

  @override
  String get loadMore => '載入更多';

  @override
  String get largeFiles => '大檔案';

  @override
  String get refresh => '清新';

  @override
  String get largePhotosAndVideos => '大型相片和影片';

  @override
  String get reviewFilesOf10MiBOrMore => '查看檔案 10 MiB 或更多';

  @override
  String get compareOriginalFilesOnDemand => '根據需求比較原始檔案';

  @override
  String get reviewMediaHeldByAndroid => '評論 媒體 由 Android';

  @override
  String get clearApplicationCache => '清晰的應用程式緩存';

  @override
  String get checkingRemovableCache => '查看可移除的儲存...';

  @override
  String get exactMatches => '精確的比賽';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      '比較可用的公共相片和影片。 每個組都保留一個原始。';

  @override
  String get findDuplicates => '查找 duplicates';

  @override
  String get cancelScan => '取消掃描';

  @override
  String get noExactDuplicatesFound => '沒有確切的復制發現';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      '顯示 256 個副本。 查看這些,然后再次掃描。';

  @override
  String get recycleBinRequiresAndroid11OrLater => '回收 Bin 需要 Android 11 或更晚。';

  @override
  String get reclaimableAfterPermanentRemoval => '永久移除后可取消。';

  @override
  String get largestFilesFirst => '第一大檔案';

  @override
  String get selectItemsToMoveToTheRecycleBin => '選擇項目,轉到回收 Bin。';

  @override
  String get noAccessibleFilesHere => '沒有可訪問的檔案';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '此操作支持高達 $countString 件。 選擇一個較小的組合。';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '共享頁面為 $countString 件開放';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 轉移到 回收 Bin';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 永久刪除';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 不可用';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 未能完成或驗證';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 添加到 喜愛。';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 從 喜愛中刪除';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString 不可用';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '選擇... $countString 發現';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name 最受歡迎';
  }

  @override
  String jumpToYear(String year) {
    return '跳到$year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '剩餘 $countString 天',
    );
    return '$_temp0';
  }

  @override
  String mediaExpiryLabel(String name, String expiry) {
    return '$name , $expiry';
  }

  @override
  String scanMediaProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 媒體輸入查看';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString名候選人無法閱讀。';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return '比賽 $numberString';
  }

  @override
  String launchStatus(String status) {
    return '啟動狀態: $status';
  }

  @override
  String get launchComplete => '完整';

  @override
  String get launchRecording => '錄制';

  @override
  String get launchIncomplete => '不完整';

  @override
  String get launchInterrupted => '被中斷';

  @override
  String get launchLegacy => '早期報告';

  @override
  String resetActiveFilters(int count) {
    return '重新設定過濾器($count活躍)';
  }

  @override
  String get internalStorage => '內部儲存';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => '為應用程式評分';

  @override
  String get playListingUnavailable => 'Nuvia 的商店頁面無法使用。';

  @override
  String get proHeadline => '|一起|打造更好的相簿。';

  @override
  String get proIntro => '如果 Nuvia 已成為你日常的一部分，歡迎幫助我們讓它保持美觀、流暢，並尊重隱私。';

  @override
  String get proIndependent => '支持獨立開發';

  @override
  String get proIndependentBody => '幫助 SimpleCraft 持續改進 Nuvia。';

  @override
  String get proAdFree => '永久無廣告';

  @override
  String get proAdFreeBody => '不受打擾，盡情回顧珍貴回憶。';

  @override
  String get proPersonalization => '專屬個人化';

  @override
  String get proPersonalizationBody => '支持者專屬圖示和強調色。';

  @override
  String get proRecognition => 'Pro 支持者徽章';

  @override
  String get proRecognitionBody => '一份小小的謝意。';

  @override
  String get proSupport => '支持 Nuvia';

  @override
  String get proUnavailable => '目前尚未開放購買。';

  @override
  String get proPurchaseInfo => '單次購買 · 無須訂閱';

  @override
  String get proRestore => '回復購買';

  @override
  String get proChecking => '正在驗證購買…';

  @override
  String get proCheckout => '正在開啟 Google Play…';

  @override
  String get proPending => '付款處理中。完成付款後即可解鎖權益。';

  @override
  String get proRestoring => '正在回復購買…';

  @override
  String get proRestored => '已回復購買。';

  @override
  String get proNoPurchase => '找不到 Nuvia Pro 的購買記錄。';

  @override
  String get proCanceled => '購買已取消。';

  @override
  String get proFailed => 'Google Play 帳單服務暫時無法使用，請稍後再試。';

  @override
  String get proFinalizing => '正在完成購買…';

  @override
  String get proUnconfirmed => 'Google Play 無法確認購買。';

  @override
  String get proThanks => '感謝你的支持。';

  @override
  String get proThanksBody => '有了你的支持，我們能繼續用心打造美觀、尊重隱私的軟體。';

  @override
  String get proSignoff => '謹致謝意，SimpleCraft。';

  @override
  String get proRewardChampagne => '香檳金';

  @override
  String get proRewardBronze => '古銅色';

  @override
  String get proRewardRose => '玫瑰香檳';

  @override
  String get similarPhotos => '相似照片';

  @override
  String get similarReview => '照片可能有差異，請逐張檢查。';

  @override
  String get noSimilarPhotos => '找不到相似照片';

  @override
  String get filterLandscape => '橫向';

  @override
  String get filterPortrait => '直向';

  @override
  String get filterWidth => '寬度';

  @override
  String get filterHeight => '高度';

  @override
  String get referencePhoto => '保留以供比較';
}
