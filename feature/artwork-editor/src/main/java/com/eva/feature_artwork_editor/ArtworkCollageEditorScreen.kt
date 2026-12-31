package com.eva.feature_artwork_editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eva.colorpicker.ColorPickerSheet
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_artwork_editor.composables.ArtWorkCanvas
import com.eva.feature_artwork_editor.composables.ArtworkBackgroundSection
import com.eva.feature_artwork_editor.composables.ArtworkLayersSection
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_MAX_PHOTOS
import com.eva.feature_artwork_editor.state.ArtworkCollageConfig
import com.eva.feature_artwork_editor.state.CollageEditorEvent
import com.eva.feature_artwork_editor.state.CollageEditorState
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtworkCollageEditorScreen(
    isApplying: Boolean,
    navigation: @Composable () -> Unit,
    onUpdate: (ArtworkCollageConfig) -> Unit,
) {
    // viewmodel store is bound to the current view so view gone viewmodel gone
    // view-model is only being used to store logic states
    val store = rememberViewModelStoreOwner()
    val viewModel = viewModel<CollageEditorViewModel>(viewModelStoreOwner = store)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentConfig by viewModel.currentConfig.collectAsStateWithLifecycle()

    ColorPickerSheet(
        showSheet = state.showColorPicker && !isApplying,
        initialColor = state.background,
        title = stringResource(R.string.artwork_collage_color_picker_title),
        subtitle = stringResource(R.string.artwork_collage_color_picker_desc),
        onDismissRequest = { viewModel.onEvent(CollageEditorEvent.OnDismissColorPicker) },
        onColorPicked = { color -> viewModel.onEvent(CollageEditorEvent.OnColorPicked(color)) },
    )

    UiEventsHandler(eventsFlow = viewModel::uiEvent)

    val snackBar = LocalSnackBarProvider.current
    val layoutDirection = LocalLayoutDirection.current
    val topAppBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(stringResource(R.string.artwork_collage_title)) },
                navigationIcon = navigation,
                actions = {
                    Button(
                        onClick = { currentConfig?.let { onUpdate(it) } },
                        enabled = !isApplying && currentConfig != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                    ) {
                        Text(
                            text = stringResource(R.string.action_apply),
                            style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
                scrollBehavior = topAppBarScroll,
            )
        },
        snackbarHost = { SnackbarHost(snackBar) },
        modifier = Modifier.nestedScroll(topAppBarScroll.nestedScrollConnection),
    ) { scPadding ->
        ArtworkCollageEditorContent(
            state = state,
            isApplying = isApplying,
            onEvent = viewModel::onEvent,
            contentPadding = PaddingValues(
                top = scPadding.calculateTopPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                bottom = scPadding.calculateBottomPadding() + dimensionResource(UiR.dimen.sc_padding_secondary),
                start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
                end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(UiR.dimen.sc_padding),
            ),
        )
    }
}

@Composable
private fun ArtworkCollageEditorContent(
    state: CollageEditorState,
    isApplying: Boolean,
    onEvent: (CollageEditorEvent) -> Unit,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = ARTWORK_COLLAGE_MAX_PHOTOS),
    ) { uris ->
        onEvent(CollageEditorEvent.OnPhotosPicked(uris.map { it.toString() }))
    }
    val launchPhotoPicker: () -> Unit = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        userScrollEnabled = !isApplying,
    ) {
        item {
            Text(
                text = stringResource(R.string.artwork_collage_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            ArtWorkCanvas(
                photos = state.photos,
                selectedPhotoIndex = state.selectedPhotoIndex,
                backgroundColor = if (state.background == Color.Transparent) MaterialTheme.colorScheme.surfaceContainerLow else state.background,
                onSelectPhoto = { onEvent(CollageEditorEvent.OnSelectPhoto(it)) },
                onTransformPhoto = { index, photo ->
                    onEvent(CollageEditorEvent.OnTransformPhoto(index, photo))
                },
                onAddPhoto = launchPhotoPicker,
                enabled = !isApplying,
                contentPadding = PaddingValues(horizontal = dimensionResource(UiR.dimen.card_padding)),
            )
        }

        item {
            ArtworkLayersSection(
                photos = state.photos,
                selectedPhotoIndex = state.selectedPhotoIndex,
                isApplying = isApplying,
                onAddPhoto = launchPhotoPicker,
                onSelectPhoto = { onEvent(CollageEditorEvent.OnSelectPhoto(it)) },
                onMoveLayer = { fromIndex, toIndex ->
                    onEvent(CollageEditorEvent.OnMoveLayer(fromIndex, toIndex))
                },
                onRemoveLayer = { onEvent(CollageEditorEvent.OnRemoveLayer(it)) },
            )
        }
        item {
            ArtworkBackgroundSection(
                selectedBackground = state.background,
                isCustomBackground = state.isCustomBackground,
                enabled = !isApplying,
                onSelectBackground = { onEvent(CollageEditorEvent.OnSelectBackground(it)) },
                onSelectCustomColor = { onEvent(CollageEditorEvent.OnOpenColorPicker) },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ArtworkCollageEditorPreview() = RecorderAppTheme {
    Surface {
        ArtworkCollageEditorContent(
            state = CollageEditorState(),
            isApplying = false,
            onEvent = {},
            contentPadding = PaddingValues(20.dp),
        )
    }
}
