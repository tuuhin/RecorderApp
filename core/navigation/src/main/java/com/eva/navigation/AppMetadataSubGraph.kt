package com.eva.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppMetadataSubGraph : NavKey {

    @Serializable
    data object NavGraph : AppMetadataSubGraph

    @Serializable
    data object AboutRoute : AppMetadataSubGraph

    @Serializable
    data object ChangelogRoute : AppMetadataSubGraph

    @Serializable
    data object HelpAndFeedbackRoute : AppMetadataSubGraph

    @Serializable
    data object PrivacyRoute : AppMetadataSubGraph

    @Serializable
    data object LicensesRoute : AppMetadataSubGraph
}
