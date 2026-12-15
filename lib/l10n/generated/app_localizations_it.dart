// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Italian (`it`).
class AppLocalizationsIt extends AppLocalizations {
  AppLocalizationsIt([String locale = 'it']) : super(locale);

  @override
  String get createDeviceAlbum => 'Crea album';

  @override
  String get renameDeviceAlbum => 'Rinomina album';

  @override
  String get deviceAlbumName => 'Nome album';

  @override
  String get albumCreateLocation =>
      'Scegli una cartella principale in DCIM, Pictures o Movies.';

  @override
  String get albumRenameLocation =>
      'Scegli la cartella che contiene questo album.';

  @override
  String get deviceAlbumCreated => 'Album creato.';

  @override
  String get deviceAlbumRenamed => 'Album rinominato.';

  @override
  String get deviceAlbumConflict => 'Nome già in uso.';

  @override
  String get deviceAlbumFailed =>
      'Controlla il nome, la cartella e l\'accesso all\'archiviazione.';

  @override
  String get moveToDeviceAlbum => 'Sposta in un album';

  @override
  String get copyToDeviceAlbum => 'Copia in un album';

  @override
  String get searchDeviceAlbums => 'Cerca album';

  @override
  String albumTransferProgress(int current, int total) {
    return 'Elaborazione di $current su $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'Completati: $done · Ignorati: $skipped · Non riusciti: $failed · Da elaborare: $remaining · Incerti: $unknown';
  }

  @override
  String get language => 'Lingua';

  @override
  String get systemDefault => 'Predefinito di sistema';

  @override
  String get appDisplayLanguage => 'Lingua di visualizzazione dell\'app';

  @override
  String get searchLanguages => 'Cerca lingue';

  @override
  String get noMatchingLanguages => 'Nessuna lingua corrispondente';

  @override
  String get settings => 'Impostazioni';

  @override
  String get videoPlayback => 'Riproduzione video';

  @override
  String get privacySecurity => 'Privacy e sicurezza';

  @override
  String get privateVault => 'Cassaforte privata';

  @override
  String get privateVaultSettings =>
      'Credenziali della cassaforte, biometria e protezione dello schermo';

  @override
  String get appLock => 'Blocco app';

  @override
  String get appLockSettings => 'Sblocco, blocco automatico e app recenti';

  @override
  String get storageBackup => 'Spazio e backup';

  @override
  String get recycleBin => 'Cestino';

  @override
  String get reviewTrashedMedia =>
      'Controlla e ripristina i contenuti nel Cestino';

  @override
  String get duplicateFinder => 'Ricerca duplicati';

  @override
  String get compareExactFiles => 'Cerca file identici';

  @override
  String get encryptedBackup => 'Backup e ripristino della Cassaforte privata';

  @override
  String get backupVaultMedia =>
      'Esegui un backup sicuro di foto e video privati.';

  @override
  String get galleryBackupRestore => 'Backup e ripristino della galleria';

  @override
  String get backupGalleryMedia =>
      'Esegui il backup di foto e video della galleria, Preferiti e impostazioni supportate.';

  @override
  String get preferences => 'Preferenze';

  @override
  String get performanceDiagnostics => 'Diagnostica delle prestazioni';

  @override
  String get resetPreferences => 'Reimposta preferenze';

  @override
  String get restoreAppearanceDefaults =>
      'Ripristina aspetto e galleria predefiniti';

  @override
  String get photos => 'Foto';

  @override
  String get albums => 'Album';

  @override
  String get favorites => 'Preferiti';

  @override
  String get mediaManagementAccess => 'Accesso alla gestione dei contenuti';

  @override
  String get mediaManagementDescription =>
      'Consenti a Nuvia di gestire foto e video senza continue richieste di conferma del sistema. Nuvia chiederà comunque conferma prima di eliminarli.';

  @override
  String get accessAllowed => 'Consentito';

  @override
  String get accessNotAllowed => 'Non consentito';

  @override
  String get unavailable => 'Non disponibile';

  @override
  String get accessRequiresAndroid12 => 'Richiede Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Le impostazioni di Android per la gestione dei contenuti non sono disponibili.';

