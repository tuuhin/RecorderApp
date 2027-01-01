package com.eva.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface NavDestinations : NavKey {

    @Serializable
    data object VoiceRecorder : NavDestinations

    @Serializable
    data object VoiceRecordings : NavDestinations

    @Serializable
    data object TrashRecordings : NavDestinations

    @Serializable
    data object ManageCategories : NavDestinations

    @Serializable
    data object AudioSettings : NavDestinations

    @Serializable
    data object TranscriptionSettings : NavDestinations

    @Serializable
    data object SpeechEnhancementSettings : NavDestinations

    @Serializable
    data object AppearanceSettings : NavDestinations

    @Serializable
    data object ProPaywall : NavDestinations

    @Serializable
    data class ProFeatureExplainerRoute(val feature: ProFeature) : NavDestinations

    @Serializable
    data class CreateOrUpdateCategory(val categoryId: Long? = null) : NavDestinations

    @Serializable
    data class SelectRecordingCategoryRoute(val recordingIds: Set<Long> = emptySet()) : NavDestinations

    @Serializable
    data object SearchRecordings : NavDestinations
}
