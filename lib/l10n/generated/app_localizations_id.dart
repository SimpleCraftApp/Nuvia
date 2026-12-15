// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Indonesian (`id`).
class AppLocalizationsId extends AppLocalizations {
  AppLocalizationsId([String locale = 'id']) : super(locale);

  @override
  String get createDeviceAlbum => 'Buat album';

  @override
  String get renameDeviceAlbum => 'Ganti nama album';

  @override
  String get deviceAlbumName => 'Nama album';

  @override
  String get albumCreateLocation =>
      'Pilih folder induk di DCIM, Pictures, atau Movies.';

  @override
  String get albumRenameLocation => 'Pilih folder yang berisi album ini.';

  @override
  String get deviceAlbumCreated => 'Album dibuat.';

  @override
  String get deviceAlbumRenamed => 'Nama album diubah.';

  @override
  String get deviceAlbumConflict => 'Nama itu sudah digunakan.';

  @override
  String get deviceAlbumFailed =>
      'Periksa nama, folder, dan akses penyimpanan.';

  @override
  String get moveToDeviceAlbum => 'Pindahkan ke album';

  @override
  String get copyToDeviceAlbum => 'Salin ke album';

  @override
  String get searchDeviceAlbums => 'Cari album';

  @override
  String albumTransferProgress(int current, int total) {
    return 'Memproses $current dari $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'Selesai $done · Dilewati $skipped · Gagal $failed · Belum diproses $remaining · Belum pasti $unknown';
  }

  @override
  String get language => 'Bahasa';

  @override
  String get systemDefault => 'Default sistem';

  @override
  String get appDisplayLanguage => 'Bahasa tampilan aplikasi';

  @override
  String get searchLanguages => 'Cari bahasa';

  @override
  String get noMatchingLanguages => 'Tidak ada bahasa yang cocok';

  @override
  String get settings => 'Setelan';

  @override
  String get videoPlayback => 'Video dari playback';

  @override
  String get privacySecurity => 'Privasi dan keamanan';

  @override
  String get privateVault => 'Brankas pribadi';

  @override
  String get privateVaultSettings =>
      'Pengakuan Vault, Biometrik dan Perlindungan layar';

  @override
  String get appLock => 'Kunci aplikasi';

  @override
  String get appLockSettings => 'Unlocking, otomatis lock dan aplikasi terbaru';

  @override
  String get storageBackup => 'Penyimpanan & Backup';

  @override
  String get recycleBin => 'Sampah';

  @override
  String get reviewTrashedMedia => 'Meninjau dan memulihkan media yang rusak';

  @override
  String get duplicateFinder => 'Mencari Duplikat';

  @override
  String get compareExactFiles =>
      'Bandingkan file untuk pertandingan yang tepat';

  @override
  String get encryptedBackup => 'Pencadangan dan pemulihan Brankas pribadi';

  @override
  String get backupVaultMedia =>
      'Cadangkan foto dan video pribadi dengan aman.';

  @override
  String get galleryBackupRestore => 'Pencadangan & pemulihan galeri';

  @override
  String get backupGalleryMedia =>
      'Cadangkan media galeri, Favorit, dan setelan yang didukung.';

  @override
  String get preferences => 'preferensi';

  @override
  String get performanceDiagnostics => 'Diagnosis kinerja';

  @override
  String get resetPreferences => 'Reset keutamaan';

  @override
  String get restoreAppearanceDefaults =>
      'Mengembalikan tampilan dan galeri default';

  @override
  String get photos => 'Foto';

  @override
  String get albums => 'Album';

  @override
  String get favorites => 'Favorit';

  @override
  String get mediaManagementAccess => 'Akses pengelolaan media';

  @override
  String get mediaManagementDescription =>
      'Izinkan Nuvia mengelola foto dan video tanpa permintaan konfirmasi berulang dari sistem. Nuvia tetap akan meminta konfirmasi sebelum menghapus media.';

  @override
  String get accessAllowed => 'dibenarkan';

  @override
  String get accessNotAllowed => 'Tidak diizinkan';

  @override
  String get unavailable => 'Tidak tersedia';

