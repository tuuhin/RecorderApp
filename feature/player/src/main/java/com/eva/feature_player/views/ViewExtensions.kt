package com.eva.feature_player.views

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import androidx.core.graphics.withTranslation
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

fun Canvas.drawGraph(
    waves: FloatArray,
    spikesGap: Float = 2f,
    spikesWidth: Float = 2f,
    color: Int,
    drawPoints: Boolean = true,
    startIdx: Int = 0,
    sourceStartIdx: Int = 0,
    sourceEndIdx: Int = waves.size,
    topPadding: Int = 0,
    bottomPadding: Int = 0,
    leftPadding: Int = 0,
    paint: Paint? = null,
) {
    val totalVPadding = topPadding + bottomPadding
    val centerYAxis = (height - totalVPadding) * 0.5f
    val plotPaint = paint ?: Paint()
    plotPaint.color = color
    plotPaint.strokeWidth = spikesGap
    plotPaint.strokeCap = Paint.Cap.ROUND
    plotPaint.isAntiAlias = true

    for (idx in sourceStartIdx.coerceIn(0, waves.size) until sourceEndIdx.coerceIn(0, waves.size)) {
        val value = waves[idx]
        val actualIndex = startIdx + idx
        val sizeFactor = value * .8f
        val xAxis = leftPadding + spikesWidth * actualIndex
        val startY = centerYAxis * (1 - sizeFactor)
        val endY = centerYAxis * (1 + sizeFactor)

        if (startY != endY) {
            drawLine(
                xAxis,
                totalVPadding * .5f + startY,
                xAxis,
                totalVPadding * .5f + endY,
                plotPaint,
            )
        } else if (drawPoints) {
            drawCircle(
                xAxis,
                totalVPadding * .5f + centerYAxis,
                spikesGap / 2f,
                plotPaint,
            )
        }
    }
}

fun Canvas.drawTimeLine(
    totalDurationInMillis: Long,
    textSizeInSp: Float,
    outlineColor: Int = Color.GRAY,
    outlineVariant: Int = Color.GRAY,
    spikesWidth: Float = 2f,
    strokeWidthThick: Float = 2f,
    strokeWidthLight: Float = 1f,
    textColor: Int = Color.BLACK,
    sampleSize: Int = 100,
    dpToPx: (Float) -> Float,
    typeface: Typeface = Typeface.MONOSPACE,
    topPadding: Int = 0,
    bottomPadding: Int = 0,
    leftPadding: Int = 0,
    visibleStartMillis: Long = 0L,
    visibleEndMillis: Long = Long.MAX_VALUE,
    paintThick: Paint? = null,
    paintLight: Paint? = null,
    textPaint: TextPaint? = null,
) {
    val durationAsMillis = totalDurationInMillis.coerceIn(0L, Long.MAX_VALUE - 2_000L) + 2_000L
    val spacing = spikesWidth / sampleSize

    val thickPaint = paintThick ?: Paint()
    thickPaint.color = outlineColor
    thickPaint.strokeWidth = strokeWidthThick
    thickPaint.strokeCap = Paint.Cap.ROUND
    thickPaint.isAntiAlias = true

    val lightPaint = paintLight ?: Paint()
    lightPaint.color = outlineVariant
    lightPaint.strokeWidth = strokeWidthLight
    lightPaint.strokeCap = Paint.Cap.ROUND
    lightPaint.isAntiAlias = true

    val timeTextPaint = textPaint ?: TextPaint()
    timeTextPaint.color = textColor
    timeTextPaint.textSize = textSizeInSp
    timeTextPaint.isAntiAlias = true
    timeTextPaint.textAlign = Paint.Align.CENTER
    timeTextPaint.typeface = typeface

    var millis = (visibleStartMillis.coerceAtLeast(0L) / 500L) * 500L
    val lastMillis = minOf(durationAsMillis, visibleEndMillis.coerceAtLeast(0L))
    while (millis <= lastMillis) {
        val xAxis = millis * spacing + leftPadding
        if (millis % 2000L == 0L) {
            val time = millis.milliseconds
            val minutes = time.inWholeMinutes
            val seconds = (time.inWholeSeconds % 60)
            val readable = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

            val textY = dpToPx(8f).unaryMinus() - (timeTextPaint.descent() + timeTextPaint.ascent()) / 2
            drawText(readable, xAxis, topPadding + textY, timeTextPaint)

            drawLine(xAxis, topPadding.toFloat(), xAxis, topPadding + dpToPx(8f), thickPaint)
            drawLine(
                xAxis,
                height - dpToPx(8f) - bottomPadding,
                xAxis,
                height.toFloat() - bottomPadding,
                thickPaint,
            )
        } else if (millis % 500L == 0L) {
            drawLine(xAxis, topPadding.toFloat(), xAxis, topPadding + dpToPx(4f), lightPaint)
            drawLine(
                xAxis,
                height - dpToPx(4f) - bottomPadding,
                xAxis,
                height.toFloat() - bottomPadding,
                lightPaint,
            )
        }
        if (millis > Long.MAX_VALUE - 500L) break
        millis += 500L
    }
}

