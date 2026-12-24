package com.eva.feature_transcriptions.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_transcriptions.PreviewFakes
import com.eva.feature_transcriptions.R
import com.eva.transcribe_models.domain.models.STTModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectTranscriptionModelSheet(
    isVisible: Boolean,
    installedModels: ImmutableList<STTModel>,
    selectedModelId: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {

    val scope = rememberCoroutineScope()
    var selectedId by rememberSaveable(selectedModelId) { mutableStateOf(selectedModelId) }

    if (!isVisible) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        SelectTranscriptionModelSheetContent(
            installedModels = installedModels,
            selectedModelId = selectedId,
            onSelectModel = { model -> selectedId = model.modelId },
            onConfirm = { selectedId?.let(onConfirm) },
            onDismiss = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
            },
            onOpenSettings = onOpenSettings,
            contentPadding = contentPadding,
        )
    }
}

@Composable
private fun SelectTranscriptionModelSheetContent(
    installedModels: ImmutableList<STTModel>,
    selectedModelId: String?,
    onSelectModel: (STTModel) -> Unit,
    onConfirm: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetTitleBar(
            title = stringResource(R.string.transcriptions_model_sheet_title),
            subtitle = stringResource(R.string.transcriptions_model_sheet_desc),
            onDismiss = onDismiss,
        )
        LazyColumn(
            modifier = Modifier.wrapContentHeight(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            if (installedModels.isEmpty()) emptyModelsList(onOpenSettings = onOpenSettings)
            else modelsListWithSelector(
                installedModels,
                selectedModelId,
                onSelectModel,
                onConfirmSelection = onConfirm,
            )
        }
    }
}

private fun LazyListScope.emptyModelsList(onOpenSettings: () -> Unit) = item {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.transcriptions_no_models_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Text(
            text = stringResource(R.string.transcriptions_no_models_desc),
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onOpenSettings,
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
            shapes = ButtonDefaults.shapes(
                pressedShape = ButtonDefaults.pressedShape,
                shape = ButtonDefaults.shape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_settings), contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                text = stringResource(R.string.transcriptions_open_settings),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
    }
}

private fun LazyListScope.modelsListWithSelector(
    installedModels: ImmutableList<STTModel>,
    selectedModelId: String? = null,
    onSelectModel: (STTModel) -> Unit,
    onConfirmSelection: () -> Unit,
) {
    itemsIndexed(installedModels, key = { _, model -> model.modelId }) { idx, model ->
        val isSelected = model.modelId == selectedModelId
        ListItem(
            onCheckedChange = { onSelectModel(model) },
            checked = isSelected,
            shapes = ListItemDefaults.segmentedShapes(idx, installedModels.size),
            colors = ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
            leadingContent = { RadioButton(selected = isSelected, onClick = null) },
            supportingContent = {
                Text(text = stringResource(R.string.transcriptions_model_locale, model.locale))
            },
            modifier = Modifier
                .fillMaxWidth()
                .animateItem(),
        ) {
            Text(
                text = model.displayName,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
    item {
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onConfirmSelection,
            enabled = selectedModelId != null,
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
            shapes = ButtonDefaults.shapes(
                pressedShape = ButtonDefaults.pressedShape,
                shape = ButtonDefaults.shape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .animateItem(),
        ) {
            Text(
                text = stringResource(R.string.transcriptions_generate_action),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
    }
}

private class SelectTranscriptionModelPreviewParams : CollectionPreviewParameterProvider<ImmutableList<STTModel>>(
    listOf(
        persistentListOf(),
        PreviewFakes.FAKE_INSTALLED_MODELS,
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun SelectTranscriptionModelSheetPreview(
    @PreviewParameter(SelectTranscriptionModelPreviewParams::class)
    installedModels: ImmutableList<STTModel>,
) = RecorderAppTheme {
    Surface(
        shape = BottomSheetDefaults.ExpandedShape,
        color = BottomSheetDefaults.ContainerColor,
    ) {
        SelectTranscriptionModelSheetContent(
            installedModels = installedModels,
            selectedModelId = installedModels.firstOrNull()?.modelId,
            onSelectModel = {},
            onConfirm = {},
            onOpenSettings = {},
            contentPadding = PaddingValues(12.dp),
        )
    }
}
