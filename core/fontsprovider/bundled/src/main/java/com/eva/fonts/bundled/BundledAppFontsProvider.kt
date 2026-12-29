package com.eva.fonts.bundled

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.eva.fontsprovider.bundled.R
import com.eva.fontsprovider.common.AppExternalFonts
import com.eva.fontsprovider.common.AppFontsProvider

internal class BundledAppFontsProvider : AppFontsProvider {

    override fun readFonts(): AppExternalFonts {

        return AppExternalFonts(
            plusCodeLatin = FontFamily(
                Font(resId = R.font.mplus_code_latin, weight = FontWeight.Medium, style = FontStyle.Normal),
            ),
            splineSansMono = FontFamily(
                Font(resId = R.font.spline_sans_mono, weight = FontWeight.Medium, style = FontStyle.Normal),
                Font(resId = R.font.spline_sans_mono_italic, weight = FontWeight.Bold, style = FontStyle.Italic),
            ),
            lilex = FontFamily(
                Font(resId = R.font.lilex, weight = FontWeight.Normal, style = FontStyle.Normal),
                Font(resId = R.font.lilex, weight = FontWeight.Medium, style = FontStyle.Normal),
                Font(resId = R.font.lilex, weight = FontWeight.Bold, style = FontStyle.Normal),
            ),
            sora = FontFamily(
                Font(resId = R.font.sora, weight = FontWeight.Bold, style = FontStyle.Normal),
                Font(resId = R.font.sora, weight = FontWeight.SemiBold, style = FontStyle.Normal),
            ),
            figtree = FontFamily(
                Font(resId = R.font.figtree, weight = FontWeight.Normal, style = FontStyle.Normal),
                Font(resId = R.font.figtree, weight = FontWeight.SemiBold, style = FontStyle.Normal),
                Font(resId = R.font.figtree, weight = FontWeight.Bold, style = FontStyle.Normal),
            ),
        )

    }
}