  @override
  String get accessRequiresAndroid12 => 'Diperlukan Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android pengaturan manajemen media tidak tersedia.';

  @override
  String get movingToBin => 'Bergerak ke bin...';

  @override
  String get deleting => 'Menghapus...';

  @override
  String get restoring => 'Restorasi...';

  @override
  String get movedToBin => 'Beralih ke Recycle Bin.';

  @override
  String get permanentlyDeleted => 'secara permanen dihapus.';

  @override
  String get restored => 'yang dipulihkan.';

  @override
  String get noChangesMade => 'Tidak ada perubahan yang dilakukan.';

  @override
  String get trashFailed => 'Tidak bisa memindahkan item yang dipilih ke bin.';

  @override
  String get deleteFailed => 'Tidak bisa menghapus item yang dipilih.';

  @override
  String get restoreFailed => 'Tidak dapat memulihkan item yang dipilih.';

  @override
  String get confirmEmptyBin => 'Kembali ke Rekayasa Bin?';

  @override
  String get confirmDeletePermanently => 'Hapus permanen?';

  @override
  String get confirmMoveToBin => 'Pindahkan ke sampah?';

  @override
  String get deletePermanently => 'Hapus permanen';

  @override
  String get moveToBin => 'Pindahkan ke sampah';

  @override
  String get restore => 'Pulihkan';

  @override
  String get cancel => 'Batal';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Permanen menghapus akses media yang rusak, hingga $limitString item per konfirmasi. Barang-barang tersebut tidak dapat dipulihkan.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Item-item ini akan dihapus permanen dan tidak dapat dipulihkan dari sampah.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Anda dapat memulihkan item-item ini dari sampah sebelum masa simpannya habis.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Berakhir $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString terpilih';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString foto',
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
      other: '$countString video',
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
      other: '$countString item',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Warna aksen';

  @override
  String get customColor => 'Custom warna';

  @override
  String get general => 'Umum';

  @override
  String get interfaceFont => 'Fon antarmuka';

  @override
  String get interfaceScale => 'Skala antarmuka';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Sesuaikan ukuran elemen antarmuka.';

  @override
  String get navigationBar => 'Bilah navigasi';

  @override
  String get glassSizeAndPosition => 'Efek kaca, ukuran, dan posisi';

  @override
  String get theme => 'Tema';

  @override
  String get galleryAppearance => 'Tampilan galeri';

  @override
  String get animations => 'Animasi';

  @override
  String get interfaceMotion => 'Gerakan antarmuka';

  @override
  String get hapticFeedback => 'Respons sentuhan';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Rasakan getaran ringan saat berinteraksi.';

  @override
  String get gallery => 'Galeri';

  @override
  String get photoGrid => 'Rangkaian Foto';

  @override
  String get columnsPerRow => 'Kolom per urutan';

  @override
  String get albumGrid => 'Album dengan Grid';

  @override
  String get albumCoverSize => 'Album dengan ukuran cover';

  @override
  String get defaultTab => 'Tabel default';

  @override
  String get opensOnLaunch => 'Buka pada peluncuran';

  @override
  String get defaultSorting => 'Perkembangan default';

  @override
  String get timelineGrouping => 'Timeline kelompok';

  @override
  String get galleryLabels => 'Label Galeri';

  @override
  String get filenamesBadgesAndDateHeadings => 'Nama, tanda dan judul tanggal';

  @override
  String get moveToRecycleBin => 'Pindahkan ke sampah';

  @override
  String get searchPhotos => 'Cari foto';

  @override
  String get closeSearch => 'Pencarian dekat';

  @override
  String get clearSearch => 'Pencarian yang jelas';

  @override
  String get galleryOptions => 'Pilihan Galeri';

  @override
  String get closeGalleryOptions => 'Pilihan galeri dekat';

  @override
  String get sortBy => 'Serta dengan';

  @override
  String get sortDetails => 'Selengkapnya Detail';

  @override
  String get groupBy => 'kelompok oleh';

  @override
  String get gridColumns => 'Rangkaian Kolom';

