package com.eva.feature_player.composable

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eva.foundation.audio.RecorderConstants
import com.eva.player.domain.model.PlayerTrackData
import com.eva.player_shared.util.PlayRatio
import com.eva.player_shared.util.PlayerGraphData
import com.eva.player_shared.util.PlayerPreviewFakes
import com.eva.player_shared.util.drawGraph
import com.eva.player_shared.util.drawTimeLineWithBookMarks
import com.eva.player_shared.util.drawTrackPointer
import com.eva.designsystem.R
import com.eva.designsystem.theme.RecorderAppTheme
import kotlin.time.Duration
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalTime

@Composable
private fun PlayerAmplitudeGraph(
	totalTrackDuration: Duration,
	trackPlayRatio: PlayRatio,
	graphData: PlayerGraphData,
	modifier: Modifier = Modifier,
	bookMarkTimeStamps: ImmutableList<LocalTime> = persistentListOf(),
	plotColor: Color = MaterialTheme.colorScheme.secondary,
	trackPointerColor: Color = MaterialTheme.colorScheme.primary,
	bookMarkColor: Color = MaterialTheme.colorScheme.tertiary,
	timelineColor: Color = MaterialTheme.colorScheme.outline,
	timelineColorVariant: Color = MaterialTheme.colorScheme.outlineVariant,
	timelineTextStyle: TextStyle = MaterialTheme.typography.labelSmall,
	timelineTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
	containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
	timelineFontFamily: FontFamily = FontFamily.Monospace,
	shape: Shape = MaterialTheme.shapes.small,
	contentPadding: PaddingValues = PaddingValues(
        horizontal = dimensionResource(id = R.dimen.graph_card_horizontal),
        vertical = dimensionResource(id = R.dimen.graph_card_padding_vertical),
    ),
) {
	val textMeasurer = rememberTextMeasurer()
	val image = painterResource(R.drawable.ic_bookmark)

	Surface(
		shape = shape,
		color = containerColor,
		modifier = modifier.aspectRatio(1.6f),
	) {
		Spacer(
			modifier = Modifier
                .padding(contentPadding)
                .defaultMinSize(minHeight = dimensionResource(id = R.dimen.line_graph_min_height))
                .drawWithCache {

                    val spikesWidth = size.width / RecorderConstants.RECORDER_AMPLITUDES_BUFFER_SIZE
                    val spikeSpace = (spikesWidth - 1.5.dp.toPx()).let { amt ->
                        if (amt > 0f) amt else 2.dp.toPx()
                    }
                    val probableSampleSize = totalTrackDuration.inWholeMilliseconds /
                        RecorderConstants.RECORDER_AMPLITUDES_BUFFER_SIZE

                    val samples = graphData()
                    val bookMarksAsMillis = bookMarkTimeStamps.map { it.toMillisecondOfDay() }

                    val sampleSize = maxOf(samples.size.toLong(), probableSampleSize)

                    val totalSize = sampleSize * spikesWidth

                    onDrawBehind {

                        val translate = size.width * .5f - (totalSize * trackPlayRatio())

                        translate(left = translate) {
                            drawTimeLineWithBookMarks(
                                totalDuration = totalTrackDuration,
                                textMeasurer = textMeasurer,
                                bookMarks = bookMarksAsMillis,
                                bookMarkPainter = image,
                                spikesWidth = spikesWidth,
                                outlineColor = timelineColor,
                                outlineVariant = timelineColorVariant,
                                textStyle = timelineTextStyle.copy(fontFamily = timelineFontFamily),
                                textColor = timelineTextColor,
                                bookMarkColor = bookMarkColor
                            )
                        }

                        if (samples.isNotEmpty()) {
                            clipRect(right = size.width + 5.dp.toPx()) {
                                translate(left = translate) {
                                    drawGraph(
                                        waves = samples,
                                        spikesGap = spikeSpace,
                                        spikesWidth = spikesWidth,
                                        color = plotColor
                                    )
                                }
                            }
                        }

                        drawTrackPointer(
                            xAxis = center.x,
                            color = trackPointerColor,
                            radius = spikesWidth,
                            strokeWidth = spikesWidth
                        )
                    }
                },
		)
	}
}

@Deprecated(
	message = "This version of the amplitude graph is deprecated",
	replaceWith = ReplaceWith(
		"PlayerAmplitudeGraph2",
		"com.eva.feature_player.composable.PlayerAmplitudeGraph2"
	)
)
@Composable
internal fun PlayerAmplitudeGraph(
	trackData: () -> PlayerTrackData,
	graphData: PlayerGraphData,
	modifier: Modifier = Modifier,
	bookMarksTimeStamps: ImmutableList<LocalTime> = persistentListOf(),
	plotColor: Color = MaterialTheme.colorScheme.secondary,
	trackPointerColor: Color = MaterialTheme.colorScheme.primary,
	bookMarkColor: Color = MaterialTheme.colorScheme.tertiary,
	timelineColor: Color = MaterialTheme.colorScheme.outline,
	timelineColorVariant: Color = MaterialTheme.colorScheme.outlineVariant,
	timelineTextStyle: TextStyle = MaterialTheme.typography.labelSmall,
	timelineTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
	containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
	timelineFontFamily: FontFamily = FontFamily.Monospace,
	shape: Shape = MaterialTheme.shapes.small,
	contentPadding: PaddingValues = PaddingValues(
        horizontal = dimensionResource(id = R.dimen.graph_card_horizontal),
        vertical = dimensionResource(id = R.dimen.graph_card_padding_vertical),
    ),
) {
	val totalDuration by remember { derivedStateOf { trackData().total } }

	PlayerAmplitudeGraph(
		trackPlayRatio = { trackData().playRatio },
		totalTrackDuration = totalDuration,
		graphData = graphData,
		bookMarkTimeStamps = bookMarksTimeStamps,
		modifier = modifier,
		plotColor = plotColor,
		trackPointerColor = trackPointerColor,
		bookMarkColor = bookMarkColor,
		timelineColor = timelineColor,
		timelineColorVariant = timelineColorVariant,
		timelineTextColor = timelineTextColor,
		timelineTextStyle = timelineTextStyle,
		timelineFontFamily = timelineFontFamily,
		contentPadding = contentPadding,
		shape = shape,
		containerColor = containerColor,
	)
}

@Preview
@Composable
@Suppress("DEPRECATION")
private fun PlayerAmplitudeGraphPreview() = RecorderAppTheme {
	PlayerAmplitudeGraph(
		trackData = { PlayerPreviewFakes.FAKE_TRACK_DATA },
		graphData = { PlayerPreviewFakes.PREVIEW_RECORDER_AMPLITUDES },
		bookMarksTimeStamps = persistentListOf(
			LocalTime.fromSecondOfDay(2),
			LocalTime.fromSecondOfDay(8)
		),
		modifier = Modifier.fillMaxWidth(),
	)
}
