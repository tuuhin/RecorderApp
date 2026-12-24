package com.eva.navigation.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.OverlayScene
import com.eva.designsystem.R

/** An [OverlayScene] that renders an [entry] within a [ModalBottomSheet]. */
@OptIn(ExperimentalMaterial3Api::class)
internal data class BottomSheetScene<T : Any>(
    override val key: T,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    private val entry: NavEntry<T>,
    private val modalBottomSheetProperties: ModalBottomSheetProperties = ModalBottomSheetProperties(),
    private val isSkipPartiallyExpanded: Boolean = false,
    private val onBack: () -> Unit,
) : OverlayScene<T> {

    override val entries: List<NavEntry<T>> = listOf(entry)
    private var sheetState: SheetState? = null

    override val content: @Composable (() -> Unit) = {

        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = buildSet {
                addAll(listOf(SheetValue.Hidden, SheetValue.Expanded))
                if (!isSkipPartiallyExpanded) add(SheetValue.PartiallyExpanded)
            },
        ).apply {
            this@BottomSheetScene.sheetState = this
        }

        ModalBottomSheet(
            onDismissRequest = onBack,
            sheetState = sheetState,
            properties = modalBottomSheetProperties,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(
                    start = dimensionResource(R.dimen.sheet_padding_horizontal),
                    end = dimensionResource(R.dimen.sheet_padding_horizontal),
                    bottom = dimensionResource(R.dimen.sheet_padding_bottom),
                ),
            ) {
                entry.Content()
            }
        }
    }

    override suspend fun onRemove() {
        sheetState?.hide()
    }
}