  @override
  String get movingToBin => 'Spostamento nel Cestino…';

  @override
  String get deleting => 'Eliminazione…';

  @override
  String get restoring => 'Ripristino…';

  @override
  String get movedToBin => 'Spostamento nel Cestino completato.';

  @override
  String get permanentlyDeleted => 'Eliminazione definitiva completata.';

  @override
  String get restored => 'Ripristino completato.';

  @override
  String get noChangesMade => 'Nessuna modifica.';

  @override
  String get trashFailed =>
      'Impossibile spostare gli elementi selezionati nel Cestino.';

  @override
  String get deleteFailed => 'Impossibile eliminare gli elementi selezionati.';

  @override
  String get restoreFailed =>
      'Impossibile ripristinare gli elementi selezionati.';

  @override
  String get confirmEmptyBin => 'Svuotare il Cestino?';

  @override
  String get confirmDeletePermanently => 'Eliminare definitivamente?';

  @override
  String get confirmMoveToBin => 'Spostare nel Cestino?';

  @override
  String get deletePermanently => 'Elimina definitivamente';

  @override
  String get moveToBin => 'Sposta nel Cestino';

  @override
  String get restore => 'Ripristina';

  @override
  String get cancel => 'Annulla';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Elimina definitivamente i contenuti accessibili nel Cestino, fino a $limitString elementi per conferma. Non potrai ripristinarli.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Questi elementi saranno eliminati definitivamente e non potranno essere ripristinati dal Cestino.',
      many:
          'Questi elementi saranno eliminati definitivamente e non potranno essere ripristinati dal Cestino.',
      one:
          'Questo elemento sarà eliminato definitivamente e non potrà essere ripristinato dal Cestino.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Puoi ripristinare questi elementi dal Cestino prima della scadenza.',
      many:
          'Puoi ripristinare questi elementi dal Cestino prima della scadenza.',
      one:
          'Puoi ripristinare questo elemento dal Cestino prima della scadenza.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Scadenza: $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Selezionati: $countString';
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
      many: '$countString foto',
      one: '1 foto',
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
      many: '$countString video',
      one: '1 video',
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
      other: '$countString elementi',
      many: '$countString elementi',
      one: '1 elemento',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Colore principale';

  @override
  String get customColor => 'Colore personalizzato';

  @override
  String get general => 'Generali';

  @override
  String get interfaceFont => 'Carattere dell’interfaccia';

  @override
  String get interfaceScale => 'Dimensioni dell’interfaccia';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Regola le dimensioni degli elementi dell’interfaccia.';

  @override
  String get navigationBar => 'Barra di navigazione';

  @override
  String get glassSizeAndPosition => 'Vetro, dimensioni e posizione';

  @override
  String get theme => 'Tema';

  @override
  String get galleryAppearance => 'Aspetto della galleria';

  @override
  String get animations => 'Animazioni';

  @override
  String get interfaceMotion => 'Animazioni dell’interfaccia';

  @override
  String get hapticFeedback => 'Feedback aptico';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Leggere vibrazioni durante le interazioni.';

  @override
  String get gallery => 'Galleria';

  @override
  String get photoGrid => 'Griglia foto';

  @override
  String get columnsPerRow => 'Colonne per riga';

  @override
  String get albumGrid => 'Griglia degli album';

  @override
  String get albumCoverSize => 'Dimensioni della copertina dell’album';

  @override
  String get defaultTab => 'Scheda predefinita';

  @override
  String get opensOnLaunch => 'Si apre all’avvio';

  @override
  String get defaultSorting => 'Ordinamento predefinito';

  @override
  String get timelineGrouping => 'Raggruppamento cronologico';

  @override
  String get galleryLabels => 'Etichette della galleria';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'Nomi file, indicatori e intestazioni delle date';

  @override
  String get moveToRecycleBin => 'Sposta nel Cestino';

  @override
  String get searchPhotos => 'Cerca foto';

  @override
  String get closeSearch => 'Chiudi ricerca';

  @override
  String get clearSearch => 'Cancella la ricerca';

  @override
  String get galleryOptions => 'Opzioni galleria';

