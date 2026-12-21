package com.eva.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface NavDialogs : NavKey {

	@Serializable
	data class RenameRecordingDialog(val recordingId: Long) : NavDialogs
}