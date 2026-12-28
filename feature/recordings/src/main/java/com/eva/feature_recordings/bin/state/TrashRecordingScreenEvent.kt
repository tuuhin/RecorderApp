package com.eva.feature_recordings.bin.state

import com.eva.recordings.domain.models.TrashRecordingModel

internal sealed interface TrashRecordingScreenEvent {

    data object PopulateTrashRecordings : TrashRecordingScreenEvent

    data class OnRecordingSelectOrUnSelect(val recording: TrashRecordingModel) : TrashRecordingScreenEvent

    data object OnToggleSelectAll : TrashRecordingScreenEvent

    data object OnSelectTrashRecording : TrashRecordingScreenEvent

    data object OnUnSelectTrashRecording : TrashRecordingScreenEvent

    data object OnSelectItemRestore : TrashRecordingScreenEvent

    data object OnSelectItemDeleteForeEver : TrashRecordingScreenEvent

    data object OnMediaPermissionRequested : TrashRecordingScreenEvent

    data class OnMediaPermissionResult(val isGranted: Boolean) : TrashRecordingScreenEvent

    data class OnPostDeleteRequest(val message: String = "", val isSuccess: Boolean = false) : TrashRecordingScreenEvent
}
