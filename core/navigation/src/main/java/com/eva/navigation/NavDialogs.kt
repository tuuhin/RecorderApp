package com.eva.navigation

import kotlinx.serialization.Serializable

sealed interface NavDialogs {

	@Serializable
	data class RenameRecordingDialog(val recordingId: Long) : NavDialogs
}