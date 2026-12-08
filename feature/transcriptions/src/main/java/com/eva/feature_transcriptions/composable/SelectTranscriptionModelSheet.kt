package com.eva.feature_transcriptions.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.ui.R
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectTranscriptionModelSheet(
    installedModels: ImmutableList<STTModel>,
    selectedModelId: String?,
    onSelectModel: (STTModel) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
    ),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.sc_padding_secondary)),
            ) {
                Text(
                    text = stringResource(R.string.transcriptions_model_sheet_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(
                    text = stringResource(R.string.transcriptions_model_sheet_desc),
                    style = MaterialTheme.typography.bodySmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    horizontal = dimensionResource(R.dimen.sc_padding),
                    vertical = dimensionResource(R.dimen.sc_padding),
                ),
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
                painter = painterResource(R.drawable.ic_settings), contentDescription = null,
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
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
            trailingContent = { RadioButton(selected = isSelected, onClick = null) },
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
