package com.eva.feature_settings.composables.transcribe

import android.text.format.Formatter
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.transcribe_models.domain.models.STTModelState
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun STTModelDetailsSheet(
    sttModel: SpeechToTextUIModel,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()
    val dismissSheet: () -> Unit = {
        scope.launch { sheetState.hide() }
            .invokeOnCompletion {
                if (!sheetState.isVisible) onDismiss()
            }
    }

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        STTModelDetailsSheetContent(
            sttModel = sttModel,
            onDismiss = dismissSheet,
            onDownload = onDownload,
            onCancelDownload = onCancelDownload,
            onDelete = {
                onDelete()
                dismissSheet()
            },
            contentPadding = contentPadding,
        )
    }
}

@Composable
internal fun STTModelDetailsSheetContent(
    sttModel: SpeechToTextUIModel,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val context = LocalContext.current
    val model = sttModel.model

    val formattedSize = remember(model.archiveSize) { Formatter.formatShortFileSize(context, model.archiveSize) }

    val detailItems = remember(sttModel.model) {
        buildList {
            add(STTModelDetail(title = R.string.stt_model_detail_name, value = model.displayName))
            add(STTModelDetail(title = R.string.stt_model_detail_size, value = formattedSize))
            // add locale
            model.locale.takeIf { it.isNotBlank() }?.let { locale ->
                add(STTModelDetail(title = R.string.stt_model_detail_locale, value = locale))
            }
            // add checksum
            (model.checksum ?: model.archive?.checksum)?.takeIf { it.isNotBlank() }?.let { checksum ->
                add(STTModelDetail(title = R.string.stt_model_detail_checksum, value = checksum))
            }
        }.toPersistentSet()
    }

    var showDeleteConfirmation by remember(model.modelId) { mutableStateOf(false) }
    DeleteSTTModelFilesDialog(
        showDialog = showDeleteConfirmation,
        onDismiss = { showDeleteConfirmation = false },
        onConfirm = {
            showDeleteConfirmation = false
            onDelete()
        },
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SheetTitleBar(
            title = model.displayName,
            subtitle = when {
                sttModel.isDownloading -> stringResource(R.string.stt_model_state_downloading)
                model.state == STTModelState.DOWNLOADED -> stringResource(R.string.stt_model_state_ready)
                model.state == STTModelState.UPDATE_AVAILABLE -> stringResource(R.string.stt_model_state_update_available)
                else -> stringResource(R.string.stt_model_state_downloadable)
            },
            onDismiss = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )

        Crossfade(
            targetState = sttModel.isDownloading,
            label = "STTModelSheetBody",
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            modifier = Modifier
                .heightIn(min = 160.dp)
                .fillMaxWidth(),
        ) { isDownloading ->
            if (isDownloading) {
                STTModelDownloadingSection(
                    progress = sttModel.progress,
                    onCancelDownload = onCancelDownload,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                STTModelDetailsSection(
                    detailItems = detailItems,
                    modelState = model.state,
                    onDownload = onDownload,
                    onDeleteRequest = { showDeleteConfirmation = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private data class STTModelDetail(
    val title: Int,
    val value: String,
)

@Composable
private fun STTModelDetailsSection(
    detailItems: ImmutableSet<STTModelDetail>,
    modelState: STTModelState,
    onDownload: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            detailItems.forEachIndexed { index, item ->
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    shapes = ListItemDefaults.segmentedShapes(index, detailItems.size),
                    supportingContent = { Text(text = item.value) },
                ) {
                    Text(
                        text = stringResource(item.title),
                    )
                }
            }
        }
        Button(
            onClick = {
                if (modelState == STTModelState.DOWNLOADED) onDeleteRequest()
                else onDownload()
            },
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
            shapes = ButtonDefaults.shapes(
                shape = ButtonDefaults.shape,
                pressedShape = ButtonDefaults.pressedShape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (modelState == STTModelState.DOWNLOADED) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primary,
                contentColor = if (modelState == STTModelState.DOWNLOADED) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Crossfade(
                targetState = modelState == STTModelState.DOWNLOADED,
                animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
            ) { isDownloaded ->
                if (isDownloaded)
                    Text(
                        text = stringResource(R.string.stt_model_delete_action),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                else {
                    Text(
                        text = stringResource(
                            if (modelState == STTModelState.UPDATE_AVAILABLE) R.string.stt_model_update_action
                            else R.string.stt_model_download_action,
                        ),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    )
                }
            }
        }


    }
}

@Composable
private fun STTModelDownloadingSection(
    progress: () -> Float,
    onCancelDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(180.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularWavyProgressIndicator(
                progress = progress,
                stroke = with(density) { Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round) },
                trackStroke = with(density) { Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round) },
                gapSize = 6.dp,
                amplitude = { with(density) { 3.dp.toPx() } },
                wavelength = 40.dp,
                waveSpeed = 32.dp,
                modifier = Modifier.matchParentSize(),
            )
            AnimatedNumberCounter(
                number = { (progress() * 100).fastRoundToInt() },
                range = 0..100,
            )
        }
        Button(
            onClick = onCancelDownload,
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
            shapes = ButtonDefaults.shapes(
                shape = ButtonDefaults.shape,
                pressedShape = ButtonDefaults.pressedShape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.stt_model_cancel_download_action),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
    }
}

private class STTModelSheetPreviewParams : CollectionPreviewParameterProvider<SpeechToTextUIModel>(
    listOf(
        SettingsPreviewFakes.STT_MODEL,
        SettingsPreviewFakes.STT_MODEL_DOWNLOADING,
        SettingsPreviewFakes.STT_MODEL_DOWNLOADED,
    ),
)

@PreviewLightDark
@Composable
private fun STTModelDetailsSheetContentPreview(
    @PreviewParameter(STTModelSheetPreviewParams::class)
    sttModel: SpeechToTextUIModel,
) = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        STTModelDetailsSheetContent(
            sttModel = sttModel,
            onDismiss = {},
            onDownload = {},
            onCancelDownload = {},
            onDelete = {},
        )
    }
}
