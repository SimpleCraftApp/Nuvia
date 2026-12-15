// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Portuguese (`pt`).
class AppLocalizationsPt extends AppLocalizations {
  AppLocalizationsPt([String locale = 'pt']) : super(locale);

  @override
  String get createDeviceAlbum => 'Criar álbum';

  @override
  String get renameDeviceAlbum => 'Renomear álbum';

  @override
  String get deviceAlbumName => 'Nome do álbum';

  @override
  String get albumCreateLocation =>
      'Escolha uma pasta superior em DCIM, Pictures ou Movies.';

  @override
  String get albumRenameLocation => 'Escolha a pasta que contém este álbum.';

  @override
  String get deviceAlbumCreated => 'Álbum criado.';

  @override
  String get deviceAlbumRenamed => 'Álbum renomeado.';

  @override
  String get deviceAlbumConflict => 'Esse nome já existe.';

  @override
  String get deviceAlbumFailed =>
      'Verifique o nome, a pasta e o acesso ao armazenamento.';

  @override
  String get moveToDeviceAlbum => 'Mover para álbum';

  @override
  String get copyToDeviceAlbum => 'Copiar para álbum';

  @override
  String get searchDeviceAlbums => 'Buscar álbuns';

  @override
  String albumTransferProgress(int current, int total) {
    return 'Processando $current de $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'Concluídos $done · Ignorados $skipped · Falhas $failed · Não processados $remaining · Sem confirmação $unknown';
  }

  @override
  String get language => 'Idioma';

  @override
  String get systemDefault => 'Padrão do sistema';

  @override
  String get appDisplayLanguage => 'Idioma do app';

  @override
  String get searchLanguages => 'Pesquisar idiomas';

  @override
  String get noMatchingLanguages => 'Nenhum idioma encontrado';

  @override
  String get settings => 'Configurações';

  @override
  String get videoPlayback => 'Reprodução de vídeo';

  @override
  String get privacySecurity => 'Privacidade e segurança';

  @override
  String get privateVault => 'Cofre privado';

  @override
  String get privateVaultSettings => 'Credencial, biometria e proteção de tela';

  @override
  String get appLock => 'Bloqueio do app';

  @override
  String get appLockSettings =>
      'Desbloqueio, bloqueio automático e aplicativos recentes';

  @override
  String get storageBackup => 'Armazenamento e backup';

  @override
  String get recycleBin => 'Lixeira';

  @override
  String get reviewTrashedMedia => 'Reveja e restaure a mídia destruída';

  @override
  String get duplicateFinder => 'Achador duplicado';

  @override
  String get compareExactFiles =>
      'Compare os arquivos para correspondência exata';

  @override
  String get encryptedBackup => 'Backup e restauração do cofre privado';

  @override
  String get backupVaultMedia =>
      'Faça backup seguro das suas fotos e dos seus vídeos privados.';

  @override
  String get galleryBackupRestore => 'Backup e restauração da galeria';

  @override
  String get backupGalleryMedia =>
      'Faça backup da galeria, dos favoritos e das configurações compatíveis.';

  @override
  String get preferences => 'Preferências';

  @override
  String get performanceDiagnostics => 'Diagnósticos de desempenho';

  @override
  String get resetPreferences => 'Reiniciar preferências';

  @override
  String get restoreAppearanceDefaults =>
      'Restaurar aparência e padrões de galeria';

  @override
  String get photos => 'Fotos';

  @override
  String get albums => 'Álbuns';

  @override
  String get favorites => 'Favoritos';

  @override
  String get mediaManagementAccess => 'Acesso de gerenciamento de mídia';

  @override
  String get mediaManagementDescription =>
      'Permita que o Nuvia gerencie fotos e vídeos sem confirmações repetidas do sistema. O Nuvia ainda pedirá confirmação antes de excluir sua mídia.';

  @override
  String get accessAllowed => 'Permitido';

  @override
  String get accessNotAllowed => 'Não é permitido';

  @override
  String get unavailable => 'Indisponível';

  @override
  String get accessRequiresAndroid12 => 'Requer Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android configurações de gerenciamento de mídia não estão disponíveis.';

  @override
  String get movingToBin => 'Mudando para o lixo...';

  @override
  String get deleting => 'Apagando...';

  @override
  String get restoring => 'Restaurando...';

  @override
  String get movedToBin => 'Movido para a lixeira.';

  @override
  String get permanentlyDeleted => 'Excluído permanentemente.';

  @override
  String get restored => 'Restaurado.';

  @override
  String get noChangesMade => 'Nenhuma mudança feita.';

  @override
  String get trashFailed =>
      'Não foi possível mover os itens selecionados para o bin.';

  @override
  String get deleteFailed => 'Não foi possível apagar os itens selecionados.';

  @override
  String get restoreFailed =>
      'Não foi possível restaurar os itens selecionados.';

  @override
  String get confirmEmptyBin => 'Lixeira vazia?';

  @override
  String get confirmDeletePermanently => 'Excluir permanentemente?';

  @override
  String get confirmMoveToBin => 'Mover para a lixeira?';

  @override
  String get deletePermanently => 'Excluir permanentemente';

  @override
  String get moveToBin => 'Mover para a lixeira';

  @override
  String get restore => 'Restaurar';

  @override
  String get cancel => 'Cancelar';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Exclua permanentemente as mídias acessíveis na lixeira, até $limitString itens por confirmação. Não será possível restaurá-las.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Estes itens serão excluídos permanentemente e não poderão ser restaurados da lixeira.',
      many:
          'Estes itens serão excluídos permanentemente e não poderão ser restaurados da lixeira.',
      one:
          'Este item será excluído permanentemente e não poderá ser restaurado da lixeira.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Você pode restaurar estes itens da lixeira antes que eles expirem.',
      many:
          'Você pode restaurar estes itens da lixeira antes que eles expirem.',
      one: 'Você pode restaurar este item da lixeira antes que ele expire.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Expira $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString selecionados';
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
      other: '$countString itens',
      many: '$countString itens',
      one: '$countString item',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Cor de destaque';

  @override
  String get customColor => 'Cor personalizada';

  @override
  String get general => 'Geral';

  @override
  String get interfaceFont => 'Fonte da interface';

  @override
  String get interfaceScale => 'Escala da interface';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Ajuste o tamanho dos elementos de interface.';

  @override
  String get navigationBar => 'Barra de navegação';

  @override
  String get glassSizeAndPosition => 'Vidro, tamanho e posição';

  @override
  String get theme => 'Tema';

  @override
  String get galleryAppearance => 'Aparência na galeria';

  @override
  String get animations => 'Animações';

  @override
  String get interfaceMotion => 'Movimento de interface';

  @override
  String get hapticFeedback => 'Resposta tátil';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Sinta vibrações sutis durante as interações.';

  @override
  String get gallery => 'Galeria';

  @override
  String get photoGrid => 'Grade de fotos';

  @override
  String get columnsPerRow => 'Colunas por linha';

  @override
  String get albumGrid => 'Grade do álbum';

  @override
  String get albumCoverSize => 'Tamanho da capa do álbum';

  @override
  String get defaultTab => 'Página padrão';

  @override
  String get opensOnLaunch => 'Abre no lançamento';

  @override
  String get defaultSorting => 'Ordenação padrão';

  @override
  String get timelineGrouping => 'Grupo de linha do tempo';

  @override
  String get galleryLabels => 'Rótulos da galeria';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'Nomes de arquivos, crachás e cabeçalhos de datas';

  @override
  String get moveToRecycleBin => 'Mover para a lixeira';

  @override
  String get searchPhotos => 'Pesquisar fotos';

  @override
  String get closeSearch => 'Fechem a busca';

  @override
  String get clearSearch => 'Limpar a busca';

  @override
  String get galleryOptions => 'Opções da galeria';

  @override
  String get closeGalleryOptions => 'Feche as opções da galeria';

  @override
  String get sortBy => 'Ordenar por';

  @override
  String get sortDetails => 'Ordenar detalhes';

  @override
  String get groupBy => 'Agrupar por';

  @override
  String get gridColumns => 'Colunas da grade';

  @override
  String get selectAll => 'Selecione todos';