  @override
  String get selectAll => 'Pilih semua';

  @override
  String removeMedia(String items) {
    return 'Menghapus $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString item dipilih',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size tersedia';
  }

  @override
  String storagePhotoSize(String size) {
    return 'Gambar $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'Video $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'lainnya digunakan $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$used dari $total terpakai · $available tersedia';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache dibersihkan. $size dibebaskan pada disk.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk pada cakera · $memory dalam memori';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size dalam salinan yang disahkan';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString berkas · $size per berkas',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference =>
      'Saya tidak bisa menyimpan preferensi ini.';

  @override
  String get playbackSpeed => 'Kecepatan Playback';

  @override
  String get removeLocationOnShare => 'Menghapus Lokasi di Share';

  @override
  String get videoDefaults => 'Video default';

  @override
  String get unavailableTapToTryAgain =>
      'tidak tersedia. Klik untuk mencoba lagi.';

  @override
  String get loading => 'Mengisi...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Berkongsi JPEG salinan dengan metadata dihapus. Format lainnya diblokir.';

  @override
  String get autoplayVideos => 'Autoplay video';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Bermain saat dibuka di galeri publik';

  @override
  String get startMuted => 'Mulai dengan mutasi';

  @override
  String get openVideosWithSoundOff => 'Buka video dengan sound off';

  @override
  String get rememberPosition => 'Ingat posisi';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Video-video publik baru-baru ini di mana Anda meninggalkan';

  @override
  String get cropToFill => 'tanaman untuk mengisi';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Mengisi layar bukannya menyesuaikan seluruh bingkai';

  @override
  String get repeatVideos => 'Ulangi video';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Mainkan kembali video saat berakhir';

  @override
  String feedbackInstructions(String address) {
    return 'Buka aplikasi email Anda dan tulis ke $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Versi $version · Dibangun $build';
  }

  @override
  String get sendFeedback => 'Mengirim Feedback';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'Email tidak tersedia di perangkat ini.';

  @override
  String get close => 'Tutup';

  @override
  String get madeWithBySimpleCraft => 'Dibuat dengan ❤️ oleh SimpleCraft.';

  @override
  String get aboutNuvia => 'Tentang Nuvia';

  @override
  String get nuviaLogo => 'Logo Nuvia';

  @override
  String get openSourceLicenses => 'Lisensi sumber terbuka';

  @override
  String get cancelOperation => 'Pembatalan Operasi';

  @override
  String get clearSelection => 'Seleksi yang jelas';

  @override
  String get shareSelected => 'Berkongsi Seleksi';

  @override
  String get removeSelectedMedia => 'Menghapus media yang dipilih';

  @override
  String get organizeSelection => 'Organisasi Seleksi';

  @override
  String get selectionActions => 'Tindakan Seleksi';

  @override
  String get loadingGallery => 'Galeri muatan';

  @override
  String get loadingYourGallery => 'Mengisi Galeri Anda';

  @override
  String get galleryIsUnavailable => 'Galeri tidak tersedia';

  @override
  String get tryCheckingMediaAccessAgain =>
      'Cobalah memeriksa akses media lagi.';

  @override
  String get retry => 'Kembali';

  @override
  String get allowAccessToYourMedia => 'Memungkinkan akses ke media Anda';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia menunjukkan foto dan video yang Anda izinkan pada perangkat ini.';

  @override
  String get openSettings => 'Buka setelan';

  @override
  String get allowAccess => 'Memberi akses';

  @override
  String get limitedLibraryAccess => 'akses perpustakaan terbatas';

  @override
  String get manageAccess => 'Manajemen Akses';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Menamatkan atau membatalkan tindakan Android saat ini.';

  @override
  String get couldNotCancelThisAction => 'Aksi ini tidak bisa dibatalkan.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Pilih titik akhir di dalam jendela scroll saat ini.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'Tidak ada item yang dapat diakses sesuai dengan pemilihan ini.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'Tidak bisa mengakhiri pemilihan media. Cobalah lagi.';

  @override
  String get mediaManagementIsUnavailable => 'Manajemen media tidak tersedia.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Mengembalikan barang-barang ini sebelum mereka tamat.';

  @override
  String get requiresAndroid11OrLater =>
      'Memerlukan Android 11 atau lebih lama.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'Pemulihan tidak tersedia setelah penghapusan permanen.';

  @override
  String get sharing => 'Berbagi...';

  @override
  String get noChangesMade2 => 'Tidak ada perubahan yang dilakukan';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Tidak ada yang dibagi. Hanya JPEG foto yang didukung dapat dibagikan tanpa lokasi. Periksa akses dan ruang yang tersedia';

  @override
  String get noMediaWasChanged => 'Media tidak berubah.';

  @override
  String get couldnTShareTheSelectedItems =>
      'Tidak bisa berbagi item yang dipilih.';

  @override
  String get chooseUpTo2000ItemsAtA => 'Pilih hingga 2.000 item sekaligus.';

  @override
  String get favoritesAreUpToDate => 'Favoritnya sampai saat ini.';

  @override
  String get couldNotUpdateFavorites => 'Tidak bisa update favorit.';

  @override
  String get copyToPrivateVault => 'Keterangan dari Private Vault';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Membuat salinan yang disulitkan. Original tinggal di galeri Anda.';

  @override
  String get moveToPrivateVault => 'Bergerak ke Private Vault';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Periksa salinan yang disulitkan, kemudian menghapus original dari galeri dengan Android persetujuan.';

  @override
  String get addToFavorites => 'Tambahkan ke Favorit';

  @override
  String get removeFromFavorites => 'Menghilangkan dari Favorit';

  @override
  String get selectAllMatchingItems => 'Pilih semua item yang cocok';

  @override
  String get selectRangeInThisWindow => 'Pilih rentang di jendela ini';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android akses ke asli ditolak. Awalnya disimpan.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'Private Vault tidak bisa dibuka. Cobalah lagi.';

  @override
  String get selecting => 'Memilih...';

  @override
  String get tapTheLastItemInTheRange => 'Tulis item terakhir dalam rentang';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'Bulan itu berada di luar garis waktu yang diisi.';

  @override
  String get thisItemIsNoLongerAvailable => 'Item ini tidak lagi tersedia.';

  @override
  String get couldNotLoadMedia => 'Tidak bisa memuat media';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Cobalah untuk memperbarui perpustakaan Anda lagi.';

  @override
  String get noFavoritesYet => 'Belum ada favorit';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Tekan hati di media penonton untuk menambahkan favorit.';

  @override
  String get noMatchingMedia => 'Tidak ada media yang cocok';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Cobalah pencarian yang berbeda atau ubah filter Anda.';

  @override
  String get noPhotosOrVideosYet => 'Belum ada foto atau video';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'Media yang dapat Anda akses akan muncul di sini secara otomatis.';

  @override
  String get selectDateGroup => 'Seleksi kelompok tanggal';

  @override
  String get retryLoadingMedia => 'Mengembalikan Media Loading';

  @override
  String get video => 'Video';

  @override
  String get photo => 'Foto';

  @override
  String get fastScroll => 'dengan cepat scroll';

  @override
  String get jumpToDate => 'Jump ke tanggal';

  @override
  String get jumpToLoadedDates => 'Jump ke tanggal yang diisi';

  @override
  String get dateTakenNewestFirst => 'Tanggal yang diambil · terbaru pertama';

  @override
  String get dateTakenOldestFirst => 'Tanggal yang diambil · Tertua pertama';

  @override
  String get dateAddedNewestFirst => 'Tanggal ditambahkan · terbaru pertama';

  @override
  String get dateAddedOldestFirst => 'Tanggal ditambahkan · Tertua pertama';

  @override
  String get filenameAToZ => 'Nama Filem: A sampai Z';

  @override
  String get filenameZToA => 'Nama Panggilan : Z sampai A';

  @override
  String get fileSizeLargestFirst => 'Ukuran file · yang terbesar pertama';

  @override
  String get fileSizeSmallestFirst => 'Ukuran file · Terkecil pertama';

  @override
  String get none => 'Tidak ada';

  @override
  String get day => 'hari';

  @override
  String get month => 'bulan';

  @override
  String get year => 'Tahun ini';

  @override
  String get unknownDate => 'Tanggal yang tidak diketahui';

  @override
  String get today => 'Hari ini';

  @override
  String get yesterday => 'kemarin';

  @override
  String get allMedia => 'Semua media';

  @override
  String get videos => 'Video';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'Tidak bisa mempersiapkan pengukuran peluncuran berikutnya.';

  @override
  String get aProfileTestingBuildIsRequired => 'Sebuah tes profil dibutuhkan.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android pengukuran tidak tersedia.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'untuk mengukur. Kembali ke galeri untuk menangkap sesi scrolling.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Memulai sesi, melayari galeri, kemudian kembali ke sini untuk berhenti dan menyalin laporan.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'Laporan mengandungi timing, memori dan permintaan menghitung.';

  @override
  String get stop => 'Hentikan';

  @override
  String get start => 'Mulai';

  @override
  String get reset => 'Restorasi';

  @override
  String get done => 'Selesai';

  @override
  String get performanceReportCopied => 'Laporan kinerja disalin';

  @override
  String get copyReport => 'Kopi Laporan';

  @override
  String get nextLaunchArmed => 'Peluncuran Bersenjata';

  @override
  String get recordNextLaunch => 'Rekor Peluncuran berikutnya';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Untuk peluncuran dingin, buka Android Settings → Apps → Nuvia → Force stop, kemudian buka lagi Nuvia dari ikon peluncuran. Simpan data aplikasi.';

  @override
  String get launchReportCopied => 'Laporan lanjutan disalin';

  @override
  String get copyLaunchReport => 'Kopi Laporan Peluncuran';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Prakiraan anggaran bingkai dan Android jendela waktu terpisah dari tampilan pembaharuan dan FPS yang disajikan.';

  @override
  String get yourGallery => 'Galeri Anda';

  @override
  String get recentPhotos => 'Foto baru-baru ini';

  @override
  String get tuesday18August => 'Selasa, 18 Agustus';

  @override
  String get followSystem => 'Ikuti sistem';

  @override
  String get light => 'Terang';

  @override
  String get dark => 'Gelap';

  @override
  String get amoledBlack => 'AMOLED hitam';

  @override
  String get fullAnimations => 'animasi penuh';

  @override
  String get reducedMotion => 'Mengurangi gerakan';

  @override
  String get minimalAnimations => 'Animasi Minimum';

  @override
  String get lastUsedTab => 'Tabel terakhir yang digunakan';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => 'Biru langit';

  @override
  String get orchid => 'Orkestra';

  @override
  String get copper => 'tembaga';

  @override
  String get rose => 'Mawar';

  @override
  String get wallpaper => 'Wallpaper';

  @override
  String get selected => 'Seleksi';

  @override
  String get wallpaperAccent => 'Aksi wallpaper';

  @override
  String get apply => 'Terapkan';

  @override
  String get hexColor => 'Hex warna';

  @override
  String get sixDigitsFrom09AndAF => '6 digit, dari 0–9 dan A–F';

  @override
  String get comfortable => 'nyaman';

  @override
  String get compact => 'Kompak';

  @override
  String get groupPhotosByDate => 'Foto kelompok berdasarkan tanggal';

  @override
  String get appliesWhenSortedByDate =>
      'berlaku ketika disusun berdasarkan tanggal';

  @override
  String get filenames => 'Nama Filem';

  @override
  String get videoDuration => 'Durasi Video';

  @override
  String get animatedMediaBadges => 'Media animasi badge';

  @override
  String get dateHeadings => 'Tanggal judul';

  @override
  String get resetGalleryPreferences => 'Memperbaiki preferensi galeri?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Restore default appearan, bahasa, startup dan gallery display settings. Media, favorit, vault, sandaran dan pengaturan keamanan Anda disimpan.';

  @override
  String get preferencesCouldNotBeReset =>
      'Keutamaan tidak dapat diatur kembali.';

  @override
  String get preferenceStorageIsUnavailable =>
      'Penyimpanan preferensi tidak tersedia.';

  @override
  String get all => 'Semua';

  @override
  String get favoritesOnly => 'Hanya Favorit';

  @override
  String get dateRange => 'Tanggal Rangkaian';

  @override
  String get clearDateRange => 'Tanggal yang jelas';

  @override
  String get folder => 'Folder';

  @override
  String get folderSelected => 'Folder yang dipilih';

  @override
  String get clearFolder => 'folder yang jelas';

  @override
  String get chooseFolder => 'Pilih folder';

  @override
  String get retryLoadingFolders => 'Mengembalikan Folders';

  @override
  String get noAccessibleFolders => 'Tidak ada folder yang tersedia';

  @override
  String get private => 'Privasi';

  @override
  String get couldNotLoadAlbums => 'Tidak bisa mengunggah album';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'Cobalah untuk memperbarui album Anda lagi.';

  @override
  String get noAlbumsYet => 'Belum ada album';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Album ini akan muncul secara otomatis.';

  @override
  String get deviceAlbums => 'Perangkat Album';

  @override
  String get about => 'Tentang';

  @override
  String get writeToSimpleCraft => 'Tuliskan pada SimpleCraft';

  @override
  String get privacyPolicy => 'Kebijakan Privasi';

  @override
  String get privacyPolicyLaunchFailed =>
      'Kebijakan Privasi tidak dapat dibuka. Coba buka alamatnya di browser.';

  @override
  String get versionAndLicenses => 'Versi dan lisensi';

  @override
  String get tinted => 'Tintur';

  @override
  String get frostedGlass => 'Kaca yang dibekukan';

  @override
  String get soft => 'lembut';

  @override
  String get balanced => 'Keseimbangan';

  @override
  String get strong => 'kuat';

  @override
  String get auto => 'mobil';

  @override
  String get disableBottomBarAutoHide =>
      'Tidak dapat disembunyikan bar bawah auto hiding';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Tinggalkan bar navigasi terlihat saat berselancar.';

  @override
  String get glass => 'kaca';

  @override
  String get glassStyle => 'Gaya kaca';

  @override
  String get glassStrength => 'Kekuatan kaca';

  @override
  String get glassColor => 'Warna kaca';

  @override
  String get glassBlur => 'Kaca Blur';

  @override
  String get glassOpacity => 'Opacitas kaca';

  @override
  String get shapeAndPosition => 'Bentuk dan Posisi';

  @override
  String get roundEnds => 'Ronde berakhir';

  @override
  String get glassHeight => 'Tingkat kaca';

  @override
  String get glassWidth => 'kaca lebar';

  @override
  String get barPosition => 'Posisi Bar';

  @override
  String get resetToDefaults => 'Kembali ke default';

  @override
  String get iconChoicesUnavailable => 'Ikon pilihan tidak tersedia';

  @override
  String get nuviaIcon => 'Ikon Nuvia';

  @override
  String get iconChangeFailed => 'Ikon perubahan gagal';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'Luncher Anda mungkin membutuhkan waktu untuk mengemas kini.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'Aku tidak bisa mengubah ikon peluncuran. Cobalah lagi.';

  @override
  String get appIconOnYourHomeScreen => 'Ikon aplikasi di layar utama';

  @override
  String get searchFilesAndFolders => 'File dan folder pencarian';

  @override
  String get newest => 'yang terbaru';

  @override
  String get oldest => 'yang tertua';

  @override
  String get name => 'Nama';

  @override
  String get size => 'Ukuran';

  @override
  String get availableWhenSortingByDate =>
      'Tersedia saat disusun berdasarkan tanggal.';

  @override
  String get deviceStorage => 'Penyimpanan perangkat';

  @override
  String get retryStorageOverview => 'Retry Penyimpanan Penilaian';

  @override
  String get readingInternalStorage => 'Membaca penyimpanan internal...';

  @override
  String get freeUpSpace => 'Percuma ruang';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'Penyimpanan tidak tersedia. Periksa akses media dan coba lagi.';

  @override
  String get compareOriginalFiles => 'Perbandingan file asli?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia membaca byte asli, termasuk lokasi tertanam ketika ada, untuk mengkonfirmasi pertandingan yang tepat. Semuanya tetap ada pada perangkat ini.';

  @override
  String get scanFiles => 'Scan file';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'Akses file asli diperlukan untuk perbandingan yang tepat.';

  @override
  String get scanCancelled => 'Scan dibatalkan.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'Saya tidak bisa membandingkan file ini. Periksa akses media dan coba lagi.';

  @override
  String get clearRemovableCache => 'Cache yang dapat dihapus?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Pembersih berakhir file sementara dan decoded mini cache. Media, sandaran, preferensi dan data vault disimpan.';

  @override
  String get clearCache => 'Cache yang jelas';

  @override
  String get couldNotClearTheCache => 'Saya tidak bisa membersihkan cache.';

  @override
  String get keepOriginal => 'Tetap asli';

  @override
  String get selectUpTo2000ItemsAtA => 'Pilih hingga 2.000 item sekaligus.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'Anda tidak bisa memilih Recycle Bin. Cobalah lagi.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'Item ini tidak tersedia. Ini mungkin telah berakhir atau berubah.';

  @override
  String get expiryUnavailable => 'Penundaan tidak tersedia';

  @override
  String get expiringToday => 'berakhir hari ini';

  @override
  String get cancelSelection => 'Pembatalan Seleksi';

  @override
  String get manageRecycleBin => 'Pengelolaan Kitar semula Bin';

  @override
  String get selectItems => 'Pilih item';

  @override
  String get emptyRecycleBin => 'Kembali ke Recycle Bin';

  @override
  String get recycleBinUnavailable => 'Rekayasa Bin Tidak tersedia';

  @override
  String get recycleBinRequiresAndroid11 =>
      'Kitar semula Bin membutuhkan Android 11';

  @override
  String get nothingToRestore => 'Tidak ada yang dapat dipulihkan';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Foto dan video yang dipindahkan di sini dapat dipulihkan sebelum berakhir.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'Perangkat ini tidak dapat menampilkan sampah Android di Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Menampilkan media Android membuat tersedia di Nuvia. Android pengelolaan berakhir.';

  @override
  String get loadMore => 'Mengisi Lebih Banyak';

  @override
  String get largeFiles => 'file besar';

  @override
  String get refresh => 'Membersihkan';

  @override
  String get largePhotosAndVideos => 'Foto dan video yang besar';

  @override
  String get reviewFilesOf10MiBOrMore => 'File review 10 MiB atau lebih';

  @override
  String get compareOriginalFilesOnDemand =>
      'Bandingkan file asli pada permintaan';

  @override
  String get reviewMediaHeldByAndroid =>
      'Media yang dipertimbangkan oleh Android';

  @override
  String get clearApplicationCache => 'Cache aplikasi yang jelas';

  @override
  String get checkingRemovableCache => 'Memeriksa cache yang dapat dihapus';

  @override
  String get exactMatches => 'Pertandingan yang tepat';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Bandingkan foto dan video publik yang dapat diakses. Satu original per kelompok selalu disimpan.';

  @override
  String get findDuplicates => 'Temukan duplikat';

  @override
  String get cancelScan => 'Membatalkan scan';

  @override
  String get noExactDuplicatesFound => 'Tidak ada duplikat yang ditemukan';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Menampilkan 256 salinan. Periksa ini, kemudian scan lagi.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'Kitar semula Bin membutuhkan Android 11 atau lebih lama.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Permohonan setelah penghapusan permanen.';

  @override
  String get largestFilesFirst => 'file terbesar pertama';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Pilih item untuk pindah ke Bin Kitar Semula.';

  @override
  String get noAccessibleFilesHere => 'Tidak ada file yang tersedia di sini';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Tindakan ini mendukung hingga $countString item. Pilih set yang lebih kecil.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Share sheet dibuka untuk $countString item';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString dipindahkan ke Recycle Bin';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString dihapus secara permanen';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString tidak tersedia';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString tidak dapat diselesaikan atau disahkan';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString ditambahkan ke Favorit.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString dihapus dari Favorit.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString tidak tersedia.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Memilih... $countString ditemukan';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, favorit';
  }

