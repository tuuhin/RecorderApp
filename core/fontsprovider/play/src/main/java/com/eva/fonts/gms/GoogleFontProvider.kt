package com.eva.fonts.gms

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.eva.fontsprovider.common.AppExternalFonts
import com.eva.fontsprovider.common.AppFontsProvider
import com.eva.fontsprovider.play.R
import androidx.compose.ui.text.googlefonts.Font as GoogleFontResource

internal class GoogleFontProvider : AppFontsProvider {

    override fun readFonts(): AppExternalFonts = AppExternalFonts(
        splineSansMono = buildFontFamily(
            googleFont = SPLINE_SANS_MONO,
            styles = listOf(FontStyle.Normal, FontStyle.Italic),
        ),
        lilex = buildFontFamily(LILEX),
        sora = buildFontFamily(SORA),
        figtree = buildFontFamily(FIGTREE),
    )

    private fun buildFontFamily(
        googleFont: GoogleFont,
        styles: List<FontStyle> = listOf(FontStyle.Normal),
    ): FontFamily = FontFamily(
        fonts = buildList {
            WEIGHTS.forEach { weight ->
                styles.forEach { style ->
                    add(
                        GoogleFontResource(
                            googleFont = googleFont,
                            fontProvider = provider,
                            weight = weight,
                            style = style,
                            variationSettings = FontVariation.Settings(weight, style),
                        ),
                    )
                }
            }
        },
    )

    companion object {
        private val WEIGHTS = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

        private val provider = GoogleFont.Provider(
            providerAuthority = "com.google.android.gms.fonts",
            providerPackage = "com.google.android.gms",
            certificates = R.array.com_google_android_gms_fonts_certs,
        )

        private val SPLINE_SANS_MONO = GoogleFont("Spline Sans Mono", bestEffort = true)
        private val LILEX = GoogleFont("Lilex", bestEffort = true)
        private val SORA = GoogleFont("Sora", bestEffort = true)
        private val FIGTREE = GoogleFont("Figtree", bestEffort = true)
    }
}
