package com.eva.feature_transcriptions

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.feature_transcriptions.composable.ExportTranscriptionSheet
import com.eva.feature_transcriptions.composable.SelectTranscriptionModelSheet
import com.eva.feature_transcriptions.composable.TranscriptionGenerationHeader
import com.eva.feature_transcriptions.composable.TranscriptionListContent
import com.eva.feature_transcriptions.composable.TranscriptionScreenTopAppBar
import com.eva.feature_transcriptions.state.TranscriptionContentState
import com.eva.feature_transcriptions.state.TranscriptionGenerationState
import com.eva.feature_transcriptions.state.TranscriptionsEvents
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.ui.R
import com.eva.ui.theme.RecorderAppTheme
import com.eva.ui.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TranscriptionsScreen(
    contentState: TranscriptionContentState,
    modifier: Modifier = Modifier,
    generationState: TranscriptionGenerationState = TranscriptionGenerationState.Idle,
    installedModels: ImmutableList<STTModel> = persistentListOf(),
    selectedModelId: String? = null,
    onEvent: (TranscriptionsEvents) -> Unit = {},
    navigation: @Composable () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val layoutDirection = LocalLayoutDirection.current
    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    var isModelSheetVisible by rememberSaveable { mutableStateOf(false) }
    var isExportSheetVisible by rememberSaveable { mutableStateOf(false) }

    val isContent by remember(contentState) {
        derivedStateOf { contentState is TranscriptionContentState.Content }
    }

    val exportFileName by remember(contentState) {
        computedStateOf { (contentState as? TranscriptionContentState.Content)?.fileModel?.title ?: "" }
    }

    val canExport by remember(contentState) {
        computedStateOf { contentState is TranscriptionContentState.Content }
    }

    val exportSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    SelectTranscriptionModelSheet(
        isVisible = isModelSheetVisible,
        installedModels = installedModels,
        selectedModelId = selectedModelId,
        onConfirm = { modelId ->
            isModelSheetVisible = false
            onEvent(TranscriptionsEvents.OnConfirmGeneration(modelId))
        },
        onDismiss = { isModelSheetVisible = false },
        onOpenSettings = {
            isModelSheetVisible = false
            onOpenSettings()
        },
        contentPadding = PaddingValues(
            start = dimensionResource(R.dimen.sc_padding),
            end = dimensionResource(R.dimen.sc_padding),
            bottom = dimensionResource(R.dimen.sc_padding_secondary),
        ),
    )

    ExportTranscriptionSheet(
        isVisible = isExportSheetVisible,
        isExportEnabled = canExport,
        sheetState = exportSheetState,
        exportFileName = exportFileName,
        onConfirm = { format, fileName -> onEvent(TranscriptionsEvents.OnExportConfirmed(format, fileName)) },
        onDismiss = { isExportSheetVisible = false },
        contentPadding = PaddingValues(
            start = dimensionResource(R.dimen.sc_padding),
            end = dimensionResource(R.dimen.sc_padding),
            bottom = dimensionResource(R.dimen.sc_padding_secondary),
        ),
    )


    Scaffold(
        topBar = {
            TranscriptionScreenTopAppBar(
                onDelete = { onEvent(TranscriptionsEvents.OnDeleteClicked) },
                onRegenerate = { isModelSheetVisible = true },
                onExport = { isExportSheetVisible = true },
                navigation = navigation,
                isActionEnabled = isContent,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { scPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(R.dimen.sc_padding),
                    end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(R.dimen.sc_padding),
                    top = scPadding.calculateTopPadding() + dimensionResource(R.dimen.sc_padding_secondary),
                    bottom = scPadding.calculateBottomPadding() + dimensionResource(R.dimen.sc_padding_secondary),
                ),
        ) {
            TranscriptionGenerationHeader(
                state = generationState,
                onCancelGeneration = { onEvent(TranscriptionsEvents.OnCancelGeneration) },
                onRetryGeneration = {
                    if (selectedModelId == null) isModelSheetVisible = true
                    else onEvent(TranscriptionsEvents.OnRetryGeneration)
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            Crossfade(
                targetState = contentState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { state ->
                when (state) {
                    TranscriptionContentState.Loading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }

                    TranscriptionContentState.NoTranscription -> EmptyTranscriptionListContent(
                        title = stringResource(R.string.transcriptions_no_transcription_title),
                        description = stringResource(R.string.transcriptions_no_transcription_desc),
                        actionText = stringResource(R.string.transcriptions_generate),
                        onAction = { isModelSheetVisible = true },
                        modifier = Modifier.fillMaxSize(),
                    )

                    is TranscriptionContentState.Content -> TranscriptionListContent(
                        transcription = state.transcription,
                        onRegenerate = { isModelSheetVisible = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyTranscriptionListContent(
    title: String,
    description: String,
    actionText: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = MaterialShapes.Sunny.toShape(),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(120.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_list),
                contentDescription = null,
                modifier = Modifier.padding(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(.9f),
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAction,
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
            shapes = ButtonDefaults.shapes(
                pressedShape = ButtonDefaults.pressedShape,
                shape = ButtonDefaults.shape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = actionText,
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
    }
}


class TranscriptionsContentStatePreviewParams : CollectionPreviewParameterProvider<TranscriptionContentState>(
    listOf(
        TranscriptionContentState.NoTranscription,
        TranscriptionContentState.Loading,
        TranscriptionContentState.Content(
            transcription = PreviewFakes.FAKE_TRANSCRIPTION_MODEL,
            fileModel = PreviewFakes.FAKE_AUDIO_FILE_MODEL,
        ),
        TranscriptionContentState.Content(
            transcription = PreviewFakes.FAKE_EMPTY_TRANSCRIPTION_MODEL,
            fileModel = PreviewFakes.FAKE_AUDIO_FILE_MODEL,
        ),
    ),
)

@PreviewLightDark
@Composable
private fun TranscriptionsScreenPreview(
    @PreviewParameter(TranscriptionsContentStatePreviewParams::class)
    state: TranscriptionContentState,
) = RecorderAppTheme {
    TranscriptionsScreen(
        contentState = state,
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = stringResource(R.string.back_arrow),
            )
        },
    )
}
