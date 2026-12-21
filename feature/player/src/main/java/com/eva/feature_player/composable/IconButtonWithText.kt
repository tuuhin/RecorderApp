package com.eva.feature_player.composable

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eva.designsystem.R
import com.eva.designsystem.theme.RecorderAppTheme

@Composable
fun IconButtonWithText(
    icon: @Composable () -> Unit,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 4.dp,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    shape: Shape = MaterialTheme.shapes.medium,
    textStyle: TextStyle = MaterialTheme.typography.labelMediumEmphasized,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    selectedColor: IconButtonColors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {

    val containerColor =
        if (enabled && isSelected) selectedColor.containerColor
        else if (enabled) colors.containerColor
        else colors.disabledContainerColor

    val contentColor =
        if (enabled && isSelected) selectedColor.contentColor
        else if (enabled) colors.contentColor
        else colors.disabledContentColor

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        enabled = enabled,
        shape = shape,
        color = containerColor,
        contentColor = contentColorFor(containerColor),
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp)
            .minimumInteractiveComponentSize(),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(spacing),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                icon()
                Text(
                    text = text,
                    style = textStyle,
                )
            }
        }
    }
}

class IsIconEnabledPreviewParams : CollectionPreviewParameterProvider<Boolean>(listOf(false, true))


@PreviewLightDark
@Composable
private fun IconButtonWithTextPreview(
    @PreviewParameter(IsIconEnabledPreviewParams::class)
    enabled: Boolean,
) = RecorderAppTheme {
    Surface {
        IconButtonWithText(
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_category_label),
                    contentDescription = "Key",
                )
            },
            text = "Icon key",
            onClick = {},
            enabled = enabled,
        )
    }
}

@PreviewLightDark
@Composable
private fun IconButtonWithTextSelectedPreview() = RecorderAppTheme {
    Surface {
        IconButtonWithText(
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_category_label),
                    contentDescription = "Key",
                )
            },
            text = "Icon key",
            onClick = {},
            isSelected = true,
        )
    }
}
