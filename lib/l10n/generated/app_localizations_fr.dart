// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for French (`fr`).
class AppLocalizationsFr extends AppLocalizations {
  AppLocalizationsFr([String locale = 'fr']) : super(locale);

  @override
  String get createDeviceAlbum => 'Créer un album';

  @override
  String get renameDeviceAlbum => 'Renommer l’album';

  @override
  String get deviceAlbumName => 'Nom de l’album';

  @override
  String get albumCreateLocation =>
      'Choisissez un dossier parent dans DCIM, Pictures ou Movies.';

  @override
  String get albumRenameLocation =>
      'Choisissez le dossier qui contient cet album.';

  @override
  String get deviceAlbumCreated => 'Album créé.';

  @override
  String get deviceAlbumRenamed => 'Album renommé.';

  @override
  String get deviceAlbumConflict => 'Ce nom existe déjà.';

  @override
  String get deviceAlbumFailed =>
      'Vérifiez le nom, le dossier et l’accès au stockage.';

  @override
  String get moveToDeviceAlbum => 'Déplacer vers un album';

  @override
  String get copyToDeviceAlbum => 'Copier vers un album';

  @override
  String get searchDeviceAlbums => 'Rechercher des albums';

  @override
  String albumTransferProgress(int current, int total) {
    return 'Traitement de $current sur $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'Terminés $done · Ignorés $skipped · Échecs $failed · Non traités $remaining · Incertains $unknown';
  }

  @override
  String get language => 'Langue';

  @override
  String get systemDefault => 'Langue du système';

  @override
  String get appDisplayLanguage => 'Langue de l’application';

  @override
  String get searchLanguages => 'Rechercher une langue';

  @override
  String get noMatchingLanguages => 'Aucune langue trouvée';

  @override
  String get settings => 'Paramètres';

  @override
  String get videoPlayback => 'Lecture vidéo';

  @override
  String get privacySecurity => 'Confidentialité et sécurité';

  @override
  String get privateVault => 'Coffre privé';

  @override
  String get privateVaultSettings =>
      'Titres de créance, biométrie et protection de l\'écran';

  @override
  String get appLock => 'Verrouillage de l’application';

  @override
  String get appLockSettings =>
      'Déverrouillage, verrouillage automatique et applications récentes';

  @override
  String get storageBackup => 'Stockage et sauvegarde';

  @override
  String get recycleBin => 'Corbeille';

  @override
  String get reviewTrashedMedia =>
      'Revoir et restaurer les supports déchiquetés';

  @override
  String get duplicateFinder => 'Trouver le double';

  @override
  String get compareExactFiles =>
      'Comparer les fichiers pour les correspondances exactes';

  @override
  String get encryptedBackup => 'Sauvegarde et restauration du coffre privé';

  @override
  String get backupVaultMedia =>
      'Sauvegardez vos photos et vidéos privées en toute sécurité.';

  @override
  String get galleryBackupRestore => 'Sauvegarde et restauration de la galerie';

  @override
  String get backupGalleryMedia =>
      'Sauvegardez les fichiers de la galerie, les favoris et les réglages pris en charge.';

  @override
  String get preferences => 'Préférences';

  @override
  String get performanceDiagnostics => 'Diagnostic des performances';

  @override
  String get resetPreferences => 'Réinitialiser les préférences';

  @override
  String get restoreAppearanceDefaults =>
      'Restaurer l\'apparence et la galerie par défaut';

  @override
  String get photos => 'Photos';

  @override
  String get albums => 'Albums';

  @override
  String get favorites => 'Favoris';

  @override
  String get mediaManagementAccess => 'Autorisation de gérer les médias';

  @override
  String get mediaManagementDescription =>
      'Autorisez Nuvia à gérer les photos et vidéos sans demandes de confirmation répétées du système. Nuvia vous demandera toujours confirmation avant de supprimer vos médias.';

  @override
  String get accessAllowed => 'Autorisé';

  @override
  String get accessNotAllowed => 'Non autorisé';

  @override
  String get unavailable => 'Indisponible';

  @override
  String get accessRequiresAndroid12 => 'Nécessite Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android paramètres de gestion des médias sont indisponibles.';

