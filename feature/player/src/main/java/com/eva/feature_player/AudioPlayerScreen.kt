package com.eva.feature_player

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eva.bookmarks.domain.AudioBookmarkModel
import com.eva.feature_player.bookmarks.state.BookMarkEvents
import com.eva.feature_player.bookmarks.state.CreateBookmarkState
import com.eva.feature_player.bookmarks.utils.BookmarksPreviewFakes
import com.eva.feature_player.composable.AudioPlayerScreenContent
import com.eva.feature_player.composable.AudioPlayerScreenTopBar
import com.eva.feature_player.composable.FileMetadataDetailsSheet
import com.eva.feature_player.speech_enhancer.composables.SpeechEnhancementSheet
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerEvents
import com.eva.feature_player.speech_enhancer.state.SpeechEnhancerUIState
import com.eva.feature_player.state.PlayerEvents
import com.eva.player.domain.model.PlayerMetaData
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.UserAudioAction
import com.eva.player_shared.composables.AudioFileNotFoundBox
import com.eva.player_shared.composables.ContentLoadStatePreviewParams
import com.eva.player_shared.composables.ContentStateAnimatedContainer
import com.eva.player_shared.state.ContentLoadState
import com.eva.player_shared.util.AudioFileModelLoadState
import com.eva.player_shared.util.PlayerGraphData
import com.eva.player_shared.util.PlayerPreviewFakes
import com.eva.ui.R
import com.eva.ui.theme.RecorderAppTheme
import com.eva.ui.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioPlayerScreen(
    loadState: AudioFileModelLoadState,
    waveforms: PlayerGraphData,
    bookMarkState: CreateBookmarkState,
    trackData: () -> PlayerTrackData,
    playerMetaData: PlayerMetaData,
    bookmarks: ImmutableList<AudioBookmarkModel>,
    onPlayerEvents: (PlayerEvents) -> Unit,
    modifier: Modifier = Modifier,
    isControllerReady: Boolean = false,
    isPlayerPlaying: Boolean = true,
    isAppActionsEnabled: Boolean = true,
    onBookmarkEvent: (BookMarkEvents) -> Unit = {},
    onFileEvent: (UserAudioAction) -> Unit = {},
    speechEnhancerState: SpeechEnhancerUIState = SpeechEnhancerUIState(),
    onSpeechEnhancementEvent: (SpeechEnhancerEvents) -> Unit = {},
    onOpenSpeechEnhancerSettings: () -> Unit = {},
    navigation: @Composable () -> Unit = {},
    onNavigateToEdit: () -> Unit = {},
    onNavigateToTranscriptions: () -> Unit = {},
    onRenameItem: (Long) -> Unit = {},
    onNavigateToRecordings: () -> Unit = {},
) {

    val snackBarProvider = LocalSnackBarProvider.current
    val scope = rememberCoroutineScope()

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var showBottomSheet by remember { mutableStateOf(false) }

    val speechSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var showSpeechSheet by remember { mutableStateOf(false) }

    FileMetadataDetailsSheet(
        contentLoadState = loadState,
        sheetState = sheetState,
        showBottomSheet = showBottomSheet,
        onSheetDismiss = {
            scope.launch { sheetState.hide() }
                .invokeOnCompletion { showBottomSheet = false }
        },
    )

    if (loadState is ContentLoadState.Content) {
        SpeechEnhancementSheet(
            fileModel = loadState.data,
            state = speechEnhancerState,
            showBottomSheet = showSpeechSheet,
            sheetState = speechSheetState,
            onSheetDismiss = {
                scope.launch { speechSheetState.hide() }
                    .invokeOnCompletion { showSpeechSheet = false }
            },
            onEvent = onSpeechEnhancementEvent,
            onOpenSettings = onOpenSpeechEnhancerSettings,
        )
    }

    Scaffold(
        topBar = {
            AudioPlayerScreenTopBar(
                loadState = loadState,
                navigation = navigation,
                onEdit = onNavigateToEdit,
                isFavouritesActionEnabled = isAppActionsEnabled,
                onDetailsOptions = {
                    scope.launch { sheetState.show() }
                        .invokeOnCompletion { showBottomSheet = true }
                },
                onSpeechEnhancementOption = {
                    scope.launch { speechSheetState.show() }
                        .invokeOnCompletion { showSpeechSheet = true }
                },
                onShareOption = { onFileEvent(UserAudioAction.ShareCurrentAudioFile) },
                onRenameOption = { model -> onRenameItem(model.id) },
                onTranscriptionsOption = onNavigateToTranscriptions,
                onToggleFavourite = { model ->
                    onFileEvent(UserAudioAction.ToggleIsFavourite(model))
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier,
    ) { scPadding ->
        ContentStateAnimatedContainer(
            loadState = loadState,
            modifier = Modifier
                .padding(scPadding)
                .padding(all = dimensionResource(id = R.dimen.sc_padding))
                .fillMaxSize(),
            onSuccess = { _ ->
                AudioPlayerScreenContent(
                    bookmarks = bookmarks,
                    waveforms = waveforms,
                    trackData = trackData,
                    isBookmarksEnabled = isAppActionsEnabled,
                    playerMetaData = playerMetaData,
                    isControllerReady = isControllerReady,
                    isPlayerPlaying = isPlayerPlaying,
                    bookMarkState = bookMarkState,
                    onPlayerEvents = onPlayerEvents,
                    onBookmarkEvent = onBookmarkEvent,
                    isSpeechEnhancementActive = speechEnhancerState.settings.isEnabled,
                    onSpeechEnhancementClick = {
                        scope.launch { speechSheetState.show() }
                            .invokeOnCompletion { showSpeechSheet = true }
                    },
                )
            },
            onFailed = {
                AudioFileNotFoundBox(
                    onNavigateToList = onNavigateToRecordings,
                    modifier = Modifier.align(Alignment.Center),
                )
            },
        )
    }
}

@PreviewLightDark
@Composable
private fun AudioPlayerScreenPreview(
    @PreviewParameter(ContentLoadStatePreviewParams::class)
    loadState: AudioFileModelLoadState,
) = RecorderAppTheme {
    AudioPlayerScreen(
        loadState = loadState,
        waveforms = { PlayerPreviewFakes.PREVIEW_RECORDER_AMPLITUDES },
        trackData = { PlayerTrackData(total = PlayerPreviewFakes.FAKE_AUDIO_MODEL.duration) },
        playerMetaData = PlayerMetaData(),
        bookMarkState = CreateBookmarkState(),
        isControllerReady = true,
        bookmarks = BookmarksPreviewFakes.FAKE_BOOKMARKS_LIST,
        onPlayerEvents = {},
        navigation = {
            IconButton(onClick = {}) {
                Icon(
                    imageVector = Icons.AutoMirrored.Default.ArrowBack,
                    contentDescription = stringResource(R.string.back_arrow),
                )
            }
        },
    )
}
