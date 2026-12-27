package com.eva.feature_appearance.composables.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eva.feature_appearance.R
import com.materialkolor.hct.Hct
import kotlin.math.abs

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ToneStops(
    state: HctPickerState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {

    val borderColor = MaterialTheme.colorScheme.primary
    val shape = MaterialShapes.Square.toShape()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.appearance_picker_tones),
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.appearance_picker_tones_chroma,
                    state.chroma.toInt(),
                ),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for (tone in 0..100 step 10) {
                val color = remember(state.hue, state.chroma, tone) {
                    Color(Hct.from(state.hue, state.chroma, tone.toDouble()).toInt())
                }

                val isSelected = abs(state.tone - tone) < 5
                val description = stringResource(R.string.appearance_picker_tone_stop, tone)

                Surface(
                    color = color,
                    selected = isSelected,
                    enabled = enabled,
                    shape = shape,
                    onClick = { state.set(HctChannel.TONE, tone.toDouble()) },
                    modifier = Modifier
                        .drawWithContent {
                            if (isSelected)
                                drawOutline(
                                    outline = shape.createOutline(size, layoutDirection, this),
                                    color = borderColor,
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            drawContent()
                        }
                        .weight(1f)
                        .height(40.dp)
                        .semantics { contentDescription = description },
                ) {}
            }
        }
    }
}
