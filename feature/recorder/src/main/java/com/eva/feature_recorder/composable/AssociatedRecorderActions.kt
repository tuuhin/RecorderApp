package com.eva.feature_recorder.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.eva.datastore.domain.models.TranscriptionSettings
import com.eva.feature_recorder.R
import com.eva.recorder.domain.models.RecorderState
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.designsystem.R as UiR

@Composable
internal fun AssociatedRecorderActions(
    onAddBookMark: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    recorderState: RecorderState = RecorderState.RECORDING,
    transcriptionSettings: TranscriptionSettings = TranscriptionSettings(),
    selectedModel: STTModel? = null,
) {

    var showDialog by rememberSaveable { mutableStateOf(false) }

    TranscriptionsDialog(
        showDialog = showDialog,
        onOpenSettings = {
            onOpenSettings()
            showDialog = false
        },
        transcriptionSettings = transcriptionSettings,
        selectedModel = selectedModel,
        onDismiss = { showDialog = false },
        iconContentColor = MaterialTheme.colorScheme.primary,
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToggleButton(
            checked = transcriptionSettings.isEnabled,
            onCheckedChange = { showDialog = true },
            colors = ToggleButtonDefaults.colors(
                checkedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                checkedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ),
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(
                shape = ButtonGroupDefaults.connectedLeadingButtonPressShape,
                checkedShape = ButtonGroupDefaults.connectedLeadingButtonPressShape,
                pressedShape = ButtonGroupDefaults.connectedLeadingButtonShape,
            ),
            contentPadding = ToggleButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, true),
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_speech_to_text),
                contentDescription = stringResource(UiR.string.app_settings_transcriptions),
                modifier = Modifier.size(ToggleButtonDefaults.IconSize),
            )
            Spacer(modifier = Modifier.width(ToggleButtonDefaults.IconSpacing))
            Text(text = stringResource(UiR.string.app_settings_transcriptions))
        }
        ToggleButton(
            checked = true,
            onCheckedChange = { onAddBookMark() },
            enabled = recorderState == RecorderState.RECORDING,
            colors = ToggleButtonDefaults.colors(
                checkedContainerColor = MaterialTheme.colorScheme.secondary,
                checkedContentColor = MaterialTheme.colorScheme.onSecondary,
            ),
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(
                shape = ButtonGroupDefaults.connectedTrailingButtonPressShape,
                checkedShape = ButtonGroupDefaults.connectedTrailingButtonPressShape,
                pressedShape = ButtonGroupDefaults.connectedTrailingButtonShape,
            ),
            contentPadding = ToggleButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, true),
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_boomark_add),
                contentDescription = null,
                modifier = Modifier.size(ToggleButtonDefaults.IconSize),
            )
            Spacer(modifier = Modifier.width(ToggleButtonDefaults.IconSpacing))
            Text(text = stringResource(R.string.add_recording_bookmark))
        }
    }
}