  @override
  String removeMedia(String items) {
    return 'Remova $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString itens selecionados',
      many: '$countString itens selecionados',
      one: '$countString item selecionado',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size disponível';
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
    return 'Outros usados $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$used de $total em uso · $available disponíveis';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache limpo. $size liberado no disco.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk no disco $memory na memória';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size em cópias verificadas';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString arquivos · $size cada',
      many: '$countString arquivos · $size cada',
      one: '$countString arquivo · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference =>
      'Não foi possível salvar essa preferência.';

  @override
  String get playbackSpeed => 'Velocidade de reprodução';

  @override
  String get removeLocationOnShare => 'Remova a localização na partilha';

  @override
  String get videoDefaults => 'Predefinições de vídeo';

  @override
  String get unavailableTapToTryAgain =>
      'Indisponível.  Toque para tentar de novo.';

  @override
  String get loading => 'Carregando...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Compartilha JPEG cópias com metadados removidos.  Outros formatos estão bloqueados.';

  @override
  String get autoplayVideos => 'Reproduzir vídeos automaticamente';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Tocar quando aberto na galeria pública';

  @override
  String get startMuted => 'Começar em silêncio';

  @override
  String get openVideosWithSoundOff => 'Abra vídeos com som desligado';

  @override
  String get rememberPosition => 'Lembre-se da posição';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Retomar vídeos recentes de onde você parou';

  @override
  String get cropToFill => 'Recorte para preencher';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Encha a tela em vez de encaixar o quadro inteiro';

  @override
  String get repeatVideos => 'Repita os vídeos';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Reproduza o vídeo atual quando terminar';

  @override
  String feedbackInstructions(String address) {
    return 'Abra seu aplicativo de e-mail e escreva para $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Versão $version · Construir $build';
  }

  @override
  String get sendFeedback => 'Enviar feedback';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'O e-mail não está disponível neste dispositivo.';

  @override
  String get close => 'Fechar';

  @override
  String get madeWithBySimpleCraft => 'Feito com ❤️ pela SimpleCraft.';

  @override
  String get aboutNuvia => 'Sobre o Nuvia';

  @override
  String get nuviaLogo => 'Logotipo do Nuvia';

  @override
  String get openSourceLicenses => 'Licenças de código aberto';

  @override
  String get cancelOperation => 'Cancelar operação';

  @override
  String get clearSelection => 'Limpar a seleção';

  @override
  String get shareSelected => 'Compartilhar selecionado';

  @override
  String get removeSelectedMedia => 'Remover a mídia selecionada';

  @override
  String get organizeSelection => 'Organize a seleção';

  @override
  String get selectionActions => 'Ações de seleção';

  @override
  String get loadingGallery => 'Carregando galeria';

  @override
  String get loadingYourGallery => 'Carregando sua galeria';

  @override
  String get galleryIsUnavailable => 'A galeria não está disponível';

  @override
  String get tryCheckingMediaAccessAgain =>
      'Tente checar o acesso à mídia de novo.';

  @override
  String get retry => 'Tente de novo';

  @override
  String get allowAccessToYourMedia => 'Permita o acesso à sua mídia';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia mostra as fotos e vídeos que você permite neste dispositivo.';

  @override
  String get openSettings => 'Abrir configurações';

  @override
  String get allowAccess => 'Permitir o acesso';

  @override
  String get limitedLibraryAccess => 'Acesso limitado à biblioteca';

  @override
  String get manageAccess => 'Gerencie o acesso';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Termine ou cancele a ação Android.';

  @override
  String get couldNotCancelThisAction => 'Não pude cancelar esta ação.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Escolha um ponto final na janela de rolagem atual.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'Nenhum item acessível corresponde a esta seleção.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'Não consegui terminar de selecionar a mídia.  Tente de novo.';

  @override
  String get mediaManagementIsUnavailable =>
      'A gestão da mídia não está disponível.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Restaure esses itens antes de expirarem.';

  @override
  String get requiresAndroid11OrLater => 'Requer Android 11 ou mais tarde.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'Não é possível recuperar mídia excluída permanentemente.';

  @override
  String get sharing => 'Compartilhando...';

  @override
  String get noChangesMade2 => 'Nenhuma mudança feita';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Nada compartilhado.  Apenas JPEG fotos suportadas podem ser compartilhadas sem localização.  Verifique o acesso e espaço disponível';

  @override
  String get noMediaWasChanged => 'Nenhuma mídia foi mudada.';

  @override
  String get couldnTShareTheSelectedItems =>
      'Não pude compartilhar os itens selecionados.';

  @override
  String get chooseUpTo2000ItemsAtA => 'Escolha até 2.000 itens de cada vez.';

  @override
  String get favoritesAreUpToDate => 'Os favoritos estão atualizados.';

  @override
  String get couldNotUpdateFavorites =>
      'Não foi possível atualizar os Favoritos.';

  @override
  String get copyToPrivateVault => 'Copiar para o cofre privado';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Crie cópias criptografadas verificadas.  Os originais ficam na sua galeria.';

  @override
  String get moveToPrivateVault => 'Mover para o cofre privado';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Verifique cópias criptografadas, então remova originais da galeria com o consentimento de Android.';

  @override
  String get addToFavorites => 'Adicionar aos Favoritos';

  @override
  String get removeFromFavorites => 'Remova dos Favoritos';

  @override
  String get selectAllMatchingItems =>
      'Selecione todos os itens correspondentes';

  @override
  String get selectRangeInThisWindow => 'Selecione o intervalo nesta janela';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android acesso ao original foi negado.  Os originais foram mantidos.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'O soldado Vault não podia abrir.  Tente de novo.';

  @override
  String get selecting => 'Selecionando...';

  @override
  String get tapTheLastItemInTheRange => 'Toque no último item do intervalo';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'Esse mês está fora da linha do tempo.';

  @override
  String get thisItemIsNoLongerAvailable =>
      'Este item não está mais disponível.';

  @override
  String get couldNotLoadMedia => 'Não foi possível carregar a mídia';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Tente novamente refrescar sua biblioteca.';

  @override
  String get noFavoritesYet => 'Sem favoritos ainda';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Bata no coração do espectador para adicionar um favorito.';

  @override
  String get noMatchingMedia => 'Nenhuma mídia encontrada';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Tente uma busca diferente ou mude seus filtros.';

  @override
  String get noPhotosOrVideosYet => 'Sem fotos ou vídeos ainda';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'A mídia que você pode acessar aparecerá aqui automaticamente.';

  @override
  String get selectDateGroup => 'Selecione o grupo de datas';

  @override
  String get retryLoadingMedia => 'Tente novamente carregar a mídia';

  @override
  String get video => 'Vídeo';

  @override
  String get photo => 'Foto';

  @override
  String get fastScroll => 'Pergaminho rápido';

  @override
  String get jumpToDate => 'Pule até a data';

  @override
  String get jumpToLoadedDates => 'Pular para datas carregadas';

  @override
  String get dateTakenNewestFirst => 'Data tomada · Novas primeiro';

  @override
  String get dateTakenOldestFirst => 'Data tirada: o mais velho primeiro';

  @override
  String get dateAddedNewestFirst => 'Data adicionada · Novas primeiro';

  @override
  String get dateAddedOldestFirst => 'Data adicionada. A mais velha primeiro';

  @override
  String get filenameAToZ => 'Nome do arquivo · A a Z';

  @override
  String get filenameZToA => 'Nome do arquivo · Z para A';

  @override
  String get fileSizeLargestFirst => 'Tamanho de arquivo: o maior primeiro';

  @override
  String get fileSizeSmallestFirst => 'Tamanho de arquivo: o menor primeiro';

  @override
  String get none => 'Nenhum';

  @override
  String get day => 'Dia';

  @override
  String get month => 'Mês';

  @override
  String get year => 'Ano';

  @override
  String get unknownDate => 'Data desconhecida';

  @override
  String get today => 'Hoje';

  @override
  String get yesterday => 'Ontem';

  @override
  String get allMedia => 'Todas as mídias';

  @override
  String get videos => 'Vídeos';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'Não foi possível preparar a próxima medição de lançamento.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'É necessária uma versão de teste em modo de perfil.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android medições não estão disponíveis.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'Medindo.  Volte para a galeria para capturar uma sessão de rolagem.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Comece uma sessão, navegue na galeria, e volte aqui para parar e copiar o relatório.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'Relatórios contêm timing, memória e requisição conta.';

  @override
  String get stop => 'Pare';

  @override
  String get start => 'Comece';

  @override
  String get reset => 'Reiniciar';

  @override
  String get done => 'Concluir';

  @override
  String get performanceReportCopied => 'Relatório de desempenho copiado';

  @override
  String get copyReport => 'Copiando relatório';

  @override
  String get nextLaunchArmed => 'Próximo lançamento armado';

  @override
  String get recordNextLaunch => 'Grave o próximo lançamento';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Para um lançamento frio, abra Android Configurações → Apps → Nuvia → Force stop, então reabra Nuvia do ícone do lançador.  Mantenha os dados do aplicativo.';

  @override
  String get launchReportCopied => 'Relatório de lançamento copiado';

  @override
  String get copyLaunchReport => 'Copiando relatório de lançamento';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Estimativas do orçamento e prazos da janela Android estão separados da atualização da exibição e apresentou FPS.';

  @override
  String get yourGallery => 'Sua galeria';

  @override
  String get recentPhotos => 'Fotos recentes';

  @override
  String get tuesday18August => 'Terça-feira, 18 de agosto';

  @override
  String get followSystem => 'Siga o sistema';

  @override
  String get light => 'Luz';

  @override
  String get dark => 'Escuro';

  @override
  String get amoledBlack => 'AMOLED preto';

  @override
  String get fullAnimations => 'Animações completas';

  @override
  String get reducedMotion => 'Movimento reduzido';

  @override
  String get minimalAnimations => 'Animações mínimas';

  @override
  String get lastUsedTab => 'Última aba usada';

  @override
  String get obsidian => 'Obsidiano';

  @override
  String get azure => 'Azul-celeste';

  @override
  String get orchid => 'Orquídea';

  @override
  String get copper => 'Cobre';

  @override
  String get rose => 'Rosa';

  @override
  String get wallpaper => 'Papel de parede';

  @override
  String get selected => 'Seleccionado';

  @override
  String get wallpaperAccent => 'Acento de papel de parede';

  @override
  String get apply => 'Aplique';

  @override
  String get hexColor => 'Cor do Hex';

  @override
  String get sixDigitsFrom09AndAF => 'Seis dígitos, de 0-9 e A-F';

  @override
  String get comfortable => 'Confortável';

  @override
  String get compact => 'Compacto';

  @override
  String get groupPhotosByDate => 'Agrupe fotos por data';

  @override
  String get appliesWhenSortedByDate => 'Aplica-se quando ordenado por data';

  @override
  String get filenames => 'Nomes de arquivos';

  @override
  String get videoDuration => 'Duração do vídeo';

  @override
  String get animatedMediaBadges => 'Emblemas animados da mídia';

  @override
  String get dateHeadings => 'Títulos de data';

  @override
  String get resetGalleryPreferences => 'Reiniciar preferências da galeria?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Restaurar as configurações padrão de aparência, linguagem, inicialização e exibição de galeria.  Sua mídia, favoritos, cofre, backups e configurações de segurança são mantidos.';

  @override
  String get preferencesCouldNotBeReset =>
      'Preferências não puderam ser reiniciadas.';

  @override
  String get preferenceStorageIsUnavailable =>
      'O armazenamento de preferências está indisponível.';

  @override
  String get all => 'Todos';

  @override
  String get favoritesOnly => 'Apenas favoritos';

  @override
  String get dateRange => 'Data de intervalo';

  @override
  String get clearDateRange => 'Alcance de data livre';

  @override
  String get folder => 'Pasta';

  @override
  String get folderSelected => 'Pasta selecionada';

  @override
  String get clearFolder => 'Limpar a pasta';

  @override
  String get chooseFolder => 'Escolha a pasta';

  @override
  String get retryLoadingFolders => 'Tente novamente carregar pastas';

  @override
  String get noAccessibleFolders => 'Sem pastas acessíveis';

  @override
  String get private => 'Soldado';

  @override
  String get couldNotLoadAlbums => 'Não foi possível carregar álbuns';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'Tente novamente atualizar seus álbuns.';

  @override
  String get noAlbumsYet => 'Sem álbuns ainda';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Os álbuns de dispositivos aparecerão aqui automaticamente.';

  @override
  String get deviceAlbums => 'Álbuns de dispositivos';

  @override
  String get about => 'Sobre';

  @override
  String get writeToSimpleCraft => 'Escreva para SimpleCraft';

  @override
  String get privacyPolicy => 'Política de privacidade';

  @override
  String get privacyPolicyLaunchFailed =>
      'Não foi possível abrir a política de privacidade. Tente abrir o endereço em um navegador.';

  @override
  String get versionAndLicenses => 'Versão e licenças';

  @override
  String get tinted => 'Tintado';

  @override
  String get frostedGlass => 'Vidro gelado';

  @override
  String get soft => 'Suave';

  @override
  String get balanced => 'Equilibrado';

  @override
  String get strong => 'Forte';

  @override
  String get auto => 'carro';

  @override
  String get disableBottomBarAutoHide =>
      'Desabilitar barra inferior auto esconde';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Mantenha a barra de navegação visível enquanto rola.';

  @override
  String get glass => 'Vidro';

  @override
  String get glassStyle => 'Estilo de vidro';

  @override
  String get glassStrength => 'Força de vidro';

  @override
  String get glassColor => 'Cor do vidro';

  @override
  String get glassBlur => 'Borrão de vidro';

  @override
  String get glassOpacity => 'Opacidade de vidro';

  @override
  String get shapeAndPosition => 'Forma e posição';

  @override
  String get roundEnds => 'Fim redondo';

  @override
  String get glassHeight => 'Altura do vidro';

  @override
  String get glassWidth => 'Largura de vidro';

  @override
  String get barPosition => 'Posição da barra';

  @override
  String get resetToDefaults => 'Reiniciar como padrão';

  @override
  String get iconChoicesUnavailable => 'Escolhas de ícones indisponível';

  @override
  String get nuviaIcon => 'Ícone do Nuvia';

  @override
  String get iconChangeFailed => 'Mudança de ícone falhou';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'Seu lançador pode levar um momento para atualizar.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'Não pude mudar o ícone do lançador.  Tente de novo.';

  @override
  String get appIconOnYourHomeScreen =>
      'Ícone do aplicativo em sua tela inicial';

  @override
  String get searchFilesAndFolders => 'Procure arquivos e pastas';

  @override
  String get newest => 'Mais novo';

  @override
  String get oldest => 'Mais velho';

  @override
  String get name => 'Nome';

  @override
  String get size => 'Tamanho';

  @override
  String get availableWhenSortingByDate => 'Disponível por data.';

  @override
  String get deviceStorage => 'Armazenamento do dispositivo';

  @override
  String get retryStorageOverview => 'Retentar visão geral do armazenamento';

  @override
  String get readingInternalStorage => 'Lendo o armazenamento interno...';

  @override
  String get freeUpSpace => 'Liberte o espaço';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'O armazenamento não está disponível.  Verifique o acesso à mídia e tente novamente.';

  @override
  String get compareOriginalFiles => 'Comparar arquivos originais?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia lê bytes originais, incluindo localização incorporada quando presente, para verificar as correspondências exatas.  Tudo fica neste dispositivo.';

  @override
  String get scanFiles => 'Analisar arquivos';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'O acesso ao arquivo original é necessário para uma comparação exata.';

  @override
  String get scanCancelled => 'A varredura foi cancelada.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'Não foi possível comparar esses arquivos.  Verifique o acesso à mídia e tente novamente.';

  @override
  String get clearRemovableCache => 'Um cache removível claro?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Limpa arquivos temporários expirados e decodificado cache de miniaturas.  Mídia, backups, preferências e dados do cofre são mantidos.';

  @override
  String get clearCache => 'Limpar o esconderijo';

  @override
  String get couldNotClearTheCache => 'Não consegui limpar o tesouro.';

  @override
  String get keepOriginal => 'Mantenha original';

  @override
  String get selectUpTo2000ItemsAtA => 'Selecione até 2.000 itens de cada vez.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'Não foi possível selecionar a Lixeira.  Tente de novo.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'Este item não está disponível.  Pode ter expirado ou mudado.';

  @override
  String get expiryUnavailable => 'Expiração indisponível';

  @override
  String get expiringToday => 'Expirando hoje';

  @override
  String get cancelSelection => 'Cancelar seleção';

  @override
  String get manageRecycleBin => 'Gerenciar Lixeira';

  @override
  String get selectItems => 'Selecione os itens';

  @override
  String get emptyRecycleBin => 'Esvaziar a lixeira';

  @override
  String get recycleBinUnavailable => 'Lixeira indisponível';

  @override
  String get recycleBinRequiresAndroid11 => 'Lixeira requer Android 11';

  @override
  String get nothingToRestore => 'Nada para restaurar';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Fotos e vídeos movidos aqui podem ser restaurados antes de expirarem.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'Este dispositivo não pode mostrar a Lixeira Android em Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Mostra a mídia Android está disponível para Nuvia. Android consegue expirar.';

  @override
  String get loadMore => 'Carregar mais';

  @override
  String get largeFiles => 'Arquivos grandes';

  @override
  String get refresh => 'Atualizar';

  @override
  String get largePhotosAndVideos => 'Grandes fotos e vídeos';

  @override
  String get reviewFilesOf10MiBOrMore => 'Revise arquivos de 10 MiB ou mais';

  @override
  String get compareOriginalFilesOnDemand =>
      'Compare os arquivos originais sob demanda';

  @override
  String get reviewMediaHeldByAndroid =>
      'Revisão da mídia realizada por Android';

  @override
  String get clearApplicationCache => 'Limpar o cache da aplicação';

  @override
  String get checkingRemovableCache => 'Checando o cache removível...';

  @override
  String get exactMatches => 'Combinação exata';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Compare fotos e vídeos públicos acessíveis. Um original por grupo é sempre mantido.';

  @override
  String get findDuplicates => 'Encontre duplicatas';

  @override
  String get cancelScan => 'Cancele a varredura';

  @override
  String get noExactDuplicatesFound => 'Nenhuma cópia exata encontrada';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Mostrando 256 cópias. Reveja estes, e depois escaneie de novo.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'Lixeira requer Android 11 ou mais tarde.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Reembolsável após remoção permanente.';

  @override
  String get largestFilesFirst => 'Os arquivos maiores primeiro';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Selecione itens para mover para a Lixeira.';

  @override
  String get noAccessibleFilesHere => 'Não há arquivos acessíveis aqui';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Esta ação suporta até $countString itens.  Selecione um conjunto menor.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Folha aberta para $countString itens';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString mudou-se para Lixeira';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString permanentemente deletados';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString não está disponível';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString não puderam ser completados ou verificados';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString adicionados aos favoritos.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString removidos dos favoritos.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString não está disponível.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Selecionando... $countString encontrado';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, favorito';
  }