  @override
  String jumpToYear(String year) {
    return 'Pergi ke $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Tersisa $countString hari',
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

    return '$countString media entri diperiksa';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString calon tidak dapat dibaca.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Pertandingan $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'Status peluncuran: $status';
  }

  @override
  String get launchComplete => 'lengkap';

  @override
  String get launchRecording => 'Rekaman';

  @override
  String get launchIncomplete => 'Tidak lengkap';

  @override
  String get launchInterrupted => 'terputus';

  @override
  String get launchLegacy => 'Laporan sebelumnya';

  @override
  String resetActiveFilters(int count) {
    return 'Reset filter ($count aktif)';
  }

  @override
  String get internalStorage => 'Penyimpanan internal';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'Beri nilai';

  @override
  String get playListingUnavailable => 'Halaman Nuvia tidak tersedia.';

  @override
  String get proHeadline => '|Bersama|, jadikan galeri lebih baik.';

  @override
  String get proIntro =>
      'Jika Nuvia menemani keseharian Anda, bantu kami menjaganya tetap indah, cepat, dan menghormati privasi.';

  @override
  String get proIndependent => 'Dukung pengembangan independen';

  @override
  String get proIndependentBody =>
      'Bantu SimpleCraft terus menyempurnakan Nuvia.';

  @override
  String get proAdFree => 'Selalu bebas iklan';

