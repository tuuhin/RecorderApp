package com.eva.feature_recordings.handlers

import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.eva.designsystem.utils.LocalSnackBarProvider
import com.eva.feature_recordings.R
import com.eva.feature_recordings.recordings.state.RecordingScreenEvent
import com.eva.feature_recordings.util.DeleteOrTrashRequestEvent
import com.eva.recordings.data.wrapper.RecordingsMediaRequester
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.filterIsInstance

@Composable
internal fun TrashItemRequestHandler(
    eventsFlow: () -> SharedFlow<DeleteOrTrashRequestEvent>,
    onResult: (RecordingScreenEvent) -> Unit,
) {
    val resources = LocalResources.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackBarState = LocalSnackBarProvider.current
    val currentOnResults by rememberUpdatedState(onResult)

    val trashRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { result ->

            val isSuccess = result.resultCode == Activity.RESULT_OK

            val message = if (isSuccess)
                resources.getString(R.string.recording_delete_request_success)
            else resources.getString(R.string.recording_delete_request_failed)

            val event = RecordingScreenEvent.OnPostTrashRequest(message = message, isSuccess)
            currentOnResults(event)
        },
    )

    val rememberedFlow = remember(eventsFlow) { eventsFlow() }

    // handle trash request for Api 30+
    LaunchedEffect(key1 = lifecycleOwner, key2 = rememberedFlow) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            rememberedFlow
                .filterIsInstance<DeleteOrTrashRequestEvent.OnTrashRequest>()
                .collect { event ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val request =
                            RecordingsMediaRequester.createTrashRequest(context, event.recordings) ?: return@collect

                        val permission = snackBarState.showSnackbar(
                            message = resources.getString(R.string.recording_trash_other_app_permission),
                            actionLabel = resources.getString(R.string.action_allow),
                            withDismissAction = true,
                            duration = SnackbarDuration.Long,
                        )
                        if (permission == SnackbarResult.ActionPerformed)
                            trashRequestLauncher.launch(request)
                    } else {
                        val request = event.intentSenderRequest ?: return@collect
                        trashRequestLauncher.launch(request)
                    }
                }
        }
    }
}
