package com.eva.designsystem.theme

import com.materialkolor.PaletteStyle

enum class UIThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class UIPaletteStyle {

    TONAL_SPOT,
    VIBRANT,
    EXPRESSIVE,
    FIDELITY,
    CONTENT,
    RAINBOW,
    FRUIT_SALAD,
    MONOCHROME;

    val asLibraryStyle: PaletteStyle
        get() = when (this) {
            TONAL_SPOT -> PaletteStyle.TonalSpot
            VIBRANT -> PaletteStyle.Vibrant
            EXPRESSIVE -> PaletteStyle.Expressive
            FIDELITY -> PaletteStyle.Fidelity
            CONTENT -> PaletteStyle.Content
            RAINBOW -> PaletteStyle.Rainbow
            FRUIT_SALAD -> PaletteStyle.FruitSalad
            MONOCHROME -> PaletteStyle.Monochrome
        }
}