  @override
  String get proAdFreeBody => 'Nikmati kenangan Anda tanpa gangguan.';

  @override
  String get proPersonalization => 'Personalisasi eksklusif';

  @override
  String get proPersonalizationBody =>
      'Ikon dan warna aksen khusus untuk pendukung.';

  @override
  String get proRecognition => 'Lencana pendukung Pro';

  @override
  String get proRecognitionBody => 'Tanda kecil terima kasih dari kami.';

  @override
  String get proSupport => 'Dukung Nuvia';

  @override
  String get proUnavailable => 'Pembelian belum tersedia.';

  @override
  String get proPurchaseInfo => 'Pembelian satu kali · Tanpa langganan';

  @override
  String get proRestore => 'Pulihkan pembelian';

  @override
  String get proChecking => 'Memeriksa pembelian…';

  @override
  String get proCheckout => 'Membuka Google Play…';

  @override
  String get proPending =>
      'Pembayaran tertunda. Manfaat aktif setelah pembayaran selesai.';

  @override
  String get proRestoring => 'Memulihkan pembelian…';

  @override
  String get proRestored => 'Pembelian dipulihkan.';

  @override
  String get proNoPurchase => 'Pembelian Nuvia Pro tidak ditemukan.';

  @override
  String get proCanceled => 'Pembelian dibatalkan.';

  @override
  String get proFailed =>
      'Penagihan Google Play tidak tersedia. Coba lagi nanti.';

  @override
  String get proFinalizing => 'Menyelesaikan pembelian…';

  @override
  String get proUnconfirmed =>
      'Google Play tidak dapat mengonfirmasi pembelian.';

  @override
  String get proThanks => 'Terima kasih atas dukungan Anda.';

  @override
  String get proThanksBody =>
      'Anda membantu kami terus membuat aplikasi yang indah, menjaga privasi, dan dirancang dengan cermat.';

  @override
  String get proSignoff => 'Salam hangat, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Sampanye';

  @override
  String get proRewardBronze => 'Perunggu';

  @override
  String get proRewardRose => 'Sampanye rosé';

  @override
  String get similarPhotos => 'Foto serupa';

  @override
  String get similarReview => 'Periksa setiap foto. Gambar bisa berbeda.';

  @override
  String get noSimilarPhotos => 'Tidak ada foto serupa';

  @override
  String get filterLandscape => 'Lanskap';

  @override
  String get filterPortrait => 'Potret';

  @override
  String get filterWidth => 'Lebar';

  @override
  String get filterHeight => 'Tinggi';

  @override
  String get referencePhoto => 'Simpan sebagai pembanding';
}
