// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for German (`de`).
class AppLocalizationsDe extends AppLocalizations {
  AppLocalizationsDe([String locale = 'de']) : super(locale);

  @override
  String get createDeviceAlbum => 'Album erstellen';

  @override
  String get renameDeviceAlbum => 'Album umbenennen';

  @override
  String get deviceAlbumName => 'Albumname';

  @override
  String get albumCreateLocation =>
      'Wähle einen übergeordneten Ordner in DCIM, Pictures oder Movies aus.';

  @override
  String get albumRenameLocation =>
      'Wähle den Ordner aus, der dieses Album enthält.';

  @override
  String get deviceAlbumCreated => 'Album erstellt.';

  @override
  String get deviceAlbumRenamed => 'Album umbenannt.';

  @override
  String get deviceAlbumConflict => 'Der Name ist bereits vergeben.';

  @override
  String get deviceAlbumFailed => 'Prüfe Namen, Ordner und Speicherzugriff.';

  @override
  String get moveToDeviceAlbum => 'In Album verschieben';

  @override
  String get copyToDeviceAlbum => 'In Album kopieren';

  @override
  String get searchDeviceAlbums => 'Alben suchen';

  @override
  String albumTransferProgress(int current, int total) {
    return '$current von $total werden verarbeitet';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return '$done abgeschlossen · $skipped übersprungen · $failed fehlgeschlagen · $remaining unbearbeitet · $unknown unklar';
  }

  @override
  String get language => 'Sprache';

  @override
  String get systemDefault => 'Systemstandard';

  @override
  String get appDisplayLanguage => 'App-Sprache';

  @override
  String get searchLanguages => 'Sprachen suchen';

  @override
  String get noMatchingLanguages => 'Keine passenden Sprachen';

  @override
  String get settings => 'Einstellungen';

  @override
  String get videoPlayback => 'Videowiedergabe';

  @override
  String get privacySecurity => 'Datenschutz und Sicherheit';

  @override
  String get privateVault => 'Privater Tresor';

  @override
  String get privateVaultSettings =>
      'Vault-Anmeldeinformationen, Biometrie und Bildschirmschutz';

  @override
  String get appLock => 'App-Sperre';

  @override
  String get appLockSettings =>
      'Entsperren, automatische Sperre und aktuelle Apps';

  @override
  String get storageBackup => 'Speicher und Sicherung';

  @override
  String get recycleBin => 'Papierkorb';

  @override
  String get reviewTrashedMedia =>
      'Überprüfung und Wiederherstellung von trashed media';

  @override
  String get duplicateFinder => 'Duplikate Finde';

  @override
  String get compareExactFiles =>
      'Vergleichen Sie Dateien für exakte Übereinstimmungen';

  @override
  String get encryptedBackup => 'Privaten Tresor sichern und wiederherstellen';

  @override
  String get backupVaultMedia => 'Sichere deine privaten Fotos und Videos.';

  @override
  String get galleryBackupRestore => 'Galerie sichern und wiederherstellen';

  @override
  String get backupGalleryMedia =>
      'Sichere Galeriedateien, Favoriten und unterstützte Einstellungen.';

  @override
  String get preferences => 'Präferenzen';

  @override
  String get performanceDiagnostics => 'Leistungsdiagnose';

  @override
  String get resetPreferences => 'Reset Präferenzen';

  @override
  String get restoreAppearanceDefaults =>
      'Wiederherstellung des Erscheinungsbilds und der Galeriestandards';

  @override
  String get photos => 'Fotos';

  @override
  String get albums => 'Alben';

  @override
  String get favorites => 'Favoriten';

  @override
  String get mediaManagementAccess => 'Berechtigung zur Medienverwaltung';

  @override
  String get mediaManagementDescription =>
      'Erlaube Nuvia, Fotos und Videos ohne wiederholte Systemabfragen zu verwalten. Nuvia fragt weiterhin nach, bevor Medien gelöscht werden.';

  @override
  String get accessAllowed => 'Erlaubt';

  @override
  String get accessNotAllowed => 'Nicht zulässig';

  @override
  String get unavailable => 'Nicht verfügbar';

  @override
  String get accessRequiresAndroid12 => 'Erfordert Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android Media Management Einstellungen sind nicht verfügbar.';

  @override
  String get movingToBin => 'Umzug in den Bin...';

  @override
  String get deleting => 'Streichung...';

