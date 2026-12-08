package com.eva.feature_recorder.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.datastore.domain.models.TranscriptionSettings
import com.eva.recorder.domain.models.RecorderState
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.ui.R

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
		horizontalArrangement = Arrangement.spacedBy(12.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		SuggestionChip(
			onClick = { showDialog = true },
			icon = {
				Icon(
					painter = painterResource(R.drawable.ic_info),
					contentDescription = null,
					modifier = Modifier.size(20.dp),
				)
			},
			border = null,
			label = { Text(text = stringResource(R.string.app_settings_transcriptions)) },
			shape = MaterialTheme.shapes.extraLarge,
			colors = SuggestionChipDefaults.suggestionChipColors(
				containerColor = MaterialTheme.colorScheme.tertiary,
				labelColor = MaterialTheme.colorScheme.onTertiary,
				iconContentColor = MaterialTheme.colorScheme.onTertiary
			)
		)
		SuggestionChip(
			onClick = onAddBookMark,
			icon = {
				Icon(
					painter = painterResource(R.drawable.ic_boomark_add),
					contentDescription = null,
					modifier = Modifier.size(20.dp),
				)
			},
			border = null,
			label = { Text(stringResource(R.string.add_recording_bookmark)) },
			enabled = recorderState == RecorderState.RECORDING,
			shape = MaterialTheme.shapes.extraLarge,
			colors = SuggestionChipDefaults.suggestionChipColors(
				containerColor = MaterialTheme.colorScheme.secondary,
				labelColor = MaterialTheme.colorScheme.onSecondary,
				iconContentColor = MaterialTheme.colorScheme.onSecondary
			)
		)
	}
}
