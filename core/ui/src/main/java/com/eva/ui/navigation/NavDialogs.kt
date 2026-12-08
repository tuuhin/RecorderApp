package com.eva.ui.navigation

import kotlinx.serialization.Serializable

sealed interface NavDialogs {

	@Serializable
	data class RenameRecordingDialog(val recordingId: Long) : NavDialogs
}