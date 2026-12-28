package com.eva.fonts.gms

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.eva.fontsprovider.common.AppExternalFonts
import com.eva.fontsprovider.common.AppFontsProvider
import com.eva.fontsprovider.play.R

internal class GoogleFontProvider : AppFontsProvider {

    override fun readFonts(): AppExternalFonts {

        val plusCode = FontFamily(
            Font(googleFont = PLUS_CODE_LATIN, fontProvider = provider, weight = FontWeight.Medium),
        )

        val splineSans = FontFamily(
            Font(googleFont = SPLINE_SANS_MONO, fontProvider = provider, weight = FontWeight.Medium),
            Font(
                googleFont = SPLINE_SANS_MONO,
                fontProvider = provider,
                weight = FontWeight.Bold,
                style = FontStyle.Italic,
            ),
        )

        val lilex = FontFamily(
            Font(googleFont = LILEX, fontProvider = provider, weight = FontWeight.Normal),
            Font(googleFont = LILEX, fontProvider = provider, weight = FontWeight.Medium),
            Font(googleFont = LILEX, fontProvider = provider, weight = FontWeight.Bold),
        )

        val sora = FontFamily(
            Font(googleFont = SORA, fontProvider = provider, weight = FontWeight.Bold),
            Font(googleFont = SORA, fontProvider = provider, weight = FontWeight.SemiBold),
        )

        val figtree = FontFamily(
            Font(googleFont = FIGTREE, fontProvider = provider, weight = FontWeight.Normal),
            Font(googleFont = FIGTREE, fontProvider = provider, weight = FontWeight.SemiBold),
            Font(googleFont = FIGTREE, fontProvider = provider, weight = FontWeight.Bold),
        )

        return AppExternalFonts(
            plusCodeLatin = plusCode,
            splineSansMono = splineSans,
            lilex = lilex,
            sora = sora,
            figtree = figtree,
        )
    }

    companion object {
        private val provider = GoogleFont.Provider(
            providerAuthority = "com.google.android.gms.fonts",
            providerPackage = "com.google.android.gms",
            certificates = R.array.com_google_android_gms_fonts_certs,
        )

        private val PLUS_CODE_LATIN = GoogleFont("M PLUS Code Latin")
        private val SPLINE_SANS_MONO = GoogleFont("Spline Sans Mono")
        private val LILEX = GoogleFont("Lilex")
        private val SORA = GoogleFont("Sora")
        private val FIGTREE = GoogleFont("Figtree")
    }
}