  @override
  String get restoring => 'Restaurierung...';

  @override
  String get movedToBin => 'In den Papierkorb verschoben.';

  @override
  String get permanentlyDeleted => 'Endgültig gelöscht.';

  @override
  String get restored => 'Wiederhergestellt.';

  @override
  String get noChangesMade => 'Es wurden keine Änderungen vorgenommen.';

  @override
  String get trashFailed =>
      'Konnte die ausgewählten Elemente nicht in den Papierkorb verschieben.';

  @override
  String get deleteFailed =>
      'Die ausgewählten Elemente konnten nicht gelöscht werden.';

  @override
  String get restoreFailed =>
      'Die ausgewählten Elemente konnten nicht wiederhergestellt werden.';

  @override
  String get confirmEmptyBin => 'Leerer Papierkorb?';

  @override
  String get confirmDeletePermanently => 'Endgültig löschen?';

  @override
  String get confirmMoveToBin => 'In den Papierkorb verschieben?';

  @override
  String get deletePermanently => 'Endgültig löschen';

  @override
  String get moveToBin => 'In den Papierkorb';

  @override
  String get restore => 'Wiederherstellen';

  @override
  String get cancel => 'Abbrechen';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Lösche zugängliche Medien im Papierkorb endgültig, bis zu $limitString Elemente pro Bestätigung. Sie können nicht wiederhergestellt werden.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Diese Elemente werden endgültig gelöscht und können nicht aus dem Papierkorb wiederhergestellt werden.',
      one:
          'Dieses Element wird endgültig gelöscht und kann nicht aus dem Papierkorb wiederhergestellt werden.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Du kannst diese Elemente vor Ablauf der Frist aus dem Papierkorb wiederherstellen.',
      one:
          'Du kannst dieses Element vor Ablauf der Frist aus dem Papierkorb wiederherstellen.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Läuft ab $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString ausgewählt';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString Fotos',
      one: '$countString Foto',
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
      other: '$countString Videos',
      one: '$countString Video',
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
      other: '$countString Elemente',
      one: '$countString Element',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Akzentfarbe';

  @override
  String get customColor => 'Kundenspezifische Farbe';

  @override
  String get general => 'Allgemein';

  @override
  String get interfaceFont => 'Schriftart der Oberfläche';

  @override
  String get interfaceScale => 'Größe der Oberfläche';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Passen Sie die Größe der Schnittstellenelemente an.';

  @override
  String get navigationBar => 'Navigationsleiste';

  @override
  String get glassSizeAndPosition => 'Glas, Größe und Position';

  @override
  String get theme => 'Design';

  @override
  String get galleryAppearance => 'Aussehen der Galerie';

  @override
  String get animations => 'Animationen';

  @override
  String get interfaceMotion => 'Schnittstellenbewegung';

  @override
  String get hapticFeedback => 'Haptisches Feedback';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Spüren Sie subtile Vibrationen während der Interaktionen.';

  @override
  String get gallery => 'Galerie';

  @override
  String get photoGrid => 'Fotoraster';

  @override
  String get columnsPerRow => 'Spalten je Zeile';

  @override
  String get albumGrid => 'Album-Raster';

  @override
  String get albumCoverSize => 'Album Cover Größe';

  @override
  String get defaultTab => 'Standard-Tabelle';

  @override
  String get opensOnLaunch => 'Geöffnet beim Start';

  @override
  String get defaultSorting => 'Standardsortierung';

  @override
  String get timelineGrouping => 'Zeitleistengruppierung';

  @override
  String get galleryLabels => 'Galerie-Etiketten';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'Dateinamen, Abzeichen und Datumsüberschriften';

  @override
  String get moveToRecycleBin => 'In den Papierkorb verschieben';

  @override
  String get searchPhotos => 'Fotos suchen';

  @override
  String get closeSearch => 'Nähere Angaben';

  @override
  String get clearSearch => 'Klare Suche';

  @override
  String get galleryOptions => 'Galerieoptionen';

  @override
  String get closeGalleryOptions => 'Galerie-Optionen schließen';

  @override
  String get sortBy => 'Sortieren nach';

  @override
  String get sortDetails => 'Angaben zur Sortierung';

  @override
  String get groupBy => 'Gruppe nach';

  @override
  String get gridColumns => 'Gitterspalten';

  @override
  String get selectAll => 'Wählen Sie alle';

