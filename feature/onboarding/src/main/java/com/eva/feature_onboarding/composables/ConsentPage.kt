package com.eva.feature_onboarding.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_onboarding.R
import com.eva.designsystem.R as UiR

@Composable
internal fun ConsentPage(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimensionResource(UiR.dimen.sc_padding)),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_page_consent_title),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.onboarding_page_consent_desc),
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            ListItem(
                checked = checked,
                onCheckedChange = {
                    onCheckedChange(it)
                    val type = if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                    haptics.performHapticFeedback(type)
                },
                leadingContent = { RadioButton(selected = checked, onClick = null) },
                shapes = ListItemDefaults.shapes(
                    shape = MaterialTheme.shapes.large,
                    selectedShape = MaterialTheme.shapes.extraLarge,
                    pressedShape = MaterialTheme.shapes.extraLarge,
                ),
                colors = ListItemDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_page_consent_checkbox),
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@PreviewLightDark
@Composable
private fun ConsentPagePreview() = RecorderAppTheme {
    Surface {
        ConsentPage(
            checked = false,
            onCheckedChange = {},
        )
    }
}
