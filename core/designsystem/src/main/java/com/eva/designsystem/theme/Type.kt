package com.eva.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.eva.fontsprovider.common.AppExternalFonts

private fun TextStyle.themed(
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    letterSpacing: TextUnit,
    lineHeightMultiplier: Float,
): TextStyle = copy(
    fontFamily = fontFamily,
    fontWeight = fontWeight,
    letterSpacing = letterSpacing,
    lineHeight = fontSize * lineHeightMultiplier,
)

fun appTypography(fonts: AppExternalFonts): Typography {
    val base = Typography()

    return base.copy(
        displayLarge = base.displayLarge.themed(fonts.sora, FontWeight.Bold, (-0.5).sp, 1.1f),
        displayLargeEmphasized = base.displayLargeEmphasized.themed(fonts.sora, FontWeight.Bold, (-0.5).sp, 1.1f),
        displayMedium = base.displayMedium.themed(fonts.sora, FontWeight.Bold, (-0.4).sp, 1.1f),
        displayMediumEmphasized = base.displayMediumEmphasized.themed(fonts.sora, FontWeight.Bold, (-0.4).sp, 1.1f),
        displaySmall = base.displaySmall.themed(fonts.sora, FontWeight.Bold, (-0.3).sp, 1.1f),
        displaySmallEmphasized = base.displaySmallEmphasized.themed(fonts.sora, FontWeight.Bold, (-0.3).sp, 1.1f),
        headlineLarge = base.headlineLarge.themed(fonts.sora, FontWeight.Bold, (-0.3).sp, 1.1f),
        headlineLargeEmphasized = base.headlineLargeEmphasized.themed(fonts.sora, FontWeight.Bold, (-0.3).sp, 1.1f),
        headlineMedium = base.headlineMedium.themed(fonts.sora, FontWeight.Bold, (-0.2).sp, 1.1f),
        headlineMediumEmphasized = base.headlineMediumEmphasized.themed(fonts.sora, FontWeight.Bold, (-0.2).sp, 1.1f),
        headlineSmall = base.headlineSmall.themed(fonts.sora, FontWeight.Bold, (-0.2).sp, 1.1f),
        headlineSmallEmphasized = base.headlineSmallEmphasized.themed(fonts.sora, FontWeight.Bold, (-0.2).sp, 1.1f),
        titleLarge = base.titleLarge.themed(fonts.figtree, FontWeight.Bold, 0.sp, 1.3f),
        titleLargeEmphasized = base.titleLargeEmphasized.themed(fonts.figtree, FontWeight.Bold, 0.sp, 1.3f),
        titleMedium = base.titleMedium.themed(fonts.figtree, FontWeight.Bold, 0.sp, 1.3f),
        titleMediumEmphasized = base.titleMediumEmphasized.themed(fonts.figtree, FontWeight.Bold, 0.sp, 1.3f),
        titleSmall = base.titleSmall.themed(fonts.figtree, FontWeight.Bold, 0.sp, 1.3f),
        titleSmallEmphasized = base.titleSmallEmphasized.themed(fonts.figtree, FontWeight.Bold, 0.sp, 1.3f),
        bodyLarge = base.bodyLarge.themed(fonts.figtree, FontWeight.Normal, 0.1.sp, 1.5f),
        bodyLargeEmphasized = base.bodyLargeEmphasized.themed(fonts.figtree, FontWeight.Medium, 0.1.sp, 1.5f),
        bodyMedium = base.bodyMedium.themed(fonts.figtree, FontWeight.Normal, 0.1.sp, 1.5f),
        bodyMediumEmphasized = base.bodyMediumEmphasized.themed(fonts.figtree, FontWeight.Medium, 0.1.sp, 1.5f),
        bodySmall = base.bodySmall.themed(fonts.figtree, FontWeight.Normal, 0.1.sp, 1.5f),
        bodySmallEmphasized = base.bodySmallEmphasized.themed(fonts.figtree, FontWeight.Medium, 0.1.sp, 1.5f),
        labelLarge = base.labelLarge.themed(fonts.lilex, FontWeight.Bold, 0.6.sp, 1.4f),
        labelLargeEmphasized = base.labelLargeEmphasized.themed(fonts.lilex, FontWeight.Bold, 0.6.sp, 1.4f),
        labelMedium = base.labelMedium.themed(fonts.lilex, FontWeight.Bold, 0.7.sp, 1.4f),
        labelMediumEmphasized = base.labelMediumEmphasized.themed(fonts.lilex, FontWeight.Bold, 0.7.sp, 1.4f),
        labelSmall = base.labelSmall.themed(fonts.lilex, FontWeight.Bold, 0.8.sp, 1.4f),
        labelSmallEmphasized = base.labelSmallEmphasized.themed(fonts.lilex, FontWeight.Bold, 0.8.sp, 1.4f),
    )
}