  @override
  String removeMedia(String items) {
    return 'Entfernen $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString Elemente ausgewählt',
      one: '$countString Element ausgewählt',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size verfügbar';
  }

  @override
  String storagePhotoSize(String size) {
    return 'Fotos $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'Videos $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'Sonstige verwendet $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$used von $total belegt · $available frei';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache gelöscht. $size auf Festplatte freigegeben.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk auf der Festplatte · $memory im Speicher';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size in beglaubigten Kopien';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString Dateien · je $size',
      one: '$countString Datei · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference =>
      'Diese Einstellung konnte nicht gespeichert werden.';

  @override
  String get playbackSpeed => 'Wiedergabegeschwindigkeit';

  @override
  String get removeLocationOnShare => 'Standort auf Share entfernen';

  @override
  String get videoDefaults => 'Video-Standards';

  @override
  String get unavailableTapToTryAgain =>
      'Nicht verfügbar. Tippen Sie, um es noch einmal zu versuchen.';

  @override
  String get loading => 'Beladung...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Teile JPEG Kopien mit entfernten Metadaten. Andere Formate sind blockiert.';

  @override
  String get autoplayVideos => 'Videos automatisch abspielen';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Spielen, wenn in der öffentlichen Galerie geöffnet';

  @override
  String get startMuted => 'Start stummgeschaltet';

  @override
  String get openVideosWithSoundOff => 'Offene Videos mit Sound Off';

  @override
  String get rememberPosition => 'Erinnern Sie sich an Position';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Setzen Sie die letzten öffentlichen Videos fort, in denen Sie aufgehört haben';

  @override
  String get cropToFill => 'Ernten zum Ausfüllen';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Füllen Sie den Bildschirm, anstatt den gesamten Rahmen zu passen';

  @override
  String get repeatVideos => 'Wiederholte Videos';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Wiedergabe des aktuellen Videos, wenn es endet';

  @override
  String feedbackInstructions(String address) {
    return 'Öffnen Sie Ihre E-Mail-App und schreiben Sie an $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Version $version · Build $build';
  }

  @override
  String get sendFeedback => 'Senden Sie Feedback';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'E-Mail ist auf diesem Gerät nicht verfügbar.';

  @override
  String get close => 'Schließen';

  @override
  String get madeWithBySimpleCraft => 'Mit ❤️ von SimpleCraft entwickelt.';

  @override
  String get aboutNuvia => 'Über Nuvia';

  @override
  String get nuviaLogo => 'Nuvia-Logo';

  @override
  String get openSourceLicenses => 'Open Source Lizenzen';

  @override
  String get cancelOperation => 'Annullierung';

  @override
  String get clearSelection => 'Klare Auswahl';

  @override
  String get shareSelected => 'Ausgewählter Anteil';

  @override
  String get removeSelectedMedia => 'Ausgewählte Medien entfernen';

  @override
  String get organizeSelection => 'Organisation der Auswahl';

  @override
  String get selectionActions => 'Auswahlmaßnahmen';

  @override
  String get loadingGallery => 'Ladegalerie';

  @override
  String get loadingYourGallery => 'Laden Sie Ihre Galerie';

  @override
  String get galleryIsUnavailable => 'Galerie ist nicht verfügbar';

  @override
  String get tryCheckingMediaAccessAgain =>
      'Versuchen Sie, den Medienzugang erneut zu überprüfen.';

  @override
  String get retry => 'Wiederholen';

  @override
  String get allowAccessToYourMedia =>
      'Ermöglichen Sie den Zugriff auf Ihre Medien';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia zeigt die Fotos und Videos, die Sie auf diesem Gerät zulassen.';

  @override
  String get openSettings => 'Einstellungen öffnen';

  @override
  String get allowAccess => 'Zugang ermöglichen';

  @override
  String get limitedLibraryAccess => 'Begrenzter Bibliothekszugang';

  @override
  String get manageAccess => 'Verwalten des Zugriffs';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Beenden oder abbrechen der aktuellen Aktion Android.';

  @override
  String get couldNotCancelThisAction => 'Konnte diese Aktion nicht abbrechen.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Wählen Sie einen Endpunkt innerhalb des aktuellen Scrollfensters.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'Keine zugänglichen Artikel passen zu dieser Auswahl.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'Konnte die Auswahl der Medien nicht beenden. Versuchen Sie es noch einmal.';

  @override
  String get mediaManagementIsUnavailable =>
      'Medienmanagement ist nicht verfügbar.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Stellen Sie diese Artikel wieder her, bevor sie ablaufen.';

  @override
  String get requiresAndroid11OrLater => 'Erfordert Android 11 oder später.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'Nach dem endgültigen Löschen ist keine Wiederherstellung möglich.';

  @override
  String get sharing => 'Teilen...';

  @override
  String get noChangesMade2 => 'Keine Änderungen vorgenommen';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Nichts geteilt. Nur unterstützte JPEG Fotos können ohne Standort geteilt werden. Überprüfen Sie den Zugang und den verfügbaren Platz';

  @override
  String get noMediaWasChanged => 'Die Medien wurden nicht verändert.';

  @override
  String get couldnTShareTheSelectedItems =>
      'Ich konnte die ausgewählten Elemente nicht teilen.';

  @override
  String get chooseUpTo2000ItemsAtA =>
      'Wählen Sie bis zu 2.000 Artikel auf einmal.';

  @override
  String get favoritesAreUpToDate => 'Favoriten sind up to date.';

  @override
  String get couldNotUpdateFavorites =>
      'Es konnte keine Favoriten aktualisiert werden.';

  @override
  String get copyToPrivateVault => 'In den privaten Tresor kopieren';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Erstellen Sie verifizierte verschlüsselte Kopien. Originale bleiben in Ihrer Galerie.';

  @override
  String get moveToPrivateVault => 'In den privaten Tresor verschieben';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Überprüfen Sie verschlüsselte Kopien und entfernen Sie Originale mit Android-Zustimmung aus der Galerie.';

  @override
  String get addToFavorites => 'Zu den Favoriten hinzufügen';

  @override
  String get removeFromFavorites => 'Aus Favoriten entfernen';

  @override
  String get selectAllMatchingItems => 'Wählen Sie alle passenden Elemente';

  @override
  String get selectRangeInThisWindow => 'Bereich in diesem Fenster auswählen';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android wurde der Zugang zum Original verweigert. Die Originale wurden beibehalten.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'privater Tresor konnte nicht geöffnet werden. Versuchen Sie es noch einmal.';

  @override
  String get selecting => 'Auswählen...';

  @override
  String get tapTheLastItemInTheRange =>
      'Tippen Sie auf das letzte Element im Bereich';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'Dieser Monat liegt außerhalb der geladenen Timeline.';

  @override
  String get thisItemIsNoLongerAvailable =>
      'Dieser Artikel ist nicht mehr verfügbar.';

  @override
  String get couldNotLoadMedia => 'Konnte Medien nicht laden';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Versuchen Sie erneut, Ihre Bibliothek aufzufrischen.';

  @override
  String get noFavoritesYet => 'Noch keine Favoriten';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Tippen Sie auf das Herz im Media Viewer, um einen Favoriten hinzuzufügen.';

  @override
  String get noMatchingMedia => 'Keine passenden Medien';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Versuchen Sie eine andere Suche oder ändern Sie Ihre Filter.';

  @override
  String get noPhotosOrVideosYet => 'Noch keine Fotos oder Videos';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'Medien, auf die Sie zugreifen können, werden hier automatisch angezeigt.';

  @override
  String get selectDateGroup => 'Datumsgruppe auswählen';

  @override
  String get retryLoadingMedia => 'Verlademittel für den Versuch';

  @override
  String get video => 'Video';

  @override
  String get photo => 'Foto';

  @override
  String get fastScroll => 'Schneller Scroll';

  @override
  String get jumpToDate => 'Jump zum Datum';

  @override
  String get jumpToLoadedDates => 'Springen Sie zu geladenen Daten';

  @override
  String get dateTakenNewestFirst => 'Datum genommen · Neuestes erstes';

  @override
  String get dateTakenOldestFirst => 'Datum genommen · Ältester Erster';

  @override
  String get dateAddedNewestFirst => 'Datum hinzugefügt · Neuestes erstes';

  @override
  String get dateAddedOldestFirst => 'Hinzugefügtes Datum · Ältestes erstes';

  @override
  String get filenameAToZ => 'Dateiname · A bis Z';

  @override
  String get filenameZToA => 'Dateiname · Z to A';

  @override
  String get fileSizeLargestFirst => 'Dateigröße · Größte erste';

  @override
  String get fileSizeSmallestFirst => 'Dateigröße · Kleinste erste';

  @override
  String get none => 'Keine';

  @override
  String get day => 'Tag';

  @override
  String get month => 'Monat';

  @override
  String get year => 'Jahr';

  @override
  String get unknownDate => 'Unbekanntes Datum';

  @override
  String get today => 'Heute';

  @override
  String get yesterday => 'Gestern';

  @override
  String get allMedia => 'Alle Medien';

  @override
  String get videos => 'Videos';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'Konnte die nächste Startmessung nicht vorbereiten.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'Dafür ist ein Testbuild im Profilmodus nötig.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android Messungen sind nicht verfügbar.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'Messung. Kehren Sie in die Galerie zurück, um eine Scrolling-Sitzung aufzunehmen.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Starten Sie eine Sitzung, durchsuchen Sie die Galerie und kehren Sie dann hierher zurück, um den Bericht zu stoppen und zu kopieren.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'Berichte enthalten Timing, Memory und Request Counts.';

  @override
  String get stop => 'Stoppen';

  @override
  String get start => 'Beginn';

  @override
  String get reset => 'Zurücksetzen';

  @override
  String get done => 'Fertig';

  @override
  String get performanceReportCopied => 'Leistungsbericht kopiert';

  @override
  String get copyReport => 'Kopierbericht';

  @override
  String get nextLaunchArmed => 'Nächster Start bewaffnet';

  @override
  String get recordNextLaunch => 'Rekord nächster Start';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Warten Sie auf „Nächster Start bewaffnet. Öffnen Sie für einen Kaltstart die Einstellungen Android → Apps → Nuvia → Erzwingen Sie den Stopp und öffnen Sie dann die Nuvia über das Startsymbol. Bewahren Sie App-Daten auf.';

  @override
  String get launchReportCopied => 'Launch-Bericht kopiert';

  @override
  String get copyLaunchReport => 'Bericht über den Start der Kopie';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Frame-Budget-Schätzungen und Android Fenster-Fristen sind getrennt von Display-Aktualisierung und präsentierten FPS.';

  @override
  String get yourGallery => 'Ihre Galerie';

  @override
  String get recentPhotos => 'Jüngste Fotos';

  @override
  String get tuesday18August => 'Dienstag, 18. August';

  @override
  String get followSystem => 'Folgesystem';

  @override
  String get light => 'Licht';

  @override
  String get dark => 'Dunkel';

  @override
  String get amoledBlack => 'AMOLED schwarz';

  @override
  String get fullAnimations => 'Vollständige Animationen';

  @override
  String get reducedMotion => 'Reduzierte Bewegung';

  @override
  String get minimalAnimations => 'Minimale Animationen';

  @override
  String get lastUsedTab => 'Letzter verwendeter Tab';

  @override
  String get obsidian => 'Obsidian';

  @override
  String get azure => 'Azurblau';

  @override
  String get orchid => 'Orchidee';

  @override
  String get copper => 'Kupfer';

  @override
  String get rose => 'Rosa';

  @override
  String get wallpaper => 'Tapete';

  @override
  String get selected => 'Ausgewählt';

  @override
  String get wallpaperAccent => 'Tapeten Akzent';

  @override
  String get apply => 'Bewerben';

  @override
  String get hexColor => 'Hexfarbe';

  @override
  String get sixDigitsFrom09AndAF => 'Sechs Stellen, von 0-9 und A-F';

  @override
  String get comfortable => 'Komfortabel';

  @override
  String get compact => 'Kompakt';

  @override
  String get groupPhotosByDate => 'Gruppenfotos nach Datum';

  @override
  String get appliesWhenSortedByDate => 'Gilt, wenn nach Datum sortiert';

  @override
  String get filenames => 'Dateinamen';

  @override
  String get videoDuration => 'Videodauer';

  @override
  String get animatedMediaBadges => 'Animierte Medienabzeichen';

  @override
  String get dateHeadings => 'Datumsüberschriften';

  @override
  String get resetGalleryPreferences => 'Galerie-Präferenzen zurücksetzen?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Stellen Sie die Standardeinstellungen für Aussehen, Sprache, Start- und Galerieanzeige wieder her. Ihre Medien, Favoriten, Tresore, Backups und Sicherheitseinstellungen werden beibehalten.';

  @override
  String get preferencesCouldNotBeReset =>
      'Präferenzen konnten nicht zurückgesetzt werden.';

  @override
  String get preferenceStorageIsUnavailable =>
      'Preference Storage ist nicht verfügbar.';

  @override
  String get all => 'Alle';

  @override
  String get favoritesOnly => 'Nur Favoriten';

  @override
  String get dateRange => 'Datumsbereich';

  @override
  String get clearDateRange => 'Klares Datumbereich';

  @override
  String get folder => 'Ordner';

  @override
  String get folderSelected => 'Ordner ausgewählt';

  @override
  String get clearFolder => 'Leerordner';

  @override
  String get chooseFolder => 'Ordner auswählen';

  @override
  String get retryLoadingFolders => 'Lademappen für den Versuch';

  @override
  String get noAccessibleFolders => 'Keine zugänglichen Ordner';

  @override
  String get private => 'Privat';

  @override
  String get couldNotLoadAlbums => 'Alben konnten nicht geladen werden';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'Versuchen Sie erneut, Ihre Alben aufzufrischen.';

  @override
  String get noAlbumsYet => 'Noch keine Alben';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Gerätealben werden hier automatisch angezeigt.';

  @override
  String get deviceAlbums => 'Gerätealben';

  @override
  String get about => 'Über:';

  @override
  String get writeToSimpleCraft => 'Schreiben Sie an SimpleCraft';

  @override
  String get privacyPolicy => 'Datenschutzerklärung';

  @override
  String get privacyPolicyLaunchFailed =>
      'Die Datenschutzerklärung konnte nicht geöffnet werden. Öffne die Adresse in einem Browser.';

  @override
  String get versionAndLicenses => 'Version und Lizenzen';

  @override
  String get tinted => 'getönt';

  @override
  String get frostedGlass => 'Frostglas';

  @override
  String get soft => 'Weich';

  @override
  String get balanced => 'Ausgewogen';

  @override
  String get strong => 'Stark';

  @override
  String get auto => 'Autos';

  @override
  String get disableBottomBarAutoHide =>
      'Deaktivieren Sie die untere Leiste auto hide';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Halten Sie die Navigationsleiste während des Scrollens sichtbar.';

  @override
  String get glass => 'Glas';

  @override
  String get glassStyle => 'Glasstil';

  @override
  String get glassStrength => 'Glasfestigkeit';

  @override
  String get glassColor => 'Farbe des Glases';

  @override
  String get glassBlur => 'Glasunschärfe';

  @override
  String get glassOpacity => 'Trübung des Glases';

  @override
  String get shapeAndPosition => 'Form und Lage';

  @override
  String get roundEnds => 'runde Enden';

  @override
  String get glassHeight => 'Höhe des Glases';

  @override
  String get glassWidth => 'Breite des Glases';

  @override
  String get barPosition => 'Balkenposition';

  @override
  String get resetToDefaults => 'Zurücksetzen auf Standardwerte';

  @override
  String get iconChoicesUnavailable => 'Icon-Auswahl nicht verfügbar';

  @override
  String get nuviaIcon => 'Nuvia-Symbol';

  @override
  String get iconChangeFailed => 'Icon Change fehlgeschlagen';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'Ihr Launcher kann einen Moment dauern, um zu aktualisieren.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'Das Launcher-Symbol konnte nicht geändert werden. Versuchen Sie es noch einmal.';

  @override
  String get appIconOnYourHomeScreen => 'App-Symbol auf Ihrem Startbildschirm';

  @override
  String get searchFilesAndFolders => 'Suchdateien und -ordner';

  @override
  String get newest => 'Neueste';

  @override
  String get oldest => 'Ältester';

  @override
  String get name => 'Name';

  @override
  String get size => 'Größe';

  @override
  String get availableWhenSortingByDate =>
      'Verfügbar beim Sortieren nach Datum.';

  @override
  String get deviceStorage => 'Gerätespeicher';

  @override
  String get retryStorageOverview => 'Übersicht über die Lagerung von Replika';

  @override
  String get readingInternalStorage => 'Interne Speicherung lesen...';

  @override
  String get freeUpSpace => 'Freigeben von Raum';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'Storage ist nicht verfügbar. Überprüfen Sie den Medienzugang und versuchen Sie es erneut.';

  @override
  String get compareOriginalFiles => 'Originaldateien vergleichen?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia liest Originalbytes, einschließlich des eingebetteten Standorts, wenn vorhanden, um genaue Übereinstimmungen zu überprüfen. Alles bleibt auf diesem Gerät.';

  @override
  String get scanFiles => 'Scan-Dateien';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'Der Zugriff auf Originaldateien ist für einen genauen Vergleich erforderlich.';

  @override
  String get scanCancelled => 'Scan abgesagt.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'Konnte diese Dateien nicht vergleichen. Überprüfen Sie den Medienzugang und versuchen Sie es erneut.';

  @override
  String get clearRemovableCache => 'Deaktivierbarer Cache?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Löscht abgelaufene temporäre Dateien und dekodierten Thumbnail-Cache. Medien, Backups, Präferenzen und Tresordaten werden gespeichert.';

  @override
  String get clearCache => 'Klarer Cache';

  @override
  String get couldNotClearTheCache => 'Ich konnte den Cache nicht löschen.';

  @override
  String get keepOriginal => 'Bewahren Sie das Original';

  @override
  String get selectUpTo2000ItemsAtA =>
      'Wählen Sie bis zu 2.000 Artikel auf einmal aus.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'Konnte den Papierkorb nicht auswählen. Versuchen Sie es noch einmal.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'Dieser Punkt ist nicht verfügbar. Es kann abgelaufen sein oder sich geändert haben.';

  @override
  String get expiryUnavailable => 'Ablauf nicht verfügbar';

  @override
  String get expiringToday => 'Heute auslaufend';

  @override
  String get cancelSelection => 'Annullierungsauswahl';

  @override
  String get manageRecycleBin => 'Verwalten Sie Papierkorb';

  @override
  String get selectItems => 'Ausgewählte Positionen';

  @override
  String get emptyRecycleBin => 'Papierkorb leeren';

  @override
  String get recycleBinUnavailable => 'Papierkorb nicht verfügbar';

  @override
  String get recycleBinRequiresAndroid11 => 'Papierkorb benötigt Android 11';

  @override
  String get nothingToRestore => 'Nichts zum Wiederherstellen';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Fotos und Videos, die hier verschoben wurden, können wiederhergestellt werden, bevor sie ablaufen.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'Dieses Gerät kann den Papierkorb von Android in Nuvia nicht anzeigen.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Shows media Android stellt Nuvia zur Verfügung. Android verwaltet Ablauf.';

  @override
  String get loadMore => 'Mehr Ladung';

  @override
  String get largeFiles => 'Große Dateien';

  @override
  String get refresh => 'Erfrischend';

  @override
  String get largePhotosAndVideos => 'Große Fotos und Videos';

  @override
  String get reviewFilesOf10MiBOrMore => 'Review-Dateien von 10 MiB oder mehr';

  @override
  String get compareOriginalFilesOnDemand =>
      'Originaldateien auf Abruf vergleichen';

  @override
  String get reviewMediaHeldByAndroid => 'Review Medien gehalten von Android';

  @override
  String get clearApplicationCache => 'Klarer Anwendungs-Cache';

  @override
  String get checkingRemovableCache => 'Überprüfung des Wechsel-Cache...';

  @override
  String get exactMatches => 'Genaue Übereinstimmungen';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Vergleichen Sie zugängliche öffentliche Fotos und Videos. Ein Original pro Gruppe wird immer beibehalten.';

  @override
  String get findDuplicates => 'Duplikate finden';

  @override
  String get cancelScan => 'Cancel-Scan';

  @override
  String get noExactDuplicatesFound => 'Keine exakten Duplikate gefunden';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Es werden 256 Exemplare gezeigt. Überprüfen Sie diese und scannen Sie dann erneut.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'Papierkorb erfordert Android 11 oder später.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Nach dauerhafter Entfernung wiederverwertbar.';

  @override
  String get largestFilesFirst => 'Größte Dateien zuerst';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Wählen Sie Elemente aus, um in den Papierkorb zu gelangen.';

  @override
  String get noAccessibleFilesHere => 'Keine zugänglichen Dateien hier';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Diese Aktion unterstützt bis zu $countString Elemente. Wählen Sie ein kleineres Set.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Aktienblatt eröffnet für $countString Artikel';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString Umzug in Papierkorb';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString dauerhaft gelöscht';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString nicht verfügbar';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString konnte nicht vervollständigt oder verifiziert werden';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString zu Favoriten hinzugefügt.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString aus Favoriten entfernt.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString nicht verfügbar.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Auswählen... $countString gefunden';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, Favorit';
  }

