package com.eva.designsystem.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.R
import com.eva.designsystem.theme.RecorderAppTheme

@Composable
fun SheetTitleBar(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    overlineContent: (@Composable () -> Unit)? = null,
    isActionEnabled: Boolean = true,
    titleStyle: TextStyle = MaterialTheme.typography.headlineSmallEmphasized,
    subtitleStyle: TextStyle = MaterialTheme.typography.bodyMediumEmphasized,
    titleColor: Color = MaterialTheme.colorScheme.primary,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconContainerColor: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            overlineContent?.invoke()
            Text(
                text = title,
                style = titleStyle,
                fontWeight = FontWeight.Medium,
                color = titleColor,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = subtitleStyle,
                    color = subtitleColor,
                )
            } ?: Spacer(modifier = Modifier.height(2.dp))
        }
        IconButton(
            onClick = onDismiss,
            enabled = isActionEnabled,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = iconContainerColor,
                contentColor = contentColorFor(iconContainerColor),
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.extraSmallRoundShape,
                pressedShape = IconButtonDefaults.extraSmallPressedShape,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.sheet_close_action),
            )
        }
    }
}


@PreviewLightDark
@Composable
private fun SheetTitleBarPreview() = RecorderAppTheme {
    Surface {
        SheetTitleBar(
            title = "Hello Trace",
            subtitle = "Are you doing good?",
            onDismiss = {},
            modifier = Modifier.padding(12.dp),
        )
    }
}
