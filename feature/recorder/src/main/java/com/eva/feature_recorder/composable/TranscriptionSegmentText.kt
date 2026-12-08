package com.eva.feature_recorder.composable


import androidx.compose.animation.animateBounds
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.transcribe_core.domain.models.TranscriptionSegmentModel


@Composable
internal fun TranscriptionSegmentText(
    segmentModel: TranscriptionSegmentModel?,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.Default,
    baseColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    finalColor: Color = MaterialTheme.colorScheme.primary,
    maxVisibleCharacters: Int = 80,
) {
    val whitespaceRegex = remember { Regex("\\s+") }

    val words = segmentModel?.text?.trim()?.split(whitespaceRegex)
        ?.filterNot { it.isBlank() }
        ?: emptyList()

    val firstVisibleIndex = remember(words) {
        var remaining = maxVisibleCharacters
        var start = words.size
        for (index in words.lastIndex downTo 0) {
            val cost = words[index].length + if (start == words.size) 0 else 1
            if (cost > remaining) break
            remaining -= cost
            start = index
        }
        start
    }

    val segmentId by remember(segmentModel) {
        derivedStateOf { segmentModel?.segmentId ?: -1 }
    }

    LookaheadScope {
        FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.Bottom,
            maxItemsInEachRow = 8,
        ) {
            loop@ for ((index, word) in words.withIndex()) {
                key(segmentId, index) {
                    val isVisible = index >= firstVisibleIndex
                    if (!isVisible) continue@loop
                    val isLatestWord = index == words.lastIndex

                    val color by animateColorAsState(
                        targetValue = if (isLatestWord) finalColor else baseColor,
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                        label = "wordColor",
                    )

                    BasicText(
                        text = word,
                        style = MaterialTheme.typography.bodyLargeEmphasized.copy(
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = { color },
                        modifier = Modifier
                            .animateBounds(
                                lookaheadScope = this@LookaheadScope,
                                boundsTransform = { _, _ -> tween(durationMillis = 50, easing = FastOutSlowInEasing) },
                            )
                            .padding(horizontal = 2.dp),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
fun TranscriptionSegmentTextPreview() = Surface {
    TranscriptionSegmentText(
        segmentModel = TranscriptionSegmentModel(
            -1L,
            "Some segment line",
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
