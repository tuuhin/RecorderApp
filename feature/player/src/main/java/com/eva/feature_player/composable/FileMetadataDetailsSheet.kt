package com.eva.feature_player.composable

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.eva.player_shared.UserAudioAction
import com.eva.player_shared.state.ArtworkUIState
import com.eva.player_shared.state.ContentLoadState
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.ui.composables.AppSheetDefaults
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileMetadataDetailsSheet(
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
    onFileEvent: (UserAudioAction) -> Unit = {},
) {
    val scope = rememberCoroutineScope()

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
                scope.launch { sheetState.hide() }.invokeOnCompletion { onSheetDismiss() }
            },
            contentPadding = contentPadding,
            artworkState = artworkState,
            onFileEvent = onFileEvent,
        )
    }
}