  @override
  String jumpToYear(String year) {
    return 'Pule para $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Restam $countString dias',
      many: 'Restam $countString dias',
      one: 'Resta $countString dia',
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

    return '$countString entradas de mídia verificadas';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Não foi possível ler $countString itens.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Correspondência $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'Estado de lançamento: $status';
  }

  @override
  String get launchComplete => 'Completo';

  @override
  String get launchRecording => 'Gravando';

  @override
  String get launchIncomplete => 'Incompleto';

  @override
  String get launchInterrupted => 'Interrompeu';

  @override
  String get launchLegacy => 'Relatório anterior';

  @override
  String resetActiveFilters(int count) {
    return 'Reinicie os filtros ($count ativos)';
  }

  @override
  String get internalStorage => 'Armazenamento interno';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'Avalie o app';

  @override
  String get playListingUnavailable => 'A página do Nuvia não está disponível.';

  @override
  String get proHeadline => 'Uma galeria melhor, |juntos.|';

  @override
  String get proIntro =>
      'Se o Nuvia faz parte do seu dia a dia, ajude a mantê-lo bonito, rápido e privado.';

  @override
  String get proIndependent => 'Apoie o desenvolvimento independente';

  @override
  String get proIndependentBody =>
      'Ajude a SimpleCraft a continuar melhorando o Nuvia.';

