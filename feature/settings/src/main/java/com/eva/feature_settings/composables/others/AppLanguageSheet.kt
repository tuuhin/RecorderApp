package com.eva.feature_settings.composables.others

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.feature_settings.R
import com.eva.inapp_language.AppLanguage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppLanguageSheet(
    showSheet: Boolean,
    languages: ImmutableList<AppLanguage>,
    selectedLanguageTag: String?,
    onLanguageSelected: (String?) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()

    if (!showSheet) return

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = containerColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitleBar(
                title = stringResource(R.string.app_language_sheet_title),
                subtitle = stringResource(R.string.app_language_sheet_text),
                onDismiss = {
                    scope.launch { sheetState.hide() }
                        .invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                item(key = "system_default") {
                    AppLanguageItem(
                        name = stringResource(R.string.app_language_system_default),
                        isSelected = selectedLanguageTag == null,
                        onClick = {
                            scope.launch { sheetState.hide() }
                                .invokeOnCompletion { if (!sheetState.isVisible) onLanguageSelected(null) }
                        },
                        shape = ListItemDefaults.segmentedShapes(0, languages.size + 1),
                    )
                }
                itemsIndexed(
                    items = languages,
                    key = { _, lang -> lang.tag },
                ) { idx, language ->
                    AppLanguageItem(
                        name = language.nativeName,
                        isSelected = language.matches(selectedLanguageTag),
                        onClick = {
                            scope.launch { sheetState.hide() }
                                .invokeOnCompletion { if (!sheetState.isVisible) onLanguageSelected(language.tag) }
                        },
                        shape = ListItemDefaults.segmentedShapes(idx + 1, languages.size + 1),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppLanguageItem(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: ListItemShapes = ListItemDefaults.shapes(),
) {
    ListItem(
        modifier = modifier,
        onCheckedChange = { onClick() },
        checked = isSelected,
        shapes = shape,
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
        trailingContent = { RadioButton(selected = isSelected, onClick = null) },
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