  @override
  String jumpToYear(String year) {
    return 'Sprung auf $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Noch $countString Tage',
      one: 'Noch $countString Tag',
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

    return '$countString Medieneinträge geprüft';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString Elemente konnten nicht gelesen werden.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Treffer $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'Startstatus: $status';
  }

  @override
  String get launchComplete => 'Vollständig';

  @override
  String get launchRecording => 'Aufzeichnung';

  @override
  String get launchIncomplete => 'Unvollständig';

  @override
  String get launchInterrupted => 'Unterbrochen';

  @override
  String get launchLegacy => 'Früherer Bericht';

  @override
  String resetActiveFilters(int count) {
    return 'Reset-Filter ($count aktiv)';
  }

  @override
  String get internalStorage => 'Interne Lagerung';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'Bewerte uns';

  @override
  String get playListingUnavailable =>
      'Der Eintrag für Nuvia ist nicht verfügbar.';

  @override
  String get proHeadline => '|Gemeinsam| für eine bessere Galerie.';

  @override
  String get proIntro =>
      'Wenn Nuvia zu deinem Alltag gehört, hilf uns, die Galerie schön, schnell und privat zu halten.';

  @override
  String get proIndependent => 'Unabhängige Entwicklung unterstützen';

  @override
  String get proIndependentBody =>
      'Hilf SimpleCraft, Nuvia weiter zu verbessern.';