  @override
  String get closeGalleryOptions => 'Chiudi opzioni galleria';

  @override
  String get sortBy => 'Ordina per';

  @override
  String get sortDetails => 'Dettagli ordinamento';

  @override
  String get groupBy => 'Raggruppa per';

  @override
  String get gridColumns => 'Colonne della griglia';

  @override
  String get selectAll => 'Seleziona tutto';

  @override
  String removeMedia(String items) {
    return 'Rimuovi $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString elementi selezionati',
      many: '$countString elementi selezionati',
      one: '1 elemento selezionato',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size disponibili';
  }

  @override
  String storagePhotoSize(String size) {
    return 'Foto $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'Video $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'Altro $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$used di $total in uso · $available disponibili';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache svuotata. Spazio liberato: $size.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk su disco · $memory in memoria';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size in copie verificate';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString file · $size ciascuno',
      many: '$countString file · $size ciascuno',
      one: '1 file · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference =>
      'Impossibile salvare questa preferenza.';

  @override
  String get playbackSpeed => 'Velocità di riproduzione';

  @override
  String get removeLocationOnShare => 'Rimuovi posizione alla condivisione';

  @override
  String get videoDefaults => 'Impostazioni video predefinite';

  @override
  String get unavailableTapToTryAgain =>
      'Non disponibile. Tocca per riprovare.';

  @override
  String get loading => 'Caricamento…';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Condivide copie JPEG senza metadati. Gli altri formati sono bloccati.';

  @override
  String get autoplayVideos => 'Riproduzione automatica dei video';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Riproduci all’apertura nella galleria pubblica';

  @override
  String get startMuted => 'Avvia senza audio';

  @override
  String get openVideosWithSoundOff => 'Apri video senza audio';

  @override
  String get rememberPosition => 'Ricorda posizione';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Riprendi i video pubblici recenti da dove li avevi interrotti';

  @override
  String get cropToFill => 'Ritaglia per riempire';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Riempi lo schermo ritagliando il fotogramma';

  @override
  String get repeatVideos => 'Ripeti video';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Riproduci di nuovo il video al termine';

  @override
  String feedbackInstructions(String address) {
    return 'Apri l’app email e scrivi a $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Versione $version · Build $build';
  }

  @override
  String get sendFeedback => 'Invia feedback';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'Nessuna app email disponibile su questo dispositivo.';

  @override
  String get close => 'Chiudi';

  @override
  String get madeWithBySimpleCraft => 'Realizzata con ❤️ da SimpleCraft.';

  @override
  String get aboutNuvia => 'Informazioni su Nuvia';

  @override
  String get nuviaLogo => 'Logo di Nuvia';

  @override
  String get openSourceLicenses => 'Licenze open source';

  @override
  String get cancelOperation => 'Annulla operazione';

  @override
  String get clearSelection => 'Deseleziona tutto';

  @override
  String get shareSelected => 'Condividi selezione';

  @override
  String get removeSelectedMedia => 'Rimuovi contenuti selezionati';

  @override
  String get organizeSelection => 'Organizza selezione';

  @override
  String get selectionActions => 'Azioni sulla selezione';

  @override
  String get loadingGallery => 'Caricamento galleria';

  @override
  String get loadingYourGallery => 'Caricamento della tua galleria';

  @override
  String get galleryIsUnavailable => 'Galleria non disponibile';

  @override
  String get tryCheckingMediaAccessAgain =>
      'Verifica di nuovo l’accesso ai contenuti.';

  @override
  String get retry => 'Riprova';

  @override
  String get allowAccessToYourMedia => 'Consenti accesso a foto e video';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia mostra le foto e i video a cui consenti l’accesso su questo dispositivo.';

  @override
  String get openSettings => 'Apri Impostazioni';

  @override
  String get allowAccess => 'Consenti accesso';

  @override
  String get limitedLibraryAccess => 'Accesso limitato alla raccolta';

  @override
  String get manageAccess => 'Gestisci accesso';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Completa o annulla l’operazione Android in corso.';

  @override
  String get couldNotCancelThisAction =>
      'Impossibile annullare questa operazione.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Scegli il punto finale nell’intervallo visibile.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'Nessun elemento accessibile corrisponde alla selezione.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'Impossibile completare la selezione. Riprova.';

  @override
  String get mediaManagementIsUnavailable =>
      'Gestione dei contenuti non disponibile.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Ripristina questi elementi prima della scadenza.';

  @override
  String get requiresAndroid11OrLater =>
      'Richiede Android 11 o versioni successive.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'Dopo l’eliminazione definitiva il recupero è impossibile.';

  @override
  String get sharing => 'Condivisione…';

  @override
  String get noChangesMade2 => 'Nessuna modifica';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Nessuna condivisione. Solo le foto JPEG supportate possono essere condivise senza posizione. Controlla l’accesso e lo spazio disponibile';

  @override
  String get noMediaWasChanged => 'Nessun contenuto modificato.';

  @override
  String get couldnTShareTheSelectedItems =>
      'Impossibile condividere gli elementi selezionati.';

  @override
  String get chooseUpTo2000ItemsAtA =>
      'Scegli fino a 2.000 elementi alla volta.';

  @override
  String get favoritesAreUpToDate => 'Preferiti aggiornati.';

  @override
  String get couldNotUpdateFavorites => 'Impossibile aggiornare i Preferiti.';

  @override
  String get copyToPrivateVault => 'Copia nella Cassaforte privata';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Crea copie crittografate e verificate. Gli originali restano nella galleria.';

  @override
  String get moveToPrivateVault => 'Sposta nella Cassaforte privata';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Verifica le copie crittografate, poi rimuovi gli originali dalla galleria con il consenso di Android.';

  @override
  String get addToFavorites => 'Aggiungi ai Preferiti';

  @override
  String get removeFromFavorites => 'Rimuovi dai Preferiti';

  @override
  String get selectAllMatchingItems => 'Seleziona tutte le corrispondenze';

  @override
  String get selectRangeInThisWindow => 'Seleziona intervallo nella finestra';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android ha negato l’accesso all’originale. Gli originali sono stati conservati.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'Impossibile aprire la Cassaforte privata. Riprova.';

  @override
  String get selecting => 'Selezione…';

  @override
  String get tapTheLastItemInTheRange =>
      'Tocca l’ultimo elemento dell’intervallo';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'Il mese non rientra nel periodo caricato.';

  @override
  String get thisItemIsNoLongerAvailable => 'Elemento non più disponibile.';

  @override
  String get couldNotLoadMedia => 'Impossibile caricare i contenuti';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Riprova ad aggiornare la raccolta.';

  @override
  String get noFavoritesYet => 'Ancora nessun preferito';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Tocca il cuore nel visualizzatore per aggiungere un preferito.';

  @override
  String get noMatchingMedia => 'Nessun contenuto corrispondente';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Prova un’altra ricerca o modifica i filtri.';

  @override
  String get noPhotosOrVideosYet => 'Ancora nessuna foto o video';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'I contenuti accessibili appariranno qui automaticamente.';

  @override
  String get selectDateGroup => 'Seleziona gruppo per data';

  @override
  String get retryLoadingMedia => 'Riprova a caricare i contenuti';

  @override
  String get video => 'Video';

  @override
  String get photo => 'Foto';

  @override
  String get fastScroll => 'Scorrimento rapido';

  @override
  String get jumpToDate => 'Vai alla data';

  @override
  String get jumpToLoadedDates => 'Vai alle date caricate';

  @override
  String get dateTakenNewestFirst => 'Data di scatto · Prima i più recenti';

  @override
  String get dateTakenOldestFirst => 'Data di scatto · Prima i meno recenti';

  @override
  String get dateAddedNewestFirst => 'Data di aggiunta · Prima i più recenti';

  @override
  String get dateAddedOldestFirst => 'Data di aggiunta · Prima i meno recenti';

  @override
  String get filenameAToZ => 'Nome file · A–Z';

  @override
  String get filenameZToA => 'Nome file · Z–A';

  @override
  String get fileSizeLargestFirst => 'Dimensione file · Prima i più grandi';

  @override
  String get fileSizeSmallestFirst => 'Dimensione file · Prima i più piccoli';

  @override
  String get none => 'Nessuno';

  @override
  String get day => 'Giorno';

  @override
  String get month => 'Mese';

  @override
  String get year => 'Anno';

  @override
  String get unknownDate => 'Data sconosciuta';

  @override
  String get today => 'Oggi';

  @override
  String get yesterday => 'Ieri';

  @override
  String get allMedia => 'Tutti i contenuti';

  @override
  String get videos => 'Video';

  @override
  String get gifs => 'GIF';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'Impossibile preparare la prossima misurazione di avvio.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'È necessaria una build di test in modalità profilo.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Misurazioni Android non disponibili.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'Misurazione in corso. Torna alla galleria e scorri per registrare una sessione.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Avvia una sessione, esplora la galleria e torna qui per interrompere la registrazione e copiare il rapporto.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'I rapporti includono tempi, memoria e numero di richieste.';

  @override
  String get stop => 'Interrompi';

  @override
  String get start => 'Avvia';

  @override
  String get reset => 'Reimposta';

  @override
  String get done => 'Fine';

  @override
  String get performanceReportCopied => 'Rapporto sulle prestazioni copiato';

  @override
  String get copyReport => 'Copia rapporto';

  @override
  String get nextLaunchArmed => 'Misurazione pronta per il prossimo avvio';

  @override
  String get recordNextLaunch => 'Registra prossimo avvio';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Attendi “Misurazione pronta per il prossimo avvio”. Per un avvio a freddo, apri Impostazioni Android → App → Nuvia → Forza interruzione, poi riapri Nuvia dalla sua icona. Conserva i dati dell’app.';

  @override
  String get launchReportCopied => 'Rapporto di avvio copiato';

  @override
  String get copyLaunchReport => 'Copia rapporto di avvio';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Le stime del tempo per fotogramma e le scadenze delle finestre Android sono distinte dalla frequenza di aggiornamento e dagli FPS visualizzati.';

  @override
  String get yourGallery => 'La tua galleria';

  @override
  String get recentPhotos => 'Foto recenti';

  @override
  String get tuesday18August => 'Martedì 18 agosto';

  @override
  String get followSystem => 'Come il sistema';

  @override
  String get light => 'Chiaro';

  @override
  String get dark => 'Scuro';

  @override
  String get amoledBlack => 'Nero AMOLED';

  @override
  String get fullAnimations => 'Animazioni complete';

  @override
  String get reducedMotion => 'Movimento ridotto';

  @override
  String get minimalAnimations => 'Animazioni ridotte';

  @override
  String get lastUsedTab => 'Ultima scheda usata';

  @override
  String get obsidian => 'Ossidiana';

  @override
  String get azure => 'Azzurro';

  @override
  String get orchid => 'Orchidea';

  @override
  String get copper => 'Rame';

  @override
  String get rose => 'Rosa';

  @override
  String get wallpaper => 'Sfondo';

  @override
  String get selected => 'Selezionato';

  @override
  String get wallpaperAccent => 'Colore dello sfondo';

  @override
  String get apply => 'Applica';

  @override
  String get hexColor => 'Colore esadecimale';

  @override
  String get sixDigitsFrom09AndAF => 'Sei caratteri da 0 a 9 e da A a F';

  @override
  String get comfortable => 'Ampia';

  @override
  String get compact => 'Compatta';

  @override
  String get groupPhotosByDate => 'Raggruppa foto per data';

  @override
  String get appliesWhenSortedByDate => 'Si applica all’ordinamento per data';

  @override
  String get filenames => 'Nomi file';

  @override
  String get videoDuration => 'Durata video';

  @override
  String get animatedMediaBadges => 'Indicatori dei contenuti animati';

  @override
  String get dateHeadings => 'Intestazioni delle date';

  @override
  String get resetGalleryPreferences =>
      'Reimpostare le preferenze della galleria?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Ripristina i valori predefiniti per aspetto, lingua, avvio e visualizzazione della galleria. Contenuti, Preferiti, cassaforte, backup e impostazioni di sicurezza restano invariati.';

  @override
  String get preferencesCouldNotBeReset =>
      'Impossibile reimpostare le preferenze.';

  @override
  String get preferenceStorageIsUnavailable =>
      'Impossibile accedere alle preferenze.';

  @override
  String get all => 'Tutti';

  @override
  String get favoritesOnly => 'Solo Preferiti';

  @override
  String get dateRange => 'Intervallo di date';

  @override
  String get clearDateRange => 'Azzera intervallo di date';

  @override
  String get folder => 'Cartella';

  @override
  String get folderSelected => 'Cartella selezionata';

  @override
  String get clearFolder => 'Rimuovi filtro cartella';

  @override
  String get chooseFolder => 'Scegli la cartella';

  @override
  String get retryLoadingFolders => 'Riprova a caricare le cartelle';

  @override
  String get noAccessibleFolders => 'Nessuna cartella accessibile';

  @override
  String get private => 'Privato';

  @override
  String get couldNotLoadAlbums => 'Impossibile caricare gli album';

  @override
  String get tryAgainToRefreshYourAlbums => 'Riprova ad aggiornare gli album.';

  @override
  String get noAlbumsYet => 'Ancora nessun album';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Gli album del dispositivo appariranno qui automaticamente.';

  @override
  String get deviceAlbums => 'Album del dispositivo';

  @override
  String get about => 'Informazioni su';

  @override
  String get writeToSimpleCraft => 'Scrivi a SimpleCraft';

  @override
  String get privacyPolicy => 'Informativa sulla privacy';

  @override
  String get privacyPolicyLaunchFailed =>
      'Impossibile aprire l’informativa sulla privacy. Prova ad aprire l’indirizzo in un browser.';

  @override
  String get versionAndLicenses => 'Versione e licenze';

  @override
  String get tinted => 'Colorato';

  @override
  String get frostedGlass => 'Vetro satinato';

  @override
  String get soft => 'Tenue';

  @override
  String get balanced => 'Bilanciato';

  @override
  String get strong => 'Intenso';

  @override
  String get auto => 'Auto';

  @override
  String get disableBottomBarAutoHide => 'Mantieni visibile la barra inferiore';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Mantieni visibile la barra di navigazione durante lo scorrimento.';

  @override
  String get glass => 'Vetro';

  @override
  String get glassStyle => 'Stile del vetro';

  @override
  String get glassStrength => 'Intensità dell’effetto vetro';

  @override
  String get glassColor => 'Colore del vetro';

  @override
  String get glassBlur => 'Sfocatura del vetro';

  @override
  String get glassOpacity => 'Opacità del vetro';

  @override
  String get shapeAndPosition => 'Forma e posizione';

  @override
  String get roundEnds => 'Estremità arrotondate';

  @override
  String get glassHeight => 'Altezza del vetro';

  @override
  String get glassWidth => 'Larghezza del vetro';

  @override
  String get barPosition => 'Posizione della barra';

  @override
  String get resetToDefaults => 'Ripristina valori predefiniti';

  @override
  String get iconChoicesUnavailable => 'Icone non disponibili';

  @override
  String get nuviaIcon => 'Icona Nuvia';

  @override
  String get iconChangeFailed => 'Cambio icona non riuscito';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'L’aggiornamento dell’icona potrebbe richiedere qualche istante.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'Impossibile cambiare l’icona dell’app. Riprova.';

  @override
  String get appIconOnYourHomeScreen => 'Icona dell’app sulla schermata Home';

  @override
  String get searchFilesAndFolders => 'Cerca file e cartelle';

  @override
  String get newest => 'Più recenti';

  @override
  String get oldest => 'Meno recenti';

  @override
  String get name => 'Nome';

  @override
  String get size => 'Dimensione';

  @override
  String get availableWhenSortingByDate =>
      'Disponibile quando si ordina per data.';

  @override
  String get deviceStorage => 'Spazio sul dispositivo';

  @override
  String get retryStorageOverview => 'Ricarica riepilogo dello spazio';

  @override
  String get readingInternalStorage => 'Lettura della memoria interna…';

  @override
  String get freeUpSpace => 'Libera spazio';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'Memoria non disponibile. Verifica l’accesso ai contenuti e riprova.';

  @override
  String get compareOriginalFiles => 'Confrontare i file originali?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Per verificare le corrispondenze esatte, Nuvia legge i byte originali, inclusi gli eventuali dati di posizione incorporati. Tutto rimane su questo dispositivo.';

  @override
  String get scanFiles => 'Scansiona file';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'Per un confronto esatto serve l’accesso ai file originali.';

  @override
  String get scanCancelled => 'Scansione annullata.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'Impossibile confrontare i file. Controlla l’accesso ai contenuti e riprova.';

  @override
  String get clearRemovableCache => 'Svuotare la cache eliminabile?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Elimina i file temporanei scaduti e la cache delle miniature decodificate. Conserva foto, video, backup, preferenze e dati della cassaforte.';

  @override
  String get clearCache => 'Svuota cache';

  @override
  String get couldNotClearTheCache => 'Impossibile svuotare la cache.';

  @override
  String get keepOriginal => 'Conserva originale';

  @override
  String get selectUpTo2000ItemsAtA =>
      'Seleziona fino a 2.000 elementi alla volta.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'Impossibile selezionare il Cestino. Riprova.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'Elemento non disponibile. Potrebbe essere scaduto o cambiato.';

  @override
  String get expiryUnavailable => 'Scadenza non disponibile';

  @override
  String get expiringToday => 'Scade oggi';

  @override
  String get cancelSelection => 'Cancella la selezione';

  @override
  String get manageRecycleBin => 'Gestisci Cestino';

  @override
  String get selectItems => 'Seleziona elementi';

  @override
  String get emptyRecycleBin => 'Svuota Cestino';

  @override
  String get recycleBinUnavailable => 'Cestino non disponibile';

  @override
  String get recycleBinRequiresAndroid11 => 'Il Cestino richiede Android 11';

  @override
  String get nothingToRestore => 'Niente da ripristinare';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Puoi ripristinare foto e video spostati qui prima della scadenza.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'Questo dispositivo non consente di mostrare il Cestino di Android in Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Mostra i contenuti che Android rende accessibili a Nuvia. Android gestisce le scadenze.';

  @override
  String get loadMore => 'Carica altro';

  @override
  String get largeFiles => 'File di grandi dimensioni';

  @override
  String get refresh => 'Aggiorna';

  @override
  String get largePhotosAndVideos => 'Foto e video di grandi dimensioni';

  @override
  String get reviewFilesOf10MiBOrMore => 'Controlla i file di almeno 10 MiB';

  @override
  String get compareOriginalFilesOnDemand =>
      'Confronta i file originali su richiesta';

  @override
  String get reviewMediaHeldByAndroid =>
      'Controlla i contenuti conservati da Android';

  @override
  String get clearApplicationCache => 'Svuota cache dell’app';

  @override
  String get checkingRemovableCache => 'Verifica della cache eliminabile…';

  @override
  String get exactMatches => 'File identici';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Confronta foto e video pubblici accessibili. Viene sempre conservato un originale per gruppo.';

  @override
  String get findDuplicates => 'Trova duplicati';

  @override
  String get cancelScan => 'Annulla scansione';

  @override
  String get noExactDuplicatesFound => 'Nessun duplicato esatto trovato';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Sono visibili 256 copie. Controllale, poi ripeti la scansione.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'Il Cestino richiede Android 11 o versioni successive.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Spazio recuperabile dopo l’eliminazione definitiva.';

  @override
  String get largestFilesFirst => 'Prima i file più grandi';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Seleziona gli elementi da spostare nel Cestino.';

  @override
  String get noAccessibleFilesHere => 'Nessun file accessibile qui';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Questa operazione supporta fino a $countString elementi. Selezionane meno.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Pannello di condivisione aperto per $countString elementi';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Spostati nel Cestino: $countString';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Eliminati definitivamente: $countString';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Non disponibili: $countString';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Operazioni non completate o non verificate: $countString';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Aggiunti ai Preferiti: $countString.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Rimossi dai Preferiti: $countString.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result Non disponibili: $countString.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Selezione… Trovati: $countString';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, preferito';
  }

