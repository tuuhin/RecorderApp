package com.eva.feature_editor.composables

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.feature_editor.event.EditorScreenEvent
import com.eva.feature_editor.event.TransformationState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransformBottomSheet(
    onDismiss: () -> Unit,
    onTransform: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
    onCancelTransform: () -> Unit = {},
    showSheet: Boolean = true,
    state: TransformationState = TransformationState(),
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    val scope = rememberCoroutineScope()

    if (!showSheet) return

    ModalBottomSheet(
        onDismissRequest = { if (!state.isTransforming) onDismiss() },
        sheetState = sheetState,
        modifier = modifier,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !state.isTransforming),
    ) {
        TransformsSheetContent(
            state = state,
            onExport = onExport,
            onTransform = onTransform,
            onCancelTransform = onCancelTransform,
            onDismiss = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
            },
            contentPadding = contentPadding,
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransformBottomSheet(
    state: TransformationState,
    onDismiss: () -> Unit,
    onEvent: (EditorScreenEvent) -> Unit,
    modifier: Modifier = Modifier,
    showSheet: Boolean = true,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
) {
    TransformBottomSheet(
        onDismiss = {
            onEvent(EditorScreenEvent.OnDismissExportSheet)
            onDismiss()
        },
        showSheet = showSheet,
        sheetState = sheetState,
        state = state,
        onTransform = { onEvent(EditorScreenEvent.BeginTransformation) },
        onExport = { onEvent(EditorScreenEvent.OnSaveExportFile) },
        onCancelTransform = { onEvent(EditorScreenEvent.OnCancelTransformation) },
        modifier = modifier,
    )
}

