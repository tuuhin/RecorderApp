package com.eva.feature_recordings.composable

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_recordings.R
import com.eva.designsystem.R as UiR

@Composable
internal fun NoReadMusicPermissionBox(
    onPermissionChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onPermissionRequested: () -> Unit = {},
    onPermissionResult: (Boolean) -> Unit = {},
) {

    val context = LocalContext.current

    var hasExternalStoragePermission by remember {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO)
        else
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)

        mutableStateOf(perms == PermissionChecker.PERMISSION_GRANTED)
    }


    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        hasExternalStoragePermission = isGranted
        onPermissionChanged(hasExternalStoragePermission)
        onPermissionResult(isGranted)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            painter = painterResource(id = UiR.drawable.ic_music_lib),
            contentDescription = stringResource(id = R.string.recordings_permissions_not_found),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.secondary),
            modifier = Modifier.size(160.dp),
        )
        Text(
            text = stringResource(id = R.string.recordings_permissions_not_found),
            style = MaterialTheme.typography.titleLargeEmphasized,
        )
        Text(
            text = stringResource(id = R.string.recordings_permissions_not_found_desc),
            style = MaterialTheme.typography.bodyLargeEmphasized,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = {

                val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    Manifest.permission.READ_MEDIA_AUDIO
                else Manifest.permission.READ_EXTERNAL_STORAGE

                onPermissionRequested()
                launcher.launch(perms)
            },
            shapes = ButtonDefaults.shapes(pressedShape = ButtonDefaults.pressedShape, shape = ButtonDefaults.shape),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, false),
        ) {
            Text(
                text = stringResource(id = UiR.string.allow_permissions),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun NoReadMusicPermissionBoxPreview() = RecorderAppTheme {
    Surface {
        NoReadMusicPermissionBox(
            onPermissionChanged = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        )
    }
}