  @override
  String jumpToYear(String year) {
    return 'Vai al $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Giorni rimasti: $countString',
      many: 'Giorni rimasti: $countString',
      one: 'Rimane 1 giorno',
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

    return 'Contenuti controllati: $countString';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'File da confrontare non leggibili: $countString.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Corrispondenza $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'Stato avvio: $status';
  }

  @override
  String get launchComplete => 'Completato';

  @override
  String get launchRecording => 'Registrazione';

  @override
  String get launchIncomplete => 'Incompleto';

  @override
  String get launchInterrupted => 'Interrotto';

  @override
  String get launchLegacy => 'Rapporto precedente';

  @override
  String resetActiveFilters(int count) {
    return 'Azzera filtri ($count attivi)';
  }

  @override
  String get internalStorage => 'Memoria interna';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'Valutaci';

  @override
  String get playListingUnavailable => 'La scheda di Nuvia non è disponibile.';

  @override
  String get proHeadline => 'Una galleria migliore, |insieme.|';

  @override
  String get proIntro =>
      'Se Nuvia fa parte della tua giornata, aiutaci a mantenerla bella, veloce e riservata.';

  @override
  String get proIndependent => 'Sostieni lo sviluppo indipendente';

  @override
  String get proIndependentBody =>
      'Aiuta SimpleCraft a continuare a migliorare Nuvia.';

