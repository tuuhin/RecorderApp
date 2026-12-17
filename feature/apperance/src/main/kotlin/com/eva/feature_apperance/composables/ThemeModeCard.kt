package com.eva.feature_apperance.composables

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.theme.UIThemeMode
import com.eva.designsystem.R as UiR
import com.eva.feature_apperance.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ThemeModeCard(
    themeMode: UIThemeMode,
    onThemeModeChange: (UIThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    unSelectedContainer: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
) {
    val options = remember { UIThemeMode.entries.toList() }
    val interactionSources = remember(options) { List(options.size) { MutableInteractionSource() } }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(all = dimensionResource(UiR.dimen.card_padding)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = MaterialShapes.Sunny.toShape(),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.appearance_theme_mode_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))


            FlexBox(
                modifier = modifier,
                config = {
                    direction(FlexDirection.Row)
                    wrap(FlexWrap.Wrap)
                    columnGap(ButtonGroupDefaults.ConnectedSpaceBetween)
                    rowGap(2.dp)
                },
            ) {
                options.fastForEachIndexed { idx, entry ->
                    ToggleButton(
                        checked = themeMode == entry,
                        enabled = enabled,
                        onCheckedChange = { onThemeModeChange(entry) },
                        shapes = when (idx) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        interactionSource = interactionSources[idx],
                        colors = ToggleButtonDefaults.colors(
                            containerColor = unSelectedContainer,
                            contentColor = contentColorFor(unSelectedContainer),
                            checkedContainerColor = selectedContainerColor,
                            checkedContentColor = contentColorFor(selectedContainerColor),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = entry.labelString,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

internal val UIThemeMode.labelString: String
    @Composable
    get() = when (this) {
        UIThemeMode.SYSTEM -> stringResource(R.string.appearance_theme_mode_system)
        UIThemeMode.LIGHT -> stringResource(R.string.appearance_theme_mode_light)
        UIThemeMode.DARK -> stringResource(R.string.appearance_theme_mode_dark)
    }

@PreviewLightDark
@Composable
private fun ThemeModeCardPreview() = RecorderAppTheme {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(12.dp),
    ) {
        ThemeModeCard(themeMode = UIThemeMode.SYSTEM, onThemeModeChange = {})
        ThemeModeCard(themeMode = UIThemeMode.DARK, onThemeModeChange = {})
    }
}
