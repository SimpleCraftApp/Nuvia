// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Japanese (`ja`).
class AppLocalizationsJa extends AppLocalizations {
  AppLocalizationsJa([String locale = 'ja']) : super(locale);

  @override
  String get createDeviceAlbum => 'アルバムを作成';

  @override
  String get renameDeviceAlbum => 'アルバム名を変更';

  @override
  String get deviceAlbumName => 'アルバム名';

  @override
  String get albumCreateLocation =>
      'DCIM、Pictures、Movies のいずれかにある親フォルダを選択してください。';

  @override
  String get albumRenameLocation => 'このアルバムが入っている親フォルダを選択してください。';

  @override
  String get deviceAlbumCreated => 'アルバムを作成しました。';

  @override
  String get deviceAlbumRenamed => 'アルバム名を変更しました。';

  @override
  String get deviceAlbumConflict => '同じ名前がすでにあります。';

  @override
  String get deviceAlbumFailed => '名前、フォルダ、ストレージへのアクセスを確認してください。';

  @override
  String get moveToDeviceAlbum => 'アルバムに移動';

  @override
  String get copyToDeviceAlbum => 'アルバムにコピー';

  @override
  String get searchDeviceAlbums => 'アルバムを検索';

  @override
  String albumTransferProgress(int current, int total) {
    return '$total 件中 $current 件目を処理中';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return '完了 $done 件 · スキップ $skipped 件 · 失敗 $failed 件 · 未処理 $remaining 件 · 未確認 $unknown 件';
  }

  @override
  String get language => '言語';

  @override
  String get systemDefault => 'システムの既定';

  @override
  String get appDisplayLanguage => 'アプリの表示言語';

  @override
  String get searchLanguages => '言語を検索';

  @override
  String get noMatchingLanguages => '一致する言語がありません';

  @override
  String get settings => '設定';

  @override
  String get videoPlayback => 'ビデオプレイバック';

  @override
  String get privacySecurity => 'プライバシーとセキュリティ';

  @override
  String get privateVault => 'プライベート保管庫';

  @override
  String get privateVaultSettings => 'Vault 認証、バイオメトリック、スクリーンセキュリティ';

  @override
  String get appLock => 'アプリロック';

  @override
  String get appLockSettings => 'オフロック、自動ロック、最新アプリ';

  @override
  String get storageBackup => 'ストレージ&バックアップ';

  @override
  String get recycleBin => 'ゴミ箱';

  @override
  String get reviewTrashedMedia => '廃棄されたメディアのレビューと復元';

  @override
  String get duplicateFinder => 'ダブル検索';

  @override
  String get compareExactFiles => '正確な試合のためのファイルを比較する';

  @override
  String get encryptedBackup => 'プライベート保管庫のバックアップと復元';

  @override
  String get backupVaultMedia => 'プライベートな写真や動画を安全にバックアップします。';

  @override
  String get galleryBackupRestore => 'ギャラリーのバックアップと復元';

  @override
  String get backupGalleryMedia => 'ギャラリーのメディア、お気に入り、対応する設定をバックアップします。';

  @override
  String get preferences => '優先順位';

  @override
  String get performanceDiagnostics => 'パフォーマンス診断';

  @override
  String get resetPreferences => '優先順位再設定';

  @override
  String get restoreAppearanceDefaults => '外観とギャラリーデフォルトの復元';

  @override
  String get photos => '写真';

  @override
  String get albums => 'アルバム';

  @override
  String get favorites => 'お気に入り';

  @override
  String get mediaManagementAccess => 'メディア管理の権限';

  @override
  String get mediaManagementDescription =>
      'システムの確認を毎回表示せずに、Nuviaが写真と動画を管理できるようにします。メディアを削除する前には、Nuviaが引き続き確認します。';

  @override
  String get accessAllowed => '許可';

  @override
  String get accessNotAllowed => '許されない';

  @override
  String get unavailable => '不適用';

  @override
  String get accessRequiresAndroid12 => '要件 Android 12';