  @override
  String get movingToBin => 'Déménagement à la poubelle...';

  @override
  String get deleting => 'Suppression...';

  @override
  String get restoring => 'Restaurer...';

  @override
  String get movedToBin => 'Mis à la corbeille.';

  @override
  String get permanentlyDeleted => 'Suppression définitive effectuée.';

  @override
  String get restored => 'Restauration terminée.';

  @override
  String get noChangesMade => 'Aucun changement n\'a été apporté.';

  @override
  String get trashFailed =>
      'Impossible de déplacer les éléments sélectionnés dans la corbeille.';

  @override
  String get deleteFailed =>
      'Impossible de supprimer les éléments sélectionnés.';

  @override
  String get restoreFailed =>
      'Impossible de restaurer les éléments sélectionnés.';

  @override
  String get confirmEmptyBin => 'Une corbeille vide ?';

  @override
  String get confirmDeletePermanently => 'Supprimer définitivement ?';

  @override
  String get confirmMoveToBin => 'Mettre à la corbeille ?';

  @override
  String get deletePermanently => 'Supprimer définitivement';

  @override
  String get moveToBin => 'Mettre à la corbeille';

  @override
  String get restore => 'Restaurer';

  @override
  String get cancel => 'Annuler';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Supprimez définitivement les médias accessibles dans la corbeille, jusqu’à $limitString éléments par confirmation. Vous ne pourrez pas les restaurer.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Ces éléments seront supprimés définitivement et ne pourront pas être restaurés depuis la corbeille.',
      many:
          'Ces éléments seront supprimés définitivement et ne pourront pas être restaurés depuis la corbeille.',
      one:
          'Cet élément sera supprimé définitivement et ne pourra pas être restauré depuis la corbeille.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Vous pouvez restaurer ces éléments depuis la corbeille avant leur expiration.',
      many:
          'Vous pouvez restaurer ces éléments depuis la corbeille avant leur expiration.',
      one:
          'Vous pouvez restaurer cet élément depuis la corbeille avant son expiration.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Expire $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString sélectionné';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString photos',
      many: '$countString photos',
      one: '$countString photo',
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
      other: '$countString vidéos',
      many: '$countString vidéos',
      one: '$countString vidéo',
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
      other: '$countString éléments',
      many: '$countString éléments',
      one: '$countString élément',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Couleur d’accentuation';

  @override
  String get customColor => 'Couleur personnalisée';

  @override
  String get general => 'Général';

  @override
  String get interfaceFont => 'Police de l’interface';

  @override
  String get interfaceScale => 'Taille de l’interface';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Régler la taille des éléments d\'interface.';

  @override
  String get navigationBar => 'Barre de navigation';

  @override
  String get glassSizeAndPosition => 'Verre, taille et position';

  @override
  String get theme => 'Thème';

  @override
  String get galleryAppearance => 'Présentation de la galerie';

  @override
  String get animations => 'Animations';

  @override
  String get interfaceMotion => 'Mouvement d\'interface';

  @override
  String get hapticFeedback => 'Retour haptique';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Sentez des vibrations subtiles pendant les interactions.';

  @override
  String get gallery => 'Galerie';

  @override
  String get photoGrid => 'Grille de photos';

  @override
  String get columnsPerRow => 'Colonnes par ligne';

  @override
  String get albumGrid => 'Grille d\'albums';

  @override
  String get albumCoverSize => 'Taille de la couverture de l\'album';

  @override
  String get defaultTab => 'Onglet par défaut';

  @override
  String get opensOnLaunch => 'Ouvre au lancement';

  @override
  String get defaultSorting => 'Tri par défaut';

  @override
  String get timelineGrouping => 'Groupement des délais';

  @override
  String get galleryLabels => 'Étiquettes des galeries';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'Noms de fichiers, badges et titres de dates';

  @override
  String get moveToRecycleBin => 'Mettre à la corbeille';

  @override
  String get searchPhotos => 'Rechercher des photos';

  @override
  String get closeSearch => 'Fermer la recherche';

  @override
  String get clearSearch => 'Effacer la recherche';

  @override
  String get galleryOptions => 'Options de galerie';

