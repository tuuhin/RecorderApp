package com.eva.feature_settings.composables.audio

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import com.eva.feature_settings.R
import com.eva.feature_settings.composables.SettingsItemWithSwitch

@Composable
internal fun PauseRecorderOnCallTile(
    isPauseRecordingOnIncomingCall: Boolean,
    onActionEnabledChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    onPermissionRequested: () -> Unit = {},
    onPermissionResult: (Boolean) -> Unit = {},
) {
	val context = LocalContext.current
	var showDialog by remember { mutableStateOf(false) }

	var hasPermission by remember(context) {
		mutableStateOf(
			ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
					== PermissionChecker.PERMISSION_GRANTED
		)
	}

	val launcher = rememberLauncherForActivityResult(
		contract = ActivityResultContracts.RequestPermission()
	) { isGranted ->
		hasPermission = isGranted
        onPermissionResult(isGranted)
	}

	PauseCallInfoDialog(
		showDialog = showDialog && !hasPermission,
        onConfirm = {
            onPermissionRequested()
            launcher.launch(Manifest.permission.READ_PHONE_STATE)
        },
		onDismiss = { showDialog = false },
	)

	SettingsItemWithSwitch(
        isSelected = hasPermission && isPauseRecordingOnIncomingCall,
		title = stringResource(id = R.string.recording_settings_pause_recorder_on_calls),
		text = stringResource(id = R.string.recording_settings_pause_recorder_on_call_text),
		leading = {
			Icon(
				painter = painterResource(id = R.drawable.ic_call),
				contentDescription = stringResource(id = R.string.recording_settings_pause_recorder_on_calls),
			)
		},
		modifier = modifier,
        shapes = shapes,
		onSelect = { isEnabled ->
			if (!hasPermission) showDialog = true
			else onActionEnabledChanged(isEnabled)
		},
	)
}
