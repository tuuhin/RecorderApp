package com.eva.feature_appearance.composables

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.UIPaletteStyle
import com.materialkolor.material3.dynamicColorScheme

@Composable
internal fun PalettePreviewStrip(
    style: UIPaletteStyle,
    seedColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    itemWidth: Dp = 8.dp,
    itemHeight: Dp = 20.dp,
    itemSpacing: Dp = 1.dp,
    cornerRadius: Dp = 4.dp,
    outerCornerRadius: Dp = 22.dp,
) {
    val colors = rememberPalettePreview(style, seedColor, isDark)
    val totalWidth = (itemWidth * colors.size) + (itemSpacing * (colors.size - 1).coerceAtLeast(0))

    Spacer(
        modifier = modifier
            .size(width = totalWidth, height = itemHeight)
            .drawWithCache {

                val path = Path()
                val swatchWidthPx = itemWidth.toPx()
                val swatchHeightPx = size.height
                val spacingPx = itemSpacing.toPx()
                val baseCorner = CornerRadius(cornerRadius.toPx())
                val outerCorner = CornerRadius(outerCornerRadius.toPx())
                val lastIndex = colors.lastIndex

                onDrawBehind {
                    colors.forEachIndexed { index, color ->
                        val left = index * (swatchWidthPx + spacingPx)
                        val isFirst = index == 0
                        val isLast = index == lastIndex

                        val topLeft = if (isFirst) outerCorner else baseCorner
                        val bottomLeft = if (isFirst) outerCorner else baseCorner
                        val topRight = if (isLast) outerCorner else baseCorner
                        val bottomRight = if (isLast) outerCorner else baseCorner

                        path.rewind()
                        path.addRoundRect(
                            RoundRect(
                                rect = Rect(
                                    left = left,
                                    top = 0f,
                                    right = left + swatchWidthPx,
                                    bottom = swatchHeightPx,
                                ),
                                topLeft = topLeft,
                                topRight = topRight,
                                bottomRight = bottomRight,
                                bottomLeft = bottomLeft,
                            ),
                        )
                        drawPath(path = path, color = color)
                    }
                }
            },
    )
}

@Composable
private fun rememberPalettePreview(style: UIPaletteStyle, seedColor: Color, isDark: Boolean = true) =
    remember(style, seedColor, isDark) {
        val scheme = dynamicColorScheme(
            seedColor = seedColor,
            isDark = isDark,
            style = style.asLibraryStyle,
        )
        listOf(
            scheme.primary,
            scheme.secondary,
            scheme.tertiary,
            scheme.primaryContainer,
            scheme.tertiaryContainer,
        )
    }
