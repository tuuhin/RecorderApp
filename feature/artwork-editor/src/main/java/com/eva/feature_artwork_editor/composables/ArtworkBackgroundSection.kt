package com.eva.feature_artwork_editor.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.MorphPolygonShape
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.colorpicker.BaseColorPreset
import com.eva.feature_artwork_editor.R
import com.eva.designsystem.R as UiR

@Composable
internal fun ArtworkBackgroundSection(
    selectedBackground: Color,
    isCustomBackground: Boolean,
    onSelectBackground: (Color) -> Unit,
    onSelectCustomColor: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.artwork_collage_background),
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BaseColorPreset.presets, key = { it.value.toString() }) { preset ->
                AppColorSwatchOptions(
                    color = preset,
                    isSelected = !isCustomBackground && selectedBackground == preset,
                    onClick = { onSelectBackground(preset) },
                    enabled = enabled,
                )
            }
            item {
                AppColorSwatchOptions(
                    isSelected = isCustomBackground,
                    onClick = onSelectCustomColor,
                    enabled = enabled,
                    color = if (!isCustomBackground) MaterialTheme.colorScheme.secondaryContainer else selectedBackground,
                    content = {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_paint),
                            contentDescription = stringResource(R.string.artwork_collage_custom_color),
                            tint = if (selectedBackground.luminance() > 0.5f) Color.Black else Color.White,
                            modifier = Modifier.padding(12.dp),
                        )
                    },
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
    content: (@Composable () -> Unit)? = null,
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
        content?.invoke() ?: AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_check_plain),
                contentDescription = null,
                tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}
