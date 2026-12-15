// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Spanish Castilian (`es`).
class AppLocalizationsEs extends AppLocalizations {
  AppLocalizationsEs([String locale = 'es']) : super(locale);

  @override
  String get createDeviceAlbum => 'Crear álbum';

  @override
  String get renameDeviceAlbum => 'Cambiar nombre del álbum';

  @override
  String get deviceAlbumName => 'Nombre del álbum';

  @override
  String get albumCreateLocation =>
      'Elige una carpeta superior en DCIM, Pictures o Movies.';

  @override
  String get albumRenameLocation => 'Elige la carpeta que contiene este álbum.';

  @override
  String get deviceAlbumCreated => 'Álbum creado.';

  @override
  String get deviceAlbumRenamed => 'Nombre del álbum cambiado.';

  @override
  String get deviceAlbumConflict => 'Ese nombre ya existe.';

  @override
  String get deviceAlbumFailed =>
      'Comprueba el nombre, la carpeta y el acceso al almacenamiento.';

  @override
  String get moveToDeviceAlbum => 'Mover al álbum';

  @override
  String get copyToDeviceAlbum => 'Copiar al álbum';

  @override
  String get searchDeviceAlbums => 'Buscar álbumes';

  @override
  String albumTransferProgress(int current, int total) {
    return 'Procesando $current de $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'Completados $done · Omitidos $skipped · Con error $failed · Sin procesar $remaining · Sin confirmar $unknown';
  }

  @override
  String get language => 'Idioma';

  @override
  String get systemDefault => 'Predeterminado del sistema';

  @override
  String get appDisplayLanguage => 'Idioma de la aplicación';

  @override
  String get searchLanguages => 'Buscar idiomas';

  @override
  String get noMatchingLanguages => 'No se encontraron idiomas';

  @override
  String get settings => 'Ajustes';

  @override
  String get videoPlayback => 'Reproducción de vídeo';

  @override
  String get privacySecurity => 'Privacidad y seguridad';

  @override
  String get privateVault => 'Bóveda privada';

  @override
  String get privateVaultSettings =>
      'Credencial por defecto, biometría y protección de pantalla';

  @override
  String get appLock => 'Bloqueo de la aplicación';

  @override
  String get appLockSettings =>
      'Desbloqueo, bloqueo automático y aplicaciones recientes';

  @override
  String get storageBackup => 'Almacenamiento y copias de seguridad';

  @override
  String get recycleBin => 'Papelera';

  @override
  String get reviewTrashedMedia =>
      'Revisión y restauración de los medios de comunicación destrozados';

  @override
  String get duplicateFinder => 'Buscador duplicado';

  @override
  String get compareExactFiles => 'Compare archivos para coincidencias exactas';

  @override
  String get encryptedBackup => 'Copia y restauración de la bóveda privada';

  @override
  String get backupVaultMedia =>
      'Guarda una copia segura de tus fotos y videos privados.';

  @override
  String get galleryBackupRestore => 'Copia y restauración de la galería';

  @override
  String get backupGalleryMedia =>
      'Crea una copia de los archivos de tu galería, tus favoritos y los ajustes compatibles.';

  @override
  String get preferences => 'Preferencias';

  @override
  String get performanceDiagnostics => 'Diagnóstico de rendimiento';

  @override
  String get resetPreferences => 'Reiniciar las preferencias';

  @override
  String get restoreAppearanceDefaults =>
      'Restaurar el aspecto y los defectos de galería';

  @override
  String get photos => 'Fotos';

  @override
  String get albums => 'Álbumes';

  @override
  String get favorites => 'Favoritos';

  @override
  String get mediaManagementAccess =>
      'Permiso para gestionar contenido multimedia';

  @override
  String get mediaManagementDescription =>
      'Permite que Nuvia gestione fotos y vídeos sin pedir confirmación reiteradamente en Android. Nuvia seguirá pidiendo confirmación antes de eliminar contenido.';

  @override
  String get accessAllowed => 'Permiso';

  @override
  String get accessNotAllowed => 'No se permite';

  @override
  String get unavailable => 'Indisponible';