  @override
  String get mediaManagementUnavailable => 'Android メディア管理の設定は利用できません。';

  @override
  String get movingToBin => 'ベンへ向かう...';

  @override
  String get deleting => '削除...';

  @override
  String get restoring => '復活...';

  @override
  String get movedToBin => 'リサイクル・ビンへ移動。';

  @override
  String get permanentlyDeleted => '永久に削除。';

  @override
  String get restored => '復活。';

  @override
  String get noChangesMade => '変更はありません。';

  @override
  String get trashFailed => '選択した項目をベンに移動することはできませんでした。';

  @override
  String get deleteFailed => '選択したアイテムは削除できませんでした。';

  @override
  String get restoreFailed => '選択したアイテムを復元することはできませんでした。';

  @override
  String get confirmEmptyBin => '空きリサイクルビン?';

  @override
  String get confirmDeletePermanently => '完全に削除しますか？';

  @override
  String get confirmMoveToBin => 'ゴミ箱に移動しますか？';

  @override
  String get deletePermanently => '完全に削除';

  @override
  String get moveToBin => 'ゴミ箱に移動';

  @override
  String get restore => '復元';

  @override
  String get cancel => 'キャンセル';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return '永久にアクセス可能なゴミメディアを削除し、確認ごとに最大$limitString件。 これらの項目は復元できません。';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'これらの項目は完全に削除され、ゴミ箱から復元できません。',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '保存期限が切れる前に、これらの項目をゴミ箱から復元できます。',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return '終了 $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 選ばれた';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '写真$countString枚',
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
      other: '動画$countString本',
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
      other: '$countString件',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'アクセントカラー';

  @override
  String get customColor => 'カスタム色';

  @override
  String get general => '一般';

  @override
  String get interfaceFont => 'インターフェースのフォント';

  @override
  String get interfaceScale => 'インターフェースの拡大率';

  @override
  String get adjustTheSizeOfInterfaceElements => 'インターフェースの各要素のサイズを調整します。';

  @override
  String get navigationBar => 'ナビゲーションバー';

  @override
  String get glassSizeAndPosition => 'ガラス効果、サイズ、位置';

  @override
  String get theme => 'テーマ';

  @override
  String get galleryAppearance => 'ギャラリーの外観';

  @override
  String get animations => 'アニメーション';

  @override
  String get interfaceMotion => '画面の動き';

  @override
  String get hapticFeedback => '触覚フィードバック';

  @override
  String get feelSubtleVibrationsDuringInteractions => '操作時に軽く振動します。';

  @override
  String get gallery => 'ギャラリー';

  @override
  String get photoGrid => '写真グリッド';

  @override
  String get columnsPerRow => 'コラム 連続';

  @override
  String get albumGrid => 'アルバムグリッド';

  @override
  String get albumCoverSize => 'アルバムカバーサイズ';

  @override
  String get defaultTab => 'デフォルトタブ';

  @override
  String get opensOnLaunch => 'オープン開始';

  @override
  String get defaultSorting => 'デフォルト分類';

  @override
  String get timelineGrouping => 'タイムライングループ';

  @override
  String get galleryLabels => 'ギャラリーラベル';

  @override
  String get filenamesBadgesAndDateHeadings => 'フィルネーム、バージョン、日付のタイトル';

  @override
  String get moveToRecycleBin => 'ゴミ箱に移動';

  @override
  String get searchPhotos => '検索写真';

  @override
  String get closeSearch => '密接検索';

  @override
  String get clearSearch => '明確な検索';

  @override
  String get galleryOptions => 'ギャラリーオプション';

  @override
  String get closeGalleryOptions => 'ギャラリーオプション';

  @override
  String get sortBy => '順序によって';

  @override
  String get sortDetails => '細部の分類';

  @override
  String get groupBy => 'グループ by';

  @override
  String get gridColumns => 'グリッドコラム';

  @override
  String get selectAll => 'すべてを選択';

