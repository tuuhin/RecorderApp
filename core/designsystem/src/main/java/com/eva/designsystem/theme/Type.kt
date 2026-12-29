package com.eva.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.eva.fontsprovider.common.AppExternalFonts

fun appTypography(fonts: AppExternalFonts): Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(
            fontFamily = fonts.sora,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            lineHeight = base.displayLarge.fontSize * 1.1f,
        ),
        displayMedium = base.displayMedium.copy(
            fontFamily = fonts.sora,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            lineHeight = base.displayMedium.fontSize * 1.1f,
        ),
        displaySmall = base.displaySmall.copy(
            fontFamily = fonts.sora,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            lineHeight = base.displaySmall.fontSize * 1.1f,
        ),
        headlineLarge = base.headlineLarge.copy(
            fontFamily = fonts.sora,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            lineHeight = base.headlineLarge.fontSize * 1.1f,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontFamily = fonts.sora,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            lineHeight = base.headlineMedium.fontSize * 1.1f,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = fonts.sora,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            lineHeight = base.headlineSmall.fontSize * 1.1f,
        ),
        titleLarge = base.titleLarge.copy(
            fontFamily = fonts.figtree,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp,
            lineHeight = base.titleLarge.fontSize * 1.3f,
        ),
        titleMedium = base.titleMedium.copy(
            fontFamily = fonts.figtree,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp,
            lineHeight = base.titleMedium.fontSize * 1.3f,
        ),
        titleSmall = base.titleSmall.copy(
            fontFamily = fonts.figtree,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp,
            lineHeight = base.titleSmall.fontSize * 1.3f,
        ),
        bodyLarge = base.bodyLarge.copy(
            fontFamily = fonts.figtree,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.1.sp,
            lineHeight = base.bodyLarge.fontSize * 1.5f,
        ),
        bodyMedium = base.bodyMedium.copy(
            fontFamily = fonts.figtree,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.1.sp,
            lineHeight = base.bodyMedium.fontSize * 1.5f,
        ),
        bodySmall = base.bodySmall.copy(
            fontFamily = fonts.figtree,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.1.sp,
            lineHeight = base.bodySmall.fontSize * 1.5f,
        ),
        labelLarge = base.labelLarge.copy(
            fontFamily = fonts.lilex,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            lineHeight = base.labelLarge.fontSize * 1.4f,
        ),
        labelMedium = base.labelMedium.copy(
            fontFamily = fonts.lilex,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            lineHeight = base.labelMedium.fontSize * 1.4f,
        ),
        labelSmall = base.labelSmall.copy(
            fontFamily = fonts.lilex,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            lineHeight = base.labelSmall.fontSize * 1.4f,
        ),
    )
}
