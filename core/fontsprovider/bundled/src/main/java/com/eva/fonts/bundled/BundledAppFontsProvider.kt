package com.eva.fonts.bundled

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.eva.fontsprovider.bundled.R
import com.eva.fontsprovider.common.AppExternalFonts
import com.eva.fontsprovider.common.AppFontsProvider

internal class BundledAppFontsProvider : AppFontsProvider {

    override fun readFonts(): AppExternalFonts = AppExternalFonts(
        splineSansMono = FontFamily(splineSansMonoFonts()),
        lilex = FontFamily(lilexFonts()),
        sora = FontFamily(soraFonts()),
        figtree = FontFamily(figtreeFonts()),
    )

    private fun splineSansMonoFonts(): List<Font> = WEIGHTS.flatMap { weight ->
        listOf(
            resourceFont(R.font.spline_sans_mono, weight, FontStyle.Normal),
            resourceFont(R.font.spline_sans_mono_italic, weight, FontStyle.Italic),
        )
    }

    private fun lilexFonts(): List<Font> = WEIGHTS.map { weight ->
        resourceFont(R.font.lilex, weight, FontStyle.Normal)
    }

    private fun soraFonts(): List<Font> = WEIGHTS.map { weight ->
        resourceFont(R.font.sora, weight, FontStyle.Normal)
    }

    private fun figtreeFonts(): List<Font> = WEIGHTS.map { weight ->
        resourceFont(R.font.figtree, weight, FontStyle.Normal)
    }

    private fun resourceFont(resId: Int, weight: FontWeight, style: FontStyle): Font = Font(
        resId = resId,
        weight = weight,
        style = style,
        variationSettings = FontVariation.Settings(weight, style),
    )

    companion object {
        private val WEIGHTS = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
    }
}
