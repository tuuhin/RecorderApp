package com.eva.feature_settings.composables.audio

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import com.eva.datastore.domain.enums.RecordQuality
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_settings.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioQualitySelector(
    quality: RecordQuality,
    onQualityChanged: (RecordQuality) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    unSelectedContainer: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
) {
    val options = remember { RecordQuality.entries.toList() }
    val interactionSources = remember(options) { List(options.size) { MutableInteractionSource() } }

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
            Box(modifier = Modifier.fillMaxWidth()) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = {
                        PlainTooltip(shape = MaterialTheme.shapes.small) {
                            Text(
                                text = stringResource(
                                    id = R.string.audio_quality_sample_rate_bit_rate,
                                    entry.sampleRateInKhz,
                                    entry.bitRateInKbps,
                                ),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                            )
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    ToggleButton(
                        checked = quality == entry,
                        enabled = enabled,
                        onCheckedChange = { onQualityChanged(entry) },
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

                        Text(text = entry.strRes, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

}

@PreviewLightDark
@Composable
private fun AudioQualitySelectorPreview() = RecorderAppTheme {
    Surface {
        AudioQualitySelector(
            quality = RecordQuality.NORMAL,
            onQualityChanged = {},
        )
    }
}
