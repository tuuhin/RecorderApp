package com.eva.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppMetadataNavDestinations : NavKey {

    @Serializable
    data object AboutRoute : AppMetadataNavDestinations

    @Serializable
    data object ChangelogRoute : AppMetadataNavDestinations

    @Serializable
    data object HelpAndFeedbackRoute : AppMetadataNavDestinations

    @Serializable
    data object PrivacyRoute : AppMetadataNavDestinations

    @Serializable
    data object LicensesRoute : AppMetadataNavDestinations
}