  @override
  String get proAdFree => 'Immer werbefrei';

  @override
  String get proAdFreeBody =>
      'Genieße deine Erinnerungen ohne Unterbrechungen.';

  @override
  String get proPersonalization => 'Exklusive Gestaltung';

  @override
  String get proPersonalizationBody =>
      'Besondere Symbole und Akzentfarben für Unterstützende.';

  @override
  String get proRecognition => 'Pro-Abzeichen';

  @override
  String get proRecognitionBody => 'Ein kleines Zeichen unserer Wertschätzung.';

  @override
  String get proSupport => 'Nuvia unterstützen';

  @override
  String get proUnavailable => 'Käufe sind noch nicht verfügbar.';

  @override
  String get proPurchaseInfo => 'Einmaliger Kauf · Kein Abo';

  @override
  String get proRestore => 'Käufe wiederherstellen';

  @override
  String get proChecking => 'Kauf wird geprüft…';

  @override
  String get proCheckout => 'Google Play wird geöffnet…';

  @override
  String get proPending =>
      'Zahlung ausstehend. Die Vorteile werden nach der Zahlung freigeschaltet.';

  @override
  String get proRestoring => 'Käufe werden wiederhergestellt…';

  @override
  String get proRestored => 'Kauf wiederhergestellt.';

