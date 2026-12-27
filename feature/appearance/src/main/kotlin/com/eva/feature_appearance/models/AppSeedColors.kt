package com.eva.feature_appearance.models

import androidx.compose.ui.graphics.Color
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

internal object AppSeedColors {

    val lime: Color = Color(0xFFB1D18A)
    val mint: Color = Color(0xFF6DD5A4)
    val teal: Color = Color(0xFF009D8E)
    val sky: Color = Color(0xFF5EA8E0)
    val lavender: Color = Color(0xFF9B8FE0)
    val pink: Color = Color(0xFFDE6E9C)

    val presets: ImmutableList<Color>
        get() = persistentListOf(lime, mint, teal, sky, lavender, pink)

}
