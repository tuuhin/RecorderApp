package com.eva.fontsprovider.common

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily

@Immutable
data class AppExternalFonts(
    val splineSansMono: FontFamily,
    val lilex: FontFamily,
    val sora: FontFamily,
    val figtree: FontFamily,
) {
    companion object {
        val Default = AppExternalFonts(
            splineSansMono = FontFamily.Monospace,
            lilex = FontFamily.Monospace,
            sora = FontFamily.Default,
            figtree = FontFamily.Default,
        )
    }
}
