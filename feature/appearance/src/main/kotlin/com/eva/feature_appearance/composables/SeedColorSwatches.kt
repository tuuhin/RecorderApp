package com.eva.feature_appearance.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.MorphPolygonShape
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_appearance.models.AppSeedColors
import kotlinx.collections.immutable.ImmutableList
import com.eva.designsystem.R as UiR

@Composable
internal fun SeedColorSwatches(
    colors: ImmutableList<Color>,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FlowRow(
        modifier = modifier,
        maxItemsInEachRow = 6,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        colors.forEach { color ->
            key(color) {
                AppColorSwatchOptions(
                    color = color,
                    isSelected = color == selectedColor,
                    enabled = enabled,
                    onClick = { onColorSelected(color) },
                )
            }
        }
    }
}


@Composable
internal fun AppColorSwatchOptions(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {

    val progress by animateFloatAsState(if (isSelected) 1f else 0f)

    val shape = remember {
        MorphPolygonShape(
            start = PolygonShape.circle(4),
            end = PolygonShape.rectangle(CornerRounding.fraction(.2f)),
            progress = { progress },
        )
    }

    Surface(
        color = color,
        selected = isSelected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                clip = true
                this.shape = shape
            },
    ) {
        AnimatedVisibility(visible = isSelected, enter = fadeIn(), exit = fadeOut()) {
            Icon(
                painter = painterResource(UiR.drawable.ic_check_plain),
                contentDescription = null,
                tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SeedColorSwatchesPreview() = RecorderAppTheme {
    Surface {
        SeedColorSwatches(
            colors = AppSeedColors.presets,
            selectedColor = AppSeedColors.teal,
            onColorSelected = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