  @override
  String get proNoPurchase => 'Kein Kauf von Nuvia Pro gefunden.';

  @override
  String get proCanceled => 'Kauf abgebrochen.';

  @override
  String get proFailed =>
      'Die Abrechnung über Google Play ist nicht verfügbar. Versuche es später erneut.';

  @override
  String get proFinalizing => 'Kauf wird abgeschlossen…';

  @override
  String get proUnconfirmed => 'Google Play konnte den Kauf nicht bestätigen.';

  @override
  String get proThanks => 'Danke für deine Unterstützung.';

  @override
  String get proThanksBody =>
      'Du hilfst uns, weiterhin schöne, private und sorgfältig gestaltete Software zu entwickeln.';

  @override
  String get proSignoff => 'Mit Dank, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Champagner';

  @override
  String get proRewardBronze => 'Bronze';

  @override
  String get proRewardRose => 'Roséchampagner';

  @override
  String get similarPhotos => 'Ähnliche Fotos';

  @override
  String get similarReview =>
      'Prüfe jedes Foto. Ähnliche Bilder können sich unterscheiden.';

  @override
  String get noSimilarPhotos => 'Keine ähnlichen Fotos gefunden';

  @override
  String get filterLandscape => 'Querformat';

  @override
  String get filterPortrait => 'Hochformat';

  @override
  String get filterWidth => 'Breite';

  @override
  String get filterHeight => 'Höhe';

  @override
  String get referencePhoto => 'Zum Vergleich behalten';
}