fun Canvas.drawTimeLineWithBookMarks(
    totalDurationInMillis: Long,
    bookMarks: Iterable<Int>,
    dpToPx: (Float) -> Float,
    imageSize: Float = 20f,
    textSizeInSp: Float = 16f,
    bookMarkDrawable: Drawable? = null,
    sampleSize: Int = 100,
    outlineColor: Int = Color.WHITE,
    outlineVariant: Int = Color.WHITE,
    bookMarkColor: Int = Color.WHITE,
    spikesWidth: Float = 2f,
    strokeWidthThick: Float = 2f,
    strokeWidthLight: Float = 1f,
    bookMarkStokeWidth: Float = 2f,
    textColor: Int = Color.WHITE,
    typeface: Typeface = Typeface.MONOSPACE,
    leftPadding: Int = 0,
    topPadding: Int = 0,
    bottomPadding: Int = 0,
    visibleStartMillis: Long = 0L,
    visibleEndMillis: Long = Long.MAX_VALUE,
    paintThick: Paint? = null,
    paintLight: Paint? = null,
    textPaint: TextPaint? = null,
    bookMarkPaint: Paint? = null,
) {
    drawTimeLine(
        totalDurationInMillis = totalDurationInMillis,
        sampleSize = sampleSize,
        outlineColor = outlineColor,
        outlineVariant = outlineVariant,
        strokeWidthThick = strokeWidthThick,
        strokeWidthLight = strokeWidthLight,
        textColor = textColor,
        textSizeInSp = textSizeInSp,
        spikesWidth = spikesWidth,
        dpToPx = dpToPx,
        typeface = typeface,
        topPadding = topPadding,
        bottomPadding = bottomPadding,
        leftPadding = leftPadding,
        visibleStartMillis = visibleStartMillis,
        visibleEndMillis = visibleEndMillis,
        paintThick = paintThick,
        paintLight = paintLight,
        textPaint = textPaint,
    )

    val spacing = spikesWidth / sampleSize

    val bookmarkPaint = bookMarkPaint ?: Paint()
    bookmarkPaint.color = bookMarkColor
    bookmarkPaint.strokeWidth = bookMarkStokeWidth
    bookmarkPaint.strokeCap = Paint.Cap.ROUND
    bookmarkPaint.isAntiAlias = true
    bookmarkPaint.style = Paint.Style.FILL

    bookMarks.forEach { timeInMillis ->
        if (timeInMillis.toLong() !in visibleStartMillis..visibleEndMillis) return@forEach
        val xAxis = timeInMillis * spacing + leftPadding

        // Draw vertical line
        drawLine(
            xAxis,
            topPadding + dpToPx(2f),
            xAxis,
            height - dpToPx(2f) - bottomPadding,
            bookmarkPaint,
        )
        // Draw circle at top
        drawCircle(xAxis, topPadding + dpToPx(2f), dpToPx(3f), bookmarkPaint)

        // Draw bookmark icon
        bookMarkDrawable?.let { drawable ->
            withTranslation(xAxis - (imageSize / 2f), height + dpToPx(4f) - bottomPadding) {
                drawable.setBounds(0, 0, imageSize.toInt(), imageSize.toInt())
                drawable.setTint(bookMarkColor)
                drawable.draw(this)
            }
        }
    }
}

fun Canvas.drawTrackPointer(
    xAxis: Float,
    color: Int,
    radius: Float = 1f,
    strokeWidth: Float = 1f,
    topPadding: Int = 0,
    bottomPadding: Int = 0,
    paint: Paint? = null,
) {
    val pointerPaint = paint ?: Paint()
    pointerPaint.color = color
    pointerPaint.strokeWidth = strokeWidth
    pointerPaint.strokeCap = Paint.Cap.ROUND
    pointerPaint.isAntiAlias = true
    pointerPaint.style = Paint.Style.FILL

    // Draw circles
    drawCircle(xAxis, topPadding.toFloat(), radius, pointerPaint)
    drawCircle(xAxis, (height - bottomPadding).toFloat(), radius, pointerPaint)

    // Draw line
    pointerPaint.style = Paint.Style.STROKE
    drawLine(xAxis, topPadding.toFloat(), xAxis, (height - bottomPadding).toFloat(), pointerPaint)
}
