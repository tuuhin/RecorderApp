package com.eva.feature_recorder.composable

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.eva.feature_recorder.R
import com.eva.designsystem.R as UiR

@Composable
internal fun CheckPermissionButton(
    onPermissionChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onPermissionRequested: () -> Unit = {},
    onPermissionResult: (Boolean, Boolean?) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current

    var hasRecordAudioPermission by remember {
        mutableStateOf(context.hasRecordAudioPermission)
    }

    var hasNotificationPermission by remember {
        mutableStateOf(context.hasNotificationPermission)
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { perms ->
        val isMicGranted = perms.getOrDefault(Manifest.permission.RECORD_AUDIO, false)
        hasRecordAudioPermission = isMicGranted
        val isNotificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.getOrDefault(Manifest.permission.POST_NOTIFICATIONS, false).also {
                hasNotificationPermission = it
            }
        } else null
        onPermissionChanged(isMicGranted)
        onPermissionResult(isMicGranted, isNotificationGranted)
    }

    Button(
        modifier = modifier,
        shapes = ButtonDefaults.shapes(pressedShape = ButtonDefaults.pressedShape, shape = ButtonDefaults.shape),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, true),
        onClick = {
            val perms = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    add(Manifest.permission.POST_NOTIFICATIONS)
            }.toTypedArray()

            onPermissionRequested()
            launcher.launch(perms)
        },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lock), contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
        Text(
            text = stringResource(id = UiR.string.allow_permissions),
            style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
        )
    }
}

private val Context.hasRecordAudioPermission: Boolean
    get() = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
        PermissionChecker.PERMISSION_GRANTED

private val Context.hasNotificationPermission: Boolean
    get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
        PermissionChecker.PERMISSION_GRANTED
