package com.eva.designsystem.composables

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.dimensionResource
import com.eva.designsystem.R

object AppSheetDefaults {

    val ContentPadding: PaddingValues
        @Composable
        @ReadOnlyComposable
        get() = PaddingValues(
            start = dimensionResource(R.dimen.sheet_padding_horizontal),
            end = dimensionResource(R.dimen.sheet_padding_horizontal),
            bottom = dimensionResource(R.dimen.sheet_padding_bottom),
        )
}
