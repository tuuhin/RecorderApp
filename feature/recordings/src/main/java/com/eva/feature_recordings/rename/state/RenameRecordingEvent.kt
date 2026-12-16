package com.eva.feature_recordings.rename.state

internal sealed interface RenameRecordingEvent {

	data object OnRenameRecording : RenameRecordingEvent

	data class OnWriteAccessChanged(val isAllowed: Boolean, val message: String = "") :
		RenameRecordingEvent
}