  @override
  String removeMedia(String items) {
    return '削除 $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString件を選択中',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size 利用可能';
  }

  @override
  String storagePhotoSize(String size) {
    return '写真 $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'ビデオ $size';
  }

  @override
  String storageOtherSize(String size) {
    return '他の使用 $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$total 中 $used 使用中 · 空き $available';
  }

  @override
  String cacheCleared(String size) {
    return '$size ディスクにリリース';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return 'ディスク上の $disk · メモリ上の $memory';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size 確認されたコピー';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString件 · 各$size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => 'この優先順位を保存することはできません。';

  @override
  String get playbackSpeed => 'プレイバックスピード';

  @override
  String get removeLocationOnShare => 'シェアの位置を削除する';

  @override
  String get videoDefaults => '動画デフォルト';

  @override
  String get unavailableTapToTryAgain => '不適切。 再度試してみよう。';

  @override
  String get loading => '充電...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      '共有 JPEG コピー メタデータ削除 他のフォーマットがブロックされています。';

  @override
  String get autoplayVideos => 'Autoplay 動画';

  @override
  String get playWhenOpenedInThePublicGallery => '公開ギャラリーで開いたときにプレイする';

  @override
  String get startMuted => 'スタート ムーティー';

  @override
  String get openVideosWithSoundOff => 'オープンビデオ オーディオオフ';

  @override
  String get rememberPosition => 'ポジション覚えておく';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      '最近の公開ビデオをリサイクルして、あなたが離れた場所';

  @override
  String get cropToFill => '植物を満たす';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      '全フレームに合う代わりにスクリーンを満たす';

  @override
  String get repeatVideos => '動画の繰り返し';

  @override
  String get replayTheCurrentVideoWhenItEnds => '現在の動画を再生すると終了します';

  @override
  String feedbackInstructions(String address) {
    return 'メールアプリを開いて、$addressに書き込んでください。';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'バージョン $version · Build $build';
  }

  @override
  String get sendFeedback => 'フィードバック送信';

  @override
  String get emailIsUnavailableOnThisDevice => '電子メールはこのデバイスでは利用できません。';

  @override
  String get close => '閉じる';

  @override
  String get madeWithBySimpleCraft => 'SimpleCraftが❤️を込めて作りました。';

  @override
  String get aboutNuvia => 'Nuviaについて';

  @override
  String get nuviaLogo => 'Nuviaのロゴ';

  @override
  String get openSourceLicenses => 'オープンソースライセンス';

  @override
  String get cancelOperation => 'キャンセル作業';

  @override
  String get clearSelection => '明確な選択';

  @override
  String get shareSelected => '選ばれた共有';

  @override
  String get removeSelectedMedia => '選択したメディアを削除する';

  @override
  String get organizeSelection => '選択の組織化';

  @override
  String get selectionActions => '選択行動';

  @override
  String get loadingGallery => 'ロードギャラリー';

  @override
  String get loadingYourGallery => 'ギャラリーをアップロード';

  @override
  String get galleryIsUnavailable => 'ギャラリーは利用できません';

  @override
  String get tryCheckingMediaAccessAgain => 'またメディアのアクセスをチェックしてみてください。';

  @override
  String get retry => '帰還';

  @override
  String get allowAccessToYourMedia => 'あなたのメディアへのアクセスを許可する';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia は、このデバイスで許可する写真やビデオを表示します。';

  @override
  String get openSettings => '設定を開く';

  @override
  String get allowAccess => 'アクセス許可';

  @override
  String get limitedLibraryAccess => '図書館アクセス制限';

  @override
  String get manageAccess => 'アクセス管理';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      '現在の Android アクションを終了またはキャンセルします。';

  @override
  String get couldNotCancelThisAction => 'この行動をキャンセルすることはできませんでした。';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      '現在のスクリプトウィンドウ内でエンドポイントを選択します。';

  @override
  String get noAccessibleItemsMatchThisSelection => 'アクセス可能なアイテムはこの選択に合わない。';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'メディアの選択を終わらせることはできません。 また試してみる。';

  @override
  String get mediaManagementIsUnavailable => 'メディア管理は利用できません。';

  @override
  String get restoreTheseItemsBeforeTheyExpire => 'これらの項目が終了する前に復元します。';

  @override
  String get requiresAndroid11OrLater => 'Android 11 またはそれ以降が必要です。';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion => '復元は永久削除後に利用できません。';

  @override
  String get sharing => '共有...';

  @override
  String get noChangesMade2 => '変更なし';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      '何も共有しない。 サポートされている写真は JPEG のみ、場所なしで共有できます。 アクセスと利用可能なスペースをチェックする';

  @override
  String get noMediaWasChanged => 'メディアは変わらなかった。';

  @override
  String get couldnTShareTheSelectedItems => '選択したアイテムを共有することはできませんでした。';

  @override
  String get chooseUpTo2000ItemsAtA => '同時に最大2000件の項目を選択します。';

  @override
  String get favoritesAreUpToDate => 'お気に入りは現在まで。';

  @override
  String get couldNotUpdateFavorites => 'お気に入りは更新できません。';

  @override
  String get copyToPrivateVault => 'プライベートワルトへのコピー';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      '確認された暗号化されたコピーを作成します。 オリジナルはギャラリーに残ります。';

  @override
  String get moveToPrivateVault => 'プライベートワルトへ移動';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      '暗号化されたコピーを確認し、Androidの同意を得てギャラリーからオリジナルを削除します。';

  @override
  String get addToFavorites => 'お気に入りに追加';

  @override
  String get removeFromFavorites => 'お気に入りから削除';

  @override
  String get selectAllMatchingItems => 'すべての適合項目を選択';

  @override
  String get selectRangeInThisWindow => 'このウィンドウで範囲を選択する';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android オリジナルへのアクセスは拒否されました。 オリジナルが保存されました。';

  @override
  String get privateVaultCouldNotOpenTryAgain => 'プライベートワルトは開けられなかった。 また試してみる。';

  @override
  String get selecting => '選択...';

  @override
  String get tapTheLastItemInTheRange => '範囲内の最後の項目をタップする';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline => 'この月は、充電されたタイムラインの外です。';

  @override
  String get thisItemIsNoLongerAvailable => 'この項目はもはや利用できません。';

  @override
  String get couldNotLoadMedia => 'メディアを充電することはできません';

  @override
  String get tryAgainToRefreshYourLibrary => '図書館を再開してみてください。';

  @override
  String get noFavoritesYet => 'まだお気に入りはありません';

  @override
  String get tapTheHeartInTheMediaViewerTo => 'メディアの視聴者に心を押して、お気に入りを追加します。';

  @override
  String get noMatchingMedia => '一致するメディアがありません';

  @override
  String get tryADifferentSearchOrChangeYourFilters => '別の検索を試すか、フィルターを変更するか。';

  @override
  String get noPhotosOrVideosYet => 'まだ写真やビデオはありません';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'アクセスできるメディアは、自動的にここに表示されます。';

  @override
  String get selectDateGroup => 'デートグループを選択';

  @override
  String get retryLoadingMedia => 'リリース ロードメディア';

  @override
  String get video => '動画';

  @override
  String get photo => '写真';

  @override
  String get fastScroll => 'スピードスクロール';

  @override
  String get jumpToDate => 'ジャンプ日付';

  @override
  String get jumpToLoadedDates => '積み重ねられた日付にジャンプ';

  @override
  String get dateTakenNewestFirst => '日付 · 最新初';

  @override
  String get dateTakenOldestFirst => '日付 · 最古の最初';

  @override
  String get dateAddedNewestFirst => '追加日 · 最新初';

  @override
  String get dateAddedOldestFirst => '日付 追加 · 最古の最初';

  @override
  String get filenameAToZ => 'フィルネーム · A から Z';

  @override
  String get filenameZToA => 'フィルネーム · Z から A';

  @override
  String get fileSizeLargestFirst => 'ファイルサイズ · 最大 1';

  @override
  String get fileSizeSmallestFirst => 'ファイルサイズ · 最小1';

  @override
  String get none => '誰も';

  @override
  String get day => '日々';

  @override
  String get month => '月';

  @override
  String get year => '年間';

  @override
  String get unknownDate => '未知日付';

  @override
  String get today => '今日';

  @override
  String get yesterday => '昨日';

  @override
  String get allMedia => 'すべてのメディア';

  @override
  String get videos => '動画';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement => '次回の打ち上げ測定はできなかった。';

  @override
  String get aProfileTestingBuildIsRequired => 'プロフィールテスト構築が必要です。';

  @override
  String get androidMeasurementsAreUnavailable => 'Android 測定は利用できません。';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      '測定 ギャラリーに戻って、スローリングセッションを撮影します。';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'セッションを開始し、ギャラリーをサーフィンし、ここに戻り、停止し、レポートをコピーします。';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'レポートにはタイミング、メモリ、およびリクエスト数が含まれています。';

  @override
  String get stop => '停止';

  @override
  String get start => 'スタート';

  @override
  String get reset => 'リセット';

  @override
  String get done => '完了';

  @override
  String get performanceReportCopied => 'パフォーマンスレポートコピー';

  @override
  String get copyReport => 'レポートコピー';

  @override
  String get nextLaunchArmed => '次 打ち上げ 武装';

  @override
  String get recordNextLaunch => 'レコード 次のリリース';

  @override
  String get waitForNextLaunchArmedForACold =>
      '冷たいリリースには、Android Settings → Apps → Nuvia → Force stop を開いて、そのリリースアイコンから Nuvia を再開します。 アプリデータを保存';

  @override
  String get launchReportCopied => 'リリースレポートコピー';

  @override
  String get copyLaunchReport => 'リリースレポートのコピー';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'フレーム予算の推定と Android ウィンドウの期限は、ディスプレイの更新とプレゼンテーションの FPS から分離されます。';

  @override
  String get yourGallery => 'あなたのギャラリー';

  @override
  String get recentPhotos => '最近の写真';

  @override
  String get tuesday18August => '8月18日 火曜日';

  @override
  String get followSystem => 'システム設定に従う';

  @override
  String get light => 'ライト';

  @override
  String get dark => 'ダーク';

  @override
  String get amoledBlack => 'AMOLED ブラック';

  @override
  String get fullAnimations => '全アニメーション';

  @override
  String get reducedMotion => '動きの減少';

  @override
  String get minimalAnimations => '最小アニメーション';

  @override
  String get lastUsedTab => '最後に使われたタブ';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => '空色';

  @override
  String get orchid => 'オーケストラ';

  @override
  String get copper => '銅';

  @override
  String get rose => 'ローズ';

  @override
  String get wallpaper => '壁紙';

  @override
  String get selected => '選出';

  @override
  String get wallpaperAccent => '壁紙の焦点';

  @override
  String get apply => '適用';

  @override
  String get hexColor => 'ヘックス色';

  @override
  String get sixDigitsFrom09AndAF => '六つの数字、0−9とA−F';

  @override
  String get comfortable => '快適';

  @override
  String get compact => 'コンパクト';

  @override
  String get groupPhotosByDate => '日付によるグループ写真';

  @override
  String get appliesWhenSortedByDate => '日付によって分類された場合に適用';

  @override
  String get filenames => 'フィルネーム';

  @override
  String get videoDuration => 'ビデオ期間';

  @override
  String get animatedMediaBadges => 'アニメメーションメディアバッグ';

  @override
  String get dateHeadings => '日付 タイトル';

  @override
  String get resetGalleryPreferences => 'ギャラリーの好みは?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'デフォルト外観、言語、スタートアップ、ギャラリーディスプレイの設定を復元します。 メディア、お気に入り、ワルト、バックアップ、セキュリティ設定が保存されています。';

  @override
  String get preferencesCouldNotBeReset => '優先順位は再設定できません。';

  @override
  String get preferenceStorageIsUnavailable => '優先ストレージは利用できません。';

  @override
  String get all => 'すべての';

  @override
  String get favoritesOnly => 'お気に入りだけ';

  @override
  String get dateRange => '日程範囲';

  @override
  String get clearDateRange => '明確な日程範囲';

  @override
  String get folder => 'フォルダー';

  @override
  String get folderSelected => 'フォルダー 選択';

  @override
  String get clearFolder => '明るいフォルダー';

  @override
  String get chooseFolder => 'フォルダーを選択';

  @override
  String get retryLoadingFolders => '返品ロードフォルダー';

  @override
  String get noAccessibleFolders => 'アクセスできないフォルダー';

  @override
  String get private => 'プライベル';

  @override
  String get couldNotLoadAlbums => 'アルバムをアップロードできない';

  @override
  String get tryAgainToRefreshYourAlbums => 'またアルバムを更新してみてください。';

  @override
  String get noAlbumsYet => 'まだアルバムなし';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'デバイスアルバムは自動的にここに表示されます。';

  @override
  String get deviceAlbums => 'デバイスアルバム';

  @override
  String get about => 'について';

  @override
  String get writeToSimpleCraft => '投稿者: SimpleCraft';

  @override
  String get privacyPolicy => 'プライバシーポリシー';

  @override
  String get privacyPolicyLaunchFailed =>
      'プライバシーポリシーを開けませんでした。ブラウザでアドレスを開いてみてください。';

  @override
  String get versionAndLicenses => 'バージョンとライセンス';

  @override
  String get tinted => 'テント';

  @override
  String get frostedGlass => '冷凍ガラス';

  @override
  String get soft => '柔らか';

  @override
  String get balanced => 'バランス';

  @override
  String get strong => '強い';

  @override
  String get auto => '自動車';

  @override
  String get disableBottomBarAutoHide => 'ダウン バー 自動 隠し';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'スローリング中にナビゲーションバーを見ることができます。';

  @override
  String get glass => 'ガラス';

  @override
  String get glassStyle => 'ガラススタイル';

  @override
  String get glassStrength => 'ガラスの強さ';

  @override
  String get glassColor => 'ガラス色';

  @override
  String get glassBlur => 'ガラスブルー';

  @override
  String get glassOpacity => 'ガラス不透明';

  @override
  String get shapeAndPosition => '形と位置';

  @override
  String get roundEnds => 'ラウンド終了';

  @override
  String get glassHeight => 'ガラスの高さ';

  @override
  String get glassWidth => 'ガラス幅';

  @override
  String get barPosition => 'バーポジション';

  @override
  String get resetToDefaults => 'デフォルトに戻る';

  @override
  String get iconChoicesUnavailable => 'アイコン 選択肢 未利用';

  @override
  String get nuviaIcon => 'Nuviaのアイコン';

  @override
  String get iconChangeFailed => 'アイコン変更が失敗';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'アップデートにはしばらくの時間がかかるかもしれません。';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'ラウンチャーアイコンを変えることはできません。 また試してみる。';

  @override
  String get appIconOnYourHomeScreen => 'ホーム画面のアプリアイコン';

  @override
  String get searchFilesAndFolders => '検索ファイルとフォルダー';

  @override
  String get newest => '最新';

  @override
  String get oldest => '最年長';

  @override
  String get name => '名称';

  @override
  String get size => 'サイズ';

  @override
  String get availableWhenSortingByDate => '日付によって分類する場合に利用可能です。';

  @override
  String get deviceStorage => 'デバイスのストレージ';

  @override
  String get retryStorageOverview => 'リトリーストレージ概要';

  @override
  String get readingInternalStorage => '内部ストレージの読み方...';

  @override
  String get freeUpSpace => '自由空間';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'ストレージは利用できません。 メディアのアクセスをチェックし、再度試してみてください。';

  @override
  String get compareOriginalFiles => 'オリジナルファイルを比較する?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia は、正確な試合を確認するために、既存の位置を含むオリジナルのバイトを読み取ります。 すべてがこのデバイスに残っている。';

  @override
  String get scanFiles => 'スキャンファイル';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'オリジナルファイルアクセスは、正確な比較のために必要です。';

  @override
  String get scanCancelled => 'スキャンがキャンセル';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'これらのファイルを比較することはできません。 メディアのアクセスをチェックし、再度試してみてください。';

  @override
  String get clearRemovableCache => '清潔なキャッシュ?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'クリーアーズは一時的なファイルを終了し、暗号キャッシュを解読しました。 メディア、バックアップ、好み、およびバウルトデータが保存されます。';

  @override
  String get clearCache => '明るいキャッシュ';

  @override
  String get couldNotClearTheCache => 'キャッシュを解き明かすことはできませんでした。';

  @override
  String get keepOriginal => 'オリジナル保存';

  @override
  String get selectUpTo2000ItemsAtA => '同時に最大2000件の項目を選択します。';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'リサイクルビンを選択できませんでした。 また試してみる。';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'この項目は利用できません。 終了または変更される可能性があります。';

  @override
  String get expiryUnavailable => '終了未利用';

  @override
  String get expiringToday => '今日終了';

  @override
  String get cancelSelection => '選択キャンセル';

  @override
  String get manageRecycleBin => 'リサイクル・ビン管理';

  @override
  String get selectItems => 'アイテムを選択';

  @override
  String get emptyRecycleBin => '空きリサイクルビン';

  @override
  String get recycleBinUnavailable => 'リサイクル 未利用';

  @override
  String get recycleBinRequiresAndroid11 => 'リサイクル ビン 必要 Android 11';

  @override
  String get nothingToRestore => '回復するものはない';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'ここに移動した写真やビデオは、それらが終了する前に復元することができます。';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'この端末では、Androidのゴミ箱をNuviaに表示できません。';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'メディアを表示する Android は Nuvia で利用できます。 Android マネジメントが終了しました。';

  @override
  String get loadMore => 'もっと充電';

  @override
  String get largeFiles => '大ファイル';

  @override
  String get refresh => 'リフレッシュ';

  @override
  String get largePhotosAndVideos => '大きな写真とビデオ';

  @override
  String get reviewFilesOf10MiBOrMore => 'レビューファイル 10 MiB またはそれ以上';

  @override
  String get compareOriginalFilesOnDemand => 'オリジナルファイルを要求に応じて比較する';

  @override
  String get reviewMediaHeldByAndroid => 'レビュー メディア Android';

  @override
  String get clearApplicationCache => '明確なアプリケーションキャッシュ';

  @override
  String get checkingRemovableCache => '削除可能なキャッシュチェック...';

  @override
  String get exactMatches => '正確な試合';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'アクセス可能な公共の写真やビデオを比較します。 グループごとにオリジナル1枚は常に保管されています。';

  @override
  String get findDuplicates => 'ダブルを見つける';

  @override
  String get cancelScan => 'スキャンをキャンセル';

  @override
  String get noExactDuplicatesFound => '正確な複製は見つかりません';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      '256枚のコピーを表示します。 これを振り返り、再度スキャンします。';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'リサイクル Bin は Android 11 またはそれ以降を必要とします。';

  @override
  String get reclaimableAfterPermanentRemoval => '永久撤去の後にお返事します。';

  @override
  String get largestFilesFirst => 'ファーストファイル';

  @override
  String get selectItemsToMoveToTheRecycleBin => 'アイテムを選択してリサイクルビンに移動します。';

  @override
  String get noAccessibleFilesHere => 'ここにアクセスできないファイル';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'このアクションは最大$countString項目をサポートしています。 小さなセットを選択します。';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'シェア ページ オープン $countString 項目';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString リサイクルビンに移動';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 永久削除';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 未利用';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString 完成または確認できませんでした';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString お気に入りに追加されました。';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString お気に入りから削除。';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString 利用できません。';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '選択... $countString 見つかりました';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name お気に入り';
  }

