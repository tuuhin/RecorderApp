package com.eva.feature_player.speech_enhancer.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR
import com.eva.feature_player.R

@Composable
internal fun SpeechModelOpenSettingsSection(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    isModelCorrupted: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isModelCorrupted) {
            Text(
                text = stringResource(id = UiR.string.speech_enhancement_corrupted),
                style = MaterialTheme.typography.bodySmallEmphasized,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Text(
            text = stringResource(id = R.string.speech_enhancement_model_required_hint),
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Button(
            onClick = onOpenSettings,
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
            shapes = ButtonDefaults.shapes(
                pressedShape = ButtonDefaults.pressedShape,
                shape = ButtonDefaults.shape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_settings),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.MediumIconSize),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                text = stringResource(R.string.speech_enhancement_open_settings),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }

    }
}

@PreviewLightDark
@Composable
private fun SpeechModelOpenSettingsSectionPreview() = RecorderAppTheme {
    Surface {
        SpeechModelOpenSettingsSection(
            onOpenSettings = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}