  @override
  String get closeGalleryOptions => 'Fermer les options de galerie';

  @override
  String get sortBy => 'Trier par';

  @override
  String get sortDetails => 'Trier les détails';

  @override
  String get groupBy => 'Groupe par';

  @override
  String get gridColumns => 'Colonnes de grille';

  @override
  String get selectAll => 'Tout sélectionner';

  @override
  String removeMedia(String items) {
    return 'Supprimer $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString éléments sélectionnés',
      many: '$countString éléments sélectionnés',
      one: '$countString élément sélectionné',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size disponible';
  }

  @override
  String storagePhotoSize(String size) {
    return 'Photos $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'Vidéos $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'Autres utilisations $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$used sur $total utilisés · $available disponibles';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache nettoyée. $size libéré sur disque.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk sur disque · $memory en mémoire';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size en copies vérifiées';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString fichiers · $size chacun',
      many: '$countString fichiers · $size chacun',
      one: '$countString fichier · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference =>
      'Impossible d’enregistrer ce réglage.';

  @override
  String get playbackSpeed => 'Vitesse de lecture';

  @override
  String get removeLocationOnShare => 'Supprimer l\'emplacement sur le partage';

  @override
  String get videoDefaults => 'Par défaut de la vidéo';

  @override
  String get unavailableTapToTryAgain =>
      'Indisponible.  Appuyez sur pour réessayer.';

  @override
  String get loading => 'Chargement...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Partage JPEG copies avec des métadonnées supprimées. D\'autres formats sont bloqués.';

  @override
  String get autoplayVideos => 'Lire les vidéos automatiquement';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Jouer lors de l\'ouverture dans la galerie publique';

  @override
  String get startMuted => 'Commencer à être muet';

  @override
  String get openVideosWithSoundOff =>
      'Ouvrir des vidéos avec son hors tension';

  @override
  String get rememberPosition => 'Se souvenir de la position';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Reprendre les vidéos publiques récentes où vous avez quitté';

  @override
  String get cropToFill => 'Culture à remplir';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Remplir l\'écran au lieu d\'adapter l\'ensemble du cadre';

  @override
  String get repeatVideos => 'Répéter les vidéos';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Rejouer la vidéo actuelle quand elle se termine';

  @override
  String feedbackInstructions(String address) {
    return 'Ouvrez votre application de messagerie et écrivez au $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Version $version · Construction $build';
  }

  @override
  String get sendFeedback => 'Envoyer des commentaires';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'L\'email n\'est pas disponible sur cet appareil.';

  @override
  String get close => 'Fermer';

  @override
  String get madeWithBySimpleCraft => 'Fait avec ❤️ par SimpleCraft.';

  @override
  String get aboutNuvia => 'À propos de Nuvia';

  @override
  String get nuviaLogo => 'Logo de Nuvia';

  @override
  String get openSourceLicenses => 'Licences open source';

  @override
  String get cancelOperation => 'Annuler l\'opération';

  @override
  String get clearSelection => 'Effacer la sélection';

  @override
  String get shareSelected => 'Partager sélectionné';

  @override
  String get removeSelectedMedia => 'Supprimer le média sélectionné';

  @override
  String get organizeSelection => 'Organiser la sélection';

  @override
  String get selectionActions => 'Actions de sélection';

  @override
  String get loadingGallery => 'Chargement de la galerie';

  @override
  String get loadingYourGallery => 'Chargement de votre galerie';

  @override
  String get galleryIsUnavailable => 'Galerie est indisponible';

  @override
  String get tryCheckingMediaAccessAgain =>
      'Essayez de vérifier à nouveau l\'accès aux médias.';

  @override
  String get retry => 'Réessayer';

  @override
  String get allowAccessToYourMedia => 'Permettre l\'accès à vos médias';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia montre les photos et vidéos que vous autorisez sur cet appareil.';

  @override
  String get openSettings => 'Ouvrir les paramètres';

  @override
  String get allowAccess => 'Permettre l\'accès';

  @override
  String get limitedLibraryAccess => 'Accès limité à la bibliothèque';

  @override
  String get manageAccess => 'Gérer l\'accès';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Terminez ou annulez l\'action Android actuelle.';

  @override
  String get couldNotCancelThisAction => 'Impossible d\'annuler cette action.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Choisissez un paramètre dans la fenêtre de défilement actuelle.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'Aucun élément accessible ne correspond à cette sélection.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'Impossible de terminer la sélection des médias.  Essaie encore.';

  @override
  String get mediaManagementIsUnavailable =>
      'La gestion des médias n\'est pas disponible.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Restaurer ces articles avant qu\'ils expirent.';

  @override
  String get requiresAndroid11OrLater => 'Nécessite Android 11 ou plus tard.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'La suppression définitive est irréversible.';

  @override
  String get sharing => 'Partager...';

  @override
  String get noChangesMade2 => 'Aucun changement n\'a été apporté';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Rien n\'a été partagé.  Seules les JPEG photos prises en charge peuvent être partagées sans emplacement.  Vérifier l\'accès et l\'espace disponible';

  @override
  String get noMediaWasChanged => 'Aucun média n\'a été changé.';

  @override
  String get couldnTShareTheSelectedItems =>
      'Impossible de partager les éléments sélectionnés.';

  @override
  String get chooseUpTo2000ItemsAtA =>
      'Choisissez jusqu\'à 2 000 articles à la fois.';

  @override
  String get favoritesAreUpToDate => 'Les favoris sont à jour.';

  @override
  String get couldNotUpdateFavorites =>
      'Impossible de mettre à jour les Favoris.';

  @override
  String get copyToPrivateVault => 'Copier dans le coffre privé';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Créer des copies cryptées vérifiées. Les originaux restent dans votre galerie.';

  @override
  String get moveToPrivateVault => 'Déplacer dans le coffre privé';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Vérifier les copies cryptées, puis supprimer les originaux de la galerie avec le consentement Android.';

  @override
  String get addToFavorites => 'Ajouter aux favoris';

  @override
  String get removeFromFavorites => 'Supprimer des favoris';

  @override
  String get selectAllMatchingItems =>
      'Sélectionner tous les éléments correspondants';

  @override
  String get selectRangeInThisWindow =>
      'Sélectionner la plage dans cette fenêtre';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android l\'accès à l\'original a été refusé. Les originaux ont été conservés.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'Le soldat Vault ne pouvait pas ouvrir.  Essaie encore.';

  @override
  String get selecting => 'Sélection...';

  @override
  String get tapTheLastItemInTheRange =>
      'Appuyez sur le dernier élément de la gamme';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'Ce mois-là est en dehors du calendrier chargé.';

  @override
  String get thisItemIsNoLongerAvailable =>
      'Cet article n\'est plus disponible.';

  @override
  String get couldNotLoadMedia => 'Impossible de charger les médias';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Essayez encore de rafraîchir votre bibliothèque.';

  @override
  String get noFavoritesYet => 'Pas encore de favoris';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Appuyez sur le cœur dans le visionneur de médias pour ajouter un favori.';

  @override
  String get noMatchingMedia => 'Aucun média correspondant';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Essayez une recherche différente ou changez vos filtres.';

  @override
  String get noPhotosOrVideosYet => 'Pas encore de photos ou de vidéos';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'Les médias auxquels vous pouvez accéder apparaîtront ici automatiquement.';

  @override
  String get selectDateGroup => 'Sélectionner le groupe de dates';

  @override
  String get retryLoadingMedia => 'Supports de chargement de réessayer';

  @override
  String get video => 'Vidéo';

  @override
  String get photo => 'Photo';

  @override
  String get fastScroll => 'Déroulement rapide';

  @override
  String get jumpToDate => 'Aller à la date';

  @override
  String get jumpToLoadedDates => 'Aller aux dates chargées';

  @override
  String get dateTakenNewestFirst => 'Date prise · Le plus récent en premier';

  @override
  String get dateTakenOldestFirst => 'Date prise · Plus ancienne en premier';

  @override
  String get dateAddedNewestFirst => 'Date ajoutée · Le plus récent en premier';

  @override
  String get dateAddedOldestFirst => 'Date ajoutée · Plus ancienne première';

  @override
  String get filenameAToZ => 'Nom du fichier · A à Z';

  @override
  String get filenameZToA => 'Nom de fichier · Z à A';

  @override
  String get fileSizeLargestFirst => 'Taille du fichier · Plus grande première';

  @override
  String get fileSizeSmallestFirst =>
      'Taille du fichier · Le plus petit d\'abord';

  @override
  String get none => 'Aucune';

  @override
  String get day => 'Jour';

  @override
  String get month => 'Mois';

  @override
  String get year => 'Année';

  @override
  String get unknownDate => 'Date inconnue';

  @override
  String get today => 'Aujourd\'hui';

  @override
  String get yesterday => 'Hier';

  @override
  String get allMedia => 'Tous les médias';

  @override
  String get videos => 'Vidéos';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'Impossible de préparer la prochaine mesure de lancement.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'Une version de test en mode profil est requise.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Les mesures Android ne sont pas disponibles.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'Mesure.  Retournez à la galerie pour capturer une session de défilement.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Démarrer une session, parcourir la galerie, puis revenir ici pour arrêter et copier le rapport.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'Les rapports contiennent le temps, la mémoire et le nombre de demandes.';

  @override
  String get stop => 'Arrêter';

  @override
  String get start => 'Démarrer';

  @override
  String get reset => 'Réinitialiser';

  @override
  String get done => 'Terminé';

  @override
  String get performanceReportCopied =>
      'Rapport sur l \' exécution du budget copié';

  @override
  String get copyReport => 'Copier le rapport';

  @override
  String get nextLaunchArmed => 'Prochain lancement armé';

  @override
  String get recordNextLaunch => 'Enregistrer le prochain lancement';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Pour un lancement à froid, ouvrez Android Paramètres → Applications → Nuvia → Arrêt de la force, puis rouvrez Nuvia à partir de son icône de lanceur. Conservez les données de l\'application.';

  @override
  String get launchReportCopied => 'Rapport de lancement copié';

  @override
  String get copyLaunchReport => 'Copier le rapport de lancement';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Les estimations du budget-cadre et les échéances de la fenêtre Android sont distinctes de la mise à jour de l\'affichage et de la FPF présentée.';

  @override
  String get yourGallery => 'Votre galerie';

  @override
  String get recentPhotos => 'Photos récentes';

  @override
  String get tuesday18August => 'Mardi 18 août';

  @override
  String get followSystem => 'Suivre le système';

  @override
  String get light => 'Lumière';

  @override
  String get dark => 'Ténèbre';

  @override
  String get amoledBlack => 'AMOLED noir';

  @override
  String get fullAnimations => 'Animations complètes';

  @override
  String get reducedMotion => 'Mouvement réduit';

  @override
  String get minimalAnimations => 'Animations minimales';

  @override
  String get lastUsedTab => 'Dernier onglet utilisé';

  @override
  String get obsidian => 'Obsidienne';

  @override
  String get azure => 'Azur';

  @override
  String get orchid => 'Orchidée';

  @override
  String get copper => 'Cuivre';

  @override
  String get rose => 'Rose';

  @override
  String get wallpaper => 'Fonds d\'écran';

  @override
  String get selected => 'Sélectionné';

  @override
  String get wallpaperAccent => 'L\'accent du papier peint';

  @override
  String get apply => 'Appliquer';

  @override
  String get hexColor => 'Couleur de l\'hex';

  @override
  String get sixDigitsFrom09AndAF => 'Six chiffres, à partir de 0–9 et de A–F';

  @override
  String get comfortable => 'Confortable';

  @override
  String get compact => 'Compact';

  @override
  String get groupPhotosByDate => 'Grouper les photos par date';

  @override
  String get appliesWhenSortedByDate => 'S\'applique lorsque trié par date';

  @override
  String get filenames => 'Noms de fichiers';

  @override
  String get videoDuration => 'Durée de la vidéo';

  @override
  String get animatedMediaBadges => 'Insignes médiatiques animés';

  @override
  String get dateHeadings => 'Intitulés des dates';

  @override
  String get resetGalleryPreferences =>
      'Réinitialiser les préférences de la galerie ?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Restaurer les paramètres d\'apparence, de langue, de démarrage et d\'affichage de la galerie par défaut.  Vos médias, favoris, coffre-fort, sauvegardes et paramètres de sécurité sont conservés.';

  @override
  String get preferencesCouldNotBeReset =>
      'Les préférences ne peuvent pas être réinitialisées.';

  @override
  String get preferenceStorageIsUnavailable =>
      'Le stockage préférentiel n\'est pas disponible.';

  @override
  String get all => 'Tout';

  @override
  String get favoritesOnly => 'Favoris seulement';

  @override
  String get dateRange => 'Portée de la date';

  @override
  String get clearDateRange => 'Effacer la plage de dates';

  @override
  String get folder => 'Dossier';

  @override
  String get folderSelected => 'Dossier sélectionné';

  @override
  String get clearFolder => 'Effacer le dossier';

  @override
  String get chooseFolder => 'Choisir un dossier';

  @override
  String get retryLoadingFolders => 'Réessayer les dossiers de chargement';

  @override
  String get noAccessibleFolders => 'Pas de dossiers accessibles';

  @override
  String get private => 'Privé';

  @override
  String get couldNotLoadAlbums => 'Impossible de charger des albums';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'Essayez encore de rafraîchir vos albums.';

  @override
  String get noAlbumsYet => 'Pas encore d\'albums';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Les albums des périphériques s\'affichent ici automatiquement.';

  @override
  String get deviceAlbums => 'Albums de périphériques';

  @override
  String get about => 'À propos';

  @override
  String get writeToSimpleCraft => 'Écrivez au SimpleCraft';

  @override
  String get privacyPolicy => 'Politique de confidentialité';

  @override
  String get privacyPolicyLaunchFailed =>
      'Impossible d’ouvrir la politique de confidentialité. Essayez d’ouvrir l’adresse dans un navigateur.';

  @override
  String get versionAndLicenses => 'Version et licences';

  @override
  String get tinted => 'Teintes';

  @override
  String get frostedGlass => 'Verre givré';

  @override
  String get soft => 'Doucement';

  @override
  String get balanced => 'Équilibré';

  @override
  String get strong => 'Fort';

  @override
  String get auto => 'Automatique';

  @override
  String get disableBottomBarAutoHide =>
      'Désactiver le cache auto de la barre inférieure';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Gardez la barre de navigation visible pendant le défilement.';

  @override
  String get glass => 'Verre';

  @override
  String get glassStyle => 'Style de verre';

  @override
  String get glassStrength => 'Résistance au verre';

  @override
  String get glassColor => 'Couleur du verre';

  @override
  String get glassBlur => 'Brouillage du verre';

  @override
  String get glassOpacity => 'Opacité du verre';

  @override
  String get shapeAndPosition => 'Forme et position';

  @override
  String get roundEnds => 'Fins rondes';

  @override
  String get glassHeight => 'Hauteur du verre';

  @override
  String get glassWidth => 'Largeur du verre';

  @override
  String get barPosition => 'Position de la barre';

  @override
  String get resetToDefaults => 'Réinitialiser aux valeurs par défaut';

  @override
  String get iconChoicesUnavailable => 'Choix d\'icônes non disponibles';

  @override
  String get nuviaIcon => 'Icône de Nuvia';

  @override
  String get iconChangeFailed => 'Le changement d\'icône a échoué';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'Votre lanceur peut prendre un moment à mettre à jour.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'Impossible de changer l\'icône du lanceur.  Essaie encore.';

  @override
  String get appIconOnYourHomeScreen =>
      'Icône de l\'application sur votre écran d\'accueil';

  @override
  String get searchFilesAndFolders => 'Recherche de fichiers et dossiers';

  @override
  String get newest => 'Plus récent';

  @override
  String get oldest => 'Plus vieux';

  @override
  String get name => 'Dénomination';

  @override
  String get size => 'Taille';

  @override
  String get availableWhenSortingByDate => 'Disponible lors du tri par date.';

  @override
  String get deviceStorage => 'Stockage de l’appareil';

  @override
  String get retryStorageOverview => 'Aperçu du stockage de réessayer';

  @override
  String get readingInternalStorage => 'Lecture de stockage interne...';

  @override
  String get freeUpSpace => 'Espace libre';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'Le stockage n\'est pas disponible.  Vérifiez l\'accès aux médias et essayez à nouveau.';

  @override
  String get compareOriginalFiles => 'Comparer les fichiers originaux ?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia lit les octets originaux, y compris l\'emplacement encastré lorsqu\'ils sont présents, pour vérifier les correspondances exactes.  Tout reste sur cet appareil.';

  @override
  String get scanFiles => 'Numériser les fichiers';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'L\'accès au fichier original est nécessaire pour une comparaison exacte.';

  @override
  String get scanCancelled => 'Scan annulé.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'Impossible de comparer ces fichiers.  Vérifiez l\'accès aux médias et essayez à nouveau.';

  @override
  String get clearRemovableCache => 'Effacer le cache amovible ?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Efface les fichiers temporaires expirés et le cache de vignette décodé. Les médias, les sauvegardes, les préférences et les données de voûte sont conservés.';

  @override
  String get clearCache => 'Effacer le cache';

  @override
  String get couldNotClearTheCache => 'Je n\'ai pas pu effacer le cache.';

  @override
  String get keepOriginal => 'Conserver l\'original';

  @override
  String get selectUpTo2000ItemsAtA =>
      'Sélectionnez jusqu\'à 2 000 articles à la fois.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'Impossible de sélectionner la Corbeille.  Essaie encore.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'Cet article n\'est pas disponible. Il peut avoir expiré ou changé.';

  @override
  String get expiryUnavailable => 'Expiration non disponible';

  @override
  String get expiringToday => 'Expirant aujourd\'hui';

  @override
  String get cancelSelection => 'Annuler la sélection';

  @override
  String get manageRecycleBin => 'Gérer la corbeille';

  @override
  String get selectItems => 'Sélectionner des éléments';

  @override
  String get emptyRecycleBin => 'Vider la corbeille';

  @override
  String get recycleBinUnavailable => 'Corbeille non disponible';

  @override
  String get recycleBinRequiresAndroid11 => 'Corbeille nécessite Android 11';

  @override
  String get nothingToRestore => 'Rien à restaurer';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Les photos et vidéos déplacées ici peuvent être restaurées avant leur expiration.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'Ce dispositif ne peut pas montrer AndroidS Corbeille en Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Affiche les médias Android met à disposition Nuvia. Android gère l\'expiration.';

  @override
  String get loadMore => 'Charger plus';

  @override
  String get largeFiles => 'Grands fichiers';

  @override
  String get refresh => 'Rafraîchir';

  @override
  String get largePhotosAndVideos => 'Grandes photos et vidéos';

  @override
  String get reviewFilesOf10MiBOrMore =>
      'Examiner les dossiers de 10 Mio ou plus';

  @override
  String get compareOriginalFilesOnDemand =>
      'Comparer les fichiers originaux sur demande';

  @override
  String get reviewMediaHeldByAndroid => 'Revue des médias tenue par Android';

  @override
  String get clearApplicationCache => 'Effacer le cache de l\'application';

  @override
  String get checkingRemovableCache => 'Vérification du cache amovible...';

  @override
  String get exactMatches => 'Correspondance exacte';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Comparer les photos et vidéos publiques accessibles. Un original par groupe est toujours conservé.';

  @override
  String get findDuplicates => 'Rechercher des duplicatas';

  @override
  String get cancelScan => 'Annuler l\'analyse';

  @override
  String get noExactDuplicatesFound => 'Aucun duplicata exact trouvé';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Affichage de 256 exemplaires.  Révisez-les, puis scannez à nouveau.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'La corbeille nécessite Android 11 ou plus tard.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Réclamable après retrait définitif.';

  @override
  String get largestFilesFirst => 'Les plus gros fichiers d\'abord';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Sélectionnez les éléments à déplacer dans la corbeille.';

  @override
  String get noAccessibleFilesHere => 'Aucun fichier accessible ici';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Cette action soutient jusqu\'à $countString éléments.  Sélectionnez un jeu plus petit.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Feuille de partage ouverte pour $countString éléments';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString déplacé à la corbeille';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString définitivement supprimé';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString non disponible';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString n\'a pas pu être complété ni vérifié';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString ajoutés aux favoris.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString retiré des favoris.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString non disponible.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Sélection... $countString trouvé';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, favori';
  }

