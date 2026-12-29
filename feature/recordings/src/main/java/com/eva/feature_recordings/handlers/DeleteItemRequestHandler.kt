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
import com.eva.feature_recordings.bin.state.TrashRecordingScreenEvent
import com.eva.feature_recordings.util.DeleteOrTrashRequestEvent
import com.eva.recordings.data.wrapper.RecordingsMediaRequester
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.filterIsInstance

@Composable
internal fun DeleteItemRequestHandler(
    eventsFlow: () -> SharedFlow<DeleteOrTrashRequestEvent>,
    onResult: (TrashRecordingScreenEvent) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackBarState = LocalSnackBarProvider.current

    val currentOnEvent by rememberUpdatedState(onResult)

    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { result ->
            val isSuccess = result.resultCode == Activity.RESULT_OK
            val message = if (isSuccess) resources.getString(R.string.recording_delete_request_success)
            else resources.getString(R.string.recording_delete_request_failed)
            val event = TrashRecordingScreenEvent.OnPostDeleteRequest(message = message, isSuccess)
            currentOnEvent(event)
        },
    )

    val rememberedFlow = remember(eventsFlow) { eventsFlow() }

    LaunchedEffect(key1 = lifecycleOwner, key2 = eventsFlow) {

        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            rememberedFlow.filterIsInstance<DeleteOrTrashRequestEvent.OnDeleteRequest>()
                .collect { event ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val request = RecordingsMediaRequester.createDeleteRequest(context, event.trashRecordings)
                            ?: return@collect

                        val permission = snackBarState.showSnackbar(
                            message = resources.getString(R.string.recording_delete_other_app_permission),
                            actionLabel = resources.getString(R.string.action_allow),
                            withDismissAction = true,
                            duration = SnackbarDuration.Long,
                        )
                        if (permission == SnackbarResult.ActionPerformed)
                            deleteRequestLauncher.launch(request)
                    } else event.intentSenderRequest?.let(deleteRequestLauncher::launch)
                }
        }
    }
}