  @override
  String get proAdFree => 'Sempre sem anúncios';

  @override
  String get proAdFreeBody => 'Aproveite suas lembranças sem interrupções.';

  @override
  String get proPersonalization => 'Personalização exclusiva';

  @override
  String get proPersonalizationBody =>
      'Ícones e cores de destaque especiais para apoiadores.';

  @override
  String get proRecognition => 'Selo de apoiador Pro';

  @override
  String get proRecognitionBody => 'Um pequeno gesto de agradecimento.';

  @override
  String get proSupport => 'Apoiar o Nuvia';

  @override
  String get proUnavailable => 'As compras ainda não estão disponíveis.';

  @override
  String get proPurchaseInfo => 'Compra única · Sem assinatura';

  @override
  String get proRestore => 'Restaurar compras';

  @override
  String get proChecking => 'Verificando a compra…';

  @override
  String get proCheckout => 'Abrindo o Google Play…';

  @override
  String get proPending =>
      'Pagamento pendente. Os benefícios serão liberados após o pagamento.';

  @override
  String get proRestoring => 'Restaurando compras…';

  @override
  String get proRestored => 'Compra restaurada.';

  @override
  String get proNoPurchase => 'Nenhuma compra do Nuvia Pro encontrada.';

  @override
  String get proCanceled => 'Compra cancelada.';

  @override
  String get proFailed =>
      'O faturamento do Google Play está indisponível. Tente novamente mais tarde.';

  @override
  String get proFinalizing => 'Finalizando a compra…';

  @override
  String get proUnconfirmed =>
      'O Google Play não conseguiu confirmar a compra.';

  @override
  String get proThanks => 'Obrigado pelo seu apoio.';

  @override
  String get proThanksBody =>
      'Você nos ajuda a continuar criando aplicativos bonitos, privados e feitos com cuidado.';

  @override
  String get proSignoff => 'Com gratidão, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Champanhe';

  @override
  String get proRewardBronze => 'Bronze';

  @override
  String get proRewardRose => 'Champanhe rosé';

  @override
  String get similarPhotos => 'Fotos semelhantes';

  @override
  String get similarReview =>
      'Confira cada foto. As imagens podem ter diferenças.';

  @override
  String get noSimilarPhotos => 'Nenhuma foto semelhante encontrada';

  @override
  String get filterLandscape => 'Paisagem';

  @override
  String get filterPortrait => 'Retrato';

  @override
  String get filterWidth => 'Largura';

  @override
  String get filterHeight => 'Altura';

  @override
  String get referencePhoto => 'Manter para comparação';
}

/// The translations for Portuguese, as used in Brazil (`pt_BR`).
class AppLocalizationsPtBr extends AppLocalizationsPt {
  AppLocalizationsPtBr() : super('pt_BR');

  @override
  String get createDeviceAlbum => 'Criar álbum';

  @override
  String get renameDeviceAlbum => 'Renomear álbum';

  @override
  String get deviceAlbumName => 'Nome do álbum';

  @override
  String get albumCreateLocation =>
      'Escolha uma pasta superior em DCIM, Pictures ou Movies.';

  @override
  String get albumRenameLocation => 'Escolha a pasta que contém este álbum.';

  @override
  String get deviceAlbumCreated => 'Álbum criado.';

  @override
  String get deviceAlbumRenamed => 'Álbum renomeado.';

  @override
  String get deviceAlbumConflict => 'Esse nome já existe.';

  @override
  String get deviceAlbumFailed =>
      'Verifique o nome, a pasta e o acesso ao armazenamento.';

  @override
  String get moveToDeviceAlbum => 'Mover para álbum';

  @override
  String get copyToDeviceAlbum => 'Copiar para álbum';

  @override
  String get searchDeviceAlbums => 'Buscar álbuns';

  @override
  String albumTransferProgress(int current, int total) {
    return 'Processando $current de $total';
  }

  @override
  String albumTransferResult(
    int done,
    int skipped,
    int failed,
    int remaining,
    int unknown,
  ) {
    return 'Concluídos $done · Ignorados $skipped · Falhas $failed · Não processados $remaining · Sem confirmação $unknown';
  }

  @override
  String get language => 'Idioma';

  @override
  String get systemDefault => 'Padrão do sistema';

  @override
  String get appDisplayLanguage => 'Idioma do app';

  @override
  String get searchLanguages => 'Pesquisar idiomas';

  @override
  String get noMatchingLanguages => 'Nenhum idioma encontrado';

  @override
  String get settings => 'Configurações';

  @override
  String get videoPlayback => 'Reprodução de vídeo';

  @override
  String get privacySecurity => 'Privacidade e segurança';

  @override
  String get privateVault => 'Cofre privado';

  @override
  String get privateVaultSettings => 'Credencial, biometria e proteção de tela';

  @override
  String get appLock => 'Bloqueio do app';

  @override
  String get appLockSettings =>
      'Desbloqueio, bloqueio automático e aplicativos recentes';

  @override
  String get storageBackup => 'Armazenamento e backup';

  @override
  String get recycleBin => 'Lixeira';

  @override
  String get reviewTrashedMedia => 'Reveja e restaure a mídia destruída';

  @override
  String get duplicateFinder => 'Achador duplicado';

  @override
  String get compareExactFiles =>
      'Compare os arquivos para correspondência exata';

  @override
  String get encryptedBackup => 'Backup e restauração do cofre privado';

  @override
  String get backupVaultMedia =>
      'Faça backup seguro das suas fotos e dos seus vídeos privados.';

  @override
  String get galleryBackupRestore => 'Backup e restauração da galeria';

  @override
  String get backupGalleryMedia =>
      'Faça backup da galeria, dos favoritos e das configurações compatíveis.';

  @override
  String get preferences => 'Preferências';

  @override
  String get performanceDiagnostics => 'Diagnósticos de desempenho';

  @override
  String get resetPreferences => 'Reiniciar preferências';

  @override
  String get restoreAppearanceDefaults =>
      'Restaurar aparência e padrões de galeria';

  @override
  String get photos => 'Fotos';

  @override
  String get albums => 'Álbuns';

  @override
  String get favorites => 'Favoritos';