  @override
  String jumpToYear(String year) {
    return 'Aller au $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Il reste $countString jours',
      many: 'Il reste $countString jours',
      one: 'Il reste $countString jour',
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

    return '$countString entrées médias vérifiées';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Impossible de lire $countString éléments.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Groupe $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'État du lancement: $status';
  }

  @override
  String get launchComplete => 'Complété';

  @override
  String get launchRecording => 'Enregistrement';

  @override
  String get launchIncomplete => 'Incomplète';

  @override
  String get launchInterrupted => 'Interruption';

  @override
  String get launchLegacy => 'Rapport précédent';

  @override
  String resetActiveFilters(int count) {
    return 'Réinitialiser les filtres ($count actifs)';
  }

  @override
  String get internalStorage => 'Stockage interne';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'Évaluez l’application';

  @override
  String get playListingUnavailable => 'La fiche de Nuvia est indisponible.';

  @override
  String get proHeadline => 'Une meilleure galerie, |ensemble.|';

  @override
  String get proIntro =>
      'Si Nuvia fait partie de votre quotidien, aidez-nous à la garder belle, rapide et respectueuse de votre vie privée.';

  @override
  String get proIndependent => 'Soutenez le développement indépendant';

  @override
  String get proIndependentBody =>
      'Aidez SimpleCraft à continuer d’améliorer Nuvia.';

