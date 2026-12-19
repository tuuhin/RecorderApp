package com.eva.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface NavRoutes : NavKey {

	@Serializable
	data object VoiceRecorder : NavRoutes

	@Serializable
	data object VoiceRecordings : NavRoutes

	@Serializable
	data object TrashRecordings : NavRoutes

	@Serializable
	data object ManageCategories : NavRoutes

	@Serializable
	data object AudioSettings : NavRoutes

    @Serializable
    data object TranscriptionSettings : NavRoutes

    @Serializable
    data object SpeechEnhancementSettings : NavRoutes

    @Serializable
    data object AppearanceSettings : NavRoutes

	@Serializable
	data class CreateOrUpdateCategory(val categoryId: Long? = null) : NavRoutes

	@Serializable
	data class SelectRecordingCategoryRoute(
		val recordingIds: Collection<Long> = emptyList(),
	) : NavRoutes

	@Serializable
	data object SearchRecordings : NavRoutes

}
