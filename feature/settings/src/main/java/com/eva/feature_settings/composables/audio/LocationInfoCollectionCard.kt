package com.eva.feature_settings.composables.audio

import android.Manifest
import android.content.Context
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
import com.eva.designsystem.R as UiR

@Composable
internal fun LocationInfoCollectionCard(
    isAddLocationInfoAllowed: Boolean,
    onActionEnabledChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    onPermissionRequested: () -> Unit = {},
    onPermissionResult: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }

    var hasPermission by remember(context) {
        mutableStateOf(context.hasLocationPermission)
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        hasPermission = isGranted
        onPermissionResult(isGranted)
    }

    LocationInfoDialog(
        showDialog = showDialog && !hasPermission,
        onConfirm = {
            onPermissionRequested()
            launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        },
        onDismiss = { showDialog = false },
    )

    SettingsItemWithSwitch(
        isSelected = hasPermission && isAddLocationInfoAllowed,
        title = stringResource(id = R.string.recording_settings_add_location_info_title),
        text = stringResource(id = R.string.recording_settings_add_location_info_text),
        leading = {
            Icon(
                painter = painterResource(id = UiR.drawable.ic_location),
                contentDescription = stringResource(id = R.string.recording_settings_add_location_info_title),
            )
        },
        shapes = shapes,
        modifier = modifier,
        onSelect = { isEnabled ->
            if (!hasPermission) showDialog = true
            else onActionEnabledChanged(isEnabled)
        },
    )
}

private val Context.hasLocationPermission: Boolean
    get() = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PermissionChecker.PERMISSION_GRANTED