  @override
  String get proAdFree => 'Toujours sans publicité';

  @override
  String get proAdFreeBody => 'Profitez de vos souvenirs sans interruption.';

  @override
  String get proPersonalization => 'Personnalisation exclusive';

  @override
  String get proPersonalizationBody =>
      'Des icônes et des couleurs d’accent réservées à nos soutiens.';

  @override
  String get proRecognition => 'Badge de soutien Pro';

  @override
  String get proRecognitionBody => 'Un petit signe de notre reconnaissance.';

  @override
  String get proSupport => 'Soutenir Nuvia';

  @override
  String get proUnavailable => 'Les achats ne sont pas encore disponibles.';

  @override
  String get proPurchaseInfo => 'Achat unique · Sans abonnement';

  @override
  String get proRestore => 'Restaurer les achats';

  @override
  String get proChecking => 'Vérification de l’achat…';

  @override
  String get proCheckout => 'Ouverture de Google Play…';

  @override
  String get proPending =>
      'Paiement en attente. Les avantages seront activés après le paiement.';

  @override
  String get proRestoring => 'Restauration des achats…';

  @override
  String get proRestored => 'Achat restauré.';

  @override
  String get proNoPurchase => 'Aucun achat de Nuvia Pro trouvé.';

  @override
  String get proCanceled => 'Achat annulé.';

  @override
  String get proFailed =>
      'Le paiement Google Play est indisponible. Réessayez plus tard.';

  @override
  String get proFinalizing => 'Finalisation de l’achat…';

  @override
  String get proUnconfirmed => 'Google Play n’a pas pu confirmer votre achat.';

  @override
  String get proThanks => 'Merci pour votre soutien.';

  @override
  String get proThanksBody =>
      'Vous nous aidez à créer des applications soignées, élégantes et respectueuses de votre vie privée.';

  @override
  String get proSignoff => 'Avec toute notre reconnaissance, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Champagne';

  @override
  String get proRewardBronze => 'Bronze';

  @override
  String get proRewardRose => 'Champagne rosé';

  @override
  String get similarPhotos => 'Photos similaires';

  @override
  String get similarReview =>
      'Vérifiez chaque photo. Les images peuvent différer.';

  @override
  String get noSimilarPhotos => 'Aucune photo similaire';

  @override
  String get filterLandscape => 'Paysage';

  @override
  String get filterPortrait => 'Portrait';

  @override
  String get filterWidth => 'Largeur';

  @override
  String get filterHeight => 'Hauteur';

  @override
  String get referencePhoto => 'Conserver pour comparer';
}