  @override
  String get accessRequiresAndroid12 => 'Requisitos Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android configuración de gestión de medios no están disponibles.';

  @override
  String get movingToBin => 'Moviéndose a bin...';

  @override
  String get deleting => 'Eliminar...';

  @override
  String get restoring => 'Restaurar...';

  @override
  String get movedToBin => 'Se movió a la papelera.';

  @override
  String get permanentlyDeleted => 'Eliminado definitivamente.';

  @override
  String get restored => 'Restaurado.';

  @override
  String get noChangesMade => 'No hay cambios.';

  @override
  String get trashFailed =>
      'No podía mover los elementos seleccionados a la basura.';

  @override
  String get deleteFailed => 'No se pudo borrar los elementos seleccionados.';

  @override
  String get restoreFailed => 'No podía restaurar los elementos seleccionados.';

  @override
  String get confirmEmptyBin => '¿La papelera de reciclaje vacía?';

  @override
  String get confirmDeletePermanently => '¿Eliminar definitivamente?';

  @override
  String get confirmMoveToBin => '¿Mover a la papelera?';

  @override
  String get deletePermanently => 'Eliminar definitivamente';

  @override
  String get moveToBin => 'Mover a la papelera';

  @override
  String get restore => 'Restaurar';

  @override
  String get cancel => 'Cancelar';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Elimina definitivamente los elementos accesibles de la papelera, hasta $limitString por confirmación. No se podrán restaurar.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Los elementos se eliminarán definitivamente y no se podrán restaurar desde la papelera.',
      many:
          'Los elementos se eliminarán definitivamente y no se podrán restaurar desde la papelera.',
      one:
          'El elemento se eliminará definitivamente y no se podrá restaurar desde la papelera.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Puedes restaurar estos elementos desde la papelera antes de que caduquen.',
      many:
          'Puedes restaurar estos elementos desde la papelera antes de que caduquen.',
      one:
          'Puedes restaurar este elemento desde la papelera antes de que caduque.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Excedido $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString seleccionado';
  }

  @override
  String photoCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString fotos',
      many: '$countString fotos',
      one: '$countString foto',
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
      other: '$countString vídeos',
      many: '$countString vídeos',
      one: '$countString vídeo',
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
      other: '$countString elementos',
      many: '$countString elementos',
      one: '$countString elemento',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Color de acento';

  @override
  String get customColor => 'Color personalizado';

  @override
  String get general => 'General';

  @override
  String get interfaceFont => 'Fuente de la interfaz';

  @override
  String get interfaceScale => 'Escala de la interfaz';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Ajuste el tamaño de los elementos de interfaz.';

  @override
  String get navigationBar => 'Barra de navegación';

  @override
  String get glassSizeAndPosition => 'Vidrio, tamaño y posición';

  @override
  String get theme => 'Tema';

  @override
  String get galleryAppearance => 'Galería de apariencia';

  @override
  String get animations => 'Animaciones';

  @override
  String get interfaceMotion => 'Interface movimiento';

  @override
  String get hapticFeedback => 'Respuesta táctil';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Siente vibraciones sutiles durante las interacciones.';

  @override
  String get gallery => 'Galería';

  @override
  String get photoGrid => 'Cuadrícula de foto';

  @override
  String get columnsPerRow => 'Columnas por fila';

  @override
  String get albumGrid => 'Álbum Grado';

  @override
  String get albumCoverSize => 'El álbum cubrió el tamaño';

  @override
  String get defaultTab => 'Fichero predeterminado';

  @override
  String get opensOnLaunch => 'Abiertos en lanzamiento';

  @override
  String get defaultSorting => 'Clasificación predeterminada';

  @override
  String get timelineGrouping => 'Grupo de línea de tiempo';

  @override
  String get galleryLabels => 'Etiquetas de la galería';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'Nombres de archivo, insignias y partidas de fecha';

  @override
  String get moveToRecycleBin => 'Mover a la papelera';

  @override
  String get searchPhotos => 'Buscar fotos';

  @override
  String get closeSearch => 'Búsqueda cercana';

  @override
  String get clearSearch => 'Búsqueda clara';

  @override
  String get galleryOptions => 'Opciones de galería';

  @override
  String get closeGalleryOptions => 'Cerrar opciones de galería';

  @override
  String get sortBy => 'Ordenar por';

  @override
  String get sortDetails => 'Más detalles';

  @override
  String get groupBy => 'Grupo por';

  @override
  String get gridColumns => 'Columnas de rejilla';

  @override
  String get selectAll => 'Seleccione todo';

  @override
  String removeMedia(String items) {
    return 'Eliminar $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString elementos seleccionados',
      many: '$countString elementos seleccionados',
      one: '$countString elemento seleccionado',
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
    return 'Fotos $size';
  }

  @override
  String storageVideoSize(String size) {
    return 'Vídeos $size';
  }

  @override
  String storageOtherSize(String size) {
    return 'Otros utilizados $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$used de $total en uso · $available disponibles';
  }

  @override
  String cacheCleared(String size) {
    return 'Caché despejado. $size liberado en disco.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk en disco · $memory en memoria';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size en copias verificadas';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString archivos · $size cada uno',
      many: '$countString archivos · $size cada uno',
      one: '$countString archivo · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference => 'No se pudo guardar este ajuste.';

  @override
  String get playbackSpeed => 'Velocidad de reproducción';

  @override
  String get removeLocationOnShare =>
      'Eliminar la ubicación en la parte compartida';

  @override
  String get videoDefaults => 'Por defectos de vídeo';

  @override
  String get unavailableTapToTryAgain =>
      'Indisponible. Pulsa para intentarlo de nuevo.';

  @override
  String get loading => 'Cargando...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Comparte JPEG copias con metadatos eliminados. Otros formatos están bloqueados.';

  @override
  String get autoplayVideos => 'Reproducir vídeos automáticamente';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Juega cuando se abre en la galería pública';

  @override
  String get startMuted => 'Comienza a murmurar';

  @override
  String get openVideosWithSoundOff => 'Vídeos abiertos con sonido apagado';

  @override
  String get rememberPosition => 'Recuerda la posición';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Recuperar vídeos públicos recientes donde te fuiste';

  @override
  String get cropToFill => 'Cultivo para llenar';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Llene la pantalla en lugar de encajar todo el marco';

  @override
  String get repeatVideos => 'Repita vídeos';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Reproduce el vídeo actual cuando termine';

  @override
  String feedbackInstructions(String address) {
    return 'Abra su aplicación de correo electrónico y escriba al $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Versión $version · Construido $build';
  }

  @override
  String get sendFeedback => 'Enviar comentarios';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'El correo electrónico no está disponible en este dispositivo.';

  @override
  String get close => 'Cerrar';

  @override
  String get madeWithBySimpleCraft => 'Hecho con ❤️ por SimpleCraft.';

  @override
  String get aboutNuvia => 'Acerca de Nuvia';

  @override
  String get nuviaLogo => 'Logotipo de Nuvia';

  @override
  String get openSourceLicenses => 'Licencias de código abierto';

  @override
  String get cancelOperation => 'Cancela la operación';

  @override
  String get clearSelection => 'Selección clara';

  @override
  String get shareSelected => 'Compartir seleccionado';

  @override
  String get removeSelectedMedia => 'Eliminar los medios seleccionados';

  @override
  String get organizeSelection => 'Organizar la selección';

  @override
  String get selectionActions => 'Acciones de selección';

  @override
  String get loadingGallery => 'Cargando galería';

  @override
  String get loadingYourGallery => 'Cargando su galería';

  @override
  String get galleryIsUnavailable => 'La galería no está disponible';

  @override
  String get tryCheckingMediaAccessAgain =>
      'Intente revisar el acceso de los medios de comunicación de nuevo.';

  @override
  String get retry => 'Retrocedimiento';

  @override
  String get allowAccessToYourMedia => 'Permitir el acceso a sus medios';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia muestra las fotos y videos que permites en este dispositivo.';

  @override
  String get openSettings => 'Abrir ajustes';

  @override
  String get allowAccess => 'Permitir acceso';

  @override
  String get limitedLibraryAccess => 'Acceso limitado a la biblioteca';

  @override
  String get manageAccess => 'Gestionar acceso';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Terminar o cancelar la acción actual Android.';

  @override
  String get couldNotCancelThisAction => 'No podía cancelar esta acción.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Elija un punto final dentro de la ventana de desplazamiento actual.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'No hay elementos accesibles que coincidan con esta selección.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'No podía terminar de seleccionar los medios. Inténtalo de nuevo.';

  @override
  String get mediaManagementIsUnavailable =>
      'La gestión de los medios de comunicación no está disponible.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Restaurar estos artículos antes de que expiren.';

  @override
  String get requiresAndroid11OrLater => 'Requiere Android 11 o posterior.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'No se puede recuperar contenido eliminado definitivamente.';

  @override
  String get sharing => 'Compartiendo...';

  @override
  String get noChangesMade2 => 'No se han producido cambios';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Nada compartido. Sólo se admiten JPEG fotos se pueden compartir sin ubicación. Compruebe el acceso y el espacio disponible';

  @override
  String get noMediaWasChanged => 'No cambiaron los medios de comunicación.';

  @override
  String get couldnTShareTheSelectedItems =>
      'No podía compartir los elementos seleccionados.';

  @override
  String get chooseUpTo2000ItemsAtA => 'Elija hasta 2.000 artículos a la vez.';

  @override
  String get favoritesAreUpToDate => 'Los favoritos están al día.';

  @override
  String get couldNotUpdateFavorites => 'No podía actualizar Favoritos.';

  @override
  String get copyToPrivateVault => 'Copiar a la bóveda privada';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Cree copias cifradas verificadas. Originals estancia en su galería.';

  @override
  String get moveToPrivateVault => 'Mover a la bóveda privada';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Verifique copias encriptadas, luego retire originales de la galería con el consentimiento Android.';

  @override
  String get addToFavorites => 'Añadir a Favoritos';

  @override
  String get removeFromFavorites => 'Eliminar de los favoritos';

  @override
  String get selectAllMatchingItems =>
      'Seleccione todos los elementos que coincidan';

  @override
  String get selectRangeInThisWindow => 'Seleccionar rango en esta ventana';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android access to the original was denied. Los originales fueron guardados.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'El soldado Vault no podía abrir. Inténtalo de nuevo.';

  @override
  String get selecting => 'Seleccionando...';

  @override
  String get tapTheLastItemInTheRange => 'Toque el último artículo en el rango';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'Ese mes está fuera de la línea de tiempo cargada.';

  @override
  String get thisItemIsNoLongerAvailable =>
      'Este artículo ya no está disponible.';

  @override
  String get couldNotLoadMedia => 'No podía cargar los medios';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Intente volver a refrescar su biblioteca.';

  @override
  String get noFavoritesYet => 'Aún no hay favoritos';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Pulsa el corazón en el visor de medios para agregar un favorito.';

  @override
  String get noMatchingMedia => 'No se encontró contenido que coincida';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Pruebe una búsqueda diferente o cambie sus filtros.';

  @override
  String get noPhotosOrVideosYet => 'No hay fotos ni videos todavía';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'Los medios a los que puede acceder aparecerán aquí automáticamente.';

  @override
  String get selectDateGroup => 'Seleccionar grupo de fecha';

  @override
  String get retryLoadingMedia => 'Retirar los medios de carga';

  @override
  String get video => 'Vídeo';

  @override
  String get photo => 'Foto';

  @override
  String get fastScroll => 'Pergamino rápido';

  @override
  String get jumpToDate => 'Salto a la fecha';

  @override
  String get jumpToLoadedDates => 'Saltar a las fechas cargadas';

  @override
  String get dateTakenNewestFirst => 'Fecha tomada · Nuevo primero';

  @override
  String get dateTakenOldestFirst => 'Fecha tomada · Más antiguo primero';

  @override
  String get dateAddedNewestFirst => 'Fecha añadida · Más reciente primero';

  @override
  String get dateAddedOldestFirst => 'Fecha añadida · Más antiguo primero';

  @override
  String get filenameAToZ => 'Nombre de archivo · A a Z';

  @override
  String get filenameZToA => 'Nombre de archivo · Z a A';

  @override
  String get fileSizeLargestFirst => 'Tamaño del archivo · Mayor primero';

  @override
  String get fileSizeSmallestFirst =>
      'Tamaño del archivo · Más pequeño primero';

  @override
  String get none => 'Ninguno';

  @override
  String get day => 'Día';

  @override
  String get month => 'Mes';

  @override
  String get year => 'Año';

  @override
  String get unknownDate => 'Fecha desconocida';

  @override
  String get today => 'Hoy';

  @override
  String get yesterday => 'Ayer';

  @override
  String get allMedia => 'Todo el contenido';

  @override
  String get videos => 'Vídeos';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'No podía preparar la siguiente medición de lanzamiento.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'Se necesita una versión de prueba en modo perfil.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android mediciones no están disponibles.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'Measuring. Regrese a la galería para capturar una sesión de desplazamiento.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Iniciar una sesión, navegar por la galería, luego volver aquí para detener y copiar el informe.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'Los informes contienen fechas, memoria y recuentos de solicitud.';

  @override
  String get stop => 'Para';

  @override
  String get start => 'Inicio';

  @override
  String get reset => 'Recuperación';

  @override
  String get done => 'Listo';

  @override
  String get performanceReportCopied => 'Informe de ejecución copiado';

  @override
  String get copyReport => 'Informe de copia';

  @override
  String get nextLaunchArmed => 'Siguiente lanzamiento armado';

  @override
  String get recordNextLaunch => 'Grabación del próximo lanzamiento';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Espera a “Siguiente lanzamiento armado”. Para un lanzamiento frío, abra Android Ajustes → Apps → Nuvia → Parada de fuerza, luego vuelva a abrir Nuvia de su icono de lanzador. Mantenga los datos de la aplicación.';

  @override
  String get launchReportCopied => 'Informe de lanzamiento copiado';

  @override
  String get copyLaunchReport => 'Informe de lanzamiento';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Las estimaciones presupuestarias y los plazos de ventanilla Android se separan de la actualización de pantalla y se presentan FPS.';

  @override
  String get yourGallery => 'Su galería';

  @override
  String get recentPhotos => 'Fotos recientes';

  @override
  String get tuesday18August => 'Martes 18 de agosto';

  @override
  String get followSystem => 'Sistema de seguimiento';

  @override
  String get light => 'Luz';

  @override
  String get dark => 'Oscuro';

  @override
  String get amoledBlack => 'AMOLED negro';

  @override
  String get fullAnimations => 'Animaciones completas';

  @override
  String get reducedMotion => 'Reducción del movimiento';

  @override
  String get minimalAnimations => 'Animaciones mínimas';

  @override
  String get lastUsedTab => 'Última pestaña usada';

  @override
  String get obsidian => 'Obsidiano';

  @override
  String get azure => 'Azul celeste';

  @override
  String get orchid => 'Orquídea';

  @override
  String get copper => 'Cobre';

  @override
  String get rose => 'Rosa';

  @override
  String get wallpaper => 'Papel pintado';

  @override
  String get selected => 'Seleccionado';

  @override
  String get wallpaperAccent => 'Papel pintado acento';

  @override
  String get apply => 'Aplicar';

  @override
  String get hexColor => 'Color hex';

  @override
  String get sixDigitsFrom09AndAF => 'Seis dígitos, de 0 a 9 y A a F';

  @override
  String get comfortable => 'Cómodo';

  @override
  String get compact => 'Compacto';

  @override
  String get groupPhotosByDate => 'Fotos de grupo por fecha';

  @override
  String get appliesWhenSortedByDate =>
      'Aplica cuando se haya fijado por fecha';

  @override
  String get filenames => 'Nombres de archivo';

  @override
  String get videoDuration => 'Duración del vídeo';

  @override
  String get animatedMediaBadges => 'Insignias mediáticas animadas';

  @override
  String get dateHeadings => 'Fecha epígrafes';

  @override
  String get resetGalleryPreferences =>
      '¿Reiniciar las preferencias de la galería?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Restaurar la apariencia predeterminada, idioma, configuración de inicio y visualización de galería. Tus medios, favoritos, bóveda, respaldos y ajustes de seguridad se mantienen.';

  @override
  String get preferencesCouldNotBeReset =>
      'Las preferencias no pueden ser reajustadas.';

  @override
  String get preferenceStorageIsUnavailable =>
      'El almacenamiento de preferencias no está disponible.';

  @override
  String get all => 'Todo';

  @override
  String get favoritesOnly => 'Sólo favoritos';

  @override
  String get dateRange => 'Gama de fecha';

  @override
  String get clearDateRange => 'Rango de fecha clara';

  @override
  String get folder => 'El Folder';

  @override
  String get folderSelected => 'Carpeta seleccionada';

  @override
  String get clearFolder => 'Carpeta clara';

  @override
  String get chooseFolder => 'Elija la carpeta';

  @override
  String get retryLoadingFolders => 'Carpetas de carga de reingreso';

  @override
  String get noAccessibleFolders => 'Sin carpetas accesibles';

  @override
  String get private => 'Privadas';

  @override
  String get couldNotLoadAlbums => 'No podía cargar discos';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'Intente volver a refrescar sus discos.';

  @override
  String get noAlbumsYet => 'Aún no hay álbumes';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Los álbumes de dispositivos aparecerán aquí automáticamente.';

  @override
  String get deviceAlbums => 'Discos de dispositivos';

  @override
  String get about => 'Acerca de';

  @override
  String get writeToSimpleCraft => 'Escriba al SimpleCraft';

  @override
  String get privacyPolicy => 'Política de privacidad';

  @override
  String get privacyPolicyLaunchFailed =>
      'No se pudo abrir la política de privacidad. Prueba a abrir la dirección en un navegador.';

  @override
  String get versionAndLicenses => 'Versión y licencias';

  @override
  String get tinted => 'Tintado';

  @override
  String get frostedGlass => 'Cristal escarpado';

  @override
  String get soft => 'Suave';

  @override
  String get balanced => 'Saldo';

  @override
  String get strong => 'Fuerte';

  @override
  String get auto => 'El coche';

  @override
  String get disableBottomBarAutoHide =>
      'Desactivar la barra inferior auto ocultar';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Mantenga la barra de navegación visible mientras se desplaza.';

  @override
  String get glass => 'Vidrio';

  @override
  String get glassStyle => 'Estilo de vidrio';

  @override
  String get glassStrength => 'Fuerza de vidrio';

  @override
  String get glassColor => 'Color de vidrio';

  @override
  String get glassBlur => 'Difusor de vidrio';

  @override
  String get glassOpacity => 'Opacidad de vidrio';

  @override
  String get shapeAndPosition => 'Forma y posición';

  @override
  String get roundEnds => 'Finales de la Ronda';

  @override
  String get glassHeight => 'Altura de vidrio';

  @override
  String get glassWidth => 'Ancho de vidrio';

  @override
  String get barPosition => 'Posición de Bar';

  @override
  String get resetToDefaults => 'Retorno a los defectos';

  @override
  String get iconChoicesUnavailable => 'Opciones de iconos no disponibles';

  @override
  String get nuviaIcon => 'Icono de Nuvia';

  @override
  String get iconChangeFailed => 'El cambio de iconos falló';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'Su lanzador puede tomar un momento para actualizar.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'No podía cambiar el icono del lanzador. Inténtalo de nuevo.';

  @override
  String get appIconOnYourHomeScreen =>
      'Icono de aplicación en la pantalla de inicio';

  @override
  String get searchFilesAndFolders => 'Buscar archivos y carpetas';

  @override
  String get newest => 'Más reciente';

  @override
  String get oldest => 'Más viejo';

  @override
  String get name => 'Nombre';

  @override
  String get size => 'Tamaño';

  @override
  String get availableWhenSortingByDate =>
      'Disponible cuando se clasifica por fecha.';

  @override
  String get deviceStorage => 'Almacenamiento del dispositivo';

  @override
  String get retryStorageOverview => 'Resumen del almacenamiento de la entrada';

  @override
  String get readingInternalStorage => 'Leyendo almacenamiento interno...';

  @override
  String get freeUpSpace => 'Espacio libre';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'El almacenamiento no está disponible. Compruebe el acceso a los medios de comunicación e intente de nuevo.';

  @override
  String get compareOriginalFiles => '¿Compararar archivos originales?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia lee los bytes originales, incluyendo la ubicación incrustada cuando está presente, para verificar coincidencias exactas. Todo permanece en este dispositivo.';

  @override
  String get scanFiles => 'Archivo de exploración';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'Para una comparación exacta se requiere acceso a los ficheros originales.';

  @override
  String get scanCancelled => 'Escáner cancelado.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'No podía comparar estos archivos. Compruebe el acceso a los medios de comunicación e intente de nuevo.';

  @override
  String get clearRemovableCache => '¿Despejado caché extraíble?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Borra archivos temporales caducados y caché de miniatura decodificada. Se mantienen los medios de comunicación, copias de seguridad, preferencias y datos de bóveda.';

  @override
  String get clearCache => 'Caché transparente';

  @override
  String get couldNotClearTheCache => 'No podía limpiar el caché.';

  @override
  String get keepOriginal => 'Mantener original';

  @override
  String get selectUpTo2000ItemsAtA =>
      'Seleccione hasta 2.000 artículos a la vez.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'No podía seleccionar la papelera de reciclaje. Inténtalo de nuevo.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'Este artículo no está disponible. Puede haber expirado o cambiado.';

  @override
  String get expiryUnavailable => 'Gastos no disponibles';

  @override
  String get expiringToday => 'Explorando hoy';

  @override
  String get cancelSelection => 'Cancelar selección';

  @override
  String get manageRecycleBin => 'Gestión de reciclaje Bin';

  @override
  String get selectItems => 'Seleccione elementos';

  @override
  String get emptyRecycleBin => 'Vaciar la papelera';

  @override
  String get recycleBinUnavailable => 'Papelera de reciclaje no disponible';

  @override
  String get recycleBinRequiresAndroid11 =>
      'La papelera de reciclaje requiere Android 11';

  @override
  String get nothingToRestore => 'Nada para restaurar';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Las fotos y vídeos que se mueven aquí pueden ser restaurados antes de que expiren.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'Este dispositivo no puede mostrar la papelera de reciclaje de Android en Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Muestra los medios Android pone a disposición de Nuvia. Android maneja el vencimiento.';

  @override
  String get loadMore => 'Carga más';

  @override
  String get largeFiles => 'Grandes archivos';

  @override
  String get refresh => 'Refresco';

  @override
  String get largePhotosAndVideos => 'Grandes fotos y videos';

  @override
  String get reviewFilesOf10MiBOrMore => 'Archivos de revisión de 10 MiB o más';

  @override
  String get compareOriginalFilesOnDemand =>
      'Compare archivos originales bajo demanda';

  @override
  String get reviewMediaHeldByAndroid =>
      'Medios de examen celebrados en Android';

  @override
  String get clearApplicationCache => 'Caché de aplicación transparente';

  @override
  String get checkingRemovableCache => 'Comprobando caché extraíble...';

  @override
  String get exactMatches => 'Funciones exactas';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Compare fotos y videos públicos accesibles. Siempre se mantiene un original por grupo.';

  @override
  String get findDuplicates => 'Encontrar duplicados';

  @override
  String get cancelScan => 'Cancela el escaneo';

  @override
  String get noExactDuplicatesFound => 'No hay duplicados exactos encontrados';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Mostrando 256 copias. Revise estos, luego escanee de nuevo.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'La papelera de reciclaje requiere Android 11 o posterior.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Reclamable después de la eliminación permanente.';

  @override
  String get largestFilesFirst => 'Archivos más grandes primero';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Seleccione elementos para pasar a la papelera de reciclaje.';

  @override
  String get noAccessibleFilesHere => 'No hay archivos accesibles aquí';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Esta acción admite hasta $countString artículos. Seleccione un set más pequeño.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Compartir hoja abierta para $countString artículos';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString se mudó a la papelera de reciclaje';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString eliminado permanentemente';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString no disponible';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString no se pudo completar o verificar';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Se añadieron $countString a favoritos.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString eliminado de Favoritos.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString indisponible.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Seleccionando... $countString encontrado';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, favorito';
  }

  @override
  String jumpToYear(String year) {
    return 'Salto $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Quedan $countString días',
      many: 'Quedan $countString días',
      one: 'Queda $countString día',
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

    return 'Se registraron $countString entradas de medios';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'No se pudieron leer $countString elementos.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Coincidencia $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'Estado de lanzamiento: $status';
  }

  @override
  String get launchComplete => 'Completa';

  @override
  String get launchRecording => 'Grabación';

  @override
  String get launchIncomplete => 'Incompleto';

  @override
  String get launchInterrupted => 'Interrupción';

  @override
  String get launchLegacy => 'Informe anterior';

  @override
  String resetActiveFilters(int count) {
    return 'Reiniciar filtros ($count activos)';
  }

  @override
  String get internalStorage => 'Almacenamiento interno';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'Valóranos';

  @override
  String get playListingUnavailable => 'La ficha de Nuvia no está disponible.';

  @override
  String get proHeadline => 'Una galería mejor, |juntos.|';

  @override
  String get proIntro =>
      'Si Nuvia forma parte de tu día a día, ayúdanos a mantenerla bonita, rápida y privada.';

  @override
  String get proIndependent => 'Apoya el desarrollo independiente';

  @override
  String get proIndependentBody =>
      'Ayuda a SimpleCraft a seguir mejorando Nuvia.';

  @override
  String get proAdFree => 'Siempre sin anuncios';

  @override
  String get proAdFreeBody => 'Disfruta de tus recuerdos sin interrupciones.';

  @override
  String get proPersonalization => 'Personalización exclusiva';

  @override
  String get proPersonalizationBody =>
      'Iconos y colores de acento especiales para quienes nos apoyan.';

  @override
  String get proRecognition => 'Insignia Pro';

  @override
  String get proRecognitionBody =>
      'Una pequeña muestra de nuestro agradecimiento.';

  @override
  String get proSupport => 'Apoyar a Nuvia';

  @override
  String get proUnavailable => 'Las compras aún no están disponibles.';

  @override
  String get proPurchaseInfo => 'Pago único · Sin suscripción';

  @override
  String get proRestore => 'Restaurar compras';

  @override
  String get proChecking => 'Comprobando la compra…';

  @override
  String get proCheckout => 'Abriendo Google Play…';

  @override
  String get proPending =>
      'Pago pendiente. Las ventajas se activarán al completarlo.';

  @override
  String get proRestoring => 'Restaurando compras…';

  @override
  String get proRestored => 'Compra restaurada.';

  @override
  String get proNoPurchase => 'No se encontró una compra de Nuvia Pro.';

  @override
  String get proCanceled => 'Compra cancelada.';

  @override
  String get proFailed =>
      'Los pagos de Google Play no están disponibles. Inténtalo más tarde.';

  @override
  String get proFinalizing => 'Finalizando la compra…';

  @override
  String get proUnconfirmed => 'Google Play no pudo confirmar la compra.';

  @override
  String get proThanks => 'Gracias por tu apoyo.';

  @override
  String get proThanksBody =>
      'Nos ayudas a seguir creando aplicaciones bonitas, privadas y cuidadas.';

  @override
  String get proSignoff => 'Con gratitud, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Champán';

  @override
  String get proRewardBronze => 'Bronce';

  @override
  String get proRewardRose => 'Champán rosado';

  @override
  String get similarPhotos => 'Fotos similares';

  @override
  String get similarReview => 'Revisa cada foto. Las imágenes pueden variar.';

  @override
  String get noSimilarPhotos => 'No se encontraron fotos similares';

  @override
  String get filterLandscape => 'Horizontal';

  @override
  String get filterPortrait => 'Vertical';

  @override
  String get filterWidth => 'Ancho';

  @override
  String get filterHeight => 'Alto';

  @override
  String get referencePhoto => 'Conservar para comparar';
}
