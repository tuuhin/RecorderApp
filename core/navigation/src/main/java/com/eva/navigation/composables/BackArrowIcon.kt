package com.eva.navigation.composables

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal object BackArrowIcon {
    internal val arrowBack: ImageVector
        get() {
            if (_arrow_back != null) return _arrow_back!!
            _arrow_back = ImageVector.Builder(
                name = "arrow_back",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero,
                ) {
                    moveTo(7.83f, 13f)
                    lineToRelative(5.6f, 5.6f)
                    lineTo(12f, 20f)
                    lineTo(4f, 12f)
                    lineTo(12f, 4f)
                    lineToRelative(1.43f, 1.4f)
                    lineTo(7.83f, 11f)
                    horizontalLineTo(20f)
                    verticalLineToRelative(2f)
                    horizontalLineTo(7.83f)
                    close()
                }
            }.build()
            return _arrow_back!!
        }

    val arrowForward: ImageVector
        get() {
            if (_arrow_forward != null) return _arrow_forward!!

            _arrow_forward = ImageVector.Builder(
                name = "arrow_forward",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.Companion.NonZero,
                ) {
                    moveTo(16.18f, 13f)
                    horizontalLineTo(4f)
                    verticalLineTo(11f)
                    horizontalLineTo(16.18f)
                    lineTo(10.58f, 5.4f)
                    lineTo(12f, 4f)
                    lineToRelative(8f, 8f)
                    lineToRelative(-8f, 8f)
                    lineTo(10.58f, 18.6f)
                    lineTo(16.18f, 13f)
                    close()
                }
            }.build()
            return _arrow_forward!!
        }

    private var _arrow_forward: ImageVector? = null
    private var _arrow_back: ImageVector? = null

}
