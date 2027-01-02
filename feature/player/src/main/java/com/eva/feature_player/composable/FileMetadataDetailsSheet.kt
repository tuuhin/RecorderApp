package com.eva.feature_player.composable

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.feature_player.artwork.events.ArtworkEvents
import com.eva.feature_player.artwork.state.ArtworkUIState
import com.eva.player_shared.state.ContentLoadState
import com.eva.recordings.domain.models.AudioFileModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FileMetadataDetailsSheet(
    contentLoadState: ContentLoadState<AudioFileModel>,
    showBottomSheet: Boolean,
    onSheetDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    tonalElevation: Dp = BottomSheetDefaults.Elevation,
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
    artworkState: ArtworkUIState = ArtworkUIState(),
    isArtworkLocked: Boolean = false,
    onLoadArtwork: () -> Unit = {},
    onArtworkEvent: (ArtworkEvents) -> Unit = {},
    onEditArtwork: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(showBottomSheet) {
        if (showBottomSheet) onLoadArtwork()
    }

    if (!showBottomSheet || contentLoadState !is ContentLoadState.Content) return
    val fileModel = contentLoadState.data

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onSheetDismiss,
        modifier = modifier,
        tonalElevation = tonalElevation,
    ) {
        FileMetaDataSheetContent(
            audio = fileModel,
            onDismiss = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onSheetDismiss() }
            },
            contentPadding = contentPadding,
            artworkState = artworkState,
            isArtworkLocked = isArtworkLocked,
            onArtworkEvent = onArtworkEvent,
            onEditArtwork = onEditArtwork,
        )
    }
}
