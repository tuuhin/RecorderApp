package com.eva.player_shared.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.eva.foundation.time.LocalTimeFormats
import com.eva.player.domain.model.PlayerTrackData
import com.eva.recordings.domain.models.AudioFileModel
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format

private const val MAX_PLAYED_DURATION_SAMPLE = "00:00:00.00"
private const val MAX_TOTAL_DURATION_SAMPLE = "00:00:00"

@Composable
private fun PlayerDurationText(
    playedDurationInMillis: () -> Long,
    totalDurationInMillis: () -> Long,
    modifier: Modifier = Modifier,
    showMilliseconds: Boolean = true,
    fontFamily: FontFamily = FontFamily.Monospace,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    durationTextStyle: TextStyle = MaterialTheme.typography.displayMediumEmphasized,
    totalDurationTextStyle: TextStyle = MaterialTheme.typography.headlineMediumEmphasized,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val playedStyle = remember(durationTextStyle, fontFamily) {
        durationTextStyle.copy(fontFamily = fontFamily)
    }
    val totalStyle = remember(totalDurationTextStyle, fontFamily) {
        totalDurationTextStyle.copy(fontFamily = fontFamily)
    }

    val playedSampleSize = remember(textMeasurer, density, playedStyle) {
        val layout = textMeasurer.measure(
            text = MAX_PLAYED_DURATION_SAMPLE,
            style = playedStyle,
            maxLines = 1,
            softWrap = false,
        )
        with(density) {
            DpSize(layout.size.width.toDp(), layout.size.height.toDp())
        }
    }
    val totalSampleSize = remember(textMeasurer, density, totalStyle) {
        val layout = textMeasurer.measure(
            text = MAX_TOTAL_DURATION_SAMPLE,
            style = totalStyle,
            maxLines = 1,
            softWrap = false,
        )
        with(density) {
            DpSize(layout.size.width.toDp(), layout.size.height.toDp())
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DurationLine(
            text = {
                formatPlayedDuration(
                    durationInMillis = playedDurationInMillis(),
                    showMilliseconds = showMilliseconds,
                )
            },
            sampleSize = playedSampleSize,
            textMeasurer = textMeasurer,
            textStyle = playedStyle,
            color = MaterialTheme.colorScheme.primary,
            horizontalAlignment = horizontalAlignment,
        )
        DurationLine(
            text = { formatTotalDuration(totalDurationInMillis()) },
            sampleSize = totalSampleSize,
            textMeasurer = textMeasurer,
            textStyle = totalStyle,
            color = MaterialTheme.colorScheme.secondary,
            horizontalAlignment = horizontalAlignment,
        )
    }
}

@Composable
private fun DurationLine(
    text: () -> String,
    sampleSize: DpSize,
    textMeasurer: TextMeasurer,
    textStyle: TextStyle,
    color: Color,
    horizontalAlignment: Alignment.Horizontal,
) {
    Spacer(
        modifier = Modifier
            .size(sampleSize)
            .drawBehind {
                val textLayout = textMeasurer.measure(
                    text = text(),
                    style = textStyle,
                    maxLines = 1,
                    softWrap = false,
                )
                val x = when (horizontalAlignment) {
                    Alignment.CenterHorizontally -> (size.width - textLayout.size.width) / 2f
                    Alignment.End -> size.width - textLayout.size.width
                    else -> 0f
                }
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(x, 0f),
                    color = color,
                )
            },
    )
}

private fun formatPlayedDuration(durationInMillis: Long, showMilliseconds: Boolean): String {
    val time = LocalTime.fromMillisecondOfDay(durationInMillis.toInt())
    return with(time) {
        when {
            hour > 0 && showMilliseconds -> format(LocalTimeFormats.LOCALTIME_FORMAT_HH_MM_SS_SF2)
            hour > 0 -> format(LocalTimeFormats.LOCALTIME_FORMAT_HH_MM_SS)
            showMilliseconds -> format(LocalTimeFormats.LOCALTIME_FORMAT_MM_SS_SF2)
            else -> format(LocalTimeFormats.LOCALTIME_FORMAT_MM_SS)
        }
    }
}

private fun formatTotalDuration(durationInMillis: Long): String {
    val time = LocalTime.fromMillisecondOfDay(durationInMillis.toInt())
    return with(time) {
        if (hour > 0) format(LocalTimeFormats.LOCALTIME_FORMAT_HH_MM_SS)
        else format(LocalTimeFormats.LOCALTIME_FORMAT_MM_SS)
    }
}

@Composable
fun PlayerDurationText(
    track: PlayerTrackData,
    fileModel: AudioFileModel,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.Monospace,
    showMilliseconds: Boolean = true,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    durationTextStyle: TextStyle = MaterialTheme.typography.displayMediumEmphasized,
    totalDurationTextStyle: TextStyle = MaterialTheme.typography.headlineSmallEmphasized,
) {
    PlayerDurationText(
        playedDurationInMillis = { track.current.inWholeMilliseconds },
        totalDurationInMillis = { fileModel.duration.inWholeMilliseconds },
        fontFamily = fontFamily,
        modifier = modifier,
        showMilliseconds = showMilliseconds,
        horizontalAlignment = horizontalAlignment,
        durationTextStyle = durationTextStyle,
        totalDurationTextStyle = totalDurationTextStyle,
    )
}

@Composable
fun PlayerDurationText(
    track: () -> PlayerTrackData,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.Monospace,
    showMilliseconds: Boolean = true,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    durationTextStyle: TextStyle = MaterialTheme.typography.displayMediumEmphasized,
    totalDurationTextStyle: TextStyle = MaterialTheme.typography.headlineSmallEmphasized,
) {
    PlayerDurationText(
        playedDurationInMillis = { track().current.inWholeMilliseconds },
        totalDurationInMillis = { track().total.inWholeMilliseconds },
        modifier = modifier,
        showMilliseconds = showMilliseconds,
        fontFamily = fontFamily,
        horizontalAlignment = horizontalAlignment,
        durationTextStyle = durationTextStyle,
        totalDurationTextStyle = totalDurationTextStyle,
    )
}
