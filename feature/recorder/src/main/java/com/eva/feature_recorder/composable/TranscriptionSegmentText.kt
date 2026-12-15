package com.eva.feature_recorder.composable

import androidx.compose.animation.animateBounds
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.FlexAlignContent
import androidx.compose.foundation.layout.FlexAlignItems
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexJustifyContent
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
    baseColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
    finalColor: Color = MaterialTheme.colorScheme.primary,
    maxVisibleCharacters: Int = 60,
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
        FlexBox(
            config = {
                direction(FlexDirection.Row)
                wrap(FlexWrap.Wrap)
                justifyContent(FlexJustifyContent.Center)
                alignItems(FlexAlignItems.Center)
                alignContent(FlexAlignContent.Center)
                rowGap(4.dp)
                columnGap(4.dp)
            },
            modifier = modifier.fillMaxWidth(),
        ) {
            loop@ for ((index, word) in words.withIndex()) {
                key(segmentId, index) {
                    val isVisible = index >= firstVisibleIndex
                    if (!isVisible) continue@loop
                    val isLatestWord = index == words.lastIndex

                    val alpha = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        alpha.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = 240,
                                easing = FastOutSlowInEasing,
                            ),
                        )
                    }

                    val color by animateColorAsState(
                        targetValue = if (isLatestWord) finalColor else baseColor,
                        animationSpec = tween(
                            durationMillis = 320,
                            easing = FastOutSlowInEasing,
                        ),
                        label = "wordColor",
                    )

                    BasicText(
                        text = word,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = { color.copy(alpha = color.alpha * alpha.value) },
                        modifier = Modifier.animateBounds(
                            lookaheadScope = this@LookaheadScope,
                            boundsTransform = { _, _ ->
                                tween(
                                    durationMillis = 220,
                                    easing = FastOutSlowInEasing,
                                )
                            },
                        ),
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
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
    )
}