  @override
  String jumpToYear(String year) {
    return 'ジャンプ $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '残り$countString日',
    );
    return '$_temp0';
  }

  @override
  String mediaExpiryLabel(String name, String expiry) {
    return '$name、$expiry';
  }

  @override
  String scanMediaProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString メディア エントリー チェック';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString人の候補者は読めなかった。';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return '試合 $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'スタートステータス: $status';
  }

  @override
  String get launchComplete => '完全';

  @override
  String get launchRecording => '録音';

  @override
  String get launchIncomplete => '未完成';

  @override
  String get launchInterrupted => '中断';

  @override
  String get launchLegacy => '以前のレポート';

  @override
  String resetActiveFilters(int count) {
    return 'リセット フィルター ($count アクティブ)';
  }

  @override
  String get internalStorage => '内部ストレージ';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'アプリを評価';

  @override
  String get playListingUnavailable => 'Nuvia のストアページは利用できません。';

  @override
  String get proHeadline => '|一緒に|、もっと良いギャラリーへ。';

  @override
  String get proIntro => 'Nuvia が日常の一部なら、美しく、軽快で、プライバシーを守るギャラリーづくりを応援してください。';

  @override
  String get proIndependent => '独立した開発を支援';

  @override
  String get proIndependentBody => 'SimpleCraft が Nuvia をさらに改善する力になります。';

  @override
  String get proAdFree => 'いつでも広告なし';

  @override
  String get proAdFreeBody => '思い出を途切れることなく楽しめます。';

  @override
  String get proPersonalization => '限定のカスタマイズ';

  @override
  String get proPersonalizationBody => 'サポーター限定のアイコンとアクセントカラー。';

  @override
  String get proRecognition => 'Pro サポーターバッジ';

  @override
  String get proRecognitionBody => '感謝の気持ちを込めた小さな印です。';

  @override
  String get proSupport => 'Nuvia を応援する';

  @override
  String get proUnavailable => '購入はまだご利用いただけません。';

  @override
  String get proPurchaseInfo => '買い切り · 定期購入なし';

  @override
  String get proRestore => '購入を復元';

  @override
  String get proChecking => '購入を確認しています…';

  @override
  String get proCheckout => 'Google Play を開いています…';

  @override
  String get proPending => 'お支払いを確認中です。完了後に特典が利用できます。';

  @override
  String get proRestoring => '購入を復元しています…';

  @override
  String get proRestored => '購入を復元しました。';

  @override
  String get proNoPurchase => 'Nuvia Pro の購入が見つかりませんでした。';

  @override
  String get proCanceled => '購入をキャンセルしました。';

  @override
  String get proFailed => 'Google Play でお支払いできません。しばらくしてからお試しください。';

  @override
  String get proFinalizing => '購入手続きを完了しています…';

  @override
  String get proUnconfirmed => 'Google Play で購入を確認できませんでした。';

  @override
  String get proThanks => 'ご支援ありがとうございます。';

  @override
  String get proThanksBody => '美しく、プライバシーを大切にしたソフトウェアを丁寧に作り続ける力になります。';

  @override
  String get proSignoff => '感謝を込めて、SimpleCraft。';

  @override
  String get proRewardChampagne => 'シャンパン';

  @override
  String get proRewardBronze => 'ブロンズ';

  @override
  String get proRewardRose => 'ロゼシャンパン';

  @override
  String get similarPhotos => '似ている写真';

  @override
  String get similarReview => '写真ごとに違いがないか確認してください。';

  @override
  String get noSimilarPhotos => '似ている写真はありません';

  @override
  String get filterLandscape => '横向き';

  @override
  String get filterPortrait => '縦向き';

  @override
  String get filterWidth => '幅';

  @override
  String get filterHeight => '高さ';

  @override
  String get referencePhoto => '比較用に残す';
}