  @override
  String get mediaManagementAccess => 'Acesso de gerenciamento de mídia';

  @override
  String get mediaManagementDescription =>
      'Permita que o Nuvia gerencie fotos e vídeos sem confirmações repetidas do sistema. O Nuvia ainda pedirá confirmação antes de excluir sua mídia.';

  @override
  String get accessAllowed => 'Permitido';

  @override
  String get accessNotAllowed => 'Não é permitido';

  @override
  String get unavailable => 'Indisponível';

  @override
  String get accessRequiresAndroid12 => 'Requer Android 12';

  @override
  String get mediaManagementUnavailable =>
      'Android configurações de gerenciamento de mídia não estão disponíveis.';

  @override
  String get movingToBin => 'Mudando para o lixo...';

  @override
  String get deleting => 'Apagando...';

  @override
  String get restoring => 'Restaurando...';

  @override
  String get movedToBin => 'Movido para a lixeira.';

  @override
  String get permanentlyDeleted => 'Excluído permanentemente.';

  @override
  String get restored => 'Restaurado.';

  @override
  String get noChangesMade => 'Nenhuma mudança feita.';

  @override
  String get trashFailed =>
      'Não foi possível mover os itens selecionados para o bin.';

  @override
  String get deleteFailed => 'Não foi possível apagar os itens selecionados.';

  @override
  String get restoreFailed =>
      'Não foi possível restaurar os itens selecionados.';

  @override
  String get confirmEmptyBin => 'Lixeira vazia?';

  @override
  String get confirmDeletePermanently => 'Excluir permanentemente?';

  @override
  String get confirmMoveToBin => 'Mover para a lixeira?';

  @override
  String get deletePermanently => 'Excluir permanentemente';

  @override
  String get moveToBin => 'Mover para a lixeira';

  @override
  String get restore => 'Restaurar';

  @override
  String get cancel => 'Cancelar';

  @override
  String emptyBinDescription(int limit) {
    final intl.NumberFormat limitNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String limitString = limitNumberFormat.format(limit);

    return 'Exclua permanentemente as mídias acessíveis na lixeira, até $limitString itens por confirmação. Não será possível restaurá-las.';
  }

