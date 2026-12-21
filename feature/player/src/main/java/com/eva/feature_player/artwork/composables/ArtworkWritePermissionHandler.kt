package com.eva.feature_player.artwork

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.eva.feature_player.artwork.events.ArtworkPermissionEvent
import com.eva.recordings.data.wrapper.RecordingsMediaRequester
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@Composable
internal fun ArtworkWritePermissionHandler(
    permissionEvents: () -> Flow<ArtworkPermissionEvent>,
    onPermissionResult: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnPermissionResult by rememberUpdatedState(onPermissionResult)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { result -> currentOnPermissionResult(result.resultCode == Activity.RESULT_OK) },
    )

    LaunchedEffect(permissionEvents, lifecycleOwner, context) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            permissionEvents().collectLatest { event ->
                when (event) {
                    is ArtworkPermissionEvent.RequestAccess -> {
                        val request = event.toWriteRequest(context)
                        if (request != null) launcher.launch(request)
                        else currentOnPermissionResult(false)
                    }
                }
            }
        }
    }
}

private fun ArtworkPermissionEvent.RequestAccess.toWriteRequest(context: Context): IntentSenderRequest? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && audio.isMediaStoreFile) {
        return runCatching { RecordingsMediaRequester.createWriteRequest(context, audio) }
            .getOrNull()
    }
    return intentSenderRequest
}