  @override
  String get proAdFree => 'Sempre senza pubblicità';

  @override
  String get proAdFreeBody => 'Rivivi i tuoi ricordi senza interruzioni.';

  @override
  String get proPersonalization => 'Personalizzazione esclusiva';

  @override
  String get proPersonalizationBody =>
      'Icone e colori esclusivi per i sostenitori.';

  @override
  String get proRecognition => 'Distintivo sostenitore Pro';

  @override
  String get proRecognitionBody =>
      'Un piccolo simbolo del nostro apprezzamento.';

  @override
  String get proSupport => 'Sostieni Nuvia';

  @override
  String get proUnavailable => 'Gli acquisti non sono ancora disponibili.';

  @override
  String get proPurchaseInfo => 'Acquisto una tantum · Nessun abbonamento';

  @override
  String get proRestore => 'Ripristina acquisti';

  @override
  String get proChecking => 'Verifica dell’acquisto…';

  @override
  String get proCheckout => 'Apertura di Google Play…';

  @override
  String get proPending =>
      'Pagamento in sospeso. I vantaggi si attiveranno al completamento del pagamento.';

  @override
  String get proRestoring => 'Ripristino acquisti…';

  @override
  String get proRestored => 'Acquisto ripristinato.';

  @override
  String get proNoPurchase => 'Nessun acquisto di Nuvia Pro trovato.';