  @override
  String deleteMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Estes itens serão excluídos permanentemente e não poderão ser restaurados da lixeira.',
      many:
          'Estes itens serão excluídos permanentemente e não poderão ser restaurados da lixeira.',
      one:
          'Este item será excluído permanentemente e não poderá ser restaurado da lixeira.',
    );
    return '$_temp0';
  }

  @override
  String trashMediaDescription(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other:
          'Você pode restaurar estes itens da lixeira antes que eles expirem.',
      many:
          'Você pode restaurar estes itens da lixeira antes que eles expirem.',
      one: 'Você pode restaurar este item da lixeira antes que ele expire.',
    );
    return '$_temp0';
  }

  @override
  String expiresOn(String date) {
    return 'Expira $date';
  }

  @override
  String selectionCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString selecionados';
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
      other: '$countString itens',
      many: '$countString itens',
      one: '$countString item',
    );
    return '$_temp0';
  }

  @override
  String get accentColor => 'Cor de destaque';

  @override
  String get customColor => 'Cor personalizada';

  @override
  String get general => 'Geral';

  @override
  String get interfaceFont => 'Fonte da interface';

  @override
  String get interfaceScale => 'Escala da interface';

  @override
  String get adjustTheSizeOfInterfaceElements =>
      'Ajuste o tamanho dos elementos de interface.';

  @override
  String get navigationBar => 'Barra de navegação';

  @override
  String get glassSizeAndPosition => 'Vidro, tamanho e posição';

  @override
  String get theme => 'Tema';

  @override
  String get galleryAppearance => 'Aparência na galeria';

  @override
  String get animations => 'Animações';

  @override
  String get interfaceMotion => 'Movimento de interface';

  @override
  String get hapticFeedback => 'Resposta tátil';

  @override
  String get feelSubtleVibrationsDuringInteractions =>
      'Sinta vibrações sutis durante as interações.';

  @override
  String get gallery => 'Galeria';

  @override
  String get photoGrid => 'Grade de fotos';

  @override
  String get columnsPerRow => 'Colunas por linha';

  @override
  String get albumGrid => 'Grade do álbum';

  @override
  String get albumCoverSize => 'Tamanho da capa do álbum';

  @override
  String get defaultTab => 'Página padrão';

  @override
  String get opensOnLaunch => 'Abre no lançamento';

  @override
  String get defaultSorting => 'Ordenação padrão';

  @override
  String get timelineGrouping => 'Grupo de linha do tempo';

  @override
  String get galleryLabels => 'Rótulos da galeria';

  @override
  String get filenamesBadgesAndDateHeadings =>
      'Nomes de arquivos, crachás e cabeçalhos de datas';

  @override
  String get moveToRecycleBin => 'Mover para a lixeira';

  @override
  String get searchPhotos => 'Pesquisar fotos';

  @override
  String get closeSearch => 'Fechem a busca';

  @override
  String get clearSearch => 'Limpar a busca';

  @override
  String get galleryOptions => 'Opções da galeria';

  @override
  String get closeGalleryOptions => 'Feche as opções da galeria';

  @override
  String get sortBy => 'Ordenar por';

  @override
  String get sortDetails => 'Ordenar detalhes';

  @override
  String get groupBy => 'Agrupar por';

  @override
  String get gridColumns => 'Colunas da grade';

  @override
  String get selectAll => 'Selecione todos';

  @override
  String removeMedia(String items) {
    return 'Remova $items';
  }

  @override
  String selectedItemCount(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString itens selecionados',
      many: '$countString itens selecionados',
      one: '$countString item selecionado',
    );
    return '$_temp0';
  }

  @override
  String sizeWithUnit(String amount, String unit) {
    return '$amount $unit';
  }

  @override
  String storageAvailable(String size) {
    return '$size disponível';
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
    return 'Outros usados $size';
  }

  @override
  String storageUsage(String used, String total, String available) {
    return '$used de $total em uso · $available disponíveis';
  }

  @override
  String cacheCleared(String size) {
    return 'Cache limpo. $size liberado no disco.';
  }

  @override
  String cacheBreakdown(String disk, String memory) {
    return '$disk no disco $memory na memória';
  }

  @override
  String verifiedCopiesSize(String size) {
    return '$size em cópias verificadas';
  }

  @override
  String duplicateGroupSize(int count, String size) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$countString arquivos · $size cada',
      many: '$countString arquivos · $size cada',
      one: '$countString arquivo · $size',
    );
    return '$_temp0';
  }

  @override
  String get couldNotSaveThisPreference =>
      'Não foi possível salvar essa preferência.';

  @override
  String get playbackSpeed => 'Velocidade de reprodução';

  @override
  String get removeLocationOnShare => 'Remova a localização na partilha';

  @override
  String get videoDefaults => 'Predefinições de vídeo';

  @override
  String get unavailableTapToTryAgain =>
      'Indisponível.  Toque para tentar de novo.';

  @override
  String get loading => 'Carregando...';

  @override
  String get sharesJPEGCopiesWithMetadataRemovedOtherFormatsAreBlocked =>
      'Compartilha JPEG cópias com metadados removidos.  Outros formatos estão bloqueados.';

  @override
  String get autoplayVideos => 'Reproduzir vídeos automaticamente';

  @override
  String get playWhenOpenedInThePublicGallery =>
      'Tocar quando aberto na galeria pública';

  @override
  String get startMuted => 'Começar em silêncio';

  @override
  String get openVideosWithSoundOff => 'Abra vídeos com som desligado';

  @override
  String get rememberPosition => 'Lembre-se da posição';

  @override
  String get resumeRecentPublicVideosWhereYouLeftOff =>
      'Retomar vídeos recentes de onde você parou';

  @override
  String get cropToFill => 'Recorte para preencher';

  @override
  String get fillTheScreenInsteadOfFittingTheEntireFrame =>
      'Encha a tela em vez de encaixar o quadro inteiro';

  @override
  String get repeatVideos => 'Repita os vídeos';

  @override
  String get replayTheCurrentVideoWhenItEnds =>
      'Reproduza o vídeo atual quando terminar';

  @override
  String feedbackInstructions(String address) {
    return 'Abra seu aplicativo de e-mail e escreva para $address.';
  }

  @override
  String aboutVersion(String version, String build) {
    return 'Versão $version · Construir $build';
  }

  @override
  String get sendFeedback => 'Enviar feedback';

  @override
  String get emailIsUnavailableOnThisDevice =>
      'O e-mail não está disponível neste dispositivo.';

  @override
  String get close => 'Fechar';

  @override
  String get madeWithBySimpleCraft => 'Feito com ❤️ pela SimpleCraft.';

  @override
  String get aboutNuvia => 'Sobre o Nuvia';

  @override
  String get nuviaLogo => 'Logotipo do Nuvia';

  @override
  String get openSourceLicenses => 'Licenças de código aberto';

  @override
  String get cancelOperation => 'Cancelar operação';

  @override
  String get clearSelection => 'Limpar a seleção';

  @override
  String get shareSelected => 'Compartilhar selecionado';

  @override
  String get removeSelectedMedia => 'Remover a mídia selecionada';

  @override
  String get organizeSelection => 'Organize a seleção';

  @override
  String get selectionActions => 'Ações de seleção';

  @override
  String get loadingGallery => 'Carregando galeria';

  @override
  String get loadingYourGallery => 'Carregando sua galeria';

  @override
  String get galleryIsUnavailable => 'A galeria não está disponível';

  @override
  String get tryCheckingMediaAccessAgain =>
      'Tente checar o acesso à mídia de novo.';

  @override
  String get retry => 'Tente de novo';

  @override
  String get allowAccessToYourMedia => 'Permita o acesso à sua mídia';

  @override
  String get nuviaShowsThePhotosAndVideosYouAllow =>
      'Nuvia mostra as fotos e vídeos que você permite neste dispositivo.';

  @override
  String get openSettings => 'Abrir configurações';

  @override
  String get allowAccess => 'Permitir o acesso';

  @override
  String get limitedLibraryAccess => 'Acesso limitado à biblioteca';

  @override
  String get manageAccess => 'Gerencie o acesso';

  @override
  String get finishOrCancelTheCurrentAndroidAction =>
      'Termine ou cancele a ação Android.';

  @override
  String get couldNotCancelThisAction => 'Não pude cancelar esta ação.';

  @override
  String get chooseAnEndpointWithinTheCurrentScrollWindow =>
      'Escolha um ponto final na janela de rolagem atual.';

  @override
  String get noAccessibleItemsMatchThisSelection =>
      'Nenhum item acessível corresponde a esta seleção.';

  @override
  String get couldNotFinishSelectingMediaTryAgain =>
      'Não consegui terminar de selecionar a mídia.  Tente de novo.';

  @override
  String get mediaManagementIsUnavailable =>
      'A gestão da mídia não está disponível.';

  @override
  String get restoreTheseItemsBeforeTheyExpire =>
      'Restaure esses itens antes de expirarem.';

  @override
  String get requiresAndroid11OrLater => 'Requer Android 11 ou mais tarde.';

  @override
  String get recoveryIsUnavailableAfterPermanentDeletion =>
      'Não é possível recuperar mídia excluída permanentemente.';

  @override
  String get sharing => 'Compartilhando...';

  @override
  String get noChangesMade2 => 'Nenhuma mudança feita';

  @override
  String get nothingSharedOnlySupportedJPEGPhotosCanBe =>
      'Nada compartilhado.  Apenas JPEG fotos suportadas podem ser compartilhadas sem localização.  Verifique o acesso e espaço disponível';

  @override
  String get noMediaWasChanged => 'Nenhuma mídia foi mudada.';

  @override
  String get couldnTShareTheSelectedItems =>
      'Não pude compartilhar os itens selecionados.';

  @override
  String get chooseUpTo2000ItemsAtA => 'Escolha até 2.000 itens de cada vez.';

  @override
  String get favoritesAreUpToDate => 'Os favoritos estão atualizados.';

  @override
  String get couldNotUpdateFavorites =>
      'Não foi possível atualizar os Favoritos.';

  @override
  String get copyToPrivateVault => 'Copiar para o cofre privado';

  @override
  String get createVerifiedEncryptedCopiesOriginalsStayInYour =>
      'Crie cópias criptografadas verificadas.  Os originais ficam na sua galeria.';

  @override
  String get moveToPrivateVault => 'Mover para o cofre privado';

  @override
  String get verifyEncryptedCopiesThenRemoveOriginalsFromThe =>
      'Verifique cópias criptografadas, então remova originais da galeria com o consentimento de Android.';

  @override
  String get addToFavorites => 'Adicionar aos Favoritos';

  @override
  String get removeFromFavorites => 'Remova dos Favoritos';

  @override
  String get selectAllMatchingItems =>
      'Selecione todos os itens correspondentes';

  @override
  String get selectRangeInThisWindow => 'Selecione o intervalo nesta janela';

  @override
  String get androidAccessToTheOriginalWasDeniedOriginals =>
      'Android acesso ao original foi negado.  Os originais foram mantidos.';

  @override
  String get privateVaultCouldNotOpenTryAgain =>
      'O soldado Vault não podia abrir.  Tente de novo.';

  @override
  String get selecting => 'Selecionando...';

  @override
  String get tapTheLastItemInTheRange => 'Toque no último item do intervalo';

  @override
  String get thatMonthIsOutsideTheLoadedTimeline =>
      'Esse mês está fora da linha do tempo.';

  @override
  String get thisItemIsNoLongerAvailable =>
      'Este item não está mais disponível.';

  @override
  String get couldNotLoadMedia => 'Não foi possível carregar a mídia';

  @override
  String get tryAgainToRefreshYourLibrary =>
      'Tente novamente refrescar sua biblioteca.';

  @override
  String get noFavoritesYet => 'Sem favoritos ainda';

  @override
  String get tapTheHeartInTheMediaViewerTo =>
      'Bata no coração do espectador para adicionar um favorito.';

  @override
  String get noMatchingMedia => 'Nenhuma mídia encontrada';

  @override
  String get tryADifferentSearchOrChangeYourFilters =>
      'Tente uma busca diferente ou mude seus filtros.';

  @override
  String get noPhotosOrVideosYet => 'Sem fotos ou vídeos ainda';

  @override
  String get mediaYouCanAccessWillAppearHereAutomatically =>
      'A mídia que você pode acessar aparecerá aqui automaticamente.';

  @override
  String get selectDateGroup => 'Selecione o grupo de datas';

  @override
  String get retryLoadingMedia => 'Tente novamente carregar a mídia';

  @override
  String get video => 'Vídeo';

  @override
  String get photo => 'Foto';

  @override
  String get fastScroll => 'Pergaminho rápido';

  @override
  String get jumpToDate => 'Pule até a data';

  @override
  String get jumpToLoadedDates => 'Pular para datas carregadas';

  @override
  String get dateTakenNewestFirst => 'Data tomada · Novas primeiro';

  @override
  String get dateTakenOldestFirst => 'Data tirada: o mais velho primeiro';

  @override
  String get dateAddedNewestFirst => 'Data adicionada · Novas primeiro';

  @override
  String get dateAddedOldestFirst => 'Data adicionada. A mais velha primeiro';

  @override
  String get filenameAToZ => 'Nome do arquivo · A a Z';

  @override
  String get filenameZToA => 'Nome do arquivo · Z para A';

  @override
  String get fileSizeLargestFirst => 'Tamanho de arquivo: o maior primeiro';

  @override
  String get fileSizeSmallestFirst => 'Tamanho de arquivo: o menor primeiro';

  @override
  String get none => 'Nenhum';

  @override
  String get day => 'Dia';

  @override
  String get month => 'Mês';

  @override
  String get year => 'Ano';

  @override
  String get unknownDate => 'Data desconhecida';

  @override
  String get today => 'Hoje';

  @override
  String get yesterday => 'Ontem';

  @override
  String get allMedia => 'Todas as mídias';

  @override
  String get videos => 'Vídeos';

  @override
  String get gifs => 'GIFs';

  @override
  String get webp => 'WebP';

  @override
  String get couldNotPrepareTheNextLaunchMeasurement =>
      'Não foi possível preparar a próxima medição de lançamento.';

  @override
  String get aProfileTestingBuildIsRequired =>
      'É necessária uma versão de teste em modo de perfil.';

  @override
  String get androidMeasurementsAreUnavailable =>
      'Android medições não estão disponíveis.';

  @override
  String get measuringReturnToTheGalleryToCaptureA =>
      'Medindo.  Volte para a galeria para capturar uma sessão de rolagem.';

  @override
  String get startASessionBrowseTheGalleryThenReturn =>
      'Comece uma sessão, navegue na galeria, e volte aqui para parar e copiar o relatório.';

  @override
  String get reportsContainTimingMemoryAndRequestCounts =>
      'Relatórios contêm timing, memória e requisição conta.';

  @override
  String get stop => 'Pare';

  @override
  String get start => 'Comece';

  @override
  String get reset => 'Reiniciar';

  @override
  String get done => 'Concluir';

  @override
  String get performanceReportCopied => 'Relatório de desempenho copiado';

  @override
  String get copyReport => 'Copiando relatório';

  @override
  String get nextLaunchArmed => 'Próximo lançamento armado';

  @override
  String get recordNextLaunch => 'Grave o próximo lançamento';

  @override
  String get waitForNextLaunchArmedForACold =>
      'Para um lançamento frio, abra Android Configurações → Apps → Nuvia → Force stop, então reabra Nuvia do ícone do lançador.  Mantenha os dados do aplicativo.';

  @override
  String get launchReportCopied => 'Relatório de lançamento copiado';

  @override
  String get copyLaunchReport => 'Copiando relatório de lançamento';

  @override
  String get frameBudgetEstimatesAndAndroidWindowDeadlinesAre =>
      'Estimativas do orçamento e prazos da janela Android estão separados da atualização da exibição e apresentou FPS.';

  @override
  String get yourGallery => 'Sua galeria';

  @override
  String get recentPhotos => 'Fotos recentes';

  @override
  String get tuesday18August => 'Terça-feira, 18 de agosto';

  @override
  String get followSystem => 'Siga o sistema';

  @override
  String get light => 'Luz';

  @override
  String get dark => 'Escuro';

  @override
  String get amoledBlack => 'AMOLED preto';

  @override
  String get fullAnimations => 'Animações completas';

  @override
  String get reducedMotion => 'Movimento reduzido';

  @override
  String get minimalAnimations => 'Animações mínimas';

  @override
  String get lastUsedTab => 'Última aba usada';

  @override
  String get obsidian => 'Obsidiano';

  @override
  String get azure => 'Azul-celeste';

  @override
  String get orchid => 'Orquídea';

  @override
  String get copper => 'Cobre';

  @override
  String get rose => 'Rosa';

  @override
  String get wallpaper => 'Papel de parede';

  @override
  String get selected => 'Seleccionado';

  @override
  String get wallpaperAccent => 'Acento de papel de parede';

  @override
  String get apply => 'Aplique';

  @override
  String get hexColor => 'Cor do Hex';

  @override
  String get sixDigitsFrom09AndAF => 'Seis dígitos, de 0-9 e A-F';

  @override
  String get comfortable => 'Confortável';

  @override
  String get compact => 'Compacto';

  @override
  String get groupPhotosByDate => 'Agrupe fotos por data';

  @override
  String get appliesWhenSortedByDate => 'Aplica-se quando ordenado por data';

  @override
  String get filenames => 'Nomes de arquivos';

  @override
  String get videoDuration => 'Duração do vídeo';

  @override
  String get animatedMediaBadges => 'Emblemas animados da mídia';

  @override
  String get dateHeadings => 'Títulos de data';

  @override
  String get resetGalleryPreferences => 'Reiniciar preferências da galeria?';

  @override
  String get restoreDefaultAppearanceLanguageStartupAndGalleryDisplay =>
      'Restaurar as configurações padrão de aparência, linguagem, inicialização e exibição de galeria.  Sua mídia, favoritos, cofre, backups e configurações de segurança são mantidos.';

  @override
  String get preferencesCouldNotBeReset =>
      'Preferências não puderam ser reiniciadas.';

  @override
  String get preferenceStorageIsUnavailable =>
      'O armazenamento de preferências está indisponível.';

  @override
  String get all => 'Todos';

  @override
  String get favoritesOnly => 'Apenas favoritos';

  @override
  String get dateRange => 'Data de intervalo';

  @override
  String get clearDateRange => 'Alcance de data livre';

  @override
  String get folder => 'Pasta';

  @override
  String get folderSelected => 'Pasta selecionada';

  @override
  String get clearFolder => 'Limpar a pasta';

  @override
  String get chooseFolder => 'Escolha a pasta';

  @override
  String get retryLoadingFolders => 'Tente novamente carregar pastas';

  @override
  String get noAccessibleFolders => 'Sem pastas acessíveis';

  @override
  String get private => 'Soldado';

  @override
  String get couldNotLoadAlbums => 'Não foi possível carregar álbuns';

  @override
  String get tryAgainToRefreshYourAlbums =>
      'Tente novamente atualizar seus álbuns.';

  @override
  String get noAlbumsYet => 'Sem álbuns ainda';

  @override
  String get deviceAlbumsWillAppearHereAutomatically =>
      'Os álbuns de dispositivos aparecerão aqui automaticamente.';

  @override
  String get deviceAlbums => 'Álbuns de dispositivos';

  @override
  String get about => 'Sobre';

  @override
  String get writeToSimpleCraft => 'Escreva para SimpleCraft';

  @override
  String get privacyPolicy => 'Política de privacidade';

  @override
  String get privacyPolicyLaunchFailed =>
      'Não foi possível abrir a política de privacidade. Tente abrir o endereço em um navegador.';

  @override
  String get versionAndLicenses => 'Versão e licenças';

  @override
  String get tinted => 'Tintado';

  @override
  String get frostedGlass => 'Vidro gelado';

  @override
  String get soft => 'Suave';

  @override
  String get balanced => 'Equilibrado';

  @override
  String get strong => 'Forte';

  @override
  String get auto => 'carro';

  @override
  String get disableBottomBarAutoHide =>
      'Desabilitar barra inferior auto esconde';

  @override
  String get keepTheNavigationBarVisibleWhileScrolling =>
      'Mantenha a barra de navegação visível enquanto rola.';

  @override
  String get glass => 'Vidro';

  @override
  String get glassStyle => 'Estilo de vidro';

  @override
  String get glassStrength => 'Força de vidro';

  @override
  String get glassColor => 'Cor do vidro';

  @override
  String get glassBlur => 'Borrão de vidro';

  @override
  String get glassOpacity => 'Opacidade de vidro';

  @override
  String get shapeAndPosition => 'Forma e posição';

  @override
  String get roundEnds => 'Fim redondo';

  @override
  String get glassHeight => 'Altura do vidro';

  @override
  String get glassWidth => 'Largura de vidro';

  @override
  String get barPosition => 'Posição da barra';

  @override
  String get resetToDefaults => 'Reiniciar como padrão';

  @override
  String get iconChoicesUnavailable => 'Escolhas de ícones indisponível';

  @override
  String get nuviaIcon => 'Ícone do Nuvia';

  @override
  String get iconChangeFailed => 'Mudança de ícone falhou';

  @override
  String get yourLauncherMayTakeAMomentToUpdate =>
      'Seu lançador pode levar um momento para atualizar.';

  @override
  String get couldnTChangeTheLauncherIconTryAgain =>
      'Não pude mudar o ícone do lançador.  Tente de novo.';

  @override
  String get appIconOnYourHomeScreen =>
      'Ícone do aplicativo em sua tela inicial';

  @override
  String get searchFilesAndFolders => 'Procure arquivos e pastas';

  @override
  String get newest => 'Mais novo';

  @override
  String get oldest => 'Mais velho';

  @override
  String get name => 'Nome';

  @override
  String get size => 'Tamanho';

  @override
  String get availableWhenSortingByDate => 'Disponível por data.';

  @override
  String get deviceStorage => 'Armazenamento do dispositivo';

  @override
  String get retryStorageOverview => 'Retentar visão geral do armazenamento';

  @override
  String get readingInternalStorage => 'Lendo o armazenamento interno...';

  @override
  String get freeUpSpace => 'Liberte o espaço';

  @override
  String get storageIsUnavailableCheckMediaAccessAndTry =>
      'O armazenamento não está disponível.  Verifique o acesso à mídia e tente novamente.';

  @override
  String get compareOriginalFiles => 'Comparar arquivos originais?';

  @override
  String get nuviaReadsOriginalBytesIncludingEmbeddedLocationWhen =>
      'Nuvia lê bytes originais, incluindo localização incorporada quando presente, para verificar as correspondências exatas.  Tudo fica neste dispositivo.';

  @override
  String get scanFiles => 'Analisar arquivos';

  @override
  String get originalFileAccessIsRequiredForAnExact =>
      'O acesso ao arquivo original é necessário para uma comparação exata.';

  @override
  String get scanCancelled => 'A varredura foi cancelada.';

  @override
  String get couldNotCompareTheseFilesCheckMediaAccess =>
      'Não foi possível comparar esses arquivos.  Verifique o acesso à mídia e tente novamente.';

  @override
  String get clearRemovableCache => 'Um cache removível claro?';

  @override
  String get clearsExpiredTemporaryFilesAndDecodedThumbnailCache =>
      'Limpa arquivos temporários expirados e decodificado cache de miniaturas.  Mídia, backups, preferências e dados do cofre são mantidos.';

  @override
  String get clearCache => 'Limpar o esconderijo';

  @override
  String get couldNotClearTheCache => 'Não consegui limpar o tesouro.';

  @override
  String get keepOriginal => 'Mantenha original';

  @override
  String get selectUpTo2000ItemsAtA => 'Selecione até 2.000 itens de cada vez.';

  @override
  String get couldNotSelectTheRecycleBinTryAgain =>
      'Não foi possível selecionar a Lixeira.  Tente de novo.';

  @override
  String get thisItemIsUnavailableItMayHaveExpired =>
      'Este item não está disponível.  Pode ter expirado ou mudado.';

  @override
  String get expiryUnavailable => 'Expiração indisponível';

  @override
  String get expiringToday => 'Expirando hoje';

  @override
  String get cancelSelection => 'Cancelar seleção';

  @override
  String get manageRecycleBin => 'Gerenciar Lixeira';

  @override
  String get selectItems => 'Selecione os itens';

  @override
  String get emptyRecycleBin => 'Esvaziar a lixeira';

  @override
  String get recycleBinUnavailable => 'Lixeira indisponível';

  @override
  String get recycleBinRequiresAndroid11 => 'Lixeira requer Android 11';

  @override
  String get nothingToRestore => 'Nada para restaurar';

  @override
  String get photosAndVideosMovedHereCanBeRestored =>
      'Fotos e vídeos movidos aqui podem ser restaurados antes de expirarem.';

  @override
  String get thisDeviceCannotShowAndroidSRecycleBin =>
      'Este dispositivo não pode mostrar a Lixeira Android em Nuvia.';

  @override
  String get showsMediaAndroidMakesAvailableToNuviaAndroid =>
      'Mostra a mídia Android está disponível para Nuvia. Android consegue expirar.';

  @override
  String get loadMore => 'Carregar mais';

  @override
  String get largeFiles => 'Arquivos grandes';

  @override
  String get refresh => 'Atualizar';

  @override
  String get largePhotosAndVideos => 'Grandes fotos e vídeos';

  @override
  String get reviewFilesOf10MiBOrMore => 'Revise arquivos de 10 MiB ou mais';

  @override
  String get compareOriginalFilesOnDemand =>
      'Compare os arquivos originais sob demanda';

  @override
  String get reviewMediaHeldByAndroid =>
      'Revisão da mídia realizada por Android';

  @override
  String get clearApplicationCache => 'Limpar o cache da aplicação';

  @override
  String get checkingRemovableCache => 'Checando o cache removível...';

  @override
  String get exactMatches => 'Combinação exata';

  @override
  String get compareAccessiblePublicPhotosAndVideosOneOriginal =>
      'Compare fotos e vídeos públicos acessíveis. Um original por grupo é sempre mantido.';

  @override
  String get findDuplicates => 'Encontre duplicatas';

  @override
  String get cancelScan => 'Cancele a varredura';

  @override
  String get noExactDuplicatesFound => 'Nenhuma cópia exata encontrada';

  @override
  String get showing256CopiesReviewTheseThenScanAgain =>
      'Mostrando 256 cópias. Reveja estes, e depois escaneie de novo.';

  @override
  String get recycleBinRequiresAndroid11OrLater =>
      'Lixeira requer Android 11 ou mais tarde.';

  @override
  String get reclaimableAfterPermanentRemoval =>
      'Reembolsável após remoção permanente.';

  @override
  String get largestFilesFirst => 'Os arquivos maiores primeiro';

  @override
  String get selectItemsToMoveToTheRecycleBin =>
      'Selecione itens para mover para a Lixeira.';

  @override
  String get noAccessibleFilesHere => 'Não há arquivos acessíveis aqui';

  @override
  String mediaActionLimit(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Esta ação suporta até $countString itens.  Selecione um conjunto menor.';
  }

  @override
  String sharedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Folha aberta para $countString itens';
  }

  @override
  String trashedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString mudou-se para Lixeira';
  }

  @override
  String deletedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString permanentemente deletados';
  }

  @override
  String unavailableItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString não está disponível';
  }

  @override
  String unverifiedItems(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString não puderam ser completados ou verificados';
  }

  @override
  String addedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString adicionados aos favoritos.';
  }

  @override
  String removedFavorites(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$countString removidos dos favoritos.';
  }

  @override
  String favoritesWithSkipped(String result, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$result $countString não está disponível.';
  }

  @override
  String selectionScanProgress(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Selecionando... $countString encontrado';
  }

  @override
  String favoriteMediaLabel(String name) {
    return '$name, favorito';
  }

  @override
  String jumpToYear(String year) {
    return 'Pule para $year';
  }

  @override
  String daysUntilExpiry(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Restam $countString dias',
      many: 'Restam $countString dias',
      one: 'Resta $countString dia',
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

    return '$countString entradas de mídia verificadas';
  }

  @override
  String scanUnreadable(int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return 'Não foi possível ler $countString itens.';
  }

  @override
  String duplicateMatch(int number) {
    final intl.NumberFormat numberNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String numberString = numberNumberFormat.format(number);

    return 'Correspondência $numberString';
  }

  @override
  String launchStatus(String status) {
    return 'Estado de lançamento: $status';
  }

  @override
  String get launchComplete => 'Completo';

  @override
  String get launchRecording => 'Gravando';

  @override
  String get launchIncomplete => 'Incompleto';

  @override
  String get launchInterrupted => 'Interrompeu';

  @override
  String get launchLegacy => 'Relatório anterior';

  @override
  String resetActiveFilters(int count) {
    return 'Reinicie os filtros ($count ativos)';
  }

  @override
  String get internalStorage => 'Armazenamento interno';

  @override
  String folderSourceCount(String volume, int count) {
    final intl.NumberFormat countNumberFormat = intl
        .NumberFormat.decimalPattern(localeName);
    final String countString = countNumberFormat.format(count);

    return '$volume · $countString';
  }

  @override
  String get rateUs => 'Avalie o app';

  @override
  String get playListingUnavailable => 'A página do Nuvia não está disponível.';

  @override
  String get proHeadline => 'Uma galeria melhor, |juntos.|';

  @override
  String get proIntro =>
      'Se o Nuvia faz parte do seu dia a dia, ajude a mantê-lo bonito, rápido e privado.';

  @override
  String get proIndependent => 'Apoie o desenvolvimento independente';

  @override
  String get proIndependentBody =>
      'Ajude a SimpleCraft a continuar melhorando o Nuvia.';

  @override
  String get proAdFree => 'Sempre sem anúncios';

  @override
  String get proAdFreeBody => 'Aproveite suas lembranças sem interrupções.';

  @override
  String get proPersonalization => 'Personalização exclusiva';

  @override
  String get proPersonalizationBody =>
      'Ícones e cores de destaque especiais para apoiadores.';

  @override
  String get proRecognition => 'Selo de apoiador Pro';

  @override
  String get proRecognitionBody => 'Um pequeno gesto de agradecimento.';

  @override
  String get proSupport => 'Apoiar o Nuvia';

  @override
  String get proUnavailable => 'As compras ainda não estão disponíveis.';

  @override
  String get proPurchaseInfo => 'Compra única · Sem assinatura';

  @override
  String get proRestore => 'Restaurar compras';

  @override
  String get proChecking => 'Verificando a compra…';

  @override
  String get proCheckout => 'Abrindo o Google Play…';

  @override
  String get proPending =>
      'Pagamento pendente. Os benefícios serão liberados após o pagamento.';

  @override
  String get proRestoring => 'Restaurando compras…';

  @override
  String get proRestored => 'Compra restaurada.';

  @override
  String get proNoPurchase => 'Nenhuma compra do Nuvia Pro encontrada.';

  @override
  String get proCanceled => 'Compra cancelada.';

  @override
  String get proFailed =>
      'O faturamento do Google Play está indisponível. Tente novamente mais tarde.';

  @override
  String get proFinalizing => 'Finalizando a compra…';

  @override
  String get proUnconfirmed =>
      'O Google Play não conseguiu confirmar a compra.';

  @override
  String get proThanks => 'Obrigado pelo seu apoio.';

  @override
  String get proThanksBody =>
      'Você nos ajuda a continuar criando aplicativos bonitos, privados e feitos com cuidado.';

  @override
  String get proSignoff => 'Com gratidão, SimpleCraft.';

  @override
  String get proRewardChampagne => 'Champanhe';

  @override
  String get proRewardBronze => 'Bronze';

  @override
  String get proRewardRose => 'Champanhe rosé';

  @override
  String get similarPhotos => 'Fotos semelhantes';

  @override
  String get similarReview =>
      'Confira cada foto. As imagens podem ter diferenças.';

  @override
  String get noSimilarPhotos => 'Nenhuma foto semelhante encontrada';

  @override
  String get filterLandscape => 'Paisagem';

  @override
  String get filterPortrait => 'Retrato';

  @override
  String get filterWidth => 'Largura';

  @override
  String get filterHeight => 'Altura';

  @override
  String get referencePhoto => 'Manter para comparação';
}