  @override
  String get proCanceled => 'Acquisto annullato.';

  @override
  String get proFailed =>
      'Fatturazione Google Play non disponibile. Riprova più tardi.';

  @override
  String get proFinalizing => 'Completamento dell’acquisto…';

  @override
  String get proUnconfirmed =>
      'Google Play non ha potuto confermare l’acquisto.';

  @override
  String get proThanks => 'Grazie per il tuo sostegno.';

  @override
  String get proThanksBody =>
      'Ci aiuti a continuare a creare software bello, attento alla privacy e curato in ogni dettaglio.';

  @override
  String get proSignoff => 'Con gratitudine, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Champagne';

  @override
  String get proRewardBronze => 'Bronzo';

  @override
  String get proRewardRose => 'Champagne rosé';

  @override
  String get similarPhotos => 'Foto simili';

  @override
  String get similarReview =>
      'Controlla ogni foto. Immagini simili possono avere dettagli diversi.';

  @override
  String get noSimilarPhotos => 'Nessuna foto simile trovata';

  @override
  String get filterLandscape => 'Orizzontale';

  @override
  String get filterPortrait => 'Verticale';

  @override
  String get filterWidth => 'Larghezza';

  @override
  String get filterHeight => 'Altezza';

  @override
  String get referencePhoto => 'Conserva per il confronto';
}
